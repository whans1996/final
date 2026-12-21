<script setup>
// UX-7 AC52 학습 길 4단계 막대: 읽기 → 정리하기 → 풀어 보기 → 말해 보기.
// 단계마다 끝남·일부·남음을 모양(StateIcon)과 글자로 보이고, 지금 단계에 aria-current를 단다.
// "지금 할 일" 버튼은 분석 결과 머리 바 한 곳에만 있다 (AX-1 AC43, 이 막대는 진행만 보인다).
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import StateIcon from '@/components/common/StateIcon.vue'
import { JOURNEY_STEPS, journeyStep } from '@/utils/journeyNext'

const props = defineProps({
  /** GET /api/analyses/{id}/journey 응답 */
  journey: { type: Object, required: true },
  /** AC88: 분석이 속한 프로젝트 (주인일 때만). 있으면 말해 보기 단계에 "1분 프로젝트 소개" 링크 */
  projectId: { type: Number, default: null },
  /** 면접 화면이 이 분석을 고르게 넘긴다 */
  analysisId: { type: Number, default: null },
})

function progressText(key, j) {
  if (key === 'read') {
    // 분모는 완료 기준(읽는 순서 중 핵심 파일, 최대 3개)이라 "핵심 파일"로 적는다 (전체 읽는 순서 수와 헷갈리지 않게)
    // 읽는 순서가 없는 분석(목표 0)은 지도 따라 읽기만 남는다 ("핵심 파일 0/0"을 보이지 않는다)
    if (j.read.goal === 0) return j.read.tourDone ? '지도 ✓' : '지도 따라 읽기'
    const files = `핵심 파일 ${Math.min(j.read.readFiles, j.read.goal)}/${j.read.goal}`
    return j.read.tourDone ? `지도 ✓ · ${files}` : `지도 따라 읽기 · ${files}`
  }
  if (key === 'organize') {
    return j.organize.linked === 0
      ? '연결된 개념 없음'
      : `카드 ${j.organize.checked}/${j.organize.goal}`
  }
  if (key === 'solve') {
    if (j.solve.available === false) return '분석 주인만'
    if (j.solve.total === 0) return '퀴즈 없음'
    return j.solve.submitted ? '제출함' : `${j.solve.answered}/${j.solve.total}문항`
  }
  if (!j.speak.available) return '분석 주인만'
  return j.speak.questions === 0 ? '질문 만들기 전' : `답 ${j.speak.answered}/${j.speak.goal}`
}

function started(key, j) {
  if (key === 'read') return j.read.tourDone || j.read.readFiles > 0
  if (key === 'organize') return j.organize.checked > 0
  if (key === 'solve') return j.solve.answered > 0
  return j.speak.answered > 0
}

const current = computed(() => journeyStep(props.journey)?.key ?? null)
const steps = computed(() =>
  JOURNEY_STEPS.map((s) => {
    const part = props.journey[s.key]
    const done = Boolean(part?.done)
    return {
      ...s,
      done,
      state: done ? 'done' : started(s.key, props.journey) ? 'partial' : 'todo',
      text: progressText(s.key, props.journey),
      current: current.value === s.key,
    }
  }),
)
</script>

<template>
  <nav aria-label="학습 길" data-role="journey-bar">
    <ol class="m-0 grid list-none grid-cols-2 gap-2 p-0 sm:grid-cols-4">
      <li
        v-for="(step, i) in steps"
        :key="step.key"
        class="relative flex min-w-0 items-start gap-2 rounded-md border-[1.5px] px-4 py-3"
        :class="
          step.current
            ? 'border-2 border-ink bg-yel text-on-yel shadow-sticker'
            : step.done
              ? 'border-ink bg-mint text-on-yel'
              : 'border-border bg-surface'
        "
        :aria-current="step.current ? 'step' : undefined"
        :data-journey-step="step.key"
        :data-done="step.done ? 'true' : 'false'"
      >
        <StateIcon :state="step.state" class="mt-0.5 size-4 shrink-0" />
        <span class="flex min-w-0 flex-col">
          <span class="text-sm font-semibold">
            {{ i + 1 }}. {{ step.label }}
            <span v-if="step.done" class="sr-only">(끝남)</span>
            <span v-else-if="step.current" class="font-cute text-xs"> 지금 여기</span>
          </span>
          <span
            class="text-xs"
            :class="step.current || step.done ? 'opacity-75' : 'text-text-muted'"
            data-role="journey-progress"
            >{{ step.text }}</span
          >
          <!-- UX-7 AC88: 말해 보기는 1분 소개를 내가 먼저 써 보고 첨삭받는 데서 시작한다 -->
          <RouterLink
            v-if="step.key === 'speak' && projectId != null && journey.speak.available"
            :to="{
              path: `/projects/${projectId}/interview`,
              query:
                analysisId != null
                  ? { tab: 'pitch', analysisId: String(analysisId) }
                  : { tab: 'pitch' },
            }"
            class="text-xs text-current"
            data-action="journey-pitch"
            >1분 프로젝트 소개 →</RouterLink
          >
        </span>
      </li>
    </ol>
  </nav>
</template>
