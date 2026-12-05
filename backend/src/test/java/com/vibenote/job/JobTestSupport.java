package com.vibenote.job;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * WP-8 통합 테스트 공통. 능력단위는 시드(R__seed_ncs_units.sql)를 쓰고, 시드 카드 연결은 {@link #clearLinks}로 지운 뒤 직접 넣는다.
 * 모두 테스트 트랜잭션이 롤백한다.
 */
@Transactional
abstract class JobTestSupport extends IntegrationTestBase {

    static final LocalDateTime T = LocalDateTime.of(2026, 12, 6, 9, 0, 0);

    // DB엔지니어링
    static final String SQL_USE = "2001020413_19v4"; // SQL활용, 수준 3
    static final String DB_IMPL = "2001020405_19v4"; // 데이터베이스 구현, 4
    static final String DATA_STD = "2001020409_16v3"; // 데이터 표준화, 4
    static final String DATA_CONV = "2001020412_19v4"; // 데이터 전환, 5
    static final String SQL_WRITE = "2001020415_19v1"; // SQL작성, 2
    // 응용SW엔지니어링 (DB 환승역: 데이터 입출력 구현·서버프로그램 구현)
    static final String DATA_IO = "2001020205_23v6"; // 데이터 입출력 구현, 5
    static final String SERVER = "2001020211_23v6"; // 서버프로그램 구현, 5
    static final String SCREEN = "2001020225_23v6"; // 화면 구현, 3 (DB 밖)

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;

    long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@wp8.test", "vibe1234", name, "JUNIOR"));
    }

    void setDesiredJob(long userId, String job) {
        jdbc.update("UPDATE users SET desired_job = ? WHERE id = ?", job, userId);
    }

    String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    /** 모든 카드 연결을 지운다 (시드 카드가 수에 섞이지 않게. 롤백된다). */
    void clearLinks() {
        jdbc.update("DELETE FROM concept_ncs_units");
    }

    long insertConcept(String name, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'database', 'JUNIOR', '요약', ?, 'SEED')",
                name,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    void link(long conceptId, String... codes) {
        for (String code : codes) {
            jdbc.update(
                    "INSERT INTO concept_ncs_units (concept_id, ncs_code) VALUES (?, ?)",
                    conceptId,
                    code);
        }
    }

    /** 복습 체크 완료 (퀴즈 필요가 아니면 학습함, 퀴즈 필요면 읽음, L-1c). */
    void checkDone(long userId, long conceptId) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via) VALUES (?, ?, '2026-12-06', 'DONE', 'MANUAL', ?, 'CHECK')",
                userId,
                conceptId,
                T);
    }

    long insertAnalysis(long userId, String status, boolean deleted) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, created_at, deleted_at) VALUES (?, ?, 'ZIP',"
                        + " 'p', 'p', 'JUNIOR', ?, 100, ?, IF(?, NOW(), NULL))",
                userId,
                TestProjects.zip(jdbc, userId),
                status,
                T.minusHours(1),
                deleted);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    long insertFile(long analysisId, String path) {
        TestBlobs.put(jdbc, path);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (?, ?, 'service', SHA2(?, 256), TRUE)",
                analysisId,
                path,
                path);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    void linkAnalysis(long analysisId, long conceptId, Long fileId) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id, line_hint)"
                        + " VALUES (?, ?, ?, 'L1-L5')",
                analysisId,
                conceptId,
                fileId);
    }

    long insertQuiz(long analysisId) {
        jdbc.update(
                "INSERT INTO quizzes (analysis_id, created_at) VALUES (?, ?)",
                analysisId,
                T.minusHours(1));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** 정답이 0번인 문항을 개념마다 하나씩. */
    List<Long> insertQuestions(long quizId, long... conceptIds) {
        List<Long> ids = new ArrayList<>();
        for (long conceptId : conceptIds) {
            jdbc.update(
                    "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices,"
                            + " answer_index, explanation) VALUES (?, ?, '질문',"
                            + " '[\"a\", \"b\", \"c\", \"d\"]', 0, '해설')",
                    quizId,
                    conceptId);
            ids.add(jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
        }
        return ids;
    }

    /** 문항마다 {@code correct[i]}로 답한 풀이 한 번. */
    void insertAttempt(long quizId, long userId, List<Long> questionIds, boolean... correct) {
        int score = 0;
        for (boolean c : correct) {
            if (c) score++;
        }
        jdbc.update(
                "INSERT INTO quiz_attempts (quiz_id, user_id, score, total, created_at) VALUES (?,"
                        + " ?, ?, ?, ?)",
                quizId,
                userId,
                score,
                correct.length,
                T);
        long attemptId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        for (int i = 0; i < correct.length; i++) {
            jdbc.update(
                    "INSERT INTO quiz_answers (attempt_id, question_id, selected_index, is_correct)"
                            + " VALUES (?, ?, ?, ?)",
                    attemptId,
                    questionIds.get(i),
                    correct[i] ? 0 : 1,
                    correct[i]);
        }
    }

    int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }
}
