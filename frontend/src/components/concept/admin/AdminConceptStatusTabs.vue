<script setup>
// SC-20 관리자 카드 목록의 상태 탭 (F-13 AC13). 검수 대기·공개·숨김에는 상태별 개수(AC2)를 붙이고, 전체(ALL)는 개수 없이 둔다.
// NU-1h AC-H3 (시안 Q-Settings-Admin "개념 카드"): 연출은 하나 — 고른 탭 밑의 파란 길(끝에 빛 점)이 탭을 누르면 새 탭으로 미끄러진다.
// 처음 자리는 움직이지 않고 놓이며, 동작 줄이기면 미끄러지지 않고 바로 옮겨 간다. 탭 키보드·쿼리는 FilterTabs 그대로다.
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import FilterTabs from '@/components/common/FilterTabs.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { CONCEPT_STATUSES } from './labels'

const props = defineProps({
  /** 'DRAFT' | 'PUBLISHED' | 'HIDDEN' | 'ALL' */
  modelValue: { type: String, required: true },
  /** { DRAFT, PUBLISHED, HIDDEN } — 아직 못 받았으면 null */
  counts: { type: Object, default: null },
})

const emit = defineEmits(['update:modelValue'])

const TABS = [...CONCEPT_STATUSES, { value: 'ALL', label: '전체' }].map((t) => ({
  ...t,
  attrs: { 'data-status-tab': t.value },
}))

const root = ref(null)
const reduced = useReducedMotion()
const bar = ref({ left: 0, width: 0 })
// 처음 놓일 때는 미끄러지지 않는다 (누를 때만 움직인다)
const sliding = ref(false)

function measure() {
  const tab = root.value?.querySelector('[role="tab"][aria-selected="true"]')
  if (!tab) return
  const scroll = tab.parentElement?.scrollLeft ?? 0
  bar.value = { left: tab.offsetLeft - scroll, width: tab.offsetWidth }
}

watch(
  () => props.modelValue,
  async () => {
    sliding.value = true
    await nextTick()
    measure()
  },
)
// 개수가 늦게 오면 탭 폭이 바뀐다 → 자리만 다시 잰다
watch(
  () => props.counts,
  async () => {
    await nextTick()
    measure()
  },
)

// 좁은 화면에서 탭 줄이 가로로 스크롤되면 길도 바로(미끄러지지 않고) 따라간다
function onTabsScroll() {
  sliding.value = false
  measure()
}
let tablist = null

onMounted(() => {
  measure()
  window.addEventListener('resize', measure)
  tablist = root.value?.querySelector('[role="tablist"]') ?? null
  tablist?.addEventListener('scroll', onTabsScroll, { passive: true })
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', measure)
  tablist?.removeEventListener('scroll', onTabsScroll)
  tablist = null
})

const barStyle = () => ({
  width: `${bar.value.width}px`,
  transform: `translateX(${bar.value.left}px)`,
  transition:
    sliding.value && !reduced.value
      ? 'transform 0.45s var(--vn-ease), width 0.45s var(--vn-ease)'
      : 'none',
})
</script>

<template>
  <!-- UC-9 U7: 패널 없이 목록 쿼리만 바꾸는 탭이라 FilterTabs(←→·Home·End) -->
  <!-- 고른 탭은 파란 길이 밑줄을 대신하므로 FilterTabs의 잉크 밑줄은 이 탭에서만 투명하게 둔다 (밑줄이 둘로 겹치지 않게) -->
  <div ref="root" class="relative mt-5 [&_[role=tab][aria-selected=true]]:border-transparent">
    <FilterTabs
      :items="TABS"
      :model-value="modelValue"
      label="카드 상태"
      @update:model-value="emit('update:modelValue', $event)"
    >
      <template #item="{ item }">
        {{ item.label }}
        <small
          v-if="counts && item.value !== 'ALL'"
          class="font-num text-xs font-bold text-text-muted"
          data-count
          >{{ counts[item.value] ?? 0 }}</small
        >
      </template>
    </FilterTabs>
    <!-- 고른 탭 밑의 파란 길 (장식) -->
    <span
      class="pointer-events-none absolute bottom-0 left-0 h-[3px] rounded-full bg-evidence"
      :style="barStyle()"
      aria-hidden="true"
      data-role="status-tab-path"
    >
      <span class="absolute -top-[3px] -right-[3px] size-[9px] rounded-full bg-path-glow" />
    </span>
  </div>
</template>
