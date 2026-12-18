package com.vibenote.analysis.structure.java;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Java 파일의 패키지와 선언한 타입 이름(중첩 포함 FQN)을 JavaParser 없이 읽는다 (AU-1 AC7). 구조 계산 1차 단계는 타입 색인만 필요한데, 전체
 * 파싱을 두 번 하면(1차 색인 + 2차 참조) 이 저장소 크기(Java 약 1,000개)에서 작업 시간 예산(3초)을 1차에서 다 써 간선이 0개가 됐다.
 *
 * <p>주석·문자열·문자·텍스트 블록을 건너뛰고 토큰을 읽어, {@code class·interface·enum·record} 다음 이름을 그 뒤 첫 {@code {}에
 * 묶는다. 타입 본문 바로 안에 선언된 타입만 멤버로 보고(메서드 안 지역 클래스는 FQN이 없다), {@code Foo.class}·{@code record}를
 * 변수 이름으로 쓴 경우는 타입으로 보지 않는다. 순수 함수다.
 */
public final class JavaDeclarationScanner {

    private JavaDeclarationScanner() {}

    /**
     * @param pkg 패키지 (없으면 빈 문자열)
     * @param types 선언한 타입의 FQN (중첩은 {@code pkg.Outer.Inner}), 나온 순서
     */
    public record Declarations(String pkg, Set<String> types) {}

    private static final Set<String> TYPE_KEYWORDS = Set.of("class", "interface", "enum", "record");

    private static final Set<String> KEYWORDS =
            Set.of(
                    "class",
                    "interface",
                    "enum",
                    "record",
                    "extends",
                    "implements",
                    "permits",
                    "new",
                    "return",
                    "throws",
                    "this",
                    "super",
                    "void",
                    "var",
                    "yield");

    public static Declarations scan(String code) {
        List<String> tokens = tokens(code == null ? "" : code);
        String pkg = "";
        Set<String> types = new LinkedHashSet<>();
        // 열린 타입 본문: [이름, 중괄호 깊이]
        Deque<Object[]> stack = new ArrayDeque<>();
        int depth = 0;
        String pending = null;
        boolean pendingMember = false;
        // 소괄호 깊이: 선언 헤더(레코드 컴포넌트·애너테이션 인자) 안의 { }는 애너테이션 배열이라 본문이 아니다 (Codex #549)
        int parens = 0;
        for (int i = 0; i < tokens.size(); i++) {
            String t = tokens.get(i);
            if (t.equals("package") && pkg.isEmpty() && stack.isEmpty() && depth == 0) {
                StringBuilder sb = new StringBuilder();
                int j = i + 1;
                while (j < tokens.size() && !tokens.get(j).equals(";")) {
                    sb.append(tokens.get(j));
                    j++;
                }
                pkg = sb.toString();
                i = j;
                continue;
            }
            if (TYPE_KEYWORDS.contains(t) && pending == null) {
                String prev = i > 0 ? tokens.get(i - 1) : "";
                String name = i + 1 < tokens.size() ? tokens.get(i + 1) : "";
                String after = i + 2 < tokens.size() ? tokens.get(i + 2) : "";
                boolean memberPosition =
                        stack.isEmpty() ? depth == 0 : depth == (int) stack.peek()[1];
                if (!prev.equals(".")
                        && identifier(name)
                        && !KEYWORDS.contains(name)
                        && (!t.equals("record") || after.equals("(") || after.equals("<"))) {
                    pending = name;
                    pendingMember = memberPosition;
                    i++;
                }
                continue;
            }
            switch (t) {
                case "(" -> parens++;
                case ")" -> parens = Math.max(0, parens - 1);
                case "{" -> {
                    depth++;
                    if (pending != null && parens == 0) {
                        if (pendingMember) {
                            StringBuilder fqn = new StringBuilder(pkg);
                            List<Object[]> outer = new ArrayList<>(stack);
                            for (int k = outer.size() - 1; k >= 0; k--) {
                                append(fqn, (String) outer.get(k)[0]);
                            }
                            append(fqn, pending);
                            types.add(fqn.toString());
                            stack.push(new Object[] {pending, depth});
                        }
                        pending = null;
                    }
                }
                case "}" -> {
                    if (!stack.isEmpty() && (int) stack.peek()[1] == depth) {
                        stack.pop();
                    }
                    depth = Math.max(0, depth - 1);
                }
                case ";" -> pending = null;
                default -> {}
            }
        }
        return new Declarations(pkg, types);
    }

    private static void append(StringBuilder fqn, String name) {
        if (!fqn.isEmpty()) {
            fqn.append('.');
        }
        fqn.append(name);
    }

    private static boolean identifier(String token) {
        return !token.isEmpty() && Character.isJavaIdentifierStart(token.charAt(0));
    }

    /** 식별자(점 없이)와 기호 한 글자. 주석·문자열·문자 리터럴·텍스트 블록은 건너뛴다. */
    static List<String> tokens(String code) {
        List<String> out = new ArrayList<>();
        int n = code.length();
        int i = 0;
        while (i < n) {
            char c = code.charAt(i);
            if (c == '/' && i + 1 < n && code.charAt(i + 1) == '/') {
                while (i < n && code.charAt(i) != '\n') {
                    i++;
                }
            } else if (c == '/' && i + 1 < n && code.charAt(i + 1) == '*') {
                int end = code.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
            } else if (c == '"' && code.startsWith("\"\"\"", i)) {
                int end = code.indexOf("\"\"\"", i + 3);
                while (end > 0 && code.charAt(end - 1) == '\\') {
                    end = code.indexOf("\"\"\"", end + 1);
                }
                i = end < 0 ? n : end + 3;
            } else if (c == '"' || c == '\'') {
                i++;
                while (i < n && code.charAt(i) != c && code.charAt(i) != '\n') {
                    i += code.charAt(i) == '\\' ? 2 : 1;
                }
                i++;
            } else if (Character.isJavaIdentifierStart(c)) {
                int start = i;
                while (i < n && Character.isJavaIdentifierPart(code.charAt(i))) {
                    i++;
                }
                out.add(code.substring(start, i));
            } else if (Character.isWhitespace(c) || Character.isDigit(c)) {
                i++;
            } else {
                out.add(String.valueOf(c));
                i++;
            }
        }
        return out;
    }
}
