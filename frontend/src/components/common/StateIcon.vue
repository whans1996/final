<script setup>
// 끝남·일부·남음 상태 아이콘 (UX-1, AU-1 AC51). 화면 곳곳에 글자로 쓰던 ■·◧·□ 상태 표시를 바꾼다.
// 장식이라 aria-hidden이고 상태는 옆 글자가 말한다 (색만으로 알리지 않는다: 체크·점선·빈 원 모양이 다르다).
// 근거 등급 표기(EvidenceMark ■ 코드로 확인·□ AI 해석)·StepRail·학습 달력 범례는 디자인 체계의 기호라 그대로 둔다.
import { computed } from 'vue'
import { Circle, CircleCheck, CircleDashed, CircleX } from 'lucide-vue-next'

const props = defineProps({
  /** done 끝남(체크) · partial 일부(점선 원) · todo 남음(빈 원) · wrong 틀림(X) */
  state: {
    type: String,
    default: 'todo',
    validator: (v) => ['done', 'partial', 'todo', 'wrong'].includes(v),
  },
})

const ICONS = {
  done: { icon: CircleCheck, class: 'text-success' },
  partial: { icon: CircleDashed, class: 'text-text' },
  todo: { icon: Circle, class: 'text-text-muted' },
  wrong: { icon: CircleX, class: 'text-danger' },
}
const def = computed(() => ICONS[props.state])
</script>

<template>
  <component
    :is="def.icon"
    :data-state-icon="state"
    aria-hidden="true"
    class="inline-block size-[1.05em] shrink-0 align-[-0.15em]"
    :class="def.class"
  />
</template>
