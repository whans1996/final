package com.vibenote.analysis.qa;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 코드 Q&A 키워드 후보 고르기 (docs/specs/WP-11-qa-search.md AC19·AC27, 6절 "키워드 점수"). 파일을 60줄 조각(10줄 겹침)으로
 * 나누고, 질문 낱말로 조각마다 BM25 비슷한 점수(경로 일치는 2배)를 매겨 상위 조각을 고른다. 어느 파일을 볼 수 있는지(주인은 인덱스 전체, 남은 선정 파일만)는
 * 파일을 읽는 쪽이 정한다.
 */
public final class ChunkRetriever {

    static final int CHUNK_LINES = 60;
    static final int OVERLAP = 10;

    /** 조각 하나의 글자 상한. 아주 긴 줄(압축된 JS 등)은 여기서 끊는다. */
    static final int MAX_CHUNK_CHARS = 3000;

    /** 임베딩 재정렬 후보 수. */
    public static final int CANDIDATES = 40;

    static final int PROMPT_CHUNKS = 6;
    static final int PROMPT_CHARS = 12_000;

    /** 질문 낱말 상한. 500자 질문이어도 파일을 고르는 SQL의 LIKE 조건이 너무 많아지지 않게 앞에서부터 자른다. */
    static final int MAX_TERMS = 30;

    private static final double K1 = 1.2;
    private static final double B = 0.75;

    private static final Pattern WORD = Pattern.compile("[A-Za-z0-9_]+|[가-힣]+");
    private static final Pattern CAMEL = Pattern.compile("[A-Z]+(?![a-z])|[A-Z]?[a-z]+|[0-9]+");

    /** 한글 낱말 끝 조사 (긴 것부터). 떼고 남은 것이 2자 이상일 때만 뗀다. */
    private static final List<String> PARTICLES =
            List.of(
                    "에서는", "으로는", "에서", "으로", "에게", "까지", "부터", "하고", "은", "는", "이", "가", "을", "를",
                    "의", "에", "로", "와", "과", "도", "만");

    private static final Set<String> STOPWORDS =
            Set.of(
                    "the", "a", "an", "is", "are", "how", "what", "where", "why", "when", "does",
                    "do", "in", "of", "to", "and", "or", "it", "this", "that", "for", "on", "어디",
                    "어디서", "어디에", "어떻게", "무엇", "무엇을", "뭐", "왜", "언제", "있나요", "하나요", "되나요", "거나요",
                    "인가요", "나요", "어떤", "이유", "코드", "파일", "부분", "설명", "해주세요", "알려주세요", "프로젝트", "이것",
                    "그것", "여기", "어느", "무슨");

    /** 자주 묻는 한글 낱말 → 코드에 나오는 영어 낱말. 임베딩을 쓸 수 없을 때 한글 질문도 키워드로 찾게 한다. */
    private static final Map<String, List<String>> SYNONYMS =
            Map.ofEntries(
                    Map.entry("저장", List.of("save", "repository", "mapper", "persist", "insert")),
                    Map.entry("트랜잭션", List.of("transaction", "transactional")),
                    Map.entry("오류", List.of("error", "exception", "handler")),
                    Map.entry("에러", List.of("error", "exception", "handler")),
                    Map.entry("예외", List.of("exception", "throw", "catch")),
                    Map.entry("시작", List.of("main", "application", "bootstrap")),
                    Map.entry("로그인", List.of("login", "auth", "token")),
                    Map.entry("인증", List.of("auth", "security", "jwt", "token")),
                    Map.entry("가입", List.of("signup", "register", "join")),
                    Map.entry("비밀번호", List.of("password")),
                    Map.entry("회원", List.of("user", "member")),
                    Map.entry("사용자", List.of("user")),
                    Map.entry("주문", List.of("order")),
                    Map.entry("결제", List.of("payment", "pay")),
                    Map.entry("설정", List.of("config", "configuration", "properties")),
                    Map.entry("데이터베이스", List.of("repository", "mapper", "sql", "entity")),
                    Map.entry("조회", List.of("find", "get", "select", "query")),
                    Map.entry("삭제", List.of("delete", "remove")),
                    Map.entry("수정", List.of("update", "edit")),
                    Map.entry("요청", List.of("request", "controller")),
                    Map.entry("응답", List.of("response")),
                    Map.entry("검증", List.of("valid", "validate", "validation")),
                    Map.entry("테스트", List.of("test")),
                    Map.entry("라우터", List.of("router", "route")),
                    Map.entry("화면", List.of("view", "page", "component")));

