<script setup>
// 흐름의 길 표지판 (UX-18): 단계마다 마름모 표지 하나. "왜?"를 아직 안 열었으면 파란 ?, 열면 주황 !로 바뀐다. 아직 안 간 단계는 흐리다.
// 큰 진행 길은 위쪽 WayBar가 맡고, 여기서는 눌러서 그 단계로 간다. 상태는 버튼 이름의 글자로 읽는다 (그림은 장식).
import { computed } from 'vue'
import WaySign from '@/components/way/WaySign.vue'
import { layerOf } from './railSteps'

const props = defineProps({
  /** `[{ order, layer, title, puzzled }]`. puzzled = 읽었지만 "왜?"를 아직 안 열었다 */
  steps: { type: Array, required: true },
  /** 지금 단계 (0부터). 다 지나온 화면(확인·내 말로·면접)은 steps.length */
  index: { type: Number, default: 0 },
})
const emit = defineEmits(['go'])

const STATE_TEXT = { now: '지금', done: '지나옴', todo: '아직' }
const signs = computed(() =>
  props.steps.map((step, i) => {
    const [layer, label] = layerOf(step.layer)
    const state = i === props.index ? 'now' : i < props.index ? 'done' : 'todo'
    return { ...step, layer, label, state, known: state !== 'todo' && !step.puzzled }
  }),
)
</script>

<template>
  <nav aria-label="흐름의 길" class="min-w-0" data-role="flow-rail">
    <ol class="m-0 -mx-1 flex list-none flex-wrap p-0">
      <li v-for="(s, i) in signs" :key="s.order">
        <button
          type="button"
          class="relative grid min-h-11 w-10 cursor-pointer place-items-center rounded-sm border-0 bg-transparent p-0 hover:bg-field focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary"
          :aria-current="s.state === 'now' ? 'step' : undefined"
          :title="[s.label, s.title].filter(Boolean).join(' · ')"
          :data-rail-step="s.order"
          :data-layer="s.layer || undefined"
          :data-state="s.state"
          :data-puzzled="s.puzzled ? 'true' : undefined"
          @click="emit('go', i)"
        >
          <WaySign
            :key="String(s.known)"
            :known="s.known"
            :size="28"
            :class="s.state === 'todo' ? 'opacity-35' : 'way-zoom'"
          />
          <span
            v-if="s.state === 'now'"
            class="absolute inset-x-2 bottom-0 h-1 rounded-full bg-way"
            aria-hidden="true"
          />
          <span class="sr-only"
            >{{ s.order }}. {{ s.label }} {{ s.title }} {{ STATE_TEXT[s.state]
            }}{{ s.puzzled ? ' · 왜?를 아직 안 봤어요' : '' }}</span
          >
        </button>
      </li>
    </ol>
  </nav>
</template>
