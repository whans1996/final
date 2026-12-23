<script setup>
// SC-08 문항 하나 (F-14 AC10). result가 없으면 풀이(라디오), 있으면 결과(정오·내 답·정답·해설·관련 카드)를 보여 준다.
// 제출 결과에 review가 있으면 복습 처리 한 줄을 붙인다 (L-1c AC12. 지난 풀이 상세는 review가 null).
// order는 표시 순서다: order[화면 위치] = 저장된 선지 위치 (L-1b AC11 선지 다시 섞기). 라디오 값·v-model과
// result의 selectedIndex·answerIndex는 모두 저장된 위치라, 섞어 보여도 제출·정답 강조가 맞는 선지에 붙는다.
// 풀이 모드에는 "확신해요" 체크가 있다 (WP-7 AC5, v-model:confident). 확신하고 틀리면 그 카드 복습을 내일로 당긴다.
// NU-1f AC-F4 (시안 Q-Home-Analyze 퀴즈 q-q): 결과 모드면 왼쪽 번호 동그라미 위에 빨간 펜 채점을 그린다 — 맞음 ○(초록, RedPen circle),
// 틀림 ／(빨강, RedPen slash). 내가 고른 틀린 선지 글에는 빨간 줄(RedPen strike)을 긋는다. 표시는 늘 "○ 정답"·"／ 오답"과 선지의
// "정답"·"내 답" 글자가 함께 말한다. popDelay를 받으면(방금 제출한 결과) 그 지연 뒤 ○·／를, STRIKE_LAG_MS 뒤 줄을 그린다
// (QuizView가 문항 순서대로 늦춘다). popDelay가 없으면(지난 풀이 상세) 바로 그린다. 동작 줄이기면 끝 상태다 (U-1c 튀기를 대신한다).
// 유형(WP-7 AC18): OX는 "맞다"·"아니다" 두 칸을 한 줄에, CODE_BLANK는 질문 아래 코드 상자(빈칸 ____)를 보인다.
// UX-8 AC35: PREDICT_NEXT(흐름 예측)는 "흐름 예측" 머리 + 질문("이 코드 다음에 실행되는 곳은?") + 같은 코드 상자, 4지 보기.
// 결과 모드에는 "문항 신고"를 붙인다 (UC-2 R1 AC14).
// NU-3 AC4: 결과 모드면 해설 바로 아래에 내 코드 근거 링크(EvidenceLink)를 둔다. result.evidence가 있으면 그 줄과 인용,
// 없고 개념이 있으면 부모(QuizView)가 준 개념 등장 위치(conceptLocation)로 "개념이 나온 줄" 링크, 둘 다 없으면 링크가 없다.
// NU-3 AC30 (시안 q-pen): ○·／ 장식은 번호를 감싸지 않고 번호 왼쪽 위 16px에서 시작하는 72px 칸에 그린다(번호 형제).
// RedPen은 글 밖으로 circle 14%·22%, slash 6%·10% 나가므로, 그만큼 줄인 빈 칸을 감싸 72px이 되게 한다.
// AU-1 AC33: 풀이 모드에서 문항에 근거 인용(question.evidence.quote)이 있으면 선지 위에 "이 코드 보기" 펼침(근거 줄 미리 보기)을 둔다.
// "확신해요"에는 뜻 툴팁이 있다.
// UX-18 AC14: solo면 한 화면에 문항 하나를 갈림길(QuizFork)로 그린다. 해설·근거·복습·신고는 아래에서 올라오는 QuizFeedback이 맡는다.
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import CodeBlock from '@/components/common/CodeBlock.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import { fileLinesLabel } from '@/utils/codeLink'
import EvidenceLink from '@/components/quiz/EvidenceLink.vue'
import QuizFork from '@/components/quiz/QuizFork.vue'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import RedPen from '@/components/motion/RedPen.vue'
import QuizQuestionReport from '@/components/quiz/QuizQuestionReport.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { reviewLabel } from '@/utils/quizFormat'
import { identityOrder } from '@/utils/quizShuffle'
import InlineCode from '@/components/common/InlineCode.vue'

