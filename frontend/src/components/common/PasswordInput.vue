<script setup>
// 보기 버튼이 붙은 비밀번호 입력 (WP-13b AC1 U17·AC2). FormField 슬롯 값을 그대로 받는다:
//   <FormField label="비밀번호" v-slot="{ id, describedBy, invalid }">
//     <PasswordInput :id="id" v-model="pw" name="password" autocomplete="new-password" :described-by="describedBy" :invalid="invalid" />
//   </FormField>
// 모양은 물음길 Q-Account 보드(NU-1h AC-H2): 48px 칸, 1.5px 선, 오른쪽 안에 44px 보기 버튼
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
      class="h-12 w-full rounded-sm border-[1.5px] border-border-input bg-surface ps-3.5 pe-14 text-base text-text read-only:bg-surface-2 focus-visible:border-primary focus-visible:outline-3 focus-visible:outline-offset-1 focus-visible:outline-primary aria-invalid:border-danger"
    />
    <button
      type="button"
      data-action="toggle-password"
      :aria-controls="id"
      :aria-pressed="visible ? 'true' : 'false'"
      :aria-label="visible ? '비밀번호 숨기기' : '비밀번호 보기'"
      class="absolute end-0.5 top-0.5 inline-flex size-11 items-center justify-center rounded-sm text-text-muted hover:text-text focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary"
      @click="visible = !visible"
    >
      <EyeOff v-if="visible" :size="20" aria-hidden="true" />
      <Eye v-else :size="20" aria-hidden="true" />
    </button>
  </div>
</template>
