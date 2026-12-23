<script>
// defineProps의 validator가 쓰므로 setup 밖에 둔다
export const EVIDENCE_KINDS = {
  code: { mark: '■', label: '코드로 확인', ink: true },
  partial: { mark: '◧', label: '일부', ink: true },
  ai: { mark: '□', label: 'AI 해석', ink: false },
  guess: { mark: '?', label: '추정', ink: false },
  none: { mark: '–', label: '코드로 확인 불가', ink: false },
}
</script>

<script setup>
// 근거 표시 (WP-12a AC7). 기호와 글자가 늘 함께 나온다 (기호만 쓰지 않는다). 기호는 aria-hidden, 글자가 읽힌다.
// UX-7 AC13: 글자 배지 테두리(글자 색과 같은 currentColor)로 감싸 □가 체크박스로 읽히지 않게 한다.
// 색을 쓰지 않는다: 코드로 확인·일부는 잉크, 나머지는 흐린 글자. 자소서는 label로 "확인됨·일부·못 찾음"을 쓴다
import { computed } from 'vue'

const props = defineProps({
  kind: { type: String, required: true, validator: (v) => v in EVIDENCE_KINDS },
  label: { type: String, default: '' },
  /** 잉크 코드 상자 위 */
  onNight: { type: Boolean, default: false },
})

const def = computed(() => EVIDENCE_KINDS[props.kind])
</script>

<template>
  <span
    :data-kind="kind"
    class="inline-flex items-baseline gap-1 rounded-full border px-2 py-0.5 leading-snug text-sm whitespace-nowrap"
    data-shape="badge"
    :class="onNight ? 'text-night-text' : def.ink ? 'text-text' : 'text-text-muted'"
  >
    <span data-mark aria-hidden="true" class="font-mono">{{ def.mark }}</span>
    <span data-label>{{ label || def.label }}</span>
  </span>
</template>