const props = defineProps({
  /** { id, no, question, choices, type?, code?, evidence? } */
  question: { type: Object, required: true },
  /** 고른 선택지의 저장된 위치 (0~3). 풀이 모드에서 v-model로 쓴다 */
  modelValue: { type: Number, default: null },
  /** 제출 응답·풀이 상세의 results 항목. 있으면 결과 모드 */
  result: { type: Object, default: null },
  /** 표시 순서 (저장된 위치의 순열). 없으면 저장된 순서 */
  order: { type: Array, default: null },
  /** 채점 표시를 그리기 전 지연 (ms, NU-1f AC-F4). null이면 지연 없이 그린다 (지난 풀이 상세) */
  popDelay: { type: Number, default: null },
  /** 확신해요 체크 (WP-7 AC5) */
  confident: { type: Boolean, default: false },
  /** 근거 링크가 가리킬 분석 (NU-3 AC4). 없으면 링크 없음 (지난 풀이 상세·랜딩 샘플) */
  analysisId: { type: Number, default: null },
  /** 근거가 없을 때 쓸 개념 등장 위치 { fileId, filePath, startLine, endLine } (NU-3 AC4) */
  conceptLocation: { type: Object, default: null },
  /** 한 화면에 이 문항 하나만 (갈림길 답). 채점 풀이는 부모가 QuizFeedback으로 보인다 */
  solo: { type: Boolean, default: false },
})

const emit = defineEmits(['update:modelValue', 'update:confident'])

// AU-1 AC33: 풀기 전 근거 미리 보기 (인용이 있을 때만)
const preEvidence = computed(() => {
  const e = props.question.evidence
  if (!e?.quote) return null
  return { where: fileLinesLabel(e.path, e.startLine, e.endLine), path: e.path, quote: e.quote }
})

// UC-2: 저장된 문항(숫자 id)만 신고한다. 랜딩 샘플 퀴즈(B, id 'landing-sample')는 비회원·저장 안 된 문항이라 신고 버튼이 없다
const reportId = computed(() => {
  const id = props.result?.questionId ?? props.question.id
  return Number.isInteger(id) ? id : null
})

/** ○·／를 그린 뒤 내 답 줄을 긋기까지 (시안: 문항 지연 + 0.35초) */
const STRIKE_LAG_MS = 350
const reduced = useReducedMotion()
const markOn = ref(false)
const strikeOn = ref(false)
let timers = []
function clearTimers() {
  for (const t of timers) clearTimeout(t)
  timers = []
}
function scheduleMarks() {
  clearTimers()
  markOn.value = false
  strikeOn.value = false
  if (!props.result) return
  if (props.popDelay === null || reduced.value) {
    markOn.value = true
    strikeOn.value = true
    return
  }
  timers.push(setTimeout(() => (markOn.value = true), props.popDelay))
  timers.push(setTimeout(() => (strikeOn.value = true), props.popDelay + STRIKE_LAG_MS))
}
watch(() => [props.result, props.popDelay], scheduleMarks, { immediate: true })
onBeforeUnmount(clearTimers)

const choices = computed(() => props.result?.choices ?? props.question.choices)
const isOx = computed(() => (props.result?.type ?? props.question.type) === 'OX')
// UX-8 AC35: 예측 문항(PREDICT_NEXT)도 CODE_BLANK와 같은 코드 칸에 그 단계 코드를 보이고, 질문 위에 머리 한 줄을 단다
const CODE_TYPES = ['CODE_BLANK', 'PREDICT_NEXT']
const questionType = computed(() => props.result?.type ?? props.question.type)
const isPredict = computed(() => questionType.value === 'PREDICT_NEXT')
const blankCode = computed(() =>
  CODE_TYPES.includes(questionType.value)
    ? (props.result?.code ?? props.question.code ?? null)
    : null,
)
/** [{ index: 저장된 위치, text }] 화면 순서 */
const shown = computed(() =>
  (props.order ?? identityOrder(choices.value.length)).map((index) => ({
    index,
    text: choices.value[index],
  })),
)