    /** 미리 정한 질문(AC31)마다 더하는 낱말. */
    private static final Map<String, List<String>> PRESET_TERMS =
            Map.of(
                    "entry", List.of("main", "application", "app", "index", "bootstrap"),
                    "storage", List.of("repository", "mapper", "save", "insert", "entity"),
                    "errors", List.of("exception", "error", "handler", "catch"));

    private ChunkRetriever() {}

    /** 파일을 조각으로 나눈다. 빈 파일은 조각이 없다. */
    public static List<CodeChunk> split(QaFile file) {
        String[] lines = lines(file.content());
        List<CodeChunk> chunks = new ArrayList<>();
        if (lines.length == 0) {
            return chunks;
        }
        int start = 1;
        while (start <= lines.length) {
            CodeChunk chunk =
                    build(file, lines, start, Math.min(lines.length, start + CHUNK_LINES - 1));
            chunks.add(chunk);
            if (chunk.endLine() >= lines.length) {
                break;
            }
            int next = chunk.endLine() - OVERLAP + 1;
            start = next > start ? next : chunk.endLine() + 1;
        }
        return chunks;
    }

    /** 파일 줄 수 (AC27 줄 범위 검사). */
    public static int lineCount(QaFile file) {
        return lines(file.content()).length;
    }

    /**
     * 질문에 붙인 파일·줄 범위를 담은 조각 (AC27). 줄 범위가 없으면 파일 첫 조각, 있으면 시작 줄부터 최대 60줄. 빈 파일이면 null(붙일 조각 없음). 범위
     * 검사는 호출부가 먼저 한다.
     */
    public static CodeChunk pin(QaFile file, Integer startLine, Integer endLine) {
        String[] lines = lines(file.content());
        if (lines.length == 0) {
            return null;
        }
        int start = startLine == null ? 1 : startLine;
        int end = endLine == null ? start + CHUNK_LINES - 1 : endLine;
        end = Math.min(Math.min(end, start + CHUNK_LINES - 1), lines.length);
        return build(file, lines, start, Math.max(start, end));
    }

    /** 질문을 찾을 낱말로 나눈다 (소문자, 2자 이상, 불용어 제외, camelCase·snake_case 쪼개기, 한글 조사 떼기와 영어 낱말 더하기). */
    public static Set<String> terms(String question, String presetKey) {
        Set<String> terms = new LinkedHashSet<>();
        Matcher m = WORD.matcher(question == null ? "" : question);
        while (m.find()) {
            String word = m.group();
            if (word.charAt(0) >= '가') {
                String stem = stripParticle(word);
                add(terms, stem);
                SYNONYMS.forEach(
                        (ko, en) -> {
                            if (stem.contains(ko)) en.forEach(e -> add(terms, e));
                        });
                continue;
            }
            add(terms, word.toLowerCase(Locale.ROOT));
            for (String part : word.split("_")) {
                Matcher c = CAMEL.matcher(part);
                while (c.find()) {
                    add(terms, c.group().toLowerCase(Locale.ROOT));
                }
            }
        }
        if (presetKey != null) {
            PRESET_TERMS.getOrDefault(presetKey, List.of()).forEach(t -> add(terms, t));
        }
        return terms;
    }

