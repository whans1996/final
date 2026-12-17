<script setup>
// SC-10 카드 상세의 "복습에 추가" (F-15 AC11). 내일 날짜로 직접 추가(MANUAL)하고 결과를 버튼 옆에 보여 준다.
// 비로그인이면 같은 버튼이 로그인 화면(돌아올 주소 = 이 카드)으로 가고 "로그인하면 복습 날짜를 잡아 드려요"를 보인다 (WP-7 AC30, U18).
// 그 카드에 오늘·밀린 TODO가 있으면 그 자리에 "오늘 복습할 카드예요" + 4버튼 평가와 "오늘 복습 이어서"를 보인다 (WP-7 AC11, U2).
// 평가하면 "12월 21일에 다시 볼게요"로 바뀐다. 오늘 복습 목록을 못 읽으면 지금처럼 "복습에 추가"만 보인다.
// NU-1f (시안 Q-Learn .q-rpb): 카드 상세 aside "복습" 상자 안에 놓이므로 위 여백은 상자가 정한다. 장면 4 선택자(data-*)는 그대로다 (AC-F5).
// 오늘 복습이 아닌 TODO가 있으면(카드 상세 myLearning) "12월 10일 복습 예정 · 날짜 바꾸기"를 보이고 그 자리에서 날짜를 바꾼다 (WP-7 AC7).
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import {
  addReviewPlan,
  changePlanDate,
  fetchGradePreview,
  gradeReviewPlan,
} from '@/api/reviewPlans'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import GradeButtons from '@/components/reviewplan/GradeButtons.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useAuthStore } from '@/stores/auth'
import { planDateLabel } from '@/utils/quizFormat'
import { addDays, todayInSeoul } from '@/utils/seoulDate'

const props = defineProps({
  conceptId: { type: Number, required: true },
  /** 카드 상세 myLearning ({ learnedAt, nextPlanId, nextPlanDate }, WP-7 AC8). 없으면 null */
  myLearning: { type: Object, default: null },
})

const auth = useAuthStore()
const route = useRoute()
const adding = ref(false)
const addedDate = ref('')
const error = ref('')
/** 이 카드의 오늘·밀린 복습 항목 { plan: { id }, gradePreview } (WP-7 AC11). 없으면 null */
const due = ref(null)
const grading = ref(false)
const nextDate = ref('')
const latest = useLatestRequest()
/** 평가·추가 요청. 다른 카드로 넘어가면 늦은 응답을 버린다 (PR 리뷰) */
const action = useLatestRequest()
/** 오늘 복습이 아닌 이 카드의 TODO ({ id, date }, WP-7 AC7). 없으면 null */
const planned = ref(null)
const editing = ref(false)
const newDate = ref('')
const savingDate = ref(false)
const movedDate = ref('')
const today = todayInSeoul()
const maxDate = computed(() => addDays(today, 365))

async function loadDue() {
  action.invalidate()
  adding.value = false
  grading.value = false
  addedDate.value = ''
  error.value = ''
  due.value = null
  nextDate.value = ''
  editing.value = false
  savingDate.value = false
  movedDate.value = ''
  const learning = props.myLearning
  planned.value = learning?.nextPlanId
    ? { id: learning.nextPlanId, date: learning.nextPlanDate }
    : null
  if (!auth.isLoggedIn || !planned.value || planned.value.date > today) return
  // TODO는 회원·카드마다 하나(V27)라 카드 상세의 다음 계획이 오늘·밀린 것이면 그것이 오늘 복습이다.
  // 오늘 복습 전체(본문·예제 포함)를 받지 않고 그 계획의 평가 미리보기만 읽는다 (이슈 403)
  const req = latest.begin()
  try {
    const found = await dueOf(planned.value.id)
    if (req.isCurrent()) due.value = found
  } catch {
    // 미리보기를 못 읽으면 "복습 예정"으로 둔다
  }
}

