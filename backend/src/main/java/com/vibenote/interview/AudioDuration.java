package com.vibenote.interview;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.OptionalDouble;

/**
 * FR-1e AC59: 받아쓰기 공급자에 보내기 전에 음성의 실제 길이(초)를 잰다. 브라우저가 보낸 {@code durationSeconds}는 믿을 수 없어서(Codex
 * 리뷰: 10MB 안의 긴 음성을 1초라고 보내면 3분 상한을 넘겨 공급자에 갔다) 머리말의 길이 칸 대신 실제로 디코딩될 프레임 수로 센다.
 *
 * <ul>
 *   <li>webm·ogg (Chrome·Firefox MediaRecorder): Opus 패킷마다 첫 바이트(TOC)의 프레임 길이 × 프레임 수
 *   <li>mp4·m4a (Safari MediaRecorder): AAC 샘플 수(stsz·stz2·trun) × 프레임 길이(1024·960) ÷
 *       AudioSpecificConfig의 기본 표본율
 * </ul>
 *
 * 다른 코덱, 래이싱 블록, 읽을 수 없는 구조는 {@link OptionalDouble#empty()}이고 부르는 쪽이 {@code SPEECH_400}으로 거절한다.
 */
final class AudioDuration {

    private AudioDuration() {}

    static OptionalDouble seconds(byte[] bytes, String format) {
        try {
            return switch (format) {
                case "webm" -> webm(bytes);
                case "ogg" -> ogg(bytes);
                case "mp4", "m4a" -> mp4(bytes);
                default -> OptionalDouble.empty();
            };
        } catch (RuntimeException e) {
            // 잘린 파일·범위 밖 길이 칸: 잴 수 없음
            return OptionalDouble.empty();
        }
    }

    // ── Opus ─────────────────────────────────────────────────────────────

    private static final double[] SILK_MS = {10, 20, 40, 60};
    private static final double[] HYBRID_MS = {10, 20};
    private static final double[] CELT_MS = {2.5, 5, 10, 20};

    /** RFC 6716 3.1·3.2: TOC config가 프레임 길이, code가 프레임 수(3이면 둘째 바이트 아래 6비트). 빈 패킷은 0. */
    static double opusPacketMs(byte[] data, int offset, int length) {
        if (length <= 0) {
            return 0;
        }
        int toc = data[offset] & 0xFF;
        int config = toc >> 3;
        double frameMs =
                config < 12
                        ? SILK_MS[config % 4]
                        : config < 16 ? HYBRID_MS[config % 2] : CELT_MS[config % 4];
        int frames =
                switch (toc & 3) {
                    case 0 -> 1;
                    case 1, 2 -> 2;
                    default -> {
                        if (length < 2) {
                            throw new IllegalArgumentException("code 3 패킷에 프레임 수가 없음");
                        }
                        yield data[offset + 1] & 0x3F;
                    }
                };
        return frameMs * frames;
    }

    // ── WebM (Matroska EBML) ────────────────────────────────────────────

    private static final long SEGMENT = 0x18538067L;
    private static final long CLUSTER = 0x1F43B675L;
    private static final long BLOCK_GROUP = 0xA0L;
    private static final long TRACKS = 0x1654AE6BL;
    private static final long TRACK_ENTRY = 0xAEL;
    private static final long CODEC_ID = 0x86L;
    private static final long SIMPLE_BLOCK = 0xA3L;
    private static final long BLOCK = 0xA1L;

