<script setup>
// 숨겨 두는 탭 패널 (UC-5 D4). 안쪽 usePolling은 이 패널이 숨겨지면 멈추고 다시 보이면 이어 간다
// (문서가 숨겨졌을 때와 같은 규칙, composables/usePolling.js). 모양은 그냥 div이고 속성은 그대로 붙는다.
import { provide, toRef } from 'vue'
import { TAB_ACTIVE } from '@/composables/usePolling'

const props = defineProps({
  active: { type: Boolean, required: true },
})
provide(TAB_ACTIVE, toRef(props, 'active'))
</script>

<template>
  <div><slot /></div>
</template>
