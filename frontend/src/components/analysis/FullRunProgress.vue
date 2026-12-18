<script setup>
// 모든 파일 해설 진행 줄 (AX-1 AC19, spec 5절 "상태별 UI").
// OFF면 켜기 안내(주인에게 버튼), PENDING·RUNNING이면 "파일 n개 중 m개 해설", PARTIAL·FAILED면 사유와 주인에게 "빠진 것 다시 채우기".
import { computed } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  // GET /full-run 응답. 아직 못 받았으면 null
  run: { type: Object, default: null },
  mine: { type: Boolean, default: false },
  restarting: { type: Boolean, default: false },
  // 다시 채우기 요청 실패 문구
  error: { type: String, default: '' },
})

defineEmits(['restart'])

const PHASE_TEXT = {
  // AU-1 AC26: 진행 막대와 같은 수(해설 대상 파일)를 쓴다
  DIGEST: (p) => `모든 파일 해설이 뒤에서 계속돼요 (${p.done}/${p.total})`,
  MODULE: (p) => `모듈·층 ${p.total}개 중 ${p.done}개 요약`,
}

const status = computed(() => props.run?.status ?? null)
const current = computed(() => {
  const phases = props.run?.phases ?? []
  return (
    phases.find((p) => p.phase === props.run?.phase) ??
    phases.find((p) => p.status === 'RUNNING') ??
    null
  )
})
const progressText = computed(() => {
  const p = current.value
  if (!p || !PHASE_TEXT[p.phase] || p.total === 0) return '모든 파일 해설을 준비하고 있어요.'
  return PHASE_TEXT[p.phase](p)
})
const reason = computed(() =>
  props.run?.errorCode === 'LLM_BUDGET'
    ? '오늘 AI 사용량을 다 써서 멈췄어요.'
    : '일부 파일을 해설하지 못했어요.',
)
</script>

<template>
  <div
    v-if="status && status !== 'DONE'"
    class="flex flex-col gap-2 text-sm"
    data-section="full-run"
  >
    <template v-if="status === 'OFF'">
      <p class="m-0 text-text-muted" data-message="full-run-off">
        모든 파일 해설이 꺼져 있어요. 켜면 설명하지 않은 파일에도 짧은 해설과 모듈 요약이 붙어요.
      </p>
    </template>
    <template v-else-if="status === 'PENDING' || status === 'RUNNING'">
      <p class="m-0 font-num" role="status" data-message="full-run-progress">{{ progressText }}</p>
      <progress
        v-if="current && current.total > 0"
        class="h-1.5 w-full max-w-sm accent-primary"
        :max="current.total"
        :value="current.done"
        :aria-label="progressText"
      />
    </template>
    <p v-else class="m-0" data-message="full-run-partial">{{ reason }}</p>
    <div v-if="mine && status !== 'PENDING' && status !== 'RUNNING'">
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="full-run-restart"
        :loading="restarting"
        loading-label="요청하는 중…"
        @click="$emit('restart')"
      >
        {{ status === 'OFF' ? '모든 파일 해설 켜기' : '빠진 것 다시 채우기' }}
      </BaseButton>
    </div>
    <p v-if="error" class="m-0 text-danger" role="alert">{{ error }}</p>
  </div>
</template>
