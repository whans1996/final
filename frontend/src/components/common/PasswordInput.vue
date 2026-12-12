<script setup>
// 보기 버튼이 붙은 비밀번호 입력 (WP-13b AC1 U17·AC2). FormField 슬롯 값을 그대로 받는다:
//   <FormField label="비밀번호" v-slot="{ id, describedBy, invalid }">
//     <PasswordInput :id="id" v-model="pw" name="password" autocomplete="new-password" :described-by="describedBy" :invalid="invalid" />
//   </FormField>
import { ref } from 'vue'
import { Eye, EyeOff } from 'lucide-vue-next'

defineProps({
  id: { type: String, required: true },
  name: { type: String, required: true },
  autocomplete: { type: String, default: 'current-password' },
  describedBy: { type: String, default: undefined },
  invalid: { type: String, default: undefined },
  readonly: { type: Boolean, default: false },
})

const model = defineModel({ type: String, default: '' })
const visible = ref(false)
</script>

<template>
  <div class="relative flex">
    <input
      :id="id"
      v-model="model"
      :name="name"
      :type="visible ? 'text' : 'password'"
      :autocomplete="autocomplete"
      :readonly="readonly"
      autocapitalize="off"
      spellcheck="false"
      :aria-describedby="describedBy"
      :aria-invalid="invalid"
      class="w-full rounded-sm border border-border bg-surface py-2 ps-3 pe-11 text-text aria-invalid:border-danger"
    />
    <button
      type="button"
      data-action="toggle-password"
      :aria-controls="id"
      :aria-pressed="visible ? 'true' : 'false'"
      :aria-label="visible ? '비밀번호 숨기기' : '비밀번호 보기'"
      class="absolute inset-y-0 end-0 inline-flex w-10 items-center justify-center rounded-sm text-text-muted hover:text-text focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary"
      @click="visible = !visible"
    >
      <EyeOff v-if="visible" :size="18" aria-hidden="true" />
      <Eye v-else :size="18" aria-hidden="true" />
    </button>
  </div>
</template>
