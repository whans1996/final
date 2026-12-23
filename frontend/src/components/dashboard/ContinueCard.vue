<script setup>
// UX-7 AC1 대시보드 "이어서 하기". 학습 현황 한 응답으로 그린다.
// 아직 풀지 않은 내 분석 퀴즈가 있으면 그 퀴즈, 없으면 학습 경로의 다음 개념 카드 하나를 가리킨다.
// 둘 다 없으면(새 회원·모두 끝냄) 그리지 않는다. "기록 더 보기" 안의 이어서 학습 목록은 그대로 둔다.
// UX-7 AC62: 최근 분석의 학습 길(journey)을 받으면 그 `next`(다음 할 일)를 주 버튼으로 쓴다.
// 학습 길을 못 불러왔으면 위의 퀴즈·개념 카드로 돌아간다.
// UX-18 AC8: 내 길의 한가운데. 제목(지금 할 일) → 큰 길(네 정류장, 캐릭터가 지금 칸에 선다) → 주황 버튼 하나.
// 지난번에 본 칸보다 나아갔으면 그 칸에서 지금 칸까지 캐릭터가 한 번 걸어온다.
// 다음에 볼 줄은 흐름 하나(GET /flow-units/{unitId})의 첫 단계이고, 못 받으면 그 줄만 뺀다.
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchFlowUnit } from '@/api/analyses'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import WayRoad from '@/components/way/WayRoad.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { stageOfNext, stagesDone } from '@/components/analysis/flow/flowStages'
import { fileLinesLabel, roomLink } from '@/utils/codeLink'
import {
  FLOW_STAGE_LABELS,
  JOURNEY_STEPS,
  journeyAction,
  journeyStep,
  withFlow,
} from '@/utils/journeyNext'

const props = defineProps({
  /** LearningSummaryResponse. 불러오기 전이면 null */
  summary: { type: Object, default: null },
  /** 최근 분석의 학습 길 (GET /analyses/{id}/journey). 없거나 실패면 null */
  journey: { type: Object, default: null },
  /** journey의 분석 ID */
  analysisId: { type: Number, default: null },
  /** 그 분석의 프로젝트 ID (면접 질문으로 갈 때) */
  projectId: { type: Number, default: null },
  /** 카드에 보일 분석·프로젝트 이름 */
  title: { type: String, default: '' },
})

/** 흐름 하나의 네 단계 (배우기 방의 순서와 같다) */
const FLOW_STEPS = [
  { key: 'READ', label: '읽기' },
  { key: 'CHECK', label: '확인' },
  { key: 'EXPLAIN', label: '내 말로' },
  { key: 'INTERVIEW', label: '면접' },
]
/** 흐름의 지금 단계 → 큰 제목 */
function flowWhat({ title, stage }) {
  if (!title) return '다음 흐름을 따라가 볼까요?'
  const flow = withFlow(title)
  if (stage === 'CHECK') return `${flow}, 확인할 차례예요`
  if (stage === 'EXPLAIN') return `${flow}, 이제 내 말로`
  if (stage === 'INTERVIEW') return `${flow}, 면접 질문만 남았어요`
  return `${flow}부터 걸어 볼까요?`
}
const JOURNEY_WHAT = {
  read: '코드를 읽을 차례예요',
  organize: '개념을 정리할 차례예요',
  solve: '문제를 풀어 볼 차례예요',
  speak: '내 코드로 말해 볼 차례예요',
  done: '이 프로젝트의 길을 다 걸었어요',
}
const DONE_NOTE = {
  READ: '다 읽었어요',
  CHECK: '다 풀었어요',
  EXPLAIN: '설명했어요',
  INTERVIEW: '답했어요',
}
const STATE_TEXT = { done: '끝냄', now: '지금', todo: '아직' }
function flowSteps(stage) {
  const now = FLOW_STEPS.findIndex((s) => s.key === stage)
  if (now < 0) return []
  // 뒤 단계를 먼저 끝냈을 수 있어(내 말로 → 읽기) 흐름의 진행값을 받으면 그것을 따른다
  const done = progress.value ? stagesDone(progress.value) : null
  return FLOW_STEPS.map((s, i) => ({
    ...s,
    state: i === now ? 'now' : (done ? done[stageOfNext(s.key)] : i < now) ? 'done' : 'todo',
  }))
}
function journeySteps(nowKey) {
  return JOURNEY_STEPS.map((s) => ({
    ...s,
    state: props.journey?.[s.key]?.done ? 'done' : s.key === nowKey ? 'now' : 'todo',
  }))
}

