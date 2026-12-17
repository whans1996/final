package com.vibenote.analysis.qa;

import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * {@code code_chunk_embeddings} (V58, WP-11 AC23). SQL:
 * resources/mapper/analysis/ChunkEmbeddingMapper.xml
 */
@Mapper
public interface ChunkEmbeddingMapper {

    List<StoredVector> findVectors(
            @Param("hashes") Collection<String> hashes, @Param("model") String model);

    /** 같은 (해시, 모델)이 이미 있으면 그대로 둔다 (동시 질문). */
    void insertIgnore(
            @Param("hash") String hash,
            @Param("model") String model,
            @Param("dims") int dims,
            @Param("vector") byte[] vector);

    // ── AX-1 AC30·AC31 전체 임베딩 ──

    /** 전체 실행의 EMBED 단계가 DONE·PARTIAL이면 true (없으면 false). */
    boolean embedReady(@Param("analysisId") long analysisId);

    /** 파일마다 붙은 간단 해설 요약 문장 (요약이 없는 파일은 빠진다). */
    List<FileSummary> findDigestSummaries(@Param("analysisId") long analysisId);

    record StoredVector(String chunkHash, byte[] vector) {}

    record FileSummary(long fileId, String summary) {}
}
