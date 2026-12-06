package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.FileExplanation;
import com.vibenote.common.TestBlobs;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** WP-4 AC9 분석 취소 (docs/specs/WP-4-analysis-request.md). */
class AnalysisCancelApiTest extends AnalysisTestSupport {

    @Autowired AnalysisService analysisService;

    private ResultActions cancel(long userId, long id) throws Exception {
        return mockMvc.perform(
                post("/api/analyses/" + id + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private long usedAnalyses(long userId) throws Exception {
        String body =
                mockMvc.perform(
                                get("/api/users/me/ai-usage")
                                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(body).get("items").get(0).get("used").asLong();
    }

    @Test
    void AC9_진행_중인_내_분석을_취소하면_FAILED와_ANALYSIS_021이고_임시_파일을_지운다() throws Exception {
        long me = createUser("wp4ac9", "JUNIOR");
        for (String stage :
                List.of("QUEUED", "FETCHING", "SELECTING", "EXPLAINING", "EXTRACTING", "QUIZ")) {
            long id = insertAnalysis(me, stage, null, false, stage);
            Path zip = tempZip(id);
            Files.createDirectories(zip.getParent());
            Files.write(zip, new byte[] {1});

            cancel(me, id)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.analysisId").value(id))
                    .andExpect(jsonPath("$.status").value("FAILED"))
                    .andExpect(jsonPath("$.errorCode").value("ANALYSIS_021"))
                    .andExpect(jsonPath("$.errorMessage").value("분석을 취소했습니다."));
            assertThat(analysisRow(id).get("status")).as(stage).isEqualTo("FAILED");
            assertThat(zip).as(stage).doesNotExist();
        }
    }

    @Test
    void AC9_끝난_분석은_409_남의_것_삭제_없음은_404_비회원은_401() throws Exception {
        long me = createUser("wp4ac9x", "JUNIOR");
        long other = createUser("wp4ac9y", "JUNIOR");
        long done = insertAnalysis(me, "DONE", null, false, "done");
        long failed = insertAnalysis(me, "FAILED", null, false, "failed");
        long others = insertAnalysis(other, "EXPLAINING", null, false, "others");
        long deleted = insertAnalysis(me, "EXPLAINING", null, true, "deleted");

        cancel(me, done)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_020"));
        cancel(me, failed)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_020"));
        cancel(me, others)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        cancel(me, deleted).andExpect(status().isNotFound());
        cancel(me, 999_999_999L).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/analyses/" + done + "/cancel"))
                .andExpect(status().isUnauthorized());
        assertThat(analysisRow(others).get("status")).isEqualTo("EXPLAINING");
        assertThat(analysisRow(done).get("status")).isEqualTo("DONE");
    }

    @Test
    void AC9_EXPLAINING_전에_취소하면_하루_한도에_세지_않고_그_뒤면_센다() throws Exception {
        long me = createUser("wp4ac9l", "JUNIOR");
        long early = insertAnalysis(me, "SELECTING", null, false, "early");
        jdbc.update("UPDATE analyses SET progress = 25 WHERE id = ?", early);
        long late = insertAnalysis(me, "EXPLAINING", null, false, "late");
        jdbc.update("UPDATE analyses SET progress = 45 WHERE id = ?", late);
        assertThat(usedAnalyses(me)).isEqualTo(2);

        cancel(me, early).andExpect(status().isOk());
        assertThat(usedAnalyses(me)).isEqualTo(1);
        cancel(me, late).andExpect(status().isOk());
        assertThat(usedAnalyses(me)).isEqualTo(1);
    }

    @Test
    void AC9_취소한_뒤에는_파이프라인이_다음_단계로_가지_않고_개요_설명_퀴즈를_저장하지_않는다() throws Exception {
        long me = createUser("wp4ac9p", "JUNIOR");
        long id = insertAnalysis(me, "EXPLAINING", null, false, "running");
        String hash = TestBlobs.put(jdbc, "class A {}");
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (?, 'A.java', 'service', SHA2(?, 256), TRUE)",
                id,
                hash);
        long fileId =
                jdbc.queryForObject(
                        "SELECT id FROM analysis_files WHERE analysis_id = ?", Long.class, id);

        cancel(me, id).andExpect(status().isOk());

        assertThat(analysisService.advance(id, AnalysisStatus.EXTRACTING, 70)).isFalse();
        analysisService.saveOverview(
                id, new AnalysisOverview("요약", List.of(), List.of(), List.of(), List.of()));
        analysisService.saveFileExplanations(id, List.of(new FileExplanation(fileId, "역할", "설명")));
        assertThat(analysisRow(id).get("overview")).isNull();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT summary FROM analysis_files WHERE id = ?",
                                String.class,
                                fileId))
                .isNull();
        assertThat(analysisRow(id))
                .containsEntry("status", "FAILED")
                .containsEntry("error_code", "ANALYSIS_021");
    }
}