    /**
     * 안으로 들어가는 묶음(Segment·Cluster·BlockGroup·Tracks·TrackEntry)은 크기를 건너뛰지 않고 자식을 차례로 읽는다.
     * MediaRecorder는 Segment·Cluster 크기를 "모름"으로 쓰므로 이렇게 차례로 읽어야 한다.
     */
    private static OptionalDouble webm(byte[] b) {
        int pos = 0;
        double ms = 0;
        boolean opus = false;
        while (pos < b.length) {
            long[] id = vint(b, pos, true);
            pos += (int) id[1];
            long[] size = vint(b, pos, false);
            pos += (int) size[1];
            long element = id[0];
            if (element == SEGMENT
                    || element == CLUSTER
                    || element == BLOCK_GROUP
                    || element == TRACKS
                    || element == TRACK_ENTRY) {
                continue;
            }
            if (size[0] < 0) {
                return OptionalDouble.empty();
            }
            int len = Math.toIntExact(size[0]);
            int end = Math.addExact(pos, len);
            if (end > b.length) {
                // MediaRecorder가 끝에서 자른 마지막 블록: 있는 만큼만 센다
                end = b.length;
                len = end - pos;
            }
            if (element == CODEC_ID) {
                String codec = new String(b, pos, len, StandardCharsets.US_ASCII).trim();
                if (!codec.startsWith("A_OPUS")) {
                    return OptionalDouble.empty();
                }
                opus = true;
            } else if (element == SIMPLE_BLOCK || element == BLOCK) {
                long[] track = vint(b, pos, false);
                int header = (int) track[1] + 3;
                if (header > len) {
                    return OptionalDouble.empty();
                }
                int flags = b[pos + header - 1] & 0xFF;
                if ((flags & 0x06) != 0) {
                    // 래이싱(한 블록에 여러 패킷): MediaRecorder는 쓰지 않는다
                    return OptionalDouble.empty();
                }
                ms += opusPacketMs(b, pos + header, len - header);
            }
            pos = end;
        }
        return opus ? OptionalDouble.of(ms / 1000) : OptionalDouble.empty();
    }

    /** EBML 가변 길이 정수. {@code [값, 바이트 수]}. ID는 표시 비트를 남기고, 크기는 지운다. 크기의 값 비트가 모두 1이면 "모름"(-1). */
    static long[] vint(byte[] b, int pos, boolean keepMarker) {
        int first = b[pos] & 0xFF;
        if (first == 0) {
            throw new IllegalArgumentException("vint 길이 9 이상");
        }
        int length = Integer.numberOfLeadingZeros(first) - 23;
        long value = keepMarker ? first : first & (0xFF >> length);
        boolean allOnes = value == (0xFF >> length);
        for (int i = 1; i < length; i++) {
            int next = b[pos + i] & 0xFF;
            value = (value << 8) | next;
            allOnes &= next == 0xFF;
        }
        if (!keepMarker && allOnes) {
            return new long[] {-1, length};
        }
        return new long[] {value, length};
    }

    // ── Ogg ──────────────────────────────────────────────────────────────

    /** 페이지의 lacing 표로 패킷을 다시 잇고, 첫 패킷이 OpusHead일 때 머리 패킷(OpusHead·OpusTags)을 뺀 나머지를 센다. */
    private static OptionalDouble ogg(byte[] b) {
        int pos = 0;
        double ms = 0;
        int packets = 0;
        ByteArrayOutputStream packet = new ByteArrayOutputStream();
        while (pos < b.length) {
            if (pos + 27 > b.length
                    || b[pos] != 'O'
                    || b[pos + 1] != 'g'
                    || b[pos + 2] != 'g'
                    || b[pos + 3] != 'S') {
                return OptionalDouble.empty();
            }
            int segments = b[pos + 26] & 0xFF;
            int data = pos + 27 + segments;
            if (data > b.length) {
                return OptionalDouble.empty();
            }
            for (int i = 0; i < segments; i++) {
                int lace = b[pos + 27 + i] & 0xFF;
                int take = Math.min(lace, b.length - data);
                packet.write(b, data, take);
                data += lace;
                if (lace < 255) {
                    byte[] p = packet.toByteArray();
                    packet.reset();
                    if (packets == 0 && !startsWith(p, "OpusHead")) {
                        return OptionalDouble.empty();
                    }
                    if (!startsWith(p, "OpusHead") && !startsWith(p, "OpusTags")) {
                        ms += opusPacketMs(p, 0, p.length);
                    }
                    packets++;
                }
            }
            pos = data;
        }
        return packets == 0 ? OptionalDouble.empty() : OptionalDouble.of(ms / 1000);
    }

    private static boolean startsWith(byte[] p, String magic) {
        byte[] m = magic.getBytes(StandardCharsets.US_ASCII);
        return p.length >= m.length && Arrays.equals(p, 0, m.length, m, 0, m.length);
    }

    // ── MP4 (ISO BMFF) ───────────────────────────────────────────────────

    private static final int[] AAC_RATES = {
        96000, 88200, 64000, 48000, 44100, 32000, 24000, 22050, 16000, 12000, 11025, 8000, 7350
    };