function choiceClass(index) {
  const { answerIndex, selectedIndex, correct } = props.result
  if (index === answerIndex) return 'border-success bg-success-soft font-semibold'
  if (index === selectedIndex && !correct) return 'border-danger bg-danger-soft font-semibold'
  return 'border-border bg-bg'
}
/** 왼쪽 칸에 둘 두 줄 이상 코드: 문항 코드, 또는 근거 인용. 한 줄짜리와 채점 뒤 코드는 질문 바로 아래에 둔다 (UX-17) */
const sideCode = computed(
  () =>
    !props.solo &&
    !props.result &&
    (blankCode.value ?? preEvidence.value?.quote ?? '').trim().includes('\n'),
)
/** 한 문항씩이면 여러 줄 근거 코드를 질문 바로 아래에 펼쳐 둔다 */
const soloCode = computed(
  () => props.solo && !props.result && (preEvidence.value?.quote ?? '').trim().includes('\n'),
)
/** 왼쪽 칸이면 근거 인용을 펼친 채로 둔다. 좁은 화면은 질문이 먼저 보이게 접어 둔다 */
const codeOpen = ref(
  (sideCode.value || soloCode.value) &&
    (window.matchMedia?.('(min-width: 1024px)')?.matches ?? true),
)
const isMyWrong = (index) => index === props.result.selectedIndex && !props.result.correct

/** 해설 아래 근거 링크 (AC4): { evidence, source, note } 또는 null */
const evidenceLink = computed(() => {
  const result = props.result
  if (!result || props.analysisId == null) return null
  if (result.evidence?.fileId != null) return { evidence: result.evidence, source: 'evidence' }
  if (!result.evidence && result.concept && props.conceptLocation?.fileId != null) {
    return { evidence: props.conceptLocation, source: 'concept', note: '개념이 나온 줄' }
  }
  return null
})

/** 채점 장식 칸 (AC30): 번호(40px) 왼쪽 위 16px에서 시작해 72px이 되게 빈 칸 크기·위치를 변형별로 둔다 */
const PEN_BOX = {
  circle: { at: 'top-[-5px] left-[-8px]', size: 'h-[50px] w-14' },
  slash: { at: 'top-[-10px] left-[-12px]', size: 'h-[60px] w-16' },
}
const penBox = computed(() =>
  props.result ? PEN_BOX[props.result.correct ? 'circle' : 'slash'] : null,
)
</script>

