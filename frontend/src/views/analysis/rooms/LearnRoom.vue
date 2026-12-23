<script setup>
// FR-1a 배우기 방 (/analyses/:id/learn, /learn/:unitId). 흐름 단원 목록(기본)·단원 하나의 4단계(?stage=&step=, UX-8 AC23~AC34),
// 하위 보기 ?tab=concepts(개념, F-08)·quiz(퀴즈, F-14 — 주인만, 샘플이면 샘플 퀴즈 WP-4 AC16).
// 흐름 단원이 없으면(만들기 전·못 찾음·샘플) 개념 보기를 먼저 보인다. 흐름 화면의 "보조 도구"는 그 방으로 간다
// (코드 지도·파일·실행 흐름 → 지도 방, 개념·퀴즈 → 이 방 하위 보기). 배우기 방의 자세한 모양(스텝퍼·선택 단원)은 FR-1d.
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAnalysisRoomContext } from '@/composables/useAnalysisRoom'
import { keepRoomQuery, roomLink } from '@/utils/codeLink'
import BaseTabs from '@/components/common/BaseTabs.vue'
import TabActiveScope from '@/components/common/TabActiveScope.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FlowUnitHome from '@/components/analysis/flow/FlowUnitHome.vue'
import FlowUnitView from '@/components/analysis/flow/FlowUnitView.vue'
import FlowListFailed from '@/components/analysis/flow/FlowListFailed.vue'
import FlowSummaryLine from '@/components/analysis/flow/FlowSummaryLine.vue'
import AnalysisConceptRerun from '@/components/analysis/AnalysisConceptRerun.vue'
import AnalysisConceptsTab from '@/components/analysis/AnalysisConceptsTab.vue'
import AnalysisQuizTab from '@/components/analysis/AnalysisQuizTab.vue'
import SampleQuiz from '@/components/analysis/SampleQuiz.vue'
import PracticeTasks from '@/components/analysis/PracticeTasks.vue'
import FactBadge from '@/components/analysis/room/FactBadge.vue'

const route = useRoute()
const router = useRouter()
const ctx = useAnalysisRoomContext()
const { analysis, mine, auth, guest, sampleMode, flowList, flowMode, flowNone } = ctx

// 단원·단계·방을 옮겨도 샘플·수준과 열린 서랍·이어 가던 대화는 그대로 (UC-5 AC6, FR-1c AC33 되묻기)
const keep = () => keepRoomQuery(route.query)

const unitId = computed(() => {
  const id = Number(route.params.unitId)
  return Number.isInteger(id) && id > 0 ? id : null
})
const step = computed(() => {
  const n = Number(route.query.step)
  return Number.isInteger(n) && n > 0 ? n : null
})

const views = computed(() =>
  [
    { value: 'units', label: '흐름 따라가기', show: flowMode.value || flowNone.value },
    { value: 'concepts', label: '개념', show: true },
    { value: 'quiz', label: '퀴즈', show: mine.value || sampleMode.value },
  ]
    .filter((v) => v.show)
    .map((v) => ({ value: v.value, label: v.label, attrs: { 'data-tab': v.value } })),
)
const defaultView = computed(() => views.value[0]?.value ?? 'concepts')
const activeView = computed(() =>
  views.value.some((v) => v.value === route.query.tab) ? route.query.tab : defaultView.value,
)
// 한 번 연 보기는 숨겨 두고 다시 부르지 않는다 (UC-5 D4: 풀던 퀴즈·펼친 개념이 그대로, 숨긴 보기의 폴링은 멈춤)
const visited = ref(new Set())
watch(
  activeView,
  (name) => {
    if (!visited.value.has(name)) visited.value = new Set([...visited.value, name])
  },
  { immediate: true },
)
const viewModel = computed({
  get: () => activeView.value,
  set: (name) => {
    const query = { ...route.query }
    if (name === defaultView.value) delete query.tab
    else query.tab = name
    router.push({ query })
  },
})

function openUnit(unit) {
  router.push(roomLink(analysis.value.id, 'LEARN', { ...keep(), unitId: unit.id }))
}
function navigateUnit({ stage, step: s, replace = false }) {
  const to = roomLink(analysis.value.id, 'LEARN', {
    ...keep(),
    unitId: unitId.value,
    stage: stage || undefined,
    step: s ?? undefined,
  })
  if (replace) router.replace(to)
  else router.push(to)
}
function backToUnits() {
  router.push(roomLink(analysis.value.id, 'LEARN', keep()))
}
function openTool(tab) {
  const room = ['concepts', 'quiz'].includes(tab) ? 'LEARN' : 'MAP'
  router.push(roomLink(analysis.value.id, room, { ...keep(), tab }))
}
function selectFile(fileId, lines = null) {
  router.push(roomLink(analysis.value.id, 'MAP', { ...keep(), tab: 'files', file: fileId, lines }))
}
function onQuizSubmitted({ partial } = {}) {
  if (!partial) ctx.reloadJourney()
}
function onConceptLinksChanged() {
  loadJobFocus()
}
const { load: loadJobFocus, conceptIds: jobConceptIds } = ctx.jobFocus
</script>

