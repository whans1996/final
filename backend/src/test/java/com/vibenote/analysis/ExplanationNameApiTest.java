package com.vibenote.analysis;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * TR-1 AC7: 파일 설명의 백틱 이름이 프로젝트 코드에 없으면 {@code unverifiedNames}로 알린다
 * (docs/specs/TR-1-trust-fixes.md). 설명은 그대로 둔다.
 */
class ExplanationNameApiTest extends AnalysisTestSupport {

    private long insertFile(long analysisId, String path, String content, String summary) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected,"
                        + " summary) VALUES (?, ?, 'service', SHA2(?, 256), TRUE, ?)",
                analysisId,
                path,
                TestBlobs.put(jdbc, content),
                summary);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    private long doneAnalysis(long userId) {
        long id = insertAnalysis(userId, "DONE", null, false, "todo-app");
        jdbc.update("UPDATE analyses SET progress = 100 WHERE id = ?", id);
        return id;
    }

    private ResultActions file(long userId, long id, long fileId) throws Exception {
        return mockMvc.perform(
                        get("/api/analyses/{id}/files/{fileId}", id, fileId)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk());
    }

    @Test
    void TR1_AC7_코드에_없는_이름만_알리고_설명은_그대로_준다() throws Exception {
        long u = createUser("tr1ac7a", "JUNIOR");
        long id = doneAnalysis(u);
        String summary =
                "`TodoService.create()`가 `TodoMapper`로 저장하고 `sendMail()`을 불러요. `GET` 요청은 받지"
                        + " 않고 없으면 `null`을 줘요. 이름표 없는 ghostName은 보지 않아요.";
        long f =
                insertFile(
                        id,
                        "src/TodoService.java",
                        "class TodoService {\n  void create() { todoMapper.insert(); }\n}\n",
                        summary);
        // 다른 파일에만 있는 이름은 코드에 있는 이름이다
        insertFile(id, "src/TodoMapper.java", "interface TodoMapper {}\n", null);

        file(u, id, f)
                .andExpect(jsonPath("$.summary").value(summary))
                .andExpect(jsonPath("$.unverifiedNames").value(contains("sendMail")));
    }

    @Test
    void TR1_AC7_모두_코드에_있거나_설명이_없으면_빈_목록이다() throws Exception {
        long u = createUser("tr1ac7b", "JUNIOR");
        long id = doneAnalysis(u);
        long ok = insertFile(id, "A.java", "class A { void run() {} }\n", "`A.run()`이 실행돼요.");
        long none = insertFile(id, "B.java", "class B {}\n", null);

        file(u, id, ok).andExpect(jsonPath("$.unverifiedNames").value(empty()));
        file(u, id, none).andExpect(jsonPath("$.unverifiedNames").value(empty()));
    }

    @Test
    void TR1_AC7_더_긴_이름의_일부는_같은_이름이_아니다() throws Exception {
        long u = createUser("tr1ac7d", "JUNIOR");
        long id = doneAnalysis(u);
        long f =
                insertFile(
                        id,
                        "src/MailService.java",
                        "class MailService { void sendMailLater() {} }\n",
                        "`sendMail()`로 보내고 `retry()`와 `Mailer`를 써요.");
        // 앞 파일들에 비슷한 이름만 많아도 뒤 파일의 진짜 이름을 찾는다
        for (int i = 0; i < 25; i++) {
            insertFile(id, "src/A" + i + ".java", "class A" + i + " { int retryCount; }\n", null);
        }
        insertFile(id, "src/Retry.java", "class Retry { void retry() {} }\n", null);
        insertFile(id, "src/MailerConfig.java", "class Config {}\n", null);

        file(u, id, f)
                .andExpect(jsonPath("$.unverifiedNames").value(contains("sendMail", "Mailer")));
    }

    @Test
    void TR1_AC7_주인이_고친_설명의_이름도_본다() throws Exception {
        long u = createUser("tr1ac7e", "JUNIOR");
        long id = doneAnalysis(u);
        long f = insertFile(id, "A.java", "class A {}\n", "알림을 보내요.");
        String note =
                "INSERT INTO explanation_notes (analysis_id, level, target_type, target_id, field,"
                        + " edited_text, updated_at) VALUES (?, 'JUNIOR', 'FILE', ?, ?, ?, NOW())";
        jdbc.update(note, id, f, "summary", "`A`가 `sendMailTypo()`를 불러요.");
        // 이름을 보지 않는 칸
        jdbc.update(note, id, f, "commonMisconception", "`ghost()`는 없어요.");

        file(u, id, f).andExpect(jsonPath("$.unverifiedNames").value(contains("sendMailTypo")));
    }

    @Test
    void TR1_AC7_분석이_읽지_않는_파일_이름은_알리지_않는다() throws Exception {
        long u = createUser("tr1ac7f", "JUNIOR");
        long id = doneAnalysis(u);
        long f =
                insertFile(
                        id,
                        "src/main.js",
                        "createApp(App).mount('#app')\n",
                        "`index.html`의 `#app`에 붙이고 `theme-dark.css`와 `ghost.run()`을 써요.");

        file(u, id, f).andExpect(jsonPath("$.unverifiedNames").value(contains("ghost", "run")));
    }

    @Test
    void TR1_AC7_다른_수준_설명의_이름도_본다() throws Exception {
        long u = createUser("tr1ac7c", "JUNIOR");
        long id = doneAnalysis(u);
        long f = insertFile(id, "A.java", "class A {}\n", "`A`는 비어 있어요.");
        jdbc.update(
                "INSERT INTO analysis_level_explanations (analysis_id, level, target_type,"
                        + " target_id, content, created_at) VALUES (?, 'BEGINNER', 'FILE', ?,"
                        + " JSON_OBJECT('summary', '`A`가 `Helper`를 써요.'), NOW())",
                id,
                f);

        file(u, id, f).andExpect(jsonPath("$.unverifiedNames").value(contains("Helper")));
    }
}
