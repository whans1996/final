<script setup>
// SC-07 "코드 지도" 탭 (F-21a AC14·AC15, WP-5 AC5·AC6). 파일 의존 그래프를 1회 불러와 그래프, 연결 목록, 확인하지 못한 연결을 보여 준다.
// WP-5 AC6: 흐름 목록도 불러와 "흐름 겹치기"에서 DONE 흐름 하나를 고르면 단계 파일에 번호 배지·이어진 단계 사이에 선로를 그린다.
// 고른 흐름은 부모가 주소(?flow=)에 둔다 (flowId prop, select-flow 이벤트). 흐름 목록을 못 받으면 겹치기만 숨긴다.
// 그래프는 U-1b Vue Flow(`components/graph/StructureGraphLoader.vue`, B)이고 이 탭을 열 때만 청크를 불러온다 (U-1b AC14·AC15).
// 그림에는 간선이 있는 파일만 넣고, 나머지는 "연결 없는 파일"에 경로로 나열한다. 파일 이름은 파일 탭 링크다.
import { computed, onMounted, ref, useId } from 'vue'
import { RouterLink } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import StructureGraphLoader from '@/components/graph/StructureGraphLoader.vue'
import { fetchAnalysisFlows, fetchAnalysisStructure } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { groupByLayer } from '@/utils/layers'
import { flowOverlay } from '@/utils/structureGraph'
import { edgeTypeLabel, unresolvedReasonLabel } from '@/utils/structure'

const props = defineProps({
  analysisId: { type: Number, required: true },
  // 겹친 흐름 id (?flow=). null이면 겹치지 않음
  flowId: { type: Number, default: null },
})

const emit = defineEmits(['select-flow'])

const flows = ref(null)
const overlaySelectId = `flow-overlay-${useId()}`
const doneFlows = computed(() =>
  (flows.value ?? []).filter((f) => f.status === 'DONE' && Array.isArray(f.steps)),
)
const overlayFlow = computed(() => doneFlows.value.find((f) => f.id === props.flowId) ?? null)
// 단계 파일이 지도(간선 있는 파일)에 하나도 없으면 겹치지 않고 안내만 한다 (전부 흐려지지 않게, WP-5 리뷰)
const overlay = computed(() => {
  const result = flowOverlay(overlayFlow.value)
  if (!result || !structure.value) return null
  const onMap = new Set(structure.value.edges.flatMap((e) => [e.from, e.to]))
  return [...result.steps.keys()].some((id) => onMap.has(id)) ? result : null
})
const overlayOffMap = computed(() => overlayFlow.value != null && overlay.value == null)

async function loadFlows() {
  try {
    flows.value = await fetchAnalysisFlows(props.analysisId)
  } catch {
    flows.value = null // 겹치기만 숨기고 지도는 그대로 보인다
  }
}

function onFlowChange(event) {
  const id = Number(event.target.value)
  emit('select-flow', Number.isInteger(id) && id > 0 ? id : null)
}

const structure = ref(null)
const loading = ref(true)
const loadError = ref('')

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    structure.value = await fetchAnalysisStructure(props.analysisId)
  } catch (error) {
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  load()
  loadFlows()
})

const nodesById = computed(() => new Map((structure.value?.nodes ?? []).map((n) => [n.fileId, n])))
const hasEdges = computed(() => (structure.value?.edges.length ?? 0) > 0)
const isolatedNodes = computed(() => {
  if (!structure.value) return []
  const linked = new Set(structure.value.edges.flatMap((e) => [e.from, e.to]))
  return structure.value.nodes.filter((n) => !linked.has(n.fileId))
})
const layerGroups = computed(() => groupByLayer(structure.value?.nodes ?? []))

// 접힌 목록 공통 모양 (연결 없는 파일·연결 목록·확인하지 못한 연결·레이어 묶음)
const ROWS = 'mt-2 flex flex-col gap-1 ps-4 text-sm [&_li]:wrap-anywhere'

function fileName(fileId) {
  return nodesById.value.get(fileId)?.name ?? `파일 ${fileId}`
}

