package com.vibenote.team;

import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** T-1a 팀 프로젝트 테스트의 데이터 준비 (TeamProjectApiTest에서 옮김, WP-1 참여·공개 수준 테스트가 함께 쓴다). */
abstract class TeamProjectTestSupport extends TeamTestSupport {

    protected static final String PROJECTS = "/api/teams/{id}/projects";
    protected static final String PROJECT = "/api/teams/{id}/projects/{projectId}";
    protected static final String OWNERSHIP = "/api/teams/{id}/projects/{projectId}/ownership";
    protected static final String URL = "https://github.com/demo/study-mate";

    // ── 데이터 준비 ──

    protected long insertTeamProject(long teamId, long creatorId, String url, LocalDateTime at) {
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

    protected void own(long teamProjectId, long userId, String... paths) {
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

    protected List<String> ownedPaths(long teamProjectId, long userId) {
        return jdbc.queryForList(
                "SELECT path FROM team_project_ownerships WHERE team_project_id = ? AND user_id = ?"
                        + " ORDER BY position",
                String.class,
                teamProjectId,
                userId);
    }

    /** 저장소 주소 분석. 같은 주소면 그 회원의 저장소 프로젝트에 붙는다. */
    protected long urlAnalysis(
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

    protected void attachVersion(long analysisId, int number) {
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

    protected long insertFile(long analysisId, String path, String layer) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash) VALUES (?, ?,"
                        + " ?, SHA2(?, 256))",
                analysisId,
                path,
                layer,
                TestBlobs.put(jdbc, "code"));
        return lastId();
    }

    protected long insertConcept(String name) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'security', 'JUNIOR', '요약', 'PUBLISHED', 'SEED')",
                "t1a-test-" + name);
        return lastId();
    }

    /** 파일에 연결된 개념의 문항. fileId가 null이면 개념 없는 문항. */
    protected long question(long quizId, long analysisId, Long fileId, String conceptName) {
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

    protected long insertQuiz(long analysisId) {
        jdbc.update(
                "INSERT INTO quizzes (analysis_id, created_at) VALUES (?, ?)", analysisId, BASE);
        return lastId();
    }

    protected long insertAttempt(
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

    protected static Map<Long, Boolean> answers(Object... pairs) {
        Map<Long, Boolean> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((Long) pairs[i], (Boolean) pairs[i + 1]);
        }
        return map;
    }

    protected int teamProjectCount(long teamId) {
        return count("SELECT COUNT(*) FROM team_projects WHERE team_id = ?", teamId);
    }

    protected static String urlJson(String url) {
        return url == null ? "{}" : "{\"sourceUrl\":\"" + url + "\"}";
    }

    /** WP-1 V1: 멤버가 팀 프로젝트에 내 분석 연결을 켠다. */
    protected void participate(long teamProjectId, long userId) {
        jdbc.update(
                "INSERT INTO team_project_participants (team_project_id, user_id, joined_at)"
                        + " VALUES (?, ?, ?)",
                teamProjectId,
                userId,
                BASE);
    }

    /** WP-1 T1: 멤버의 팀 공개 수준을 바꾼다 (DETAIL·SUMMARY·HIDDEN). */
    protected void shareLevel(long teamId, long userId, String level) {
        jdbc.update(
                "UPDATE team_members SET share_level = ? WHERE team_id = ? AND user_id = ?",
                level,
                teamId,
                userId);
    }
}
