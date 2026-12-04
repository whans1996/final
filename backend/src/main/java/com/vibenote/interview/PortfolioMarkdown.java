package com.vibenote.interview;

import com.vibenote.analysis.SourceType;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.common.Level;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 포트폴리오 Markdown (I-2 AC12·AC13, 3절 예시 순서). 순수 함수: 입력 → 문자열. 근거는 GitHub 저장소이고 커밋을 알면 커밋 고정 링크, 아니면
 * {@code `path:L12-L30`}이다.
 */
public final class PortfolioMarkdown {

    static final String FOOTER =
            "바이브노트(VibeNote)로 만든 문서입니다. 설명은 AI가 코드를 읽고 만든 것이니 근거 코드와 함께 확인해 주세요.";

    private static final Pattern GITHUB =
            Pattern.compile("^https://github\\.com/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$");

    /**
     * 줄 맨 앞에서 블록이 되는 모양 (#341, CommonMark): ATX 제목, 인용, 글머리 목록, 가로줄, setext 밑줄({@code =}·{@code
     * -}), {@code ~} 코드 울타리. 백틱 울타리·표({@code |})·HTML({@code <})은 {@link #blockText}가 글자 단위로 이미
     * 막는다. 블록이 되지 않는 모양({@code **굵게**}, {@code #태그})은 그대로 둔다.
     */
    private static final Pattern BLOCK_START =
            Pattern.compile(
                    "#{1,6}(\\s|$)|>|[-+*](\\s|$)|([-*_])(\\s*\\3){2,}\\s*$|(=+|-+)\\s*$|~{3,}");

    /** 번호 목록 {@code 1. }·{@code 2) } — 숫자 뒤 표시만 이스케이프한다 ({@code 3.5배}는 목록이 아니다). */
    private static final Pattern ORDERED_LIST = Pattern.compile("\\d{1,9}([.)])(\\s|$)");

    /** 파일 이름에 쓸 수 없는 문자 (Windows 기준 + 제어 문자). */
    private static final Pattern FILENAME_UNSAFE = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");

    private static final Map<InterviewCategory, String> CATEGORY_LABELS =
            new EnumMap<>(
                    Map.of(
                            InterviewCategory.STRUCTURE, "구조",
                            InterviewCategory.TECH_CHOICE, "기술 선택 이유",
                            InterviewCategory.FLOW, "핵심 흐름",
                            InterviewCategory.LIMITATION, "한계와 개선",
                            InterviewCategory.NOT_MINE, "내가 안 만든 부분"));

    private PortfolioMarkdown() {}

    /**
     * @param projectName 프로젝트 이름 (제목·파일 이름)
     * @param overview 분석 개요 (없으면 null: 요약·스택·구조를 뺀다)
     * @param versionNumber 버전 번호 (없으면 null: 버전 줄을 뺀다)
     * @param commitSha 버전 커밋 (없으면 null)
     * @param committedAt 커밋 시각 (없으면 null)
     * @param sourceType 분석 소스
     * @param sourceUrl 저장소 주소 (URL 소스만)
     * @param level 설명 수준
     * @param generatedAt 소개 자료를 만든 시각 (KST)
     * @param content 소개 자료 (DONE)
     * @param questions 면접 질문 (DONE이 아니면 빈 목록: 면접 절을 뺀다)
     */
    public record Input(
            String projectName,
            AnalysisOverview overview,
            Integer versionNumber,
            String commitSha,
            LocalDateTime committedAt,
            SourceType sourceType,
            String sourceUrl,
            Level level,
            LocalDateTime generatedAt,
            PitchContent content,
            List<InterviewQuestionRow> questions) {}

    /** 내려받을 파일 이름: {@code {프로젝트 이름}-v{n}.md} (버전이 없으면 {@code -v{n}} 없음). */
    public static String filename(String projectName, Integer versionNumber) {
        String base =
                FILENAME_UNSAFE
                        .matcher(projectName == null ? "" : projectName)
                        .replaceAll("-")
                        .strip();
        if (base.isEmpty()) {
            base = "portfolio";
        }
        return base + (versionNumber == null ? "" : "-v" + versionNumber) + ".md";
    }

