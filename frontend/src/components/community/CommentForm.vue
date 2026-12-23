<script setup>
// 댓글 입력창 (F-18 AC12·AC13). 작성("등록")과 인라인 수정("저장"·"취소"), 답글(WP-13b AC12 "@닉네임에게 답글")이 같이 쓴다.
// 값은 부모가 v-model로 가진다. 500자는 textarea maxlength로 막고, 공백뿐이거나 저장 중이면 제출을 막는다.
import { computed } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'

const MAX_LENGTH = 500

const props = defineProps({
  modelValue: { type: String, required: true },
  submitLabel: { type: String, required: true },
  saving: { type: Boolean, default: false },
  fieldError: { type: String, default: '' },
  cancellable: { type: Boolean, default: false },
  placeholder: { type: String, default: '댓글을 입력해 주세요' },
  label: { type: String, default: '댓글 내용' },
})
const emit = defineEmits(['update:modelValue', 'submit', 'cancel'])

const blank = computed(() => props.modelValue.trim() === '')

function onSubmit() {
  if (blank.value || props.saving) return
  emit('submit')
}
</script>

<template>
  <form class="flex flex-col gap-2" @submit.prevent="onSubmit">
    <textarea
      name="content"
      rows="3"
      :maxlength="MAX_LENGTH"
      :aria-label="label"
      :placeholder="placeholder"
      class="rounded-sm border-2 border-border-input bg-bg px-4 py-4 box-border w-full resize-y text-text"
      :value="modelValue"
      @input="emit('update:modelValue', $event.target.value)"
    ></textarea>
    <p v-if="fieldError" class="m-0 text-sm text-danger" data-role="field-error">
      {{ fieldError }}
    </p>
    <div class="flex items-center justify-end gap-2">
      <span class="me-auto text-xs text-text-muted" data-role="counter"
        >{{ modelValue.length }}/{{ MAX_LENGTH }}</span
      >
      <BaseButton
        v-if="cancellable"
        variant="secondary"
        size="sm"
        data-action="cancel"
        :disabled="saving"
        @click="emit('cancel')"
      >
        취소
      </BaseButton>
      <BaseButton type="submit" size="sm" data-action="submit" :disabled="blank || saving">
        {{ submitLabel }}
      </BaseButton>
    </div>
  </form>
</template>
