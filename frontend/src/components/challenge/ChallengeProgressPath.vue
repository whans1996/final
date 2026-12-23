<script setup>
// 챌린지 상세 "내 진행" 길 (UX-18 AC18, 시안 challenge). 달성도 바(ChallengeProgressBar)와 같은 progressbar 속성·"3 / 10회" 글을 두고,
// 그림은 큰 길(WayRoad)이다: 출발 → 중간 정류장 → 지금(캐릭터) → 끝의 도착 문. 이만큼 걸었다는 뜻이라 지금 자리도 정류장으로 넣는다.
// 그림은 장식(aria-hidden)이고 읽을 글은 progressbar 속성과 아래 글줄이다. "n번 남았어요"는 목표 − 진행이 0보다 클 때만 보인다.
import { computed } from 'vue'
import WayRoad from '@/components/way/WayRoad.vue'

const props = defineProps({
  progress: { type: Number, required: true },
  goalValue: { type: Number, required: true },
  // 남은 횟수 줄을 보일지 (종료·달성이면 쓰는 쪽이 끈다)
  showRemaining: { type: Boolean, default: true },
})

const goal = computed(() => Math.max(1, props.goalValue))
const done = computed(() => Math.min(Math.max(0, props.progress), goal.value))

// 출발·지금·중간 정류장(많아도 셋). 목표는 길 끝의 도착 문이라 정류장에서 뺀다
const counts = computed(() => {
  const step = Math.max(1, Math.ceil(goal.value / 4))
  const list = new Set([0, done.value])
  for (let n = step; n < goal.value; n += step) {
    // 지금 자리와 너무 붙은 정류장은 뺀다 (이름이 겹친다)
    if (Math.abs(n - done.value) * 8 >= goal.value) list.add(n)
  }
  if (done.value === goal.value) list.delete(done.value)
  return [...list].sort((a, b) => a - b)
})
const at = computed(() => {
  const i = counts.value.indexOf(done.value)
  return i < 0 ? counts.value.length - 1 : i
})
const stops = computed(() =>
  counts.value.map((n, i) => ({
    key: n,
    label: n === 0 ? '출발' : `${n.toLocaleString('ko-KR')}회`,
    note: i === at.value ? '지금' : '',
    known: n <= done.value,
  })),
)

const text = computed(
  () => `${props.progress.toLocaleString('ko-KR')} / ${props.goalValue.toLocaleString('ko-KR')}회`,
)
const remaining = computed(() => props.goalValue - props.progress)
</script>

<template>
  <div class="flex flex-col gap-3">
    <p class="m-0 flex flex-wrap items-baseline gap-x-3">
      <b v-if="showRemaining && remaining > 0" class="text-lg" data-role="remaining"
        >{{ remaining }}번 남았어요.</b
      >
      <span class="font-num font-bold">{{ text }}</span>
    </p>
    <div
      role="progressbar"
      aria-label="달성도"
      aria-valuemin="0"
      :aria-valuemax="goalValue"
      :aria-valuenow="progress"
      :aria-valuetext="text"
      data-role="progress-path"
    >
      <div aria-hidden="true">
        <WayRoad
          :stops="stops"
          :at="at"
          :complete="done >= goal"
          :goal="`${goal.toLocaleString('ko-KR')}회`"
          :buddy="96"
          label="진행 길"
        />
      </div>
    </div>
  </div>
</template>
