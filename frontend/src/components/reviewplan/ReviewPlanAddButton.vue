<script setup>
// SC-10 카드 상세의 "복습에 추가" (F-15 AC11). 내일 날짜로 직접 추가(MANUAL)하고 결과를 버튼 옆에 보여 준다. 비로그인은 숨긴다.
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { addReviewPlan } from '@/api/reviewPlans'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import { useAuthStore } from '@/stores/auth'
import { planDateLabel } from '@/utils/quizFormat'

const props = defineProps({
  conceptId: { type: Number, required: true },
})

const auth = useAuthStore()
const adding = ref(false)
const addedDate = ref('')
const error = ref('')

async function add() {
  adding.value = true
  error.value = ''
  addedDate.value = ''
  try {
    const plan = await addReviewPlan({ conceptId: props.conceptId })
    addedDate.value = plan.planDate
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    adding.value = false
  }
}
</script>

<template>
  <div v-if="auth.isLoggedIn" class="mt-3 flex flex-wrap items-center gap-x-3 gap-y-2">
    <BaseButton variant="secondary" :disabled="adding" data-action="add-review-plan" @click="add">
      복습에 추가
    </BaseButton>
    <p v-if="addedDate" class="m-0 text-sm" data-message="review-plan-added">
      {{ planDateLabel(addedDate) }} 복습 계획에 추가했습니다.
      <RouterLink to="/review-plans" data-action="review-plans">복습 계획 보기</RouterLink>
    </p>
    <p
      v-else-if="error"
      class="m-0 text-sm text-danger"
      role="alert"
      data-message="review-plan-error"
    >
      {{ error }}
    </p>
  </div>
</template>
