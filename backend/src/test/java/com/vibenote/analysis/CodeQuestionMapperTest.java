package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.qa.CodeQuestionMapper;
import com.vibenote.analysis.qa.QaFile;
import com.vibenote.common.TestBlobs;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * O-1a AC9 (#443): 질문 낱말이 흔해 후보 파일이 많으면 원문을 읽는 파일 수를 상한까지 자른다. 고르는 순서는 경로 일치 → 선정 파일 → 일치 낱말 수 많은 순
 * → 경로순이고, 돌려주는 순서는 WP-11 그대로(선정 파일 → 경로순)다.
 */
class CodeQuestionMapperTest extends AnalysisTestSupport {

    @Autowired CodeQuestionMapper mapper;

    private long file(long analysisId, String path, String content, boolean selected) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (?, ?, 'service', SHA2(?, 256), ?)",
                analysisId,
                path,
                TestBlobs.put(jdbc, content),
                selected);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private static List<String> paths(List<QaFile> files) {
        return files.stream().map(QaFile::path).toList();
    }

    @Test
    void AC9_후보_파일은_상한까지_순서대로() {
        long userId = createUser("o1aqa9", "JUNIOR");
        long analysisId = insertAnalysis(userId, "DONE", null, false, "qa");
        file(analysisId, "src/zzz/Other.java", "class Other { user order }", false); // 낱말 2개
        file(analysisId, "src/UserService.java", "class X {}", false); // 경로 일치
        file(analysisId, "src/aaa/Sel.java", "class Sel { user }", true); // 선정 파일
        file(analysisId, "src/bbb/Plain.java", "class B { order }", false); // 낱말 1개
        file(analysisId, "src/ccc/Plain.java", "class C { user }", false); // 낱말 1개
        file(analysisId, "src/none.java", "class N {}", false); // 일치 없음
        List<String> terms = List.of("user", "order");

        // 상한 3: 경로 일치 · 선정 파일 · 낱말 2개만 고르고, 돌려주는 순서는 선정 파일 → 경로순
        assertThat(paths(mapper.findFiles(analysisId, false, terms, 3)))
                .containsExactly("src/aaa/Sel.java", "src/UserService.java", "src/zzz/Other.java");
        // 상한 4: 낱말 1개끼리는 경로순(bbb)
        assertThat(paths(mapper.findFiles(analysisId, false, terms, 4)))
                .containsExactly(
                        "src/aaa/Sel.java",
                        "src/bbb/Plain.java",
                        "src/UserService.java",
                        "src/zzz/Other.java");
        // 상한보다 적으면 WP-11과 같다: 일치하는 파일 모두, 선정 파일 → 경로순
        assertThat(paths(mapper.findFiles(analysisId, false, terms, 200)))
                .containsExactly(
                        "src/aaa/Sel.java",
                        "src/bbb/Plain.java",
                        "src/ccc/Plain.java",
                        "src/UserService.java",
                        "src/zzz/Other.java");
        // 선정 파일만(주인이 아닌 회원)
        assertThat(paths(mapper.findFiles(analysisId, true, terms, 200)))
                .containsExactly("src/aaa/Sel.java");
    }
}
