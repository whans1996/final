package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

/** FR-1e AC59 서버가 녹음 파일에서 실제 길이를 잰다 (Codex 리뷰: 브라우저가 보낸 길이로는 3분 상한을 지킬 수 없음). */
class AudioDurationTest {

    @Test
    void AC59_webm_Opus는_크기를_모르는_Segment_Cluster를_차례로_읽어_패킷_길이를_더한다() {
        assertThat(AudioDuration.seconds(AudioSamples.webmOpus(3), "webm").getAsDouble())
                .isCloseTo(3.0, within(0.001));
        assertThat(AudioDuration.seconds(AudioSamples.webmOpus(240), "webm").getAsDouble())
                .isCloseTo(240.0, within(0.001));
    }

    @Test
    void AC59_실제_Chrome_MediaRecorder_녹음_3초를_3초로_잰다() throws Exception {
        // Playwright Chromium 가짜 마이크(합성음)로 timeslice 1초 녹음 (12-22). Cluster·SimpleBlock 실제 모양 회귀
        byte[] real;
        try (var in =
                getClass().getResourceAsStream("/fixtures/audio/chrome-mediarecorder-3s.webm")) {
            real = in.readAllBytes();
        }
        assertThat(AudioDuration.seconds(real, "webm").getAsDouble()).isCloseTo(3.0, within(0.3));
    }

    @Test
    void AC59_webm_끝_Void_요소는_건너뛴다() {
        byte[] padded = AudioSamples.padWebm(AudioSamples.webmOpus(2), 4096);
        assertThat(padded).hasSize(4096);
        assertThat(AudioDuration.seconds(padded, "webm").getAsDouble())
                .isCloseTo(2.0, within(0.001));
    }

    @Test
    void AC59_ogg_Opus는_머리_패킷을_빼고_센다() {
        assertThat(AudioDuration.seconds(AudioSamples.oggOpus(7.5), "ogg").getAsDouble())
                .isCloseTo(7.5, within(0.001));
    }

    @Test
    void AC59_mp4_AAC는_stsz와_조각_trun_샘플을_더해_ASC_표본율로_나눈다() {
        assertThat(AudioDuration.seconds(AudioSamples.mp4Aac(60), "mp4").getAsDouble())
                .isCloseTo(60.0, within(0.03));
        assertThat(AudioDuration.seconds(AudioSamples.mp4Aac(200), "m4a").getAsDouble())
                .isCloseTo(200.0, within(0.03));
        // 44.1kHz(ASC 0x12 0x08): 같은 샘플 수라도 더 길다
        byte[] slow = AudioSamples.mp4(new byte[] {0x12, 0x08}, 441, 0);
        assertThat(AudioDuration.seconds(slow, "mp4").getAsDouble())
                .isCloseTo(441 * 1024 / 44100.0, within(0.001));
    }

    @Test
    void AC59_Opus_TOC는_설정별_프레임_길이와_code_3_프레임_수를_따른다() {
        // SILK config 3 = 60ms, code 0
        assertThat(AudioDuration.opusPacketMs(new byte[] {(byte) (3 << 3)}, 0, 1)).isEqualTo(60);
        // Hybrid config 13 = 20ms, code 1 = 2프레임
        assertThat(AudioDuration.opusPacketMs(new byte[] {(byte) (13 << 3 | 1)}, 0, 1))
                .isEqualTo(40);
        // CELT config 16 = 2.5ms, code 3 프레임 6개
        assertThat(AudioDuration.opusPacketMs(new byte[] {(byte) (16 << 3 | 3), 6}, 0, 2))
                .isEqualTo(15);
        assertThat(AudioDuration.opusPacketMs(new byte[0], 0, 0)).isZero();
    }

    @Test
    void AC62_다른_코덱_래이싱_엉터리_바이트_모르는_형식은_잴_수_없다() {
        assertThat(AudioDuration.seconds(AudioSamples.webm("A_VORBIS", 50, 0x80), "webm"))
                .isEmpty();
        assertThat(AudioDuration.seconds(AudioSamples.webm("A_OPUS", 50, 0x82), "webm")).isEmpty();
        assertThat(AudioDuration.seconds(new byte[] {26, 69, -33, -93, 1, 2, 3, 4}, "webm"))
                .isEmpty();
        assertThat(AudioDuration.seconds(new byte[10], "ogg")).isEmpty();
        assertThat(AudioDuration.seconds(new byte[10], "mp4")).isEmpty();
        // LC·SBR·PS 밖의 AAC 종류(AOT 1 Main)
        assertThat(
                        AudioDuration.seconds(
                                AudioSamples.mp4(new byte[] {0x09, (byte) 0x88}, 10, 0), "mp4"))
                .isEmpty();
        assertThat(AudioDuration.seconds(AudioSamples.webmOpus(1), "wav")).isEmpty();
    }
}
