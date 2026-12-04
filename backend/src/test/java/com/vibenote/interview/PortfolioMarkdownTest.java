package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.SourceType;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.AnalysisOverview.LayerRole;
import com.vibenote.common.Level;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/** I-2 AC12·AC13 — 포트폴리오 Markdown (3절 예시 순서, 순수 함수). */
class PortfolioMarkdownTest {

    static final String REPO = "https://github.com/vibe/todo-app";
    static final String SHA = "a1b2c3d4e5f60718293a4b5c6d7e8f9012345678";

    static AnalysisOverview overview() {
        return new AnalysisOverview(
                "할 일을 적고 끝내는 앱의 백엔드입니다.",
                List.of("Spring Boot", "MyBatis"),
                List.of(
                        new LayerRole("controller", "요청을 받습니다."),
                        new LayerRole("mapper", "SQL을 | XML로 둡니다.")),
                List.of(),
                List.of());
    }

    static PitchContent content() {
        return new PitchContent(
                "할 일 앱의 백엔드를 만들었습니다.",
                "할 일 앱은 할 일을 적고 끝내는 서비스입니다.\n구조는 두 층입니다.",
                List.of(
                        new TechChoice(
                                "MyBatis",
                                "TodoMapper가 SQL을 XML로 씁니다.",
                                List.of("JPA", "Spring JDBC"),
                                "SQL을 직접 관리해야 합니다.",
                                List.of(
                                        new InterviewEvidence(
                                                1, "src/main/java/todo/TodoMapper.java", 12, 40),
                                        new InterviewEvidence(
                                                2, "src/main/resources/todo[1].xml", 3, 3)),
                                List.of(7L)),
                        new TechChoice(
                                "JWT 인증",
                                "필터가 토큰을 검증합니다.",
                                List.of(),
                                "토큰을 강제로 만료시키기 어렵습니다.",
                                List.of(new InterviewEvidence(3, "src/Jwt.java", 1, 2)),
                                List.of())));
    }

    static InterviewQuestionRow question(int no, InterviewCategory category, String text) {
        InterviewQuestionRow q = new InterviewQuestionRow();
        q.setNo(no);
        q.setCategory(category);
        q.setQuestion(text);
        q.setKeyPoints(new String[] {"포인트 " + no});
        q.setEvidence(new InterviewEvidence[] {new InterviewEvidence(1, "src/A.java", no, no + 1)});
        q.setConceptIds(new Long[] {});
        return q;
    }

    static PortfolioMarkdown.Input input(
            SourceType type,
            String url,
            Integer version,
            String sha,
            List<InterviewQuestionRow> questions) {
        return new PortfolioMarkdown.Input(
                "todo-app",
                overview(),
                version,
                sha,
                LocalDateTime.of(2026, 12, 1, 9, 0),
                type,
                url,
                Level.JUNIOR,
                LocalDateTime.of(2026, 12, 4, 15, 20),
                content(),
                questions);
    }

