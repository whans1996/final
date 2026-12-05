package com.vibenote.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;

/** WP-8 AC5~AC8 {@code GET /api/users/me/job-map} (docs/specs/WP-8-job.md). */
class JobMapApiTest extends JobTestSupport {

    private ResultActions map(long userId, String query) throws Exception {
        return mockMvc.perform(
                get("/api/users/me/job-map" + query)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private JsonNode station(JsonNode body, String code) {
        for (JsonNode s : body.get("stations")) {
            if (s.get("code").asString().equals(code)) {
                return s;
            }
        }
        throw new AssertionError("역 없음: " + code);
    }

    /** AC5 픽스처: SQL활용 4장(학습함 2·읽음 1·퀴즈 필요 1, 오답 2), 데이터베이스 구현 2장 학습함, 데이터 표준화 1장 만나지 않음. */
    private long fixture() {
        clearLinks();
        long u = createUser("wp8map");
        setDesiredJob(u, "DB");
        long a = insertConcept("wp8-map-a", "PUBLISHED");
        long b = insertConcept("wp8-map-b", "PUBLISHED");
        long c = insertConcept("wp8-map-c", "PUBLISHED");
        long d = insertConcept("wp8-map-d", "PUBLISHED");
        long e = insertConcept("wp8-map-e", "PUBLISHED");
        long f = insertConcept("wp8-map-f", "PUBLISHED");
        long g = insertConcept("wp8-map-g", "PUBLISHED");
        link(a, SQL_USE);
        link(b, SQL_USE);
        link(c, SQL_USE);
        link(d, SQL_USE);
        link(e, DB_IMPL);
        link(f, DB_IMPL);
        link(g, DATA_STD);
        // a·b·e·f: 퀴즈 필요가 아니고 체크 → 학습함
        checkDone(u, a);
        checkDone(u, b);
        checkDone(u, e);
        checkDone(u, f);
        long quiz = insertQuiz(insertAnalysis(u, "DONE", false));
        // c: 문항이 있는데 안 풀고 체크만 → 읽음. d: 두 문항 오답 → 퀴즈 필요, 오답 노트 2
        List<Long> qs = insertQuestions(quiz, c, d, d);
        insertAttempt(quiz, u, List.of(qs.get(1), qs.get(2)), false, false);
        checkDone(u, c);
        return u;
    }

    @Test
    void AC5_희망_직무의_본선과_환승역을_모두_역으로_주고_역마다_학습_집계와_상태가_있다() throws Exception {
        long u = fixture();
        int mainLine = count("SELECT COUNT(*) FROM ncs_units WHERE sub_class = 'DB엔지니어링'");

        String body =
                map(u, "")
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.job.code").value("DB"))
                        .andExpect(jsonPath("$.job.name").value("DB 엔지니어"))
                        .andExpect(jsonPath("$.job.subClass").value("DB엔지니어링"))
                        .andExpect(jsonPath("$.stations", hasSize(mainLine + 3)))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        JsonNode json = objectMapper.readTree(body);

        JsonNode sql = station(json, SQL_USE);
        assertThat(sql.get("conceptCount").asInt()).isEqualTo(4);
        assertThat(sql.get("learnedCount").asInt()).isEqualTo(2);
        assertThat(sql.get("readCount").asInt()).isEqualTo(1);
        assertThat(sql.get("wrongNoteCount").asInt()).isEqualTo(2);
        assertThat(sql.get("progress").asInt()).isEqualTo(50);
        assertThat(sql.get("status").asString()).isEqualTo("IN_PROGRESS");
        assertThat(sql.get("related").asBoolean()).isFalse();
        assertThat(sql.get("name").asString()).isEqualTo("SQL활용");
        assertThat(sql.get("level").asInt()).isEqualTo(3);

        JsonNode impl = station(json, DB_IMPL);
        assertThat(impl.get("progress").asInt()).isEqualTo(100);
        assertThat(impl.get("status").asString()).isEqualTo("DONE");

        JsonNode conv = station(json, DATA_CONV);
        assertThat(conv.get("conceptCount").asInt()).isZero();
        assertThat(conv.get("progress").asInt()).isZero();
        assertThat(conv.get("status").asString()).isEqualTo("NO_CARDS");

        JsonNode std = station(json, DATA_STD);
        assertThat(std.get("conceptCount").asInt()).isEqualTo(1);
        assertThat(std.get("learnedCount").asInt()).isZero();
        assertThat(std.get("readCount").asInt()).isZero();
        assertThat(std.get("status").asString()).isEqualTo("NOT_STARTED");

        JsonNode server = station(json, SERVER);
        assertThat(server.get("related").asBoolean()).isTrue();
        assertThat(server.get("subClass").asString()).isEqualTo("응용SW엔지니어링");
    }

    @Test
    void AC6_역은_수준_본선_코드_순이고_요약과_다음_역이_있다() throws Exception {
        long u = fixture();
        int mainLine = count("SELECT COUNT(*) FROM ncs_units WHERE sub_class = 'DB엔지니어링'");
        String body = map(u, "").andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);

        // 수준 오름차순 → 본선 먼저 → 코드 순
        JsonNode prev = null;
        for (JsonNode s : json.get("stations")) {
            if (prev != null) {
                int lv = Integer.compare(prev.get("level").asInt(), s.get("level").asInt());
                assertThat(lv).isLessThanOrEqualTo(0);
                if (lv == 0) {
                    int rel =
                            Boolean.compare(
                                    prev.get("related").asBoolean(), s.get("related").asBoolean());
                    assertThat(rel).isLessThanOrEqualTo(0);
                    if (rel == 0) {
                        assertThat(prev.get("code").asString().compareTo(s.get("code").asString()))
                                .isNegative();
                    }
                }
            }
            prev = s;
        }
        // 첫 역은 수준 2 SQL작성
        assertThat(json.get("stations").get(0).get("code").asString()).isEqualTo(SQL_WRITE);
        // 수준 5에서 본선(데이터 전환 등)이 환승역(데이터 입출력 구현·서버프로그램 구현)보다 먼저
        List<String> codes =
                json.get("stations").valueStream().map(s -> s.get("code").asString()).toList();
        assertThat(codes.indexOf(DATA_CONV)).isLessThan(codes.indexOf(DATA_IO));
        assertThat(codes.indexOf(DATA_IO)).isLessThan(codes.indexOf(SERVER));

        JsonNode summary = json.get("summary");
        assertThat(summary.get("stationCount").asInt()).isEqualTo(mainLine + 3);
        assertThat(summary.get("withCards").asInt()).isEqualTo(3);
        assertThat(summary.get("done").asInt()).isEqualTo(1);
        assertThat(summary.get("inProgress").asInt()).isEqualTo(1);
        assertThat(summary.get("notStarted").asInt()).isEqualTo(1);
        assertThat(summary.get("noCards").asInt()).isEqualTo(mainLine + 3 - 3);
        assertThat(json.get("next").asString()).isEqualTo(SQL_USE);
    }

    @Test
    void AC6_진행_중인_역이_없으면_다음_역은_첫_시작_전_역이고_그것도_없으면_null() throws Exception {
        clearLinks();
        long u = createUser("wp8next");
        setDesiredJob(u, "DB");
        long g = insertConcept("wp8-next-g", "PUBLISHED");
        link(g, DATA_STD);
        map(u, "").andExpect(jsonPath("$.next").value(DATA_STD));

        // 같은 테스트 트랜잭션에서 같은 조회는 MyBatis 세션 캐시를 타므로 다른 회원으로 본다
        long v = createUser("wp8next-v");
        setDesiredJob(v, "DB");
        checkDone(v, g);
        map(v, "")
                .andExpect(jsonPath("$.summary.done").value(1))
                .andExpect(jsonPath("$.next").doesNotExist());
    }

    @Test
    void AC7_다른_직무를_볼_수_있고_희망_직무는_바뀌지_않는다() throws Exception {
        long u = fixture();
        int uiux = count("SELECT COUNT(*) FROM ncs_units WHERE sub_class = 'UI/UX엔지니어링'");
        map(u, "?job=UI_UX")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.job.code").value("UI_UX"))
                .andExpect(jsonPath("$.stations", hasSize(uiux + 3)));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT desired_job FROM users WHERE id = ?", String.class, u))
                .isEqualTo("DB");
    }

    @Test
    void AC7_희망_직무도_job도_없으면_빈_지도() throws Exception {
        long u = createUser("wp8none");
        map(u, "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.job").doesNotExist())
                .andExpect(jsonPath("$.stations", hasSize(0)))
                .andExpect(jsonPath("$.summary").doesNotExist())
                .andExpect(jsonPath("$.next").doesNotExist());
    }

