package com.vibenote.analysis.full;

/**
 * 전체 실행이 보는 분석 파일 (doc 층 제외). content는 키를 가린 원문이다 (file_blobs).
 *
 * @param digestHash 이미 붙은 요약의 content_hash. 없으면 null (다시 채우기 대상)
 */
public record FullRunFile(
        long id,
        String path,
        String layer,
        boolean selected,
        String contentHash,
        String digestHash,
        String content) {

    public DigestTarget target() {
        return new DigestTarget(id, path, layer, contentHash, content);
    }
}
