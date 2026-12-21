<script setup>
// UX-8 AC24 흐름 목록 한 행: 번호 · 이름 · 한 줄 · `METHOD 경로`(작게) · 4단계 점 · "이어서 →".
// AC34: 이름이 비었으면 경로를 이름 자리에, 근거가 약한 흐름(grounded=false)은 "추정" 배지.
import { computed } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FlowStageDots from './FlowStageDots.vue'
import { continueLabel, flowTitle } from './flowStages'

const props = defineProps({
  unit: { type: Object, required: true },
  readOnly: { type: Boolean, default: false },
})
const emit = defineEmits(['open'])

const title = computed(() => flowTitle(props.unit))
// FR-1d AC48: 내가 고른 코드로 만든 단원은 METHOD 대신 고른 코드 경로만
const custom = computed(() => props.unit.source === 'CUSTOM')
const route = computed(() =>
  custom.value
    ? (props.unit.path ?? '')
    : `${props.unit.method ?? ''} ${props.unit.path ?? ''}`.trim(),
)
const label = computed(() => (props.readOnly ? '읽어 보기' : continueLabel(props.unit)))
</script>

<template>
  <li
    class="flex min-w-0 flex-col gap-2 border-b border-border py-3 last:border-b-0 sm:flex-row sm:items-center sm:gap-4"
    :data-flow-unit="unit.id"
  >
    <span
      class="grid size-8 shrink-0 place-items-center rounded-full bg-surface-2 font-num text-sm font-bold"
      aria-hidden="true"
      >{{ unit.no }}</span
    >
    <div class="flex min-w-0 flex-1 flex-col gap-0.5">
      <p class="m-0 flex flex-wrap items-center gap-2 font-semibold wrap-anywhere">
        <span class="sr-only">{{ unit.no }}.</span>
        <span data-field="flow-title">{{ title }}</span>
        <BaseBadge v-if="custom" tone="info" data-badge="custom">내가 고른 코드</BaseBadge>
        <BaseBadge v-if="unit.status === 'PENDING'" tone="neutral" data-badge="building"
          >만드는 중</BaseBadge
        >
        <BaseBadge v-if="unit.grounded === false" tone="neutral" data-badge="guess">추정</BaseBadge>
      </p>
      <p v-if="unit.oneLine" class="m-0 text-sm wrap-anywhere text-text-muted">
        {{ unit.oneLine }}
      </p>
      <p
        v-if="route && route !== title"
        class="m-0 font-mono text-xs wrap-anywhere text-text-muted"
        data-field="flow-route"
      >
        {{ route }}
      </p>
      <FlowStageDots class="mt-1" :progress="unit.progress" :read-only="readOnly" />
    </div>
    <BaseButton
      size="sm"
      :variant="unit.nextStage === 'DONE' ? 'secondary' : 'primary'"
      class="shrink-0 self-start sm:self-center"
      data-action="open-flow-unit"
      :aria-label="`${title} ${label}`"
      @click="emit('open', unit)"
    >
      {{ label }} →
    </BaseButton>
  </li>
</template>
