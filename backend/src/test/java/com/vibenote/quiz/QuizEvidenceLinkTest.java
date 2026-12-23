package com.vibenote.quiz;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * NU-3 AC1·AC2: 채점 결과·지난 풀이 상세·오답 노트 문항의 근거({@code evidence})에 그 분석의 파일 ID와 원문 줄 범위를 붙인다
 * (docs/specs/NU-3-ux-cleanup.md 2.1·3절).
 */
class QuizEvidenceLinkTest extends QuizTestSupport {

    private static final String PATH = "src/main/java/demo/StudyService.java";

    /** 1 package · 2 빈 줄 · 3 class · 4 메서드 · 5 insert · 6 log · 7 } · 8 }. */
    private static final String SOURCE =
            """
            package demo;

            public class StudyService {
                public void create(Study study) {
                    studyMapper.insert(study);
                    log.info("created");
                }
            }
            """;

    private static final LocalDateTime T = LocalDateTime.of(2026, 11, 18, 9, 0, 0);

    private long insertFile(long analysisId, String path, String content) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash) VALUES (?, ?,"
                        + " 'service', SHA2(?, 256))",
                analysisId,
                path,
                TestBlobs.put(jdbc, content));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void setEvidence(long questionId, String path, String quote) throws Exception {
        jdbc.update(
                "UPDATE quiz_questions SET evidence = ? WHERE id = ?",
                objectMapper.writeValueAsString(Map.of("path", path, "quote", quote)),
                questionId);
    }

    /** 문항 5개: ① 한 줄 인용 ② 줄 번호 붙은 여러 줄·공백 차이 ③ 원문에 없는 인용 ④ 분석에 없는 경로 ⑤ 근거 없음. */
    private record Fixture(
            long userId, long analysisId, long quizId, long fileId, List<Long> questions) {}

    private Fixture fixture(String name) throws Exception {
        long u = createUser(name);
        long analysisId = insertAnalysis(u, false);
        long fileId = insertFile(analysisId, PATH, SOURCE);
        long quiz = insertQuiz(analysisId);
        List<Long> q = insertQuestions(quiz, new int[] {0, 0, 0, 0, 0});
        setEvidence(q.get(0), PATH, "studyMapper.insert(study);");
        setEvidence(q.get(1), PATH, "5:   studyMapper.insert(study);\n6:  log.info(\"created\");");
        setEvidence(q.get(2), PATH, "studyMapper.delete(study);");
        setEvidence(q.get(3), "src/main/java/demo/Nope.java", "studyMapper.insert(study);");
        return new Fixture(u, analysisId, quiz, fileId, q);
    }

    private static void expectEvidence(ResultActions result, String prefix, Fixture f)
            throws Exception {
        result.andExpect(jsonPath(prefix + "[0].evidence.path").value(PATH))
                .andExpect(
                        jsonPath(prefix + "[0].evidence.quote").value("studyMapper.insert(study);"))
                .andExpect(jsonPath(prefix + "[0].evidence.fileId").value(f.fileId()))
                .andExpect(jsonPath(prefix + "[0].evidence.startLine").value(5))
                .andExpect(jsonPath(prefix + "[0].evidence.endLine").value(5))
                .andExpect(jsonPath(prefix + "[1].evidence.fileId").value(f.fileId()))
                .andExpect(jsonPath(prefix + "[1].evidence.startLine").value(5))
                .andExpect(jsonPath(prefix + "[1].evidence.endLine").value(6))
                .andExpect(jsonPath(prefix + "[2].evidence.path").value(PATH))
                .andExpect(jsonPath(prefix + "[2].evidence.fileId").value(f.fileId()))
                .andExpect(jsonPath(prefix + "[2].evidence.startLine").value(nullValue()))
                .andExpect(jsonPath(prefix + "[2].evidence.endLine").value(nullValue()))
                .andExpect(jsonPath(prefix + "[3].evidence").value(nullValue()))
                .andExpect(jsonPath(prefix + "[4].evidence").value(nullValue()));
    }

    @Test
    void AC1_채점_결과에_근거_파일과_줄을_주고_못_찾으면_줄만_null_경로가_없거나_근거가_없으면_null이다() throws Exception {
        Fixture f = fixture("nu3ac1s");
        StringBuilder body = new StringBuilder("{\"answers\": [");
        for (int i = 0; i < f.questions().size(); i++) {
            body.append(i == 0 ? "" : ",")
                    .append("{\"questionId\": ")
                    .append(f.questions().get(i))
                    .append(", \"selectedIndex\": 1}");
        }
        body.append("]}");

        ResultActions result =
                mockMvc.perform(
                                post("/api/quizzes/{quizId}/attempts", f.quizId())
                                        .header(HttpHeaders.AUTHORIZATION, bearer(f.userId()))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(body.toString()))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.results", hasSize(5)));
        expectEvidence(result, "$.results", f);
    }

    @Test
    void AU1_AC33_풀기_전_퀴즈_문항에도_같은_근거를_준다() throws Exception {
        Fixture f = fixture("au1ac33");
        ResultActions result =
                mockMvc.perform(
                                get("/api/analyses/{id}/quiz", f.analysisId())
                                        .header(HttpHeaders.AUTHORIZATION, bearer(f.userId())))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.questions", hasSize(5)));
        expectEvidence(result, "$.questions", f);
    }

    @Test
    void AC1_지난_풀이_상세에도_같은_근거를_준다() throws Exception {
        Fixture f = fixture("nu3ac1d");
        long attempt = insertAttempt(f.quizId(), f.userId(), T, f.questions(), 1, 1, 1, 1, 1);

        ResultActions result =
                mockMvc.perform(
                                get(
                                                "/api/quizzes/{quizId}/attempts/{attemptId}",
                                                f.quizId(),
                                                attempt)
                                        .header(HttpHeaders.AUTHORIZATION, bearer(f.userId())))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.results", hasSize(5)));
        expectEvidence(result, "$.results", f);
    }

    @Test
    void AC2_오답_노트_항목에도_같은_근거를_준다() throws Exception {
        Fixture f = fixture("nu3ac2");
        insertAttempt(f.quizId(), f.userId(), T, f.questions(), 1, 1, 1, 1, 1);

        // 개념 없는 묶음 하나에 마지막 답 시각이 같아 문항 id 순으로 담긴다
        ResultActions result =
                mockMvc.perform(
                                get("/api/users/me/wrong-notes")
                                        .header(HttpHeaders.AUTHORIZATION, bearer(f.userId())))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.groups", hasSize(1)))
                        .andExpect(jsonPath("$.groups[0].items", hasSize(5)));
        expectEvidence(result, "$.groups[0].items", f);
    }

    @Test
    void AC1_퀴즈만_공유받아_분석을_열람할_수_없는_팀원에게는_근거_링크를_주지_않고_내용을_열면_준다() throws Exception {
        // 퀴즈는 공유(isSharedWith)지만 분석 열람은 content_open이 참이어야 한다 → 링크를 주면 누를 때 ANALYSIS_404 (Codex P2)
        Fixture f = fixture("nu3ac1t");
        long member = createUser("nu3ac1tm");
        long team = insertTeam(f.userId());
        addMember(team, member, "MEMBER");
        share(team, f.analysisId());
        long attempt = insertAttempt(f.quizId(), member, T, f.questions(), 1, 1, 1, 1, 1);

        mockMvc.perform(
                        get("/api/quizzes/{quizId}/attempts/{attemptId}", f.quizId(), attempt)
                                .header(HttpHeaders.AUTHORIZATION, bearer(member)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results", hasSize(5)))
                .andExpect(jsonPath("$.results[0].evidence").value(nullValue()))
                .andExpect(jsonPath("$.results[1].evidence").value(nullValue()));
        mockMvc.perform(
                        get("/api/users/me/wrong-notes")
                                .header(HttpHeaders.AUTHORIZATION, bearer(member)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groups[0].items[0].evidence").value(nullValue()));

        jdbc.update(
                "UPDATE team_analyses SET content_open = TRUE WHERE team_id = ? AND analysis_id ="
                        + " ?",
                team,
                f.analysisId());
        ResultActions opened =
                mockMvc.perform(
                                get(
                                                "/api/quizzes/{quizId}/attempts/{attemptId}",
                                                f.quizId(),
                                                attempt)
                                        .header(HttpHeaders.AUTHORIZATION, bearer(member)))
                        .andExpect(status().isOk());
        expectEvidence(opened, "$.results", f);
    }
}
