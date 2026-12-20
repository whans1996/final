package com.vibenote.concept;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import java.time.LocalDateTime;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * F-09 개념 카드 목록·검색 (docs/specs/F-09-concept-list.md AC1~AC8). 시드 개수에 기대지 않도록 테스트가 고유 토큰을 넣은 카드를 직접
 * 만들고, 그 토큰을 keyword로 걸어 확인한다.
 */
@Transactional
class ConceptListApiTest extends IntegrationTestBase {

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;

    private static final LocalDateTime BASE = LocalDateTime.of(2026, 1, 1, 0, 0);

    private record Card(
            String name,
            String category,
            String difficulty,
            String summary,
            String body,
            String status,
            int wishCount,
            String avgRating,
            LocalDateTime createdAt) {

        static Card published(String name) {
            return new Card(name, "java", "BEGINNER", "요약", null, "PUBLISHED", 0, "0.0", BASE);
        }

        Card category(String v) {
            return new Card(
                    name, v, difficulty, summary, body, status, wishCount, avgRating, createdAt);
        }

        Card difficulty(String v) {
            return new Card(
                    name, category, v, summary, body, status, wishCount, avgRating, createdAt);
        }

        Card summary(String v) {
            return new Card(
                    name, category, difficulty, v, body, status, wishCount, avgRating, createdAt);
        }

        Card body(String v) {
            return new Card(
                    name,
                    category,
                    difficulty,
                    summary,
                    v,
                    status,
                    wishCount,
                    avgRating,
                    createdAt);
        }

        Card status(String v) {
            return new Card(
                    name, category, difficulty, summary, body, v, wishCount, avgRating, createdAt);
        }

        Card popularity(int wish, String rating) {
            return new Card(
                    name, category, difficulty, summary, body, status, wish, rating, createdAt);
        }

        Card createdAt(LocalDateTime v) {
            return new Card(
                    name, category, difficulty, summary, body, status, wishCount, avgRating, v);
        }
    }

