package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import com.vibenote.analysis.AnalysisPipeline;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** I-2 AC1(접수)·AC5~AC8·AC10·AC11. 생성기는 가짜로 두고 실행기에 넘겼는지만 본다. */
class PitchServiceTest extends PitchTestSupport {

    @Autowired PitchService pitchService;
    @Autowired PitchSaveService saveService;
    @Autowired AnalysisService analysisService;

    @MockitoBean PitchGenerator generator;

    /** 재실행(AC11)이 실제 저장소를 받으러 가지 않게 한다. */
    @MockitoBean AnalysisPipeline pipeline;

    private String code(Runnable call) {
        try {
            call.run();
            return "OK";
        } catch (BusinessException e) {
            return e.getErrorCode().name();
        }
    }

    @Test
    void AC1_처음_요청하면_PENDING_행을_만들고_커밋_뒤_생성기를_부른다() {
        long userId = createUser("pit1");
        long analysisId = analysis(userId, "DONE", "JUNIOR");

        PitchResponse response = pitchService.request(userId, analysisId);

        assertThat(response.status()).isEqualTo(InterviewStatus.PENDING);
        assertThat(response.content()).isNull();
        assertThat(response.generatedAt()).isNull();
        assertThat(response.regenerationsLeft()).isEqualTo(2);
        long pitchId = (Long) pitchRow(analysisId).get("id");
        verify(generator, timeout(2000)).generate(pitchId);
    }

    @Test
    void AC5_PENDING이면_409이고_생성기를_부르지_않는다() {
        long userId = createUser("pit2");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        insertPitch(analysisId, "PENDING", 0, null);
        long pitchId = (Long) pitchRow(analysisId).get("id");

        assertThat(code(() -> pitchService.request(userId, analysisId))).isEqualTo("PITCH_409");
        verify(generator, after(300).never()).generate(pitchId);
    }

    @Test
    void AC5_FAILED면_같은_행을_PENDING으로_되돌리고_횟수를_쓰지_않는다() {
        long userId = createUser("pit3");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long pitchId = insertPitch(analysisId, "FAILED", 1, "LLM_503");

        PitchResponse response = pitchService.request(userId, analysisId);

        assertThat(response.status()).isEqualTo(InterviewStatus.PENDING);
        assertThat(response.errorCode()).isNull();
        assertThat(response.regenerationsLeft()).isEqualTo(1);
        Map<String, Object> row = pitchRow(analysisId);
        assertThat(row.get("id")).isEqualTo(pitchId);
        assertThat(row.get("error_code")).isNull();
        assertThat(row.get("regenerations")).isEqualTo(1);
        verify(generator, timeout(2000)).generate(pitchId);
    }

