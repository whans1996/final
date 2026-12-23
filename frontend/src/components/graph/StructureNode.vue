<script setup>
// 구조 그래프의 파일 노드 (U-1b AC5·AC6·AC13). Vue Flow 커스텀 노드 슬롯에서 그린다.
// 포커스는 이 버튼이 받는다(Vue Flow 노드 래퍼는 nodesFocusable=false). Enter·Space는 버튼 기본 동작으로 select를 낸다.
// 연결선이 붙을 Handle은 보이지 않게 두고 연결 만들기는 끈다(nodesConnectable=false).
// WP-5 AC17: 폴더 노드(kind 'folder')는 이름·파일 수·선별 수를 보이고, 선별 밖 파일은 흐린 점선 테두리 + "설명 없음"이다.
// 더블클릭·`+`는 한 단계 안으로(enter), `-`는 한 단계 위로(up). 확대 단계가 없는 화면(랜딩)은 두 이벤트를 듣지 않는다.
import { middleEllipsis } from '@/utils/studyMap'
import { Folder } from 'lucide-vue-next'
import { Handle, Position } from '@vue-flow/core'

const props = defineProps({
  id: { type: String, required: true },
  // { fileId, name, path, layer, layerLabel, role, summary, colorToken, selected, dimmed, animate, steps,
  //   kind, fileCount, selectedCount, unselected, zoomable }
  // steps: 겹친 흐름에서 이 파일의 단계 번호 (WP-5 AC6, 없으면 배지 없음)
  data: { type: Object, required: true },
})

const emit = defineEmits(['select', 'focus', 'enter', 'up'])

function onKeydown(event) {
  if (!props.data.zoomable) return
  if (event.key === '+' || event.key === '=') {
    event.preventDefault()
    emit('enter', props.id)
  } else if (event.key === '-') {
    event.preventDefault()
    emit('up')
  }
}

function label(data) {
  const base =
    data.kind === 'folder'
      ? `${data.name} 폴더, 파일 ${data.fileCount}개, 설명한 파일 ${data.selectedCount}개`
      : `${data.name}, ${data.layerLabel}${data.unselected ? ', 설명 없음' : ''}`
  return data.steps?.length ? `${base}, 흐름 ${data.steps.join('·')}단계` : base
}
</script>

<template>
  <Handle type="target" :position="Position.Top" :connectable="false" class="opacity-0" />
  <button
    type="button"
    class="flex w-[200px] items-center gap-2 rounded-md border bg-surface px-2 py-1.5 text-left text-text shadow-1 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
    :class="[
      data.selected ? 'border-primary' : 'border-border',
      data.unselected ? 'border-dashed' : '',
      data.dimmed ? 'opacity-40' : data.unselected ? 'opacity-70' : 'opacity-100',
      data.animate ? 'transition-opacity duration-300' : '',
    ]"
    :aria-label="label(data)"
    :aria-pressed="data.selected ? 'true' : 'false'"
    :title="data.path"
    :data-node-id="id"
    :data-node-kind="data.kind ?? 'file'"
    :data-unselected="data.unselected ? 'true' : undefined"
    :data-dimmed="data.dimmed ? 'true' : 'false'"
    @click="emit('select', id)"
    @dblclick="emit('enter', id)"
    @keydown="onKeydown"
    @focus="emit('focus', id)"
  >
    <Folder v-if="data.kind === 'folder'" class="size-4 shrink-0" aria-hidden="true" />
    <span
      v-else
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
      <!-- AU-1 AC20: 같은 앞부분으로 잘리지 않게 끝 쪽 이름을 남긴다 (전체 경로는 title) -->
      <span class="text-sm font-semibold whitespace-nowrap">{{
        middleEllipsis(data.name, 22)
      }}</span>
      <span class="truncate text-xs text-text-muted">
        <template v-if="data.kind === 'folder'"
          >파일 {{ data.fileCount }}개 · 설명 {{ data.selectedCount }}개</template
        >
        <template v-else-if="data.unselected">{{ data.layerLabel }} · 설명 없음</template>
        <template v-else>{{ data.layerLabel }}</template>
      </span>
    </span>
  </button>
  <Handle type="source" :position="Position.Bottom" :connectable="false" class="opacity-0" />
  <!-- UC-4 M1: 같은 줄·위로 되돌아가는 선이 노드 위로 휘지 않게 옆·아래 연결점도 둔다 (위·아래 기본 연결점이 DOM에서 먼저라 id 없는 선은 그대로) -->
  <Handle id="tl" type="target" :position="Position.Left" :connectable="false" class="opacity-0" />
  <Handle id="tr" type="target" :position="Position.Right" :connectable="false" class="opacity-0" />
  <Handle
    id="tb"
    type="target"
    :position="Position.Bottom"
    :connectable="false"
    class="opacity-0"
  />
  <Handle id="sl" type="source" :position="Position.Left" :connectable="false" class="opacity-0" />
  <Handle id="sr" type="source" :position="Position.Right" :connectable="false" class="opacity-0" />
</template>
