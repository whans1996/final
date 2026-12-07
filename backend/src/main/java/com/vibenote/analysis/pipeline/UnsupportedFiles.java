package com.vibenote.analysis.pipeline;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 인덱스에 담지 않은 지원 밖 파일 (WP-4 AC19). 무시 폴더·숨은 폴더·생성물·비밀 파일·이미지·글꼴·바이너리·점 파일·확장자 없는 파일은 세지 않는다. 사람이 쓴
 * 다른 언어 코드·문서를 "읽지 않았다"고 알리려는 것이다.
 *
 * @param count 전체 개수
 * @param extensions 확장자별 개수. 개수 많은 순(같으면 확장자 순) 최대 {@value #MAX_EXTENSIONS}개
 */
public record UnsupportedFiles(int count, List<Extension> extensions) {

    public static final int MAX_EXTENSIONS = 5;

    /**
     * 목록에 보일 확장자 (소문자·숫자 16자까지). 길거나 특수 문자가 든 확장자는 전체 개수에만 넣는다. 목록 JSON이 {@code
     * analyses.unsupported_extensions VARCHAR(300)}을 넘지 않게 하려는 것이다 (PR #423 Codex P2).
     */
    private static final Pattern LISTED = Pattern.compile("[a-z0-9]{1,16}");

    public static final UnsupportedFiles NONE = new UnsupportedFiles(0, List.of());

    public UnsupportedFiles {
        extensions = extensions == null ? List.of() : List.copyOf(extensions);
    }

    /** 확장자별 개수에서 만든다. */
    public static UnsupportedFiles of(Map<String, Integer> byExtension) {
        if (byExtension.isEmpty()) {
            return NONE;
        }
        int count = byExtension.values().stream().mapToInt(Integer::intValue).sum();
        List<Extension> top =
                byExtension.entrySet().stream()
                        .filter(e -> LISTED.matcher(e.getKey()).matches())
                        .map(e -> new Extension(e.getKey(), e.getValue()))
                        .sorted(
                                Comparator.comparingInt(Extension::count)
                                        .reversed()
                                        .thenComparing(Extension::ext))
                        .limit(MAX_EXTENSIONS)
                        .toList();
        return new UnsupportedFiles(count, top);
    }

    /** {@code ext}는 점 없는 소문자 확장자. */
    public record Extension(String ext, int count) {}
}
