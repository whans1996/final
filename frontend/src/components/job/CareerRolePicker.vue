<script setup>
// 채용 직무 고르기 (UX-7 AC81·AC84). 백엔드·프론트엔드·풀스택·데이터·아직 모름 5개를 라디오 행으로 보인다.
// v-model은 직무 값(BACKEND 등), 고르지 않았으면 null. 설정(희망 직무 절)과 대시보드 시작 안내 1단계가 같이 쓴다
import RowItem from '@/components/common/RowItem.vue'
import { CAREER_ROLES } from '@/components/job/careerRoles'

const props = defineProps({
  modelValue: { type: String, default: null },
  /** 라디오 그룹 이름 (한 화면에 둘이면 다르게) */
  name: { type: String, default: 'careerRole' },
  disabled: { type: Boolean, default: false },
})

const emit = defineEmits(['update:modelValue'])

function choose(value) {
  if (props.disabled) return
  emit('update:modelValue', value)
}
</script>

<template>
  <ul class="m-0 list-none border-t border-border p-0">
    <RowItem
      v-for="role in CAREER_ROLES"
      :key="role.value"
      as="label"
      class="cursor-pointer hover:bg-primary-soft"
      :selected="modelValue === role.value"
      :data-job-option="role.value"
    >
      <span class="grid grid-cols-[auto_1fr] items-baseline gap-x-2">
        <input
          type="radio"
          :name="name"
          :value="role.value"
          :checked="modelValue === role.value"
          :disabled="disabled"
          class="row-span-2 self-center accent-primary"
          @change="choose(role.value)"
        />
        <strong>{{ role.label }}</strong>
        <span class="text-sm font-normal text-text-muted">{{ role.description }}</span>
      </span>
    </RowItem>
  </ul>
</template>