    @Test
    void AC12_절_순서와_버전_스택_수준_줄을_쓰고_근거는_커밋_고정_링크다() {
        String md =
                PortfolioMarkdown.render(
                        input(
                                SourceType.URL,
                                REPO,
                                3,
                                SHA,
                                List.of(
                                        question(2, InterviewCategory.FLOW, "흐름 질문"),
                                        question(1, InterviewCategory.STRUCTURE, "구조 질문"))));

        assertThat(md)
                .startsWith(
                        "# todo-app\n\n> 할 일을 적고 끝내는 앱의 백엔드입니다.\n\n"
                                + "- 버전: v3 · 커밋 `a1b2c3d` (2026-12-01)\n"
                                + "- 기술 스택: Spring Boot, MyBatis\n"
                                + "- 설명 수준: 주니어 · 바이브노트 분석 2026-12-04\n");
        assertThat(md)
                .containsSubsequence(
                        "## 30초 소개",
                        "할 일 앱의 백엔드를 만들었습니다.",
                        "## 2분 소개",
                        "구조는 두 층입니다.",
                        "## 기술 선택 이유",
                        "### MyBatis",
                        "- 이 코드에서의 역할: TodoMapper가 SQL을 XML로 씁니다.",
                        "- 대안: JPA, Spring JDBC",
                        "- 포기한 것: SQL을 직접 관리해야 합니다.",
                        "- 근거: [src/main/java/todo/TodoMapper.java#L12-L40]("
                                + REPO
                                + "/blob/"
                                + SHA
                                + "/src/main/java/todo/TodoMapper.java#L12-L40)",
                        "### JWT 인증",
                        "## 구조",
                        "| 레이어 | 역할 |",
                        "| controller | 요청을 받습니다. |",
                        "## 면접 예상 질문",
                        "### 구조",
                        "1. 구조 질문",
                        "   - 핵심 포인트: 포인트 1",
                        "### 핵심 흐름",
                        "1. 흐름 질문",
                        "---",
                        PortfolioMarkdown.FOOTER);
        assertThat(md).doesNotContain("- 대안: \n").contains("### JWT 인증\n\n- 이 코드에서의 역할");
        assertThat(md.indexOf("### JWT 인증")).isLessThan(md.indexOf("## 구조"));
    }

    @Test
    void AC12_표_칸의_세로선과_링크_글자의_대괄호를_이스케이프하고_경로는_인코딩한다() {
        String md = PortfolioMarkdown.render(input(SourceType.URL, REPO, 3, SHA, List.of()));

        assertThat(md).contains("| mapper | SQL을 \\| XML로 둡니다. |");
        assertThat(md)
                .contains(
                        "[src/main/resources/todo\\[1\\].xml#L3]("
                                + REPO
                                + "/blob/"
                                + SHA
                                + "/src/main/resources/todo%5B1%5D.xml#L3)");
    }

    @Test
    void AC13_면접_질문이_없으면_면접_절을_뺀다() {
        String md = PortfolioMarkdown.render(input(SourceType.URL, REPO, 3, SHA, List.of()));

        assertThat(md).doesNotContain("## 면접 예상 질문");
    }

    @Test
    void AC13_ZIP_커밋_없음_GitHub가_아닌_주소면_근거를_경로_줄로_쓴다() {
        for (PortfolioMarkdown.Input in :
                List.of(
                        input(SourceType.ZIP, null, 2, null, List.of()),
                        input(SourceType.URL, REPO, 2, null, List.of()),
                        input(
                                SourceType.URL,
                                "https://gitlab.com/vibe/todo-app",
                                2,
                                SHA,
                                List.of()),
                        input(
                                SourceType.URL,
                                "https://github.com/vibe/todo-app)x",
                                2,
                                SHA,
                                List.of()))) {
            String md = PortfolioMarkdown.render(in);
            assertThat(md)
                    .contains("- 근거: `src/main/java/todo/TodoMapper.java:L12-L40`")
                    .doesNotContain("](http");
        }
        assertThat(
                        PortfolioMarkdown.render(
                                input(SourceType.URL, REPO + ".git/", 2, SHA, List.of())))
                .contains("](" + REPO + "/blob/" + SHA + "/src/Jwt.java#L1-L2)");
    }

    @Test
    void AC13_버전이_없으면_버전_줄을_빼고_커밋이_없으면_번호만_쓴다() {
        assertThat(PortfolioMarkdown.render(input(SourceType.ZIP, null, null, null, List.of())))
                .doesNotContain("- 버전:")
                .contains("- 기술 스택: Spring Boot, MyBatis");
        assertThat(PortfolioMarkdown.render(input(SourceType.ZIP, null, 2, null, List.of())))
                .contains("- 버전: v2\n");
    }

