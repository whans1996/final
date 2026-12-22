package com.vibenote.team;

/**
 * FR-1h 팀 히트맵·레이더·작성 × 이해 테스트의 데이터 준비. 세 사람(팀장 X, 팀원 M·N)이 같은 저장소를 분석하고 참여를 켠 팀을 만든다.
 *
 * <p>파일: 인증 컨트롤러({@link #AUTH_CONTROLLER}, 모듈 {@link #AUTH_MODULE}), 회원 매퍼({@link #USER_MAPPER}),
 * 로그인 화면({@link #LOGIN_VIEW}). 문항: 컨트롤러 파일 + spring 개념(BE), 화면 파일 + vue 개념(FE).
 */
abstract class TeamInsightTestSupport extends TeamProjectTestSupport {

    protected static final String AUTH_CONTROLLER =
            "backend/src/main/java/com/demo/auth/AuthController.java";
    protected static final String AUTH_MODULE = "backend/src/main/java/com/demo/auth";
    protected static final String USER_MAPPER =
            "backend/src/main/java/com/demo/user/UserMapper.java";
    protected static final String USER_MODULE = "backend/src/main/java/com/demo/user";
    protected static final String LOGIN_VIEW = "frontend/src/views/LoginView.vue";
    protected static final String VIEW_MODULE = "frontend/src/views";

    /** 한 사람의 기준 분석. */
    protected record Base(
            long userId,
            long analysisId,
            long quizId,
            long controllerFile,
            long mapperFile,
            long viewFile,
            long beQuestion,
            long feQuestion,
            long flowUnitId) {}

    /** 팀과 세 사람. */
    protected record Scenario(
            long team, long project, long x, long m, long n, Base bx, Base bm, Base bn) {}

    private static int seq;

    /** X(팀장)·M·N이 모두 분석·참여. 공개 수준은 기본(SUMMARY). 풀이·설명은 각 테스트가 넣는다. */
    protected Scenario scenario(String tag, String url) {
        int s = ++seq;
        long x = insertUser("fr1h" + tag + "x" + s, "JUNIOR");
        long m = insertUser("fr1h" + tag + "m" + s, "JUNIOR");
        long n = insertUser("fr1h" + tag + "n" + s, "JUNIOR");
        long team = insertTeam(x, "팀", code(tag, s), BASE);
        addMember(team, m, BASE.plusMinutes(1));
        addMember(team, n, BASE.plusMinutes(2));
        long project = insertTeamProject(team, x, url, BASE);
        Base bx = base(x, url, tag + s + "x");
        Base bm = base(m, url, tag + s + "m");
        Base bn = base(n, url, tag + s + "n");
        participate(project, x);
        participate(project, m);
        participate(project, n);
        return new Scenario(team, project, x, m, n, bx, bm, bn);
    }

    private static String code(String tag, int s) {
        String raw = ("H" + tag.toUpperCase() + "00000000").replaceAll("[^A-Z0-9]", "");
        String suffix = String.format("%03d", s % 1000);
        return raw.substring(0, 5) + suffix;
    }

    protected Base base(long userId, String url, String key) {
        long a = urlAnalysis(userId, url, "JUNIOR", "DONE", BASE.plusHours(1));
        long controller = insertFile(a, AUTH_CONTROLLER, "controller");
        long mapper = insertFile(a, USER_MAPPER, "mapper");
        long view = insertFile(a, LOGIN_VIEW, "vue");
        long quiz = insertQuiz(a);
        long be = categoryQuestion(quiz, a, controller, key + "be", "spring");
        long fe = categoryQuestion(quiz, a, view, key + "fe", "vue");
        long unit =
                flowUnit(
                        a,
                        1,
                        "로그인",
                        controller,
                        AUTH_CONTROLLER,
                        "controller",
                        mapper,
                        USER_MAPPER,
                        "mapper");
        return new Base(userId, a, quiz, controller, mapper, view, be, fe, unit);
    }

