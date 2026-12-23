<script setup>
// 팀 만들기·수정 공용 폼 (F-20a AC13·AC15). 이름 30자·소개 200자 제한, 이름이 공백뿐이거나 요청 중이면 제출 비활성.
// 서버 검증 메시지(details)는 fieldErrors로, 그 밖의 실패 메시지는 formError로 받아 보여 준다.
import { computed, reactive } from 'vue'
import { TEAM_DESCRIPTION_MAX, TEAM_NAME_MAX } from '@/api/teams'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'

const props = defineProps({
  submitLabel: { type: String, required: true },
  initial: { type: Object, default: null },
  busy: { type: Boolean, default: false },
  fieldErrors: { type: Object, default: () => ({}) },
  formError: { type: String, default: '' },
  cancelable: { type: Boolean, default: false },
})

const emit = defineEmits(['submit', 'cancel'])

const INPUT_CLASS =
  'rounded-[26px] border-0 bg-field px-5 py-2 min-h-13 w-full text-text aria-invalid:ring-2 aria-invalid:ring-danger focus-visible:outline-2 focus-visible:outline-primary'

// 주황 바탕 대신 잉크 바탕 (누를 수 있을 때만)
const INK_BUTTON = 'enabled:bg-ink! enabled:text-bg! enabled:hover:bg-ink/85!'

const form = reactive({
  name: props.initial?.name ?? '',
  description: props.initial?.description ?? '',
})

const canSubmit = computed(() => form.name.trim() !== '' && !props.busy)

function onSubmit() {
  if (!canSubmit.value) return
  emit('submit', { name: form.name, description: form.description })
}
</script>

<template>
  <form class="flex flex-col gap-3" novalidate @submit.prevent="onSubmit">
    <FormField
      v-slot="{ id, describedBy, invalid }"
      label="팀 이름"
      :error="fieldErrors.name"
      data-field="name"
    >
      <input
        :id="id"
        v-model="form.name"
        name="name"
        type="text"
        :maxlength="TEAM_NAME_MAX"
        placeholder="예: 스프링 스터디"
        :aria-describedby="describedBy"
        :aria-invalid="invalid"
        :class="INPUT_CLASS"
      />
    </FormField>

    <FormField
      v-slot="{ id, describedBy, invalid }"
      label="소개 (선택)"
      :error="fieldErrors.description"
      data-field="description"
    >
      <textarea
        :id="id"
        v-model="form.description"
        name="description"
        rows="2"
        :maxlength="TEAM_DESCRIPTION_MAX"
        placeholder="무엇을 함께 공부하는 팀인지 적어 주세요"
        :aria-describedby="describedBy"
        :aria-invalid="invalid"
        :class="[INPUT_CLASS, 'resize-y']"
      />
    </FormField>

    <p v-if="formError" class="text-danger" role="alert" data-error="form">{{ formError }}</p>

    <div class="flex flex-wrap items-center justify-end gap-x-2 gap-y-3">
      <!-- UX-1 (AU-1 AC63): 꺼진 버튼은 왜 꺼졌는지 옆에 알린다 -->
      <span
        v-if="!form.name.trim()"
        class="order-last w-full text-center text-sm text-text-muted"
        data-role="submit-disabled-hint"
        >팀 이름을 입력하면 켜져요</span
      >
      <BaseButton
        v-if="cancelable"
        variant="secondary"
        data-action="cancel"
        :disabled="busy"
        @click="emit('cancel')"
      >
        취소
      </BaseButton>
      <!-- 주황은 화면의 팀 카드가 쓴다. 여기는 잉크 -->
      <BaseButton
        type="submit"
        :class="[INK_BUTTON, cancelable ? '' : 'w-full']"
        :disabled="!canSubmit"
        >{{ submitLabel }}</BaseButton
      >
    </div>
  </form>
</template>
