<script setup>
// UX-16: 시안 화면에 없는 분석 도구를 모은 곳 (틀은 DcLayout). 부품은 그대로 쓰고 여기서는 고르기와 연결만 한다
import { onBeforeUnmount, computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchAnalysis } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AnalysisConceptRerun from '@/components/analysis/AnalysisConceptRerun.vue'
import AnalysisConceptsTab from '@/components/analysis/AnalysisConceptsTab.vue'
import AnalysisExportButton from '@/components/analysis/AnalysisExportButton.vue'
import AnalysisFilesTab from '@/components/analysis/AnalysisFilesTab.vue'
import AnalysisFlowsTab from '@/components/analysis/AnalysisFlowsTab.vue'
import AnalysisManagePanel from '@/components/analysis/AnalysisManagePanel.vue'
import AnalysisPortfolioButton from '@/components/analysis/AnalysisPortfolioButton.vue'
import AnalysisQuizTab from '@/components/analysis/AnalysisQuizTab.vue'
import AnalysisStructureTab from '@/components/analysis/AnalysisStructureTab.vue'
import CodeQaPanel from '@/components/analysis/CodeQaPanel.vue'
import CodeSearchBox from '@/components/analysis/CodeSearchBox.vue'
import ExcludedFilesNote from '@/components/analysis/ExcludedFilesNote.vue'
import LearningPathSection from '@/components/analysis/LearningPathSection.vue'
import PracticeTasks from '@/components/analysis/PracticeTasks.vue'
import RouteList from '@/components/analysis/RouteList.vue'
import BackLink from '@/components/common/BackLink.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import { parseLines } from '@/utils/interviewFormat'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'

const route = useRoute()
const router = useRouter()
const id = computed(() => Number(route.params.id))
const latest = useLatestRequest()

const detail = ref(null)
const failed = ref('')
const conversationId = ref(null)

async function load() {
  const request = latest.begin()
  failed.value = ''
  detail.value = null
  conversationId.value = null
  try {
    const result = await fetchAnalysis(id.value)
    if (!request.isCurrent()) return
    detail.value = result
    if (result.status === 'DONE') await openExplanations(result)
  } catch (e) {
    if (request.isCurrent()) failed.value = errorMessage(e)
  }
}
// 파일·기능 탭의 설명 고치기·메모·틀렸어요가 이 저장소를 쓴다
const levelStore = useAnalysisExplanationsStore()
async function openExplanations(result) {
  await levelStore.open(result.id, { mine: result.mine === true, loggedIn: true })
  levelStore.setCurrent(levelStore.originalLevel)
}
onBeforeUnmount(() => levelStore.leave())
watch(id, load, { immediate: true })

const mine = computed(() => detail.value?.mine === true)
const TABS = computed(() => [
  { value: 'files', label: '파일' },
  { value: 'structure', label: '구조' },
  { value: 'flows', label: '기능' },
  { value: 'concepts', label: '개념' },
  { value: 'quiz', label: '퀴즈·기록' },
  { value: 'ask', label: '코드에 묻기' },
  ...(mine.value ? [{ value: 'manage', label: '공유·내보내기' }] : []),
])
const tab = computed({
  get: () =>
    TABS.value.some((t) => t.value === route.query.view) ? route.query.view : TABS.value[0].value,
  set: (value) => router.replace({ query: { ...route.query, view: value } }),
})

// 도구 안의 "이 파일 보기"는 같은 화면의 파일 탭으로 보낸다 (옛 지도 방과 같은 ?file=&lines=)
const selectedFileId = computed(() => {
  const n = Number(route.query.file)
  return Number.isInteger(n) && n > 0 ? n : null
})
const highlight = computed(() => (selectedFileId.value ? parseLines(route.query.lines) : null))
function openFile(fileId, lines = null) {
  const query = { ...route.query, view: 'files', file: String(fileId) }
  delete query.lines
  if (lines) query.lines = String(lines)
  router.replace({ query })
}
const unselectedCount = computed(() => {
  const d = detail.value
  if (!mine.value || d?.indexedFileCount == null) return null
  return Math.max(0, d.indexedFileCount - (d.fileCount ?? 0))
})
const manageDetail = computed(() => ({ ...detail.value, status: detail.value.status ?? 'DONE' }))
</script>

