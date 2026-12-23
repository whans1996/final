<script setup>
// 물음표가 서 있는 길 (UX-17). 역마다 상태가 있고, 아직 모르는 칸은 물음표로 말려 있다가 끝내면 펴져 다음 역까지 이어진다.
//   done 끝냄(주황 길·채운 역) · now 지금(파란 물음표·잉크 테두리 역) · todo 아직(회색 물음표·점선)
// 색만으로 말하지 않게 순서대로 읽는 목록(sr-only 또는 labels면 보이는 이름)을 같이 둔다. 그림은 장식이라 aria-hidden.
import { computed, useTemplateRef } from 'vue'
import { useCurls } from '@/composables/useCurls'
import { useElementWidth } from '@/composables/useElementWidth'
import { curlTo } from './curl'

const props = defineProps({
  /** `[{ label, state: 'done' | 'now' | 'todo' }]` */
  stops: { type: Array, required: true },
  size: { type: String, default: 'md', validator: (v) => ['md', 'lg'].includes(v) },
  /** 역 이름을 그림 아래에 보인다 (좁으면 지금 역만) */
  labels: { type: Boolean, default: false },
  /** 목록의 이름 (읽어 주는 글) */
  label: { type: String, default: '진행한 길' },
})
const STATE = { done: '끝냄', now: '지금', todo: '아직' }

const root = useTemplateRef('root')
const width = useElementWidth(root, 320)
const height = computed(() => (props.size === 'lg' ? 84 : 60))
const curls = useCurls(() => props.stops.map((s) => (s.state === 'done' ? 0 : 1)))

const R = 8
const y = computed(() => height.value - R - 3)
const gap = computed(() => (width.value - R * 2) / Math.max(1, props.stops.length))
const scale = computed(() =>
  Math.max(
    0.12,
    Math.min(props.size === 'lg' ? 0.55 : 0.42, (height.value - 22) / 110, (gap.value - 20) / 150),
  ),
)
const parts = computed(() =>
  props.stops.map((stop, i) => {
    const c = curls.value[i] ?? 1
    const x = R + gap.value * (i + 1)
    const [hook, stem] = curlTo(c, x, y.value, gap.value, scale.value)
    const off = stop.state === 'todo' && c > 0.5
    return {
      x,
      hook,
      stem,
      hookClass: off ? 'stroke-rail' : c < 0.5 ? 'stroke-way' : 'stroke-evidence',
      stemClass: off ? 'stroke-rail' : 'stroke-way',
      dotClass:
        c < 0.5
          ? 'fill-way stroke-way'
          : stop.state === 'now'
            ? 'fill-surface stroke-ink'
            : 'fill-surface stroke-rail',
    }
  }),
)
const strokeWidth = computed(() =>
  Math.max(5, Math.min(props.size === 'lg' ? 11 : 9, 20 * scale.value)),
)
</script>

<template>
  <div ref="root" class="w-full min-w-0" data-part="q-way">
    <svg
      :viewBox="`0 0 ${width} ${height}`"
      :width="width"
      :height="height"
      class="block max-w-full overflow-visible"
      fill="none"
      stroke-linecap="round"
      stroke-linejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      <path
        :d="`M${R} ${y}H${width - R}`"
        class="stroke-rail"
        stroke-width="3"
        stroke-dasharray="1 11"
      />
      <template v-for="(p, i) in parts" :key="i">
        <path :d="p.stem" :class="p.stemClass" :stroke-width="strokeWidth" />
        <path :d="p.hook" :class="p.hookClass" :stroke-width="strokeWidth" />
      </template>
      <circle :cx="R" :cy="y" r="6" class="fill-surface stroke-rail" stroke-width="4" />
      <circle
        v-for="(p, i) in parts"
        :key="i"
        :cx="p.x"
        :cy="y"
        :r="R"
        :class="p.dotClass"
        stroke-width="4"
      />
    </svg>
    <ol
      :aria-label="label"
      :class="labels ? 'relative m-0 mt-1.5 flex list-none p-0 text-xs' : 'sr-only'"
      :style="
        labels ? { paddingLeft: `${gap / 2}px`, marginRight: `${-gap / 2 + R}px` } : undefined
      "
    >
      <li
        v-for="stop in stops"
        :key="stop.label"
        :aria-current="stop.state === 'now' ? 'step' : undefined"
        class="min-w-0 flex-1 truncate text-center"
        :class="stop.state === 'now' ? 'font-bold text-text' : 'text-text-muted'"
      >
        {{ stop.label }}<span class="sr-only"> ({{ STATE[stop.state] }})</span>
      </li>
    </ol>
  </div>
</template>