    protected long categoryQuestion(
            long quizId, long analysisId, long fileId, String conceptName, String category) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, ?, 'JUNIOR', '요약', 'PUBLISHED', 'SEED')",
                "fr1h-test-" + conceptName,
                category);
        long conceptId = lastId();
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id) VALUES (?, ?, ?)",
                analysisId,
                conceptId,
                fileId);
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices, answer_index,"
                        + " explanation) VALUES (?, ?, '질문', '[\"a\", \"b\", \"c\", \"d\"]', 0,"
                        + " '해설')",
                quizId,
                conceptId);
        return lastId();
    }

    /** 흐름 확인 문항 (FR-1d): 개념 없이 그 단원의 그 단계로 잇는다. */
    protected long flowQuestion(long quizId, long flowUnitId, int stepOrder) {
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices, answer_index,"
                        + " explanation, origin, flow_unit_id, step_order) VALUES (?, NULL, '질문',"
                        + " '[\"a\", \"b\", \"c\", \"d\"]', 0, '해설', 'FLOW', ?, ?)",
                quizId,
                flowUnitId,
                stepOrder);
        return lastId();
    }

    /** 단계 두 개짜리 흐름 단원 (파일 ID·경로·층). */
    protected long flowUnit(
            long analysisId,
            int no,
            String title,
            long file1,
            String path1,
            String layer1,
            long file2,
            String path2,
            String layer2) {
        String steps =
                "[{\"order\":1,\"layer\":\"%s\",\"fileId\":%d,\"path\":\"%s\",\"symbol\":\"a\",\"startLine\":1,\"endLine\":2,\"sentence\":\"s\",\"why\":\"w\",\"grounded\":true},"
                                .formatted(layer1, file1, path1)
                        + "{\"order\":2,\"layer\":\"%s\",\"fileId\":%d,\"path\":\"%s\",\"symbol\":\"b\",\"startLine\":1,\"endLine\":2,\"sentence\":\"s\",\"why\":\"w\",\"grounded\":true}]"
                                .formatted(layer2, file2, path2);
        jdbc.update(
                "INSERT INTO analysis_flow_units (analysis_id, no, method, path, title, steps,"
                        + " grounded, created_at) VALUES (?, ?, 'POST', '/api/login', ?, ?, 1, ?)",
                analysisId,
                no,
                title,
                steps,
                BASE);
        return lastId();
    }

    /** 흐름 단원 설명 판정 (DONE). */
    protected void explain(Base b, boolean passed) {
        explainAt(b, passed, BASE.plusHours(3));
    }

    protected void explainAt(Base b, boolean passed, java.time.LocalDateTime at) {
        jdbc.update(
                "INSERT INTO self_explanations (user_id, analysis_id, flow_unit_id, level, text,"
                    + " status, passed, requested_at) VALUES (?, ?, ?, 'JUNIOR', '설명', 'DONE', ?,"
                    + " ?)",
                b.userId(),
                b.analysisId(),
                b.flowUnitId(),
                passed,
                at);
    }

    /** 기준 분석 퀴즈 풀이 (BE·FE 문항 정오). */
    protected void solve(Base b, boolean be, boolean fe) {
        insertAttempt(
                b.quizId(),
                b.userId(),
                BASE.plusHours(2),
                answers(b.beQuestion(), be, b.feQuestion(), fe));
    }

    protected void careerGoal(long userId, String jobRole) {
        jdbc.update(
                "INSERT INTO user_career_goal (user_id, job_role) VALUES (?, ?)"
                        + " ON DUPLICATE KEY UPDATE job_role = VALUES(job_role)",
                userId,
                jobRole);
    }

    /** 분석이 그 파일에 정한 모듈 (AX-1 전체 해설). */
    protected void moduleKey(long fileId, String moduleKey) {
        jdbc.update("UPDATE analysis_files SET module_key = ? WHERE id = ?", moduleKey, fileId);
    }

    protected void githubLogin(long teamProjectId, long userId, String login) {
        jdbc.update(
                "UPDATE team_project_participants SET github_login = ? WHERE team_project_id = ?"
                        + " AND user_id = ?",
                login,
                teamProjectId,
                userId);
    }

    protected void author(
            long teamProjectId,
            String path,
            Long userId,
            String login,
            int commits,
            boolean confirmed) {
        jdbc.update(
                "INSERT INTO team_file_authors (team_project_id, path, github_login, user_id,"
                        + " commits, fetched_at, confirmed) VALUES (?, ?, ?, ?, ?, ?, ?)",
                teamProjectId,
                path,
                login,
                userId,
                commits,
                confirmed ? null : BASE,
                confirmed);
    }
}
