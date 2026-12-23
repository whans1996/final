package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.pipeline.Layer;
import com.vibenote.analysis.pipeline.SelectedFile;
import com.vibenote.analysis.version.ContentHash;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** WP-2 AC28·AC29 (N8, #293): 같은 원문은 file_blobs에 한 번만 있고, 아무도 참조하지 않게 되면 분석 삭제 때 지운다. */
class FileBlobMapperTest extends AnalysisTestSupport {

    private static final String SHARED = "// WP-2 공유 원문 ✅\nclass Shared {}\n";

    @Autowired AnalysisService analysisService;
    @Autowired AnalysisMapper analysisMapper;

    private long blobCount(String content) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM file_blobs WHERE hash = ?",
                Long.class,
                ContentHash.sha256Hex(content));
    }

    private long savedAnalysis(long userId, String title, String own) {
        long id = insertAnalysis(userId, "SELECTING", null, false, title);
        analysisService.saveFiles(
                id,
                List.of(
                        new SelectedFile("src/Shared.java", Layer.SERVICE, SHARED),
                        new SelectedFile("src/Own.java", Layer.SERVICE, own),
                        new SelectedFile("src/Copy.java", Layer.SERVICE, SHARED)),
                0);
        jdbc.update("UPDATE analyses SET status = 'DONE' WHERE id = ?", id);
        return id;
    }

    @Test
    void WP2_AC28_같은_원문을_가진_두_분석의_파일은_blob_한_행을_참조하고_내용은_그대로_읽힌다() {
        long userId = createUser("wp2blob1", "JUNIOR");
        String ownA = "class OwnA { /* wp2blob1 */ }";
        long a = savedAnalysis(userId, "a", ownA);
        long b = savedAnalysis(userId, "b", "class OwnB { /* wp2blob1 */ }");

        assertThat(blobCount(SHARED)).isEqualTo(1);
        assertThat(blobCount(ownA)).isEqualTo(1);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analysis_files WHERE content_hash = ?",
                                Long.class,
                                ContentHash.sha256Hex(SHARED)))
                .isGreaterThanOrEqualTo(4);
        assertThat(analysisMapper.findFiles(a))
                .extracting(f -> f.getPath() + "=" + f.getContent())
                .containsExactly(
                        "src/Shared.java=" + SHARED,
                        "src/Own.java=" + ownA,
                        "src/Copy.java=" + SHARED);
        assertThat(analysisMapper.findFiles(b)).hasSize(3);
    }

    @Test
    void WP2_AC29_분석을_지우면_아무도_참조하지_않는_원문만_지우고_다른_분석이_쓰는_원문은_남긴다() {
        long userId = createUser("wp2blob2", "JUNIOR");
        String ownA = "class OwnA { /* wp2blob2 */ }";
        String ownB = "class OwnB { /* wp2blob2 */ }";
        long a = savedAnalysis(userId, "a", ownA);
        long b = savedAnalysis(userId, "b", ownB);

        analysisService.delete(userId, a);

        assertThat(blobCount(ownA)).isZero();
        assertThat(blobCount(SHARED)).isEqualTo(1);
        assertThat(blobCount(ownB)).isEqualTo(1);
        assertThat(analysisMapper.findFiles(b))
                .extracting(f -> f.getContent())
                .containsExactly(SHARED, ownB, SHARED);

        analysisService.delete(userId, b);

        assertThat(blobCount(ownB)).isZero();
        assertThat(blobCount(SHARED)).isZero();
    }
}
