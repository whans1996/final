<script setup>
// UX-8 AC23 "한눈에(3분)" 카드: 한 줄 요약 + 스택 칩 + 층 요약 3줄(AX-1 /map 층 요약) + "다 읽는 데 약 3분".
// 나머지 개요(읽는 순서·API 목록 등)는 "더 보기" 안에 둔다 (AnalysisOverviewTab 그대로).
// 층 요약을 못 받으면(전체 실행 전·실패) 개요의 층 역할(overview.layers)로 대신한다.
import { computed, ref, watch } from 'vue'
import { fetchAnalysisMap } from '@/api/analyses'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { layerLabel, sortByLayer } from '@/utils/layers'
import { uniqueTech } from '@/utils/techStack'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import AnalysisOverviewTab from '@/components/analysis/AnalysisOverviewTab.vue'

const props = defineProps({
  /** fetchAnalysis 응답 */
  analysis: { type: Object, required: true },
  mine: { type: Boolean, default: false },
})

const MAX_LAYERS = 3
const mapLayers = ref(null)
const latest = useLatestRequest()

async function loadMap(id) {
  const req = latest.begin()
  mapLayers.value = null
  try {
    const map = await fetchAnalysisMap(id)
    if (!req.isCurrent()) return
    mapLayers.value = (map?.layers ?? []).filter((l) => l.summary)
  } catch {
    // 층 요약이 없으면 개요의 층 역할로 대신한다
    if (req.isCurrent()) mapLayers.value = []
  }
}
watch(() => props.analysis.id, loadMap, { immediate: true })

// AI 요약은 첫 문장 + "- " 목록으로 올 때가 많다. 기호를 글자로 두지 않고 문단·목록으로 나눈다
const summary = computed(() => {
  const lines = (props.analysis.overview?.summary ?? '')
    .split('\n')
    .map((l) => l.trim())
    .filter(Boolean)
  const isPoint = (l) => /^[-•*]\s+/.test(l)
  return {
    lead: lines.filter((l) => !isPoint(l)),
    points: lines.filter(isPoint).map((l) => l.replace(/^[-•*]\s+/, '')),
  }
})
const stack = computed(() => uniqueTech(props.analysis.overview?.techStack))
const layers = computed(() => {
  if (mapLayers.value?.length) {
    return mapLayers.value
      .slice(0, MAX_LAYERS)
      .map((l) => ({ key: l.group, name: l.label, text: l.summary }))
  }
  return sortByLayer(props.analysis.overview?.layers ?? [])
    .filter((l) => l.role)
    .slice(0, MAX_LAYERS)
    .map((l) => ({ key: l.layer, name: layerLabel(l.layer), text: l.role }))
})
const moreOpen = ref(false)
</script>

<template>
  <section
    class="flex flex-col gap-3 rounded-md bg-surface px-5 py-5 sm:px-7"
    aria-labelledby="flow-glance-title"
    data-section="flow-glance"
  >
    <div class="flex flex-wrap items-baseline justify-between gap-2">
      <h2 id="flow-glance-title" class="m-0 text-lg">한눈에</h2>
      <span class="text-xs text-text-muted" data-field="read-time">다 읽는 데 약 3분</span>
    </div>
    <div
      v-if="summary.lead.length || summary.points.length"
      class="flex max-w-[45em] flex-col gap-2 wrap-anywhere"
      data-field="glance-summary"
    >
      <p v-for="line in summary.lead" :key="line" class="m-0">{{ line }}</p>
      <ul v-if="summary.points.length" class="m-0 flex flex-col gap-1.5">
        <li v-for="point in summary.points" :key="point">{{ point }}</li>
      </ul>
    </div>
    <ul
      v-if="stack.length || analysis.stackSummary"
      class="m-0 flex list-none flex-wrap gap-2 p-0"
      data-field="glance-stack"
    >
      <li v-for="tech in stack" :key="tech">
        <BaseBadge tone="primary">{{ tech }}</BaseBadge>
      </li>
      <li v-if="!stack.length && analysis.stackSummary" class="max-w-full">
        <span
          class="inline-block max-w-full rounded-full bg-surface-2 px-3 py-1 text-xs font-semibold wrap-anywhere"
          >{{ analysis.stackSummary }}</span
        >
      </li>
    </ul>
    <ul
      v-if="layers.length"
      class="m-0 flex list-none flex-col gap-1.5 p-0"
      data-field="glance-layers"
    >
      <li
        v-for="layer in layers"
        :key="layer.key"
        class="flex min-w-0 flex-col gap-0.5 text-sm sm:flex-row sm:gap-3"
        :data-glance-layer="layer.key"
      >
        <strong class="shrink-0 sm:w-24">{{ layer.name }}</strong>
        <span class="wrap-anywhere text-text-muted">{{ layer.text }}</span>
      </li>
    </ul>
    <BaseDisclosure v-model:open="moreOpen" label="더 보기" data-action="glance-more">
      <AnalysisOverviewTab
        v-if="moreOpen"
        :overview="analysis.overview"
        :analysis-id="analysis.id"
        :stack-summary="analysis.stackSummary ?? null"
        :stack-depths="analysis.stackDepths ?? []"
        :unsupported-files="analysis.unsupportedFiles ?? null"
        :mine="mine"
      />
    </BaseDisclosure>
  </section>
</template>
