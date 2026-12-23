<script setup>
// UX-9 홈 "○○의 길": 분석 → 읽기 → 정리하기 → 풀어 보기 → 말해 보기 다섯 정거장을 노선으로 보이고
// 지금 정거장에 "지금 여기" 핀을 단다 (journey API, UX-7c). 끝난 정거장은 회녹, 지금은 주황, 남은 곳은 흰 칸 (UX-17).
// 상태는 색만으로 말하지 않게 칸마다 "끝남·지금·남음" 글자를 함께 둔다.
import { computed } from 'vue'
import { JOURNEY_STEPS, journeyStep } from '@/utils/journeyNext'

const props = defineProps({
  journey: { type: Object, default: null },
  title: { type: String, default: '' },
})

// 다음 할 일이 흐름이면 "지금"은 이어서 하기 카드가 말한다. 여기는 프로젝트 전체에서 끝낸 활동만 보인다
const byFlow = computed(() => props.journey?.next?.kind === 'FLOW_UNIT')
const stations = computed(() => {
  const now = byFlow.value ? null : journeyStep(props.journey)?.key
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
        class="inline-block rounded-full bg-primary-soft px-3 py-1 text-xs font-semibold text-primary"
        >{{ title ? `${title}의 길` : 'MY WAY' }}</span
      >
      <h2 id="way-route-title" class="m-0 mt-2 text-xl font-black">
        <template v-if="left && byFlow">프로젝트 전체에서 {{ left }}가지가 남았어요</template>
        <template v-else-if="left">면접까지 {{ left }} 정거장 남았어요</template>
        <template v-else>모든 정거장을 지났어요</template>
      </h2>
    </div>
    <ol class="m-0 grid list-none gap-3 ps-0 sm:grid-cols-5" aria-label="정거장">
      <li
        v-for="(s, i) in stations"
        :key="s.key"
        class="relative flex min-h-28 flex-col rounded-sm p-4"
        :class="{
          'bg-rail': s.state === 'done',
          'bg-way': s.state === 'now',
          'bg-surface': s.state === 'todo',
        }"
        :data-station="s.key"
        :data-state="s.state"
        :aria-current="s.state === 'now' ? 'step' : undefined"
      >
        <span
          v-if="i === nowIndex"
          class="absolute -top-4 left-4 rounded-full bg-way px-2.5 py-0.5 font-bold text-xs text-on-way"
          data-role="here"
          >지금 여기예요!</span
        >
        <span
          class="flex justify-between font-bold text-xs"
          :class="{
            'text-on-way': s.state === 'now',
            'text-text': s.state === 'done',
            'text-text-muted': s.state === 'todo',
          }"
          ><span>0{{ i + 1 }}</span
          ><span>{{ STATE_TEXT[s.state] }}</span></span
        >
        <b
          class="mt-auto text-lg font-semibold"
          :class="s.state === 'now' ? 'text-on-way' : 'text-text'"
          >{{ s.label }}</b
        >
      </li>
    </ol>
  </section>
</template>
