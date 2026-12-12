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

    record StoredVector(String chunkHash, byte[] vector) {}
}
