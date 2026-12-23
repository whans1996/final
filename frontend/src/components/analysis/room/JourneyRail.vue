<script setup>
// FR-1a AC4 분석 방 네 개(한눈에 → 지도 → 배우기 → 말하기)와 "다음 할 일"(journeyNext 결과).
// UX-17: 회원 셸에서는 헤더 가운데 알약 탭 자리로 올라간다(RoomLayout의 Teleport). 방을 옮겨도 샘플(?sample=1)·수준(?level=)은 유지한다
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import ShellTabs from '@/components/shell/ShellTabs.vue'
import { keepRoomQuery, roomLink } from '@/utils/codeLink'
import { nextActionTo } from './nextActionTo'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 지금 방 키 */
  room: { type: String, default: 'OVERVIEW' },
  /** { label, to } (없으면 줄을 숨긴다) */
  nextAction: { type: Object, default: null },
  /** 흐름 단원 안: 분석 머리 줄에 작은 글자 링크로 (헤더 가운데는 4단계가 쓴다) */
  compact: { type: Boolean, default: false },
})

const ROOMS = [
  { key: 'OVERVIEW', label: '한눈에' },
  { key: 'MAP', label: '지도' },
  { key: 'LEARN', label: '배우기' },
  { key: 'TALK', label: '말하기' },
]
const route = useRoute()
// 방을 옮겨도 샘플·수준과 열린 서랍·이어 가던 대화는 그대로 (UC-5 AC6)
const items = computed(() => {
  const keep = keepRoomQuery(route.query)
  return ROOMS.map((r) => ({
    ...r,
    to: roomLink(props.analysisId, r.key, keep),
    attrs: { 'data-room': r.key },
  }))
})
const nextTo = computed(() => nextActionTo(props.nextAction?.to, props.analysisId, route.query))
</script>

<template>
  <div class="flex min-w-0 flex-1 items-center gap-3" data-role="journey-rail">
    <nav v-if="compact" aria-label="분석 방" class="min-w-0">
      <ul class="m-0 flex list-none items-center p-0">
        <li v-for="item in items" :key="item.key">
          <RouterLink
            :to="item.to"
            v-bind="item.attrs"
            :aria-current="item.key === room ? 'page' : undefined"
            class="flex min-h-11 items-center rounded-full px-[clamp(5px,2.6vw,10px)] text-sm font-semibold whitespace-nowrap text-text-muted no-underline hover:bg-surface hover:text-text focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary aria-[current=page]:text-text aria-[current=page]:underline aria-[current=page]:decoration-way aria-[current=page]:decoration-3 aria-[current=page]:underline-offset-8 sm:px-3"
          >
            {{ item.label }}
          </RouterLink>
        </li>
      </ul>
    </nav>
    <ShellTabs
      v-else
      :items="items"
      :active="items.findIndex((item) => item.key === room)"
      label="분석 방"
    />
    <!-- 다음 할 일: 넓은 화면은 헤더 오른쪽에 늘 떠 있고, 좁으면 방 머리에 한 줄(RoomLayout)로 보인다 -->
    <RouterLink
      v-if="nextAction"
      :to="nextTo"
      class="hidden min-h-11 max-w-72 shrink-0 items-center rounded-full bg-way-soft px-4.5 text-sm font-bold text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary min-[68.75rem]:flex"
      data-action="rail-next"
      data-e2e="next-action"
      :data-next="nextAction.kind"
      ><span class="sr-only">다음 할 일: </span
      ><span class="truncate">{{ nextAction.label }}</span></RouterLink
    >
  </div>
</template>