    static PortfolioMarkdown.Input withContent(PitchContent content) {
        PortfolioMarkdown.Input base = input(SourceType.URL, REPO, 3, SHA, List.of());
        return new PortfolioMarkdown.Input(
                base.projectName(),
                base.overview(),
                base.versionNumber(),
                base.commitSha(),
                base.committedAt(),
                base.sourceType(),
                base.sourceUrl(),
                base.level(),
                base.generatedAt(),
                content,
                base.questions());
    }

    @Test
    void AC12_이슈341_소개_본문_줄_맨_앞의_Markdown_블록_표시는_절_인용_목록이_되지_않는다() {
        String body =
                String.join(
                        "\n",
                        "## 숨은 제목",
                        "#",
                        "> 인용처럼 보이는 줄",
                        "- 목록 1",
                        "  * 들여 쓴 목록",
                        "+ 더하기 목록",
                        "1. 번호 목록",
                        "2) 괄호 번호",
                        "---",
                        "* * *",
                        "--",
                        "===",
                        "___",
                        "```java",
                        "~~~",
                        "| 표 | 칸 |",
                        "    네 칸 들여쓰기",
                        "",
                        "평범한 문장입니다.");
        String md = PortfolioMarkdown.render(withContent(new PitchContent(body, body, List.of())));

        assertThat(md)
                .contains(
                        String.join(
                                "\n",
                                "\\## 숨은 제목",
                                "\\#",
                                "\\> 인용처럼 보이는 줄",
                                "\\- 목록 1",
                                "\\* 들여 쓴 목록",
                                "\\+ 더하기 목록",
                                "1\\. 번호 목록",
                                "2\\) 괄호 번호",
                                "\\---",
                                "\\* * *",
                                "\\--",
                                "\\===",
                                "\\___",
                                "\\`\\`\\`java",
                                "\\~~~",
                                "\\| 표 \\| 칸 \\|",
                                "네 칸 들여쓰기",
                                "",
                                "평범한 문장입니다."));
        assertThat(md.lines().filter(l -> l.startsWith("#")))
                .containsExactly("# todo-app", "## 30초 소개", "## 2분 소개", "## 기술 선택 이유", "## 구조");
    }

    @Test
    void AC12_이슈341_소개_본문은_블록이_되는_모양만_이스케이프하고_굵게_소수점은_그대로_둔다() {
        String body = String.join("\n", "**문제**: 느린 조회", "3.5배 빨라졌습니다.", "#태그 없음");
        String md = PortfolioMarkdown.render(withContent(new PitchContent(body, body, List.of())));

        assertThat(md).contains(body);
    }

    @Test
    void AC12_이슈341_소개_본문은_줄_문단을_넘는_백틱으로_HTML_링크_표를_되살리지_못한다() {
        PitchContent content =
                new PitchContent(
                        "```html\n<script>alert(1)</script>\nfoo <img src=x onerror=y> bar\n```",
                        "`a\n\n[여기](https://evil.example)\n`\n\n이름 | 설명\n:-- | :--\n값 | 값",
                        List.of());

        String md = PortfolioMarkdown.render(withContent(content));

        assertThat(md)
                .contains("\\`\\`\\`html\n\\<script>alert(1)\\</script>\nfoo \\<img src=x")
                .contains("\\`a\n\n\\[여기\\](https://evil.example)\n\\`")
                .contains("이름 \\| 설명\n:-- \\| :--\n값 \\| 값")
                .doesNotContainPattern("(?m)^<")
                .doesNotContainPattern("[^\\\\]<(script|img)")
                .doesNotContainPattern("(?<!\\\\)\\]\\(https://evil");
    }

    @Test
    void AC12_이슈341_한_줄_글은_닫히지_않은_백틱_뒤와_길이가_다른_백틱_묶음을_코드로_보지_않는다() {
        PitchContent content =
                new PitchContent(
                        "짧은 소개",
                        "긴 소개",
                        List.of(
                                new TechChoice(
                                        "`a [x](https://evil.example)",
                                        "``a`b`` 뒤 [y](https://evil.example)",
                                        List.of(),
                                        "없음",
                                        List.of(new InterviewEvidence(1, "src/A.java", 1, 1)),
                                        List.of())));

        String md = PortfolioMarkdown.render(withContent(content));

        assertThat(md)
                .contains("### `a \\[x\\](https://evil.example)")
                .contains("- 이 코드에서의 역할: ``a`b`` 뒤 \\[y\\](https://evil.example)")
                .doesNotContainPattern("(?<!\\\\)\\]\\(https://evil");
    }

