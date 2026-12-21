<script setup>
// UX-9 홈 "○○의 길": 분석 → 읽기 → 정리하기 → 풀어 보기 → 말해 보기 다섯 정거장을 노선으로 보이고
// 지금 정거장에 "지금 여기" 핀을 단다 (journey API, UX-7c). 끝난 정거장은 주황, 지금은 노랑 스티커, 남은 곳은 빈 동그라미.
// 상태는 색만으로 말하지 않게 칸마다 "끝남·지금·남음" 글자를 함께 둔다.
import { computed } from 'vue'
import { JOURNEY_STEPS, journeyStep } from '@/utils/journeyNext'

const props = defineProps({
  journey: { type: Object, default: null },
  title: { type: String, default: '' },
})

const stations = computed(() => {
  const now = journeyStep(props.journey)?.key
  const list = [{ key: 'analysis', label: '분석', state: 'done' }]
  for (const s of JOURNEY_STEPS) {
    const done = !!props.journey?.[s.key]?.done
    list.push({ key: s.key, label: s.label, state: done ? 'done' : s.key === now ? 'now' : 'todo' })
  }
  return list
})
const nowIndex = computed(() => stations.value.findIndex((s) => s.state === 'now'))
const left = computed(() => stations.value.filter((s) => s.state !== 'done').length)
const STATE_TEXT = { done: '끝남', now: '지금', todo: '남음' }
</script>

<template>
  <section
    v-if="journey"
    class="flex flex-col gap-5"
    aria-labelledby="way-route-title"
    data-role="way-route"
  >
    <div>
      <span
        class="inline-block rounded-full border-2 border-ink bg-yel px-3 py-0.5 font-cute text-xs text-on-yel"
        >{{ title ? `${title}의 길` : 'MY WAY' }}</span
      >
      <h2 id="way-route-title" class="m-0 mt-3 text-2xl font-normal tracking-[-0.035em]">
        <template v-if="left">면접까지 {{ left }} 정거장 남았어요</template>
        <template v-else>모든 정거장을 지났어요</template>
      </h2>
    </div>
    <ol class="m-0 grid list-none gap-3 ps-0 sm:grid-cols-5" aria-label="정거장">
      <li
        v-for="(s, i) in stations"
        :key="s.key"
        class="relative flex min-h-36 flex-col rounded-md border-[1.5px] p-4"
        :class="{
          'border-ink bg-mint': s.state === 'done',
          'border-2 border-ink bg-yel shadow-sticker': s.state === 'now',
          'border-border bg-surface': s.state === 'todo',
        }"
        :data-station="s.key"
        :data-state="s.state"
        :aria-current="s.state === 'now' ? 'step' : undefined"
      >
        <span
          v-if="i === nowIndex"
          class="absolute -top-4 left-4 rounded-full border-2 border-ink bg-way px-2.5 py-0.5 font-cute text-xs text-on-yel"
          data-role="here"
          >지금 여기예요!</span
        >
        <span class="flex justify-between font-cute text-xs text-text-muted"
          ><span>0{{ i + 1 }}</span
          ><span :class="s.state === 'todo' ? '' : 'text-on-yel'">{{
            STATE_TEXT[s.state]
          }}</span></span
        >
        <b
          class="mt-auto text-lg font-semibold"
          :class="s.state === 'todo' ? 'text-text' : 'text-on-yel'"
          >{{ s.label }}</b
        >
      </li>
    </ol>
  </section>
</template>
