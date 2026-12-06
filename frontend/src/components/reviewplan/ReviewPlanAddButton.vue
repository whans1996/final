<script setup>
// SC-10 카드 상세의 "복습에 추가" (F-15 AC11). 내일 날짜로 직접 추가(MANUAL)하고 결과를 버튼 옆에 보여 준다. 비로그인은 숨긴다.
// 그 카드에 오늘·밀린 TODO가 있으면 그 자리에 "오늘 복습할 카드예요" + 4버튼 평가와 "오늘 복습 이어서"를 보인다 (WP-7 AC11, U2).
// 평가하면 "12월 21일에 다시 볼게요"로 바뀐다. 오늘 복습 목록을 못 읽으면 지금처럼 "복습에 추가"만 보인다.
import { ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { addReviewPlan, fetchTodayReview, gradeReviewPlan } from '@/api/reviewPlans'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import GradeButtons from '@/components/reviewplan/GradeButtons.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useAuthStore } from '@/stores/auth'
import { planDateLabel } from '@/utils/quizFormat'

const props = defineProps({
  conceptId: { type: Number, required: true },
})

const auth = useAuthStore()
const adding = ref(false)
const addedDate = ref('')
const error = ref('')
/** 이 카드의 오늘·밀린 복습 항목 (WP-7 AC11). 없으면 null */
const due = ref(null)
const grading = ref(false)
const nextDate = ref('')
const latest = useLatestRequest()
/** 평가·추가 요청. 다른 카드로 넘어가면 늦은 응답을 버린다 (PR 리뷰) */
const action = useLatestRequest()

async function loadDue() {
  action.invalidate()
  adding.value = false
  grading.value = false
  addedDate.value = ''
  error.value = ''
  due.value = null
  nextDate.value = ''
  if (!auth.isLoggedIn) return
  const req = latest.begin()
  try {
    const today = await fetchTodayReview()
    if (!req.isCurrent()) return
    due.value = today.items.find((item) => item.concept.id === props.conceptId) ?? null
  } catch {
    // 오늘 복습을 못 읽으면 "복습에 추가"로 둔다
  }
}

watch(() => props.conceptId, loadDue, { immediate: true })

async function add() {
  const req = action.begin()
  adding.value = true
  error.value = ''
  addedDate.value = ''
  try {
    const plan = await addReviewPlan({ conceptId: props.conceptId })
    if (req.isCurrent()) addedDate.value = plan.planDate
  } catch (e) {
    if (req.isCurrent()) error.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) adding.value = false
  }
}

async function grade(value) {
  const req = action.begin()
  grading.value = true
  error.value = ''
  try {
    const result = await gradeReviewPlan(due.value.plan.id, value)
    if (!req.isCurrent()) return
    nextDate.value = result.nextPlan?.planDate ?? ''
    due.value = null
  } catch (e) {
    if (req.isCurrent()) error.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) grading.value = false
  }
}
</script>

<template>
  <div v-if="auth.isLoggedIn" class="mt-3 flex flex-col gap-2">
    <div role="status">
      <p v-if="nextDate" class="m-0 text-sm" data-message="review-graded">
        {{ planDateLabel(nextDate) }}에 다시 볼게요.
        <RouterLink to="/review" data-action="today-review">오늘 복습 이어서</RouterLink>
      </p>
    </div>
    <div v-if="!nextDate && due" class="flex flex-col gap-2" data-review-due>
      <p class="m-0 flex flex-wrap items-baseline gap-x-3 text-sm font-semibold text-text">
        오늘 복습할 카드예요
        <RouterLink to="/review" class="font-normal" data-action="today-review"
          >오늘 복습 이어서</RouterLink
        >
      </p>
      <GradeButtons :dates="due.gradePreview" :disabled="grading" @grade="grade" />
    </div>
    <div v-else-if="!nextDate" class="flex flex-wrap items-center gap-x-3 gap-y-2">
      <BaseButton variant="secondary" :disabled="adding" data-action="add-review-plan" @click="add">
        복습에 추가
      </BaseButton>
      <p v-if="addedDate" class="m-0 text-sm" data-message="review-plan-added">
        {{ planDateLabel(addedDate) }} 복습 계획에 추가했습니다.
        <RouterLink to="/review-plans" data-action="review-plans">복습 계획 보기</RouterLink>
      </p>
    </div>
    <p v-if="error" class="m-0 text-sm text-danger" role="alert" data-message="review-plan-error">
      {{ error }}
    </p>
  </div>
</template>