    public static String render(Input in) {
        List<String> out = new ArrayList<>();
        out.add("# " + text(in.projectName()));
        AnalysisOverview overview = in.overview();
        if (overview != null && notBlank(overview.summary())) {
            out.add("");
            out.add("> " + text(overview.summary()));
        }
        out.add("");
        if (in.versionNumber() != null) {
            String version = "- 버전: v" + in.versionNumber();
            if (in.commitSha() != null) {
                version +=
                        " · 커밋 `"
                                + in.commitSha().substring(0, Math.min(7, in.commitSha().length()))
                                + "`";
                if (in.committedAt() != null) {
                    version += " (" + in.committedAt().toLocalDate() + ")";
                }
            }
            out.add(version);
        }
        if (overview != null && overview.techStack() != null && !overview.techStack().isEmpty()) {
            out.add(
                    "- 기술 스택: "
                            + overview.techStack().stream()
                                    .map(PortfolioMarkdown::text)
                                    .collect(Collectors.joining(", ")));
        }
        out.add(
                "- 설명 수준: "
                        + levelLabel(in.level())
                        + " · 바이브노트 분석 "
                        + (in.generatedAt() == null ? "" : in.generatedAt().toLocalDate()));

        PitchContent content = in.content();
        section(out, "30초 소개", content.shortScript());
        section(out, "2분 소개", content.longScript());

        out.add("");
        out.add("## 기술 선택 이유");
        for (TechChoice choice : content.techChoices()) {
            out.add("");
            out.add("### " + text(choice.name()));
            out.add("");
            out.add("- 이 코드에서의 역할: " + text(choice.role()));
            if (choice.alternatives() != null && !choice.alternatives().isEmpty()) {
                out.add(
                        "- 대안: "
                                + choice.alternatives().stream()
                                        .map(PortfolioMarkdown::text)
                                        .collect(Collectors.joining(", ")));
            }
            out.add("- 포기한 것: " + text(choice.tradeoff()));
            out.add("- 근거: " + evidence(choice.evidence(), in));
        }

        if (overview != null && overview.layers() != null && !overview.layers().isEmpty()) {
            out.add("");
            out.add("## 구조");
            out.add("");
            out.add("| 레이어 | 역할 |");
            out.add("|---|---|");
            overview.layers()
                    .forEach(l -> out.add("| " + cell(l.layer()) + " | " + cell(l.role()) + " |"));
        }

        if (!in.questions().isEmpty()) {
            out.add("");
            out.add("## 면접 예상 질문");
            for (InterviewCategory category : InterviewCategory.values()) {
                List<InterviewQuestionRow> group =
                        in.questions().stream().filter(q -> q.getCategory() == category).toList();
                if (group.isEmpty()) {
                    continue;
                }
                out.add("");
                out.add("### " + CATEGORY_LABELS.get(category));
                out.add("");
                int no = 1;
                for (InterviewQuestionRow q : group) {
                    out.add(no++ + ". " + text(q.getQuestion()));
                    if (q.getKeyPoints() != null) {
                        Arrays.stream(q.getKeyPoints())
                                .forEach(p -> out.add("   - 핵심 포인트: " + text(p)));
                    }
                    if (q.getEvidence() != null && q.getEvidence().length > 0) {
                        out.add("   - 근거: " + evidence(List.of(q.getEvidence()), in));
                    }
                }
            }
        }

        out.add("");
        out.add("---");
        out.add("");
        out.add(FOOTER);
        return String.join("\n", out) + "\n";
    }

    private static void section(List<String> out, String title, String body) {
        out.add("");
        out.add("## " + title);
        out.add("");
        out.add(body == null ? "" : block(body));
    }

    /**
     * 여러 줄 LLM 본문 (#341): {@link #blockText} 뒤 줄마다 들여쓰기를 없애고(들여 쓴 코드 블록 방지), 줄 맨 앞의 블록 모양(제목·인용·
     * 목록·번호 목록·가로줄·setext 밑줄·{@code ~} 울타리)을 {@code \}로 이스케이프한다. 빈 줄(문단 나눔)은 그대로 둔다.
     */
    static String block(String body) {
        return blockText(body.strip())
                .lines()
                .map(String::strip)
                .map(PortfolioMarkdown::escapeLineStart)
                .collect(Collectors.joining("\n"));
    }

    private static String escapeLineStart(String line) {
        if (line.isEmpty()) {
            return line;
        }
        Matcher ordered = ORDERED_LIST.matcher(line);
        if (ordered.lookingAt()) {
            return line.substring(0, ordered.start(1)) + "\\" + line.substring(ordered.start(1));
        }
        if (BLOCK_START.matcher(line).lookingAt()) {
            return "\\" + line;
        }
        return line;
    }

