<script setup>
// 회원 얼굴 (UX-18): 이름마다 정해진 색과 꾸미기의 캐릭터. 사진이 없는 자리에 쓴다. 이름은 옆 글자나 label이 말한다.
import { computed } from 'vue'
import WayBuddy from './WayBuddy.vue'
import { faceOf } from './face'

const props = defineProps({
  name: { type: String, default: '' },
  size: { type: Number, default: 44 },
  /** 옆에 이름 글자가 없을 때 읽어 줄 이름 */
  label: { type: String, default: null },
})
const face = computed(() => faceOf(props.name))
</script>

<template>
  <span
    class="relative block shrink-0 overflow-hidden rounded-full"
    :class="[face.bg, face.palette]"
    :style="{ width: `${size}px`, height: `${size}px` }"
    :role="label ? 'img' : null"
    :aria-label="label"
    :aria-hidden="label ? null : 'true'"
    data-way="face"
  >
    <WayBuddy
      class="absolute left-1/2 -translate-x-1/2"
      :style="{ top: `${size * 0.06}px` }"
      :size="Math.round(size * 1.14)"
      :prop="face.prop"
      still
    />
  </span>
</template>
