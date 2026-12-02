package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestProjects;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** T-1a 팀 프로젝트 API (docs/specs/T-1a-team-project.md AC1~AC9, AC11). */
class TeamProjectApiTest extends TeamTestSupport {

    private static final String PROJECTS = "/api/teams/{id}/projects";
    private static final String PROJECT = "/api/teams/{id}/projects/{projectId}";
    private static final String OWNERSHIP = "/api/teams/{id}/projects/{projectId}/ownership";
    private static final String URL = "https://github.com/demo/study-mate";
    private static final String PASSWORD = "vibe1234";

    @Autowired private PasswordEncoder passwordEncoder;

    // ── 데이터 준비 ──

    private long insertTeamProject(long teamId, long creatorId, String url, LocalDateTime at) {
        jdbc.update(
                "INSERT INTO team_projects (team_id, source_url, name, created_by, created_at)"
                        + " VALUES (?, ?, SUBSTRING_INDEX(?, '/', -1), ?, ?)",
                teamId,
                url,
                url,
                creatorId,
                at);
        return lastId();
    }

    private void own(long teamProjectId, long userId, String... paths) {
        for (int i = 0; i < paths.length; i++) {
            jdbc.update(
                    "INSERT INTO team_project_ownerships (team_project_id, user_id, position, path)"
                            + " VALUES (?, ?, ?, ?)",
                    teamProjectId,
                    userId,
                    i,
                    paths[i]);
        }
    }

    private List<String> ownedPaths(long teamProjectId, long userId) {
        return jdbc.queryForList(
                "SELECT path FROM team_project_ownerships WHERE team_project_id = ? AND user_id = ?"
                        + " ORDER BY position",
                String.class,
                teamProjectId,
                userId);
    }