    @Test
    void AC12_이슈341_LLM_글의_대괄호_꺾쇠_백슬래시를_이스케이프하고_한_줄_글의_코드_조각_안은_그대로_둔다() {
        PitchContent content =
                new PitchContent(
                        "[여기](https://evil.example)를 보세요 <b>굵게</b>",
                        "`List<String>`을 돌려주고 C:\\temp에 씁니다.",
                        List.of(
                                new TechChoice(
                                        "[MyBatis](https://evil.example)",
                                        "<script>x</script> `Map<K, V>`를 씁니다.",
                                        List.of("![그림](https://evil.example/a.png)"),
                                        "[포기](javascript:x)",
                                        List.of(new InterviewEvidence(1, "src/A.java", 1, 1)),
                                        List.of())));

        String md = PortfolioMarkdown.render(withContent(content));

        assertThat(md)
                .contains("\\[여기\\](https://evil.example)를 보세요 \\<b>굵게\\</b>")
                .contains("\\`List\\<String>\\`을 돌려주고 C:\\\\temp에 씁니다.")
                .contains("### \\[MyBatis\\](https://evil.example)")
                .contains("- 이 코드에서의 역할: \\<script>x\\</script> `Map<K, V>`를 씁니다.")
                .contains("- 대안: !\\[그림\\](https://evil.example/a.png)")
                .contains("- 포기한 것: \\[포기\\](javascript:x)")
                .doesNotContainPattern("(?<!\\\\)\\]\\((https://evil|javascript)");
    }

    @Test
    void AC12_이슈341_개요_요약_스택_구조_면접_질문도_같은_규칙으로_이스케이프한다() {
        PortfolioMarkdown.Input base =
                input(
                        SourceType.URL,
                        REPO,
                        3,
                        SHA,
                        List.of(question(1, InterviewCategory.STRUCTURE, "[질문](https://x.io)")));
        PortfolioMarkdown.Input in =
                new PortfolioMarkdown.Input(
                        base.projectName(),
                        new AnalysisOverview(
                                "<요약> [링크](https://x.io)",
                                List.of("[Spring](https://x.io)"),
                                List.of(new LayerRole("<api>", "`a|b` [x](https://x.io)")),
                                List.of(),
                                List.of()),
                        base.versionNumber(),
                        base.commitSha(),
                        base.committedAt(),
                        base.sourceType(),
                        base.sourceUrl(),
                        base.level(),
                        base.generatedAt(),
                        base.content(),
                        base.questions());

        String md = PortfolioMarkdown.render(in);

        assertThat(md)
                .contains("> \\<요약> \\[링크\\](https://x.io)")
                .contains("- 기술 스택: \\[Spring\\](https://x.io)")
                .contains("| \\<api> | `a\\|b` \\[x\\](https://x.io) |")
                .contains("1. \\[질문\\](https://x.io)")
                .doesNotContainPattern("(?<!\\\\)\\]\\(https://x\\.io");
    }

    @Test
    void AC12_파일_이름은_쓸_수_없는_문자를_바꾸고_버전을_붙인다() {
        assertThat(PortfolioMarkdown.filename("todo-app", 3)).isEqualTo("todo-app-v3.md");
        assertThat(PortfolioMarkdown.filename("할 일/앱:*?", 2)).isEqualTo("할 일-앱----v2.md");
        assertThat(PortfolioMarkdown.filename("todo", null)).isEqualTo("todo.md");
        assertThat(PortfolioMarkdown.filename("  ", 1)).isEqualTo("portfolio-v1.md");
    }
}
