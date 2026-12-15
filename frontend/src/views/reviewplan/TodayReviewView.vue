<script setup>
// 오늘 복습 (WP-7 AC10). 밀린·오늘 복습을 한 장씩 본다: 이름·요약 → 스페이스(답 보기)로 본문·예제 → 1~4 키(4버튼)로 평가.
// 평가하면 다음 카드로 가고 "되돌리기"가 3초 보인다(AC4). 마지막 카드 뒤에는 오늘 복습 완료 배너.
// 빈 상태에는 이어서 풀 퀴즈(learning-summary continueQuizzes[0])를 다음 행동으로 잇는다 (G5).
// 복습 계획의 "평가하기"(?plan=id)로 오면 그 카드를 맨 앞에 둔다 (WP-7 AC31). 오늘 복습에 없으면 무시한다.
// 다 마치면 learning-summary를 다시 받아 오늘 연속 학습 기념(3·7·14·30·50·100일)이면 글자 배지 한 줄을 보인다 (WP-7 AC24).
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fetchTodayReview, gradeReviewPlan, undoGrade } from '@/api/reviewPlans'
import { fetchLearningSummary } from '@/api/learning'
import { errorCode, errorMessage } from '@/api/http'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseKbd from '@/components/common/BaseKbd.vue'
import CodeBlock from '@/components/concept/CodeBlock.vue'
import MarkdownBody from '@/components/concept/MarkdownBody.vue'
import GradeButtons from '@/components/reviewplan/GradeButtons.vue'
import SelfExplainPanel from '@/components/concept/SelfExplainPanel.vue'
import MyQuestionTry from '@/components/reviewplan/MyQuestionTry.vue'
import PrerequisiteLine from '@/components/concept/PrerequisiteLine.vue'
import ReviewDayComplete from '@/components/reward/ReviewDayComplete.vue'
import { useHotkeys } from '@/composables/useHotkeys'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { GRADES, monthDayLabel } from '@/utils/reviewGrade'
import InlineMarkdown from '@/components/concept/InlineMarkdown'

/** 되돌리기를 보이는 시간 (AC10) */
const UNDO_MS = 3000

const items = ref([])
const loading = ref(true)
const loadError = ref('')
const index = ref(0)
const revealed = ref(false)
const busy = ref(false)
const actionError = ref('')
/** 방금 평가한 항목 { index, planId, label, nextDate }. UNDO_MS 뒤 지운다 */
const lastGraded = ref(null)
const continueQuiz = ref(null)
const milestone = ref(null)
let undoTimer = null
const route = useRoute()
onBeforeUnmount(() => clearTimeout(undoTimer))

const total = computed(() => items.value.length)
const current = computed(() => items.value[index.value] ?? null)
/** 내 말로 설명하기가 제안한 평가 (WP-7 AC32). 카드가 바뀌면 지운다 */
const suggestedGrade = ref(null)
watch(
  () => current.value?.plan.id,
  () => {
    suggestedGrade.value = null
  },
)
const finished = computed(() => total.value > 0 && index.value >= total.value)

/** planId 카드를 맨 앞으로 옮긴다 (없으면 그대로) */
function startingWith(list, planId) {
  const at = list.findIndex((item) => item.plan.id === planId)
  return at > 0 ? [list[at], ...list.slice(0, at), ...list.slice(at + 1)] : list
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await fetchTodayReview()
    items.value = startingWith(data.items, Number(route.query.plan))
    index.value = 0
    revealed.value = false
    if (data.items.length === 0) loadContinueQuiz()
  } catch (e) {
    loadError.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}

async function loadContinueQuiz() {
  try {
    const summary = await fetchLearningSummary()
    continueQuiz.value = summary.continueQuizzes?.[0] ?? null
  } catch {
    continueQuiz.value = null
  }
}

