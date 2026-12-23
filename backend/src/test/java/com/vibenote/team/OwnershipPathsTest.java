package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.common.exception.BusinessException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** 담당 폴더 정리·검증·포함 판정 (T-1a AC5·AC6·AC7). */
class OwnershipPathsTest {

    private static Map<String, String> detailsOf(List<String> paths) {
        try {
            OwnershipPaths.normalize(paths);
        } catch (BusinessException e) {
            return e.getDetails();
        }
        throw new AssertionError("예외가 나야 한다: " + paths);
    }

    @Test
    void AC5_공백과_끝_슬래시를_지우고_겹치면_처음_순서만_남긴다() {
        assertThat(OwnershipPaths.normalize(List.of("b/", " a ", "b", "a//", "c/d")))
                .containsExactly("b", "a", "c/d");
        assertThat(OwnershipPaths.normalize(List.of())).isEmpty();
    }

    @Test
    void AC6_없거나_형식이_틀리면_paths_details() {
        assertThat(detailsOf(null)).containsEntry("paths", OwnershipPaths.REQUIRED);
        for (String bad :
                Arrays.asList(
                        null,
                        "",
                        "  ",
                        "/",
                        "/abs",
                        "\\win",
                        "a\\b",
                        "a//b",
                        "./a",
                        "a/.",
                        "a/../b",
                        "..",
                        "a".repeat(301))) {
            assertThat(detailsOf(Arrays.asList("ok", bad)))
                    .as(String.valueOf(bad))
                    .containsEntry("paths", OwnershipPaths.INVALID);
        }
        assertThat(OwnershipPaths.normalize(List.of("a".repeat(300)))).hasSize(1);
    }

    @Test
    void AC6_정리한_뒤_11개_이상이면_TOO_MANY() {
        List<String> eleven = new ArrayList<>();
        for (int i = 0; i < 11; i++) eleven.add("d" + i);
        assertThat(detailsOf(eleven)).containsEntry("paths", OwnershipPaths.TOO_MANY);

        List<String> tenWithDuplicates = new ArrayList<>(eleven.subList(0, 10));
        tenWithDuplicates.add("d0/");
        assertThat(OwnershipPaths.normalize(tenWithDuplicates)).hasSize(10);
        assertThatThrownBy(() -> OwnershipPaths.normalize(eleven))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void AC7_같은_경로이거나_그_아래면_포함이고_이름만_겹치면_아니다() {
        List<String> owned = List.of("frontend/src/views", "README.md");
        assertThat(OwnershipPaths.covers(owned, "frontend/src/views/Login.vue")).isTrue();
        assertThat(OwnershipPaths.covers(owned, "frontend/src/views/auth/Join.vue")).isTrue();
        assertThat(OwnershipPaths.covers(owned, "README.md")).isTrue();
        assertThat(OwnershipPaths.covers(owned, "frontend/src/viewsOld/A.vue")).isFalse();
        assertThat(OwnershipPaths.covers(owned, "frontend/src/App.vue")).isFalse();
        assertThat(OwnershipPaths.covers(List.of(), "a.java")).isFalse();
    }
}
