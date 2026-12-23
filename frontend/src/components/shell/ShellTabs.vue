<script setup>
// 헤더 아래 탭 줄 (UX-17 → UX-18): 묶음의 화면들이나 분석 방 네 개(JourneyRail)를 옮겨 다닌다. 지금 탭 밑에 주황 차선이 깔린다.
// 목록은 utils/navItems.js shellTabs(). 좁으면 옆으로 밀리고, 지금 탭이 보이게 맞춘다
import { nextTick, onMounted, useTemplateRef, watch } from 'vue'
import { RouterLink } from 'vue-router'

const props = defineProps({
  /** `[{ label, to, attrs? }]` */
  items: { type: Array, required: true },
  label: { type: String, required: true },
  /** 지금 탭의 순서 (없으면 -1) */
  active: { type: Number, default: -1 },
})
const row = useTemplateRef('row')

async function showCurrent() {
  await nextTick()
  const el = row.value
  const now = el?.querySelector('[aria-current=page]')
  if (now) el.scrollLeft = now.offsetLeft - (el.clientWidth - now.offsetWidth) / 2
}
onMounted(showCurrent)
watch(() => props.active, showCurrent)
</script>

<template>
  <nav :aria-label="label" class="min-w-0">
    <ul
      ref="row"
      class="relative m-0 flex list-none gap-1 overflow-x-auto p-0 [scrollbar-width:none]"
    >
      <li v-for="(item, i) in items" :key="item.label" class="shrink-0">
        <RouterLink
          :to="item.to"
          v-bind="item.attrs"
          :aria-current="i === active ? 'page' : undefined"
          class="lane-mark flex min-h-12 items-center rounded-sm px-3 text-[15px] font-bold whitespace-nowrap text-text-muted no-underline hover:text-text focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary aria-[current=page]:text-text sm:px-4 sm:text-base"
        >
          {{ item.label }}
        </RouterLink>
      </li>
    </ul>
  </nav>
</template>
