<script setup>
// 팀원 캐릭터가 나란히 선 그림 (UX-18 시안 explore·team). 얼굴과 같은 색·꾸미기이고 장식이라 화면 낭독기는 읽지 않는다.
import { computed } from 'vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import { faceOf } from '@/components/way/face'

const props = defineProps({
  names: { type: Array, required: true },
  size: { type: Number, default: 84 },
  max: { type: Number, default: 4 },
})
const people = computed(() =>
  props.names.slice(0, props.max).map((name) => ({ name, ...faceOf(name) })),
)
</script>

<template>
  <span class="flex shrink-0 items-end" aria-hidden="true" data-role="buddies">
    <span v-for="p in people" :key="p.name" :class="p.palette">
      <WayBuddy :size="size" :prop="p.prop" still />
    </span>
  </span>
</template>
