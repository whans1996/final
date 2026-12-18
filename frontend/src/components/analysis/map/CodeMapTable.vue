<script setup>
// 코드 지도 표 보기 (NU-3 AC38). GET /api/analyses/{id}/structure 응답을 파일 한 줄씩 표로 보인다:
// 파일(파일 탭 링크 ?tab=files&file=<id>) · 층 · 나가는 연결 · 들어오는 연결 · 미확인 연결.
// 연결 수 옆에 종류(utils/structure.js edgeTypeLabel)를 글자로 붙인다. 열 머리의 버튼으로 정렬하고(aria-sort),
// 파일 이름·경로 검색으로 거른다. 정렬 버튼·링크·검색 칸 모두 키보드로 다룬다.
// 코드 지도 탭(AnalysisStructureTab)의 "표로 보기"가 이 컴포넌트를 연다 (AC39).
import { computed, ref, useId } from 'vue'
import { RouterLink } from 'vue-router'
import { LAYER_ORDER, layerLabel } from '@/utils/layers'
import { edgeTypeLabel } from '@/utils/structure'

const props = defineProps({
  /** { nodes, edges: {from,to,type,line,grade}[], unresolved: {fileId,…}[], edgesTruncated, … } */
  structure: { type: Object, required: true },
  /** 파일 링크에 함께 남길 쿼리 (예: 보던 수준 { level }) */
  baseQuery: { type: Object, default: () => ({}) },
})

const searchId = `code-map-search-${useId()}`
const query = ref('')

/** 종류별 수 → "코드 참조 2 · API 호출 1" (종류 순서는 EDGE_TYPE_LABELS 순) */
const TYPE_ORDER = ['IMPORT', 'MYBATIS', 'HTTP']
function breakdown(counts) {
  const types = [...counts.keys()].sort(
    (a, b) =>
      (TYPE_ORDER.indexOf(a) + 1 || TYPE_ORDER.length + 1) -
      (TYPE_ORDER.indexOf(b) + 1 || TYPE_ORDER.length + 1),
  )
  return types.map((t) => `${edgeTypeLabel(t)} ${counts.get(t)}`).join(' · ')
}

const rows = computed(() => {
  const nodes = props.structure?.nodes ?? []
  const stats = new Map(
    nodes.map((n) => [n.fileId, { out: new Map(), in: new Map(), unresolved: 0 }]),
  )
  const bump = (map, type) => map.set(type, (map.get(type) ?? 0) + 1)
  for (const edge of props.structure?.edges ?? []) {
    if (stats.has(edge.from)) bump(stats.get(edge.from).out, edge.type)
    if (stats.has(edge.to)) bump(stats.get(edge.to).in, edge.type)
  }
  for (const item of props.structure?.unresolved ?? []) {
    if (stats.has(item.fileId)) stats.get(item.fileId).unresolved += 1
  }
  const sum = (map) => [...map.values()].reduce((a, b) => a + b, 0)
  return nodes.map((n, index) => {
    const s = stats.get(n.fileId)
    return {
      index,
      fileId: n.fileId,
      name: n.name || n.path?.split('/').at(-1) || String(n.fileId),
      path: n.path ?? '',
      layer: n.layer,
      layerText: layerLabel(n.layer),
      selected: n.selected !== false,
      out: sum(s.out),
      outTypes: breakdown(s.out),
      in: sum(s.in),
      inTypes: breakdown(s.in),
      unresolved: s.unresolved,
    }
  })
})

const COLUMNS = [
  { key: 'name', label: '파일', numeric: false },
  { key: 'layer', label: '층', numeric: false },
  { key: 'out', label: '나가는 연결', numeric: true },
  { key: 'in', label: '들어오는 연결', numeric: true },
  { key: 'unresolved', label: '미확인 연결', numeric: true },
]

const sortKey = ref('layer')
const sortDir = ref('ascending')

function sortBy(column) {
  if (sortKey.value === column.key) {
    sortDir.value = sortDir.value === 'ascending' ? 'descending' : 'ascending'
  } else {
    sortKey.value = column.key
    // 숫자 열은 큰 것부터, 글자 열은 가나다·층 순서부터
    sortDir.value = column.numeric ? 'descending' : 'ascending'
  }
}

const layerRank = (layer) => {
  const i = LAYER_ORDER.indexOf(layer)
  return i === -1 ? LAYER_ORDER.length : i
}
const collator = new Intl.Collator('ko', { sensitivity: 'base', numeric: true })

function compare(a, b) {
  switch (sortKey.value) {
    case 'name':
      return collator.compare(a.name, b.name) || collator.compare(a.path, b.path)
    case 'layer':
      return layerRank(a.layer) - layerRank(b.layer)
    default:
      return a[sortKey.value] - b[sortKey.value]
  }
}

