package com.vibenote.job;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/** FR-1f AC70·AC71 {@code GET /api/analyses/{id}/job-focus}의 공고 요구 스킬 대조 (규칙 기반, LLM 없음). */
class JobFocusTest extends JobTestSupport {

    static final String CODE = "line1\nline2\nline3\nline4\nline5\nline6\nline7\nline8\n";

    long me;
    long analysis;
    long cache;
    long queue;
    long lock;
    long unknown;
    long cacheFile;
    long queueFile;
    long cacheUnit;
    long queueUnit;

    long file(long analysisId, String path) {
        TestBlobs.put(jdbc, CODE);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (?, ?, 'service', SHA2(?, 256), TRUE)",
                analysisId,
                path,
                CODE);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    long unit(long analysisId, int no, String title, long fileId, String path) {
        jdbc.update(
                "INSERT INTO analysis_flow_units (analysis_id, no, method, path, title, steps,"
                        + " grounded, created_at) VALUES (?, ?, 'GET', ?, ?, ?, 1, ?)",
                analysisId,
                no,
                "/api/fr1f/" + no,
                title,
                "[{\"order\":1,\"layer\":\"service\",\"fileId\":"
                        + fileId
                        + ",\"path\":\""
                        + path
                        + "\",\"symbol\":\"run\",\"startLine\":1,\"endLine\":3,\"sentence\":\"s\","
                        + "\"why\":\"w\",\"grounded\":true}]",
                T.minusMinutes(30));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    void explained(long userId, long analysisId, long unitId) {
        jdbc.update(
                "INSERT INTO self_explanations (user_id, concept_id, analysis_id, flow_unit_id,"
                        + " level, text, status, passed, requested_at, completed_at) VALUES (?,"
                        + " NULL, ?, ?, 'JUNIOR', '설명', 'DONE', 1, ?, ?)",
                userId,
                analysisId,
                unitId,
                T,
                T);
    }

    void goal(long userId, String posting) {
        jdbc.update(
                "INSERT INTO user_career_goal (user_id, job_role, company, posting_text) VALUES (?,"
                        + " 'BACKEND', '왜이코드', ?)",
                userId,
                posting);
    }

    /** 공고가 원하는 것 4개: 캐시(코드 근거 + 그 흐름 설명 통과), 큐(코드 근거만), 락(근거 없음 + 학습함), 모르는 것(근거 없음·공부 안 함). */
    private void fixture() {
        me = createUser("fr1ffocus");
        analysis = insertAnalysis(me, "DONE", false);
        jdbc.update("UPDATE analyses SET full_analysis = TRUE WHERE id = ?", analysis);
        cache = insertConcept("에프알캐시전략", "PUBLISHED");
        queue = insertConcept("에프알큐설계", "PUBLISHED");
        lock = insertConcept("에프알분산락", "PUBLISHED");
        unknown = insertConcept("에프알샤딩", "PUBLISHED");
        cacheFile = file(analysis, "src/CacheService.java");
        queueFile = file(analysis, "src/QueueWorker.java");
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id, line_hint)"
                        + " VALUES (?, ?, ?, 'L2-L4'), (?, ?, ?, 'L5')",
                analysis,
                cache,
                cacheFile,
                analysis,
                queue,
                queueFile);
        cacheUnit = unit(analysis, 1, "캐시 조회", cacheFile, "src/CacheService.java");
        queueUnit = unit(analysis, 2, "큐 처리", queueFile, "src/QueueWorker.java");
        explained(me, analysis, cacheUnit);
        checkDone(me, lock);
        goal(me, "자격 요건: 에프알캐시전략 경험, 에프알큐설계 이해. 우대: 에프알분산락, 에프알샤딩");
    }

    @Test
    void AC70_요구_스킬마다_코드_근거와_이해도를_주고_빈칸이면_카드와_흐름_단원을_추천한다() throws Exception {
        fixture();

        mockMvc.perform(
                        get("/api/analyses/" + analysis + "/job-focus")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPosting").value(true))
                // 공고에 처음 나온 순서
                .andExpect(
                        jsonPath(
                                "$.skills[*].name",
                                contains("에프알캐시전략", "에프알큐설계", "에프알분산락", "에프알샤딩")))
                // 캐시: 근거 파일:줄 + 그 파일을 지나는 흐름을 설명 통과 → 빈칸 아님, 추천 없음
                .andExpect(jsonPath("$.skills[0].conceptId").value(cache))
                .andExpect(jsonPath("$.skills[0].keyword").value("에프알캐시전략"))
                .andExpect(jsonPath("$.skills[0].evidence", hasSize(1)))
                .andExpect(jsonPath("$.skills[0].evidence[0].fileId").value(cacheFile))
                .andExpect(jsonPath("$.skills[0].evidence[0].path").value("src/CacheService.java"))
                .andExpect(jsonPath("$.skills[0].evidence[0].startLine").value(2))
                .andExpect(jsonPath("$.skills[0].evidence[0].endLine").value(4))
                .andExpect(jsonPath("$.skills[0].understood").value(true))
                .andExpect(jsonPath("$.skills[0].explained").value(true))
                .andExpect(jsonPath("$.skills[0].learned").value(false))
                .andExpect(jsonPath("$.skills[0].gap").value(false))
                .andExpect(jsonPath("$.skills[0].cards", hasSize(0)))
                .andExpect(jsonPath("$.skills[0].flowUnits", hasSize(0)))
                // 큐: 근거는 있지만 설명·퀴즈 없음 → 빈칸, 그 파일을 지나는 흐름 단원과 카드 추천
                .andExpect(jsonPath("$.skills[1].evidence[0].startLine").value(5))
                .andExpect(jsonPath("$.skills[1].understood").value(false))
                .andExpect(jsonPath("$.skills[1].gap").value(true))
                .andExpect(jsonPath("$.skills[1].cards[0].id").value(queue))
                .andExpect(jsonPath("$.skills[1].cards[0].name").value("에프알큐설계"))
                .andExpect(jsonPath("$.skills[1].flowUnits", hasSize(1)))
                .andExpect(jsonPath("$.skills[1].flowUnits[0].id").value(queueUnit))
                .andExpect(jsonPath("$.skills[1].flowUnits[0].title").value("큐 처리"))
                // 락: 이 코드에 근거 없음, 학습함(퀴즈·복습) → 이해는 했지만 코드 빈칸. 카드만 추천
                .andExpect(jsonPath("$.skills[2].evidence", hasSize(0)))
                .andExpect(jsonPath("$.skills[2].understood").value(true))
                .andExpect(jsonPath("$.skills[2].learned").value(true))
                .andExpect(jsonPath("$.skills[2].gap").value(true))
                .andExpect(jsonPath("$.skills[2].cards[0].id").value(lock))
                .andExpect(jsonPath("$.skills[2].flowUnits", hasSize(0)))
                // 모르는 것: 근거도 이해도 없음
                .andExpect(jsonPath("$.skills[3].understood").value(false))
                .andExpect(jsonPath("$.skills[3].gap").value(true))
                .andExpect(jsonPath("$.skills[3].cards[0].id").value(unknown));
    }

    @Test
    void AC70_목표_공고가_없거나_비회원이면_스킬이_비고_기존_직무_강조는_그대로다() throws Exception {
        fixture();
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", analysis);
        long other = createUser("fr1fother");
        setDesiredJob(other, "DB");

        // 희망 직무만 있고 목표 공고가 없는 회원
        mockMvc.perform(
                        get("/api/analyses/" + analysis + "/job-focus")
                                .header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.job.code").value("DB"))
                .andExpect(jsonPath("$.hasPosting").value(false))
                .andExpect(jsonPath("$.skills", hasSize(0)));
        // 비회원
        mockMvc.perform(get("/api/analyses/" + analysis + "/job-focus"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.job").isEmpty())
                .andExpect(jsonPath("$.hasPosting").value(false))
                .andExpect(jsonPath("$.skills", hasSize(0)));
    }

    @Test
    void AC70_남의_공개_분석에서는_내_공고와_내_이해도로_대조하고_주인의_설명_통과는_섞지_않는다() throws Exception {
        fixture();
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", analysis);
        long viewer = createUser("fr1fviewer");
        goal(viewer, "에프알캐시전략");

        mockMvc.perform(
                        get("/api/analyses/" + analysis + "/job-focus")
                                .header(HttpHeaders.AUTHORIZATION, bearer(viewer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills", hasSize(1)))
                .andExpect(jsonPath("$.skills[0].evidence[0].fileId").value(cacheFile))
                .andExpect(jsonPath("$.skills[0].explained").value(false))
                .andExpect(jsonPath("$.skills[0].understood").value(false))
                .andExpect(jsonPath("$.skills[0].gap").value(true))
                .andExpect(jsonPath("$.skills[0].flowUnits[0].id").value(cacheUnit));
    }

    @Test
    void AC70_볼_수_없는_분석이면_공고가_있어도_404다() throws Exception {
        fixture();
        long viewer = createUser("fr1fblocked");
        goal(viewer, "에프알캐시전략");

        mockMvc.perform(
                        get("/api/analyses/" + analysis + "/job-focus")
                                .header(HttpHeaders.AUTHORIZATION, bearer(viewer)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }
}