<template>
  <div class="flex min-w-0 flex-1 flex-col gap-4" data-section="learn-room">
    <FlowListFailed v-if="unitId == null && ctx.flowListError.value" @retry="ctx.reloadFlows" />
    <FlowUnitView
      v-if="unitId != null"
      :analysis-id="analysis.id"
      :unit-id="unitId"
      :stage="typeof route.query.stage === 'string' ? route.query.stage : null"
      :step="step"
      :logged-in="auth.isLoggedIn"
      :project-id="mine ? (analysis.project?.id ?? null) : null"
      @navigate="navigateUnit"
      @back="backToUnits"
      @changed="ctx.onFlowChanged"
      @select-file="selectFile"
    />
    <p v-else-if="ctx.flowListLoading.value" class="m-0 text-text-muted" data-state="flow-loading">
      결과를 불러오는 중…
    </p>
    <BaseTabs
      v-else
      v-model="viewModel"
      :items="views"
      keep-mounted
      label="배우기 보기"
      data-tabs="learn"
      bar
    >
      <template #units>
        <TabActiveScope v-if="visited.has('units')" :active="activeView === 'units'" class="pt-2">
          <FlowSummaryLine
            v-if="flowMode && flowList"
            class="text-center"
            :summary="flowList.summary"
            :mine="mine"
          />
          <!-- data-coach: FR-1b AC22 이 방을 처음 열 때 한 번 뜨는 말풍선 자리 -->
          <p
            class="m-0 mt-2 mb-4 flex flex-wrap items-center justify-center gap-2 text-xs text-text-muted"
            data-coach="learn-room"
          >
            파일·줄 <FactBadge kind="code" /> 단계 설명 글
            <FactBadge kind="ai" />
          </p>
          <FlowUnitHome
            v-if="flowMode"
            :analysis="analysis"
            :list="flowList"
            :mine="mine"
            :full-run="ctx.flowFullRun.value"
            @open="openUnit"
            @tool="openTool"
          />
          <div v-else class="flex flex-wrap items-center gap-3" data-section="flow-none">
            <p class="m-0 text-sm text-text-muted" data-message="flow-none">
              이 저장소에서는 요청 흐름을 찾지 못했어요.
            </p>
            <BaseButton
              v-if="mine"
              variant="secondary"
              size="sm"
              data-action="make-flows"
              :loading="ctx.flowStarting.value"
              loading-label="요청하는 중…"
              @click="ctx.makeFlows"
            >
              흐름 만들기
            </BaseButton>
            <p v-if="ctx.flowStartError.value" class="m-0 text-sm text-danger" role="alert">
              {{ ctx.flowStartError.value }}
            </p>
          </div>
        </TabActiveScope>
      </template>
      <template #concepts>
        <TabActiveScope
          v-if="visited.has('concepts')"
          :active="activeView === 'concepts'"
          class="pt-4"
          data-panel="concepts"
        >
          <AnalysisConceptRerun
            v-if="mine"
            class="mb-4"
            :analysis-id="analysis.id"
            :concept-status="analysis.conceptStatus ?? null"
            :reruns-left="analysis.conceptRerunsLeft ?? 0"
            :failed-file-count="ctx.failedFileCount.value"
            @updated="ctx.onUpdated"
            @open-files="openTool('files')"
          />
          <AnalysisConceptsTab
            :key="analysis.conceptStatus ?? 'none'"
            :analysis-id="analysis.id"
            :job-concept-ids="jobConceptIds"
            :owner="mine"
            :can-add-review="auth.isLoggedIn"
            @links-changed="onConceptLinksChanged"
            @select-file="selectFile"
          />
        </TabActiveScope>
      </template>
      <template #quiz>
        <TabActiveScope
          v-if="visited.has('quiz')"
          :active="activeView === 'quiz'"
          class="pt-4"
          data-panel="quiz"
        >
          <SampleQuiz v-if="sampleMode" :analysis-id="analysis.id" :guest="guest" />
          <template v-else-if="mine">
            <AnalysisQuizTab
              :analysis-id="analysis.id"
              :quiz-status="analysis.quizStatus ?? null"
              :regenerations-left="analysis.quizRegenerationsLeft ?? 0"
              :fail-reason="analysis.quizFailReason ?? null"
              @updated="ctx.onUpdated"
              @submitted="onQuizSubmitted"
            />
            <PracticeTasks class="mt-8" :analysis-id="analysis.id" @select-file="selectFile" />
          </template>
        </TabActiveScope>
      </template>
    </BaseTabs>
  </div>
</template>
