<script setup>
// FR-1a AC7 서랍 카드 탭: 개념 카드 요약 · 이 분석에서 내 코드 등장 줄 · "카드 화면으로" 링크 (FR-1 0.2절).
// 개념을 고르지 않았으면 개념 이름을 누르라는 안내만 보인다
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchConcept } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { codeLink, fileLinesLabel } from '@/utils/codeLink'
import FactBadge from './FactBadge.vue'

const props = defineProps({
  conceptId: { type: Number, default: null },
  analysisId: { type: Number, required: true },
})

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

// 보는 사람 수준의 요약이 있으면 그것을, 없으면 공통 요약
const summary = computed(() => {
  const c = concept.value
  if (!c) return ''
  const mine = (c.levels ?? []).find((l) => l.level === c.viewerLevel)?.summary
  return mine || c.summary || ''
})
// 이 분석에서 내 코드에 나온 줄 (같은 파일·줄은 하나만)
const appearances = computed(() => {
  const seen = new Set()
  return (concept.value?.appearances ?? [])
    .filter((a) => a.analysisId === props.analysisId && a.fileId != null)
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
      <section
        v-if="appearances.length"
        class="flex flex-col gap-1"
        data-section="drawer-card-lines"
      >
        <h4 class="m-0 flex items-center gap-2 text-sm font-semibold">내 코드에 나온 곳</h4>
        <ul class="m-0 flex list-none flex-col gap-1 p-0">
          <li v-for="a in appearances" :key="`${a.fileId}:${a.startLine}:${a.endLine}`">
            <RouterLink
              :to="codeLink(analysisId, a)"
              class="font-mono text-sm"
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
        class="self-start text-sm font-semibold"
        data-action="drawer-card-open"
        data-no-drawer
        >카드 화면으로 →</RouterLink
      >
    </template>
  </div>
</template>
