<script setup>
// FR-1a AC4 여정 막대. 방 네 개(한눈에 → 지도 → 배우기 → 말하기)와 지금 방, "다음 할 일" 한 줄(journeyNext 결과).
// 640px 이상은 화면 왼쪽 세로 막대(붙어 있음), 미만은 위쪽 가로 막대. 방을 옮겨도 샘플(?sample=1)·수준(?level=)은 유지한다
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { keepRoomQuery, roomLink } from '@/utils/codeLink'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 지금 방 키 */
  room: { type: String, default: 'OVERVIEW' },
  /** { label, to } (없으면 줄을 숨긴다) */
  nextAction: { type: Object, default: null },
})

const ROOMS = [
  { key: 'OVERVIEW', label: '한눈에', hint: '무엇을 만들었나' },
  { key: 'MAP', label: '지도', hint: '어디에 무엇이' },
  { key: 'LEARN', label: '배우기', hint: '흐름을 따라' },
  { key: 'TALK', label: '말하기', hint: '내 말로 설명' },
]
const route = useRoute()
// 방을 옮겨도 샘플·수준과 열린 서랍·이어 가던 대화는 그대로 (UC-5 AC6)
const items = computed(() => {
  const keep = keepRoomQuery(route.query)
  return ROOMS.map((r, i) => ({ ...r, no: i + 1, to: roomLink(props.analysisId, r.key, keep) }))
})
// "다음 할 일"이 이 분석 안을 가리키면 유지 쿼리(서랍·대화·수준)를 합친다. 목적지의 tab·stage 등이 이긴다 (PR #584 Codex)
const nextTo = computed(() => {
  const to = props.nextAction?.to
  const keep = keepRoomQuery(route.query)
  if (!to || !Object.keys(keep).length) return to
  const prefix = `/analyses/${props.analysisId}`
  const inside = (path) => path === prefix || path?.startsWith(`${prefix}/`)
  if (typeof to === 'string') {
    const url = new URL(to, 'http://local')
    if (!inside(url.pathname)) return to
    const query = { ...keep, ...Object.fromEntries(url.searchParams) }
    return url.hash ? { path: url.pathname, query, hash: url.hash } : { path: url.pathname, query }
  }
  if (!inside(to.path)) return to
  return { ...to, query: { ...keep, ...to.query } }
})
</script>

<template>
  <nav
    aria-label="분석 방"
    class="flex min-w-0 flex-col gap-3 sm:sticky sm:top-20 sm:self-start"
    data-role="journey-rail"
  >
    <ol class="m-0 flex list-none gap-1 overflow-x-auto p-0 sm:flex-col sm:overflow-visible">
      <li v-for="item in items" :key="item.key" class="shrink-0">
        <RouterLink
          :to="item.to"
          class="flex min-h-11 items-center gap-2 rounded-sm border-[1.5px] px-3 py-2 text-sm no-underline"
          :class="
            item.key === room
              ? 'border-ink bg-yel font-semibold text-on-yel shadow-sticker'
              : 'border-transparent text-text hover:border-border hover:bg-surface'
          "
          :aria-current="item.key === room ? 'page' : undefined"
          :data-room="item.key"
        >
          <span class="font-cute text-xs" aria-hidden="true">{{ item.no }}</span>
          <span class="flex flex-col">
            <span>{{ item.label }}</span>
            <span class="hidden text-xs font-normal opacity-75 sm:inline">{{ item.hint }}</span>
          </span>
        </RouterLink>
      </li>
    </ol>
    <p
      v-if="nextAction"
      class="m-0 flex flex-col gap-0.5 text-sm sm:border-t sm:border-border sm:pt-3"
      data-role="rail-next"
    >
      <span class="text-xs text-text-muted">다음 할 일</span>
      <RouterLink
        :to="nextTo"
        class="font-semibold"
        data-action="rail-next"
        data-e2e="next-action"
        :data-next="nextAction.kind"
        >{{ nextAction.label }}</RouterLink
      >
    </p>
  </nav>
</template>
