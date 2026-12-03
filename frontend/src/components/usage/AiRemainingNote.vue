<script setup>
// 남은 AI 횟수 한 줄 (F-28a AC11·AC12). 분석 요청·다시 분석·면접 답 입력이 함께 쓴다.
// 사용량을 모르면(불러오기 전·실패) 아무것도 보이지 않는다. 다 썼으면 안내 문구를 보인다 (버튼 비활성은 부모가 store로 정한다).
import { computed, onMounted } from 'vue'
import { useAiUsageStore } from '@/stores/aiUsage'

const props = defineProps({
  /** 'ANALYSIS' | 'INTERVIEW_FEEDBACK' */
  kind: { type: String, required: true },
})

const TEXT = {
  ANALYSIS: {
    remaining: (i) => `오늘 남은 분석 ${i.remaining}/${i.limit}회 · 자정에 다시 채워져요`,
    exhausted: '오늘 분석 횟수를 모두 썼어요. 내일 다시 요청할 수 있어요.',
  },
  INTERVIEW_FEEDBACK: {
    remaining: (i) => `오늘 남은 피드백 ${i.remaining}/${i.limit}회`,
    exhausted: '오늘 피드백 횟수를 모두 썼어요. 내일 다시 받을 수 있어요.',
  },
}

const usage = useAiUsageStore()
const item = computed(() => usage.item(props.kind))
const text = computed(() => TEXT[props.kind])

onMounted(() => {
  usage.load()
})
</script>

<template>
  <p
    v-if="item && text"
    class="m-0 text-xs"
    :class="item.remaining === 0 ? 'text-warning' : 'text-text-muted'"
    :data-remaining="kind"
    :role="item.remaining === 0 ? 'status' : undefined"
  >
    {{ item.remaining === 0 ? text.exhausted : text.remaining(item) }}
  </p>
</template>
