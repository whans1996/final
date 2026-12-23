package com.vibenote.team;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestProjects;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.convention.TestBean;

/**
 * WP-10 팀 현황 API (docs/specs/WP-10-team-status.md AC1~AC7). 오늘은 2026-12-08(Asia/Seoul)로 고정한다. 기간
 * 7일은 12-02~12-08이다. MyBatis 세션 캐시 때문에 데이터는 요청 전에 모두 준비한다.
 */
class TeamStatusControllerTest extends TeamProjectTestSupport {

    private static final String STATUS = "/api/teams/{id}/status";
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    @TestBean Clock clock;

    static Clock clock() {
        return Clock.fixed(TODAY.atTime(9, 0).atZone(KST).toInstant(), KST);
    }

    /** AC1 팀: U 팀장 DETAIL, V DETAIL, S SUMMARY, H HIDDEN (가입 순 U → V → S → H). */
    private record Ac1(long team, long u, long v, long s, long h) {}

    private static LocalDateTime at(int month, int day) {
        return LocalDateTime.of(2026, month, day, 10, 0);
    }

    private void learningDay(long userId, LocalDate day, int quiz, int review, int read) {
        jdbc.update(
                "INSERT INTO learning_days (user_id, day, quiz_count, review_count, read_count)"
                        + " VALUES (?, ?, ?, ?, ?)",
                userId,
                day,
                quiz,
                review,
                read);
    }

