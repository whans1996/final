<script setup>
// 공통 탭 (F-29a AC11). Reka UI Tabs를 감싸 역할·aria·←/→ 키를 맡긴다.
// v2 글자 탭 (WP-12a AC18): 지금 탭은 잉크 글자 + 2px 잉크 밑줄 + 굵게, 나머지는 흐린 글자. 상자·바탕색 없음.
// 탭 내용은 item.value 이름의 슬롯으로 넣는다: <BaseTabs v-model="level" :items="..."><template #easy>…</template></BaseTabs>
// 탭 이름 칸을 바꾸려면 #trigger="{ item }" 슬롯을 쓴다 (없으면 item.label, CD-1a "내 수준" 배지)
// item.attrs는 탭 버튼에 그대로 붙는다 (예: { 'data-board': 'QNA' }, WP-12b AC23)
import { TabsContent, TabsIndicator, TabsList, TabsRoot, TabsTrigger } from 'reka-ui'

defineProps({
  items: { type: Array, required: true }, // [{ value, label, attrs? }]
  label: { type: String, default: undefined }, // tablist의 aria-label
  // UC-5 D4: true면 숨긴 탭 내용을 지우지 않고 남긴다 (다시 열 때 다시 불러오지 않게. 처음 그리는 시점은 쓰는 쪽이 정한다)
  keepMounted: { type: Boolean, default: false },
})

const model = defineModel({ type: String, required: true })
</script>

<template>
  <TabsRoot v-model="model" :unmount-on-hide="!keepMounted" class="flex flex-col gap-4">
    <TabsList
      :aria-label="label"
      class="relative flex gap-1 overflow-x-auto border-b border-border"
    >
      <TabsTrigger
        v-for="item in items"
        :key="item.value"
        :value="item.value"
        v-bind="item.attrs"
        class="-mb-px shrink-0 border-b-2 border-transparent px-3 py-2 text-sm font-normal text-text-muted transition-colors hover:text-text focus-visible:outline-2 focus-visible:outline-primary data-[state=active]:border-text data-[state=active]:font-bold data-[state=active]:text-text"
      >
        <slot name="trigger" :item="item">{{ item.label }}</slot>
      </TabsTrigger>
      <TabsIndicator class="hidden" />
    </TabsList>
    <TabsContent
      v-for="item in items"
      :key="item.value"
      :value="item.value"
      class="focus-visible:outline-2 focus-visible:outline-primary"
    >
      <slot :name="item.value" />
    </TabsContent>
  </TabsRoot>
</template>
