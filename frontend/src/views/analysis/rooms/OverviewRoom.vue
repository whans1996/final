<script setup>
// FR-1a 한눈에 방 (/analyses/:id, AC1·AC8·AC9). 프로젝트 신분증(한 문장·스택·API 수)과 대표 흐름 3~5개(흐름 단원 목록 앞 5개).
// 흐름을 누르면 배우기 방 단원(/learn/:unitId)으로 간다. 코드에서 뽑은 값(스택·API 수·흐름 경로)은 "코드에서 확인",
// AI 요약은 "AI 설명" 표시 (AC9). 대기 화면에서 고른 예측("API가 몇 개일까?")이 있으면 정답과 비교한다 (AC8).
// 자세한 개요(요약·층 역할·읽는 순서·API 목록, F-06 AC13)는 "프로젝트 자세히"로 아래에 둔다 (AX-1 AC41 ProjectGlance).
import { computed, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { useAnalysisRoomContext } from '@/composables/useAnalysisRoom'
import { comparePrediction } from '@/utils/analysisPrediction'
import { keepRoomQuery, roomLink } from '@/utils/codeLink'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { flowTitle } from '@/components/analysis/flow/flowStages'
import ProjectGlance from '@/components/analysis/ProjectGlance.vue'
import AnalysisOverviewTab from '@/components/analysis/AnalysisOverviewTab.vue'
import FactBadge from '@/components/analysis/room/FactBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'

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
  return overview.value?.techStack ?? []
})
const stackKind = computed(() => (analysis.value.stackSummary ? 'code' : 'ai'))
const apiCount = computed(() => overview.value?.apis?.length ?? 0)
const prediction = computed(() => comparePrediction(analysis.value.id, apiCount.value))
const topFlows = computed(() => flowUnits.value.slice(0, 5))
// 대표 흐름·지도로 가도 샘플·수준과 열린 서랍·대화는 그대로 (UC-5 AC6, 예전 flowQuery)
const keep = computed(() => keepRoomQuery(route.query))
const glanceOpen = ref(false)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-5" data-section="overview-room">
    <section
      class="flex flex-col gap-3 rounded-md border border-border bg-surface p-5 shadow-1"
      aria-labelledby="project-id-title"
      data-section="project-id"
    >
      <h2 id="project-id-title" class="m-0 text-lg">이 프로젝트는</h2>
      <p
        v-if="oneLine"
        class="m-0 text-base wrap-anywhere"
        :class="{ 'opacity-60': levelDimmed }"
        data-field="one-line"
      >
        {{ oneLine }} <FactBadge kind="ai" />
      </p>
      <dl class="m-0 grid gap-2 text-sm sm:grid-cols-[6rem_minmax(0,1fr)]">
        <dt class="font-semibold">스택</dt>
        <dd class="m-0 flex flex-wrap items-center gap-2" data-field="stack">
          <span>{{ stack.length ? stack.join(' · ') : '찾지 못했어요' }}</span>
          <FactBadge v-if="stack.length" :kind="stackKind" />
        </dd>
        <dt class="font-semibold">API</dt>
        <dd class="m-0 flex flex-wrap items-center gap-2" data-field="api-count">
          <span class="font-num">{{ apiCount }}개</span>
          <FactBadge kind="code" />
          <span v-if="prediction" class="text-text-muted" data-message="prediction">
            · 내 예측 {{ prediction.label }}
            {{ prediction.correct ? '→ 맞혔어요' : `→ 실제는 ${prediction.actualGuess}` }}
          </span>
        </dd>
      </dl>
    </section>

    <section class="flex flex-col gap-2" aria-labelledby="top-flows-title" data-section="top-flows">
      <h2 id="top-flows-title" class="m-0 flex flex-wrap items-center gap-2 text-lg">
        설명할 대표 흐름
      </h2>
      <p class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted">
        요청이 들어와 응답이 나갈 때까지의 길이에요. 하나를 골라 배우기 방에서 따라가요.
        단계(파일·줄)는 코드에서 찾았어요 <FactBadge kind="code" /> 제목·설명 글은
        <FactBadge kind="ai" />
      </p>
      <p v-if="flowListLoading" class="m-0 text-text-muted" data-state="flow-loading">
        흐름을 불러오는 중…
      </p>
      <p v-else-if="flowPicking" class="m-0 font-semibold" role="status" data-state="flow-picking">
        핵심 흐름을 고르는 중이에요
      </p>
      <ol
        v-else-if="topFlows.length"
        class="m-0 flex list-none flex-col gap-2 p-0"
        data-role="top-flow-list"
      >
        <li v-for="(unit, i) in topFlows" :key="unit.id">
          <RouterLink
            :to="roomLink(analysis.id, 'LEARN', { ...keep, unitId: unit.id })"
            class="flex min-h-11 flex-col gap-0.5 rounded-sm border border-border bg-surface px-4 py-3 no-underline hover:border-ink"
            :data-top-flow="unit.id"
          >
            <span class="font-semibold text-text">
              <span class="font-cute text-xs" aria-hidden="true">{{ i + 1 }}</span>
              {{ flowTitle(unit) }}
            </span>
            <span v-if="unit.oneLine" class="text-sm text-text-muted">{{ unit.oneLine }}</span>
          </RouterLink>
        </li>
      </ol>
      <div v-else class="flex flex-wrap items-center gap-3" data-section="flow-none">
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
    </section>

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
