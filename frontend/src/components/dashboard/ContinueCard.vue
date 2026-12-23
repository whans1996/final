<script setup>
// UX-7 AC1 대시보드 첫 카드 "이어서 하기". 학습 현황 한 응답으로 그린다.
// 아직 풀지 않은 내 분석 퀴즈가 있으면 그 퀴즈, 없으면 학습 경로의 다음 개념 카드 하나를 가리킨다.
// 둘 다 없으면(새 회원·모두 끝냄) 그리지 않는다. "기록 더 보기" 안의 이어서 학습 목록은 그대로 둔다.
// UX-7 AC62: 최근 분석의 학습 길(journey)을 받으면 그 `next`(다음 할 일)를 주 버튼으로 쓴다.
// 학습 길을 못 불러왔으면 위의 퀴즈·개념 카드로 돌아간다.
// UX-17: 대시보드에서 하나뿐인 주황 판. 무엇을(흐름·단계) → 다음에 볼 코드 줄 → 네 단계 막대 → 버튼 하나 순서다.
// 다음에 볼 줄은 흐름 하나(GET /flow-units/{unitId})의 첫 단계이고, 못 받으면 그 칸만 뺀다.
import { computed, ref, watch } from 'vue'
import { ArrowRight, Check } from 'lucide-vue-next'
import { fetchFlowUnit } from '@/api/analyses'
import BaseButton from '@/components/common/BaseButton.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { stageOfNext, stagesDone } from '@/components/analysis/flow/flowStages'
import { fileLinesLabel } from '@/utils/codeLink'
import { JOURNEY_STEPS, journeyAction, journeyStep } from '@/utils/journeyNext'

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
const lineRequest = useLatestRequest()
watch(
  () => (props.journey?.next?.kind === 'FLOW_UNIT' ? props.journey.next.unitId : null),
  async (unitId) => {
    const req = lineRequest.begin()
    line.value = null
    progress.value = null
    if (unitId == null || props.analysisId == null) return
    try {
      const unit = await fetchFlowUnit(props.analysisId, unitId, { signal: req.signal })
      const first = unit?.steps?.find((s) => s.path)
      if (!req.isCurrent()) return
      progress.value = unit?.progress ?? null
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
    const flowWhat =
      next?.kind === 'FLOW_UNIT'
        ? next.title
          ? `지금 흐름: ${next.title}`
          : '다음 흐름을 따라가 볼까요?'
        : null
    return {
      kind: 'journey',
      title: props.title || '최근 분석',
      what:
        flowWhat ?? (step?.key === 'done' ? '네 단계를 다 했어요' : `지금 단계: ${step?.label}`),
      steps: next?.kind === 'FLOW_UNIT' ? flowSteps(next.stage) : journeySteps(step?.key),
      to: action.to,
      action: action.label,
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
      what: `다음 개념: ${next.concept.name}`,
      to: `/concepts/${next.concept.id}`,
      action: '카드 보기',
    }
  }
  return null
})
/** "지금 흐름: 로그인" → 앞말은 작게, 이름은 크게 */
const what = computed(() => {
  const text = item.value?.what ?? ''
  const at = text.indexOf(': ')
  return at < 0
    ? { lead: '', main: text }
    : { lead: text.slice(0, at + 2), main: text.slice(at + 2) }
})
const left = computed(() => (item.value?.steps ?? []).filter((s) => s.state !== 'done').length)
</script>

<template>
  <div
    v-if="item"
    class="flex h-full min-w-0 flex-col gap-4"
    data-role="continue-card"
    :data-kind="item.kind"
  >
    <h2 class="m-0 text-lg">이어서 하기</h2>
    <div class="flex min-w-0 flex-col gap-1">
      <p class="m-0 font-black wrap-anywhere" data-role="continue-what">
        <span v-if="what.lead" class="text-sm font-semibold">{{ what.lead }}</span><strong
          class="line-clamp-2 text-2xl"
          >{{ what.main }}</strong
        >
      </p>
      <p class="m-0 flex flex-wrap gap-x-3 text-sm">
        <span class="min-w-0 wrap-anywhere">{{ item.title }}</span>
        <strong v-if="left" data-role="steps-left">남은 단계 {{ left }}개</strong>
      </p>
    </div>
    <p
      v-if="line"
      class="m-0 flex min-w-0 flex-col gap-1 rounded-sm bg-night px-5 py-4 font-mono text-sm text-night-text"
      data-role="next-line"
      :title="line.path"
    >
      <span class="text-xs wrap-anywhere text-night-muted"
        ><span class="font-sans">{{
          journey?.next?.stage === 'READ' ? '다음에 볼 줄' : '이 흐름이 시작하는 줄'
        }}</span>
        · {{ line.where }}</span
      >
      <span class="line-clamp-2 wrap-anywhere">{{ line.text }}</span>
    </p>
    <ol
      v-if="item.steps?.length"
      class="m-0 grid list-none grid-cols-4 gap-2 p-0 text-sm"
      aria-label="단계"
      data-role="continue-steps"
    >
      <li
        v-for="s in item.steps"
        :key="s.key"
        class="border-t-8 pt-1.5"
        :class="[
          s.state === 'done' ? 'border-night' : 'border-night/25',
          s.state === 'now' ? 'font-black underline decoration-4 underline-offset-6' : '',
        ]"
        :data-state="s.state"
        :aria-current="s.state === 'now' ? 'step' : undefined"
      >
        <Check
          v-if="s.state === 'done'"
          class="me-0.5 inline size-4 align-[-0.15em]"
          aria-hidden="true"
        />{{ s.label }}<span class="sr-only"> ({{ STATE_TEXT[s.state] }})</span>
      </li>
    </ol>
    <div class="mt-auto pt-1">
      <BaseButton
        :to="item.to"
        class="min-h-16 bg-night! px-8! text-night-text! hover:bg-night-2! focus-visible:outline-night! max-sm:w-full"
        data-action="continue"
        >{{ item.action }}<ArrowRight class="size-5 shrink-0" aria-hidden="true"
      /></BaseButton>
    </div>
  </div>
</template>