const shown = computed(() => {
  const q = query.value.trim().toLowerCase()
  const filtered = q
    ? rows.value.filter((r) => r.name.toLowerCase().includes(q) || r.path.toLowerCase().includes(q))
    : rows.value
  const sign = sortDir.value === 'ascending' ? 1 : -1
  // 같으면 원래(응답) 순서를 지킨다
  return [...filtered].sort((a, b) => sign * compare(a, b) || a.index - b.index)
})

const truncated = computed(
  () =>
    Boolean(props.structure?.edgesTruncated) ||
    Boolean(props.structure?.unresolvedTruncated) ||
    Boolean(props.structure?.nodesTruncated),
)

const fileLink = (fileId) => ({
  query: { ...props.baseQuery, tab: 'files', file: String(fileId) },
})

const CELL = 'border-b border-border px-3 py-2 text-left align-top'
</script>

<template>
  <section class="flex min-w-0 flex-col gap-3" data-section="code-map-table">
    <p v-if="rows.length === 0" class="m-0 text-sm text-text-muted">표로 보일 파일이 없어요.</p>
    <template v-else>
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div class="flex min-w-0 flex-col gap-1">
          <label :for="searchId" class="text-sm font-bold">파일 이름으로 거르기</label>
          <input
            :id="searchId"
            v-model="query"
            type="search"
            name="file-filter"
            placeholder="예: Controller, todos.js"
            class="h-11 w-full min-w-0 rounded-sm border-[1.5px] border-border-input bg-surface px-3 text-sm text-text sm:w-72"
          />
        </div>
        <p class="m-0 text-sm text-text-muted" role="status" data-role="table-count">
          {{ query.trim() ? `${rows.length}개 중 ${shown.length}개` : `파일 ${rows.length}개` }}
        </p>
      </div>
      <p v-if="truncated" class="m-0 text-sm text-warning">
        연결이 많아 일부만 셌어요. 수는 실제보다 적을 수 있어요.
      </p>
      <div
        class="max-w-full overflow-x-auto rounded-sm border border-border"
        role="region"
        aria-label="코드 지도 표"
        tabindex="0"
      >
        <table class="w-full min-w-[640px] border-collapse text-sm">
          <caption class="sr-only">
            파일별 연결 수. 열 머리의 버튼으로 정렬해요.
          </caption>
          <thead class="bg-bg">
            <tr>
              <th
                v-for="column in COLUMNS"
                :key="column.key"
                scope="col"
                :data-sort-key="column.key"
                :aria-sort="sortKey === column.key ? sortDir : 'none'"
                :class="[CELL, 'p-0 font-semibold whitespace-nowrap']"
              >
                <button
                  type="button"
                  class="inline-flex min-h-11 w-full cursor-pointer items-center gap-1 bg-transparent px-3 text-left font-semibold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary"
                  @click="sortBy(column)"
                >
                  <span data-label>{{ column.label }}</span>
                  <span aria-hidden="true" class="font-mono text-xs text-text-muted">{{
                    sortKey === column.key ? (sortDir === 'ascending' ? '▲' : '▼') : '↕'
                  }}</span>
                </button>
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="shown.length === 0">
              <td :colspan="COLUMNS.length" :class="[CELL, 'text-text-muted']">
                "{{ query.trim() }}"에 맞는 파일이 없어요.
              </td>
            </tr>
            <tr v-for="row in shown" :key="row.fileId" :data-file-id="row.fileId">
              <td :class="[CELL, 'max-w-[22rem]']">
                <RouterLink :to="fileLink(row.fileId)" class="font-semibold break-all">
                  <span data-field="name">{{ row.name }}</span>
                </RouterLink>
                <!-- AU-1 AC25: 뜻을 툴팁으로 -->
                <span
                  v-if="!row.selected"
                  class="ms-1 text-xs text-text-muted"
                  title="AI가 설명할 핵심 파일로 고르지 않은 파일이에요. 코드와 연결은 볼 수 있어요."
                  data-role="unselected-mark"
                  >(선별 밖)</span
                >
                <span class="block font-mono text-xs break-all text-text-muted">{{
                  row.path
                }}</span>
              </td>
              <td :class="[CELL, 'whitespace-nowrap']" data-field="layer">{{ row.layerText }}</td>
              <td :class="CELL" data-field="out">
                <span class="font-num font-semibold">{{ row.out }}</span>
                <span v-if="row.outTypes" class="block text-xs text-text-muted">{{
                  row.outTypes
                }}</span>
              </td>
              <td :class="CELL" data-field="in">
                <span class="font-num font-semibold">{{ row.in }}</span>
                <span v-if="row.inTypes" class="block text-xs text-text-muted">{{
                  row.inTypes
                }}</span>
              </td>
              <td :class="[CELL, 'font-num']" data-field="unresolved">{{ row.unresolved }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>
  </section>
</template>