function fileLink(fileId) {
  return { query: { tab: 'files', file: String(fileId) } }
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4">
    <p v-if="loading" class="text-text-muted">구조를 불러오는 중입니다…</p>

    <div v-else-if="loadError" class="flex flex-col items-start gap-3">
      <p class="text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="load">
        다시 시도
      </BaseButton>
    </div>

    <template v-else-if="structure">
      <template v-if="hasEdges">
        <div
          v-if="flows"
          class="flex flex-wrap items-center gap-2 text-sm"
          data-section="flow-overlay"
        >
          <template v-if="doneFlows.length > 0">
            <label :for="overlaySelectId" class="font-semibold">흐름 겹치기</label>
            <select
              :id="overlaySelectId"
              class="rounded-sm border border-border bg-surface px-2 py-1 text-text"
              data-e2e="flow-overlay"
              :value="overlayFlow ? String(overlayFlow.id) : ''"
              @change="onFlowChange"
            >
              <option value="">겹치지 않음</option>
              <option v-for="f in doneFlows" :key="f.id" :value="String(f.id)">
                {{ f.method }} {{ f.path }}
              </option>
            </select>
          </template>
          <p v-else class="m-0 text-text-muted" data-message="no-flows">
            흐름을 만들면 지도 위에 겹쳐 볼 수 있어요.
          </p>
          <p v-if="overlayOffMap" class="m-0 text-text-muted" data-message="flow-off-map">
            이 흐름의 파일이 지도에 없어요.
          </p>
        </div>
        <p class="text-sm text-text-muted" data-role="legend">
          실선 = 코드 참조 · 점선 = API 호출 · 코드에서 확정한 연결만 그립니다
          <template v-if="overlay">
            · 굵은 선 = 흐름 (실선 ■ 코드로 확인 · 점선 □ AI 해석), 숫자 = 단계</template
          >
        </p>
        <p
          v-if="structure.edgesTruncated"
          class="rounded-sm bg-bg px-3 py-2 text-sm"
          role="status"
          data-message="edges-truncated"
        >
          연결이 많아 150개까지만 보여 줍니다.
        </p>
        <StructureGraphLoader :structure="structure" :overlay="overlay" />

        <details v-if="isolatedNodes.length > 0" data-section="isolated">
          <summary class="cursor-pointer font-semibold">
            연결 없는 파일 {{ isolatedNodes.length }}개
          </summary>
          <ul :class="ROWS">
            <li v-for="n in isolatedNodes" :key="n.fileId">{{ n.path }}</li>
          </ul>
        </details>

        <details data-section="edges">
          <summary class="cursor-pointer font-semibold">연결 목록</summary>
          <ul :class="ROWS">
            <li v-for="(edge, index) in structure.edges" :key="index">
              <RouterLink :to="fileLink(edge.from)">{{ fileName(edge.from) }}</RouterLink>:{{
                edge.line
              }}
              →
              <RouterLink :to="fileLink(edge.to)">{{ fileName(edge.to) }}</RouterLink>
              ({{ edgeTypeLabel(edge.type) }})
            </li>
          </ul>
        </details>
      </template>

      <template v-else>
        <p class="text-text-muted" data-message="no-edges">파일 사이 연결을 찾지 못했습니다.</p>
        <section v-for="group in layerGroups" :key="group.layer" data-layer-group>
          <h3 class="text-base">{{ group.label }}</h3>
          <ul :class="ROWS">
            <li v-for="n in group.items" :key="n.fileId">{{ n.path }}</li>
          </ul>
        </section>
      </template>

      <details v-if="structure.unresolved.length > 0" data-section="unresolved">
        <summary class="cursor-pointer font-semibold">
          확인하지 못한 연결 {{ structure.unresolved.length }}개
        </summary>
        <ul :class="ROWS">
          <li v-for="(item, index) in structure.unresolved" :key="index">
            {{ fileName(item.fileId) }}:{{ item.line }} · {{ unresolvedReasonLabel(item.reason)
            }}<template v-if="item.detail">
              · <code>{{ item.detail }}</code></template
            >
          </li>
        </ul>
      </details>
    </template>
  </div>
</template>
