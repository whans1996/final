package com.vibenote.analysis.full;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.flow.FileSymbol;
import com.vibenote.analysis.flow.FileSymbols;
import java.util.List;

/**
 * 파일 요약 프롬프트의 파일 블록 (AX-1 AC7·AC8·AC9). 설정 파일은 값을 지우고, 줄 번호를 붙이고, {@code maxChars}를 넘으면 앞부분과 메서드
 * 목록(이름·줄 범위)만 넣는다.
 */
final class DigestPrompts {

    /** 프롬프트 템플릿 첫 줄 {@code <!-- v1 -->}과 같게 둔다 (캐시 키 AC15). 템플릿을 바꾸면 함께 올린다. */
    static final String PROMPT_VERSION = "digest-v1";

    /** 프롬프트에 붙이는 파일 목록 상한 (테스트 대상 경로 고르기용). */
    static final int MAX_LIST = 400;

    /** 잘린 뒤 메서드 목록 상한. */
    static final int MAX_HIDDEN_SYMBOLS = 120;

    private DigestPrompts() {}

    /** 프롬프트에 넣는 본문: 설정 값 제거 → 줄 번호 → 자르기 + 메서드 목록. */
    static String body(DigestTarget target, int maxChars) {
        String content = ConfigValueStripper.strip(target.path(), target.content());
        String numbered = ExplainPrompts.numberLines(content == null ? "" : content);
        if (numbered.length() <= maxChars) {
            return numbered;
        }
        String head = ExplainPrompts.truncate(numbered, maxChars);
        StringBuilder out = new StringBuilder(head);
        // 잘린 뒤에 시작하는 메서드만 싣는다 (앞부분은 본문에 이미 보인다)
        long visibleLines = numbered.substring(0, maxChars).lines().count();
        List<FileSymbol> hidden =
                FileSymbols.list(content, target.path()).stream()
                        .filter(s -> s.startLine() >= visibleLines)
                        .toList();
        if (!hidden.isEmpty()) {
            out.append("\n\n메서드 목록 (잘린 뒤, 이름: 시작줄-끝줄):");
            int count = 0;
            for (FileSymbol s : hidden) {
                if (count++ == MAX_HIDDEN_SYMBOLS) {
                    out.append("\n- … (이하 ")
                            .append(hidden.size() - MAX_HIDDEN_SYMBOLS)
                            .append("개 생략)");
                    break;
                }
                out.append("\n- ")
                        .append(s.name())
                        .append(": ")
                        .append(s.startLine())
                        .append('-')
                        .append(s.endLine());
            }
        }
        return out.toString();
    }

    static String block(int no, DigestTarget target, int maxChars) {
        return "<<<FILE no=%d path=%s layer=%s kind=%s>>>\n%s\n<<<END FILE>>>"
                .formatted(
                        no,
                        ExplainPrompts.escapeDelimiters(target.path()),
                        target.layer(),
                        target.kind().name(),
                        ExplainPrompts.escapeDelimiters(body(target, maxChars)));
    }

    static String files(List<DigestTarget> batch, int maxChars) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < batch.size(); i++) {
            if (i > 0) {
                out.append("\n\n");
            }
            out.append(block(i + 1, batch.get(i), maxChars));
        }
        return out.toString();
    }

    static String fileList(List<String> paths) {
        StringBuilder out = new StringBuilder();
        int count = 0;
        for (String path : paths) {
            if (count++ == MAX_LIST) {
                out.append("- … (이하 생략)\n");
                break;
            }
            out.append("- ").append(ExplainPrompts.escapeDelimiters(path)).append('\n');
        }
        return out.toString().strip();
    }
}
