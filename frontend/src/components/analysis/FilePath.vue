<script setup>
// 파일 경로를 `/` 뒤에서만 줄바꿈하도록 표시한다 (좁은 목록에서 `TodoC|ontroller.java`처럼 끊기지 않게).
import { computed } from 'vue'

const props = defineProps({
  // 남에게 가린 선별 밖 파일 단계는 경로가 없다 (이슈 468). 그때는 아무것도 그리지 않는다
  path: { type: String, default: null },
})

const parts = computed(() => (props.path ? props.path.split('/') : []))
</script>

<template>
  <span class="font-mono wrap-break-word break-normal"
    ><template v-for="(part, index) in parts" :key="index"
      >{{ part }}<template v-if="index < parts.length - 1">/<wbr /></template></template
  ></span>
</template>