    /** 점수가 0보다 큰 조각을 점수 높은 순으로 limit개까지 (같으면 파일 순서·줄 순서). */
    public static List<CodeChunk> rank(List<QaFile> files, Collection<String> terms, int limit) {
        List<CodeChunk> chunks = new ArrayList<>();
        files.forEach(f -> chunks.addAll(split(f)));
        if (chunks.isEmpty() || terms.isEmpty()) {
            return List.of();
        }
        List<String> lowered = chunks.stream().map(c -> c.text().toLowerCase(Locale.ROOT)).toList();
        Map<String, Integer> df = new HashMap<>();
        for (String term : terms) {
            int count = 0;
            for (int i = 0; i < chunks.size(); i++) {
                if (lowered.get(i).contains(term)
                        || chunks.get(i).path().toLowerCase(Locale.ROOT).contains(term)) {
                    count++;
                }
            }
            df.put(term, count);
        }
        double avgLen = lowered.stream().mapToInt(String::length).average().orElse(1);
        int n = chunks.size();
        List<Scored> scored = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String text = lowered.get(i);
            String path = chunks.get(i).path().toLowerCase(Locale.ROOT);
            double score = 0;
            for (String term : terms) {
                int d = df.get(term);
                if (d == 0) continue;
                double idf = Math.log(1 + (n - d + 0.5) / (d + 0.5));
                int tf = occurrences(text, term);
                if (tf > 0) {
                    score +=
                            idf
                                    * (tf * (K1 + 1))
                                    / (tf + K1 * (1 - B + B * text.length() / avgLen));
                }
                if (path.contains(term)) {
                    score += 2 * idf;
                }
            }
            if (score > 0) {
                scored.add(new Scored(chunks.get(i), score, i));
            }
        }
        return scored.stream()
                .sorted(
                        Comparator.comparingDouble(Scored::score)
                                .reversed()
                                .thenComparingInt(Scored::order))
                .limit(limit)
                .map(Scored::chunk)
                .toList();
    }

    /** 앞에서부터 최대 6조각, 합해 12,000자까지. 넘치는 조각은 건너뛰고 뒤의 작은 조각을 넣는다. */
    public static List<CodeChunk> forPrompt(List<CodeChunk> ordered) {
        List<CodeChunk> picked = new ArrayList<>();
        int chars = 0;
        for (CodeChunk chunk : ordered) {
            if (picked.size() == PROMPT_CHUNKS) break;
            if (chars + chunk.text().length() > PROMPT_CHARS) continue;
            picked.add(chunk);
            chars += chunk.text().length();
        }
        return picked;
    }

    private static CodeChunk build(QaFile file, String[] lines, int start, int end) {
        StringBuilder text = new StringBuilder();
        int last = start;
        for (int i = start; i <= end; i++) {
            String line = lines[i - 1];
            int sep = i == start ? 0 : 1;
            if (i > start && text.length() + sep + line.length() > MAX_CHUNK_CHARS) {
                break;
            }
            if (i > start) text.append('\n');
            int room = MAX_CHUNK_CHARS - text.length();
            text.append(line.length() > room ? line.substring(0, room) : line);
            last = i;
        }
        return new CodeChunk(file.id(), file.path(), start, last, text.toString());
    }

    private static String[] lines(String content) {
        if (content == null || content.isEmpty()) {
            return new String[0];
        }
        String[] lines = content.split("\r?\n", -1);
        // 마지막 줄바꿈 뒤의 빈 줄은 줄로 세지 않는다
        if (lines.length > 1 && lines[lines.length - 1].isEmpty()) {
            String[] trimmed = new String[lines.length - 1];
            System.arraycopy(lines, 0, trimmed, 0, trimmed.length);
            return trimmed;
        }
        return lines;
    }

    private static String stripParticle(String word) {
        for (String p : PARTICLES) {
            if (word.endsWith(p) && word.length() - p.length() >= 2) {
                return word.substring(0, word.length() - p.length());
            }
        }
        return word;
    }

    private static void add(Set<String> terms, String term) {
        if (terms.size() < MAX_TERMS && term.length() >= 2 && !STOPWORDS.contains(term)) {
            terms.add(term);
        }
    }

    private static int occurrences(String text, String term) {
        int count = 0;
        for (int i = text.indexOf(term);
                i >= 0 && count < 20;
                i = text.indexOf(term, i + term.length())) {
            count++;
        }
        return count;
    }

    private record Scored(CodeChunk chunk, double score, int order) {}
}