// 마지막 평가까지 반영된 연속을 본다. 실패하면 배지만 빼고 완료 화면은 그대로다
const milestoneRequest = useLatestRequest()
watch(finished, async (done) => {
  // 되돌리기로 완료가 풀리면 늦게 온 응답을 버린다
  const req = milestoneRequest.begin()
  if (!done) {
    milestone.value = null
    return
  }
  try {
    const summary = await fetchLearningSummary()
    if (req.isCurrent()) milestone.value = summary.milestone ?? null
  } catch {
    if (req.isCurrent()) milestone.value = null
  }
})

function reveal() {
  if (current.value) revealed.value = true
}

function showUndo(entry) {
  clearTimeout(undoTimer)
  lastGraded.value = entry
  undoTimer = setTimeout(() => (lastGraded.value = null), UNDO_MS)
}

async function grade(value) {
  const item = current.value
  if (!item || busy.value) return
  busy.value = true
  actionError.value = ''
  try {
    const result = await gradeReviewPlan(item.plan.id, value)
    showUndo({
      index: index.value,
      planId: item.plan.id,
      label: GRADES.find((g) => g.value === value).label,
      nextDate: result.nextPlan?.planDate ?? null,
    })
    index.value += 1
    revealed.value = false
  } catch (e) {
    if (errorCode(e) === 'REVIEW_PLAN_002') {
      // 다른 탭·화면에서 이미 평가한 카드면 그 카드에 갇히지 않고 다음 카드로 (PR 리뷰)
      actionError.value = '다른 화면에서 이미 평가한 카드라 다음 카드로 넘어갔어요.'
      index.value += 1
      revealed.value = false
    } else {
      actionError.value = errorMessage(e)
    }
  } finally {
    busy.value = false
  }
}