/** 오늘·밀린 계획의 평가 버튼 자료 */
async function dueOf(planId) {
  const preview = await fetchGradePreview(planId)
  return { plan: { id: preview.planId }, gradePreview: preview.dates }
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

function startEdit() {
  newDate.value = planned.value.date
  movedDate.value = ''
  error.value = ''
  editing.value = true
}

async function saveDate() {
  const req = action.begin()
  savingDate.value = true
  error.value = ''
  try {
    const plan = await changePlanDate(planned.value.id, newDate.value)
    if (!req.isCurrent()) return
    planned.value = { id: plan.id, date: plan.planDate }
    movedDate.value = plan.planDate
    editing.value = false
    // 오늘로 옮겼으면 오늘 복습 항목(평가 미리보기 포함)을 다시 읽어 평가 버튼으로 바꾼다 (Codex 리뷰)
    if (plan.planDate <= today) {
      // 날짜는 이미 바뀌었으니 다시 읽기가 실패하면 "복습 예정"으로 둔다
      const fresh = await dueOf(plan.id).catch(() => null)
      if (!req.isCurrent() || !fresh) return
      due.value = fresh
      movedDate.value = ''
    }
  } catch (e) {
    if (req.isCurrent()) error.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) savingDate.value = false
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
  <div v-if="!auth.isLoggedIn" class="flex flex-col items-start gap-2">
    <BaseButton
      variant="secondary"
      :to="{ path: '/login', query: { redirect: route.fullPath } }"
      data-action="login-to-review"
    >
      복습에 추가
    </BaseButton>
    <p class="m-0 text-sm text-text-muted" data-message="login-to-review">
      로그인하면 복습 날짜를 잡아 드려요.
    </p>
  </div>
  <div v-else class="flex flex-col gap-3">
    <div role="status">
      <p v-if="nextDate" class="m-0 text-sm" data-message="review-graded">
        {{ planDateLabel(nextDate) }}에 다시 볼게요.
        <RouterLink to="/review" data-action="today-review">오늘 복습 이어서</RouterLink>
      </p>
      <p v-if="movedDate" class="m-0 text-sm" data-message="plan-date-changed">
        {{ planDateLabel(movedDate) }}로 옮겼어요.
      </p>
    </div>
    <div v-if="!nextDate && due" class="flex flex-col gap-3" data-review-due>
      <p class="m-0 flex flex-wrap items-baseline gap-x-3 text-base font-bold text-text">
        오늘 복습할 카드예요
        <RouterLink to="/review" class="text-sm font-normal" data-action="today-review"
          >오늘 복습 이어서</RouterLink
        >
      </p>
      <GradeButtons :dates="due.gradePreview" :disabled="grading" @grade="grade" />
    </div>
    <div
      v-else-if="!nextDate && planned"
      class="flex flex-wrap items-center gap-x-3 gap-y-2"
      data-review-planned
    >
      <p class="m-0 text-base font-bold" data-message="review-planned">
        {{ planDateLabel(planned.date) }} 복습 예정
      </p>
      <template v-if="!editing">
        <span aria-hidden="true" class="text-text-muted">·</span>
        <BaseButton variant="ghost" size="sm" data-action="change-plan-date" @click="startEdit">
          날짜 바꾸기
        </BaseButton>
      </template>
      <template v-else>
        <input
          v-model="newDate"
          type="date"
          :min="today"
          :max="maxDate"
          aria-label="새 복습 날짜"
          class="h-11 rounded-sm border-[1.5px] border-border-input bg-surface px-3 text-text"
          data-role="plan-date"
        />
        <BaseButton
          size="sm"
          :disabled="!newDate"
          :loading="savingDate"
          data-action="save-plan-date"
          @click="saveDate"
        >
          저장
        </BaseButton>
        <BaseButton
          variant="ghost"
          size="sm"
          :disabled="savingDate"
          data-action="cancel-plan-date"
          @click="editing = false"
        >
          취소
        </BaseButton>
      </template>
    </div>
    <div v-else-if="!nextDate" class="flex flex-wrap items-center gap-x-3 gap-y-2">
      <BaseButton variant="secondary" :disabled="adding" data-action="add-review-plan" @click="add">
        복습에 추가
      </BaseButton>
      <p v-if="addedDate" class="m-0 text-sm" data-message="review-plan-added">
        {{ planDateLabel(addedDate) }} 복습 계획에 추가했어요.
        <RouterLink to="/review?tab=plans" data-action="review-plans">복습 계획 보기</RouterLink>
      </p>
    </div>
    <p v-if="error" class="m-0 text-sm text-danger" role="alert" data-message="review-plan-error">
      {{ error }}
    </p>
  </div>
</template>
