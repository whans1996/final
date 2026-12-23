<script setup>
// 답 하나의 AI 피드백 (I-1b AC13): 등급 배지 · 핵심 포인트마다 짚음 ✓ / 빠짐 ✗ · 개념 오류(내 답 인용 → 바로잡기 + 카드)
// · 보완 방향 · 복습 줄(L-1c 퀴즈 결과와 같은 문구).
// WP-9 AC41(K4·P10): `summaryFirst`면 먼저 등급·힌트와 "다시 답해 보기"·"피드백 전체 보기"만 보이고, 전체 보기를 누르면 나머지를 펼친다.
// 꼬리 질문(`followUp`)이 있고 `canFollowUp`이면 "꼬리 질문에 답하기". 맨 아래 "AI 피드백은 틀릴 수 있어요"(P5).
// NU-1g AC-T2 빨간 펜 채점 (시안 Q-Career-Team "면접 질문"): 등급 밑줄 → 빠진 점 ／에 동그라미 → 틀린 말(quote) 긋기를
// 0.3초 간격으로 한 번 그린다. 짚은 점은 ○(text-ok). 표시는 늘 ○·／ 글자와 aria-label을 함께 둔다(색만으로 구분하지 않음).
// "채점 다시 보기"(data-action=replay-grading)가 처음부터 다시 그리고, 동작 줄이기면 다 그린 끝 상태로 바로 보인다.
// 채점은 피드백이 화면에 들어올 때 시작하고(useInView), summaryFirst로 접혀 있던 피드백은 펼칠 때 다시 그린다.
// 긴 인용은 여러 줄이라 RedPen 한 획이 첫 줄만 그으므로 글자 취소선(빨간 펜 색)으로 긋는다.
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import RedPen from '@/components/motion/RedPen.vue'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { gradeLabel } from '@/utils/interviewFormat'
import { ELEMENTS } from '@/components/interview/interviewFlow'
import { reviewLabel } from '@/utils/quizFormat'

const props = defineProps({
  /** InterviewFeedback (DONE 답의 feedback) */
  feedback: { type: Object, required: true },
  /** 질문의 핵심 포인트 (번호는 1부터) */
  keyPoints: { type: Array, required: true },
  /** 처음에는 등급·힌트만 보이고 전체 보기를 눌러야 펼친다 (최신 답) */
  summaryFirst: { type: Boolean, default: false },
  /** 꼬리 질문에 답할 수 있는 답인가 (꼬리 답의 꼬리는 받지 않는다) */
  canFollowUp: { type: Boolean, default: false },
})

const emit = defineEmits(['answer-again', 'follow-up'])

const expanded = ref(!props.summaryFirst)

// 등급 글자는 잘했으면 초록(ok), 아니면 빨간 펜. 밑줄도 같은 색이다
const GRADE_CLASSES = { GOOD: 'text-ok', PARTIAL: 'text-pen', WEAK: 'text-pen' }

const points = computed(() => {
  const covered = new Set(props.feedback.coveredPoints)
  return props.keyPoints.map((text, index) => ({ text, covered: covered.has(index + 1) }))
})
const coveredCount = computed(() => points.value.filter((p) => p.covered).length)

// 획 순서: 0 등급 밑줄, 1.. 빠진 점, 그 뒤 틀린 말 긋기. drawn이 n보다 크면 n번째 획이 그려진다
const missOrder = computed(() => {
  const order = new Map()
  points.value.forEach((p, index) => {
    if (!p.covered) order.set(index, order.size + 1)
  })
  return order
})
const quoteStart = computed(() => missOrder.value.size + 1)
const totalMarks = computed(
  () => quoteStart.value + props.feedback.conceptErrors.filter((e) => e.quote).length,
)

const STEP_MS = 300
const reduced = useReducedMotion()
const drawn = ref(0)
const round = ref(0)
let timer = null

function stopTimer() {
  clearTimeout(timer)
  timer = null
}
function tick() {
  drawn.value += 1
  if (drawn.value < totalMarks.value) timer = setTimeout(tick, STEP_MS)
  else timer = null
}
function startGrading() {
  stopTimer()
  if (reduced.value) {
    drawn.value = totalMarks.value
    return
  }
  drawn.value = 0
  round.value += 1
  timer = setTimeout(tick, 60)
}
const isDrawn = (step) => drawn.value > step
const quoteStep = (errorIndex) =>
  quoteStart.value + props.feedback.conceptErrors.slice(0, errorIndex).filter((e) => e.quote).length
