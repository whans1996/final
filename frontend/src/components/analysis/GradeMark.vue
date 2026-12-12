<script setup>
// 근거 등급 표시 (WP-5 AC8). "■ 코드로 확인" 또는 "□ AI 해석"(EvidenceMark)에 마우스를 올리거나 포커스하면 판정 이유 한 줄이 나온다.
// 이유는 aria-describedby로 읽힌다. 색으로 구분하지 않는다 (■□ 글자 + 문구).
import { computed, ref, useId } from 'vue'
import EvidenceMark from '@/components/common/EvidenceMark.vue'

const props = defineProps({
  /** 'CODE' | 'AI' */
  grade: { type: String, required: true },
  /** 판정 이유 한 줄 (없으면 툴팁 없음) */
  reason: { type: String, default: '' },
})

const tipId = `grade-tip-${useId()}`
const kind = computed(() => (props.grade === 'CODE' ? 'code' : 'ai'))

// 화면 오른쪽 끝 근처면 툴팁을 오른쪽 끝에 맞춰 왼쪽으로 펼친다 (화면 밖으로 넘치지 않게, WP-5 ui-verifier)
const TIP_WIDTH = 320
const root = ref(null)
const alignEnd = ref(false)
function place() {
  const rect = root.value?.getBoundingClientRect?.()
  if (rect) alignEnd.value = rect.left + TIP_WIDTH > window.innerWidth
}
</script>

<template>
  <span
    ref="root"
    class="group relative inline-flex rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
    :tabindex="reason ? 0 : undefined"
    :aria-describedby="reason ? tipId : undefined"
    :data-grade="grade"
    data-e2e="grade-mark"
    @mouseenter="place"
    @focusin="place"
  >
    <EvidenceMark :kind="kind" />
    <span
      v-if="reason"
      :id="tipId"
      role="tooltip"
      class="pointer-events-none absolute top-full z-20 mt-1 hidden w-max max-w-[min(20rem,80vw)] rounded-sm border border-text bg-surface px-2 py-1 text-xs whitespace-normal text-text group-focus-within:block group-hover:block"
      :class="alignEnd ? 'right-0' : 'left-0'"
      :data-align="alignEnd ? 'end' : 'start'"
      data-grade-reason
      >{{ reason }}</span
    >
  </span>
</template>
