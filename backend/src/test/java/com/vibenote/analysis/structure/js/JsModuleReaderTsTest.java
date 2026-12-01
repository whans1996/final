package com.vibenote.analysis.structure.js;

import static com.vibenote.analysis.structure.StructureFiles.file;
import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.structure.EdgeType;
import com.vibenote.analysis.structure.StructureEdge;
import com.vibenote.analysis.structure.StructureLinks;
import com.vibenote.analysis.structure.UnresolvedKind;
import com.vibenote.analysis.structure.UnresolvedLink;
import com.vibenote.analysis.structure.UnresolvedReason;
import com.vibenote.analysis.structure.WorkBudget;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * F-26b AC1·AC3·AC12 TS·TSX·JSX 모듈 import (docs/specs/F-26b-ts-react-structure.md 5.3절). 합성 코드만 쓴다.
 */
class JsModuleReaderTsTest {

    private static AnalysisFile js(long id, String path, String content) {
        return file(id, path, path.endsWith(".vue") ? "vue" : "js", content);
    }

    private static AnalysisFile empty(long id, String path) {
        return js(id, path, "export const x = 1\n");
    }

    private static StructureLinks read(AnalysisFile... files) {
        StructureLinks links = new StructureLinks();
        JsModuleReader.read(List.of(files), links, WorkBudget.unlimited());
        return links;
    }

    private static StructureEdge imp(long from, long to, int line) {
        return new StructureEdge(from, to, EdgeType.IMPORT, line);
    }

    private static UnresolvedLink notSelected(long fileId, int line, String path) {
        return new UnresolvedLink(
                fileId, line, UnresolvedKind.IMPORT, UnresolvedReason.NOT_SELECTED, path);
    }

    @Test
    void AC1_타입만_가져오는_import는_간선을_만들지_않는다() {
        StructureLinks links =
                read(
                        js(
                                1,
                                "src/a/List.ts",
                                """
                                import type { Todo } from './types'
                                export type { Page } from './page'
                                import { type A, type B as BB } from './ab'
                                import { type C, useC } from './c'
                                import D, { type E } from './d'
                                import type F from './f'
                                import { type } from './typeName'
                                import type * as G from './g'
                                export type * from './h'
                                import type { M } from './missing'
                                import type from './typeDefault'
                                export { type K, k } from './k'
                                """),
                        empty(2, "src/a/types.ts"),
                        empty(3, "src/a/page.ts"),
                        empty(4, "src/a/ab.ts"),
                        empty(5, "src/a/c.ts"),
                        empty(6, "src/a/d.ts"),
                        empty(7, "src/a/f.ts"),
                        empty(8, "src/a/typeName.ts"),
                        empty(9, "src/a/g.ts"),
                        empty(10, "src/a/h.ts"),
                        empty(11, "src/a/typeDefault.ts"),
                        empty(12, "src/a/k.ts"));

        assertThat(links.edges())
                .containsExactlyInAnyOrder(
                        imp(1, 5, 4), imp(1, 6, 5), imp(1, 8, 7), imp(1, 11, 11), imp(1, 12, 12));
        assertThat(links.unresolved()).isEmpty();
    }

    @Test
    void AC3_ts_tsx_index_후보와_js로_적은_ts_지정자를_푼다() {
        StructureLinks links =
                read(
                        js(
                                1,
                                "src/a/List.tsx",
                                """
                                import { Item } from './Item'
                                import { api } from '../api'
                                import { useTodos } from '@/hooks/useTodos'
                                import { fmt } from './util.js'
                                import { Row } from './Row.jsx'
                                import dup from './dup'
                                import M from './Missing'
                                import G from './gone.js'
                                import L from './Lazy.tsx'
                                import S from './style.css'
                                import R from 'react'
                                """),
                        empty(2, "src/a/Item.tsx"),
                        empty(3, "src/api/index.ts"),
                        empty(4, "src/hooks/useTodos.ts"),
                        empty(5, "src/a/util.ts"),
                        empty(6, "src/a/Row.tsx"),
                        empty(7, "src/a/dup.ts"),
                        empty(8, "src/a/dup.js"));

        assertThat(links.edges())
                .containsExactlyInAnyOrder(
                        imp(1, 2, 1),
                        imp(1, 3, 2),
                        imp(1, 4, 3),
                        imp(1, 5, 4),
                        imp(1, 6, 5),
                        imp(1, 7, 6));
        assertThat(links.unresolved())
                .containsExactly(
                        notSelected(1, 7, "src/a/Missing"),
                        notSelected(1, 8, "src/a/gone.js"),
                        notSelected(1, 9, "src/a/Lazy.tsx"));
    }

    @Test
    void AC3_vue_ts_블록도_ts_파일을_import한다() {
        StructureLinks links =
                read(
                        js(
                                1,
                                "src/views/TodoView.vue",
                                """
                                <template><div /></template>
                                <script setup lang="ts">
                                import type { Todo } from '@/types'
                                import { fetchTodos } from '@/api/todoApi'
                                </script>
                                """),
                        empty(2, "src/types/index.ts"),
                        empty(3, "src/api/todoApi.ts"));

        assertThat(links.edges()).containsExactly(imp(1, 3, 4));
    }

    @Test
    void AC12_템플릿_안의_동적_import와_require도_import다() {
        StructureLinks links =
                read(
                        js(
                                1,
                                "src/main.js",
                                """
                                const s = `${import('./lazy')}-${require('./x')}`
                                const t = `${`${import('./deep')}`}`
                                """),
                        empty(2, "src/lazy.js"),
                        empty(3, "src/x.js"));

        assertThat(links.edges()).containsExactlyInAnyOrder(imp(1, 2, 1), imp(1, 3, 1));
        assertThat(links.unresolved()).containsExactly(notSelected(1, 2, "src/deep"));
    }

    /** 리뷰 지적: 원본에 없는 JSX 합성 토큰도 파일 토큰 상한에 세어 그 파일만 PARSE_ERROR다 (AC14). */
    @Test
    void AC14_JSX_합성_토큰도_파일_토큰_상한에_센다() {
        String many = "<i/>".repeat(30_000);
        AnalysisFile huge =
                js(1, "src/Huge.tsx", "export const A = () => <div>" + many + "</div>\n");
        AnalysisFile ok = js(2, "src/Ok.ts", "import { B } from './B'\nexport const A = 1\n");
        AnalysisFile b = js(3, "src/B.tsx", "export const B = 1\n");
        StructureLinks links = new StructureLinks();

        JsModuleReader.read(
                List.of(huge, ok, b), links, WorkBudget.unlimited(), 100_000, Integer.MAX_VALUE);

        assertThat(links.unresolved())
                .extracting(UnresolvedLink::fileId, UnresolvedLink::detail)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(1L, JsTokenizer.TOO_MANY_TOKENS));
        assertThat(links.edges()).contains(new StructureEdge(2, 3, EdgeType.IMPORT, 1));
    }
}
