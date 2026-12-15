<script>
import { LAYER_ORDER, layerLabel } from '@/utils/layers'

// 판 4장은 늘 쌓는다 (위 = 요청이 먼저 닿는 층, 아래 = DB에 가까운 층). 단계가 다른 층(화면·도메인 등)을 지나면 그 층을 아래에 더한다
export const STACK_LAYERS = ['config', 'controller', 'service', 'mapper']

const baseName = (path) => (path ? path.split('/').pop() : null)

/** 단계 목록 → QCodeMap3D의 layers(라벨·파일 이름)와 단계별 current */
export function stackOf(steps = [], index = 0) {
  const extra = LAYER_ORDER.filter(
    (layer) => !STACK_LAYERS.includes(layer) && steps.some((s) => s?.layer === layer),
  )
  const keys = [...STACK_LAYERS, ...extra]
  const layers = keys.map((key) => ({
    name: layerLabel(key),
    files: [
      ...new Set(steps.filter((s) => s?.layer === key && s.path).map((s) => baseName(s.path))),
    ],
  }))
  const step = steps[index]
  const at = step?.layer ? keys.indexOf(step.layer) : -1
  const current = at === -1 ? null : { layer: at, file: baseName(step.path) }
  return { layers, current }
}
</script>

<script setup>
// 실행 흐름 재생의 층 쌓기 (NU-1e AC-E4, 시안 Q-Analysis 연출 4). utils/layers 라벨의 판을 CSS 3D로 쌓고(QCodeMap3D),
// 지금 단계(index)의 층으로 요청 점이 옮겨 가고 그 파일 타일이 떠오른다. 판은 aria-hidden이라 읽기는 옆 단계 칩·설명이 맡는다.
// 단계를 바꾸는 일(칩·이전·다음·←→·자동 재생)은 FlowReplay가 하고 여기는 index만 받는다. 동작 줄이기면 QCodeMap3D가 끝 상태로 그린다.
import { computed } from 'vue'
import QCodeMap3D from '@/components/motion/QCodeMap3D.vue'

const props = defineProps({
  steps: { type: Array, default: () => [] },
  index: { type: Number, default: 0 },
})

const stack = computed(() => stackOf(props.steps, props.index))
</script>

<template>
  <div
    class="relative overflow-hidden rounded-md border border-border bg-surface-2"
    aria-hidden="true"
    data-role="layer-stack"
    :data-current-layer="stack.current?.layer ?? undefined"
  >
    <QCodeMap3D :layers="stack.layers" :current="stack.current" :size="220" :gap="48" />
    <p class="m-0 flex justify-between px-3.5 pb-2.5 text-xs text-text-muted">
      <span>위 = 요청이 먼저 닿는 층</span><span>아래 = DB에 가까운 층</span>
    </p>
  </div>
</template>