<template>
  <BackLink :to="`/analyses/${id}`">분석 요약</BackLink>
  <h1>분석 도구</h1>
  <p v-if="failed" class="text-danger" role="alert">
    {{ failed }} <button type="button" class="underline" @click="load">다시 시도</button>
  </p>
  <p v-else-if="!detail" role="status" class="text-text-muted">불러오는 중</p>
  <BaseTabs v-else v-model="tab" :items="TABS" label="분석 도구">
    <template #files>
      <CodeSearchBox class="mb-4" :analysis-id="id" @select="openFile" />
      <ExcludedFilesNote
        v-if="detail.droppedFileCount"
        class="mb-4"
        :analysis-id="id"
        :dropped="detail.droppedFileCount"
        :mine="mine"
      />
      <AnalysisFilesTab
        :analysis-id="id"
        :reading-order="detail.overview?.readingOrder ?? []"
        :selected-file-id="selectedFileId"
        :highlight="highlight"
        :mine="mine"
        :unselected-count="unselectedCount"
        @select="openFile"
      />
    </template>
    <template #structure>
      <AnalysisStructureTab
        :analysis-id="id"
        :apis="detail.overview?.apis ?? []"
        :mine="mine"
        :active="true"
        :total-files="detail.indexedFileCount ?? null"
      />
    </template>
    <template #flows>
      <div class="flex flex-col gap-6">
        <AnalysisFlowsTab
          :analysis-id="id"
          :apis="detail.overview?.apis ?? []"
          :readonly="!mine"
          @select-file="openFile"
        />
        <RouteList :analysis-id="id" :readonly="!mine" @select-file="openFile" />
        <LearningPathSection :analysis-id="id" @select-file="openFile" />
        <PracticeTasks :analysis-id="id" @select-file="openFile" />
      </div>
    </template>
    <template #concepts>
      <AnalysisConceptsTab
        :analysis-id="id"
        :owner="mine"
        :can-add-review="true"
        @select-file="openFile"
      />
    </template>
    <template #quiz>
      <AnalysisQuizTab
        :analysis-id="id"
        :quiz-status="detail.quizStatus ?? null"
        :regenerations-left="detail.quizRegenerationsLeft ?? 0"
        :fail-reason="detail.quizFailReason ?? null"
        @updated="load"
      />
    </template>
    <template #ask>
      <CodeQaPanel
        :analysis-id="id"
        :mine="mine"
        :conversation-id="conversationId"
        @select-file="openFile"
        @select-conversation="conversationId = $event"
      />
    </template>
    <template #manage>
      <div class="flex flex-col gap-6">
        <AnalysisConceptRerun
          :analysis-id="id"
          :concept-status="detail.conceptStatus ?? null"
          :reruns-left="detail.conceptRerunsLeft ?? 0"
          @updated="load"
          @open-files="tab = 'files'"
        />
        <AnalysisManagePanel
          :detail="manageDetail"
          @updated="load"
          @deleted="router.push('/analyses')"
        />
        <div class="flex flex-wrap gap-3">
          <AnalysisExportButton
            :analysis-id="id"
            :source-type="detail.sourceType"
            :source-url="detail.sourceUrl"
            :is-public="detail.isPublic === true"
          />
          <AnalysisPortfolioButton :analysis-id="id" :ready="true" />
        </div>
        <RouterLink
          class="underline"
          :to="{ name: 'post-write', query: { analysisId: String(id) } }"
          data-action="ask-community"
        >
          커뮤니티에 질문하기
        </RouterLink>
      </div>
    </template>
  </BaseTabs>
</template>
