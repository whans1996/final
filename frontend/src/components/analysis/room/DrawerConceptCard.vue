<script setup>
// FR-1a AC7 서랍 카드 탭: 개념 카드 요약 · 이 분석에서 내 코드 등장 줄 · "카드 화면으로" 링크 (FR-1 0.2절).
// 개념을 고르지 않았으면 개념 이름을 누르라는 안내만 보인다
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fetchConcept } from '@/api/concepts'
import { fetchAnalysisConcepts } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { fileLinesLabel, keepRoomQuery, roomLink } from '@/utils/codeLink'
import { linesQuery } from '@/utils/flowEvidence'
import FactBadge from './FactBadge.vue'
import ConceptPicto from './ConceptPicto.vue'

const props = defineProps({
  conceptId: { type: Number, default: null },
  analysisId: { type: Number, required: true },
})

const route = useRoute()
const concept = ref(null)
const loading = ref(false)
const error = ref('')
const latest = useLatestRequest()

async function load(id) {
  const req = latest.begin()
  concept.value = null
  error.value = ''
  if (id == null) {
    loading.value = false
    return
  }
  loading.value = true
  try {
    const result = await fetchConcept(id)
    if (req.isCurrent()) concept.value = result
  } catch (e) {
    if (req.isCurrent()) error.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}
watch(() => props.conceptId, load, { immediate: true })

// 이 분석에서 개념이 나온 줄은 분석 범위 목록(GET /analyses/{id}/concepts)에서 고른다.
// 카드 상세의 appearances는 보는 사람의 최근 분석 10개뿐이라 남의 공개 분석·예전 분석 줄이 빠진다 (PR #584 Codex)
const analysisItems = ref(null)
const itemsLatest = useLatestRequest()
async function loadItems(analysisId) {
  const req = itemsLatest.begin()
  analysisItems.value = null
  try {
    const result = await fetchAnalysisConcepts(analysisId)
    if (req.isCurrent()) analysisItems.value = result?.items ?? []
  } catch {
    // 못 받으면 카드 상세의 등장 위치로 대신한다
    if (req.isCurrent()) analysisItems.value = null
  }
}
watch(() => props.analysisId, loadItems, { immediate: true })

// 보는 사람 수준의 요약이 있으면 그것을, 없으면 공통 요약
const summary = computed(() => {
  const c = concept.value
  if (!c) return ''
  const mine = (c.levels ?? []).find((l) => l.level === c.viewerLevel)?.summary
  return mine || c.summary || ''
})
// 줄 링크도 서랍(카드)·수준·샘플을 이어 준다: 카드를 읽던 그대로 코드 근거를 본다 (PR #584 Codex)
function lineLink(a) {
  return roomLink(props.analysisId, 'MAP', {
    ...keepRoomQuery(route.query),
    tab: 'files',
    file: a.fileId,
    lines: linesQuery(a.startLine, a.endLine),
  })
}
// 이 분석에서 내 코드에 나온 줄 (같은 파일·줄은 하나만)
const appearances = computed(() => {
  const seen = new Set()
  const scoped =
    analysisItems.value != null && props.conceptId != null
      ? analysisItems.value.filter((item) => item.concept?.id === props.conceptId)
      : (concept.value?.appearances ?? []).filter((a) => a.analysisId === props.analysisId)
  return scoped
    .filter((a) => a.fileId != null)
    .filter((a) => {
      const key = `${a.fileId}:${a.startLine ?? ''}:${a.endLine ?? ''}`
      if (seen.has(key)) return false
      seen.add(key)
      return true
    })
    .slice(0, 8)
})
</script>

<template>
  <div class="flex flex-col gap-3" data-section="drawer-card">
    <p
      v-if="conceptId == null"
      class="m-0 text-sm text-text-muted"
      data-message="drawer-card-empty"
    >
      개념 이름을 누르면 여기에 카드가 열려요. 화면은 그대로 두고 읽을 수 있어요.
    </p>
    <p v-else-if="loading" class="m-0 text-sm text-text-muted">카드를 불러오는 중…</p>
    <p v-else-if="error" class="m-0 text-sm text-danger" role="alert">{{ error }}</p>
    <template v-else-if="concept">
      <h3 class="m-0 text-lg" data-field="drawer-card-name">{{ concept.name }}</h3>
      <p class="m-0 text-sm wrap-anywhere" data-field="drawer-card-summary">{{ summary }}</p>
      <!-- FR-1d AC50: 시드 카드 상위 15장은 순서·상태를 보이는 짧은 그림 (모션 끄기면 정지 그림) -->
      <ConceptPicto :name="concept.name" />
      <section
        v-if="appearances.length"
        class="flex flex-col gap-1"
        data-section="drawer-card-lines"
      >
        <h4 class="m-0 flex items-center gap-2 text-sm font-semibold">내 코드에 나온 곳</h4>
        <ul class="m-0 flex list-none flex-col gap-1 p-0">
          <li v-for="a in appearances" :key="`${a.fileId}:${a.startLine}:${a.endLine}`">
            <RouterLink
              :to="lineLink(a)"
              class="inline-flex min-h-11 items-center font-mono text-sm wrap-anywhere"
              :title="a.filePath ?? undefined"
              data-action="drawer-card-line"
              >{{ fileLinesLabel(a.filePath, a.startLine, a.endLine) }}</RouterLink
            >
            <FactBadge :kind="a.grade === 'AI' ? 'ai' : 'code'" class="ms-2" />
          </li>
        </ul>
      </section>
      <RouterLink
        :to="`/concepts/${concept.id}`"
        class="inline-flex min-h-11 items-center self-start text-sm font-semibold"
        data-action="drawer-card-open"
        data-no-drawer
        >카드 화면으로 →</RouterLink
      >
    </template>
  </div>
</template>
