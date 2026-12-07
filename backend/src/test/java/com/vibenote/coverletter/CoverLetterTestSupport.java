package com.vibenote.coverletter;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.interview.InterviewGenerator;
import com.vibenote.llm.LlmBudget;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.BDDMockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * WP-9 자소서 통합 테스트 공통. 회원({@code @wp9.test})을 지우면 분석·검증이 FK CASCADE로 지워진다. 목 빈 구성은 {@code
 * InterviewControllerTest}와 같아 같은 스프링 컨텍스트를 쓴다 (면접 질문 생성기만 가짜, 자소서는 Mock LLM으로 실제 처리).
 *
 * <p>자소서 글은 팀이 직접 쓴 것이다 (eval 데이터 금지, CLAUDE.md 규칙 11·R14).
 */
abstract class CoverLetterTestSupport extends IntegrationTestBase {

    static final ZoneId KST = ZoneId.of("Asia/Seoul");

    /** 문장 3개 (팀이 쓴 시연용 글). */
    static final String TEXT =
            "저는 할 일 앱에서 등록 API를 직접 만들었습니다. 서비스 메서드에 트랜잭션을 걸어 저장을 한 번에 처리했습니다."
                    + " 팀원과 매일 코드 리뷰를 하며 구조를 맞췄습니다.";

    static final String CONTROLLER =
            """
            @RestController
            @RequestMapping("/api/todos")
            public class TodoController {
                @PostMapping
                public Todo create(@RequestBody TodoRequest req) { return todoService.create(req); }
            }\
            """;

    static final String SERVICE =
            """
            @Service
            public class TodoService {
                @Transactional
                public Todo create(TodoRequest req) { return mapper.insert(req); }
            }\
            """;

    @MockitoBean InterviewGenerator interviewGenerator;
    @MockitoBean LlmBudget llmBudget;

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void llmAvailable() {
        BDDMockito.given(llmBudget.available()).willReturn(true);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@wp9.test'");
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'WP9-%'");
    }

    long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@wp9.test", "vibe1234", name, "JUNIOR"));
    }

    String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    String adminBearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "ADMIN");
    }

    /** 선별 파일 2개(1번 controller 6줄, 2번 service 5줄)와 개요가 있는 분석. */
    long analysis(long userId, String status) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, created_at) VALUES (?, ?, 'ZIP', 'todo-app', 'todo-app',"
                        + " 'JUNIOR', ?, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                status,
                LocalDateTime.now(KST).withNano(0));
        long id =
                jdbc.queryForObject(
                        "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
        insertFile(id, "src/main/java/todo/web/TodoController.java", "controller", 90, CONTROLLER);
        insertFile(id, "src/main/java/todo/service/TodoService.java", "service", 80, SERVICE);
        jdbc.update(
                "UPDATE analyses SET overview = ? WHERE id = ?",
                "{\"summary\":\"할 일 앱\",\"techStack\":[\"Spring Boot\"],\"layers\":[],"
                        + "\"readingOrder\":[],\"apis\":[]}",
                id);
        return id;
    }

    long insertFile(long analysisId, String path, String layer, int importance, String content) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, importance, selected,"
                        + " content_hash) VALUES (?, ?, ?, ?, TRUE, SHA2(?, 256))",
                analysisId,
                path,
                layer,
                importance,
                TestBlobs.put(jdbc, content));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    /** 검증 행을 직접 넣는다 (처리하지 않음). */
    long insertCheck(
            long userId,
            long analysisId,
            String status,
            String errorCode,
            boolean saveOriginal,
            String original,
            String resultJson,
            LocalDateTime requestedAt) {
        jdbc.update(
                "INSERT INTO cover_letter_checks (user_id, analysis_id, mode, status, error_code,"
                        + " save_original, original_text, sentence_count, result, requested_at)"
                        + " VALUES (?, ?, 'CHECK', ?, ?, ?, ?, 3, ?, ?)",
                userId,
                analysisId,
                status,
                errorCode,
                saveOriginal,
                original,
                resultJson,
                requestedAt);
        long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        // 서비스처럼 하루 한도 사용 기록도 남긴다 (V55)
        jdbc.update(
                "INSERT INTO cover_letter_usages (user_id, check_id, requested_at) VALUES (?, ?,"
                        + " ?)",
                userId,
                id,
                requestedAt);
        return id;
    }

    Map<String, Object> row(long checkId) {
        return jdbc.queryForMap("SELECT * FROM cover_letter_checks WHERE id = ?", checkId);
    }

    /** 비동기 처리가 끝날 때까지 기다린다 (최대 15초). */
    Map<String, Object> awaitDone(long checkId) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (System.nanoTime() < deadline) {
            Map<String, Object> row = row(checkId);
            if (!"PENDING".equals(row.get("status"))) {
                return row;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("자소서 검증 " + checkId + "이 15초 안에 끝나지 않음");
    }

    String body(String mode, String text, Boolean saveOriginal, Boolean consent) {
        StringBuilder out = new StringBuilder("{");
        out.append("\"mode\":").append(mode == null ? "null" : "\"" + mode + "\"");
        if (text != null) {
            out.append(",\"text\":\"").append(text.replace("\"", "\\\"")).append('"');
        }
        if (saveOriginal != null) {
            out.append(",\"saveOriginal\":").append(saveOriginal);
        }
        out.append(",\"consent\":").append(consent);
        return out.append('}').toString();
    }

    /** 분석을 저장소 프로젝트로 바꾸고, 주인이 팀장인 팀에 같은 주소의 팀 프로젝트와 담당 폴더를 만든다 (InterviewTestSupport.own과 같음). */
    void own(long userId, long analysisId, String... paths) {
        String url = "https://github.com/demo/wp9-todo";
        jdbc.update(
                "UPDATE analyses SET project_id = ? WHERE id = ?",
                TestProjects.url(jdbc, userId, url),
                analysisId);
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        jdbc.update(
                "INSERT INTO teams (name, owner_id, invite_code, created_at, updated_at)"
                        + " VALUES ('팀', ?, ?, ?, ?)",
                userId,
                "W%07d".formatted(analysisId % 10_000_000),
                now,
                now);
        long teamId =
                jdbc.queryForObject(
                        "SELECT id FROM teams WHERE owner_id = ? ORDER BY id DESC LIMIT 1",
                        Long.class,
                        userId);
        jdbc.update(
                "INSERT INTO team_members (team_id, user_id, role, joined_at) VALUES (?, ?,"
                        + " 'OWNER', ?)",
                teamId,
                userId,
                now);
        jdbc.update(
                "INSERT INTO team_projects (team_id, source_url, name, created_by, created_at)"
                        + " VALUES (?, ?, 'todo-app', ?, ?)",
                teamId,
                url,
                userId,
                now);
        long teamProjectId =
                jdbc.queryForObject(
                        "SELECT id FROM team_projects WHERE team_id = ?", Long.class, teamId);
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
}
