<script setup>
// UX-7 AC54 파일 해설의 끝 표시. 이 상자가 화면에 들어오고 active면 seen을 한 번만 알린다 (부모가 "읽음"으로 남긴다).
// 부모가 파일마다 key를 바꿔 새로 만든다: useInView의 값이 이전 파일 것으로 남아 새 파일을 바로 읽음 처리하지 않게.
// IntersectionObserver가 없는 환경(jsdom 등)은 늘 보이는 것으로 본다 (useInView).
import { ref, watch } from 'vue'
import { useInView } from '@/composables/useInView'

const props = defineProps({
  /** false면 보여도 알리지 않는다 (비회원·진행을 아직 못 불러옴·해설이 접힘) */
  active: { type: Boolean, default: true },
})
const emit = defineEmits(['seen'])

const root = ref(null)
const { inView } = useInView(root, { threshold: 0.5 })
let done = false
watch(
  [inView, () => props.active],
  ([seen, active]) => {
    if (!seen || !active || done) return
    done = true
    emit('seen')
  },
  { immediate: true },
)
</script>

<template>
  <div ref="root" data-role="explain-end"><slot /></div>
</template>
