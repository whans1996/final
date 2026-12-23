<script setup>
// FR-1a 한눈에 방 (/analyses/:id, AC1·AC8·AC9). 프로젝트 신분증(한 문장·스택·API 수)과 대표 흐름 3~5개(흐름 단원 목록 앞 5개).
// 흐름을 누르면 배우기 방 단원(/learn/:unitId)으로 간다. 코드에서 뽑은 값(스택·API 수·흐름 경로)은 "코드에서 확인",
// AI 요약은 "AI 설명" 표시 (AC9). 대기 화면에서 고른 예측("API가 몇 개일까?")이 있으면 정답과 비교한다 (AC8).
// 자세한 개요(요약·층 역할·읽는 순서·API 목록, F-06 AC13)는 "프로젝트 자세히"로 아래에 둔다 (AX-1 AC41 ProjectGlance).
import { computed, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ChevronRight } from 'lucide-vue-next'
import { useAnalysisRoomContext } from '@/composables/useAnalysisRoom'
import { uniqueTech } from '@/utils/techStack'
import { comparePrediction } from '@/utils/analysisPrediction'
import { keepRoomQuery, roomLink } from '@/utils/codeLink'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { continueLabel, flowTitle } from '@/components/analysis/flow/flowStages'
import ProjectGlance from '@/components/analysis/ProjectGlance.vue'
import FlowListFailed from '@/components/analysis/flow/FlowListFailed.vue'
import AnalysisOverviewTab from '@/components/analysis/AnalysisOverviewTab.vue'
import FactBadge from '@/components/analysis/room/FactBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import WaySign from '@/components/way/WaySign.vue'

const route = useRoute()
const ctx = useAnalysisRoomContext()
const { analysis, mine, flowUnits, flowPicking, flowListLoading, flowNone, sampleMode } = ctx

const overview = computed(() => analysis.value.overview ?? null)
// 고른 설명 수준의 개요가 있으면 그 요약 (아래 "프로젝트 한눈에"의 AnalysisOverviewTab과 같은 규칙)
const levelStore = useAnalysisExplanationsStore()
const levelView = computed(() => levelStore.overviewView(analysis.value.id))
const levelDimmed = computed(() => levelView.value.state === 'pending')
// 한 문장: 요약의 첫 문장
const oneLine = computed(() => {
  const leveled = levelView.value.state === 'level' ? levelView.value.item : null
  const summary = leveled?.summary?.text ?? overview.value?.summary ?? ''
  const first = summary.split(/(?<=[.!?。])\s+|\n/)[0] ?? ''
  return first.trim()
})
// AC9: 설정 파일에서 찾은 스택(stackSummary)은 코드 사실. overview.techStack은 찾은 것과 AI가 덧붙인 것을 합친 값이라 AI 표시
const stack = computed(() => {
  if (analysis.value.stackSummary) return [analysis.value.stackSummary]
  return uniqueTech(overview.value?.techStack)
})
const stackKind = computed(() => (analysis.value.stackSummary ? 'code' : 'ai'))
const apiCount = computed(() => overview.value?.apis?.length ?? 0)
const prediction = computed(() => comparePrediction(analysis.value.id, apiCount.value))
const topFlows = computed(() => flowUnits.value.slice(0, 5))
// 대표 흐름·지도로 가도 샘플·수준과 열린 서랍·대화는 그대로 (UC-5 AC6, 예전 flowQuery)
const keep = computed(() => keepRoomQuery(route.query))
const glanceOpen = ref(false)
// UX-18 시안 glance: 표지판 ! = 설명할 수 있는 흐름, ? = 아직. 지금 이어 갈 흐름 옆에만 주황 버튼
const nowUnit = computed(() =>
  mine.value
    ? (flowUnits.value.find((u) => u.nextStage !== 'DONE' && u.status !== 'PENDING') ?? null)
    : null,
)
function flowState(unit) {
  if (unit.id === nowUnit.value?.id) return 'now'
  return mine.value && unit.progress?.explained ? 'done' : 'todo'
}
function stateText(unit) {
  if (mine.value && unit.progress?.explained) return '설명할 수 있어요'
  return unit.oneLine ?? ''
}
const LINK =
  'inline-flex min-h-11 items-center rounded-sm text-sm font-bold text-primary no-underline hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary'
