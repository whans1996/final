<script setup>
// FR-1d AC50 개념 카드 그림 (docs/specs/FR-1-ui.md 12절 `ConceptPicto`): 시드 카드 상위 15장에 순서·상태를 보이는 짧은 그림.
// 줄마다 칸이 왼쪽부터 한 번씩 차례로 나타난다(투명·작게 → 보임, 칸당 0.18초, 반복 없음. @starting-style 전환이라 공통 main.css를 고치지 않는다).
// 동작 줄이기·모션 끄기(useReducedMotion)면 처음부터 정지 그림.
// 칸 상태는 ✓·✗ 글자와 색을 함께 쓰고, 줄마다 한 문장(caption)이 같은 내용을 글로 말한다. 그림이 없는 카드는 아무것도 그리지 않는다.
import { computed } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { conceptPicto } from './conceptPictos'

const props = defineProps({
  /** 개념 카드 이름 (시드 카드 이름) */
  name: { type: String, default: '' },
})

const STEP_MS = 180
const reduced = useReducedMotion()
const picto = computed(() => conceptPicto(props.name))

// 줄을 이어 세어 둘째 줄은 첫째 줄이 다 나온 뒤에 나온다
const rows = computed(() => {
  let order = 0
  return (picto.value?.animation ?? []).map((row) => ({
    caption: row.caption,
    cells: row.cells.map((c) => ({ ...c, order: order++ })),
  }))
})

function cellStyle(c) {
  if (reduced.value) return undefined
  const delay = `${c.order * STEP_MS}ms`
  return {
    transition: `opacity var(--vn-dur-ui) var(--vn-ease) ${delay}, scale var(--vn-dur-ui) var(--vn-ease) ${delay}`,
  }
}
// 처음 그려질 때(@starting-style)의 모양. 여기서 끝 모양으로 위 transition이 한 번 옮긴다
const ENTER = 'starting:scale-75 starting:opacity-0'

const MARK = { ok: '✓', fail: '✗' }
const TONE = {
  ok: 'border-text bg-mint',
  fail: 'border-text bg-pink',
  plain: 'border-border bg-surface',
}
</script>

<template>
  <figure
    v-if="picto"
    class="m-0 flex flex-col gap-2 rounded-sm border border-border bg-bg p-3"
    data-role="concept-picto"
    :data-motion="reduced ? 'off' : 'on'"
  >
    <figcaption class="text-xs font-semibold text-text-muted">그림으로 보기</figcaption>
    <div v-for="(row, ri) in rows" :key="ri" class="flex flex-col gap-1" data-picto-row>
      <ol class="m-0 flex list-none flex-wrap items-center gap-1 p-0">
        <li
          v-for="(c, ci) in row.cells"
          :key="c.order"
          class="flex items-center gap-1"
          :data-picto-cell="c.state ?? 'plain'"
        >
          <span v-if="ci > 0" class="text-xs text-text-muted" aria-hidden="true">→</span>
          <span
            class="inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-xs font-semibold text-text"
            :class="[TONE[c.state ?? 'plain'], reduced ? '' : ENTER]"
            :style="cellStyle(c)"
          >
            <span v-if="c.state" aria-hidden="true">{{ MARK[c.state] }}</span>
            {{ c.label }}
            <span v-if="c.state" class="sr-only">{{ c.state === 'ok' ? '(통과)' : '(막힘)' }}</span>
          </span>
        </li>
      </ol>
      <p class="m-0 text-xs wrap-anywhere text-text-muted">{{ row.caption }}</p>
    </div>
  </figure>
</template>