async function undo() {
  const entry = lastGraded.value
  if (!entry || busy.value) return
  busy.value = true
  actionError.value = ''
  try {
    await undoGrade(entry.planId)
    clearTimeout(undoTimer)
    lastGraded.value = null
    index.value = entry.index
    revealed.value = true
  } catch (e) {
    actionError.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}

// 스페이스는 펼칠 카드가 있을 때만 받는다. 빈·완료 화면에서는 페이지 스크롤로 둔다 (버튼·링크 포커스는 useHotkeys가 비킨다)
let disposeReveal = null
watch(
  () => Boolean(current.value) && !revealed.value && !finished.value,
  (on) => {
    disposeReveal?.()
    disposeReveal = on ? useHotkeys({ ' ': reveal }, { label: '답 보기' }) : null
  },
  { immediate: true },
)
onBeforeUnmount(() => disposeReveal?.())

load()
</script>

<template>
  <section class="mx-auto max-w-2xl">
    <header class="mb-4 flex items-baseline justify-between gap-3">
      <h1 class="text-2xl font-bold text-text">오늘 복습</h1>
      <p class="m-0 flex items-baseline gap-3 text-sm text-text-muted">
        <span v-if="total && !finished" data-position>{{ index + 1 }} / {{ total }}</span>
        <!-- 이슈 466: 하단 탭 "복습"이 이 화면으로 오므로 계획 목록은 여기서 연다 -->
        <RouterLink to="/review-plans" data-action="review-plans">복습 계획</RouterLink>
      </p>
    </header>

    <AsyncState
      :loading="loading"
      :error="loadError"
      :empty="total === 0"
      empty-message="오늘 복습할 카드가 없어요"
      @retry="load"
    >
      <template #empty-action>
        <BaseButton
          v-if="continueQuiz"
          variant="secondary"
          :to="`/analyses/${continueQuiz.analysisId}/quiz`"
          data-action="continue-quiz"
        >
          퀴즈 이어서 풀기 · {{ continueQuiz.analysisTitle }}
        </BaseButton>
        <!-- 이슈 466: 풀 퀴즈도 없으면 분석 목록(→ 상세 → 다시 여기)으로 돌리지 않고 면접 준비를 권한다 -->
        <BaseButton v-else variant="secondary" to="/interview" data-action="empty-interview">
          면접 질문에 답해 보기
        </BaseButton>
      </template>

      <!-- 늘 있는 status 영역 안의 내용만 바꿔 스크린리더가 읽게 한다 (PR 리뷰) -->
      <div role="status">
        <p
          v-if="lastGraded"
          class="mb-3 flex flex-wrap items-center gap-2 rounded-md border border-border bg-surface px-4 py-2 text-sm text-text"
          data-undo
        >
          <span
            >{{ lastGraded.label }}으로 평가했어요<template v-if="lastGraded.nextDate">
              · {{ monthDayLabel(lastGraded.nextDate) }}에 다시 볼게요</template
            ></span
          >
          <button
            type="button"
            class="font-semibold text-primary underline"
            :disabled="busy"
            @click="undo"
          >
            되돌리기
          </button>
        </p>
      </div>

      <p v-if="actionError" role="alert" class="mb-3 text-sm text-danger">{{ actionError }}</p>

      <div v-if="finished" data-finished>
        <ReviewDayComplete />
        <p v-if="milestone" class="mb-3" role="status" data-milestone>
          <BaseBadge tone="primary">{{ milestone }}일 연속 학습했어요</BaseBadge>
        </p>
        <div class="flex flex-wrap gap-2">
          <BaseButton variant="secondary" to="/review-plans">복습 계획 보기</BaseButton>
          <BaseButton variant="ghost" to="/dashboard">대시보드</BaseButton>
        </div>
      </div>

      <article
        v-else-if="current"
        :key="current.plan.id"
        class="rounded-md border border-border bg-surface p-4"
        data-card
      >
        <p class="text-sm text-text-muted">
          <template v-if="current.overdue"
            >밀린 복습 · {{ monthDayLabel(current.plan.planDate) }}</template
          >
          <template v-else>오늘 복습</template>
          · {{ current.concept.category }}
        </p>
        <h2 class="mt-1 text-xl font-bold break-words text-text">{{ current.concept.name }}</h2>
        <p class="mt-2 break-words text-text">
          <InlineMarkdown :source="current.concept.summary" />
        </p>
        <PrerequisiteLine class="mt-2" :prerequisites="current.prerequisites ?? []" />
        <!-- WP-7 AC32: 답을 보기 전에 내 말로 설명해 보고, 제안 평가를 아래 버튼에 강조한다 -->
        <SelfExplainPanel
          :key="`self-explain-${current.plan.id}`"
          :concept-id="current.concept.id"
          compact
          @suggest="suggestedGrade = $event"
        />

        <div v-if="revealed" class="mt-4 border-t border-border pt-4" data-answer>
          <MarkdownBody v-if="current.concept.body" :source="current.concept.body" />
          <CodeBlock
            v-if="current.concept.exampleCode"
            class="mt-3"
            :code="current.concept.exampleCode"
          />
          <section
            v-if="current.myQuestions?.length"
            class="mt-4 flex flex-col gap-4"
            data-section="my-questions"
          >
            <h3 class="m-0 text-base">내 문항 풀어 보기</h3>
            <MyQuestionTry
              v-for="question in current.myQuestions"
              :key="`${current.plan.id}-${question.id}`"
              :question="question"
            />
          </section>
          <RouterLink
            :to="`/concepts/${current.concept.id}`"
            class="mt-3 inline-block text-sm text-primary underline"
          >
            카드 전체 보기
          </RouterLink>
        </div>
        <BaseButton v-else class="mt-4" variant="secondary" data-action="reveal" @click="reveal">
          답 보기 <BaseKbd :keys="['Space']" />
        </BaseButton>

        <div class="mt-4">
          <p class="mb-2 text-sm text-text-muted">얼마나 기억났나요? (1~4 키)</p>
          <GradeButtons
            :dates="current.gradePreview"
            :disabled="busy"
            :suggested="suggestedGrade"
            hotkeys
            @grade="grade"
          />
        </div>
      </article>
    </AsyncState>
  </section>
</template>