const unitTo = (unit) => roomLink(analysis.value.id, 'LEARN', { ...keep.value, unitId: unit.id })
const chips = computed(() =>
  // stackSummary는 "Spring Boot·JWT 백엔드와 Vue 프런트, DB MySQL" 한 문장이라 이름만 남긴다
  stack.value
    .flatMap((s) =>
      String(s)
        .replace(/\s*백엔드와\s*/g, '·')
        .replace(/\s*(백엔드|프런트)(?=\s*(,|·|$))/g, '')
        .replace(/(^|[,·]\s*)DB\s+/g, '$1')
        .split(/\s*[·,]\s*/),
    )
    .filter(Boolean),
)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-6" data-section="overview-room">
    <section
      class="flex flex-col items-start gap-3"
      aria-labelledby="project-id-title"
      data-section="project-id"
    >
      <h2
        id="project-id-title"
        class="m-0 max-w-[26em] text-[1.6rem] leading-tight font-black tracking-tight break-keep wrap-anywhere sm:text-[clamp(1.75rem,2.3vw,2.5rem)]"
        :class="{ 'opacity-60': levelDimmed }"
        data-field="one-line"
      >
        {{ oneLine || '이 프로젝트는' }}
      </h2>
      <FactBadge v-if="oneLine" kind="ai" />
    </section>

    <div
      class="grid min-w-0 items-start gap-x-14 gap-y-8 lg:grid-cols-[minmax(0,1.3fr)_minmax(0,1fr)]"
    >
      <section
        class="flex min-w-0 flex-col"
        aria-labelledby="top-flows-title"
        data-section="top-flows"
      >
        <h2 id="top-flows-title" class="m-0 text-lg">
          {{ topFlows.length ? `걸어 볼 길 ${topFlows.length}개` : '걸어 볼 길' }}
        </h2>
        <p v-if="flowListLoading" class="m-0 py-6 text-text-muted" data-state="flow-loading">
          흐름을 불러오는 중…
        </p>
        <p
          v-else-if="flowPicking"
          class="m-0 py-6 font-semibold"
          role="status"
          data-state="flow-picking"
        >
          핵심 흐름을 고르는 중이에요
        </p>
        <ol
          v-else-if="topFlows.length"
          class="m-0 mt-2 flex list-none flex-col p-0"
          data-role="top-flow-list"
        >
          <li
            v-for="unit in topFlows"
            :key="unit.id"
            class="flex min-w-0 items-center gap-3 border-t-2 border-border first:border-t-0"
          >
            <RouterLink
              :to="unitTo(unit)"
              class="group flex min-h-19 min-w-0 flex-1 items-center gap-4 rounded-sm py-3 text-text no-underline focus-visible:outline-2 focus-visible:outline-primary"
              :data-top-flow="unit.id"
              :data-state="flowState(unit)"
            >
              <WaySign :known="mine && unit.progress?.explained === true" :size="38" />
              <span class="flex min-w-0 flex-1 flex-col">
                <strong
                  class="text-base leading-snug wrap-anywhere underline-offset-4 group-hover:underline"
                  >{{ flowTitle(unit) }}</strong
                >
                <span v-if="stateText(unit)" class="line-clamp-2 text-xs text-text-muted">{{
                  stateText(unit)
                }}</span>
              </span>
              <ChevronRight
                v-if="unit.id !== nowUnit?.id"
                class="size-5 shrink-0"
                aria-hidden="true"
              />
            </RouterLink>
            <BaseButton
              v-if="unit.id === nowUnit?.id"
              class="shrink-0"
              :to="unitTo(unit)"
              :aria-label="`${flowTitle(unit)} ${continueLabel(unit)}`"
              data-action="overview-continue"
              >{{ continueLabel(unit).split(' · ')[0] }}</BaseButton
            >
          </li>
        </ol>
        <FlowListFailed v-else-if="ctx.flowListError.value" class="py-4" @retry="ctx.reloadFlows" />
        <div v-else class="flex flex-wrap items-center gap-3 py-4" data-section="flow-none">
          <p class="m-0 text-sm text-text-muted" data-message="flow-none">
            {{
              sampleMode
                ? '샘플에서는 코드 지도로 둘러봐요.'
                : flowNone
                  ? '아직 보여 줄 흐름이 없어요. 컨트롤러에서 다른 파일로 이어지는 요청을 찾지 못했거나, 흐름 만들기가 끝나지 않았을 때 그래요.'
                  : '흐름을 아직 보여 줄 수 없어요.'
            }}
          </p>
          <!-- AS-1 AC2: 다시 만들어도 안 나올 수 있으니 파일을 직접 골라 단원을 만드는 길(FR-1d)을 함께 알린다 -->
          <template v-if="mine && flowNone">
            <p class="m-0 w-full text-sm text-text-muted" data-message="flow-pick">
              궁금한 파일을 1~5개 직접 골라도 배우기 단원을 만들 수 있어요.
            </p>
            <BaseButton
              size="sm"
              :to="roomLink(analysis.id, 'MAP', { ...keep, tab: 'files' })"
              data-action="pick-files"
              data-testid="pick-files"
            >
              직접 고르기
            </BaseButton>
          </template>
          <BaseButton
            variant="secondary"
            size="sm"
            :to="roomLink(analysis.id, 'MAP', keep)"
            data-action="overview-to-map"
          >
            코드 지도 보기
          </BaseButton>
          <BaseButton
            v-if="mine && flowNone"
            variant="secondary"
            size="sm"
            data-action="make-flows"
            :loading="ctx.flowStarting.value"
            loading-label="요청하는 중…"
            @click="ctx.makeFlows"
          >
            흐름 만들기
          </BaseButton>
          <p
            v-if="mine && flowNone && ctx.flowStartError.value"
            class="m-0 w-full text-sm text-danger"
            role="alert"
            data-error="make-flows"
          >
            {{ ctx.flowStartError.value }}
          </p>
        </div>
        <p v-if="topFlows.length" class="m-0 mt-3 flex flex-wrap gap-x-6">
          <RouterLink
            v-if="mine"
            :to="roomLink(analysis.id, 'MAP', { ...keep, tab: 'files' })"
            :class="LINK"
            data-action="overview-custom"
            >직접 길 만들기</RouterLink
          >
          <RouterLink
            :to="roomLink(analysis.id, 'MAP', keep)"
            :class="LINK"
            data-action="overview-map"
            >지도에서 보기</RouterLink
          >
        </p>
      </section>

      <div class="flex min-w-0 flex-col gap-5">
        <!-- 코드에서 센 값 (AC9) -->
        <dl class="m-0 grid grid-cols-3 gap-2 rounded-md bg-surface-2 px-4 py-5 text-center">
          <div class="flex flex-col-reverse">
            <dt class="text-xs text-text-muted">파일</dt>
            <dd class="m-0 font-num text-xl leading-tight font-black">
              {{ analysis.indexedFileCount ?? analysis.fileCount }}개
            </dd>
          </div>
          <div data-field="api-count" class="flex flex-col-reverse">
            <dt class="text-xs text-text-muted">API</dt>
            <dd class="m-0 font-num text-xl leading-tight font-black">{{ apiCount }}개</dd>
          </div>
          <div class="flex flex-col-reverse">
            <dt class="text-xs text-text-muted">설명한 파일</dt>
            <dd class="m-0 font-num text-xl leading-tight font-black">
              {{ analysis.explainedFileCount }}개
            </dd>
          </div>
          <div class="col-span-3 mt-2 flex justify-center"><FactBadge kind="code" /></div>
        </dl>
        <div class="flex flex-wrap items-center gap-2" data-field="stack">
          <template v-if="chips.length">
            <span
              v-for="chip in chips"
              :key="chip"
              class="rounded-[0.6rem] bg-surface-2 px-2.5 py-1 text-sm font-semibold wrap-anywhere"
              >{{ chip }}</span
            >
            <FactBadge :kind="stackKind" />
          </template>
          <span v-else class="text-sm text-text-muted">기술 스택을 찾지 못했어요</span>
        </div>
        <p
          v-if="prediction"
          class="m-0 rounded-md bg-primary-soft px-5 py-4 font-bold"
          data-message="prediction"
        >
          내 예측 {{ prediction.label }}
          {{ prediction.correct ? '→ 맞혔어요' : `→ 실제는 ${prediction.actualGuess}` }}
        </p>
      </div>
    </div>

    <ProjectGlance v-model:open="glanceOpen">
      <AnalysisOverviewTab
        :overview="overview"
        :analysis-id="analysis.id"
        :stack-summary="analysis.stackSummary ?? null"
        :stack-depths="analysis.stackDepths ?? []"
        :deploy-configs="analysis.deployConfigs ?? []"
        :unsupported-files="analysis.unsupportedFiles ?? null"
        :mine="mine"
      />
    </ProjectGlance>
  </div>
</template>