    private long insert(Card c) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, body, status, source,"
                    + " wish_count, avg_rating, created_at) VALUES (?, ?, ?, ?, ?, ?, 'AI', ?, ?,"
                    + " ?)",
                c.name(),
                c.category(),
                c.difficulty(),
                c.summary(),
                c.body(),
                c.status(),
                c.wishCount(),
                c.avgRating(),
                c.createdAt());
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** {@code "a=b&c=d"}를 디코딩하지 않고 그대로 파라미터로 보낸다 (%·공백 리터럴 확인용). */
    private ResultActions list(String query) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/concepts");
        if (!query.isEmpty()) {
            for (String pair : query.split("&")) {
                int eq = pair.indexOf('=');
                request.param(pair.substring(0, eq), pair.substring(eq + 1));
            }
        }
        return mockMvc.perform(request);
    }

    private long publishedCount() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM concepts WHERE status = 'PUBLISHED'", Long.class);
    }

    // ── AC1 ──

    @Test
    void AC1_파라미터_없이_요청하면_공개_카드를_인기순으로_받는다() throws Exception {
        long id =
                insert(
                        Card.published("zqa1 인기 카드")
                                .category("security")
                                .difficulty("SENIOR")
                                .summary("zqa1 요약")
                                .body("본문은 목록에 없다")
                                .popularity(999_999, "4.5"));

        list("").andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.total").value(publishedCount()))
                .andExpect(jsonPath("$.items", hasSize(20)))
                .andExpect(jsonPath("$.items[0].id").value(id))
                .andExpect(jsonPath("$.items[0].name").value("zqa1 인기 카드"))
                .andExpect(jsonPath("$.items[0].category").value("security"))
                .andExpect(jsonPath("$.items[0].difficulty").value("SENIOR"))
                .andExpect(jsonPath("$.items[0].summary").value("zqa1 요약"))
                .andExpect(jsonPath("$.items[0].wishCount").value(999_999))
                .andExpect(jsonPath("$.items[0].avgRating").value(4.5))
                .andExpect(jsonPath("$.items[0].body").doesNotExist())
                .andExpect(jsonPath("$.items[0].exampleCode").doesNotExist())
                .andExpect(jsonPath("$.items[0].status").doesNotExist());
    }

    /** K-2a AC8부터 수준을 아는 로그인 회원은 기본 정렬이 "내 수준 먼저"다. 없는 회원의 토큰이면 비로그인과 같다. */
    @Test
    void AC1_수준을_알_수_없는_토큰이면_결과가_비로그인과_같다() throws Exception {
        long id = insert(Card.published("zqa1b 카드").popularity(999_999, "0.0"));

        mockMvc.perform(
                        get("/api/concepts")
                                .header(
                                        "Authorization",
                                        "Bearer "
                                                + tokenProvider.createAccessToken(
                                                        Long.MAX_VALUE, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(publishedCount()))
                .andExpect(jsonPath("$.items[0].id").value(id))
                .andExpect(jsonPath("$.items[0].avgRating").value(0.0));
    }

    @Test
    void AC1_공개는_GET_목록뿐이고_POST는_토큰_없으면_401() throws Exception {
        // SecurityConfig의 공개 목록이 "/api/concepts/**"나 메서드 무관으로 넓어지면 여기서 잡힌다.
        mockMvc.perform(post("/api/concepts").contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    // ── AC2 ──

    @Test
    void AC2_DRAFT와_HIDDEN은_어떤_조건에서도_items와_total에_없다() throws Exception {
        insert(Card.published("zqa2 공개").category("web"));
        insert(Card.published("zqa2 초안").category("web").status("DRAFT").popularity(9, "5.0"));
        insert(Card.published("zqa2 숨김").category("web").status("HIDDEN").popularity(9, "5.0"));

        for (String q :
                new String[] {
                    "keyword=zqa2",
                    "keyword=zqa2&sort=LATEST",
                    "keyword=zqa2&category=web&difficulty=BEGINNER"
                }) {
            list(q).andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(1))
                    .andExpect(jsonPath("$.items[*].name", contains("zqa2 공개")));
        }
        list("").andExpect(jsonPath("$.total").value(publishedCount()));
    }

    // ── AC3 ──

    @Test
    void AC3_이름이나_요약에_부분_일치하는_카드만_받고_본문만_일치하면_제외한다() throws Exception {
        insert(Card.published("이름 zqa3tok 일치").popularity(3, "0.0"));
        insert(Card.published("요약 일치").summary("요약에 zqa3tok가 있다").popularity(2, "0.0"));
        insert(Card.published("본문만 일치").body("본문에만 zqa3tok").popularity(1, "0.0"));

        list("keyword=zqa3tok")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[*].name", contains("이름 zqa3tok 일치", "요약 일치")));
    }

    @Test
    void UX7_AC16_목록_항목은_입문_요약을_함께_주고_없으면_null이다() throws Exception {
        long id = insert(Card.published("zqux16 카드"));
        jdbc.update("UPDATE concepts SET summary_beginner = ? WHERE id = ?", "쉬운 한 줄", id);
        insert(Card.published("zqux16 요약없음"));

        list("keyword=zqux16")
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.items[?(@.name=='zqux16 카드')].summaryBeginner").value("쉬운 한 줄"))
                .andExpect(
                        jsonPath("$.items[?(@.name=='zqux16 요약없음')].summaryBeginner")
                                .value(org.hamcrest.Matchers.contains((Object) null)));
    }

    @Test
    void AC3_대소문자를_무시하고_앞뒤_공백은_trim한다() throws Exception {
        insert(Card.published("ZQA3CASE 카드"));

        list("keyword=  zqa3case  ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].name").value("ZQA3CASE 카드"));
    }

    @Test
    void AC3_trim_후_빈_문자열이면_키워드_조건이_없다() throws Exception {
        list("keyword=   ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(publishedCount()));
    }

    @Test
    void AC3_퍼센트_밑줄_느낌표는_글자_그대로_찾는다() throws Exception {
        insert(Card.published("zqa3 100% 할인"));
        insert(Card.published("zqa3 1000 할인"));
        insert(Card.published("zqa3 a_b"));
        insert(Card.published("zqa3 axb"));
        insert(Card.published("zqa3 c!d"));
        insert(Card.published("zqa3 c!!d"));

        list("keyword=zqa3 100%").andExpect(jsonPath("$.items[*].name", contains("zqa3 100% 할인")));
        list("keyword=zqa3 a_b").andExpect(jsonPath("$.items[*].name", contains("zqa3 a_b")));
        list("keyword=zqa3 c!d").andExpect(jsonPath("$.items[*].name", contains("zqa3 c!d")));
    }

    // ── AC4 ──

    @Test
    void AC4_카테고리와_난이도와_키워드를_모두_만족하는_카드만_받는다() throws Exception {
        insert(Card.published("zqa4 보안 주니어").category("security").difficulty("JUNIOR"));
        insert(Card.published("zqa4 보안 시니어").category("security").difficulty("SENIOR"));
        insert(Card.published("zqa4 웹 주니어").category("web").difficulty("JUNIOR"));

        list("keyword=zqa4&category=security&difficulty=JUNIOR")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[*].name", contains("zqa4 보안 주니어")));
        list("keyword=zqa4&category=security").andExpect(jsonPath("$.total").value(2));
        list("keyword=zqa4&difficulty=JUNIOR").andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void AC4_목록에_없는_카테고리는_400이_아니라_빈_목록이다() throws Exception {
        list("category=python")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void K1_AC5_새_카테고리로_거르면_그_카테고리_카드만_받는다() throws Exception {
        insert(Card.published("zqk1 훅").category("react"));
        insert(Card.published("zqk1 제네릭").category("typescript"));

        list("keyword=zqk1&category=react")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[*].name", contains("zqk1 훅")))
                .andExpect(jsonPath("$.items[0].category").value("react"));
    }

    // ── AC5 ──

    @Test
    void AC5_POPULAR는_찜수_평점_id_순이고_생략하면_POPULAR다() throws Exception {
        insert(Card.published("zqa5 a").popularity(1, "5.0"));
        insert(Card.published("zqa5 b").popularity(3, "1.0"));
        insert(Card.published("zqa5 c").popularity(1, "4.0"));
        insert(Card.published("zqa5 d").popularity(1, "5.0"));

        String[] expected = {"zqa5 b", "zqa5 a", "zqa5 d", "zqa5 c"};
        list("keyword=zqa5&sort=POPULAR")
                .andExpect(jsonPath("$.items[*].name", contains(expected)));
        list("keyword=zqa5").andExpect(jsonPath("$.items[*].name", contains(expected)));
    }

    @Test
    void AC5_LATEST는_등록일_내림차순이고_같으면_id_내림차순이다() throws Exception {
        insert(Card.published("zqa5l a").createdAt(BASE.plusDays(1)));
        insert(Card.published("zqa5l b").createdAt(BASE.plusDays(3)));
        insert(Card.published("zqa5l c").createdAt(BASE.plusDays(1)).popularity(99, "5.0"));

        list("keyword=zqa5l&sort=LATEST")
                .andExpect(jsonPath("$.items[*].name", contains("zqa5l b", "zqa5l c", "zqa5l a")));
    }

    // ── AC6 ──

    @Test
    void AC6_25개를_10개씩_나누면_2페이지는_11에서_20번째_4페이지는_빈_목록이다() throws Exception {
        // 찜 수 25..1 → 인기순 1번째가 zqa6-01
        IntStream.rangeClosed(1, 25)
                .forEach(
                        i ->
                                insert(
                                        Card.published("zqa6-%02d".formatted(i))
                                                .popularity(26 - i, "0.0")));

        list("keyword=zqa6&page=2&size=10")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.total").value(25))
                .andExpect(
                        jsonPath(
                                "$.items[*].name",
                                contains(
                                        IntStream.rangeClosed(11, 20)
                                                .mapToObj("zqa6-%02d"::formatted)
                                                .toArray(String[]::new))));
        list("keyword=zqa6&page=4&size=10")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.total").value(25));
    }

    // ── AC7 ──

    static Stream<Arguments> invalidParams() {
        String long51 = "가".repeat(51);
        return Stream.of(
                Arguments.of(
                        "difficulty=EXPERT",
                        "difficulty",
                        "난이도는 BEGINNER, JUNIOR, SENIOR 중 하나여야 합니다."),
                Arguments.of(
                        "difficulty=junior",
                        "difficulty",
                        "난이도는 BEGINNER, JUNIOR, SENIOR 중 하나여야 합니다."),
                Arguments.of("sort=NAME", "sort", "정렬은 POPULAR, LATEST, LEVEL_FIRST 중 하나여야 합니다."),
                Arguments.of("sort=latest", "sort", "정렬은 POPULAR, LATEST, LEVEL_FIRST 중 하나여야 합니다."),
                Arguments.of("page=0", "page", "page는 1 이상이어야 합니다."),
                Arguments.of("size=101", "size", "size는 100 이하여야 합니다."),
                Arguments.of("keyword=" + long51, "keyword", "검색어는 50자 이하로 입력하세요."),
                Arguments.of("category=" + long51, "category", "카테고리는 50자 이하여야 합니다."),
                Arguments.of("ncsUnit=" + "1".repeat(21), "ncsUnit", "능력단위 코드는 20자 이하여야 합니다."));
    }

    @ParameterizedTest
    @MethodSource("invalidParams")
    void AC7_규칙을_어긴_값이면_400_COMMON_400과_필드별_사유(String query, String field, String message)
            throws Exception {
        list(query)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details." + field).value(message));
    }

    @Test
    void AC7_검색어는_trim_후_50자면_통과한다() throws Exception {
        list("keyword=  " + "가".repeat(50) + "  ").andExpect(status().isOk());
    }

    // ── AC8 ──

    @Test
    void AC8_시드_카드_상태에서_조건_검색이_500ms_안에_끝난다() throws Exception {
        assertThat(publishedCount()).isGreaterThanOrEqualTo(85);
        String query = "keyword=인증&category=security&sort=POPULAR";
        list(query).andExpect(status().isOk()); // 워밍업

        long start = System.nanoTime();
        list(query).andExpect(status().isOk());
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        assertThat(elapsedMs).isLessThan(500);
    }

    // ── K-2a AC7·AC8 (NCS 능력단위로 거르기, 로그인 기본 정렬 "내 수준 먼저") ──

    private static final String NCS_UNIT_TEST = "2001040315_21v5"; // 단위테스트 실행
    private static final String NCS_INTEG_TEST = "2001040316_21v5"; // 통합테스트 실행

    private void linkNcs(long conceptId, String code) {
        jdbc.update(
                "INSERT INTO concept_ncs_units (concept_id, ncs_code) VALUES (?, ?)",
                conceptId,
                code);
    }

    private String bearerWithLevel(String nickname, String level) {
        jdbc.update(
                "INSERT INTO users (email, password_hash, nickname, level) VALUES (?, 'hash', ?,"
                        + " ?)",
                nickname + "@k2a.test",
                nickname,
                level);
        long userId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    private ResultActions listAs(String authorization, String query) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/concepts");
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            request.param(pair.substring(0, eq), pair.substring(eq + 1));
        }
        return mockMvc.perform(request.header("Authorization", authorization));
    }

    @Test
    void K2a_AC7_ncsUnit으로_그_능력단위에_연결된_공개_카드만_받고_다른_조건과_함께_쓴다() throws Exception {
        long a = insert(Card.published("zk7 a").category("spring"));
        long b = insert(Card.published("zk7 b"));
        long other = insert(Card.published("zk7 c"));
        long hidden = insert(Card.published("zk7 d").status("HIDDEN"));
        linkNcs(a, NCS_UNIT_TEST);
        linkNcs(b, NCS_UNIT_TEST);
        linkNcs(other, NCS_INTEG_TEST);
        linkNcs(hidden, NCS_UNIT_TEST);

        list("keyword=zk7&ncsUnit=" + NCS_UNIT_TEST)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[*].name", contains("zk7 a", "zk7 b")));
        list("keyword=zk7&category=spring&ncsUnit=" + NCS_UNIT_TEST)
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[*].name", contains("zk7 a")));
        list("ncsUnit=0000000000_00v0")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    void K2a_AC8_로그인_JUNIOR가_sort를_주지_않으면_내_수준_카드가_먼저고_그_안은_인기순이다() throws Exception {
        insert(Card.published("zk8 a").difficulty("BEGINNER").popularity(9, "5.0"));
        insert(Card.published("zk8 b").difficulty("JUNIOR").popularity(1, "1.0"));
        insert(Card.published("zk8 c").difficulty("SENIOR").popularity(5, "5.0"));
        insert(Card.published("zk8 d").difficulty("JUNIOR").popularity(3, "1.0"));
        String junior = bearerWithLevel("zk8user", "JUNIOR");

        listAs(junior, "keyword=zk8")
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.items[*].name", contains("zk8 d", "zk8 b", "zk8 a", "zk8 c")));
        listAs(junior, "keyword=zk8&sort=LEVEL_FIRST")
                .andExpect(
                        jsonPath("$.items[*].name", contains("zk8 d", "zk8 b", "zk8 a", "zk8 c")));
        // sort를 주면 그대로 따른다
        listAs(junior, "keyword=zk8&sort=POPULAR")
                .andExpect(
                        jsonPath("$.items[*].name", contains("zk8 a", "zk8 c", "zk8 d", "zk8 b")));
        listAs(junior, "keyword=zk8&sort=LATEST")
                .andExpect(
                        jsonPath("$.items[*].name", contains("zk8 d", "zk8 c", "zk8 b", "zk8 a")));
    }

    @Test
    void K2a_AC8_비로그인_기본값은_POPULAR이고_LEVEL_FIRST를_주어도_수준이_없어_인기순이다() throws Exception {
        insert(Card.published("zk8n a").difficulty("BEGINNER").popularity(9, "5.0"));
        insert(Card.published("zk8n b").difficulty("JUNIOR").popularity(1, "1.0"));
        insert(Card.published("zk8n c").difficulty("SENIOR").popularity(5, "5.0"));

        list("keyword=zk8n")
                .andExpect(jsonPath("$.items[*].name", contains("zk8n a", "zk8n c", "zk8n b")));
        list("keyword=zk8n&sort=LEVEL_FIRST")
                .andExpect(jsonPath("$.items[*].name", contains("zk8n a", "zk8n c", "zk8n b")));
    }
}
