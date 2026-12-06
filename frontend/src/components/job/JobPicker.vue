<script setup>
// 직무 고르기 (WP-8 AC21·AC23). 6개 직무를 선으로 나눈 행 목록으로 보인다. 행마다 이름·세분류·한 줄 설명.
// - mode "radio"(설정 SC-19): 라디오 행 + "정하지 않음". v-model은 직무 코드, 정하지 않음은 null
// - mode "action"(대시보드 빈 상태): 행 버튼. 누르면 pick(code)을 내보낸다 (부모가 바로 저장한다)
// 행에 덧붙일 내용(추천 배지·학습 수)은 #meta="{ job }" 슬롯으로 받는다
import RowItem from '@/components/common/RowItem.vue'

const props = defineProps({
  /** [{ code, name, subClass?, description? }] (GET /api/jobs, 추천이면 추천 순서) */
  jobs: { type: Array, required: true },
  modelValue: { type: String, default: null },
  mode: { type: String, default: 'radio', validator: (v) => ['radio', 'action'].includes(v) },
  /** 라디오 그룹 이름 */
  name: { type: String, default: 'desiredJob' },
  disabled: { type: Boolean, default: false },
})

const emit = defineEmits(['update:modelValue', 'pick'])

function choose(code) {
  if (props.disabled) return
  emit('update:modelValue', code || null)
}
</script>

<template>
  <ul class="m-0 list-none border-t border-border p-0">
    <template v-if="mode === 'action'">
      <RowItem
        v-for="job in jobs"
        :key="job.code"
        as="button"
        :disabled="disabled"
        :data-job-option="job.code"
        @click="emit('pick', job.code)"
      >
        <span class="flex flex-wrap items-baseline gap-x-2 gap-y-1">
          <strong>{{ job.name }}</strong>
          <span v-if="job.subClass" class="text-sm text-text-muted">{{ job.subClass }}</span>
          <slot name="meta" :job="job" />
        </span>
        <span v-if="job.description" class="block text-sm text-text-muted">{{
          job.description
        }}</span>
      </RowItem>
    </template>
    <template v-else>
      <RowItem
        v-for="job in [...jobs, { code: '', name: '정하지 않음' }]"
        :key="job.code"
        as="label"
        class="cursor-pointer hover:bg-primary-soft"
        :selected="(modelValue ?? '') === job.code"
        :data-job-option="job.code"
      >
        <span class="grid grid-cols-[auto_1fr] items-baseline gap-x-2">
          <input
            type="radio"
            :name="name"
            :value="job.code"
            :checked="(modelValue ?? '') === job.code"
            :disabled="disabled"
            class="row-span-2 self-center accent-primary"
            @change="choose(job.code)"
          />
          <span class="flex flex-wrap items-baseline gap-x-2 gap-y-1">
            <strong>{{ job.name }}</strong>
            <span v-if="job.subClass" class="text-sm font-normal text-text-muted">{{
              job.subClass
            }}</span>
            <slot name="meta" :job="job" />
          </span>
          <span v-if="job.description" class="text-sm font-normal text-text-muted">{{
            job.description
          }}</span>
        </span>
      </RowItem>
    </template>
  </ul>
</template>
