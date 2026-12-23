<script setup>
// UX-8 AC24 흐름 목록 한 행: 번호 · 이름 · 한 줄 · `METHOD 경로`(작게) · 4단계 점 · 이어서 버튼.
// UX-18: 카드 대신 줄로 두고, 앞의 표지판이 설명할 수 있으면 !, 아직이면 ?다. 지금 이어 갈 흐름의 큰 버튼은 위(FlowUnitHome)에 있다.
// AC34: 이름이 비었으면 경로를 이름 자리에, 근거가 약한 흐름(grounded=false)은 "추정" 배지.
import { computed } from 'vue'
import { ArrowRight } from 'lucide-vue-next'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import InlineCode from '@/components/common/InlineCode.vue'
import WaySign from '@/components/way/WaySign.vue'
import FlowStageDots from './FlowStageDots.vue'
import { continueLabel, flowTitle } from './flowStages'

const props = defineProps({
  unit: { type: Object, required: true },
  readOnly: { type: Boolean, default: false },
  /** 다음 추천 흐름 (FR-1d AC41) */
  next: { type: Boolean, default: false },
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
    class="grid min-w-0 items-center gap-x-8 gap-y-3 border-t-2 border-border py-4 last:border-b-2"
    :class="
      readOnly
        ? 'sm:grid-cols-[minmax(0,1fr)_auto]'
        : 'lg:grid-cols-[minmax(0,1.5fr)_minmax(15rem,1fr)_10.5rem]'
    "
    :data-flow-unit="unit.id"
    :data-next="next ? 'true' : undefined"
  >
    <div class="flex min-w-0 items-center gap-4">
      <WaySign v-if="!readOnly" :known="unit.progress?.explained === true" :size="40" />
      <div class="flex min-w-0 flex-col gap-0.5">
        <p class="m-0 flex flex-wrap items-center gap-2 text-base leading-snug font-bold">
          <span class="sr-only">{{ unit.no }}.</span>
          <span class="tracking-[-0.02em] wrap-anywhere" data-field="flow-title">{{ title }}</span>
          <BaseBadge v-if="custom" tone="info" data-badge="custom">내가 고른 코드</BaseBadge>
          <BaseBadge v-if="unit.status === 'PENDING'" tone="neutral" data-badge="building"
            >만드는 중</BaseBadge
          >
          <BaseBadge v-if="unit.grounded === false" tone="neutral" data-badge="guess"
            >추정</BaseBadge
          >
        </p>
        <p v-if="unit.oneLine" class="m-0 text-xs wrap-anywhere text-text-muted">
          <InlineCode :text="unit.oneLine" />
        </p>
        <p
          v-if="route && route !== title"
          class="m-0 font-mono text-xs wrap-anywhere text-text-muted"
          data-field="flow-route"
        >
          {{ route }}
        </p>
      </div>
    </div>
    <!-- 비회원·남의 분석은 읽기 한 단계뿐이라 점 하나만 남는다: 진행 표시를 그리지 않는다 -->
    <FlowStageDots v-if="!readOnly" :progress="unit.progress" :now="next" />
    <BaseButton
      variant="secondary"
      size="sm"
      class="w-full"
      data-action="open-flow-unit"
      :aria-label="`${title} ${label}`"
      @click="emit('open', unit)"
    >
      {{ label }}
      <ArrowRight class="size-4 shrink-0" aria-hidden="true" />
    </BaseButton>
  </li>
</template>
