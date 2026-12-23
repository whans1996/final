<script setup>
// FR-1b AC21·AC22 말풍선 도움말을 띄우는 곳 (회원 셸에 하나). 화면이 바뀌면 그 화면의 `data-coach` 자리를 찾는다.
// - 3질문을 마친(건너뛴) 회원만, "그만 보기"를 안 눌렀을 때만 (useCoachMarks.active)
// - 처음 온 회원이 대시보드를 열면 따라가는 도움말(useGuideTour, UX-17 AC34)을 시작한다. 대시보드가 다 그려질 때까지(`data-coach-ready`) 기다린다
// - 그 뒤에는: 그 화면의 자리 중 안 본 첫 것 하나만, 뜨자마자 본 것으로 남긴다 (한 번만, AC22). 따라가는 중에는 띄우지 않는다
// - Esc는 "이번만 닫기"다: 본 것으로 남기지 않아 다음에 그 화면을 열면 다시 보인다 (FR-1-ui 5.1)
// - 주소의 쿼리만 바뀌면(탭·서랍) 떠 있는 말풍선은 그대로 둔다. 자리가 사라졌을 때만 내리고 다시 찾는다
// - 정해진 횟수 안에 자리가 없으면(분석 상세처럼 조회가 끝나야 방을 그리는 화면, 실패 뒤 다시 시도) 화면이 바뀔 때(DOM 추가)마다
//   다시 찾는다. 말풍선을 띄우거나 다른 화면으로 가면 그만 본다 (Codex 리뷰)
import { nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import CoachMark from './CoachMark.vue'
import { coachText } from './coachMarks'
import { useCoachMarks } from './useCoachMarks'
import { useGuideTour } from './useGuideTour'

const props = defineProps({
  /** 화면이 그려질 때까지 자리를 찾는 횟수와 간격 (테스트는 짧게) */
  tries: { type: Number, default: 12 },
  interval: { type: Number, default: 350 },
})

const route = useRoute()
const coach = useCoachMarks()
const guide = useGuideTour()
const current = ref(null) // { key, el, title, text }
let timer = null
let dismissedHere = false
let run = 0 // 화면이 바뀌면 앞 화면에서 기다리던 찾기를 버린다
let observer = null
let observed = null // 화면이 바뀐 뒤 한 번만 다시 찾게 모으는 타이머

/** 자리가 화면에 그려져 있나 */
function shown(el) {
  if (!el?.isConnected || el.closest('[hidden]')) return false
  // 접힌 details·display:none 안의 자리는 건너뛴다 (지원하지 않는 브라우저·jsdom은 보이는 것으로 본다)
  return typeof el.checkVisibility !== 'function' || el.checkVisibility()
}

/** 화면에 보이는 말풍선 자리. 같은 key가 둘이면 먼저 나오는 곳을 쓴다 */
function targets() {
  const byKey = new Map()
  if (typeof document === 'undefined') return byKey
  for (const el of document.querySelectorAll('[data-coach]')) {
    const key = el.dataset.coach
    if (!key || byKey.has(key) || el.closest('[data-coach-bubble]') || !shown(el)) continue
    byKey.set(key, el)
  }
  return byKey
}

/** 처음 온 회원의 대시보드인가 */
const waitingCore = () =>
  route.name === 'dashboard' && coach.active.value && !coach.coreDone.value && !dismissedHere
/** 대시보드가 자리를 다 그렸나 (학습 현황을 받은 뒤 `data-coach-ready`를 단다) */
const settled = () =>
  typeof document !== 'undefined' && document.querySelector('[data-coach-ready]') != null

/** 지금 띄울 말풍선. 없으면 null */
function pick() {
  if (!coach.active.value || !coach.coreDone.value || dismissedHere || guide.tour.value) return null
  const byKey = targets()
  for (const [key, el] of byKey) {
    if (coach.isSeen(key)) continue
    const t = coachText(key, el)
    if (t) return { key, el, title: t.title, text: t.text }
  }
  return null
}

function show() {
  const next = pick()
  current.value = next
  if (next) coach.markSeen(next.key)
  return next
}

function stopWatching() {
  observer?.disconnect()
  observer = null
  clearTimeout(observed)
  observed = null
}

/** 자리가 나중에 그려지는 화면: DOM이 바뀔 때마다(모아서 interval에 한 번) 다시 찾는다 */
function watchDom(id) {
  if (typeof MutationObserver !== 'function' || typeof document === 'undefined') return
  stopWatching()
  observer = new MutationObserver(() => {
    if (observed) return
    observed = setTimeout(() => {
      observed = null
      if (id !== run) return stopWatching()
      if (show()) stopWatching()
    }, props.interval)
  })
  observer.observe(document.body, { childList: true, subtree: true })
}

function scan(left, id = run) {
  clearTimeout(timer)
  if (id !== run) return
  if (show()) {
    stopWatching()
    return
  }
  if (waitingCore()) {
    if (settled()) {
      if (!guide.tour.value && !guide.preparing.value) guide.start()
      return
    }
    // 아직 불러오는 중이거나 실패한 화면: 횟수를 세지 않고 기다린다 (화면을 떠나면 run이 바뀌어 멈춘다)
    timer = setTimeout(() => scan(left, id), props.interval)
    return
  }
  if (left > 1) timer = setTimeout(() => scan(left - 1, id), props.interval)
  else if (coach.active.value && coach.coreDone.value && !dismissedHere) watchDom(id)
}

async function start() {
  const id = ++run
  clearTimeout(timer)
  stopWatching()
  current.value = null
  dismissedHere = false
  await coach.load()
  if (id === run) scan(props.tries, id)
}

// 화면이 바뀌거나, "도움말 다시 보기"를 누르거나(같은 화면일 수 있다), 대시보드 시작 안내를 건너뛰어 말풍선이 켜지면 처음부터 찾는다
let lastPath = null
watch(
  () => route.fullPath,
  async () => {
    if (route.path !== lastPath) {
      lastPath = route.path
      start()
      return
    }
    // 쿼리만 바뀌었다(탭·서랍): 떠 있는 말풍선은 자리가 남아 있으면 그대로 두고, 없으면 그 화면에서 다시 찾는다
    const id = run
    await nextTick()
    if (id !== run || dismissedHere) return
    if (!current.value || !shown(current.value.el)) start()
  },
  { immediate: true },
)
watch([coach.epoch, coach.active], start)
onBeforeUnmount(() => {
  run += 1
  clearTimeout(timer)
  stopWatching()
})

/** Esc·"알겠어요": 이번만 닫는다. 화면 말풍선은 뜰 때 이미 본 것으로 남겼다 */
function onClose() {
  current.value = null
  dismissedHere = true
  stopWatching()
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
    @close="onClose"
    @stop="onStop"
  />
</template>
