package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** AX-1 AC13: 모듈은 층 묶음 안 폴더로 코드가 정하고, 파일 2개 미만 폴더는 부모로 합친다. */
class ModuleGrouperTest {

    private static long seq;

    private static FullRunFile f(String path, String layer) {
        return new FullRunFile(++seq, path, layer, false, "h" + seq, null, null);
    }

    @Test
    void AC13_층_묶음_안에서_폴더로_묶고_혼자인_폴더는_부모로_합친다_끝까지_혼자면_루트() {
        List<ModuleGrouper.Module> modules =
                ModuleGrouper.group(
                        List.of(
                                f("be/web/TodoController.java", "controller"),
                                f("be/web/UserController.java", "controller"),
                                f("be/web/admin/AdminController.java", "controller"),
                                f("be/service/TodoService.java", "service"),
                                f("be/service/UserService.java", "service"),
                                f("fe/views/TodoView.vue", "vue"),
                                f("README.md", "doc")));

        assertThat(modules)
                .extracting(
                        ModuleGrouper.Module::key,
                        ModuleGrouper.Module::group,
                        m -> m.files().size())
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(
                                ModuleGrouper.ROOT, LayerGroup.SCREEN, 1),
                        org.assertj.core.groups.Tuple.tuple("be/web", LayerGroup.API, 3),
                        org.assertj.core.groups.Tuple.tuple("be/service", LayerGroup.SERVICE, 2));
    }

    @Test
    void AC13_같은_폴더가_두_층에_걸치면_키에_묶음을_붙인다() {
        List<ModuleGrouper.Module> modules =
                ModuleGrouper.group(
                        List.of(
                                f("app/TodoController.java", "controller"),
                                f("app/UserController.java", "controller"),
                                f("app/TodoService.java", "service"),
                                f("app/UserService.java", "service")));

        assertThat(modules)
                .extracting(ModuleGrouper.Module::key)
                .containsExactly("app@API", "app@SERVICE");
    }
}
