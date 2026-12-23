<script setup>
// SC-07 진행 화면의 단계 목록 (F-28a AC9, #113). 받기 → 거르기 → 고르기 → 개요 → 파일 설명 n/m → 개념 → 퀴즈.
// 640px 이상은 가로, 그보다 좁으면 세로로 쌓는다.
// UX-18 (시안 progress "길을 놓고 있어요"): 안전모를 쓴 캐릭터가 지금 단계까지 놓인 길 끝에 선다. 남은 길은 침목이다.
// 지나온 길은 처음 보일 때 왼→오로 한 번 그려진다(vn-rail-fill). 동작 줄이기면 다 그려진 채로 보인다.
// 길은 장식(aria-hidden)이고 읽을 글은 단계 이름과 상태 글자다. 실패하면 캐릭터가 고개를 숙인다.
import { computed } from 'vue'
import { Check, Hammer, X } from 'lucide-vue-next'
import WayBuddy from '@/components/way/WayBuddy.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { analysisSteps } from '@/utils/analysisSteps'

const props = defineProps({
  /** 상태 응답 (status·progress·overviewReady·selectedFileCount·explainedFileCount) */
  status: { type: Object, required: true },
})

const steps = computed(() => analysisSteps(props.status))

// 지나온 길: 첫 역 가운데부터 지금(또는 실패한) 역 가운데까지. 7칸 격자에서 역 가운데는 (i + 0.5) / 7
const reachedIndex = computed(() => {
  const list = steps.value
  const at = list.findIndex((s) => s.state === 'current' || s.state === 'failed')
  if (at >= 0) return at
  return list.reduce((last, s, i) => (s.state === 'done' ? i : last), 0)
})
const failed = computed(() => steps.value.some((s) => s.state === 'failed'))
const reached = computed(() => `calc(100% * ${reachedIndex.value + 0.5} / ${steps.value.length})`)
const reduced = useReducedMotion()
const trailStyle = computed(() => ({
  width: reached.value,
  ...(reduced.value ? {} : { animation: 'vn-rail-fill 1400ms var(--vn-ease) 100ms both' }),
}))

const TEXT = {
  done: 'text-text',
  current: 'font-semibold text-text',
  failed: 'font-semibold text-danger',
  pending: 'text-text-muted',
}
const STATE_TEXT = {
  done: 'text-text-muted',
  current: 'font-bold text-text',
  failed: 'font-bold text-danger',
  pending: 'text-text-muted',
}
const STATE_LABEL = { done: '완료', current: '진행 중', failed: '실패', pending: '대기' }
</script>

<template>
  <div class="flex flex-col gap-4" data-role="progress-path">
    <div class="relative h-44" aria-hidden="true">
      <span
        class="absolute right-0 bottom-1.5 left-0 h-9 bg-[repeating-linear-gradient(90deg,var(--road-next-edge)_0_5px,transparent_5px_16px)]"
      />
      <span
        class="absolute bottom-0 left-0 h-12 origin-left overflow-hidden rounded-e-[20px] border-b-6 border-(--road-dark) bg-(--road) transition-[width] duration-400 motion-reduce:transition-none"
        aria-hidden="true"
        data-role="progress-trail"
        :style="trailStyle"
      >
        <span
          class="absolute inset-x-0 top-[18px] h-1.5 bg-[linear-gradient(90deg,var(--road-line)_55%,transparent_0)] bg-size-[34px_6px]"
        />
      </span>
      <!-- 길 바깥(왼쪽)까지 이어진다. 넘친 부분은 셸이 자른다 -->
      <span
        class="absolute right-full bottom-0 h-12 w-[50vw] border-b-6 border-(--road-dark) bg-(--road)"
      />
      <span
        class="absolute bottom-5 -translate-x-1/2 transition-[left] duration-400 motion-reduce:transition-none"
        :style="{ left: reached }"
      >
        <WayBuddy
          :size="140"
          prop="helmet"
          :pose="failed ? 'droop' : 'q'"
          :mood="failed ? 'sad' : 'focus'"
        />
      </span>
    </div>
    <ol
      class="m-0 grid list-none grid-cols-2 gap-x-4 gap-y-2 p-0 sm:grid-cols-7 sm:gap-2"
      aria-label="분석 단계"
      data-section="progress-steps"
    >
      <li
        v-for="step in steps"
        :key="step.key"
        class="flex items-center gap-3 sm:flex-col sm:gap-1.5 sm:text-center"
        :data-step="step.key"
        :data-state="step.state"
        :aria-current="step.state === 'current' ? 'step' : undefined"
      >
        <span
          class="flex size-7 shrink-0 items-center justify-center font-num text-sm font-bold"
          aria-hidden="true"
        >
          <Check v-if="step.state === 'done'" class="size-6 text-success" stroke-width="3" />
          <X v-else-if="step.state === 'failed'" class="size-6 text-danger" stroke-width="3" />
          <Hammer v-else-if="step.state === 'current'" class="size-6" />
          <span v-else class="text-text-muted">·</span>
        </span>
        <span class="flex flex-col sm:items-center">
          <span :class="TEXT[step.state]">{{ step.label }}</span>
          <small class="text-xs" :class="STATE_TEXT[step.state]" data-role="step-state">{{
            STATE_LABEL[step.state]
          }}</small>
        </span>
      </li>
    </ol>
  </div>
</template>
