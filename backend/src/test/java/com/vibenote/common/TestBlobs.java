package com.vibenote.common;

import com.vibenote.analysis.version.ContentHash;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 테스트가 analysis_files 행을 직접 넣을 때 원문을 file_blobs에 먼저 넣는다 (WP-2 AC28, V37). SQL에서는 {@code
 * content_hash}에 {@code SHA2(?, 256)}로 같은 원문을 넘긴다: {@code jdbc.update("INSERT INTO analysis_files
 * (..., content_hash) VALUES (..., SHA2(?, 256))", ..., TestBlobs.put(jdbc, content))}.
 */
public final class TestBlobs {

    private TestBlobs() {}

    /** 원문을 file_blobs에 넣고(이미 있으면 그대로) 원문을 그대로 돌려준다. */
    public static String put(JdbcTemplate jdbc, String content) {
        jdbc.update(
                "INSERT INTO file_blobs (hash, content) VALUES (?, ?) ON DUPLICATE KEY UPDATE hash"
                        + " = hash",
                ContentHash.sha256Hex(content),
                content);
        return content;
    }
}