    @Test
    void AC6_DONE이면_PENDING으로_바꾸고_횟수를_1_늘리며_내용은_남기고_2회를_다_쓰면_429다() {
        long userId = createUser("pit4");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long pitchId =
                insertPitch(
                        analysisId, "DONE", 1, null, contentJson(fileIds(analysisId).get(0), null));

        PitchResponse response = pitchService.request(userId, analysisId);

        assertThat(response.status()).isEqualTo(InterviewStatus.PENDING);
        assertThat(response.regenerationsLeft()).isZero();
        assertThat(response.content()).isNull();
        Map<String, Object> row = pitchRow(analysisId);
        assertThat(row.get("regenerations")).isEqualTo(2);
        assertThat(row.get("content")).isNotNull();
        verify(generator, timeout(2000)).generate(pitchId);

        jdbc.update("UPDATE analysis_pitches SET status = 'DONE' WHERE id = ?", pitchId);
        assertThatThrownBy(() -> pitchService.request(userId, analysisId))
                .isInstanceOf(BusinessException.class)
                .hasMessage("이 분석의 소개 자료 다시 만들기 횟수(2회)를 모두 썼습니다.")
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.PITCH_429);
        assertThat(pitchRow(analysisId).get("regenerations")).isEqualTo(2);
    }

    @Test
    void AC7_자료_없는_분석에_동시_요청_2개면_하나만_접수되고_생성은_1회다() throws Exception {
        long userId = createUser("pit5");
        long analysisId = analysis(userId, "DONE", "JUNIOR");

        assertThat(concurrent(userId, analysisId)).containsExactlyInAnyOrder("OK", "PITCH_409");
        assertThat(pitchCount(analysisId)).isEqualTo(1);
        verify(generator, after(500).times(1)).generate(anyLong());
    }

    @Test
    void AC7_DONE에_동시_요청_2개면_횟수는_1만_늘어난다() throws Exception {
        long userId = createUser("pit6");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        insertPitch(analysisId, "DONE", 0, null, contentJson(fileIds(analysisId).get(0), null));

        assertThat(concurrent(userId, analysisId)).containsExactlyInAnyOrder("OK", "PITCH_409");
        assertThat(pitchRow(analysisId).get("regenerations")).isEqualTo(1);
        verify(generator, after(500).times(1)).generate(anyLong());
    }

    private List<String> concurrent(long userId, long analysisId) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        Callable<String> call =
                () -> {
                    start.await();
                    return code(() -> pitchService.request(userId, analysisId));
                };
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<String>> results = List.of(pool.submit(call), pool.submit(call));
            start.countDown();
            List<String> outcomes = new ArrayList<>();
            for (Future<String> f : results) {
                outcomes.add(f.get());
            }
            return outcomes;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void AC8_DONE이_아니면_409_남의_것_삭제된_것_없는_것은_404다() {
        long userId = createUser("pit7");
        long other = createUser("pit7o");
        long running = analysis(userId, "EXPLAINING", "JUNIOR");
        long done = analysis(userId, "DONE", "JUNIOR");
        long deleted = analysis(userId, "DONE", "JUNIOR");
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);

        assertThat(code(() -> pitchService.request(userId, running))).isEqualTo("PITCH_409");
        assertThat(code(() -> pitchService.request(other, done))).isEqualTo("ANALYSIS_404");
        assertThat(code(() -> pitchService.get(other, done))).isEqualTo("ANALYSIS_404");
        assertThat(code(() -> pitchService.request(userId, deleted))).isEqualTo("ANALYSIS_404");
        assertThat(code(() -> pitchService.request(userId, 999_999_999L)))
                .isEqualTo("ANALYSIS_404");
        assertThat(pitchCount(running)).isZero();
    }

    @Test
    void AC10_큐_거부면_그_행만_FAILED_ANALYSIS_500이고_전용_문구를_준다() {
        long userId = createUser("pit8");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long pitchId = insertPitch(analysisId, "PENDING", 0, null);
        PitchLauncher launcher =
                new PitchLauncher(
                        generator,
                        saveService,
                        task -> {
                            throw new TaskRejectedException("가득 참");
                        });

        launcher.launch(new PitchRequestedEvent(pitchId));

        Map<String, Object> row = pitchRow(analysisId);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_500");
        verify(generator, never()).generate(pitchId);
        PitchResponse response = pitchService.get(userId, analysisId);
        assertThat(response.errorCode()).isEqualTo("ANALYSIS_500");
        assertThat(response.errorMessage()).isEqualTo("소개 자료 생성이 중단되었습니다. 다시 요청해 주세요.");
    }

    @Test
    void AC11_분석_삭제면_소개_자료도_지워진다() {
        long userId = createUser("pit9");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        insertPitch(analysisId, "DONE", 0, null, contentJson(fileIds(analysisId).get(0), null));

        analysisService.delete(userId, analysisId);

        assertThat(pitchCount(analysisId)).isZero();
    }

    @Test
    void AC11_실패_분석_재실행으로_원본이_지워지면_소개_자료도_지워진다() {
        long userId = createUser("pit10");
        long analysisId = analysis(userId, "FAILED", "JUNIOR");
        jdbc.update(
                "UPDATE analyses SET source_type = 'URL', source_url ="
                        + " 'https://github.com/vibe/todo' WHERE id = ?",
                analysisId);
        insertPitch(analysisId, "FAILED", 0, "LLM_503");

        assertThat(code(() -> analysisService.rerun(userId, analysisId))).isEqualTo("OK");
        assertThat(pitchCount(analysisId)).isZero();
    }
}
