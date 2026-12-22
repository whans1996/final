package com.vibenote.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vibenote.job.career.CareerGoalService;
import com.vibenote.job.career.dto.CareerGoalRequest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** UX-7 AC83·AC86·AC87 {@code GET /api/users/me/career-readiness}. 카드·트랙은 시드를 쓴다. */
class CareerReadinessApiTest extends JobTestSupport {

    @Autowired CareerGoalService careerGoalService;

    private long conceptId(String name) {
        return jdbc.queryForObject("SELECT id FROM concepts WHERE name = ?", Long.class, name);
    }

    private String readiness(long userId) throws Exception {
        return mockMvc.perform(
                        get("/api/users/me/career-readiness")
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    @Test
    void UX7_AC86_목표가_없으면_빈_준비도와_면접일() throws Exception {
        long me = createUser("cr1");
        jdbc.update("UPDATE users SET target_date = '2026-12-31' WHERE id = ?", me);

        mockMvc.perform(get("/api/users/me/career-readiness").header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.set").value(false))
                .andExpect(jsonPath("$.interviewDate").value("2026-12-31"))
                .andExpect(jsonPath("$.posting.hasPosting").value(false))
                .andExpect(jsonPath("$.posting.keywords").isEmpty())
                .andExpect(jsonPath("$.tracks").isEmpty());
        mockMvc.perform(get("/api/users/me/career-readiness")).andExpect(status().isUnauthorized());
    }

    @Test
    void UX7_AC83_공고에서_카드_키워드를_뽑고_내_상태를_붙인다() throws Exception {
        long me = createUser("cr2");
        long ioc = conceptId("IoC 컨테이너와 빈");
        long jpa = conceptId("엔티티 매핑 (@Entity·@Id·@GeneratedValue)");
        long docker = conceptId("Dockerfile과 멀티 스테이지 빌드");
        long di = conceptId("의존성 주입 (DI)");
        // Spring은 내 분석 근거(증명됨), JPA는 읽음(공부함), Docker는 아직
        long analysis = insertAnalysis(me, "DONE", false);
        linkAnalysis(analysis, ioc, insertFile(analysis, "src/App.java"));
        jdbc.update(
                "INSERT INTO learning_reads (user_id, concept_id, day) VALUES (?, ?, '2026-12-19')",
                me,
                jpa);
        // 삭제한 분석·숨긴 개념은 증명이 아니다
        long deleted = insertAnalysis(me, "DONE", true);
        linkAnalysis(deleted, docker, null);
        careerGoalService.put(
                me,
                new CareerGoalRequest(
                        "BACKEND",
                        "왜이코드",
                        "[자격 요건] Spring Boot 기반 API 개발, JPA 사용 경험, Docker 배포 경험. DI를 설명할 수 있는"
                                + " 분. 자바스크립트는 몰라도 돼요"));

        String json = readiness(me);
        List<Map<String, Object>> keywords = JsonPath.read(json, "$.posting.keywords");
        Map<Long, String> statusById =
                keywords.stream()
                        .collect(
                                java.util.stream.Collectors.toMap(
                                        k -> ((Number) k.get("conceptId")).longValue(),
                                        k -> (String) k.get("status"),
                                        (a, b) -> a));
        assertThat(statusById)
                .containsEntry(ioc, "PROVEN")
                .containsEntry(jpa, "STUDIED")
                .containsEntry(docker, "TODO")
                .containsKey(di);
        // 공고에 처음 나온 순서: Spring → Spring Boot → JPA → Docker → DI
        assertThat(keywords.stream().map(k -> (String) k.get("keyword")).toList())
                .containsSubsequence("Spring", "Spring Boot", "JPA", "Docker", "DI")
                .doesNotContain("Java");
        int total = JsonPath.read(json, "$.posting.total");
        int ready = JsonPath.read(json, "$.posting.ready");
        int proven = JsonPath.read(json, "$.posting.proven");
        assertThat(total).isEqualTo(keywords.size());
        assertThat(proven).isGreaterThanOrEqualTo(1);
        assertThat(ready).isGreaterThanOrEqualTo(2).isLessThan(total);
        assertThat(json).doesNotContain("자격 요건");
        assertThat((String) JsonPath.read(json, "$.company")).isEqualTo("왜이코드");
        List<String> uncovered = JsonPath.read(json, "$.posting.uncovered");
        assertThat(uncovered).isEmpty();
    }

    @Test
    void TR1_AC4_카드가_없는_공고_기술은_따로_보이고_준비도_계산은_그대로다() throws Exception {
        long me = createUser("cr9");
        careerGoalService.put(
                me,
                new CareerGoalRequest(
                        "BACKEND",
                        null,
                        "Spring Boot, Terraform, Kubernetes, Kafka 경험자. Spring 필수"));

        String json = readiness(me);
        List<String> uncovered = JsonPath.read(json, "$.posting.uncovered");
        assertThat(uncovered).containsExactly("Terraform", "Kubernetes");
        List<Map<String, Object>> keywords = JsonPath.read(json, "$.posting.keywords");
        int total = JsonPath.read(json, "$.posting.total");
        assertThat(total).isEqualTo(keywords.size());
        assertThat(keywords.stream().map(k -> (String) k.get("keyword")).toList())
                .doesNotContain("Terraform", "Kubernetes")
                // K-4: Kafka는 1차 새 카드가 생겨 준비도 계산에 들어간다
                .contains("Kafka");
    }

    @Test
    void UX7_AC86_직무_트랙_카드마다_증명됨_공부함_아직을_센다() throws Exception {
        long me = createUser("cr3");
        careerGoalService.put(me, new CareerGoalRequest("BACKEND", null, null));
        long di = conceptId("의존성 주입 (DI)");
        long ioc = conceptId("IoC 컨테이너와 빈");
        long analysis = insertAnalysis(me, "DONE", false);
        linkAnalysis(analysis, di, null);
        checkDone(me, ioc);

        mockMvc.perform(get("/api/users/me/career-readiness").header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.set").value(true))
                .andExpect(jsonPath("$.jobRole").value("BACKEND"))
                .andExpect(jsonPath("$.jobRoleName").value("백엔드"))
                .andExpect(jsonPath("$.posting.hasPosting").value(false))
                .andExpect(jsonPath("$.posting.total").value(0))
                .andExpect(jsonPath("$.tracks[*].key").value(contains("spring-backend", "db-sql")))
                .andExpect(jsonPath("$.tracks[0].proven").value(1))
                .andExpect(jsonPath("$.tracks[0].studied").value(1))
                .andExpect(
                        jsonPath("$.tracks[0].cards[?(@.conceptId == " + di + ")].status")
                                .value(hasItem("PROVEN")))
                .andExpect(
                        jsonPath("$.tracks[0].cards[?(@.conceptId == " + ioc + ")].status")
                                .value(hasItem("STUDIED")))
                .andExpect(jsonPath("$.tracks[1].proven").value(0));

        String json = readiness(me);
        int total = JsonPath.read(json, "$.tracks[0].total");
        List<Object> cards = JsonPath.read(json, "$.tracks[0].cards");
        assertThat(total).isEqualTo(cards.size()).isPositive();
    }

    @Test
    void UX7_AC86_직무마다_다른_트랙을_본다() throws Exception {
        long me = createUser("cr4");
        careerGoalService.put(me, new CareerGoalRequest("FRONTEND", null, null));
        mockMvc.perform(get("/api/users/me/career-readiness").header("Authorization", bearer(me)))
                .andExpect(
                        jsonPath("$.tracks[*].key").value(contains("web-basics", "vue-frontend")));

        careerGoalService.put(me, new CareerGoalRequest("UNDECIDED", null, null));
        mockMvc.perform(get("/api/users/me/career-readiness").header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.tracks[*].key").value(contains("web-basics")));
    }
}
