<script setup>
// SC-11 복습 계획 "능력단위로 담기" (K-2b AC12). 능력단위(K-2a NcsUnitPicker)와 날짜(기본 내일, 오늘~1년)를 골라
// POST /api/review-plans/ncs-units/{code}로 최대 5장을 담는다. 결과 문구를 보이고 담은 게 있으면 @added로 목록을 다시 부르게 한다.
import { computed, ref, watch } from 'vue'
import { addNcsUnitPlans } from '@/api/reviewPlans'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import NcsUnitPicker from '@/components/concept/NcsUnitPicker.vue'
import { ncsPlanResultText } from '@/utils/ncsPlanResult'

const props = defineProps({
  /** 서버 기준 오늘 (YYYY-MM-DD, GET /api/review-plans의 today) */
  today: { type: String, required: true },
})

const emit = defineEmits(['added'])

function addDays(date, days) {
  const [y, m, d] = date.split('-').map(Number)
  const value = new Date(Date.UTC(y, m - 1, d))
  value.setUTCDate(value.getUTCDate() + days)
  return value.toISOString().slice(0, 10)
}

const code = ref('')
const planDate = ref(addDays(props.today, 1))
const minDate = computed(() => props.today)
const maxDate = computed(() => addDays(props.today, 365))
const submitting = ref(false)
const result = ref(null)
const error = ref('')

watch(code, () => {
  result.value = null
  error.value = ''
})

// 날짜가 지나 오늘이 바뀌면 범위 밖이 된 날짜를 새 내일로 되돌린다 (YYYY-MM-DD는 문자열 비교가 날짜 순서다)
watch(
  () => props.today,
  (today) => {
    if (planDate.value < minDate.value || planDate.value > maxDate.value) {
      planDate.value = addDays(today, 1)
    }
  },
)

async function submit() {
  if (!code.value || !planDate.value || submitting.value) return
  submitting.value = true
  result.value = null
  error.value = ''
  try {
    const response = await addNcsUnitPlans(code.value, { planDate: planDate.value })
    result.value = response
    if (response.added.length > 0) emit('added')
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    submitting.value = false
  }
}

const resultText = computed(() => (result.value ? ncsPlanResultText(result.value) : null))
</script>

<template>
  <div class="flex flex-col gap-3" data-section="ncs-plan-adder">
    <NcsUnitPicker v-model="code" title="능력단위 고르기" />
    <div class="flex flex-wrap items-end gap-3">
      <label class="flex flex-col gap-1 text-sm">
        <span class="text-text-muted">복습할 날짜</span>
        <input
          v-model="planDate"
          type="date"
          :min="minDate"
          :max="maxDate"
          class="min-h-11 rounded-sm border-2 border-border-input bg-bg px-3 text-text"
          data-role="ncs-plan-date"
        />
      </label>
      <BaseButton
        :disabled="!code || !planDate"
        :loading="submitting"
        data-action="add-ncs-plans"
        @click="submit"
      >
        최대 5장 담기
      </BaseButton>
    </div>
    <p v-if="!code" class="m-0 text-sm text-text-muted" data-message="ncs-pick-hint">
      능력단위를 고르면 아직 학습하지 않은 카드를 내 수준 먼저 담아요.
    </p>
    <div v-if="resultText" class="flex flex-col gap-1 text-sm" role="status" data-role="ncs-result">
      <p class="m-0" data-message="ncs-added">{{ resultText.added }}</p>
      <p v-if="resultText.skipped" class="m-0 text-text-muted" data-message="ncs-skipped">
        {{ resultText.skipped }}
      </p>
      <p v-if="resultText.remaining" class="m-0 text-text-muted" data-message="ncs-remaining">
        {{ resultText.remaining }}
      </p>
    </div>
    <p v-if="error" class="m-0 text-sm text-danger" role="alert" data-message="ncs-error">
      {{ error }}
    </p>
  </div>
</template>
