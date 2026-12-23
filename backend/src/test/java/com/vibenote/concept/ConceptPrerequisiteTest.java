package com.vibenote.concept;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * WP-7b 선수 개념 (docs/specs/WP-7-learning-loop.md AC12, G9). {@code concept_prerequisites}를 직접 넣고 카드
 * 상세·오늘 복습의 {@code prerequisites}를 본다 (시드 frontmatter → SQL 생성은 scripts/test/seed-prereq.test.mjs).
 */
@Transactional
class ConceptPrerequisiteTest extends IntegrationTestBase {

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired UserService userService;

    private long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@wp7b.test", "vibe1234", name, "JUNIOR"));
    }

    private String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    private long insertConcept(String name, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, body, status, source)"
                        + " VALUES (?, 'cs', 'JUNIOR', '요약', '본문', ?, 'SEED')",
                name,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void prereq(long conceptId, long prereqId) {
        jdbc.update(
                "INSERT INTO concept_prerequisites (concept_id, prereq_id) VALUES (?, ?)",
                conceptId,
                prereqId);
    }

    private void done(long userId, long conceptId) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via) VALUES (?, ?, '2026-12-01', 'DONE', 'MANUAL', ?, 'CHECK')",
                userId,
                conceptId,
                LocalDateTime.of(2026, 12, 1, 9, 0));
    }

    @Test
    void WP7_AC12_카드_상세에_공개_선수_개념을_이름순으로_학습함과_함께_준다() throws Exception {
        long me = createUser("wp7b12a");
        long jwt = insertConcept("zpq JWT", "PUBLISHED");
        long header = insertConcept("zpq HTTP 헤더", "PUBLISHED");
        long base64 = insertConcept("zpq Base64", "PUBLISHED");
        long draft = insertConcept("zpq 초안", "DRAFT");
        prereq(jwt, header);
        prereq(jwt, base64);
        prereq(jwt, draft);
        done(me, base64);

        mockMvc.perform(get("/api/concepts/{id}", jwt).header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prerequisites", hasSize(2)))
                .andExpect(jsonPath("$.prerequisites[0].id").value(base64))
                .andExpect(jsonPath("$.prerequisites[0].name").value("zpq Base64"))
                .andExpect(jsonPath("$.prerequisites[0].learned").value(true))
                .andExpect(jsonPath("$.prerequisites[1].id").value(header))
                .andExpect(jsonPath("$.prerequisites[1].learned").value(false));

        mockMvc.perform(get("/api/concepts/{id}", jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prerequisites", hasSize(2)))
                .andExpect(jsonPath("$.prerequisites[0].learned").value(false));

        mockMvc.perform(get("/api/concepts/{id}", header))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prerequisites", hasSize(0)));
    }

    @Test
    void UC8_AC8_카드_상세에_이_카드를_선수로_갖는_공개_카드를_이름순_5장까지_학습함과_함께_준다() throws Exception {
        long me = createUser("uc8ac8");
        long header = insertConcept("zpq HTTP 헤더", "PUBLISHED");
        long draft = insertConcept("zpq 0 초안", "DRAFT");
        prereq(draft, header);
        long[] next = new long[6];
        for (int i = 0; i < 6; i++) {
            next[i] = insertConcept("zpq 다음 " + i, "PUBLISHED");
            prereq(next[i], header);
        }
        done(me, next[1]);

        mockMvc.perform(get("/api/concepts/{id}", header).header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextConcepts", hasSize(5)))
                .andExpect(jsonPath("$.nextConcepts[0].id").value(next[0]))
                .andExpect(jsonPath("$.nextConcepts[0].name").value("zpq 다음 0"))
                .andExpect(jsonPath("$.nextConcepts[0].learned").value(false))
                .andExpect(jsonPath("$.nextConcepts[1].learned").value(true))
                .andExpect(jsonPath("$.nextConcepts[4].id").value(next[4]));

        mockMvc.perform(get("/api/concepts/{id}", header))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextConcepts[1].learned").value(false));
        mockMvc.perform(get("/api/concepts/{id}", next[0]))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextConcepts", hasSize(0)));
    }

    @Test
    void WP7_AC12_오늘_복습_항목에도_선수_개념이_온다() throws Exception {
        long me = createUser("wp7b12b");
        long jwt = insertConcept("zpq JWT", "PUBLISHED");
        long header = insertConcept("zpq HTTP 헤더", "PUBLISHED");
        prereq(jwt, header);
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason) VALUES"
                        + " (?, ?, ?, 'TODO', 'WRONG')",
                me,
                jwt,
                LocalDate.now(java.time.ZoneId.of("Asia/Seoul")).minusDays(1));

        mockMvc.perform(get("/api/review-plans/today").header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].concept.id").value(jwt))
                .andExpect(jsonPath("$.items[0].prerequisites", hasSize(1)))
                .andExpect(jsonPath("$.items[0].prerequisites[0].id").value(header))
                .andExpect(jsonPath("$.items[0].prerequisites[0].name").value("zpq HTTP 헤더"))
                .andExpect(jsonPath("$.items[0].prerequisites[0].learned").value(false));
    }

    @Test
    void WP7_AC12_시드_선수_개념이_Flyway로_들어가_위험군_40장_이상에_붙는다() {
        Integer cards =
                jdbc.queryForObject(
                        "SELECT COUNT(DISTINCT cp.concept_id) FROM concept_prerequisites cp JOIN"
                                + " concepts c ON c.id = cp.concept_id WHERE c.source = 'SEED'",
                        Integer.class);
        org.assertj.core.api.Assertions.assertThat(cards).isGreaterThanOrEqualTo(40);
        Integer stream =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM concept_prerequisites cp JOIN concepts c ON c.id ="
                            + " cp.concept_id JOIN concepts p ON p.id = cp.prereq_id WHERE c.name ="
                            + " '스트림 API' AND p.name = '람다와 함수형 인터페이스'",
                        Integer.class);
        org.assertj.core.api.Assertions.assertThat(stream).isEqualTo(1);
    }
}