    private long zipAnalysis(long userId, String status, LocalDateTime at, boolean deleted) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, created_at, deleted_at) VALUES (?, ?, 'ZIP',"
                        + " 'proj', 'proj', 'JUNIOR', ?, 100, ?, IF(?, NOW(), NULL))",
                userId,
                TestProjects.zip(jdbc, userId),
                status,
                at,
                deleted);
        return lastId();
    }

    private void reviewPlan(long userId, LocalDate planDate, boolean done) {
        long conceptId = insertConcept("wp10-rp-" + userId + "-" + planDate + "-" + done);
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at)"
                        + " VALUES (?, ?, ?, ?, 'MANUAL', ?)",
                userId,
                conceptId,
                planDate,
                done ? "DONE" : "TODO",
                done ? planDate.atTime(20, 0) : null);
    }

    private void interviewAnswer(long questionId, long userId, String status, LocalDateTime at) {
        jdbc.update(
                "INSERT INTO interview_answers (question_id, user_id, answer, status, created_at,"
                        + " updated_at) VALUES (?, ?, '답', ?, ?, ?)",
                questionId,
                userId,
                status,
                at,
                at);
    }

    private long interviewQuestion(long analysisId) {
        jdbc.update(
                "INSERT INTO analysis_interviews (analysis_id, status, created_at, updated_at)"
                        + " VALUES (?, 'DONE', ?, ?)",
                analysisId,
                BASE,
                BASE);
        long interviewId = lastId();
        jdbc.update(
                "INSERT INTO interview_questions (interview_id, no, category, question, key_points,"
                        + " evidence, concept_ids) VALUES (?, 1, 'FLOW', '질문', '[\"p\"]',"
                        + " '[]', '[]')",
                interviewId);
        return lastId();
    }

    private long challenge(
            long teamId, long analysisId, LocalDate start, LocalDate end, int rate, long by) {
        jdbc.update(
                "INSERT INTO team_challenges (team_id, analysis_id, start_date, end_date,"
                        + " target_rate, created_by, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                teamId,
                analysisId,
                start,
                end,
                rate,
                by,
                BASE);
        return lastId();
    }

    private Ac1 ac1Team(String code) {
        long u = insertUser("wp10u" + code);
        long v = insertUser("wp10v" + code);
        long s = insertUser("wp10s" + code);
        long h = insertUser("wp10h" + code);
        long team = insertTeam(u, "팀", "TEAM0S" + code, BASE);
        addMember(team, v, BASE.plusHours(1));
        addMember(team, s, BASE.plusHours(2));
        addMember(team, h, BASE.plusHours(3));
        // 기본 공개 수준은 SUMMARY라 Given대로 U·V를 DETAIL로 둔다
        shareLevel(team, u, "DETAIL");
        shareLevel(team, v, "DETAIL");
        shareLevel(team, s, "SUMMARY");
        shareLevel(team, h, "HIDDEN");

        // 학습 활동: 기간(12-02~12-08) 안 퀴즈 U 3·V 2·S 4·H 5, 복습 U 1·S 2
        learningDay(u, LocalDate.of(2026, 12, 3), 2, 0, 0);
        learningDay(u, LocalDate.of(2026, 12, 7), 1, 1, 0);
        learningDay(u, LocalDate.of(2026, 11, 30), 9, 0, 0); // 기간 밖 (30일이면 들어감)
        learningDay(v, LocalDate.of(2026, 12, 4), 2, 0, 0);
        learningDay(v, LocalDate.of(2026, 12, 6), 0, 0, 3); // 읽기만 한 날도 마지막 학습일
        learningDay(s, LocalDate.of(2026, 12, 2), 4, 2, 0); // 기간 첫날
        learningDay(h, LocalDate.of(2026, 12, 8), 5, 0, 0);

        // 분석: 기간 안 DONE U 1·H 1. FAILED·삭제·기간 밖은 세지 않는다
        long uAnalysis = zipAnalysis(u, "DONE", at(12, 5), false);
        zipAnalysis(u, "FAILED", at(12, 5), false);
        zipAnalysis(u, "DONE", at(12, 6), true);
        zipAnalysis(h, "DONE", at(12, 6), false);
        zipAnalysis(v, "DONE", at(11, 20), false); // 기간 밖 (30일이면 들어감)

        // 복습 계획: 기간 안 plan_date ≤ 오늘, 합계 대상 5개 중 DONE 3개
        reviewPlan(u, LocalDate.of(2026, 12, 3), true);
        reviewPlan(u, LocalDate.of(2026, 12, 8), false);
        reviewPlan(v, LocalDate.of(2026, 12, 4), true);
        reviewPlan(s, LocalDate.of(2026, 12, 2), true);
        reviewPlan(s, LocalDate.of(2026, 12, 6), false);
        reviewPlan(h, LocalDate.of(2026, 12, 5), true); // 숨김
        reviewPlan(u, LocalDate.of(2026, 12, 9), false); // 내일
        reviewPlan(u, LocalDate.of(2026, 11, 30), false); // 기간 밖

        // 면접 답변: U 기간 안 DONE 2개 (FAILED·기간 밖 빼고)
        long q = interviewQuestion(uAnalysis);
        interviewAnswer(q, u, "DONE", at(12, 4));
        interviewAnswer(q, u, "DONE", at(12, 8).withHour(8));
        interviewAnswer(q, u, "FAILED", at(12, 6));
        interviewAnswer(q, u, "DONE", at(11, 20));

        // 팀 목표: 진행 중 2개(1개 달성), 종료·예정 각 1개
        long quizId = insertQuiz(uAnalysis);
        jdbc.update(
                "INSERT INTO team_analyses (team_id, analysis_id, shared_at) VALUES (?, ?, ?)",
                team,
                uAnalysis,
                BASE);
        challenge(team, uAnalysis, LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 10), 50, u);
        challenge(team, uAnalysis, LocalDate.of(2026, 12, 6), LocalDate.of(2026, 12, 12), 100, u);
        challenge(team, uAnalysis, LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 25), 1, u);
        challenge(team, uAnalysis, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12), 1, u);
        long question = question(quizId, uAnalysis, null, null);
        long otherQuestion = question(quizId, uAnalysis, null, null);
        for (long member : new long[] {u, v, s, h}) {
            insertAttempt(quizId, member, at(12, 7), answers(question, true, otherQuestion, false));
        }
        return new Ac1(team, u, v, s, h);
    }

    @Test
    void AC1_팀_멤버가_팀_현황을_요청하면_200과_숨김_멤버를_뺀_요약을_받는다() throws Exception {
        Ac1 t = ac1Team("01");
        // #454: SUMMARY가 S 하나면 합계를 숨기므로 합을 보는 테스트는 S를 DETAIL로 둔다 (합은 같다)
        shareLevel(t.team(), t.s(), "DETAIL");

        perform(get(STATUS, t.team()), t.u())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(7))
                .andExpect(jsonPath("$.from").value("2026-12-02"))
                .andExpect(jsonPath("$.to").value("2026-12-08"))
                .andExpect(jsonPath("$.summary.memberCount").value(4))
                .andExpect(jsonPath("$.summary.countedMemberCount").value(3))
                .andExpect(jsonPath("$.summary.quizCount").value(9))
                .andExpect(jsonPath("$.summary.reviewCount").value(3))
                .andExpect(jsonPath("$.summary.analysisCount").value(1))
                .andExpect(jsonPath("$.summary.reviewDue").value(5))
                .andExpect(jsonPath("$.summary.reviewDone").value(3))
                .andExpect(jsonPath("$.summary.reviewDoneRate").value(60))
                .andExpect(jsonPath("$.summary.ongoingChallengeCount").value(2))
                .andExpect(jsonPath("$.summary.achievedChallengeCount").value(1));
    }

    @Test
    void AU1_AC50_최근_4주_팀_퀴즈_복습_추이를_월요일_시작으로_주고_숨김_멤버는_뺀다() throws Exception {
        Ac1 t = ac1Team("50");
        shareLevel(t.team(), t.s(), "DETAIL");

        // 이번 주 12-07~: U 1·1 (H 12-08 퀴즈 5는 숨김이라 뺀다)
        // 11-30 주: U 2+9, V 2, S 4·2 (V 12-06 읽기만은 0)
        perform(get(STATUS, t.team()), t.u())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weekly", hasSize(4)))
                .andExpect(
                        jsonPath("$.weekly[*].weekStart")
                                .value(
                                        contains(
                                                "2026-11-16",
                                                "2026-11-23",
                                                "2026-11-30",
                                                "2026-12-07")))
                .andExpect(jsonPath("$.weekly[*].quiz").value(contains(0, 0, 17, 1)))
                .andExpect(jsonPath("$.weekly[*].review").value(contains(0, 0, 2, 1)));
    }

    @Test
    void AU1_AC50_합계를_숨기는_팀이면_주간_추이도_null이다() throws Exception {
        Ac1 t = ac1Team("51");
        // #454: 보는 사람과 DETAIL을 빼면 SUMMARY가 S 하나 → 합계 숨김

        perform(get(STATUS, t.team()), t.u())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalsHidden").value(true))
                .andExpect(jsonPath("$.weekly").value(nullValue()));
    }

    @Test
    void 이슈454_AC1_보는_사람과_DETAIL을_빼면_SUMMARY가_한_명이면_합계를_숨긴다() throws Exception {
        Ac1 t = ac1Team("41");

        // U·V는 DETAIL, S만 SUMMARY: 합계 − U − V = S라 숨긴다. 본인이 HIDDEN이어도 같다
        for (long viewer : new long[] {t.u(), t.h()}) {
            perform(get(STATUS, t.team()), viewer)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.summary.totalsHidden").value(true))
                    .andExpect(jsonPath("$.summary.countedMemberCount").value(3))
                    .andExpect(jsonPath("$.summary.analysisCount").value(nullValue()))
                    .andExpect(jsonPath("$.summary.quizCount").value(nullValue()))
                    .andExpect(jsonPath("$.summary.reviewCount").value(nullValue()))
                    .andExpect(jsonPath("$.summary.reviewDue").value(nullValue()))
                    .andExpect(jsonPath("$.summary.reviewDone").value(nullValue()))
                    .andExpect(jsonPath("$.summary.reviewDoneRate").value(nullValue()))
                    .andExpect(jsonPath("$.summary.ongoingChallengeCount").value(2));
        }
    }

    @Test
    void 이슈454_AC2_보는_사람이_그_SUMMARY_멤버면_남은_SUMMARY가_없어_합계를_보인다() throws Exception {
        Ac1 t = ac1Team("42");

        perform(get(STATUS, t.team()), t.s())
                .andExpect(jsonPath("$.summary.totalsHidden").value(false))
                .andExpect(jsonPath("$.summary.quizCount").value(9));
    }

    @Test
    void 이슈454_AC3_SUMMARY가_둘이면_역산할_수_없어_합계를_보인다() throws Exception {
        Ac1 t = ac1Team("43");
        // 같은 트랜잭션의 MyBatis 캐시를 피하려고 요청 전에 바꾼다. 퀴즈 U 3·V 2·S 4·H 5
        shareLevel(t.team(), t.h(), "SUMMARY");

        perform(get(STATUS, t.team()), t.u())
                .andExpect(jsonPath("$.summary.totalsHidden").value(false))
                .andExpect(jsonPath("$.summary.quizCount").value(14));
    }

    @Test
    void 이슈454_AC2_SUMMARY가_DETAIL로_바꾸면_합계를_보인다() throws Exception {
        Ac1 t = ac1Team("44");
        shareLevel(t.team(), t.s(), "DETAIL");

        perform(get(STATUS, t.team()), t.u())
                .andExpect(jsonPath("$.summary.totalsHidden").value(false))
                .andExpect(jsonPath("$.summary.quizCount").value(9))
                .andExpect(jsonPath("$.summary.reviewDoneRate").value(60));
        // 보는 사람이 HIDDEN이어도 자기 값은 합계에 들지 않는다
        perform(get(STATUS, t.team()), t.h())
                .andExpect(jsonPath("$.summary.totalsHidden").value(false))
                .andExpect(jsonPath("$.summary.quizCount").value(9));
    }

    @Test
    void AC1_복습_계획이_없으면_완료율은_null이다() throws Exception {
        long u = insertUser("wp10solo1");
        long team = insertTeam(u, "팀", "TEAM0S02", BASE);

        perform(get(STATUS, team), u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.reviewDue").value(0))
                .andExpect(jsonPath("$.summary.reviewDoneRate").value(nullValue()));
    }

    @Test
    void AC2_멤버_행은_팀장_다음_가입_순이고_합계만_비공개_행은_개인_값이_null이다() throws Exception {
        Ac1 t = ac1Team("03");

        perform(get(STATUS, t.team()), t.u())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members", hasSize(4)))
                .andExpect(
                        jsonPath("$.members[*].userId")
                                .value(
                                        contains(
                                                (int) t.u(),
                                                (int) t.v(),
                                                (int) t.s(),
                                                (int) t.h())))
                .andExpect(
                        jsonPath("$.members[*].role")
                                .value(contains("OWNER", "MEMBER", "MEMBER", "MEMBER")))
                .andExpect(
                        jsonPath("$.members[*].shareLevel")
                                .value(contains("DETAIL", "DETAIL", "SUMMARY", "HIDDEN")))
                .andExpect(jsonPath("$.members[*].me").value(contains(true, false, false, false)))
                .andExpect(jsonPath("$.members[0].nickname").value("wp10u03"))
                .andExpect(jsonPath("$.members[0].lastStudyDate").value("2026-12-07"))
                .andExpect(jsonPath("$.members[0].quizCount").value(3))
                .andExpect(jsonPath("$.members[0].reviewCount").value(1))
                .andExpect(jsonPath("$.members[0].interviewAnswerCount").value(2))
                .andExpect(jsonPath("$.members[1].lastStudyDate").value("2026-12-06"))
                .andExpect(jsonPath("$.members[1].quizCount").value(2))
                .andExpect(jsonPath("$.members[1].reviewCount").value(0))
                .andExpect(jsonPath("$.members[1].interviewAnswerCount").value(0))
                .andExpect(jsonPath("$.members[2].lastStudyDate").value(nullValue()))
                .andExpect(jsonPath("$.members[2].quizCount").value(nullValue()))
                .andExpect(jsonPath("$.members[2].reviewCount").value(nullValue()))
                .andExpect(jsonPath("$.members[2].interviewAnswerCount").value(nullValue()))
                .andExpect(jsonPath("$.members[3].quizCount").value(nullValue()))
                .andExpect(jsonPath("$.members[3].lastStudyDate").value(nullValue()))
                .andExpect(jsonPath("$.members[0].ownedPaths", hasSize(0)));
    }

    @Test
    void AC2_숨김_멤버가_요청하면_자기_행은_값이_보인다() throws Exception {
        Ac1 t = ac1Team("04");

        perform(get(STATUS, t.team()), t.h())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[3].me").value(true))
                .andExpect(jsonPath("$.members[3].quizCount").value(5))
                .andExpect(jsonPath("$.members[3].lastStudyDate").value("2026-12-08"))
                .andExpect(jsonPath("$.members[2].quizCount").value(nullValue()))
                // 본인이 숨김이어도 합계에서는 빠진다 (U·V DETAIL, S SUMMARY 하나라 숨긴 합계, #454)
                .andExpect(jsonPath("$.summary.totalsHidden").value(true))
                .andExpect(jsonPath("$.summary.countedMemberCount").value(3));
    }

    @Test
    void AC3_30일이면_30일_기준으로_다시_센다() throws Exception {
        Ac1 t = ac1Team("05");
        // #454: SUMMARY가 S 하나면 합계를 숨기므로 합을 보는 테스트는 S를 DETAIL로 둔다 (합은 같다)
        shareLevel(t.team(), t.s(), "DETAIL");

        perform(get(STATUS, t.team()).param("days", "30"), t.u())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(30))
                .andExpect(jsonPath("$.from").value("2026-11-09"))
                .andExpect(jsonPath("$.summary.quizCount").value(18))
                .andExpect(jsonPath("$.summary.analysisCount").value(2))
                .andExpect(jsonPath("$.summary.reviewDue").value(6))
                .andExpect(jsonPath("$.summary.reviewDoneRate").value(50))
                .andExpect(jsonPath("$.members[0].quizCount").value(12))
                .andExpect(jsonPath("$.members[0].interviewAnswerCount").value(3));
    }

    @Test
    void AC3_기간이_7_30_밖이면_400_멤버가_아니면_404_로그인_안_했으면_401() throws Exception {
        long u = insertUser("wp10ac3u");
        long outsider = insertUser("wp10ac3x");
        long team = insertTeam(u, "팀", "TEAM0S06", BASE);

        for (String days : new String[] {"0", "14", "abc"}) {
            perform(get(STATUS, team).param("days", days), u)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"))
                    .andExpect(jsonPath("$.details.days").exists());
        }
        perform(get(STATUS, team), outsider)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        perform(get(STATUS, 999_999_999L), u)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        // 멤버가 아니면 형식 검증보다 404가 먼저다
        perform(get(STATUS, team).param("days", "14"), outsider)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        perform(get(STATUS, team), (Long) null).andExpect(status().isUnauthorized());
    }

    /** AC4 팀 프로젝트: U·V·S·H 모두 참여, 담당 U backend/team, V backend/team·frontend, S docs. */
    private record Ac4(long team, long project, long u, long v, long s, long h) {}

    /** 기준 분석과 퀴즈를 만들고 풀이한다. pathsAndCorrect: 파일 경로, 정답 여부 쌍. */
    private void solve(long userId, Object... pathsAndCorrect) {
        long analysisId = urlAnalysis(userId, URL, "JUNIOR", "DONE", BASE);
        long quizId = insertQuiz(analysisId);
        java.util.Map<Long, Boolean> result = new java.util.LinkedHashMap<>();
        java.util.Map<String, Long> files = new java.util.HashMap<>();
        for (int i = 0; i < pathsAndCorrect.length; i += 2) {
            String path = (String) pathsAndCorrect[i];
            long fileId = files.computeIfAbsent(path, p -> insertFile(analysisId, p, "backend"));
            long q = question(quizId, analysisId, fileId, "wp10-" + userId + "-" + i);
            result.put(q, (Boolean) pathsAndCorrect[i + 1]);
        }
        insertAttempt(quizId, userId, at(12, 7), result);
    }

    private Ac4 ac4Team(String code) {
        long u = insertUser("wp10pu" + code);
        long v = insertUser("wp10pv" + code);
        long s = insertUser("wp10ps" + code);
        long h = insertUser("wp10ph" + code);
        long team = insertTeam(u, "팀", "TEAM0P" + code, BASE);
        addMember(team, v, BASE.plusHours(1));
        addMember(team, s, BASE.plusHours(2));
        addMember(team, h, BASE.plusHours(3));
        // 기본 공개 수준은 SUMMARY라 Given대로 U·V를 DETAIL로 둔다
        shareLevel(team, u, "DETAIL");
        shareLevel(team, v, "DETAIL");
        shareLevel(team, s, "SUMMARY");
        shareLevel(team, h, "HIDDEN");
        long project = insertTeamProject(team, u, URL, BASE);
        for (long m : new long[] {u, v, s, h}) {
            participate(project, m);
        }
        own(project, u, "backend/team");
        own(project, v, "backend/team", "frontend");
        own(project, s, "docs");

        String a = "backend/team/A.java";
        String b = "backend/team/sub/B.java";
        // U: backend/team 2/2 = 100%, 담당 밖 문항 1개 틀림
        solve(u, a, true, b, true, "src/Other.java", false);
        // V: backend/team 1/2 = 50%, frontend 1/1
        solve(v, a, true, b, false, "frontend/App.vue", true);
        // S: backend/team 4/5 = 80% (합계만 공개라 이름 없이 센다)
        solve(s, a, true, a, true, b, true, b, true, a, false);
        // H: backend/team 100%지만 숨김이라 세지 않는다
        solve(h, a, true);
        return new Ac4(team, project, u, v, s, h);
    }

    @Test
    void AC4_프로젝트를_고르면_폴더마다_담당자와_이해한_팀원_수를_준다() throws Exception {
        Ac4 t = ac4Team("01");

        perform(get(STATUS, t.team()).param("projectId", String.valueOf(t.project())), t.u())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value((int) t.project()))
                .andExpect(
                        jsonPath("$.map.folders[*].path")
                                .value(contains("backend/team", "docs", "frontend")))
                .andExpect(
                        jsonPath("$.map.folders[0].owners[*].userId")
                                .value(contains((int) t.u(), (int) t.v())))
                .andExpect(jsonPath("$.map.folders[0].owners[0].nickname").value("wp10pu01"))
                // #454: U가 보면 U·V(DETAIL)를 뺀 SUMMARY가 S 하나라 이해한 수를 숨긴다 (이름은 그대로)
                .andExpect(jsonPath("$.map.folders[0].understoodCount").value(nullValue()))
                .andExpect(
                        jsonPath("$.map.folders[0].understoodBy[*].userId")
                                .value(contains((int) t.u())))
                .andExpect(jsonPath("$.map.folders[0].missing").value(false))
                .andExpect(jsonPath("$.map.folders[1].understoodCount").value(nullValue()))
                .andExpect(jsonPath("$.map.folders[1].understoodBy", hasSize(0)))
                // S의 기준 분석에 docs 아래 파일이 없다 (AC9 규칙)
                .andExpect(jsonPath("$.map.folders[1].missing").value(true))
                .andExpect(jsonPath("$.map.folders[2].understoodCount").value(nullValue()))
                .andExpect(
                        jsonPath("$.map.folders[2].understoodBy[*].userId")
                                .value(contains((int) t.v())))
                .andExpect(jsonPath("$.map.folders[2].missing").value(false));

        // S가 보면 남은 SUMMARY가 없어 수를 보인다: backend/team은 U·S(V 50%, H 숨김 제외), frontend는 V
        perform(get(STATUS, t.team()).param("projectId", String.valueOf(t.project())), t.s())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.map.folders[0].understoodCount").value(2))
                .andExpect(
                        jsonPath("$.map.folders[0].understoodBy[*].userId")
                                .value(contains((int) t.u(), (int) t.s())))
                .andExpect(jsonPath("$.map.folders[1].understoodCount").value(0))
                .andExpect(jsonPath("$.map.folders[2].understoodCount").value(1));
    }

    @Test
    void AC5_멤버_행에_담당_폴더와_내_담당_안_만든_부분_결과가_있다() throws Exception {
        Ac4 t = ac4Team("02");

        perform(get(STATUS, t.team()).param("projectId", String.valueOf(t.project())), t.u())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[0].ownedPaths").value(contains("backend/team")))
                .andExpect(jsonPath("$.members[0].mine.correct").value(2))
                .andExpect(jsonPath("$.members[0].mine.total").value(2))
                .andExpect(jsonPath("$.members[0].notMine.correct").value(0))
                .andExpect(jsonPath("$.members[0].notMine.total").value(1))
                .andExpect(
                        jsonPath("$.members[1].ownedPaths")
                                .value(contains("backend/team", "frontend")))
                .andExpect(jsonPath("$.members[1].mine.correct").value(2))
                .andExpect(jsonPath("$.members[1].mine.total").value(3))
                .andExpect(jsonPath("$.members[2].ownedPaths").value(contains("docs")))
                .andExpect(jsonPath("$.members[2].mine").value(nullValue()))
                .andExpect(jsonPath("$.members[2].notMine").value(nullValue()))
                .andExpect(jsonPath("$.members[3].mine").value(nullValue()))
                .andExpect(jsonPath("$.projects", hasSize(1)))
                .andExpect(jsonPath("$.projects[0].id").value((int) t.project()))
                .andExpect(jsonPath("$.projects[0].name").value("study-mate"));

        perform(get(STATUS, t.team()), t.u())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(nullValue()))
                .andExpect(jsonPath("$.map").value(nullValue()))
                .andExpect(jsonPath("$.members[0].mine").value(nullValue()))
                .andExpect(jsonPath("$.members[0].notMine").value(nullValue()))
                .andExpect(jsonPath("$.projects", hasSize(1)));
    }

    @Test
    void AC6_다른_팀이나_없는_프로젝트는_404_TEAM_016_1_미만은_400() throws Exception {
        Ac4 t = ac4Team("03");
        long other = insertUser("wp10other");
        long otherTeam = insertTeam(other, "남의팀", "TEAM0P04", BASE);
        long otherProject = insertTeamProject(otherTeam, other, URL, BASE);

        for (long projectId : new long[] {otherProject, 999_999_999L}) {
            perform(get(STATUS, t.team()).param("projectId", String.valueOf(projectId)), t.u())
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("TEAM_016"));
        }
        perform(get(STATUS, t.team()).param("projectId", "0"), t.u())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.projectId").exists());
    }

    @Test
    void AC7_멤버가_1명인_팀도_200이고_지도를_계산한다() throws Exception {
        long u = insertUser("wp10alone");
        long team = insertTeam(u, "팀", "TEAM0S07", BASE);
        long project = insertTeamProject(team, u, URL, BASE);
        participate(project, u);
        own(project, u, "backend/team");
        solve(u, "backend/team/A.java", true);

        perform(get(STATUS, team).param("projectId", String.valueOf(project)), u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].me").value(true))
                .andExpect(jsonPath("$.map.folders", hasSize(1)))
                .andExpect(jsonPath("$.map.folders[0].understoodCount").value(1));
    }

    // ── 나중: 멤버 상세 서랍 (AC27) ──

    private static final String MEMBER_STATUS = "/api/teams/{id}/members/{userId}/status";

    /** 개념 c에 연결된 문항 (같은 개념을 여러 문항이 쓴다). */
    private long conceptQuestion(long quizId, Long conceptId) {
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices, answer_index,"
                        + " explanation) VALUES (?, ?, '질문', '[\"a\", \"b\", \"c\", \"d\"]', 0,"
                        + " '해설')",
                quizId,
                conceptId);
        return lastId();
    }

    @Test
    void WP10_AC27_DETAIL_멤버의_최근_4주_주별_정답과_약한_개념_3개를_준다() throws Exception {
        long u = insertUser("wp10du27");
        long x = insertUser("wp10dx27");
        long team = insertTeam(u, "팀", "TEAM0D27", BASE);
        addMember(team, x, BASE.plusHours(1));
        shareLevel(team, x, "DETAIL");
        long quiz = insertQuiz(zipAnalysis(x, "DONE", at(11, 10), false));
        long c1 = insertConcept("d27-c1");
        long c2 = insertConcept("d27-c2");
        long c3 = insertConcept("d27-c3");
        long c4 = insertConcept("d27-c4");
        long c5 = insertConcept("d27-c5");
        long q1 = conceptQuestion(quiz, c1);
        long q2 = conceptQuestion(quiz, c2);
        long q3 = conceptQuestion(quiz, c3);
        long q4 = conceptQuestion(quiz, c4);
        long q5 = conceptQuestion(quiz, c5);
        long qNone = conceptQuestion(quiz, null);

        // 창 밖 (11-15 일요일 23:59): 세지 않는다
        insertAttempt(
                quiz, x, LocalDateTime.of(2026, 11, 15, 23, 59), answers(q1, false, q5, false));
        // 1주(11-16 월 00:00): 1/2
        insertAttempt(quiz, x, LocalDateTime.of(2026, 11, 16, 0, 0), answers(q1, false, q2, true));
        // 2주(11-23~11-29): 없음
        // 3주(11-30~12-06): 2/5 (개념 없는 문항도 정답 수에는 센다)
        insertAttempt(
                quiz,
                x,
                LocalDateTime.of(2026, 12, 6, 23, 0),
                answers(q1, false, q3, false, q4, false, q2, true, qNone, true));
        // 4주(12-07~, 오늘 12-08): 0/3
        insertAttempt(
                quiz,
                x,
                LocalDateTime.of(2026, 12, 8, 8, 0),
                answers(q3, false, q4, false, q5, false));

        perform(get(MEMBER_STATUS, team, x), u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeks", hasSize(4)))
                .andExpect(jsonPath("$.weeks[0].from").value("2026-11-16"))
                .andExpect(jsonPath("$.weeks[0].to").value("2026-11-22"))
                .andExpect(jsonPath("$.weeks[0].correct").value(1))
                .andExpect(jsonPath("$.weeks[0].total").value(2))
                .andExpect(jsonPath("$.weeks[1].from").value("2026-11-23"))
                .andExpect(jsonPath("$.weeks[1].correct").value(0))
                .andExpect(jsonPath("$.weeks[1].total").value(0))
                .andExpect(jsonPath("$.weeks[2].correct").value(2))
                .andExpect(jsonPath("$.weeks[2].total").value(5))
                .andExpect(jsonPath("$.weeks[3].from").value("2026-12-07"))
                .andExpect(jsonPath("$.weeks[3].to").value("2026-12-13"))
                .andExpect(jsonPath("$.weeks[3].correct").value(0))
                .andExpect(jsonPath("$.weeks[3].total").value(3))
                // 오답 c1 2·c3 2·c4 2·c5 1(창 밖 1은 빼고) → 많은 순, 같으면 conceptId 순으로 3개
                .andExpect(jsonPath("$.weakConcepts", hasSize(3)))
                .andExpect(jsonPath("$.weakConcepts[0].conceptId").value(c1))
                .andExpect(jsonPath("$.weakConcepts[0].name").value("t1a-test-d27-c1"))
                .andExpect(jsonPath("$.weakConcepts[0].wrong").value(2))
                .andExpect(jsonPath("$.weakConcepts[1].conceptId").value(c3))
                .andExpect(jsonPath("$.weakConcepts[2].conceptId").value(c4));
    }

    @Test
    void WP10_AC27_공개되지_않은_개념은_약한_개념에서_뺀다() throws Exception {
        long u = insertUser("wp10du27c");
        long x = insertUser("wp10dx27c");
        long team = insertTeam(u, "팀", "TEAM0D29", BASE);
        addMember(team, x, BASE.plusHours(1));
        shareLevel(team, x, "DETAIL");
        long quiz = insertQuiz(zipAnalysis(x, "DONE", at(11, 10), false));
        long draft = insertConcept("d27c-draft");
        long hidden = insertConcept("d27c-hidden");
        long open = insertConcept("d27c-open");
        jdbc.update("UPDATE concepts SET status = 'DRAFT' WHERE id = ?", draft);
        jdbc.update("UPDATE concepts SET status = 'HIDDEN' WHERE id = ?", hidden);
        long qd = conceptQuestion(quiz, draft);
        long qh = conceptQuestion(quiz, hidden);
        long qo = conceptQuestion(quiz, open);
        insertAttempt(
                quiz,
                x,
                LocalDateTime.of(2026, 12, 7, 9, 0),
                answers(qd, false, qh, false, qo, false));
        insertAttempt(quiz, x, LocalDateTime.of(2026, 12, 7, 10, 0), answers(qd, false, qh, false));

        // 초안·숨김 카드는 SC-10이 404라 링크를 걸 수 없다 (통계와 같이 PUBLISHED만)
        perform(get(MEMBER_STATUS, team, x), u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeks[3].total").value(5))
                .andExpect(jsonPath("$.weakConcepts", hasSize(1)))
                .andExpect(jsonPath("$.weakConcepts[0].conceptId").value(open));
    }

    @Test
    void WP10_AC27_비공개_멤버는_본인만_보고_남은_403_팀원이_아니면_404() throws Exception {
        long u = insertUser("wp10du27b");
        long s = insertUser("wp10ds27b");
        long h = insertUser("wp10dh27b");
        long outsider = insertUser("wp10do27b");
        long team = insertTeam(u, "팀", "TEAM0D28", BASE);
        addMember(team, s, BASE.plusHours(1));
        addMember(team, h, BASE.plusHours(2));
        shareLevel(team, s, "SUMMARY");
        shareLevel(team, h, "HIDDEN");

        for (long target : new long[] {s, h}) {
            perform(get(MEMBER_STATUS, team, target), u)
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("TEAM_023"))
                    .andExpect(jsonPath("$.message").value("이 팀원은 자세한 현황을 공개하지 않았어요."));
        }
        perform(get(MEMBER_STATUS, team, s), s)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeks", hasSize(4)))
                .andExpect(jsonPath("$.weakConcepts", hasSize(0)));
        perform(get(MEMBER_STATUS, team, outsider), u)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_005"));
        perform(get(MEMBER_STATUS, team, u), outsider)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
    }
}
