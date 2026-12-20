package com.vibenote.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.job.career.CareerGoalService;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;

/** UX-7 AC81·AC82·AC91·AC92 {@code /api/users/me/career-goal}. */
@ExtendWith(OutputCaptureExtension.class)
class CareerGoalApiTest extends JobTestSupport {

    private static final String SECRET = "비밀공고표식-7e92";

    @Autowired CareerGoalService careerGoalService;

    private String body(String jobRole, String company, String posting) throws Exception {
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("jobRole", jobRole);
        map.put("company", company);
        map.put("postingText", posting);
        return objectMapper.writeValueAsString(map);
    }

    private String desiredJob(long userId) {
        return jdbc.queryForObject(
                "SELECT desired_job FROM users WHERE id = ?", String.class, userId);
    }

    @Test
    void UX7_AC82_목표가_없으면_set_false와_면접일만_준다() throws Exception {
        long me = createUser("cg1");
        jdbc.update("UPDATE users SET target_date = '2026-12-30' WHERE id = ?", me);

        mockMvc.perform(get("/api/users/me/career-goal").header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.set").value(false))
                .andExpect(jsonPath("$.jobRole").isEmpty())
                .andExpect(jsonPath("$.postingText").isEmpty())
                .andExpect(jsonPath("$.interviewDate").value("2026-12-30"));
    }

    @Test
    void UX7_AC81_AC82_직무_회사_공고를_저장하고_NCS_직무를_뒤에서_매핑한다() throws Exception {
        long me = createUser("cg2");

        mockMvc.perform(
                        put("/api/users/me/career-goal")
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body("FRONTEND", "  왜이코드  ", "Vue와 TypeScript 경험")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.set").value(true))
                .andExpect(jsonPath("$.jobRole").value("FRONTEND"))
                .andExpect(jsonPath("$.jobRoleName").value("프론트엔드"))
                .andExpect(jsonPath("$.ncsJob").value("UI_UX"))
                .andExpect(jsonPath("$.company").value("왜이코드"))
                .andExpect(jsonPath("$.postingText").value("Vue와 TypeScript 경험"))
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
        assertThat(desiredJob(me)).isEqualTo("UI_UX");

        // 매핑: 백엔드·풀스택 → APP_SW, 데이터 → DB, 아직 모름 → 지움
        for (var c :
                List.of(
                        Map.entry("BACKEND", "APP_SW"),
                        Map.entry("DATA", "DB"),
                        Map.entry("FULLSTACK", "APP_SW"))) {
            mockMvc.perform(
                            put("/api/users/me/career-goal")
                                    .header("Authorization", bearer(me))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body(c.getKey(), null, null)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.company").isEmpty())
                    .andExpect(jsonPath("$.postingText").isEmpty());
            assertThat(desiredJob(me)).isEqualTo(c.getValue());
        }
        mockMvc.perform(
                        put("/api/users/me/career-goal")
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body("UNDECIDED", "", "   ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobRoleName").value("아직 모름"))
                .andExpect(jsonPath("$.ncsJob").isEmpty());
        assertThat(desiredJob(me)).isNull();
    }

    @Test
    void UX7_AC91_직무가_그대로면_기존_NCS_희망_직무를_건드리지_않는다() throws Exception {
        long me = createUser("cg3");
        setDesiredJob(me, "SECURITY");
        jdbc.update("INSERT INTO user_career_goal (user_id, job_role) VALUES (?, 'UNDECIDED')", me);

        mockMvc.perform(
                        put("/api/users/me/career-goal")
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body("UNDECIDED", "회사", "공고")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ncsJob").value("SECURITY"));
        assertThat(desiredJob(me)).isEqualTo("SECURITY");
        // 기존 대시보드 직무 지도(희망 직무 기준)도 그대로 열린다
        mockMvc.perform(get("/api/users/me/job-map").header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.job.code").value("SECURITY"));
    }

    @Test
    void UX7_AC91_V75_이관은_기존_희망_직무를_채용_직무로_옮기고_NCS_값은_남긴다() throws Exception {
        long app = createUser("cg4a");
        long ui = createUser("cg4b");
        long db = createUser("cg4c");
        long sec = createUser("cg4d");
        long none = createUser("cg4e");
        setDesiredJob(app, "APP_SW");
        setDesiredJob(ui, "UI_UX");
        setDesiredJob(db, "DB");
        setDesiredJob(sec, "TEST");
        // 이미 목표가 있는 회원은 덮어쓰지 않는다 (INSERT IGNORE)
        jdbc.update("INSERT INTO user_career_goal (user_id, job_role) VALUES (?, 'FULLSTACK')", db);

        for (String sql : v75DataStatements()) {
            jdbc.execute(sql);
        }

        assertThat(jobRole(app)).isEqualTo("BACKEND");
        assertThat(jobRole(ui)).isEqualTo("FRONTEND");
        assertThat(jobRole(db)).isEqualTo("FULLSTACK");
        assertThat(jobRole(sec)).isEqualTo("UNDECIDED");
        assertThat(jobRole(none)).isNull();
        assertThat(desiredJob(sec)).isEqualTo("TEST");
        for (long user : new long[] {app, ui, sec}) {
            mockMvc.perform(get("/api/users/me/job-map").header("Authorization", bearer(user)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.job.code").value(desiredJob(user)));
        }
    }

    private String jobRole(long userId) {
        List<String> rows =
                jdbc.queryForList(
                        "SELECT job_role FROM user_career_goal WHERE user_id = ?",
                        String.class,
                        userId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** V75의 데이터 이관 문장(INSERT)만 다시 실행한다. */
    private static List<String> v75DataStatements() {
        try (var in =
                CareerGoalApiTest.class.getResourceAsStream(
                        "/db/migration/V75__ux7_career_goal.sql")) {
            String text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            return Arrays.stream(text.replaceAll("(?m)^--.*$", "").split(";"))
                    .map(String::strip)
                    .filter(sql -> sql.startsWith("INSERT"))
                    .toList();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Test
    void UX7_AC82_검증_실패면_400과_필드별_사유() throws Exception {
        long me = createUser("cg5");

        mockMvc.perform(
                        put("/api/users/me/career-goal")
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body("APP_SW", "가".repeat(101), "가".repeat(5001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.jobRole").value(containsString("백엔드")))
                .andExpect(jsonPath("$.details.company").exists())
                .andExpect(jsonPath("$.details.postingText").exists());
        mockMvc.perform(
                        put("/api/users/me/career-goal")
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body(null, null, "가".repeat(5000))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.jobRole").exists());
    }

    @Test
    void UX7_AC82_공고_지우기는_회사와_공고만_지우고_직무는_남긴다() throws Exception {
        long me = createUser("cg6");
        careerGoalService.put(
                me, new com.vibenote.job.career.dto.CareerGoalRequest("DATA", "회사", "SQL 공고"));

        mockMvc.perform(delete("/api/users/me/career-goal").header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.set").value(true))
                .andExpect(jsonPath("$.jobRole").value("DATA"))
                .andExpect(jsonPath("$.company").isEmpty())
                .andExpect(jsonPath("$.postingText").isEmpty());

        long empty = createUser("cg6b");
        mockMvc.perform(delete("/api/users/me/career-goal").header("Authorization", bearer(empty)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.set").value(false));
    }

    @Test
    void UX7_AC82_로그인이_필요하고_내_목표만_본다() throws Exception {
        long me = createUser("cg7a");
        long other = createUser("cg7b");
        careerGoalService.put(
                other, new com.vibenote.job.career.dto.CareerGoalRequest("DATA", "남", SECRET));

        mockMvc.perform(get("/api/users/me/career-goal")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me/career-goal").header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.set").value(false))
                .andExpect(content().string(not(containsString(SECRET))));
    }

    @Test
    void UX7_AC92_공고_본문은_공개_프로필_통계_알림_로그에_나가지_않는다(CapturedOutput output) throws Exception {
        long me = createUser("cg8a");
        long viewer = createUser("cg8b");
        LoggingSystem logging = LoggingSystem.get(getClass().getClassLoader());
        // local 프로필처럼 com.vibenote를 debug로 켜도 매퍼 SQL 인자에 본문이 찍히지 않는다 (application.yml)
        logging.setLogLevel("com.vibenote", LogLevel.DEBUG);
        try {
            mockMvc.perform(
                            put("/api/users/me/career-goal")
                                    .header("Authorization", bearer(me))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body("BACKEND", "회사", "Spring " + SECRET)))
                    .andExpect(status().isOk());
            mockMvc.perform(
                            put("/api/users/me/career-goal")
                                    .header("Authorization", bearer(me))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body("BACKEND", null, SECRET.repeat(500))))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(
                            get("/api/users/me/career-readiness")
                                    .header("Authorization", bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString(SECRET))));
        } finally {
            logging.setLogLevel("com.vibenote", null);
        }

        for (String path : List.of("/api/users/" + me, "/api/users/" + me + "/stats")) {
            mockMvc.perform(get(path).header("Authorization", bearer(viewer)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString(SECRET))));
            mockMvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString(SECRET))));
        }
        mockMvc.perform(get("/api/users/me").header("Authorization", bearer(me)))
                .andExpect(content().string(not(containsString(SECRET))));
        Integer notified =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM notifications WHERE message LIKE ? OR link LIKE ?",
                        Integer.class,
                        "%" + SECRET + "%",
                        "%" + SECRET + "%");
        assertThat(notified).isZero();
        assertThat(output.getAll()).doesNotContain(SECRET);
    }

    @Test
    void UX7_AC92_탈퇴하면_목표와_공고를_지운다() throws Exception {
        long me = createUser("cg9");
        careerGoalService.put(
                me, new com.vibenote.job.career.dto.CareerGoalRequest("DATA", "회사", SECRET));

        mockMvc.perform(
                        delete("/api/users/me")
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"password\":\"vibe1234\"}"))
                .andExpect(status().is2xxSuccessful());

        assertThat(jobRole(me)).isNull();
    }
}