<template>
  <!-- UX-17 (시안 Quiz): 판 없이 바탕 위에 크게. 코드가 있고 칸이 넓으면(896px 이상) 왼쪽 코드·오른쪽 문제다 -->
  <li class="@container relative min-w-0" :data-question="question.id">
    <div
      class="grid min-w-0 grid-cols-1 items-start gap-x-8 gap-y-5"
      :class="sideCode ? '@4xl:grid-cols-[minmax(0,1.1fr)_minmax(0,1fr)]' : 'w-full max-w-[45rem]'"
    >
      <div v-if="sideCode" class="min-w-0" data-role="side-code">
        <CodeBlock wrap v-if="blankCode" :code="blankCode" data-part="code" />
        <div
          v-else
          class="min-w-0 [&_[data-part=pre-evidence-code]]:-ms-5"
          data-part="pre-evidence"
        >
          <BaseDisclosure v-model:open="codeOpen" label="이 코드 보기">
            <p class="m-0 mb-1.5 -ms-5 font-mono text-xs text-text-muted" :title="preEvidence.path">
              {{ preEvidence.where }}
            </p>
            <CodeBlock wrap :code="preEvidence.quote" data-part="pre-evidence-code" />
          </BaseDisclosure>
        </div>
      </div>

      <div class="flex min-w-0 flex-col gap-4">
        <!-- 번호 동그라미. 채점 뒤 번호 왼쪽 위에서 시작하는 칸에 ○(맞음)·／(틀림)를 그린다 (AC30).
             읽기는 옆 "n." · 정답/오답 글이 맡는다 -->
        <div class="flex min-w-0 items-start gap-3.5" :class="result ? 'gap-5' : ''">
          <span v-if="!solo" class="relative size-10 shrink-0" aria-hidden="true">
            <span
              class="grid size-10 place-items-center rounded-full border-2 font-num text-sm font-bold"
              :class="result ? 'border-transparent' : 'border-border-input'"
              data-role="number"
              >{{ question.no }}</span
            >
            <span
              v-if="result"
              class="pointer-events-none absolute flex"
              :class="penBox.at"
              aria-hidden="true"
              data-role="grade-pen-box"
              data-anchor="top-left"
            >
              <RedPen
                :variant="result.correct ? 'circle' : 'slash'"
                :tone="result.correct ? 'ok' : 'pen'"
                :play="markOn"
                data-role="grade-pen"
              >
                <span class="block" :class="penBox.size" />
              </RedPen>
            </span>
          </span>
          <div class="flex min-w-0 flex-1 flex-col gap-1 pt-0.5">
            <span class="sr-only">{{ question.no }}.</span>
            <p v-if="(result && !solo) || isPredict" class="m-0 flex items-center gap-2 font-bold">
              <span
                v-if="result && !solo"
                class="text-lg font-black"
                :class="result.correct ? 'text-ok' : 'text-pen'"
                data-role="grade-text"
                ><span class="me-1" aria-hidden="true">{{ result.correct ? '○' : '／' }}</span
                ><span data-result>{{ result.correct ? '정답' : '오답' }}</span></span
              >
              <!-- 질문 글(BE FlowCheckBuilder)이 "이 코드 다음에 실행되는 곳은?"이라 머리는 유형 이름만 -->
              <span
                v-if="isPredict"
                class="text-sm font-semibold text-text-muted"
                data-part="predict-head"
                >흐름 예측</span
              >
            </p>
            <p
              class="m-0 font-extrabold break-keep whitespace-pre-wrap wrap-anywhere"
              :class="solo ? 'text-lg font-black sm:text-xl' : 'text-lg'"
              data-part="question"
            >
              <InlineCode :text="question.question" />
            </p>
          </div>
        </div>
        <template v-if="!sideCode">
          <CodeBlock wrap v-if="blankCode" :code="blankCode" data-part="code" />
          <div v-else-if="!result && preEvidence" class="min-w-0" data-part="pre-evidence">
            <BaseDisclosure v-model:open="codeOpen" label="이 코드 보기">
              <p class="m-0 mb-1.5 font-mono text-xs text-text-muted" :title="preEvidence.path">
                {{ preEvidence.where }}
              </p>
              <CodeBlock wrap :code="preEvidence.quote" data-part="pre-evidence-code" />
            </BaseDisclosure>
          </div>
        </template>

        <fieldset v-if="!result" class="m-0 flex min-w-0 flex-col gap-2.5 border-0 p-0">
          <legend class="sr-only">{{ question.no }}번 선택지</legend>
          <QuizFork
            v-if="solo"
            :name="`q-${question.id}`"
            :choices="shown"
            :model-value="modelValue"
            :raw="question.type === 'CODE_BLANK'"
            :ox="isOx"
            @update:model-value="emit('update:modelValue', $event)"
          />
          <div
            v-else
            :class="isOx ? 'grid grid-cols-2 gap-2.5' : 'flex min-w-0 flex-col gap-2.5'"
            :data-ox="isOx ? '' : undefined"
          >
            <label
              v-for="choice in shown"
              :key="choice.index"
              class="flex min-h-15 min-w-0 cursor-pointer items-center press gap-3.5 rounded-sm bg-bg px-5 py-3 text-sm font-semibold break-words [--edge:var(--vn-edge)] [--line:var(--vn-edge)] hover:bg-field has-checked:bg-primary-soft has-checked:[--edge:var(--vn-primary)] has-checked:[--line:var(--vn-primary)] has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary"
              :data-choice="choice.index"
            >
              <input
                type="radio"
                class="size-[18px] shrink-0 accent-primary"
                :name="`q-${question.id}`"
                :value="choice.index"
                :checked="modelValue === choice.index"
                @change="emit('update:modelValue', choice.index)"
              />
              <span class="min-w-0 wrap-anywhere" data-part="choice-text"
                ><InlineCode :raw="question.type === 'CODE_BLANK'" :text="choice.text"
              /></span>
            </label>
          </div>
          <div class="flex flex-wrap items-center gap-x-3">
            <label
              class="flex min-h-11 cursor-pointer items-center gap-2 text-sm font-semibold"
              title="맞혀도 확신 없음이면 복습에 넣어요. 확신하고 틀리면 그 카드 복습을 내일로 당겨요"
              data-role="confident-label"
            >
              <input
                type="checkbox"
                class="size-5 accent-primary"
                :checked="confident"
                data-confident
                @change="emit('update:confident', $event.target.checked)"
              />
              확신해요
            </label>
            <!-- UX-7 AC18: 툴팁은 입문자가 못 찾는다 → 뜻을 한 줄로 늘 보인다 -->
            <p class="m-0 text-xs text-text-muted" data-role="confident-hint">
              확신 없이 맞힌 문항은 더 빨리 다시 나와요.
            </p>
          </div>
        </fieldset>

        <QuizFork
          v-else-if="solo"
          :name="`q-${question.id}`"
          :choices="shown"
          :result="result"
          :raw="question.type === 'CODE_BLANK'"
          :ox="isOx"
        />
        <template v-else>
          <!-- UX-18: 정답은 초록 칸, 내가 고른 틀린 답은 빨간 칸. 무엇인지는 글자가 말한다 -->
          <ol class="m-0 flex min-w-0 list-none flex-col gap-2.5 p-0">
            <li
              v-for="choice in shown"
              :key="choice.index"
              class="flex min-h-14 min-w-0 items-center gap-3 rounded-sm border-2 px-5 py-2.5 text-sm break-words"
              :class="choiceClass(choice.index)"
              :data-choice="choice.index"
              :data-answer="choice.index === result.answerIndex ? '' : undefined"
              :data-selected="choice.index === result.selectedIndex ? '' : undefined"
            >
              <RedPen
                v-if="isMyWrong(choice.index)"
                class="min-w-0 wrap-anywhere"
                variant="strike"
                :play="strikeOn"
                ><InlineCode :raw="question.type === 'CODE_BLANK'" :text="choice.text"
              /></RedPen>
              <span v-else class="min-w-0 wrap-anywhere" data-part="choice-text"
                ><InlineCode :raw="question.type === 'CODE_BLANK'" :text="choice.text"
              /></span>
              <span class="ms-auto flex shrink-0 gap-2 text-sm font-bold">
                <span v-if="choice.index === result.answerIndex">정답</span>
                <span
                  v-if="choice.index === result.selectedIndex"
                  :class="result.correct ? '' : 'text-danger'"
                  >내 답</span
                >
              </span>
            </li>
          </ol>
          <div class="motion-drop flex min-w-0 flex-col gap-2 rounded-sm bg-surface-2 px-5 py-4">
            <p class="m-0 wrap-anywhere" data-part="explanation">
              <InlineCode :text="result.explanation" />
            </p>
            <EvidenceLink
              v-if="evidenceLink"
              :analysis-id="analysisId"
              :evidence="evidenceLink.evidence"
              :note="evidenceLink.note ?? ''"
              :label="result.correct ? undefined : '왜? 내 코드에서 확인'"
              data-part="evidence"
              :data-source="evidenceLink.source"
            />
            <RouterLink
              v-else-if="!result.correct && result.concept"
              :to="`/concepts/${result.concept.id}`"
              class="inline-flex min-h-11 items-center self-start text-sm font-semibold wrap-anywhere"
              data-action="why-concept"
              >왜? {{ result.concept.name }} 카드 보기</RouterLink
            >
            <p
              v-if="reviewLabel(result.review)"
              class="m-0 self-start text-sm"
              :class="result.review.action === 'COMPLETED' ? 'text-success' : 'text-text-muted'"
              :data-review="result.review.action"
            >
              {{ reviewLabel(result.review) }}
            </p>
          </div>
          <ConceptCard v-if="result.concept" :concept="result.concept" />
          <QuizQuestionReport v-if="reportId !== null" :question-id="reportId" />
        </template>
        <slot name="after" />
      </div>
    </div>
  </li>
</template>
