package com.vibenote.analysis.full;

/**
 * 요약할 파일 하나 (AX-1 AC8). content는 저장 때 키를 가린 원문이고, 프롬프트에 넣을 때 설정 파일 값을 더 지운다.
 *
 * @param fileId analysis_files.id
 * @param contentHash file_blobs.hash (캐시 키)
 */
public record DigestTarget(
        long fileId, String path, String layer, String contentHash, String content) {

    public FileKind kind() {
        return FileKind.of(layer);
    }
}