// 다음에 볼 코드 줄: 지금 흐름의 첫 단계
const line = ref(null)
const progress = ref(null)
/** 정류장 아래 한 줄에 쓰는 수 (단계·문제·질문) */
const counts = ref(null)
const lineRequest = useLatestRequest()
watch(
  () => (props.journey?.next?.kind === 'FLOW_UNIT' ? props.journey.next.unitId : null),
  async (unitId) => {
    const req = lineRequest.begin()
    line.value = null
    progress.value = null
    counts.value = null
    if (unitId == null || props.analysisId == null) return
    try {
      const unit = await fetchFlowUnit(props.analysisId, unitId, { signal: req.signal })
      const first = unit?.steps?.find((s) => s.path)
      if (!req.isCurrent()) return
      progress.value = unit?.progress ?? null
      counts.value = {
        READ: unit?.steps?.length ? `${unit.steps.length}단계` : '',
        CHECK: unit?.checks?.questions?.length ? `${unit.checks.questions.length}문제` : '',
        INTERVIEW: unit?.interview?.questions?.length
          ? `질문 ${unit.interview.questions.length}개`
          : '',
      }
      if (!first) return
      line.value = {
        where: fileLinesLabel(first.path, first.startLine, first.endLine),
        path: first.path,
        text: first.symbol || first.sentence || '',
      }
    } catch {
      // 다음에 볼 줄 없이 보인다
    }
  },
  { immediate: true },
)

const item = computed(() => {
  const action = props.journey
    ? journeyAction(props.analysisId, props.journey.next, props.projectId)
    : null
  if (action) {
    const step = journeyStep(props.journey)
    const next = props.journey.next
    // UX-8 AC48: 다음 할 일이 흐름 단원이면 분석 전체 단계(읽기·정리하기…) 대신 지금 흐름 이름을 보인다
    const flow = next?.kind === 'FLOW_UNIT'
    const steps = flow ? flowSteps(next.stage) : journeySteps(step?.key)
    return {
      kind: 'journey',
      title: props.title || '최근 분석',
      what: flow ? flowWhat(next) : (JOURNEY_WHAT[step?.key] ?? '이어서 걸어 볼까요?'),
      steps,
      complete: !flow && step?.key === 'done',
      to: action.to,
      // 흐름 이름은 바로 위 제목에 있어 버튼에는 할 일만 적는다
      action: (flow && next.title && FLOW_STAGE_LABELS[next.stage]) || action.label,
    }
  }
  const s = props.summary
  if (!s) return null
  const quiz = s.continueQuizzes?.[0]
  if (quiz) {
    return {
      kind: 'quiz',
      title: quiz.analysisTitle,
      what: quiz.questionCount ? `퀴즈 ${quiz.questionCount}개가 기다려요` : '퀴즈가 기다려요',
      to: `/analyses/${quiz.analysisId}/quiz`,
      action: '퀴즈 풀기',
    }
  }
  const next = s.nextConcept
  if (next?.concept) {
    return {
      kind: 'concept',
      title: next.analysisTitle,
      what: `다음 개념은 ${next.concept.name}`,
      to: `/concepts/${next.concept.id}`,
      action: '카드 보기',
    }
  }
  return null
})
/** 지금 칸 (다 걸었으면 마지막 칸) */
const nowAt = computed(() => {
  const steps = item.value?.steps ?? []
  const i = steps.findIndex((s) => s.state === 'now')
  return i >= 0 ? i : Math.max(0, steps.length - 1)
})
const stops = computed(() =>
  (item.value?.steps ?? []).map((s) => ({
    key: s.key,
    label: s.label,
    note: s.state === 'done' ? DONE_NOTE[s.key] : counts.value?.[s.key],
    known: s.state === 'done',
    state: STATE_TEXT[s.state],
  })),
)
const flowsLink = computed(() =>
  item.value?.kind === 'journey' && props.analysisId != null
    ? roomLink(props.analysisId, 'LEARN')
    : null,
)

