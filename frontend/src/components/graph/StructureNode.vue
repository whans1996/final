<script setup>
// 구조 그래프의 파일 노드 (U-1b AC5·AC6·AC13). Vue Flow 커스텀 노드 슬롯에서 그린다.
// 포커스는 이 버튼이 받는다(Vue Flow 노드 래퍼는 nodesFocusable=false). Enter·Space는 버튼 기본 동작으로 select를 낸다.
// 연결선이 붙을 Handle은 보이지 않게 두고 연결 만들기는 끈다(nodesConnectable=false).
import { Handle, Position } from '@vue-flow/core'

defineProps({
  id: { type: String, required: true },
  // { fileId, name, path, layer, layerLabel, role, summary, colorToken, selected, dimmed, animate, steps }
  // steps: 겹친 흐름에서 이 파일의 단계 번호 (WP-5 AC6, 없으면 배지 없음)
  data: { type: Object, required: true },
})

const emit = defineEmits(['select', 'focus'])
</script>

<template>
  <Handle type="target" :position="Position.Top" :connectable="false" class="opacity-0" />
  <button
    type="button"
    class="flex w-[200px] items-center gap-2 rounded-md border bg-surface px-2 py-1.5 text-left text-text shadow-1 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
    :class="[
      data.selected ? 'border-primary' : 'border-border',
      data.dimmed ? 'opacity-40' : 'opacity-100',
      data.animate ? 'transition-opacity duration-300' : '',
    ]"
    :aria-label="
      data.steps?.length
        ? `${data.name}, ${data.layerLabel}, 흐름 ${data.steps.join('·')}단계`
        : `${data.name}, ${data.layerLabel}`
    "
    :aria-pressed="data.selected ? 'true' : 'false'"
    :title="data.path"
    :data-node-id="id"
    :data-dimmed="data.dimmed ? 'true' : 'false'"
    @click="emit('select', id)"
    @focus="emit('focus', id)"
  >
    <span
      class="h-8 w-1 shrink-0 rounded-full"
      data-role="layer-stripe"
      :style="{ backgroundColor: `var(--color-${data.colorToken})` }"
      aria-hidden="true"
    />
    <span
      v-if="data.steps?.length"
      class="shrink-0 rounded-sm border border-text px-1 font-mono text-xs font-bold"
      data-step-badge
      data-e2e="step-badge"
      aria-hidden="true"
      >{{ data.steps.join('·') }}</span
    >
    <span class="flex min-w-0 flex-col">
      <span class="truncate text-sm font-semibold">{{ data.name }}</span>
      <span class="truncate text-xs text-text-muted">{{ data.layerLabel }}</span>
    </span>
  </button>
  <Handle type="source" :position="Position.Bottom" :connectable="false" class="opacity-0" />
</template>
