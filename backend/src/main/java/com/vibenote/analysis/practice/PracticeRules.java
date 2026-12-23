package com.vibenote.analysis.practice;

import com.vibenote.analysis.pipeline.FileSelector;
import com.vibenote.analysis.pipeline.Layer;
import com.vibenote.analysis.structure.WorkBudget;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * UX-7 AC89 "실무 수준으로 고쳐 보기" 과제를 규칙으로 찾는다 (AI 없음). 파일 원문을 줄 단위로 훑어 규칙마다 처음 걸린 곳을 근거 줄로 남긴다.
 *
 * <p>결과는 결정적이다: 파일은 경로순, 규칙은 {@link Rule} 선언 순(중요한 것 먼저)으로 본다. 1차로 규칙마다 하나씩 최대 {@code max}개를 고르고,
 * 2개가 안 되면 이미 걸린 규칙의 다른 위치로 2개까지 채운다. 테스트 파일(경로에 {@code /test/}·{@code __tests__}, 이름에 {@code
 * .spec.}·{@code .test.}·{@code Test.java})은 {@link Rule#TEST_WITHOUT_ASSERT}만 본다 (AS-1 AC3).
 *
 * <p>비밀값 규칙은 값을 돌려주지 않는다. 근거는 줄 번호뿐이다.
 */
public final class PracticeRules {

    /** 한 번에 주는 과제 최대 수 */
    public static final int MAX_TASKS = 3;

    /** 1차 결과가 이보다 적으면 같은 규칙의 다른 위치로 채운다 */
    static final int MIN_TASKS = 2;

    private PracticeRules() {}

    /** 규칙. 선언 순서가 우선순위다. 문구는 입문자용 해요체 한 문장 */
    public enum Rule {
        HARDCODED_SECRET(
                "비밀값을 코드에 적음: 환경 변수로 옮겨 보기",
                "비밀번호나 키를 코드에 적어 두면 저장소를 본 누구나 그 값을 쓸 수 있어요.",
                "값을 환경 변수나 저장소 밖 설정 파일로 옮기고 코드에서는 ${DB_PASSWORD}처럼 읽어 오세요. 이미 올린 키는 새로"
                        + " 발급받는 게 안전해요."),
        MYBATIS_RAW_PARAM(
                "MyBatis ${}를 #{}로 바꿔 보기",
                "${}는 값을 SQL에 글자 그대로 끼워 넣어서, 사용자가 보낸 값이 들어가면 SQL이 바뀔 수 있어요 (SQL 주입).",
                "값은 #{이름}으로 바꾸세요. 정렬 컬럼처럼 #{}를 쓸 수 없는 자리는 코드에 정해 둔 이름만 넣도록 막아 보세요."),
        EMPTY_CATCH(
                "빈 catch 블록 채워 보기",
                "예외를 잡고 아무것도 하지 않으면 문제가 생겨도 조용히 넘어가서 원인을 찾기 어려워요.",
                "최소한 로그를 남기고, 여기서 해결할 수 없으면 의미 있는 예외로 바꿔 다시 던져 보세요."),
        TRANSACTIONAL_SELF_CALL(
                "같은 클래스에서 부른 @Transactional 고쳐 보기",
                "스프링 트랜잭션은 다른 객체가 부를 때 적용돼요. 같은 클래스 안에서 바로 부르면 그 메서드의 @Transactional은 듣지 않아요.",
                "부르는 쪽 메서드에 @Transactional을 붙이거나, 그 메서드를 다른 서비스로 옮겨서 불러 보세요."),
        FIELD_INJECTION(
                "필드 주입을 생성자 주입으로 바꿔 보기",
                "필드에 @Autowired를 붙이면 테스트에서 가짜 객체를 넣기 어렵고, 꼭 필요한 의존성이 빠져도 실행 전까지 알 수 없어요.",
                "필드를 private final로 바꾸고 생성자 매개변수로 받아 보세요. 생성자가 하나면 @Autowired는 없어도 돼요."),
        TEST_WITHOUT_ASSERT(
                "확인 없는 테스트에 검증 넣기",
                "실행만 하고 결과를 확인하지 않는 테스트는 기능이 망가져도 통과할 수 있어요.",
                "기대한 결과를 assertThat(…)이나 expect(…)로 확인하는 줄을 넣어 보세요."),
        SYSTEM_OUT(
                "System.out 대신 로거 쓰기",
                "System.out.println이나 printStackTrace는 로그 수준을 나눌 수 없고 운영 서버에서 어디에 남는지 찾기 어려워요.",
                "SLF4J 로거(LoggerFactory.getLogger)를 두고 log.info(\"…\")나 log.error(\"…\", e)로 바꿔"
                        + " 보세요."),
        CONSOLE_LOG(
                "console.log 정리하기",
                "console.log가 남아 있으면 사용자 브라우저 콘솔에 내부 데이터가 보이고 꼭 봐야 할 경고가 묻혀요.",
                "디버깅이 끝난 console.log는 지우고, 남겨야 할 오류는 화면 알림이나 console.error로 바꿔 보세요."),
        SELECT_STAR(
                "SELECT * 대신 필요한 컬럼만 고르기",
                "SELECT *는 쓰지 않는 컬럼까지 가져오고, 테이블에 컬럼이 늘면 결과가 모르게 바뀌어요.",
                "실제로 쓰는 컬럼 이름을 적고 결과 매핑(resultMap·DTO)과 맞춰 보세요.");

        private final String title;
        private final String why;
        private final String fixHint;

        Rule(String title, String why, String fixHint) {
            this.title = title;
            this.why = why;
            this.fixHint = fixHint;
        }

        public String title() {
            return title;
        }

        public String why() {
            return why;
        }

        public String fixHint() {
            return fixHint;
        }
    }

    /** 훑을 파일 하나 */
    public record Source(long fileId, String path, String content) {}

    /** 찾은 곳 하나. 줄 번호는 1부터, endLine은 startLine 이상 */
    public record Finding(Rule rule, long fileId, String path, int startLine, int endLine) {}

    private static final Set<String> JAVA = Set.of("java");
    private static final Set<String> SCRIPT =
            Set.of("js", "mjs", "cjs", "jsx", "ts", "tsx", "vue", "svelte");
    private static final Set<String> CONFIG = Set.of("yml", "yaml", "properties");
    private static final Set<String> CODE =
            Set.of("java", "kt", "js", "mjs", "cjs", "jsx", "ts", "tsx", "vue", "svelte", "py");

    private static final Pattern AUTOWIRED = Pattern.compile("@Autowired\\b(?:\\s*\\([^)]*\\))?");

    /** 접근 제어자·final·static 뒤 타입과 이름, 세미콜론으로 끝나는 필드 선언 (괄호가 있으면 메서드·생성자) */
    private static final Pattern FIELD_DECL =
            Pattern.compile(
                    "^(?:@\\w+(?:\\([^)]*\\))?\\s+)*(?:(?:private|protected|public|static|final|transient|volatile)\\s+)*"
                        + "[A-Za-z_][\\w.]*(?:<[^;()]*>)?(?:\\[\\])*\\s+[A-Za-z_]\\w*\\s*;\\s*(?://.*)?$");

    private static final Pattern SYSTEM_OUT_PATTERN =
            Pattern.compile("\\bSystem\\.(?:out|err)\\.print|\\.printStackTrace\\(\\s*\\)");

    private static final Pattern CONSOLE_LOG_PATTERN = Pattern.compile("\\bconsole\\.log\\s*\\(");

    private static final Pattern SELECT_STAR_PATTERN =
            Pattern.compile("(?i)\\bselect\\s+(?:distinct\\s+)?\\*(?=\\s|$|,)");

    /** catch 머리. group 1 = 여는 중괄호 뒤 나머지 */
    private static final Pattern CATCH_HEAD =
            Pattern.compile("\\bcatch\\b\\s*(?:\\([^)]*\\))?\\s*\\{(.*)$");

    /** 코드 속 비밀 대입: 식별자 (= : :=) "리터럴". group 1 = 식별자, group 3 = 값 */
    private static final Pattern CODE_SECRET =
            Pattern.compile(
                    "([A-Za-z_$][\\w$]*)[\"']?\\s*(?::\\s*[A-Za-z_][\\w<>\\[\\]]*\\s*)?(?:=|:|:=)\\s*([\"'`])([^\"'`\\s]+)\\2");

    /** 설정 파일 항목: 키 (: =) 값. group 1 = 키, group 2 = 값 */
    private static final Pattern CONFIG_ENTRY =
            Pattern.compile("^\\s*([A-Za-z0-9_.\\-\\[\\]]+)\\s*[:=]\\s*(.*?)\\s*$");

    private static final Pattern ENV_ONLY = Pattern.compile("^[\"']?\\$\\{[^:}]+\\}[\"']?$");

    private static final List<String> SECRET_SUFFIXES =
            List.of(
                    "password",
                    "passwd",
                    "secret",
                    "secretkey",
                    "apikey",
                    "privatekey",
                    "accesskey",
                    "clientsecret");

    /** 파일 전체를 읽는 규칙이 요청 하나에서 볼 글자 수와 시간. 보통 프로젝트(선정 30개·테스트 50개)는 닿지 않는다. */
    private static final long DEEP_CHARS = 5_000_000;

    private static final Duration DEEP_TIME = Duration.ofSeconds(3);

    /**
     * 과제를 고른다.
     *
     * @param sources 훑을 파일들 (순서 무관, 경로순으로 다시 정렬한다)
     * @param max 최대 과제 수 (보통 {@link #MAX_TASKS})
     */
    public static List<Finding> select(List<Source> sources, int max) {
        Map<Rule, List<Finding>> byRule = new EnumMap<>(Rule.class);
        List<Source> sorted =
                sources.stream()
                        .filter(s -> s.content() != null)
                        .sorted(
                                Comparator.comparing(Source::path)
                                        .thenComparingLong(Source::fileId))
                        .toList();
        WorkBudget budget = new WorkBudget(DEEP_CHARS, DEEP_TIME);
        for (Source source : sorted) {
            for (Finding f : scan(source, budget)) {
                byRule.computeIfAbsent(f.rule(), r -> new ArrayList<>()).add(f);
            }
        }
        List<Finding> picked = new ArrayList<>();
        for (Rule rule : Rule.values()) {
            List<Finding> found = byRule.get(rule);
            if (found != null && picked.size() < max) picked.add(found.get(0));
        }
        int target = Math.min(MIN_TASKS, max);
        for (Rule rule : Rule.values()) {
            List<Finding> found = byRule.get(rule);
            if (found == null) continue;
            for (int i = 1; i < found.size() && picked.size() < target; i++) {
                picked.add(found.get(i));
            }
        }
        return List.copyOf(picked);
    }

    /** 파일 하나에서 모든 규칙의 모든 위치 (줄 순서). 규칙마다 한 파일에서 여러 번 걸릴 수 있다 */
    static List<Finding> scan(Source source) {
        return scan(source, WorkBudget.unlimited());
    }

    private static List<Finding> scan(Source source, WorkBudget budget) {
        String ext = extension(source.path());
        List<Finding> out = new ArrayList<>();
        if (isTestPath(source.path())) {
            if (JAVA.contains(ext)) {
                deep(
                        out,
                        Rule.TEST_WITHOUT_ASSERT,
                        source,
                        budget,
                        PracticeCodeScan::javaTestsWithoutCheck);
            } else if (SCRIPT.contains(ext)) {
                deep(
                        out,
                        Rule.TEST_WITHOUT_ASSERT,
                        source,
                        budget,
                        PracticeCodeScan::jsTestsWithoutCheck);
            }
            return out;
        }
        if (ext.equals("xml")) {
            deep(out, Rule.MYBATIS_RAW_PARAM, source, budget, PracticeCodeScan::rawParamsInXml);
        }
        if (JAVA.contains(ext)) {
            deep(out, Rule.MYBATIS_RAW_PARAM, source, budget, PracticeCodeScan::rawParamsInJava);
            deep(
                    out,
                    Rule.TRANSACTIONAL_SELF_CALL,
                    source,
                    budget,
                    PracticeCodeScan::transactionalSelfCalls);
        }
        String[] lines = source.content().split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.strip();
            int no = i + 1;
            if (CONFIG.contains(ext)) {
                if (!trimmed.startsWith("#") && configSecret(trimmed)) {
                    out.add(finding(Rule.HARDCODED_SECRET, source, no, no));
                }
                continue;
            }
            if (isComment(trimmed)) continue;
            if (CODE.contains(ext) && codeSecret(line)) {
                out.add(finding(Rule.HARDCODED_SECRET, source, no, no));
            }
            if (JAVA.contains(ext) || SCRIPT.contains(ext)) {
                int end = emptyCatchEnd(lines, i);
                if (end > 0) out.add(finding(Rule.EMPTY_CATCH, source, no, end));
            }
            if (JAVA.contains(ext)) {
                int end = fieldInjectionEnd(lines, i);
                if (end > 0) out.add(finding(Rule.FIELD_INJECTION, source, no, end));
                if (SYSTEM_OUT_PATTERN.matcher(line).find()) {
                    out.add(finding(Rule.SYSTEM_OUT, source, no, no));
                }
            }
            if (SCRIPT.contains(ext) && CONSOLE_LOG_PATTERN.matcher(line).find()) {
                out.add(finding(Rule.CONSOLE_LOG, source, no, no));
            }
            if ((ext.equals("xml") || JAVA.contains(ext))
                    && SELECT_STAR_PATTERN.matcher(line).find()) {
                out.add(finding(Rule.SELECT_STAR, source, no, no));
            }
        }
        return out;
    }

    /**
     * 파일 전체를 읽는 규칙 하나. 요청 하나의 글자 수·시간 상한({@link #DEEP_CHARS}·{@link #DEEP_TIME})을 넘거나 너무 깊게 겹친 코드면
     * 조용히 건너뛴다: 과제가 줄 뿐 화면은 열린다
     */
    private static void deep(
            List<Finding> out,
            Rule rule,
            Source source,
            WorkBudget budget,
            Function<String, List<Integer>> lines) {
        try {
            budget.spend(source.content().length());
            lines.apply(source.content()).forEach(no -> out.add(finding(rule, source, no, no)));
        } catch (WorkBudget.Exhausted | StackOverflowError e) {
            // 이 규칙만 건너뛴다
        }
    }

    private static Finding finding(Rule rule, Source source, int start, int end) {
        return new Finding(rule, source.fileId(), source.path(), start, end);
    }

    /** {@code i}번째 줄이 빈 catch의 시작이면 닫는 줄 번호(1부터), 아니면 0 */
    private static int emptyCatchEnd(String[] lines, int i) {
        Matcher m = CATCH_HEAD.matcher(lines[i]);
        if (!m.find()) return 0;
        String rest = m.group(1).strip();
        if (rest.startsWith("}")) return i + 1;
        if (!rest.isEmpty()) return 0;
        for (int j = i + 1; j < lines.length; j++) {
            String t = lines[j].strip();
            if (t.isEmpty()) continue;
            return t.startsWith("}") ? j + 1 : 0;
        }
        return 0;
    }

    /** {@code i}번째 줄의 {@code @Autowired}가 필드에 붙었으면 필드 선언 줄 번호(1부터), 아니면 0 */
    private static int fieldInjectionEnd(String[] lines, int i) {
        String line = lines[i].strip();
        Matcher m = AUTOWIRED.matcher(line);
        if (!m.find()) return 0;
        String after = line.substring(m.end()).strip();
        if (!after.isEmpty()) {
            return FIELD_DECL.matcher(after).matches() ? i + 1 : 0;
        }
        for (int j = i + 1; j < lines.length && j <= i + 3; j++) {
            String t = lines[j].strip();
            if (t.isEmpty() || (t.startsWith("@") && !t.contains(" "))) continue;
            return FIELD_DECL.matcher(t).matches() ? j + 1 : 0;
        }
        return 0;
    }

    private static boolean codeSecret(String line) {
        Matcher m = CODE_SECRET.matcher(line);
        while (m.find()) {
            String name = m.group(1);
            String value = m.group(3);
            if (isSecretName(name) && !looksLikeName(name, value)) return true;
        }
        return false;
    }

    private static boolean configSecret(String trimmed) {
        Matcher m = CONFIG_ENTRY.matcher(trimmed);
        if (!m.matches()) return false;
        String key = m.group(1);
        String value = m.group(2);
        int comment = value.indexOf(" #");
        if (comment >= 0) value = value.substring(0, comment).strip();
        if (value.isEmpty() || value.equals("\"\"") || value.equals("''")) return false;
        if (ENV_ONLY.matcher(value).matches()) return false;
        String last = key.substring(key.lastIndexOf('.') + 1);
        return isSecretName(last);
    }

    /** 식별자 마지막 단어가 비밀 키워드인지 (대소문자·{@code _}·{@code -} 무시) */
    static boolean isSecretName(String name) {
        String normalized = name.replaceAll("[_\\-]", "").toLowerCase(Locale.ROOT);
        return SECRET_SUFFIXES.stream().anyMatch(normalized::endsWith);
    }

    /**
     * 값이 비밀값이 아니라 이름·화면 글로 보이면 건너뛴다: 키워드 그대로({@code PASSWORD_PARAM = "password"}), 식별자와 같은 값, 환경변수
     * 참조, 한글 등 ASCII 밖 글자가 든 화면 문구.
     */
    private static boolean looksLikeName(String name, String value) {
        String v = value.replaceAll("[_\\-.]", "").toLowerCase(Locale.ROOT);
        String n = name.replaceAll("[_\\-]", "").toLowerCase(Locale.ROOT);
        return SECRET_SUFFIXES.contains(v)
                || v.equals(n)
                || value.startsWith("${")
                || !value.chars().allMatch(c -> c < 128);
    }

    private static boolean isComment(String trimmed) {
        return trimmed.startsWith("//")
                || trimmed.startsWith("*")
                || trimmed.startsWith("/*")
                || trimmed.startsWith("<!--")
                || trimmed.startsWith("#");
    }

    static boolean isTestPath(String path) {
        // 분석이 테스트로 보는 파일(tests/·e2e/ 폴더, *IT.java 포함)과 같은 기준
        if (FileSelector.layer(path, null) == Layer.TEST) {
            return true;
        }
        String p = path.replace('\\', '/');
        String name = p.substring(p.lastIndexOf('/') + 1);
        return p.contains("/test/")
                || p.startsWith("test/")
                || p.contains("__tests__/")
                || name.contains(".spec.")
                || name.contains(".test.")
                || name.endsWith("Test.java")
                || name.endsWith("Tests.java");
    }

    private static String extension(String path) {
        int dot = path.lastIndexOf('.');
        return dot < 0 ? "" : path.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