// 지난번에 본 칸: 같은 흐름에서 앞으로 나아갔으면 거기서부터 걸어온다 (이 브라우저에만 남긴다)
const SEEN_KEY = 'vibenote.dashboard.way'
const WALK_DELAY_MS = 900
const from = ref(null)
/** 지난번보다 한 칸 나아간 채로 돌아왔다 */
const moved = ref(false)
let timer = null
const wayKey = computed(() => {
  if (!item.value?.steps?.length || props.analysisId == null) return null
  const next = props.journey?.next
  return `${props.analysisId}:${next?.kind === 'FLOW_UNIT' ? next.unitId : 'all'}`
})
function readSeen() {
  try {
    return JSON.parse(localStorage.getItem(SEEN_KEY))
  } catch {
    return null
  }
}
watch(
  [wayKey, nowAt],
  ([key, at]) => {
    clearTimeout(timer)
    from.value = null
    if (!key) return
    const seen = readSeen()
    moved.value = seen?.key === key && Number.isInteger(seen.at) && seen.at < at
    if (moved.value) {
      from.value = seen.at
      timer = setTimeout(() => (from.value = null), WALK_DELAY_MS)
    }
    try {
      localStorage.setItem(SEEN_KEY, JSON.stringify({ key, at }))
    } catch {
      // 저장소를 못 쓰면 걸어오지 않고 그 자리에 서 있다
    }
  },
  { immediate: true },
)
onBeforeUnmount(() => clearTimeout(timer))
const at = computed(() => from.value ?? nowAt.value)
const left = computed(() => (item.value?.steps ?? []).filter((s) => s.state !== 'done').length)
</script>

<template>
  <div
    v-if="item"
    class="flex min-w-0 flex-col items-start gap-1 sm:items-center"
    data-role="continue-card"
    :data-kind="item.kind"
  >
    <p class="m-0 flex flex-wrap gap-x-2 text-sm text-text-muted sm:justify-center">
      <span>이어서 하기</span>
      <span aria-hidden="true">·</span>
      <span class="min-w-0 wrap-anywhere">{{ item.title }}</span>
      <template v-if="left">
        <span aria-hidden="true">·</span>
        <span data-role="steps-left">남은 단계 {{ left }}개</span>
      </template>
    </p>
    <h2
      class="m-0 line-clamp-3 text-xl font-black wrap-anywhere sm:text-center sm:text-[2rem]"
      data-role="continue-what"
    >
      {{ item.what }}
    </h2>
    <p v-if="moved" class="m-0 mt-1" role="status" data-role="moved">
      <BaseBadge tone="primary">한 칸 더 왔어요</BaseBadge>
    </p>
    <div v-if="stops.length" class="w-full" data-role="continue-steps">
      <WayRoad
        :stops="stops"
        :at="at"
        :complete="item.complete"
        :pose="item.complete ? 'ex' : 'q'"
        :mood="item.complete || moved ? 'happy' : 'idle'"
        goal="설명 완료"
        label="단계"
      />
    </div>
    <div v-else class="self-center pt-8 pb-4">
      <WayBuddy :size="150" pose="tilt" mood="curious" />
    </div>
    <div class="mt-3 flex w-full flex-col items-center gap-1">
      <BaseButton
        :to="item.to"
        class="min-h-15 px-8! text-lg! max-sm:w-full"
        data-action="continue"
        >{{ item.action }}</BaseButton
      >
      <p
        v-if="line"
        class="m-0 mt-2 line-clamp-2 max-w-full text-center text-sm wrap-anywhere text-text-muted"
        data-role="next-line"
        :title="line.path"
      >
        {{ journey?.next?.stage === 'READ' ? '다음에 볼 줄' : '이 흐름이 시작하는 줄' }}{{ ' '
        }}<span class="font-mono text-xs text-text">{{ line.where }}</span
        >{{ ' ' }}<span class="font-mono text-xs">{{ line.text }}</span>
      </p>
      <RouterLink
        v-if="flowsLink"
        :to="flowsLink"
        class="inline-flex min-h-11 items-center text-sm font-bold no-underline hover:underline"
        data-action="other-flows"
        >다른 흐름 고르기</RouterLink
      >
    </div>
  </div>
</template>
