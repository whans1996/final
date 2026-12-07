<script setup>
// SC-19 내 정보 "학습 목표" (WP-7 AC25, G8·P7). 하루 목표량(확인 행동 1~20개)과 면접일을 PATCH /api/users/me에 보낸다.
// 면접일을 비우면 ""로 보내 지운다 (null은 "안 바꿈"). 면접일을 정하면 다음 복습이 그 전날을 넘지 않고 대시보드에 D-n이 보인다.
import { reactive, ref, watch } from 'vue'
import { updateMe } from '@/api/users'
import { errorDetails, errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'

const GOAL_MIN = 1
const GOAL_MAX = 20
const GOAL_MESSAGE = `하루 목표량은 ${GOAL_MIN}~${GOAL_MAX} 사이로 입력하세요.`

const props = defineProps({
  dailyGoal: { type: Number, default: 3 },
  /** 'yyyy-MM-dd' 또는 null */
  targetDate: { type: String, default: null },
})

const emit = defineEmits(['saved'])

const form = reactive({ dailyGoal: String(props.dailyGoal), targetDate: props.targetDate ?? '' })
watch(
  () => [props.dailyGoal, props.targetDate],
  ([goal, date]) => {
    form.dailyGoal = String(goal)
    form.targetDate = date ?? ''
  },
)

const fieldErrors = ref({})
const formError = ref('')
const saving = ref(false)
const saved = ref(false)

function validGoal() {
  const n = Number(form.dailyGoal)
  return Number.isInteger(n) && n >= GOAL_MIN && n <= GOAL_MAX ? n : null
}

async function onSave() {
  if (saving.value) return
  saved.value = false
  formError.value = ''
  const dailyGoal = validGoal()
  fieldErrors.value = dailyGoal === null ? { dailyGoal: GOAL_MESSAGE } : {}
  if (dailyGoal === null) return
  saving.value = true
  try {
    // 면접일은 바꿨을 때만 보낸다: 지난 면접일이 그대로 가면 "오늘 이후" 검사로 목표량 저장까지 막힌다 (reviewer)
    const changed = form.targetDate !== (props.targetDate ?? '')
    const me = await updateMe(changed ? { dailyGoal, targetDate: form.targetDate } : { dailyGoal })
    saved.value = true
    emit('saved', me)
  } catch (e) {
    fieldErrors.value = errorDetails(e)
    if (Object.keys(fieldErrors.value).length === 0) formError.value = errorMessage(e)
  } finally {
    saving.value = false
  }
}

const INPUT =
  'rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger'
</script>

<template>
  <form
    class="mt-6 flex flex-col gap-4 rounded-sm border border-border bg-surface p-6"
    data-form="learning-goal"
    novalidate
    @submit.prevent="onSave"
  >
    <h2 class="m-0 text-lg">학습 목표</h2>
    <p class="m-0 text-sm text-text-muted">
      퀴즈 답과 복습 평가를 하루에 몇 개 할지 정해요. 채운 날은 대시보드 달력에 ■로 남아요.
    </p>
    <p v-if="formError" class="m-0 text-danger" role="alert">{{ formError }}</p>

    <FormField
      v-slot="{ id, describedBy, invalid }"
      label="하루 목표량"
      :error="fieldErrors.dailyGoal"
      :hint="`${GOAL_MIN}~${GOAL_MAX}개`"
      data-field="dailyGoal"
    >
      <input
        :id="id"
        v-model="form.dailyGoal"
        name="dailyGoal"
        type="number"
        inputmode="numeric"
        :min="GOAL_MIN"
        :max="GOAL_MAX"
        :aria-describedby="describedBy"
        :aria-invalid="invalid"
        :class="[INPUT, 'w-28']"
      />
    </FormField>

    <FormField
      v-slot="{ id, describedBy, invalid }"
      label="면접일"
      :error="fieldErrors.targetDate"
      hint="정하면 다음 복습이 그 전날을 넘지 않아요. 비우면 지워요."
      data-field="targetDate"
    >
      <span class="flex flex-wrap items-center gap-2">
        <input
          :id="id"
          v-model="form.targetDate"
          name="targetDate"
          type="date"
          :aria-describedby="describedBy"
          :aria-invalid="invalid"
          :class="INPUT"
        />
        <BaseButton
          v-if="form.targetDate"
          variant="ghost"
          size="sm"
          data-action="clear-target-date"
          @click="form.targetDate = ''"
        >
          면접일 지우기
        </BaseButton>
      </span>
    </FormField>

    <p v-if="saved" class="m-0 text-primary" role="status" data-message="learning-goal-saved">
      저장했습니다.
    </p>
    <BaseButton
      type="submit"
      class="self-start"
      :loading="saving"
      loading-label="저장 중…"
      data-action="save-learning-goal"
    >
      학습 목표 저장
    </BaseButton>
  </form>
</template>
