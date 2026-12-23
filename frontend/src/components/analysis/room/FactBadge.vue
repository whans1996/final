<script setup>
// FR-1a AC9 사실/해석 표시. 코드에서 뽑은 값(스택·API·구조·흐름 단계)은 "코드에서 확인", AI가 쓴 글은 "AI 설명".
// 모든 방이 같은 모양을 쓴다 (EvidenceMark: 기호와 글자를 늘 함께, 색 없이)
import EvidenceMark from '@/components/common/EvidenceMark.vue'

defineProps({
  /** code = 코드에서 확인, ai = AI 설명 */
  kind: { type: String, default: 'code', validator: (v) => v === 'code' || v === 'ai' },
  /** 잉크 코드 상자 위에 놓을 때 */
  onNight: { type: Boolean, default: false },
})
</script>

<template>
  <EvidenceMark
    :kind="kind"
    :label="kind === 'code' ? '코드에서 확인' : 'AI 설명'"
    class="text-xs"
    :on-night="onNight"
    :data-fact="kind"
  />
</template>
