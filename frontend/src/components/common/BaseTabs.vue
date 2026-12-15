<script setup>
// 공통 탭 (F-29a AC11). Reka UI Tabs를 감싸 역할·aria·←/→ 키를 맡긴다.
// v2 글자 탭 (WP-12a AC18): 지금 탭은 잉크 글자 + 2px 잉크 밑줄 + 굵게, 나머지는 흐린 글자. 상자·바탕색 없음.
// 탭 내용은 item.value 이름의 슬롯으로 넣는다: <BaseTabs v-model="level" :items="..."><template #easy>…</template></BaseTabs>
// 탭 이름 칸을 바꾸려면 #trigger="{ item }" 슬롯을 쓴다 (없으면 item.label, CD-1a "내 수준" 배지)
// item.attrs는 탭 버튼에 그대로 붙는다 (예: { 'data-board': 'QNA' }, WP-12b AC23)
// bar(NU-1e AC-E1, 분석 상세): 탭 줄이 헤더 아래에 붙고(sticky) 지금 탭은 파란 길 밑줄 3px이며, #end 슬롯을 줄 오른쪽에 둔다
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { TabsContent, TabsIndicator, TabsList, TabsRoot, TabsTrigger } from 'reka-ui'

const props = defineProps({
  items: { type: Array, required: true }, // [{ value, label, attrs? }]
  label: { type: String, default: undefined }, // tablist의 aria-label
  // UC-5 D4: true면 숨긴 탭 내용을 지우지 않고 남긴다 (다시 열 때 다시 불러오지 않게. 처음 그리는 시점은 쓰는 쪽이 정한다)
  keepMounted: { type: Boolean, default: false },
  bar: { type: Boolean, default: false },
})

const model = defineModel({ type: String, required: true })

// UC-5 D9: 탭 줄이 넘치면 더 있는 쪽 끝을 흐리게 덮어 옆으로 밀 수 있음을 알린다
const listRef = ref(null)
const fadeStart = ref(false)
const fadeEnd = ref(false)
let observer = null

function listEl() {
  return listRef.value?.$el ?? null
}

function updateFade() {
  const el = listEl()
  if (!el) return
  fadeStart.value = el.scrollLeft > 1
  fadeEnd.value = el.scrollLeft + el.clientWidth < el.scrollWidth - 1
}

onMounted(() => {
  updateFade()
  if (typeof ResizeObserver !== 'undefined' && listEl()) {
    observer = new ResizeObserver(updateFade)
    observer.observe(listEl())
  }
})
onBeforeUnmount(() => observer?.disconnect())
watch(() => props.items.length, updateFade, { flush: 'post' })
</script>

<template>
  <TabsRoot v-model="model" :unmount-on-hide="!keepMounted" class="flex flex-col gap-4">
    <div
      :class="
        bar
          ? 'sticky top-14 z-20 -mx-1 flex items-end gap-4 border-b border-border bg-bg px-1'
          : undefined
      "
      :data-tabs-bar="bar ? '' : undefined"
    >
      <div class="relative min-w-0" :class="{ 'flex-1': bar }">
        <TabsList
          ref="listRef"
          :aria-label="label"
          class="relative flex gap-1 overflow-x-auto overflow-y-hidden"
          :class="bar ? '' : 'border-b border-border'"
          @scroll.passive="updateFade"
        >
          <TabsTrigger
            v-for="item in items"
            :key="item.value"
            :value="item.value"
            v-bind="item.attrs"
            class="shrink-0 border-transparent font-normal text-text-muted transition-colors hover:text-text focus-visible:outline-2 focus-visible:outline-primary data-[state=active]:font-bold data-[state=active]:text-text"
            :class="
              bar
                ? 'min-h-12 border-b-[3px] px-3.5 text-base data-[state=active]:border-primary'
                : '-mb-px border-b-2 px-3 py-2 text-sm data-[state=active]:border-text'
            "
          >
            <slot name="trigger" :item="item">{{ item.label }}</slot>
          </TabsTrigger>
          <TabsIndicator class="hidden" />
        </TabsList>
        <span
          v-if="fadeStart"
          aria-hidden="true"
          class="pointer-events-none absolute inset-y-0 left-0 w-6 bg-linear-to-r from-bg to-transparent"
          data-tabs-fade="start"
        />
        <span
          v-if="fadeEnd"
          aria-hidden="true"
          class="pointer-events-none absolute inset-y-0 right-0 w-6 bg-linear-to-l from-bg to-transparent"
          data-tabs-fade="end"
        />
      </div>
      <div v-if="bar && $slots.end" class="mb-2 hidden shrink-0 sm:block"><slot name="end" /></div>
    </div>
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
