package com.vibenote.common.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** WP-1 AC2 (N7·N11): prod 프로필은 com.vibenote·매퍼 DEBUG 로그를 끄고 Swagger 주소를 닫는다. */
@ActiveProfiles("prod")
class ProdProfileApiTest extends IntegrationTestBase {

    /** prod는 절대 경로 업로드 폴더만 받는다 (AC1). 테스트 기본값(상대 경로)을 덮는다. */
    @DynamicPropertySource
    static void prodProperties(DynamicPropertyRegistry registry) {
        registry.add(
                "app.upload-dir",
                () -> Path.of("build/test-uploads-prod").toAbsolutePath().toString());
        // WP-2 AC9: prod는 GitHub 토큰이 있어야 하고 mock LLM은 로컬 compose 연습 예외로만 뜬다
        registry.add("analysis.fetch.github-token", () -> "test-github-token");
        registry.add("app.deploy.allow-mock-llm", () -> "true");
        // WP-3 AC5: prod는 초대 코드를 끌 수 없다 (IntegrationTestBase는 끈다)
        registry.add("app.signup.invite-required", () -> "true");
        // 개발 PC의 ~/.vibenote/.env에 로컬 관리자 승격용 ADMIN_BOOTSTRAP_EMAIL이 있으면 ProdProfileGuard가 기동을 막아
        // PC마다 결과가 달라진다. 배포 서버처럼 비운 상태로 본다 (WP-12b push 중 발견)
        registry.add("app.admin.bootstrap-email", () -> "");
        registry.add("ADMIN_BOOTSTRAP_EMAIL", () -> "");
    }

    @Autowired Environment env;

    @Test
    void AC2_prod는_com_vibenote와_매퍼_로거의_DEBUG를_끈다() {
        assertThat(env.getProperty("logging.level.com.vibenote")).isEqualToIgnoringCase("info");
        assertThat(LoggerFactory.getLogger("com.vibenote").isDebugEnabled()).isFalse();
        assertThat(LoggerFactory.getLogger("com.vibenote.analysis.AnalysisMapper").isDebugEnabled())
                .isFalse();
        assertThat(
                        LoggerFactory.getLogger("com.vibenote.team.TeamMapper.findById")
                                .isDebugEnabled())
                .isFalse();
    }

    @Test
    void AC2_prod는_Swagger_주소가_404다() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
        mockMvc.perform(get("/swagger-ui.html")).andExpect(status().isNotFound());
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isNotFound());
    }
}
