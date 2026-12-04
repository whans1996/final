<script setup>
// SC-07 "구조" 탭 (F-21a AC14·AC15). 파일 의존 그래프를 1회 불러와 그래프, 연결 목록, 확인하지 못한 연결을 보여 준다.
// 그래프는 U-1b Vue Flow(`components/graph/StructureGraphLoader.vue`, B)이고 이 탭을 열 때만 청크를 불러온다 (U-1b AC14·AC15).
// 그림에는 간선이 있는 파일만 넣고, 나머지는 "연결 없는 파일"에 경로로 나열한다. 파일 이름은 파일 탭 링크다.
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import StructureGraphLoader from '@/components/graph/StructureGraphLoader.vue'
import { fetchAnalysisStructure } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { groupByLayer } from '@/utils/layers'
import { edgeTypeLabel, unresolvedReasonLabel } from '@/utils/structure'

const props = defineProps({
  analysisId: { type: Number, required: true },
})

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

onMounted(load)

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
        <p class="text-sm text-text-muted" data-role="legend">
          실선 = 코드 참조 · 점선 = API 호출 · 코드에서 확정한 연결만 그립니다
        </p>
        <p
          v-if="structure.edgesTruncated"
          class="rounded-sm bg-bg px-3 py-2 text-sm"
          role="status"
          data-message="edges-truncated"
        >
          연결이 많아 150개까지만 보여 줍니다.
        </p>
        <StructureGraphLoader :structure="structure" />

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