// RedPen strike는 한 줄 획이라 짧은 인용에만 쓴다 (frontend/CLAUDE.md "짧은 글에만 감싼다")
const LONG_QUOTE = 24
const isLongQuote = (quote) => quote.length > LONG_QUOTE

const root = ref(null)
const { inView } = useInView(root, { threshold: 0.1 })
let started = false
watch(
  inView,
  (value) => {
    if (!value || started) return
    started = true
    startGrading()
  },
  { immediate: true },
)
watch(expanded, (value) => {
  if (value && started) startGrading()
})
onBeforeUnmount(stopTimer)
</script>

<template>
  <div ref="root" class="flex flex-col gap-6" data-feedback>
    <div class="flex flex-wrap items-center justify-between gap-x-3 gap-y-1">
      <p class="m-0 flex flex-wrap items-baseline gap-x-3 gap-y-1">
        <RedPen
          :key="`grade-${round}`"
          variant="underline"
          :play="isDrawn(0)"
          :tone="feedback.grade === 'GOOD' ? 'ok' : 'pen'"
        >
          <span
            class="text-xl font-black tracking-tight"
            :class="GRADE_CLASSES[feedback.grade]"
            :data-grade="feedback.grade"
            >{{ gradeLabel(feedback.grade) }}</span
          >
        </RedPen>
        <span v-if="points.length" class="text-base text-text-muted" data-role="point-count"
          >짚은 것 {{ coveredCount }} · 빠진 것 {{ points.length - coveredCount }}</span
        >
      </p>
      <button
        v-if="!reduced"
        type="button"
        class="inline-flex min-h-11 cursor-pointer items-center rounded-sm border-0 bg-transparent px-3 text-sm font-semibold text-text-muted transition-colors hover:bg-text/5 hover:text-text focus-visible:outline-2 focus-visible:outline-primary"
        data-action="replay-grading"
        @click="startGrading"
      >
        채점 다시 보기
      </button>
    </div>

    <!-- UX-18: 내 말과 내 코드를 견준 결과(AnswerMatch)를 등급 바로 아래에 둔다 -->
    <slot name="match" />

    <div
      v-if="summaryFirst && feedback.hint"
      class="flex flex-col gap-1 rounded-sm bg-way-soft p-4"
      data-section="hint"
    >
      <span class="text-base font-bold">힌트</span>
      <p class="m-0 text-[17px] leading-relaxed wrap-anywhere">{{ feedback.hint }}</p>
    </div>

    <div
      v-if="summaryFirst"
      class="flex flex-wrap items-center gap-3"
      data-section="feedback-actions"
    >
      <BaseButton
        :variant="canFollowUp && feedback.followUp ? 'secondary' : 'primary'"
        data-action="answer-again"
        @click="emit('answer-again')"
      >
        다시 답해 보기
      </BaseButton>
      <BaseButton
        v-if="canFollowUp && feedback.followUp"
        data-action="follow-up"
        @click="emit('follow-up', feedback.followUp)"
      >
        꼬리 질문에 답하기
      </BaseButton>
      <BaseButton
        variant="ghost"
        :aria-expanded="expanded ? 'true' : 'false'"
        data-action="toggle-feedback"
        @click="expanded = !expanded"
      >
        {{ expanded ? '피드백 접기' : '피드백 전체 보기' }}
      </BaseButton>
    </div>

    <template v-if="expanded">
      <!-- 이슈 460: 포인트가 없는 꼬리 질문의 답은 개념 오류로만 등급을 매긴다 -->
      <p v-if="!points.length" class="text-sm text-text-muted" data-message="no-points">
        이 꼬리 질문에는 핵심 포인트가 없어 바로잡을 부분으로만 평가했어요.
      </p>
      <ul v-else class="m-0 flex list-none flex-col gap-2 p-0" data-section="points">
        <li
          v-for="(point, index) in points"
          :key="index"
          class="flex gap-2"
          :data-point="index + 1"
          :data-covered="point.covered ? 'true' : 'false'"
        >
          <span
            class="inline-grid w-7 shrink-0 place-items-center font-mono font-bold"
            :class="point.covered ? 'text-ok' : 'text-pen'"
            :aria-label="point.covered ? '짚음' : '빠짐'"
            data-role="point-mark"
            ><template v-if="point.covered">○</template
            ><RedPen
              v-else
              :key="`miss-${round}-${index}`"
              variant="circle"
              :play="isDrawn(missOrder.get(index))"
              >／</RedPen
            ></span
          >
          <span class="min-w-0 wrap-anywhere" :class="point.covered ? '' : 'text-text-muted'">{{
            point.text
          }}</span>
        </li>
      </ul>

      <div v-if="feedback.conceptErrors.length" class="flex flex-col gap-2" data-section="errors">
        <h5 class="text-base font-bold">바로잡을 부분</h5>
        <div
          v-for="(error, index) in feedback.conceptErrors"
          :key="index"
          class="flex flex-col gap-1 rounded-sm bg-danger-soft px-5 py-4"
          data-concept-error
        >
          <!-- 이슈 460: 인용은 내 답 원문에 있을 때만 온다 (없으면 바로잡기만) -->
          <p v-if="error.quote" class="wrap-anywhere text-sm" data-quote>
            <span class="text-text-muted">내 답:</span>{{ ' '
            }}<span
              v-if="isLongQuote(error.quote)"
              class="decoration-pen decoration-2"
              :class="isDrawn(quoteStep(index)) ? 'line-through' : ''"
              data-role="quote-strike"
              >‘{{ error.quote }}’</span
            ><RedPen
              v-else
              :key="`quote-${round}-${index}`"
              variant="strike"
              :play="isDrawn(quoteStep(index))"
              >‘{{ error.quote }}’</RedPen
            >
          </p>
          <p class="m-0 text-[15px] wrap-anywhere">→ {{ error.correction }}</p>
          <RouterLink
            v-if="error.concept"
            :to="{ name: 'concept-detail', params: { id: error.concept.id } }"
            class="inline-flex min-h-11 items-center self-start rounded-sm bg-surface px-4 text-sm font-semibold text-primary no-underline transition-colors hover:bg-primary hover:text-on-solid focus-visible:outline-2 focus-visible:outline-primary"
            :data-concept="error.concept.id"
          >
            {{ error.concept.name }}
          </RouterLink>
        </div>
      </div>

      <!-- AU-1 AC44: 답에 들어갈 3요소 (옛 피드백은 elements가 없어 감춘다). 표시는 ○·／ 글자와 "들어감·빠짐"을 함께 -->
      <div v-if="feedback.elements" class="flex flex-col gap-1" data-section="elements">
        <h5 class="text-base font-bold">답에 들어갈 3요소</h5>
        <p
          v-if="feedback.conclusionFirst === false"
          class="text-sm wrap-anywhere"
          data-message="conclusion-first"
        >
          <span class="font-semibold">결론 먼저</span> 첫 문장에 답의 결론을 말하고 근거를 이어
          보세요.
        </p>
        <ul class="m-0 flex list-none flex-col gap-2 p-0 text-[15px]">
          <li
            v-for="item in ELEMENTS"
            :key="item.key"
            class="wrap-anywhere"
            :data-element="item.key"
            :data-met="feedback.elements[item.key] ? 'true' : 'false'"
          >
            <span
              aria-hidden="true"
              class="me-1 font-num"
              :class="feedback.elements[item.key] ? 'text-ok' : 'text-pen'"
              >{{ feedback.elements[item.key] ? '○' : '／' }}</span><span class="font-semibold">{{
              item.label
            }}</span>
            <span class="text-text-muted">({{ item.hint }})</span>
            {{ feedback.elements[item.key] ? '들어감' : '빠짐' }}
            <span
              v-if="!feedback.elements[item.key] && feedback.elementTips?.[item.key]"
              class="block ps-5 text-text-muted"
              data-role="element-tip"
              >예: {{ feedback.elementTips[item.key] }}</span
            >
          </li>
        </ul>
      </div>

      <div class="flex flex-col gap-1" data-section="advice">
        <h5 class="text-base font-bold">보완 방향</h5>
        <p class="m-0 leading-relaxed wrap-anywhere">{{ feedback.advice }}</p>
      </div>

      <ul
        v-if="feedback.review.length"
        class="m-0 flex list-none flex-col gap-1 p-0 text-[15px]"
        data-section="review"
      >
        <li v-for="item in feedback.review" :key="item.conceptId" :data-review="item.action">
          <span class="font-semibold">{{ item.conceptName ?? '카드' }}</span>
          <span class="text-text-muted"> · {{ reviewLabel(item) }}</span>
        </li>
      </ul>
    </template>

    <p class="m-0 text-sm text-text-muted" data-message="ai-may-be-wrong">
      AI 피드백은 틀릴 수 있어요. 근거 코드로 확인하세요.
    </p>
  </div>
</template>
