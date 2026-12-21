<script setup>
// FR-1b AC21·AC22 말풍선 도움말을 띄우는 곳 (회원 셸에 하나). 화면이 바뀌면 그 화면의 `data-coach` 자리를 찾는다.
// - 3질문을 마친(건너뛴) 회원만, "그만 보기"를 안 눌렀을 때만 (useCoachMarks.active)
// - 핵심 4개를 다 보기 전: 화면에 있는 핵심 자리 중 안 본 첫 것. 대시보드에 자리가 없는 핵심 key는 본 것으로 넘긴다
// - 핵심 4개를 본 뒤: 그 화면의 핵심 밖 자리 중 안 본 첫 것 하나만, 뜨자마자 본 것으로 남긴다 (한 번만, AC22)
import { onBeforeUnmount, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import CoachMark from './CoachMark.vue'
import { CORE_COACHES, CORE_KEYS, coachText } from './coachMarks'
import { useCoachMarks } from './useCoachMarks'

const props = defineProps({
  /** 화면이 그려질 때까지 자리를 찾는 횟수와 간격 (테스트는 짧게) */
  tries: { type: Number, default: 8 },
  interval: { type: Number, default: 350 },
})

const route = useRoute()
const coach = useCoachMarks()
const current = ref(null) // { key, el, title, text, step, total }
let timer = null
let dismissedHere = false

function targets() {
  if (typeof document === 'undefined') return []
  return [...document.querySelectorAll('[data-coach]')].filter(
    (el) => el.isConnected && !el.closest('[hidden]') && !el.closest('[data-coach-bubble]'),
  )
}

/** 지금 띄울 말풍선. 없으면 null */
function pick() {
  if (!coach.active.value || dismissedHere) return null
  const els = targets()
  const byKey = new Map(els.map((el) => [el.dataset.coach, el]))
  if (!coach.coreDone.value) {
    const index = CORE_COACHES.findIndex((c) => !coach.isSeen(c.key) && byKey.has(c.key))
    if (index < 0) return null
    const c = CORE_COACHES[index]
    return {
      key: c.key,
      el: byKey.get(c.key),
      title: c.title,
      text: c.text,
      step: index + 1,
      total: CORE_KEYS.length,
    }
  }
  for (const el of els) {
    const key = el.dataset.coach
    if (CORE_KEYS.includes(key) || coach.isSeen(key)) continue
    const t = coachText(key, el)
    if (t) return { key, el, title: t.title, text: t.text, step: 0, total: 0 }
  }
  return null
}

/** 대시보드에서 핵심 자리가 없는 key는 본 것으로 넘긴다 (안 그러면 핵심이 끝나지 않아 화면 말풍선이 영영 안 뜬다) */
function skipMissingCore() {
  if (route.name !== 'dashboard' || coach.coreDone.value) return false
  const present = new Set(targets().map((el) => el.dataset.coach))
  const missing = CORE_KEYS.filter((k) => !coach.isSeen(k) && !present.has(k))
  const unseenPresent = CORE_KEYS.some((k) => !coach.isSeen(k) && present.has(k))
  if (missing.length && !unseenPresent) {
    coach.markSeen(missing)
    return true
  }
  return false
}

function show() {
  const next = pick()
  current.value = next
  if (next && next.step === 0) coach.markSeen(next.key)
  return next
}

function scan(left) {
  clearTimeout(timer)
  if (show()) return
  if (skipMissingCore() && show()) return
  if (left > 1) timer = setTimeout(() => scan(left - 1), props.interval)
}

async function start() {
  current.value = null
  dismissedHere = false
  await coach.load()
  scan(props.tries)
}

watch(() => route.fullPath, start, { immediate: true })
onBeforeUnmount(() => clearTimeout(timer))

async function onNext() {
  const key = current.value?.key
  current.value = null
  await coach.markSeen(key)
  scan(props.tries)
}

function onGo() {
  const { key, el } = current.value ?? {}
  current.value = null
  coach.markSeen(key)
  const link = el?.matches?.('a,button') ? el : el?.querySelector?.('a,button')
  link?.click()
}

function onClose() {
  const key = current.value?.key
  current.value = null
  dismissedHere = true
  if (key) coach.markSeen(key)
}

function onStop() {
  current.value = null
  coach.stop()
}
</script>

<template>
  <CoachMark
    v-if="current"
    :key="current.key"
    :target="current.el"
    :coach-key="current.key"
    :title="current.title"
    :text="current.text"
    :step="current.step"
    :total="current.total"
    @next="onNext"
    @go="onGo"
    @close="onClose"
    @stop="onStop"
  />
</template>
