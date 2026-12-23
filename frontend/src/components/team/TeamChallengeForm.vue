<script setup>
// SC-24 팀장의 목표 만들기 폼 (F-20c AC12). 검증은 서버가 하고, 400 details는 필드 아래, 그 밖의 실패는 폼 아래에 보여 준다.
// 실패해도 입력은 그대로 둔다 (부모가 폼을 다시 만들지 않는다).
import { reactive } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'
import { addDays, todayString } from './teamLabels'

defineProps({
  busy: { type: Boolean, default: false },
  fieldErrors: { type: Object, default: () => ({}) },
  formError: { type: String, default: '' },
})

const emit = defineEmits(['submit'])

const INPUT_CLASS =
  'rounded-[26px] border-0 bg-field px-5 py-2 min-h-13 max-w-full text-text aria-invalid:ring-2 aria-invalid:ring-danger focus-visible:outline-2 focus-visible:outline-primary'

// Start date upper bound, same as server TeamChallengeService.MAX_START_AHEAD_DAYS (#95)
const MAX_START_AHEAD_DAYS = 365

const today = todayString()
const maxStartDate = addDays(today, MAX_START_AHEAD_DAYS)
const form = reactive({ startDate: today, endDate: addDays(today, 6), targetRate: 80 })

function onSubmit() {
  const rate = form.targetRate === '' || form.targetRate == null ? null : Number(form.targetRate)
  emit('submit', {
    startDate: form.startDate || null,
    endDate: form.endDate || null,
    targetRate: rate,
  })
}
</script>

<template>
  <!-- BaseCard 대신 토큰 클래스: 팀 목표 목록 안에 펼치는 폼 테두리라 그림자 없는 상자로 둔다 -->
  <form
    class="flex min-w-0 flex-col items-start gap-3 rounded-md bg-surface-2 p-5"
    data-form="challenge"
    novalidate
    @submit.prevent="onSubmit"
  >
    <h3 class="text-base">목표 만들기</h3>
    <div class="flex min-w-0 flex-wrap gap-3">
      <FormField
        v-slot="{ id, describedBy, invalid }"
        label="시작일"
        :error="fieldErrors.startDate"
        data-field="startDate"
      >
        <input
          :id="id"
          v-model="form.startDate"
          type="date"
          name="startDate"
          :min="today"
          :max="maxStartDate"
          :aria-describedby="describedBy"
          :aria-invalid="invalid"
          :class="INPUT_CLASS"
        />
      </FormField>
      <FormField
        v-slot="{ id, describedBy, invalid }"
        label="종료일"
        :error="fieldErrors.endDate"
        data-field="endDate"
      >
        <input
          :id="id"
          v-model="form.endDate"
          type="date"
          name="endDate"
          :min="form.startDate || today"
          :aria-describedby="describedBy"
          :aria-invalid="invalid"
          :class="INPUT_CLASS"
        />
      </FormField>
      <FormField
        v-slot="{ id, describedBy, invalid }"
        label="목표 정답률 (%)"
        :error="fieldErrors.targetRate"
        data-field="targetRate"
      >
        <input
          :id="id"
          v-model="form.targetRate"
          type="number"
          name="targetRate"
          min="1"
          max="100"
          :aria-describedby="describedBy"
          :aria-invalid="invalid"
          :class="INPUT_CLASS"
        />
      </FormField>
    </div>
    <p v-if="fieldErrors.analysisId" class="text-sm text-danger" data-error="analysisId">
      {{ fieldErrors.analysisId }}
    </p>
    <BaseButton type="submit" data-action="create-challenge" :disabled="busy">
      목표 만들기
    </BaseButton>
    <p v-if="formError" class="text-sm text-danger" role="alert" data-error="challenge-form">
      {{ formError }}
    </p>
  </form>
</template>