    /** 저장소 주소 분석. 같은 주소면 그 회원의 저장소 프로젝트에 붙는다. */
    private long urlAnalysis(
            long userId, String url, String level, String status, LocalDateTime at) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, source_url, project_name,"
                        + " title, level, status, progress, created_at) VALUES (?, ?, 'URL', ?,"
                        + " 'study-mate', 'study-mate', ?, ?, 100, ?)",
                userId,
                TestProjects.url(jdbc, userId, url),
                url,
                level,
                status,
                at);
        return lastId();
    }

    private void attachVersion(long analysisId, int number) {
        long projectId =
                jdbc.queryForObject(
                        "SELECT project_id FROM analyses WHERE id = ?", Long.class, analysisId);
        jdbc.update(
                "INSERT INTO project_versions (project_id, number) VALUES (?, ?)",
                projectId,
                number);
        jdbc.update(
                "UPDATE analyses SET project_version_id = ? WHERE id = ?", lastId(), analysisId);
    }

    private long insertFile(long analysisId, String path, String layer) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content) VALUES (?, ?, ?,"
                        + " 'code')",
                analysisId,
                path,
                layer);
        return lastId();
    }

    private long insertConcept(String name) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'security', 'JUNIOR', '요약', 'PUBLISHED', 'SEED')",
                "t1a-test-" + name);
        return lastId();
    }

    /** 파일에 연결된 개념의 문항. fileId가 null이면 개념 없는 문항. */
    private long question(long quizId, long analysisId, Long fileId, String conceptName) {
        Long conceptId = null;
        if (fileId != null) {
            conceptId = insertConcept(conceptName);
            jdbc.update(
                    "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id) VALUES (?,"
                            + " ?, ?)",
                    analysisId,
                    conceptId,
                    fileId);
        }
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices, answer_index,"
                        + " explanation) VALUES (?, ?, '질문', '[\"a\", \"b\", \"c\", \"d\"]', 0,"
                        + " '해설')",
                quizId,
                conceptId);
        return lastId();
    }

    private long insertQuiz(long analysisId) {
        jdbc.update(
                "INSERT INTO quizzes (analysis_id, created_at) VALUES (?, ?)", analysisId, BASE);
        return lastId();
    }

    private long insertAttempt(
            long quizId, long userId, LocalDateTime at, Map<Long, Boolean> correctByQuestion) {
        int score = (int) correctByQuestion.values().stream().filter(c -> c).count();
        jdbc.update(
                "INSERT INTO quiz_attempts (quiz_id, user_id, score, total, created_at) VALUES (?,"
                        + " ?, ?, ?, ?)",
                quizId,
                userId,
                score,
                correctByQuestion.size(),
                at);
        long attemptId = lastId();
        correctByQuestion.forEach(
                (questionId, correct) ->
                        jdbc.update(
                                "INSERT INTO quiz_answers (attempt_id, question_id,"
                                        + " selected_index, is_correct) VALUES (?, ?, ?, ?)",
                                attemptId,
                                questionId,
                                correct ? 0 : 1,
                                correct));
        return attemptId;
    }

    private static Map<Long, Boolean> answers(Object... pairs) {
        Map<Long, Boolean> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((Long) pairs[i], (Boolean) pairs[i + 1]);
        }
        return map;
    }

    private int teamProjectCount(long teamId) {
        return count("SELECT COUNT(*) FROM team_projects WHERE team_id = ?", teamId);
    }

    private static String urlJson(String url) {
        return url == null ? "{}" : "{\"sourceUrl\":\"" + url + "\"}";
    }

    // ── AC1 ──

    @Test
    void AC1_팀장이_저장소를_등록하면_정규화한_주소로_201을_받는다() throws Exception {
        long u = insertUser("t1au");
        long x = insertUser("t1ax");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        long team2 = insertTeam(x, "팀2", "TEAM0002", BASE);
        addMember(team2, u, BASE);
        jdbc.update(
                "UPDATE team_members SET role = 'OWNER' WHERE team_id = ? AND user_id = ?",
                team2,
                u);

        perform(post(PROJECTS, team), u, urlJson("https://github.com/Demo/study-mate.git"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("study-mate"))
                .andExpect(jsonPath("$.sourceUrl").value("https://github.com/Demo/study-mate"))
                .andExpect(jsonPath("$.createdAt", endsWith("+09:00")));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT source_url FROM team_projects WHERE team_id = ?",
                                String.class,
                                team))
                .isEqualTo("https://github.com/Demo/study-mate");

        perform(post(PROJECTS, team2), u, urlJson(URL)).andExpect(status().isCreated());
        assertThat(teamProjectCount(team2)).isEqualTo(1);
    }

    // ── AC2 ──

    @Test
    void AC2_주소가_없거나_지원하지_않으면_400_COMMON_400() throws Exception {
        long u = insertUser("t1au");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);

        for (String body :
                List.of(
                        urlJson(null),
                        urlJson(""),
                        urlJson("https://gitlab.example.com/a/b"),
                        urlJson("https://github.com/demo/study-mate/tree/main/src"))) {
            perform(post(PROJECTS, team), u, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"))
                    .andExpect(jsonPath("$.details.sourceUrl").isString());
        }
        assertThat(teamProjectCount(team)).isZero();
    }

    @Test
    void AC2_같은_정규화_주소가_있으면_409_TEAM_014_3개면_409_TEAM_015() throws Exception {
        long u = insertUser("t1au");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        insertTeamProject(team, u, URL, BASE);

        perform(post(PROJECTS, team), u, urlJson("https://github.com/DEMO/Study-Mate.git/"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEAM_014"));

        insertTeamProject(team, u, "https://github.com/demo/two", BASE);
        insertTeamProject(team, u, "https://github.com/demo/three", BASE);
        perform(post(PROJECTS, team), u, urlJson("https://github.com/demo/four"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEAM_015"));
        // 중복이 상한보다 먼저다
        perform(post(PROJECTS, team), u, urlJson(URL))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEAM_014"));
        assertThat(teamProjectCount(team)).isEqualTo(3);
    }

    @Test
    void AC2_팀원은_본문과_관계없이_403_멤버가_아니면_404() throws Exception {
        long u = insertUser("t1au");
        long w = insertUser("t1aw");
        long x = insertUser("t1ax");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        addMember(team, w, BASE);

        perform(post(PROJECTS, team), w, urlJson(""))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TEAM_403"));
        perform(post(PROJECTS, team), w, urlJson(URL))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TEAM_403"));
        perform(post(PROJECTS, team), x, urlJson(URL))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        perform(post(PROJECTS, 999_999L), u, urlJson(URL))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        assertThat(teamProjectCount(team)).isZero();
    }

    // ── AC3 ──

    @Test
    void AC3_멤버는_등록_최신순_목록과_분석한_지금_멤버_수를_본다() throws Exception {
        long u = insertUser("t1au");
        long v = insertUser("t1av");
        long w = insertUser("t1aw");
        long left = insertUser("t1aleft");
        long x = insertUser("t1ax");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        addMember(team, v, BASE.plusMinutes(1));
        addMember(team, w, BASE.plusMinutes(2));
        long p1 = insertTeamProject(team, u, URL, LocalDateTime.of(2026, 11, 30, 10, 0));
        long p2 =
                insertTeamProject(
                        team,
                        u,
                        "https://github.com/demo/other",
                        LocalDateTime.of(2026, 12, 1, 10, 0));
        urlAnalysis(u, URL, "BEGINNER", "DONE", BASE);
        urlAnalysis(v, URL, "SENIOR", "DONE", BASE);
        urlAnalysis(w, URL, "JUNIOR", "EXPLAINING", BASE);
        urlAnalysis(left, URL, "JUNIOR", "DONE", BASE); // 팀 밖 회원은 세지 않는다

        perform(get(PROJECTS, team), w)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(p2))
                .andExpect(jsonPath("$[1].id").value(p1))
                .andExpect(jsonPath("$[1].name").value("study-mate"))
                .andExpect(jsonPath("$[1].sourceUrl").value(URL))
                .andExpect(jsonPath("$[1].createdBy.userId").value(u))
                .andExpect(jsonPath("$[1].createdBy.nickname").value("t1au"))
                .andExpect(jsonPath("$[1].createdAt", endsWith("+09:00")))
                .andExpect(jsonPath("$[1].memberCount").value(3))
                .andExpect(jsonPath("$[1].analyzedMemberCount").value(2))
                .andExpect(jsonPath("$[0].analyzedMemberCount").value(0));

        long empty = insertTeam(x, "빈팀", "TEAM0002", BASE);
        perform(get(PROJECTS, empty), x)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        perform(get(PROJECTS, team), x)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
    }

    // ── AC4 ──

    @Test
    void AC4_팀장이_삭제하면_프로젝트와_담당_폴더만_지워진다() throws Exception {
        long u = insertUser("t1au");
        long w = insertUser("t1aw");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        addMember(team, w, BASE);
        long p = insertTeamProject(team, u, URL, BASE);
        own(p, w, "frontend/src");
        long a = urlAnalysis(w, URL, "JUNIOR", "DONE", BASE);

        perform(delete(PROJECT, team, p), w)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TEAM_403"));
        perform(delete(PROJECT, team, p), u).andExpect(status().isNoContent());

        assertThat(teamProjectCount(team)).isZero();
        assertThat(count("SELECT COUNT(*) FROM team_project_ownerships WHERE user_id = ?", w))
                .isZero();
        assertThat(count("SELECT COUNT(*) FROM analyses WHERE id = ?", a)).isEqualTo(1);
    }

    @Test
    void AC4_팀에_없는_프로젝트면_404_TEAM_016() throws Exception {
        long u = insertUser("t1au");
        long x = insertUser("t1ax");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        long other = insertTeam(x, "남의팀", "TEAM0002", BASE);
        long foreign = insertTeamProject(other, x, URL, BASE);

        for (long id : new long[] {foreign, 999_999L}) {
            perform(delete(PROJECT, team, id), u)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("TEAM_016"));
        }
        assertThat(teamProjectCount(other)).isEqualTo(1);
    }

    // ── AC5·AC6 ──

    @Test
    void AC5_팀원이_담당_폴더를_정리해_통째로_바꾼다() throws Exception {
        long u = insertUser("t1au");
        long w = insertUser("t1aw");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        addMember(team, w, BASE);
        long p = insertTeamProject(team, u, URL, BASE);
        own(p, w, "old/path");
        own(p, u, "backend");

        perform(
                        put(OWNERSHIP, team, p),
                        w,
                        "{\"paths\":[\"frontend/src/views/\", \" frontend/src/views \","
                                + " \"backend/src/main/java/com/demo/auth\"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths", hasSize(2)))
                .andExpect(jsonPath("$.paths[0]").value("frontend/src/views"))
                .andExpect(jsonPath("$.paths[1]").value("backend/src/main/java/com/demo/auth"));
        assertThat(ownedPaths(p, w))
                .containsExactly("frontend/src/views", "backend/src/main/java/com/demo/auth");
        assertThat(ownedPaths(p, u)).containsExactly("backend");

        perform(put(OWNERSHIP, team, p), w, "{\"paths\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths", hasSize(0)));
        assertThat(ownedPaths(p, w)).isEmpty();
        assertThat(ownedPaths(p, u)).containsExactly("backend");
    }

    @Test
    void AC6_본문이_잘못되면_400이고_바뀌지_않는다() throws Exception {
        long u = insertUser("t1au");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        long p = insertTeamProject(team, u, URL, BASE);
        own(p, u, "keep");
        StringBuilder eleven = new StringBuilder("{\"paths\":[");
        for (int i = 0; i < 11; i++) {
            eleven.append(i == 0 ? "" : ",").append("\"dir").append(i).append("\"");
        }
        eleven.append("]}");

        perform(put(OWNERSHIP, team, p), u, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.paths").isString());
        perform(put(OWNERSHIP, team, p), u, eleven.toString())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.paths").value("담당 폴더는 최대 10개까지 고를 수 있습니다."));
        // 정리하면 10개 이하가 되면 통과한다
        perform(put(OWNERSHIP, team, p), u, "{\"paths\":[\"a\",\"a/\",\" a \"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths", hasSize(1)));
        perform(put(OWNERSHIP, team, p), u, "{\"paths\":[\"keep\"]}").andExpect(status().isOk());

        String longPath = "a".repeat(301);
        for (String bad :
                List.of(
                        "  ", "/abs", "\\\\win", "a\\\\b", "a//b", "a/./b", "a/../b", "..",
                        longPath)) {
            perform(put(OWNERSHIP, team, p), u, "{\"paths\":[\"" + bad + "\"]}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"))
                    .andExpect(jsonPath("$.details.paths").value("폴더 경로 형식이 올바르지 않습니다."));
        }
        assertThat(ownedPaths(p, u)).containsExactly("keep");
    }

    @Test
    void AC6_없는_프로젝트는_404_TEAM_016_멤버가_아니면_404_TEAM_404() throws Exception {
        long u = insertUser("t1au");
        long x = insertUser("t1ax");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        long other = insertTeam(x, "남의팀", "TEAM0002", BASE);
        long foreign = insertTeamProject(other, x, URL, BASE);
        long p = insertTeamProject(team, u, URL, BASE);

        perform(put(OWNERSHIP, team, foreign), u, "{\"paths\":[\"a\"]}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_016"));
        perform(put(OWNERSHIP, team, p), x, "{\"paths\":[\"a\"]}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        assertThat(count("SELECT COUNT(*) FROM team_project_ownerships")).isZero();
    }

    // ── AC7 ──

    /** AC7 상황. [team, project, u, v, w, a1, attemptU] */
    private long[] ac7() {
        long u = insertUser("t1au", "BEGINNER");
        long v = insertUser("t1av", "SENIOR");
        long w = insertUser("t1aw", "JUNIOR");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        addMember(team, v, BASE.plusMinutes(1));
        addMember(team, w, BASE.plusMinutes(2));
        long p = insertTeamProject(team, u, URL, BASE);

        long a1 = urlAnalysis(u, URL, "BEGINNER", "DONE", BASE);
        attachVersion(a1, 2);
        long ctrl =
                insertFile(a1, "backend/src/main/java/com/demo/AuthController.java", "controller");
        long view = insertFile(a1, "frontend/src/views/Login.vue", "vue");
        long quiz1 = insertQuiz(a1);
        long q1 = question(quiz1, a1, ctrl, "c1");
        long q2 = question(quiz1, a1, ctrl, "c2");
        long q3 = question(quiz1, a1, view, "c3");
        long q4 = question(quiz1, a1, null, null);
        own(p, u, "frontend/src/views");
        insertAttempt(
                quiz1, u, BASE.plusHours(1), answers(q1, false, q2, false, q3, false, q4, false));
        long attemptU =
                insertAttempt(
                        quiz1,
                        u,
                        BASE.plusHours(2),
                        answers(q1, true, q2, false, q3, true, q4, true));

        long a2 = urlAnalysis(v, URL, "SENIOR", "DONE", BASE);
        long ctrl2 =
                insertFile(a2, "backend/src/main/java/com/demo/AuthController.java", "controller");
        long quiz2 = insertQuiz(a2);
        long q5 = question(quiz2, a2, ctrl2, "c5");
        insertAttempt(quiz2, v, BASE.plusHours(1), answers(q5, false));
        return new long[] {team, p, u, v, w, a1, attemptU};
    }

    @Test
    void AC7_멤버별_기준_분석의_최근_풀이로_레이어별_이해도와_내_담당을_나눈다() throws Exception {
        long[] s = ac7();
        long team = s[0], p = s[1], u = s[2], v = s[3], w = s[4], a1 = s[5], attemptU = s[6];

        perform(get(PROJECT, team, p), w)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(p))
                .andExpect(jsonPath("$.name").value("study-mate"))
                .andExpect(jsonPath("$.sourceUrl").value(URL))
                .andExpect(jsonPath("$.memberCount").value(3))
                .andExpect(jsonPath("$.analyzedMemberCount").value(2))
                .andExpect(jsonPath("$.solvedMemberCount").value(2))
                .andExpect(jsonPath("$.modules", hasSize(3)))
                .andExpect(jsonPath("$.modules[0].layer").value("controller"))
                .andExpect(jsonPath("$.modules[0].correct").value(1))
                .andExpect(jsonPath("$.modules[0].total").value(3))
                .andExpect(jsonPath("$.modules[0].correctRate").value(33))
                .andExpect(jsonPath("$.modules[1].layer").value("vue"))
                .andExpect(jsonPath("$.modules[1].correctRate").value(100))
                .andExpect(jsonPath("$.modules[2].layer").value("other"))
                .andExpect(jsonPath("$.modules[2].total").value(1))
                .andExpect(jsonPath("$.members", hasSize(3)))
                .andExpect(jsonPath("$.members[0].userId").value(u))
                .andExpect(jsonPath("$.members[0].role").value("OWNER"))
                .andExpect(jsonPath("$.members[0].analysis.analysisId").value(a1))
                .andExpect(jsonPath("$.members[0].analysis.level").value("BEGINNER"))
                .andExpect(jsonPath("$.members[0].analysis.versionNumber").value(2))
                .andExpect(jsonPath("$.members[0].analysis.createdAt", endsWith("+09:00")))
                .andExpect(jsonPath("$.members[0].hasQuiz").value(true))
                .andExpect(jsonPath("$.members[0].ownedPaths[0]").value("frontend/src/views"))
                .andExpect(jsonPath("$.members[0].lastAttempt.attemptId").value(attemptU))
                .andExpect(jsonPath("$.members[0].lastAttempt.score").value(3))
                .andExpect(jsonPath("$.members[0].lastAttempt.total").value(4))
                .andExpect(jsonPath("$.members[0].modules", hasSize(3)))
                .andExpect(jsonPath("$.members[0].modules[0].layer").value("controller"))
                .andExpect(jsonPath("$.members[0].modules[0].correct").value(1))
                .andExpect(jsonPath("$.members[0].modules[0].total").value(2))
                .andExpect(jsonPath("$.members[0].mine.correct").value(1))
                .andExpect(jsonPath("$.members[0].mine.total").value(1))
                .andExpect(jsonPath("$.members[0].notMine.correct").value(1))
                .andExpect(jsonPath("$.members[0].notMine.total").value(2))
                .andExpect(jsonPath("$.members[1].userId").value(v))
                .andExpect(jsonPath("$.members[1].analysis.level").value("SENIOR"))
                .andExpect(jsonPath("$.members[1].analysis.versionNumber", nullValue()))
                .andExpect(jsonPath("$.members[1].ownedPaths", hasSize(0)))
                .andExpect(jsonPath("$.members[1].modules[0].correct").value(0))
                .andExpect(jsonPath("$.members[1].mine", nullValue()))
                .andExpect(jsonPath("$.members[1].notMine", nullValue()))
                .andExpect(jsonPath("$.members[2].userId").value(w))
                .andExpect(jsonPath("$.members[2].analysis", nullValue()))
                .andExpect(jsonPath("$.members[2].hasQuiz").value(false))
                .andExpect(jsonPath("$.members[2].lastAttempt", nullValue()))
                .andExpect(jsonPath("$.members[2].modules", hasSize(0)))
                .andExpect(jsonPath("$.me.userId").value(w))
                .andExpect(jsonPath("$.me.analysisId", nullValue()));

        perform(get(PROJECT, team, p), u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.me.userId").value(u))
                .andExpect(jsonPath("$.me.analysisId").value(a1));
    }

    // ── AC8 ──

    @Test
    void AC8_DONE이_아니거나_삭제했거나_주소가_다른_분석은_기준이_아니다() throws Exception {
        long[] s = ac7();
        long team = s[0], p = s[1], u = s[2], a1 = s[5];
        urlAnalysis(u, URL, "JUNIOR", "EXPLAINING", BASE.plusDays(1));
        urlAnalysis(u, URL, "JUNIOR", "FAILED", BASE.plusDays(1));
        long deleted = urlAnalysis(u, URL, "JUNIOR", "DONE", BASE.plusDays(1));
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);
        urlAnalysis(u, "https://github.com/demo/other", "JUNIOR", "DONE", BASE.plusDays(1));

        perform(get(PROJECT, team, p), u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[0].analysis.analysisId").value(a1))
                .andExpect(jsonPath("$.me.analysisId").value(a1));
    }

    @Test
    void AC8_더_늦은_퀴즈_없는_DONE_분석이_기준이면_풀이가_없다() throws Exception {
        long[] s = ac7();
        long team = s[0], p = s[1], u = s[2];
        long a3 = urlAnalysis(u, URL, "JUNIOR", "DONE", BASE.plusDays(1));

        perform(get(PROJECT, team, p), u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[0].analysis.analysisId").value(a3))
                .andExpect(jsonPath("$.members[0].hasQuiz").value(false))
                .andExpect(jsonPath("$.members[0].lastAttempt", nullValue()))
                .andExpect(jsonPath("$.members[0].modules", hasSize(0)))
                .andExpect(jsonPath("$.members[0].mine", nullValue()))
                .andExpect(jsonPath("$.members[0].notMine", nullValue()))
                .andExpect(jsonPath("$.solvedMemberCount").value(1))
                .andExpect(jsonPath("$.modules", hasSize(1)))
                .andExpect(jsonPath("$.modules[0].layer").value("controller"))
                .andExpect(jsonPath("$.modules[0].total").value(1));
    }

    @Test
    void AC8_남이_푼_풀이는_세지_않고_떠난_회원은_없다() throws Exception {
        long[] s = ac7();
        long team = s[0], p = s[1], u = s[2], v = s[3], w = s[4], a1 = s[5];
        long quiz1 =
                jdbc.queryForObject("SELECT id FROM quizzes WHERE analysis_id = ?", Long.class, a1);
        long q =
                jdbc.queryForObject(
                        "SELECT MIN(id) FROM quiz_questions WHERE quiz_id = ?", Long.class, quiz1);
        // W가 U의 분석 퀴즈를 (F-20b 공유로) 풀었다 → W는 기준 분석이 없으므로 세지 않는다
        insertAttempt(quiz1, w, BASE.plusHours(3), answers(q, true));
        // V가 떠난다
        jdbc.update("DELETE FROM team_members WHERE team_id = ? AND user_id = ?", team, v);

        perform(get(PROJECT, team, p), u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(2))
                .andExpect(jsonPath("$.solvedMemberCount").value(1))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andExpect(jsonPath("$.members[1].userId").value(w))
                .andExpect(jsonPath("$.members[1].lastAttempt", nullValue()))
                .andExpect(jsonPath("$.modules[0].layer").value("controller"))
                .andExpect(jsonPath("$.modules[0].total").value(2));
    }

    @Test
    void AC8_아무도_풀지_않았거나_없는_프로젝트_멤버가_아닌_경우() throws Exception {
        long u = insertUser("t1au");
        long x = insertUser("t1ax");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        long other = insertTeam(x, "남의팀", "TEAM0002", BASE);
        long p = insertTeamProject(team, u, URL, BASE);
        long foreign = insertTeamProject(other, x, URL, BASE);
        long a = urlAnalysis(u, URL, "JUNIOR", "DONE", BASE);
        long quiz = insertQuiz(a);
        question(quiz, a, null, null);

        perform(get(PROJECT, team, p), u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solvedMemberCount").value(0))
                .andExpect(jsonPath("$.modules", hasSize(0)))
                .andExpect(jsonPath("$.members[0].hasQuiz").value(true))
                .andExpect(jsonPath("$.members[0].lastAttempt", nullValue()));
        perform(get(PROJECT, team, foreign), u)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_016"));
        perform(get(PROJECT, team, p), x)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
    }

    // ── AC9 ──

    @Test
    void AC9_탈퇴하거나_내보내면_그_팀의_담당_폴더만_지워진다() throws Exception {
        long u = insertUser("t1au");
        long x = insertUser("t1ax");
        long v = insertUser("t1av");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        long team2 = insertTeam(x, "팀2", "TEAM0002", BASE);
        addMember(team, v, BASE);
        addMember(team2, v, BASE);
        long p = insertTeamProject(team, u, URL, BASE);
        long p2 = insertTeamProject(team2, x, URL, BASE);
        own(p, v, "a");
        own(p2, v, "b");
        own(p, u, "c");

        perform(delete("/api/teams/{id}/members/me", team), v).andExpect(status().isNoContent());
        assertThat(ownedPaths(p, v)).isEmpty();
        assertThat(ownedPaths(p2, v)).containsExactly("b");
        assertThat(ownedPaths(p, u)).containsExactly("c");

        perform(delete("/api/teams/{id}/members/{userId}", team2, v), x)
                .andExpect(status().isNoContent());
        assertThat(ownedPaths(p2, v)).isEmpty();
    }

    @Test
    void AC9_팀을_삭제하면_팀_프로젝트와_담당_폴더가_모두_지워진다() throws Exception {
        long u = insertUser("t1au");
        long v = insertUser("t1av");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        addMember(team, v, BASE);
        long p = insertTeamProject(team, u, URL, BASE);
        own(p, v, "a");
        long a = urlAnalysis(v, URL, "JUNIOR", "DONE", BASE);

        perform(delete("/api/teams/{id}", team), u).andExpect(status().isNoContent());

        assertThat(teamProjectCount(team)).isZero();
        assertThat(count("SELECT COUNT(*) FROM team_project_ownerships")).isZero();
        assertThat(count("SELECT COUNT(*) FROM analyses WHERE id = ?", a)).isEqualTo(1);
    }

    @Test
    void AC9_회원_탈퇴하면_그_회원의_담당_폴더가_모두_지워진다() throws Exception {
        long u = insertUser("t1au");
        long x = insertUser("t1ax");
        long v = insertUser("t1av");
        jdbc.update(
                "UPDATE users SET password_hash = ? WHERE id = ?",
                passwordEncoder.encode(PASSWORD),
                v);
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        long team2 = insertTeam(x, "팀2", "TEAM0002", BASE);
        addMember(team, v, BASE);
        addMember(team2, v, BASE);
        long p = insertTeamProject(team, u, URL, BASE);
        long p2 = insertTeamProject(team2, x, URL, BASE);
        own(p, v, "a");
        own(p2, v, "b");
        own(p, u, "c");

        perform(
                        delete("/api/users/me")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"password\":\"" + PASSWORD + "\"}"),
                        v)
                .andExpect(status().isNoContent());

        assertThat(count("SELECT COUNT(*) FROM team_project_ownerships WHERE user_id = ?", v))
                .isZero();
        assertThat(ownedPaths(p, u)).containsExactly("c");
    }

    // ── AC11 ──

    @Test
    void AC11_토큰이_없거나_만료_탈퇴한_회원이면_새_API가_401이다() throws Exception {
        long u = insertUser("t1au");
        long gone = insertUser("t1agone");
        long team = insertTeam(u, "팀", "TEAM0001", BASE);
        addMember(team, gone, BASE);
        long p = insertTeamProject(team, u, URL, BASE);
        withdraw(gone);

        List<Supplier<MockHttpServletRequestBuilder>> requests =
                List.of(
                        () ->
                                post(PROJECTS, team)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(urlJson("https://github.com/demo/x")),
                        () -> get(PROJECTS, team),
                        () -> get(PROJECT, team, p),
                        () -> delete(PROJECT, team, p),
                        () ->
                                put(OWNERSHIP, team, p)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"paths\":[\"a\"]}"));
        for (String auth : new String[] {null, expiredBearer(u), "Bearer broken", bearer(gone)}) {
            for (Supplier<MockHttpServletRequestBuilder> request : requests) {
                perform(request.get(), auth, null)
                        .andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.code").value("AUTH_401"));
            }
        }
        assertThat(teamProjectCount(team)).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM team_project_ownerships")).isZero();
    }
}
