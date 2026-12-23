<script setup>
// FR-1f AC68 자소서와 같은 이야기인지 판정 한 줄 (말하기 방 대조 결과·자소서 3방향 표가 함께 쓴다).
// 모양이 다른 상태 아이콘 + 글자로 말하고 색에 기대지 않는다. 판정이 없으면 아무것도 그리지 않는다.
import { computed } from 'vue'
import StateIcon from '@/components/common/StateIcon.vue'
import { consistencyDef } from '@/utils/coverLetterConsistency'

const props = defineProps({
  /** SAME · PARTIAL · DIFFERENT (answer.rubric.consistency) */
  value: { type: String, default: null },
})

const def = computed(() => consistencyDef(props.value))
</script>

<template>
  <span v-if="def" class="inline-flex items-center gap-1" :data-consistency="value">
    <StateIcon :state="def.state" />{{ def.label }}
  </span>
</template>
