package com.vibenote.concept.track;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * UX-7 AC74 개념 카드 트랙 (docs/specs/UX-7-beginner-ux.md). 시드 트랙(R__seed_tracks.sql)이 들어갔는지 보고, 진행 계산은
 * 테스트 전용 트랙을 직접 넣어 본다 (tracks.json → SQL 생성은 scripts/test/seed-tracks.test.mjs).
 */
@Transactional
class ConceptTrackApiTest extends IntegrationTestBase {

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired UserService userService;

    private long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@ux7track.test", "vibe1234", name, "BEGINNER"));
    }

    private String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    private long insertConcept(String name, String status, String summaryBeginner) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, summary_beginner, body,"
                        + " status, source) VALUES (?, 'cs', 'BEGINNER', ?, ?, '본문', ?, 'SEED')",
                name,
                name + " 요약",
                summaryBeginner,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void insertTrack(String key, long... conceptIds) {
        jdbc.update(
                "INSERT INTO concept_tracks (track_key, name, description, sort_order)"
                        + " VALUES (?, '테스트 트랙', '테스트 설명', 999)",
                key);
        for (int i = 0; i < conceptIds.length; i++) {
            jdbc.update(
                    "INSERT INTO concept_track_items (track_key, position, concept_id) VALUES (?,"
                            + " ?, ?)",
                    key,
                    i + 1,
                    conceptIds[i]);
        }
    }

    private void read(long userId, long conceptId, LocalDate day) {
        jdbc.update(
                "INSERT INTO learning_reads (user_id, concept_id, day) VALUES (?, ?, ?)",
                userId,
                conceptId,
                day);
    }

    @Test
    void AC74_시드_트랙이_tracks_json_순서로_들어가고_비로그인_진행은_0이다() throws Exception {
        List<String> keys =
                jdbc.queryForList(
                        "SELECT track_key FROM concept_tracks ORDER BY sort_order", String.class);
        assertThat(keys)
                .startsWith(
                        "web-basics",
                        "spring-backend",
                        "vue-frontend",
                        "db-sql",
                        "cs-basics",
                        "interview-core");
        Integer webItems =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM concept_track_items WHERE track_key = 'web-basics'",
                        Integer.class);
        assertThat(webItems).isEqualTo(10);

        mockMvc.perform(get("/api/concept-tracks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(6))))
                .andExpect(jsonPath("$[0].key").value("web-basics"))
                .andExpect(jsonPath("$[0].name").value("웹 기본 (처음 시작)"))
                .andExpect(jsonPath("$[0].cardCount").value(10))
                .andExpect(jsonPath("$[0].readCount").value(0));

        Long firstCard =
                jdbc.queryForObject(
                        "SELECT concept_id FROM concept_track_items WHERE track_key = 'web-basics'"
                                + " AND position = 1",
                        Long.class);
        mockMvc.perform(get("/api/concept-tracks/web-basics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cards", hasSize(10)))
                .andExpect(jsonPath("$.cards[0].id").value(firstCard))
                .andExpect(jsonPath("$.cards[0].name").value("URI 구조 (스킴·호스트·경로·쿼리)"))
                .andExpect(jsonPath("$.cards[0].read").value(false))
                .andExpect(jsonPath("$.nextConceptId").value(firstCard));
    }

    @Test
    void AC74_내_진행은_공개_카드_중_한_번이라도_읽은_수이고_다음_카드는_읽지_않은_첫_카드다() throws Exception {
        long me = createUser("ux7trk1");
        long other = createUser("ux7trk2");
        long a = insertConcept("zpq 트랙 A", "PUBLISHED", "입문 A");
        long b = insertConcept("zpq 트랙 B", "PUBLISHED", null);
        long draft = insertConcept("zpq 트랙 초안", "DRAFT", null);
        long c = insertConcept("zpq 트랙 C", "PUBLISHED", null);
        insertTrack("zpq-track", a, b, draft, c);
        read(me, b, LocalDate.of(2026, 12, 1));
        read(me, b, LocalDate.of(2026, 12, 2));
        read(me, draft, LocalDate.of(2026, 12, 2));
        read(other, a, LocalDate.of(2026, 12, 2));

        mockMvc.perform(get("/api/concept-tracks").header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.key == 'zpq-track')].cardCount").value(3))
                .andExpect(jsonPath("$[?(@.key == 'zpq-track')].readCount").value(1));

        mockMvc.perform(get("/api/concept-tracks/zpq-track").header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value("zpq-track"))
                .andExpect(jsonPath("$.name").value("테스트 트랙"))
                .andExpect(jsonPath("$.description").value("테스트 설명"))
                .andExpect(jsonPath("$.cardCount").value(3))
                .andExpect(jsonPath("$.readCount").value(1))
                .andExpect(jsonPath("$.cards", hasSize(3)))
                .andExpect(jsonPath("$.cards[0].id").value(a))
                .andExpect(jsonPath("$.cards[0].summaryBeginner").value("입문 A"))
                .andExpect(jsonPath("$.cards[0].category").value("cs"))
                .andExpect(jsonPath("$.cards[0].difficulty").value("BEGINNER"))
                .andExpect(jsonPath("$.cards[0].read").value(false))
                .andExpect(jsonPath("$.cards[1].id").value(b))
                .andExpect(jsonPath("$.cards[1].summaryBeginner").value("zpq 트랙 B 요약"))
                .andExpect(jsonPath("$.cards[1].read").value(true))
                .andExpect(jsonPath("$.cards[2].id").value(c))
                .andExpect(jsonPath("$.nextConceptId").value(a));

        mockMvc.perform(get("/api/concept-tracks/zpq-track"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readCount").value(0))
                .andExpect(jsonPath("$.cards[1].read").value(false))
                .andExpect(jsonPath("$.nextConceptId").value(a));
    }

    // 테스트 트랜잭션 하나에서 같은 조회를 두 번 하면 MyBatis 세션 캐시가 앞 결과를 돌려주므로 모두 읽은 경우는 따로 본다
    @Test
    void AC74_공개_카드를_모두_읽으면_다음_카드는_null이다() throws Exception {
        long me = createUser("ux7trk3");
        long a = insertConcept("zpq 트랙 A", "PUBLISHED", null);
        long b = insertConcept("zpq 트랙 B", "PUBLISHED", null);
        insertTrack("zpq-done", a, b);
        read(me, a, LocalDate.of(2026, 12, 3));
        read(me, b, LocalDate.of(2026, 12, 3));

        mockMvc.perform(get("/api/concept-tracks/zpq-done").header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readCount").value(2))
                .andExpect(jsonPath("$.cards[0].read").value(true))
                .andExpect(jsonPath("$.cards[1].read").value(true))
                .andExpect(jsonPath("$.nextConceptId").value(nullValue()));
    }

    @Test
    void AC74_카드가_지워지면_트랙에서도_빠지고_공개_카드가_없으면_다음_카드는_null이다() throws Exception {
        long draft = insertConcept("zpq 트랙 숨김", "HIDDEN", null);
        insertTrack("zpq-empty", draft);

        mockMvc.perform(get("/api/concept-tracks/zpq-empty"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cardCount").value(0))
                .andExpect(jsonPath("$.cards", hasSize(0)))
                .andExpect(jsonPath("$.nextConceptId").value(nullValue()));

        jdbc.update("DELETE FROM concepts WHERE id = ?", draft);
        Integer items =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM concept_track_items WHERE track_key = 'zpq-empty'",
                        Integer.class);
        assertThat(items).isZero();
    }

    @Test
    void AC74_없는_트랙은_404_CONCEPT_007이다() throws Exception {
        mockMvc.perform(get("/api/concept-tracks/no-such-track"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CONCEPT_007"))
                .andExpect(jsonPath("$.message").value("트랙을 찾을 수 없습니다."));
    }
}
