package com.vibenote.interview;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * FR-1e AC59 테스트용 최소 녹음 파일. MediaRecorder가 쓰는 모양(webm: Segment·Cluster 크기 "모름", ogg:
 * OpusHead·OpusTags 뒤 오디오 패킷, mp4: stsz와 조각 trun)을 따른다. Opus 패킷은 CELT 20ms 1프레임(TOC 0xF8)이다.
 */
public final class AudioSamples {

    private AudioSamples() {}

    static final byte OPUS_20MS = (byte) 0xF8;

    static int opusPackets(double seconds) {
        return (int) Math.round(seconds * 50);
    }

    // ── webm ──

    public static byte[] webmOpus(double seconds) {
        return webm("A_OPUS", opusPackets(seconds), 0x80);
    }

    static byte[] webm(String codec, int packets, int flags) {
        Bytes out = new Bytes();
        out.hex("1A45DFA3").put(0x80 | 7).hex("4282").put(0x84).ascii("webm"); // EBML 머리
        out.hex("18538067").hex("01FFFFFFFFFFFFFF"); // Segment, 크기 모름
        Bytes entry = new Bytes();
        entry.hex("D7").put(0x81).put(1); // TrackNumber 1
        entry.hex("86").put(0x80 | codec.length()).ascii(codec);
        Bytes tracks = new Bytes();
        tracks.hex("AE").put(0x80 | entry.size()).add(entry);
        out.hex("1654AE6B").put(0x80 | tracks.size()).add(tracks);
        out.hex("1F43B675").hex("01FFFFFFFFFFFFFF"); // Cluster, 크기 모름
        out.hex("E7").put(0x81).put(0); // Timecode 0
        for (int i = 0; i < packets; i++) {
            // SimpleBlock: 트랙 1, 상대 시각 0, flags, Opus 패킷 3바이트
            out.hex("A3").put(0x80 | 7).put(0x81).put(0).put(0).put(flags);
            out.put(OPUS_20MS).put(1).put(2);
        }
        return out.toArray();
    }

    /** 끝에 EBML Void(0xEC) 요소를 붙여 정확히 {@code total} 바이트로 만든다. */
    static byte[] padWebm(byte[] webm, int total) {
        int payload = total - webm.length - 9;
        Bytes out = new Bytes().add(webm).hex("EC").put(0x01);
        for (int shift = 48; shift >= 0; shift -= 8) {
            out.put((int) ((long) payload >> shift) & 0xFF);
        }
        out.zeros(payload);
        return out.toArray();
    }

    // ── ogg ──

    static byte[] oggOpus(double seconds) {
        Bytes out = new Bytes();
        page(out, new byte[][] {new Bytes().ascii("OpusHead").put(1).put(1).zeros(9).toArray()});
        page(out, new byte[][] {new Bytes().ascii("OpusTags").zeros(8).toArray()});
        int left = opusPackets(seconds);
        while (left > 0) {
            int n = Math.min(left, 255);
            byte[][] packets = new byte[n][];
            for (int i = 0; i < n; i++) {
                packets[i] = new byte[] {OPUS_20MS, 1, 2};
            }
            page(out, packets);
            left -= n;
        }
        return out.toArray();
    }

    private static void page(Bytes out, byte[][] packets) {
        out.ascii("OggS").put(0).put(0).zeros(8 + 4 + 4 + 4).put(packets.length);
        for (byte[] p : packets) {
            out.put(p.length);
        }
        for (byte[] p : packets) {
            out.add(p);
        }
    }

    // ── mp4 ──

    /** 48kHz AAC LC(ASC 0x11 0x88). 샘플을 moov stsz와 조각 trun에 반씩 나눠 둔다. */
    static byte[] mp4Aac(double seconds) {
        long frames = Math.round(seconds * 48000 / 1024);
        long inMoov = frames / 2;
        return mp4(new byte[] {0x11, (byte) 0x88}, inMoov, frames - inMoov);
    }

    static byte[] mp4(byte[] asc, long moovSamples, long fragmentSamples) {
        Bytes esds = new Bytes().zeros(4);
        Bytes dsi = new Bytes().put(0x05).put(asc.length).add(asc);
        Bytes dcd = new Bytes().put(0x40).put(0x15).zeros(3 + 4 + 4).add(dsi);
        Bytes es = new Bytes().put(0).put(1).put(0).put(0x04).put(dcd.size()).add(dcd);
        esds.put(0x03).put(es.size()).add(es);
        Bytes mp4a = new Bytes().zeros(6).put(0).put(1).zeros(8).put(0).put(1).put(0).put(16);
        mp4a.zeros(4).put(0xBB).put(0x80).zeros(2).add(box("esds", esds));
        Bytes stsd = new Bytes().zeros(4).put32(1).add(box("mp4a", mp4a));
        Bytes stsz = new Bytes().zeros(4).put32(0).put32(moovSamples);
        Bytes stbl = new Bytes().add(box("stsd", stsd)).add(box("stsz", stsz));
        Bytes moov = box("trak", box("mdia", box("minf", box("stbl", stbl))));
        Bytes out = new Bytes().add(box("ftyp", new Bytes().ascii("isom").zeros(4)));
        out.add(box("moov", moov));
        Bytes trun = new Bytes().zeros(4).put32(fragmentSamples);
        out.add(box("moof", box("traf", box("trun", trun))));
        out.add(box("mdat", new Bytes().zeros(16)));
        return out.toArray();
    }

    private static Bytes box(String type, Bytes body) {
        return new Bytes().put32(body.size() + 8).ascii(type).add(body);
    }

    static final class Bytes {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();

        Bytes put(int b) {
            out.write(b);
            return this;
        }

        Bytes put32(long v) {
            return put((int) (v >> 24) & 0xFF)
                    .put((int) (v >> 16) & 0xFF)
                    .put((int) (v >> 8) & 0xFF)
                    .put((int) v & 0xFF);
        }

        Bytes hex(String hex) {
            for (int i = 0; i < hex.length(); i += 2) {
                put(Integer.parseInt(hex.substring(i, i + 2), 16));
            }
            return this;
        }

        Bytes ascii(String s) {
            out.writeBytes(s.getBytes(StandardCharsets.US_ASCII));
            return this;
        }

        Bytes zeros(int n) {
            out.writeBytes(new byte[n]);
            return this;
        }

        Bytes add(byte[] b) {
            out.writeBytes(b);
            return this;
        }

        Bytes add(Bytes b) {
            return add(b.toArray());
        }

        int size() {
            return out.size();
        }

        byte[] toArray() {
            return out.toByteArray();
        }
    }
}
