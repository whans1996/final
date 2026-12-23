<script setup>
// AI 설명 글 속 `이름`을 코드 글씨로 보인다 (UX-17: 백틱이 그대로 보이던 것). 다른 마크다운은 풀지 않는다
import { computed } from 'vue'

const props = defineProps({
  text: { type: String, default: '' },
  /** 글 자체가 코드라 백틱도 코드의 일부다 (빈칸 문항의 보기: `Bearer ${token}`) */
  raw: { type: Boolean, default: false },
})
const parts = computed(() => (props.raw ? [props.text] : props.text.split(/`([^`\n]+)`/)))
</script>

<template>
  <template v-for="(part, i) in parts" :key="i"
    ><code v-if="i % 2" class="font-mono text-[0.92em] tracking-normal">{{ part }}</code
    ><template v-else>{{ part }}</template></template
  >
</template>
