<script setup>
// 카드 목록 "전체 / 내 카드" 탭 (WP-13a I8 AC10). 고른 값의 정본은 부모의 쿼리 scope('' = 전체, 'MINE')다.
// 목록은 기본 슬롯으로 받아 지금 탭의 패널 안에 둔다 (BoardTabs와 같은 방식). enabled가 거짓(비회원)이면 탭 없이 슬롯만 그린다.
// UX-17 시안 Cards: 제목(#title) → 알약 탭 → 찾기·거르기(#controls)가 한 묶음으로 줄바꿈된다. 역할·←→는 Reka Tabs가 맡는다.
// #controls 슬롯은 탭 줄과 패널 사이에 한 번만 그린다 (탭을 바꿔도 다시 만들지 않는다)
import { computed } from 'vue'
import { TabsContent, TabsList, TabsRoot, TabsTrigger } from 'reka-ui'

const props = defineProps({
  modelValue: { type: String, default: '' },
  enabled: { type: Boolean, default: true },
})
const emit = defineEmits(['change'])

const tabs = [
  { value: 'ALL', label: '전체', attrs: { 'data-scope': 'ALL' } },
  { value: 'MINE', label: '내 카드', attrs: { 'data-scope': 'MINE' } },
]
const current = computed(() => (props.modelValue === 'MINE' ? 'MINE' : 'ALL'))

function onPick(value) {
  emit('change', value === 'MINE' ? 'MINE' : '')
}
</script>

<template>
  <TabsRoot v-if="enabled" :model-value="current" @update:model-value="onPick">
    <div class="flex flex-wrap items-center gap-3 sm:gap-x-4">
      <slot name="title" />
      <TabsList aria-label="카드 범위" class="flex gap-0.5 rounded-full bg-field p-1">
        <TabsTrigger
          v-for="tab in tabs"
          :key="tab.value"
          :value="tab.value"
          v-bind="tab.attrs"
          class="min-h-11 cursor-pointer rounded-full border-0 bg-transparent px-4 text-sm font-semibold text-text transition-colors hover:bg-primary-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary motion-reduce:transition-none data-[state=active]:bg-ink data-[state=active]:text-bg sm:px-5"
        >
          {{ tab.label }}
        </TabsTrigger>
      </TabsList>
      <slot name="controls" />
    </div>
    <TabsContent
      v-for="tab in tabs"
      :key="tab.value"
      :value="tab.value"
      class="focus-visible:outline-2 focus-visible:outline-primary"
    >
      <slot />
    </TabsContent>
  </TabsRoot>
  <template v-else>
    <div class="flex flex-wrap items-center gap-3 sm:gap-x-4">
      <slot name="title" />
      <slot name="controls" />
    </div>
    <slot />
  </template>
</template>
