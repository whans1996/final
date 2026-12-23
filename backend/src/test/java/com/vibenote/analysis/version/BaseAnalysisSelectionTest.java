package com.vibenote.analysis.version;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.pipeline.Layer;
import com.vibenote.analysis.pipeline.SelectedFile;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * P-1b 기준 분석 선택과 파일 비교 (docs/specs/P-1b-incremental-reanalysis.md AC1·AC2). SELECTING 분석에 {@link
 * AnalysisService#saveFiles}를 불러 인덱스를 저장할 때 기준과 change_type이 함께 저장되는지 본다.
 */
class BaseAnalysisSelectionTest extends VersionTestSupport {

    @Autowired AnalysisService analysisService;

    private static SelectedFile selected(String path, String content) {
        return new SelectedFile(path, Layer.SERVICE, content, true, 10);
    }

    private static SelectedFile unselected(String path, String content) {
        return new SelectedFile(path, Layer.SERVICE, content, false, null);
    }

    @Test
    void AC1_같은_프로젝트_같은_수준의_최근_완료_분석을_기준으로_고른다() {
        long me = createUser("ac1");
        long project = zipProject(me);
        long v1 = version(project, 1);
        long v2 = version(project, 2);
        long v3 = version(project, 3);
        long v4 = version(project, 4);
        analysis(me, project, v1, "JUNIOR", "DONE");
        long base = analysis(me, project, v2, "JUNIOR", "DONE");
        analysis(me, project, v2, "BEGINNER", "DONE"); // 다른 수준
        analysis(me, project, v2, "JUNIOR", "FAILED"); // 실패
        analysis(me, project, v2, "JUNIOR", "DONE", true); // 삭제
        long lite = analysis(me, project, v2, "JUNIOR", "DONE"); // 간이 모드
        markLiteMode(me, lite);
        analysis(me, project, v4, "JUNIOR", "DONE"); // 이 분석보다 뒤 버전
        long otherProject = zipProject(me);
        analysis(me, otherProject, version(otherProject, 9), "JUNIOR", "DONE"); // 다른 프로젝트
        long mine = analysis(me, project, v3, "JUNIOR", "SELECTING");

        analysisService.saveFiles(mine, List.of(selected("A.java", "class A {}")), 0);

        assertThat(analysisRow(mine))
                .containsEntry("base_analysis_id", base)
                .containsEntry("base_version_id", v2);
    }

    @Test
    void AC1_기준이_될_분석이_없으면_기준과_비교_결과를_비워_둔다() {
        long me = createUser("ac1none");
        long project = zipProject(me);
        long v1 = version(project, 1);
        long v2 = version(project, 2);
        analysis(me, project, v1, "BEGINNER", "DONE"); // 다른 수준만 있음
        long mine = analysis(me, project, v2, "JUNIOR", "SELECTING");

        analysisService.saveFiles(mine, List.of(selected("A.java", "class A {}")), 0);

        assertThat(analysisRow(mine).values()).containsOnlyNulls();
        assertThat(changeTypes(mine)).containsEntry("A.java", null);
    }

    @Test
    void AC1_같은_버전의_먼저_끝난_같은_수준_분석도_기준이_된다() {
        long me = createUser("ac1same");
        long project = zipProject(me);
        long v1 = version(project, 1);
        long base = analysis(me, project, v1, "JUNIOR", "DONE");
        long mine = analysis(me, project, v1, "JUNIOR", "SELECTING");
        analysis(me, project, v1, "JUNIOR", "DONE"); // 이 분석보다 뒤에 요청한 분석은 기준이 아니다 (id가 작아야 한다)

        analysisService.saveFiles(mine, List.of(selected("A.java", "class A {}")), 0);

        assertThat(analysisRow(mine)).containsEntry("base_analysis_id", base);
    }

    @Test
    void AC2_경로와_해시로_새_파일_바뀐_파일_안_바뀐_파일과_지워진_경로를_저장한다() throws Exception {
        long me = createUser("ac2");
        long project = zipProject(me);
        long base = analysis(me, project, version(project, 1), "JUNIOR", "DONE");
        file(base, "src/Same.java", "class Same {}", true, "같은 파일");
        file(base, "src/Changed.java", "class Changed {}", true, "바뀔 파일");
        file(base, "test/SameTest.java", "class SameTest {}", false, null);
        file(base, "src/Gone.java", "class Gone {}", true, "지워질 파일");
        file(base, "README.md", "# todo", false, null);
        long mine = analysis(me, project, version(project, 2), "JUNIOR", "SELECTING");

        analysisService.saveFiles(
                mine,
                List.of(
                        selected("src/Same.java", "class Same {}"),
                        selected("src/Changed.java", "class Changed { int x; }"),
                        selected("src/Added.java", "class Added {}"),
                        unselected("test/SameTest.java", "class SameTest {}")),
                0);

        assertThat(changeTypes(mine))
                .containsExactlyInAnyOrderEntriesOf(
                        Map.of(
                                "src/Same.java", "UNCHANGED",
                                "src/Changed.java", "MODIFIED",
                                "src/Added.java", "ADDED",
                                "test/SameTest.java", "UNCHANGED"));
        Map<String, Object> row = analysisRow(mine);
        assertThat(row).containsEntry("removed_files", 2);
        assertThat(objectMapper.readValue((String) row.get("removed_paths"), String[].class))
                .containsExactly("README.md", "src/Gone.java");
    }

    @Test
    void AC2_지워진_경로는_오름차순_200개까지만_남기고_개수는_모두_센다() throws Exception {
        long me = createUser("ac2cap");
        long project = zipProject(me);
        long base = analysis(me, project, version(project, 1), "JUNIOR", "DONE");
        List<String> gone =
                new ArrayList<>(
                        IntStream.range(0, 205)
                                .mapToObj(i -> "gone/F%03d.java".formatted(i))
                                .toList());
        java.util.Collections.reverse(gone); // 넣는 순서와 상관없이 경로 오름차순
        for (String path : gone) {
            file(base, path, "class X {}", false, null);
        }
        long mine = analysis(me, project, version(project, 2), "JUNIOR", "SELECTING");

        analysisService.saveFiles(mine, List.of(selected("A.java", "class A {}")), 0);

        Map<String, Object> row = analysisRow(mine);
        assertThat(row).containsEntry("removed_files", 205);
        String[] paths = objectMapper.readValue((String) row.get("removed_paths"), String[].class);
        assertThat(paths).hasSize(200);
        assertThat(paths[0]).isEqualTo("gone/F000.java");
        assertThat(paths[199]).isEqualTo("gone/F199.java");
    }
}
