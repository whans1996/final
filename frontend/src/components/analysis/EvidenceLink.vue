<script setup>
// 코드 줄 근거 항목 하나 (NU-1e AC-E2·AC-E3, 시안 Q-Analysis "코드 줄로 확인한 설명").
// 개념 위치·흐름 단계 하나를 버튼으로 보인다. 포인터·포커스를 두면 preview, 누르면 pin을 낸다 (줄 고정은 부모가 주소로).
// 등급은 기호·글자(■ 코드로 확인 / □ AI 해석)와 실선·점선 테두리로 함께 갈린다 (색만으로 구분하지 않음).
import { computed } from 'vue'
import EvidenceMark from '@/components/common/EvidenceMark.vue'

const props = defineProps({
  // { key, kind, name, startLine, endLine, grade: 'CODE'|'AI'|null, description }
  item: { type: Object, required: true },
  // 선이 이 항목에서 나가는 중 (포인터·포커스 또는 고정)
  active: { type: Boolean, default: false },
  // 이 항목의 줄이 고정됨 (주소의 lines와 같음)
  pinned: { type: Boolean, default: false },
})

defineEmits(['preview', 'leave', 'pin'])

const lines = computed(() =>
  props.item.endLine != null && props.item.endLine !== props.item.startLine
    ? `${props.item.startLine}–${props.item.endLine}줄`
    : `${props.item.startLine}줄`,
)
const code = computed(() => props.item.grade === 'CODE')
</script>

<template>
  <button
    type="button"
    class="relative grid w-full cursor-pointer grid-cols-[minmax(0,1fr)_auto] gap-x-3 gap-y-0.5 rounded-sm border bg-surface py-3 pr-3.5 pl-4 text-left transition-colors duration-300 hover:border-path-glow focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
    :class="[
      code ? 'border-solid' : 'border-dashed',
      pinned ? 'border-primary shadow-[inset_4px_0_0_var(--color-primary)]' : 'border-border',
      active ? 'bg-surface-2' : '',
    ]"
    :aria-pressed="pinned ? 'true' : 'false'"
    :data-evidence="item.key"
    :data-grade="item.grade ?? undefined"
    :data-on="active ? 'true' : undefined"
    @pointerenter="$emit('preview', $event.currentTarget)"
    @pointerleave="$emit('leave')"
    @focus="$emit('preview', $event.currentTarget)"
    @blur="$emit('leave')"
    @click="$emit('pin')"
  >
    <span class="text-xs font-semibold text-text-muted">{{ item.kind }}</span>
    <span
      class="col-start-2 row-span-2 row-start-1 flex flex-col items-end gap-0.5 self-start text-right"
    >
      <span class="font-mono text-sm font-semibold text-primary" data-role="lines">{{
        lines
      }}</span>
      <EvidenceMark v-if="item.grade" :kind="code ? 'code' : 'ai'" class="text-xs" />
    </span>
    <span class="col-start-1 text-base font-bold wrap-anywhere">{{ item.name }}</span>
    <span
      v-if="item.description"
      class="col-span-2 text-sm leading-relaxed wrap-anywhere text-text-muted"
      >{{ item.description }}</span
    >
    <span
      class="absolute top-5 -right-[9px] size-[9px] rounded-full bg-primary transition-opacity duration-200"
      :class="active ? 'opacity-100' : 'opacity-0'"
      aria-hidden="true"
    />
  </button>
</template>
