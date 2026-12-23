<script setup>
// AI 설명 글 속 `이름`을 코드 글씨로 보인다 (UX-17: 백틱이 그대로 보이던 것). 다른 마크다운은 풀지 않는다
import { computed } from 'vue'

const props = defineProps({ text: { type: String, default: '' } })
const parts = computed(() => props.text.split(/`([^`\n]+)`/))
</script>

<template>
  <template v-for="(part, i) in parts" :key="i"
    ><code v-if="i % 2" class="font-mono text-[0.92em] tracking-normal">{{ part }}</code
    ><template v-else>{{ part }}</template></template
  >
</template>
