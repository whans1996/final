package com.vibenote.common;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.mysql.MySQLContainer;
import tools.jackson.databind.ObjectMapper;

/**
 * 통합 테스트 공통 부모. Testcontainers MySQL 8 싱글톤 컨테이너 + Flyway + Mock LLM.
 *
 * <p>컨테이너는 JVM당 한 번만 띄우고 모든 테스트 클래스가 함께 쓴다(Spring 컨텍스트 캐시도 공유). 테스트끼리 데이터가 섞이지 않게
 * {@code @Transactional} 롤백이나 {@code @Sql} 정리 스크립트를 쓴다.
 *
 * <p>{@code properties}는 설정 파일과 {@code ~/.vibenote/.env}(·옮기기 전 루트 {@code .env})보다 우선하므로, 개발자 PC
 * 설정과 상관없이 항상 mock LLM과 테스트용 JWT 키를 쓴다.
 */
@SpringBootTest(
        properties = {
            "llm.provider=mock",
            "app.jwt.secret=test-only-jwt-secret-for-integration-tests-0123456789",
            "app.upload-dir=build/test-uploads",
            // 고정 시각 테스트와 겹치지 않게 일괄 작업은 끄고 테스트가 직접 부른다 (#146)
            "challenge.recount-cron=-",
            "notification.purge-cron=-",
            "notification.review-due-cron=-",
            "notification.weekly-summary-cron=-",
            "jobs.stuck.cron=-",
            // AX-1 AC3: 분석 DONE마다 전체 파일 해설이 뒤에서 돌면 LLM 호출 수를 세는 테스트가 흔들린다. 전체 실행 테스트는
            // FullRunLauncher·FullAnalysisJob을 직접 부른다
            "analysis.full.enabled=false",
            // WP-2 AC17: 테스트는 같은 IP(127.0.0.1)로 로그인을 많이 하므로 끄고 AuthRateLimitFilterTest만 켠다
            "rate-limit.auth.enabled=false",
            // WP-3 AC5: 기존 가입 테스트는 초대 코드 없이 가입한다. 초대 코드 테스트(SignupInviteTest)만 켠다
            "app.signup.invite-required=false",
            // F-28a AC2·WP-2 AC16: 시연 계정 한도 예외(회원 ID). 자동 증가 id가 닿지 않게 멀리 떨어진 큰 값을 쓰고,
            // 테스트는 가입한 회원의 id를 이 값으로 바꾼다 (IntegrationTestBase.EXEMPT_USER_IDS)
            "ai-limits.exempt-user-ids=2000000001,2010000001,2020000001",
            // WP-8 H5: 개발 PC의 ~/.vibenote/.env에 고용24 키가 있어도 테스트는 고용24를 부르지 않는다
            "app.work24.recruit-auth-key=",
            // FR-1f AC74: 테스트는 실제 뉴스 출처를 부르지 않는다. 수집 테스트는 NewsCollector를 가짜 HTTP로 직접 만든다
            "app.news.collect-cron=-"
        })
@AutoConfigureMockMvc
public abstract class IntegrationTestBase {

    protected static final MySQLContainer MYSQL =
            new MySQLContainer("mysql:8.4")
                    .withDatabaseName("vibenote")
                    .withUsername("vibenote")
                    .withPassword("vibenote")
                    .withCommand(
                            "--character-set-server=utf8mb4",
                            "--collation-server=utf8mb4_0900_ai_ci",
                            // 배포·CI MySQL처럼 UTC로 띄운다. 세션 시간대는 앱이 연결마다 +09:00으로 맞춘다 (#17)
                            "--default-time-zone=+00:00",
                            // 설정이 다른 테스트 컨텍스트마다 Hikari 풀(최대 10)이 캐시에 남는다. 기본 151이면 컨텍스트가
                            // 15개쯤에서 Too many connections로 깨진다 (P-1a ProjectControllerTest 추가 때 발생)
                            "--max-connections=500");

    static {
        MYSQL.start();
    }

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    /**
     * {@code ai-limits.exempt-user-ids}에 넣은 시연 계정 ID. 테스트 클래스마다 하나씩 쓴다 (AnalysisControllerTest 0,
     * FileExplainRequestApiTest 1, AiUsageLimitTest 2). 한 id를 넣으면 자동 증가 값이 그 뒤로 뛰므로 서로 1천만씩 떨어뜨리고
     * int 범위 안에 둬(id를 int로 비교하는 테스트가 있다) 다른 회원 id가 닿지 않게 한다.
     */
    protected static final long[] EXEMPT_USER_IDS = {2000000001L, 2010000001L, 2020000001L};

    @Autowired protected MockMvc mockMvc;

    @Autowired protected ObjectMapper objectMapper;
}
