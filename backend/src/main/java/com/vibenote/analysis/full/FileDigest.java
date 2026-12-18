package com.vibenote.analysis.full;

import java.util.List;

/**
 * 파일 요약 하나 (file_digests 행, AX-1 AC8). 캐시 키는 (contentHash, promptVersion, model)이다 (AC15).
 *
 * @param grounded false면 요약 속 이름 일부를 코드에서 찾지 못함 → 화면 "추정" (AC10)
 */
public record FileDigest(
        String contentHash,
        String promptVersion,
        String model,
        FileKind kind,
        String role,
        String summary,
        List<String> tags,
        List<String> symbols,
        List<Evidence> evidence,
        DigestExtra extra,
        boolean grounded,
        int inputTokens,
        int outputTokens) {

    /** 캐시 키에 쓸 모델 이름으로 바꾼 사본 ({@link com.vibenote.llm.LlmModelNames#cacheModel}). */
    FileDigest withModel(String cacheModel) {
        return new FileDigest(
                contentHash,
                promptVersion,
                cacheModel,
                kind,
                role,
                summary,
                tags,
                symbols,
                evidence,
                extra,
                grounded,
                inputTokens,
                outputTokens);
    }
}
