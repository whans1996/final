package com.vibenote.analysis.full;

/**
 * 지도용 파일 행. role은 선별 파일 설명(F-06)의 역할, digest*는 붙은 간단 해설(없으면 null).
 *
 * @param digestTags JSON 문자열
 */
public record MapFileRow(
        long id,
        String path,
        String layer,
        boolean selected,
        String contentHash,
        String role,
        String digestKind,
        String digestRole,
        String digestTags,
        Boolean digestGrounded) {

    FullRunFile asFile() {
        return new FullRunFile(id, path, layer, selected, contentHash, null, null);
    }
}
