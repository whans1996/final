<script setup>
// 공통 탭 (F-29a AC11). Reka UI Tabs를 감싸 역할·aria·←/→ 키를 맡긴다.
// UX-17 시안 알약 묶음: 한 칸 바탕(field) 안에서 지금 탭만 잉크 바탕이다 (FilterTabs·ShellTabs·SectionTabs와 같은 모양).
// 탭 내용은 item.value 이름의 슬롯으로 넣는다: <BaseTabs v-model="level" :items="..."><template #easy>…</template></BaseTabs>
// 탭 이름 칸을 바꾸려면 #trigger="{ item }" 슬롯을 쓴다 (없으면 item.label, CD-1a "내 수준" 배지)
// item.attrs는 탭 버튼에 그대로 붙는다 (예: { 'data-board': 'QNA' }, WP-12b AC23)
// bar(NU-1e AC-E1, 분석 상세): 탭 줄이 헤더 아래에 붙고(sticky) #end 슬롯을 줄 오른쪽에 둔다
// fill(UX-17 AC36, 옆 서랍): 높이가 정해진 flex 세로 상자 안에서 탭 줄은 위에 고정하고 고른 내용이 남은 높이를 채워 혼자 스크롤한다.
//   #end 슬롯은 탭 줄 오른쪽 끝에 늘 보인다
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { TabsContent, TabsIndicator, TabsList, TabsRoot, TabsTrigger } from 'reka-ui'

const props = defineProps({
  items: { type: Array, required: true }, // [{ value, label, attrs? }]
  label: { type: String, default: undefined }, // tablist의 aria-label
  // UC-5 D4: true면 숨긴 탭 내용을 지우지 않고 남긴다 (다시 열 때 다시 불러오지 않게. 처음 그리는 시점은 쓰는 쪽이 정한다)
  keepMounted: { type: Boolean, default: false },
  bar: { type: Boolean, default: false },
  fill: { type: Boolean, default: false },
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
  <TabsRoot
    v-model="model"
    :unmount-on-hide="!keepMounted"
    class="flex flex-col"
    :class="fill ? 'min-h-0 flex-1' : 'gap-4'"
  >
    <div
      :class="{
        'sticky top-16 z-20 -mx-1 flex items-center gap-4 bg-bg px-1 py-2': bar,
        'flex shrink-0 items-center gap-2 border-b border-border px-4 py-2.5': fill,
      }"
      :data-tabs-fill="fill ? '' : undefined"
      :data-tabs-bar="bar ? '' : undefined"
    >
      <div class="relative min-w-0" :class="{ 'flex-1': bar || fill }">
        <TabsList
          ref="listRef"
          :aria-label="label"
          class="relative flex w-max max-w-full gap-0.5 overflow-x-auto overflow-y-hidden rounded-full bg-field p-1 [scrollbar-width:none]"
          @scroll.passive="updateFade"
        >
          <TabsTrigger
            v-for="item in items"
            :key="item.value"
            :value="item.value"
            v-bind="item.attrs"
            class="min-h-11 shrink-0 rounded-full border-0 px-4 text-sm font-semibold text-text transition-colors hover:bg-primary-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary data-[state=active]:bg-ink data-[state=active]:text-bg sm:px-5"
          >
            <slot name="trigger" :item="item">{{ item.label }}</slot>
          </TabsTrigger>
          <TabsIndicator class="hidden" />
        </TabsList>
        <span
          v-if="fadeStart"
          aria-hidden="true"
          class="pointer-events-none absolute inset-y-0 left-0 w-8 rounded-l-full bg-linear-to-r from-field to-transparent"
          data-tabs-fade="start"
        />
        <span
          v-if="fadeEnd"
          aria-hidden="true"
          class="pointer-events-none absolute inset-y-0 right-0 w-8 rounded-r-full bg-linear-to-l from-field to-transparent"
          data-tabs-fade="end"
        />
      </div>
      <div v-if="bar && $slots.end" class="mb-2 hidden shrink-0 sm:block"><slot name="end" /></div>
      <div v-if="fill && $slots.end" class="shrink-0"><slot name="end" /></div>
    </div>
    <TabsContent
      v-for="item in items"
      :key="item.value"
      :value="item.value"
      class="focus-visible:outline-2 focus-visible:outline-primary"
      :class="{ 'min-h-0 flex-1 overflow-y-auto focus-visible:-outline-offset-2': fill }"
    >
      <slot :name="item.value" />
    </TabsContent>
  </TabsRoot>
</template>