    /** 상자를 돌며 AAC 표본율·프레임 길이와 샘플 수를 모은다. moov(stsz)와 조각(moof/trun)을 모두 더한다. */
    private static OptionalDouble mp4(byte[] b) {
        Mp4 found = new Mp4();
        boxes(b, 0, b.length, found);
        if (found.rate <= 0 || found.frameLength <= 0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of((double) found.samples * found.frameLength / found.rate);
    }

    private static final class Mp4 {
        long samples;
        int rate;
        int frameLength;
    }

    private static void boxes(byte[] b, int from, int to, Mp4 found) {
        int pos = from;
        while (pos + 8 <= to) {
            long size = u32(b, pos);
            String type = new String(b, pos + 4, 4, StandardCharsets.US_ASCII);
            int header = 8;
            if (size == 1) {
                size = u64(b, pos + 8);
                header = 16;
            } else if (size == 0) {
                size = to - pos;
            }
            if (size < header) {
                throw new IllegalArgumentException("상자 크기 오류");
            }
            int end = (int) Math.min(to, pos + size);
            int body = pos + header;
            switch (type) {
                case "moov", "trak", "mdia", "minf", "stbl", "moof", "traf" ->
                        boxes(b, body, end, found);
                case "stsd" -> boxes(b, body + 8, end, found);
                case "mp4a" -> {
                    int version = u16(b, body + 8);
                    int extra = version == 1 ? 16 : version == 2 ? 36 : 0;
                    boxes(b, body + 28 + extra, end, found);
                }
                case "esds" -> esds(b, body + 4, end, found);
                case "stsz" -> found.samples += u32(b, body + 8);
                case "stz2" -> found.samples += u32(b, body + 8);
                case "trun" -> found.samples += u32(b, body + 4);
                default -> {}
            }
            pos = (int) Math.min((long) to, pos + size);
        }
    }

    /**
     * ES_Descriptor(0x03) → DecoderConfigDescriptor(0x04) → DecoderSpecificInfo(0x05) =
     * AudioSpecificConfig.
     */
    private static void esds(byte[] b, int pos, int end, Mp4 found) {
        while (pos < end) {
            int tag = b[pos++] & 0xFF;
            int len = 0;
            for (int i = 0; i < 4; i++) {
                int c = b[pos++] & 0xFF;
                len = (len << 7) | (c & 0x7F);
                if ((c & 0x80) == 0) {
                    break;
                }
            }
            switch (tag) {
                case 0x03 -> {
                    int flags = b[pos + 2] & 0xFF;
                    pos += 3;
                    if ((flags & 0x80) != 0) {
                        pos += 2;
                    }
                    if ((flags & 0x40) != 0) {
                        pos += 1 + (b[pos] & 0xFF);
                    }
                    if ((flags & 0x20) != 0) {
                        pos += 2;
                    }
                }
                case 0x04 -> pos += 13;
                case 0x05 -> {
                    audioSpecificConfig(b, pos, found);
                    return;
                }
                default -> pos += len;
            }
        }
    }

    /** ISO 14496-3 1.6.2.1: AAC LC(2)·SBR(5)·PS(29)만. 기본 표본율이 디코더가 프레임을 세는 단위다. */
    private static void audioSpecificConfig(byte[] b, int pos, Mp4 found) {
        Bits bits = new Bits(b, pos);
        int type = bits.read(5);
        int index = bits.read(4);
        int rate = index == 15 ? bits.read(24) : index < AAC_RATES.length ? AAC_RATES[index] : 0;
        bits.read(4); // channelConfiguration
        if (type == 5 || type == 29) {
            int ext = bits.read(4);
            if (ext == 15) {
                bits.read(24);
            }
            type = bits.read(5);
        }
        if (type != 2) {
            return;
        }
        found.rate = rate;
        found.frameLength = bits.read(1) == 1 ? 960 : 1024;
    }

    private static final class Bits {
        private final byte[] b;
        private int bit;

        Bits(byte[] b, int pos) {
            this.b = b;
            this.bit = pos * 8;
        }

        int read(int n) {
            int v = 0;
            for (int i = 0; i < n; i++, bit++) {
                v = (v << 1) | ((b[bit >> 3] >> (7 - (bit & 7))) & 1);
            }
            return v;
        }
    }

    private static int u16(byte[] b, int p) {
        return ((b[p] & 0xFF) << 8) | (b[p + 1] & 0xFF);
    }

    private static long u32(byte[] b, int p) {
        return ((long) (b[p] & 0xFF) << 24)
                | ((b[p + 1] & 0xFF) << 16)
                | ((b[p + 2] & 0xFF) << 8)
                | (b[p + 3] & 0xFF);
    }

    private static long u64(byte[] b, int p) {
        return (u32(b, p) << 32) | u32(b, p + 4);
    }
}