    @Test
    void AC7_job이_6종_밖이면_400_비로그인은_401() throws Exception {
        long u = createUser("wp8bad");
        map(u, "?job=FRONTEND")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.job").isNotEmpty());
        mockMvc.perform(get("/api/users/me/job-map"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    @Test
    void AC7_다른_회원의_학습_기록은_섞이지_않는다() throws Exception {
        long other = fixture();
        long u = createUser("wp8mine");
        map(u, "?job=DB")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.done").value(0))
                .andExpect(jsonPath("$.summary.inProgress").value(0))
                .andExpect(jsonPath("$.summary.notStarted").value(3));
        map(other, "?job=DB").andExpect(jsonPath("$.summary.done").value(1));
    }

    @Test
    void AC8_한_카드가_본선과_환승역에_함께_걸리면_역마다_세고_초안_숨김은_세지_않는다() throws Exception {
        clearLinks();
        long u = createUser("wp8both");
        setDesiredJob(u, "DB");
        long a = insertConcept("wp8-both-a", "PUBLISHED");
        long draft = insertConcept("wp8-both-draft", "DRAFT");
        long hidden = insertConcept("wp8-both-hidden", "HIDDEN");
        link(a, SQL_USE, SERVER);
        link(draft, SQL_USE);
        link(hidden, SERVER);
        checkDone(u, a);
        checkDone(u, draft);
        checkDone(u, hidden);

        String body = map(u, "").andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        for (String code : List.of(SQL_USE, SERVER)) {
            JsonNode s = station(json, code);
            assertThat(s.get("conceptCount").asInt()).isEqualTo(1);
            assertThat(s.get("learnedCount").asInt()).isEqualTo(1);
            assertThat(s.get("status").asString()).isEqualTo("DONE");
        }
    }
}