    /**
     * 여러 줄 본문은 코드 조각을 인정하지 않는다 (#341 리뷰): Markdown은 블록(문단·울타리·HTML 블록)을 먼저 나누므로 줄·빈 줄을 넘는 백틱 구간을
     * 코드로 보고 건너뛰면 그 안의 HTML·링크가 렌더링에서 살아난다. 소개는 말로 읽는 스크립트라 백틱까지 {@code \ [ ] < ` |}를 모두 글자로 만든다
     * ({@code |}는 GFM 표, 백틱은 울타리·코드 조각을 막는다).
     */
    private static String blockText(String value) {
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if ("\\[]<`|".indexOf(c) >= 0) {
                sb.append('\\');
            }
            sb.append(c);
        }
        return sb.toString();
    }

    /** 한 줄 LLM 글: 줄바꿈을 없애고 인라인 이스케이프. */
    private static String text(String value) {
        return inline(oneLine(value));
    }

    /**
     * 한 줄 글의 링크·이미지·HTML·이스케이프 문자를 글자로 (#341): 코드 조각(같은 길이 백틱으로 닫힌 구간) 밖의 {@code \ [ ] <}를 {@code
     * \}로 이스케이프한다. 코드 조각 안은 백슬래시가 그대로 보이므로 건드리지 않는다.
     */
    static String inline(String value) {
        StringBuilder sb = new StringBuilder(value.length() + 8);
        int i = 0;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (c == '`') {
                int run = backtickRun(value, i);
                int close = closingRun(value, i + run, run);
                int end = close < 0 ? i + run : close + run;
                sb.append(value, i, end);
                i = end;
                continue;
            }
            if (c == '\\' || c == '[' || c == ']' || c == '<') {
                sb.append('\\');
            }
            sb.append(c);
            i++;
        }
        return sb.toString();
    }

    private static int backtickRun(String value, int from) {
        int end = from;
        while (end < value.length() && value.charAt(end) == '`') {
            end++;
        }
        return end - from;
    }

    /** {@code from}부터 길이가 정확히 {@code run}인 백틱 묶음의 시작 위치, 없으면 -1. */
    private static int closingRun(String value, int from, int run) {
        int i = from;
        while (i < value.length()) {
            if (value.charAt(i) == '`') {
                int length = backtickRun(value, i);
                if (length == run) {
                    return i;
                }
                i += length;
            } else {
                i++;
            }
        }
        return -1;
    }

    private static String evidence(List<InterviewEvidence> evidence, Input in) {
        String base = permalinkBase(in);
        return evidence.stream()
                .map(
                        e -> {
                            String lines =
                                    e.startLine() == e.endLine()
                                            ? "L" + e.startLine()
                                            : "L" + e.startLine() + "-L" + e.endLine();
                            if (base == null) {
                                return "`" + e.path().replace("`", "'") + ":" + lines + "`";
                            }
                            return "["
                                    + linkText(e.path() + "#" + lines)
                                    + "]("
                                    + base
                                    + encodePath(e.path())
                                    + "#"
                                    + lines
                                    + ")";
                        })
                .collect(Collectors.joining(", "));
    }

    /** GitHub 저장소이고 커밋을 알면 {@code https://github.com/o/r/blob/{sha}/}, 아니면 null. */
    static String permalinkBase(Input in) {
        if (in.sourceType() != SourceType.URL || in.sourceUrl() == null || in.commitSha() == null) {
            return null;
        }
        String url = in.sourceUrl().strip();
        if (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (url.endsWith(".git")) {
            url = url.substring(0, url.length() - 4);
        }
        if (!GITHUB.matcher(url).matches()) {
            return null;
        }
        return url + "/blob/" + in.commitSha() + "/";
    }

    private static String encodePath(String path) {
        return Arrays.stream(path.split("/"))
                .map(s -> URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20"))
                .collect(Collectors.joining("/"));
    }

    private static String linkText(String text) {
        return oneLine(text).replace("\\", "\\\\").replace("[", "\\[").replace("]", "\\]");
    }

    private static String cell(String value) {
        return text(value).replace("|", "\\|");
    }

    private static String oneLine(String value) {
        return value == null ? "" : value.replaceAll("\\R", " ").strip();
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    static String levelLabel(Level level) {
        if (level == null) {
            return "";
        }
        return switch (level) {
            case BEGINNER -> "입문";
            case JUNIOR -> "주니어";
            case SENIOR -> "숙련";
        };
    }
}
