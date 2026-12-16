<script setup>
// 카드 목록 "전체 / 내 카드" 탭 (WP-13a I8 AC10). 고른 값의 정본은 부모의 쿼리 scope('' = 전체, 'MINE')다.
// 목록은 기본 슬롯으로 받아 지금 탭의 패널 안에 둔다 (BoardTabs와 같은 방식). enabled가 거짓(비회원)이면 탭 없이 슬롯만 그린다.
// NU-1f AC-F1 (시안 Q-Learn .q-tl): 48px 글자 탭, 지금 탭은 잉크 굵은 글자 + 3px 파란 밑줄. 역할·←→는 Reka Tabs가 맡는다.
// #controls 슬롯(검색·거르기 줄)은 탭 줄과 패널 사이에 한 번만 그린다 (탭을 바꿔도 다시 만들지 않는다)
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
  <TabsRoot v-if="enabled" class="mt-4" :model-value="current" @update:model-value="onPick">
    <TabsList aria-label="카드 범위" class="flex gap-0.5 border-b border-border">
      <TabsTrigger
        v-for="tab in tabs"
        :key="tab.value"
        :value="tab.value"
        v-bind="tab.attrs"
        class="-mb-px min-h-12 cursor-pointer border-b-[3px] border-transparent px-[18px] text-base text-text-muted transition-colors hover:text-text focus-visible:outline-2 focus-visible:outline-primary motion-reduce:transition-none data-[state=active]:border-primary data-[state=active]:font-bold data-[state=active]:text-text"
      >
        {{ tab.label }}
      </TabsTrigger>
    </TabsList>
    <slot name="controls" />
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
    <slot name="controls" />
    <slot />
  </template>
</template>
