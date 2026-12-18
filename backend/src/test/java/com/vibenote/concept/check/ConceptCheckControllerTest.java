package com.vibenote.concept.check;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/** WP-13a G6 카드 확인 문항 API (AC11~AC13). 시드 카드와 섞이지 않게 테스트 전용 분류를 쓴다. */
@Transactional
class ConceptCheckControllerTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final LocalDateTime DAY1 = LocalDateTime.of(2026, 12, 7, 10, 0);

    @TestBean Clock clock;

    static Clock clock() {
        return new MutableClock(DAY1.atZone(KST).toInstant(), KST);
    }

    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void resetClock() {
        ((MutableClock) clock).set(DAY1);
    }

    // ── AC11 ──

    @Test
    void AC11_같은_분류_공개_카드_3장과_정답으로_4지선다를_준다() throws Exception {
        long x = insert("zck11 엑스", "zck11cat", "엑스를 설명하는 요약", "PUBLISHED");
        Set<Long> same = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            same.add(insert("zck11 보기" + i, "zck11cat", "보기 요약 " + i, "PUBLISHED"));
        }

        JsonNode body = check(x);

        assertThat(body.get("conceptId").asLong()).isEqualTo(x);
        assertThat(body.get("question").asString()).isEqualTo("다음 중 'zck11 엑스'을 설명한 것은?");
        List<Long> ids = ids(body);
        assertThat(ids).hasSize(4).contains(x).doesNotHaveDuplicates();
        ids.stream().filter(id -> id != x).forEach(id -> assertThat(same).contains(id));
        JsonNode answer = choiceOf(body, x);
        assertThat(answer.get("name").asString()).isEqualTo("zck11 엑스");
        assertThat(answer.get("text").asString()).isEqualTo("○○를 설명하는 요약");
    }

    @Test
    void AC11_같은_날은_몇_번을_불러도_같고_날이_바뀌면_달라질_수_있다() throws Exception {
        long x = insert("zck11b 엑스", "zck11bcat", "요약", "PUBLISHED");
        for (int i = 0; i < 6; i++) {
            insert("zck11b 보기" + i, "zck11bcat", "보기 " + i, "PUBLISHED");
        }

        List<Long> first = ids(check(x));
        ((MutableClock) clock).set(DAY1.withHour(23).withMinute(59));
        assertThat(ids(check(x))).isEqualTo(first);

        Set<List<Long>> seen = new HashSet<>();
        for (int d = 0; d < 10; d++) {
            ((MutableClock) clock).set(DAY1.plusDays(d));
            seen.add(ids(check(x)));
        }
        assertThat(seen).hasSizeGreaterThan(1);
    }

    // ── AC12 ──

    @Test
    void AC12_보기_글에서_그_카드와_묻는_카드의_이름을_가린다() throws Exception {
        long x = insert("zck12 Base64 인코딩", "zck12cat", "Base64는 바이너리를 바꾼다.", "PUBLISHED");
        long y = insert("zck12 해시 함수", "zck12cat", "해시 함수는 base64와 다르다.", "PUBLISHED");
        insert("zck12 셋", "zck12cat", "셋", "PUBLISHED");
        insert("zck12 넷", "zck12cat", "넷", "PUBLISHED");

        JsonNode body = check(x);

        assertThat(choiceOf(body, x).get("text").asString()).isEqualTo("○○는 바이너리를 바꾼다.");
        // 이름 전체 "zck12 해시 함수"는 글에 없어 2자 이상 조각 "해시"·"함수"를 따로 가린다
        assertThat(choiceOf(body, y).get("text").asString()).isEqualTo("○○ ○○는 ○○와 다르다.");
        assertThat(choiceOf(body, y).get("name").asString()).isEqualTo("zck12 해시 함수");
    }

    // ── UX-1 (AU-1 AC53) ──

    @Test
    void AU1_AC53_정답_보기는_화면_위_요약과_다른_주니어_요약으로_낸다() throws Exception {
        long x = insert("zck53 엑스", "zck53cat", "엑스는 화면 맨 위에 보이는 요약이다.", "PUBLISHED");
        jdbc.update("UPDATE concepts SET summary_junior = ? WHERE id = ?", "엑스는 값을 한곳에 모아 둔다.", x);
        for (int i = 0; i < 3; i++) insert("zck53 보기" + i, "zck53cat", "보기 요약 " + i, "PUBLISHED");

        assertThat(choiceOf(check(x), x).get("text").asString()).isEqualTo("○○는 값을 한곳에 모아 둔다.");
    }

    @Test
    void AU1_AC53_가림_글자가_3개를_넘는_오답_보기는_빼고_다른_카드로_채운다() throws Exception {
        long x = insert("zck53b 엑스 와이", "zck53bcat", "요약", "PUBLISHED");
        // 묻는 카드 이름 조각("엑스"·"와이")이 많이 든 글: 가리면 ○○가 4개라 보기로 쓰지 않는다
        long noisy = insert("zck53b 시끄러움", "zck53bcat", "엑스와 와이, 엑스와 와이를 비교", "PUBLISHED");
        // 같은 분류는 시끄러운 카드 + 깨끗한 카드 2장뿐이라 예전에는 늘 시끄러운 카드가 보기에 들어갔다
        for (int i = 0; i < 2; i++) insert("zck53b 보기" + i, "zck53bcat", "보기 " + i, "PUBLISHED");

        for (int d = 0; d < 5; d++) {
            ((MutableClock) clock).set(DAY1.plusDays(d));
            JsonNode body = check(x);
            assertThat(ids(body)).hasSize(4).doesNotContain(noisy);
            body.get("choices")
                    .forEach(
                            c ->
                                    assertThat(c.get("text").asString().split("○○", -1).length - 1)
                                            .isLessThanOrEqualTo(3));
        }
    }

    // ── AC13 ──

    @Test
    void AC13_같은_분류가_모자라면_다른_분류로_채우고_비공개_카드는_보기에_없다() throws Exception {
        long x = insert("zck13 엑스", "zck13cat", "요약", "PUBLISHED");
        long sibling = insert("zck13 형제", "zck13cat", "형제", "PUBLISHED");
        long draft = insert("zck13 초안", "zck13cat", "초안", "DRAFT");
        long hidden = insert("zck13 숨김", "zck13cat", "숨김", "HIDDEN");

        for (int d = 0; d < 5; d++) {
            ((MutableClock) clock).set(DAY1.plusDays(d));
            List<Long> ids = ids(check(x));
            assertThat(ids).hasSize(4).contains(x, sibling).doesNotContain(draft, hidden);
        }
    }

    @Test
    void AC13_공개_카드가_모두_합쳐_부족하면_있는_만큼만_준다() throws Exception {
        long x = insert("zck13b 엑스", "zck13bcat", "요약", "PUBLISHED");
        long other = insert("zck13b 다른", "zck13bother", "다른", "PUBLISHED");
        jdbc.update(
                "UPDATE concepts SET status = 'HIDDEN' WHERE status = 'PUBLISHED' AND id NOT IN (?,"
                        + " ?)",
                x,
                other);

        assertThat(ids(check(x))).containsExactlyInAnyOrder(x, other);
    }

    /** 한 테스트 트랜잭션 안에서는 MyBatis 1차 캐시가 앞 조회를 돌려주므로 다른 공개 카드가 없는 경우를 따로 본다. */
    @Test
    void AC13_다른_공개_카드가_없으면_정답_보기_하나만_준다() throws Exception {
        long x = insert("zck13e 엑스", "zck13ecat", "요약", "PUBLISHED");
        jdbc.update(
                "UPDATE concepts SET status = 'HIDDEN' WHERE status = 'PUBLISHED' AND id <> ?", x);

        assertThat(ids(check(x))).containsExactly(x);
    }

    @Test
    void AC13_카드가_없거나_비공개면_404() throws Exception {
        long draft = insert("zck13c 초안", "zck13ccat", "요약", "DRAFT");
        long hidden = insert("zck13c 숨김", "zck13ccat", "요약", "HIDDEN");

        for (long id : new long[] {draft, hidden, Long.MAX_VALUE}) {
            mockMvc.perform(get("/api/concepts/{id}/check", id))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("CONCEPT_404"));
        }
    }

    @Test
    void AC13_불러도_아무것도_저장하지_않는다() throws Exception {
        long x = insert("zck13d 엑스", "zck13dcat", "요약", "PUBLISHED");
        String[] tables = {
            "review_plans", "quiz_attempts", "quiz_answers", "llm_usage_logs", "activities"
        };
        List<Integer> before = new ArrayList<>();
        for (String t : tables) before.add(count(t));

        check(x);
        check(x);

        for (int i = 0; i < tables.length; i++) {
            assertThat(count(tables[i])).as(tables[i]).isEqualTo(before.get(i));
        }
    }

    // ── 준비 ──

    private JsonNode check(long id) throws Exception {
        String body =
                mockMvc.perform(get("/api/concepts/{id}/check", id))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(body);
    }

    private static List<Long> ids(JsonNode body) {
        List<Long> ids = new ArrayList<>();
        body.get("choices").forEach(c -> ids.add(c.get("conceptId").asLong()));
        return ids;
    }

    private static JsonNode choiceOf(JsonNode body, long id) {
        for (JsonNode c : body.get("choices")) {
            if (c.get("conceptId").asLong() == id) return c;
        }
        throw new AssertionError("보기에 " + id + "가 없다: " + body);
    }

    private long insert(String name, String category, String summary, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, ?, 'JUNIOR', ?, ?, 'SEED')",
                name,
                category,
                summary,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private int count(String table) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return n == null ? 0 : n;
    }

    /** 테스트가 날짜를 바꿀 수 있는 시계. */
    static final class MutableClock extends Clock {
        private volatile Instant instant;
        private final ZoneId zone;

        MutableClock(Instant instant, ZoneId zone) {
            this.instant = instant;
            this.zone = zone;
        }

        void set(LocalDateTime time) {
            this.instant = time.atZone(zone).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new MutableClock(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
