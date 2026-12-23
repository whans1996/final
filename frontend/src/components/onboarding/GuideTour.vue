<script setup>
// UX-17 AC34 따라가는 도움말. 단계마다 그 화면으로 옮겨 가 자리를 짚고 이전 · 다음 · 건너뛰기를 보인다 (App에 하나, 회원·비회원 공통).
// 자리가 늦게 그려지면 기다리고, 끝내 없으면 화면 전체를 짚는다. 사용자가 다른 화면으로 가면 멈추고 "이어서 보기"만 남긴다.
import { onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import CoachMark from './CoachMark.vue'
import { useGuideTour } from './useGuideTour'

const props = defineProps({
  tries: { type: Number, default: 24 },
  interval: { type: Number, default: 250 },
})

const route = useRoute()
const router = useRouter()
const { tour, preparing, steps, index, step, owner, restore, next, prev, finish } = useGuideTour()
const spot = shallowRef(null) // { key, el }. key는 자리를 다시 찾을 때마다 달라 말풍선이 새 자리에 다시 붙는다
const away = ref(false)
let run = 0
let found = 0
let gone = null // 짚은 자리가 화면에서 사라지는지 본다
let timer = null
let moving = false // 단계의 화면으로 옮겨 가는 중
let arrived = null // 옮겨 간 화면 (다른 화면으로 옮겨지는 주소도 있어 실제 도착한 곳을 기억한다)
let resumed = false // 새로고침 뒤나 준비 중에 옮겨 간 뒤의 첫 단계: 보던 화면에서 끌어내지 않는다
let preparedAt = null // 도움말 준비를 시작한 화면

/** 어느 화면인가: 경로 + 화면을 바꾸는 쿼리(학습 단계·체험하는 흐름). 서랍·줄 번호 같은 보조 쿼리는 같은 화면으로 본다 */
const place = ({ path, query }) =>
  [path, query.stage, query.analysis, query.unit].map((v) => v ?? '').join('|')

/** 끌어오지 않고 멈춘다. "이어서 보기"를 누르면 show()가 그 단계로 간다 */
function pause() {
  run += 1
  clearTimeout(timer)
  spot.value = null
  away.value = true
}

function find(selector) {
  for (const one of selector.split(',')) {
    const el = document.querySelector(one.trim())
    if (el && (typeof el.checkVisibility !== 'function' || el.checkVisibility())) return el
  }
  return null
}

async function show() {
  const id = ++run
  clearTimeout(timer)
  spot.value = null
  away.value = false
  const now = step.value
  if (!now) return
  if (resumed) {
    resumed = false
    if (place(route) !== place(router.resolve(now.to))) return pause()
  } else {
    moving = true
    await router.push(now.to).catch(() => {})
    if (id !== run) return
    moving = false
  }
  arrived = place(route)
  look(id, now, props.tries)
}
/** 짚을 자리를 찾는다. 처음 온 화면에 끝내 없으면 본문을 짚고, 짚던 자리가 없어진 것이면(again) 멈춘다 */
function look(id, now, left, again = false) {
  if (id !== run) return
  clearTimeout(timer)
  const el = find(now.target) ?? (left <= 1 && !again ? document.querySelector('#main') : null)
  if (el) spot.value = { step: now.key, key: `${now.key}-${++found}`, el }
  else {
    spot.value = null
    if (left > 1) timer = setTimeout(() => look(id, now, left - 1, again), props.interval)
    else if (again) pause()
  }
}
const lookAgain = () => look(run, step.value, Math.min(props.tries, 8), true)

// 보여 줄 분석을 찾는 사이 다른 화면으로 갔으면 첫 단계로 끌어오지 않는다 (step을 보는 아래 watch보다 먼저 돈다)
watch(preparing, (now) => {
  if (now) preparedAt = place(route)
  else if (tour.value) resumed = place(route) !== preparedAt
})
watch(step, show, { flush: 'post' })
// 짚은 칸이 다른 칸으로 바뀌면(1단계에서 프로젝트를 고르면 이어서 하기로) 새 자리를 찾는다
watch(spot, (now) => {
  gone?.disconnect()
  gone = null
  if (!now || typeof MutationObserver !== 'function') return
  gone = new MutationObserver(() => {
    if (spot.value?.el.isConnected !== false) return
    spot.value = null
    if (step.value) lookAgain()
  })
  gone.observe(document.body, { childList: true, subtree: true })
})
// 말풍선 밖에서 다른 화면으로 갔으면 끌어오지 않고 멈춘다. 같은 화면에서 자리가 다시 그려졌으면 새 자리를 찾는다
watch(
  () => route.fullPath,
  () => {
    if (!step.value || moving || away.value) return
    if (place(route) !== arrived) pause()
    else lookAgain()
  },
  { flush: 'post' },
)
// 로그인·로그아웃으로 사람이 바뀌면 그 사람의 화면이 아니므로 끝낸다
watch(owner, () => {
  if (tour.value && tour.value.owner !== owner()) finish()
})

onMounted(async () => {
  await router.isReady()
  resumed = restore()
})
onBeforeUnmount(() => {
  run += 1
  gone?.disconnect()
  clearTimeout(timer)
})
</script>

<template>
  <CoachMark
    v-if="spot && step && spot.step === step.key"
    :key="spot.key"
    :target="spot.el"
    :coach-key="`guide-${step.key}`"
    :title="step.title"
    :text="step.text"
    :step="index + 1"
    :total="steps.length"
    @next="next"
    @prev="prev"
    @close="finish"
    @stop="finish"
  />
  <div
    v-else-if="preparing || away"
    class="fixed right-4 bottom-24 z-40 flex items-center gap-2 rounded-md border-2 border-border bg-surface p-3 sm:bottom-6"
    role="status"
    data-section="guide-paused"
  >
    <span v-if="preparing" class="px-2 text-base">도움말을 준비하는 중이에요</span>
    <template v-else>
      <BaseButton size="sm" data-action="guide-resume" @click="show">
        도움말 이어서 보기 {{ index + 1 }}/{{ steps.length }}
      </BaseButton>
      <BaseButton variant="ghost" size="sm" data-action="guide-finish" @click="finish"
        >그만 보기</BaseButton
      >
    </template>
  </div>
</template>
