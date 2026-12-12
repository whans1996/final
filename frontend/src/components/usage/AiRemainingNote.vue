<script setup>
// 남은 AI 횟수 한 줄 (F-28a AC11·AC12, F-28b AC12, WP-9 AC22). 분석 요청·다시 분석·면접 답 입력·파일 설명 요청·자소서 확인이 함께 쓴다.
// 줄은 늘 라이브 영역(role="status")으로 두고 글만 바꾼다: 사용량을 모르면(불러오기 전·실패) 비워 두고, 다 썼으면 안내 문구.
// 남은 횟수 줄에는 차감 규칙을 같은 문구로 붙이고, 서비스가 AI를 잠시 멈췄으면(aiAvailable=false) 그 안내를 보인다 (WP-2 AC24, P3).
// 버튼 비활성은 부모가 store로 정하고 aria-describedby로 이 줄의 id를 가리킨다.
// fresh면 마운트할 때 늘 다시 부른다: 다른 화면에서 받은 "다 썼음" 값이 그 사이 실패한 요청으로 줄었을 수 있다 (분석 요청·다시 실행).
import { computed, onMounted } from 'vue'
import { useAiUsageStore } from '@/stores/aiUsage'
import { NO_CHARGE_NOTE, PAUSED_NOTE } from '@/utils/aiUsageText'

const props = defineProps({
  /** 'ANALYSIS' | 'INTERVIEW_FEEDBACK' | 'FILE_EXPLANATION' | 'SELF_EXPLANATION' | 'COVER_LETTER' | 'QA' | 'FLOW' */
  kind: { type: String, required: true },
  /** 버튼의 aria-describedby가 가리킬 id */
  id: { type: String, required: true },
  /** 마운트할 때 저장된 값을 쓰지 않고 다시 부를지 */
  fresh: { type: Boolean, default: false },
})

const TEXT = {
  ANALYSIS: {
    remaining: (i) => `오늘 남은 분석 ${i.remaining}/${i.limit}회 · ${NO_CHARGE_NOTE}`,
    exhausted: '오늘 분석 횟수를 모두 썼어요. 내일 다시 요청할 수 있어요.',
  },
  INTERVIEW_FEEDBACK: {
    remaining: (i) => `오늘 남은 피드백 ${i.remaining}/${i.limit}회 · ${NO_CHARGE_NOTE}`,
    exhausted: '오늘 피드백 횟수를 모두 썼어요. 내일 다시 받을 수 있어요.',
  },
  FILE_EXPLANATION: {
    remaining: (i) => `오늘 남은 파일 설명 ${i.remaining}/${i.limit}회 · ${NO_CHARGE_NOTE}`,
    exhausted: '오늘 파일 설명 횟수를 모두 썼어요. 내일 다시 받을 수 있어요.',
  },
  // WP-7 AC33: 내 말로 설명하기 피드백
  SELF_EXPLANATION: {
    remaining: (i) => `오늘 남은 설명 피드백 ${i.remaining}/${i.limit}회 · ${NO_CHARGE_NOTE}`,
    exhausted: '오늘 설명 피드백 횟수를 모두 썼어요. 내일 다시 받을 수 있어요.',
  },
  // WP-9 AC22: 자소서 확인·쓸 거리 찾기를 합쳐 센다
  COVER_LETTER: {
    remaining: (i) => `오늘 남은 자소서 확인 ${i.remaining}/${i.limit}회 · ${NO_CHARGE_NOTE}`,
    exhausted: '오늘 자소서 확인 횟수를 모두 썼어요. 내일 다시 확인할 수 있어요.',
  },
  // WP-11 AC30: 코드 질문
  QA: {
    remaining: (i) => `오늘 남은 질문 ${i.remaining}/${i.limit}회 · ${NO_CHARGE_NOTE}`,
    exhausted: '오늘 코드 질문 횟수를 모두 썼어요. 내일 다시 물을 수 있어요.',
  },
  // 이슈 458: 실행 흐름 만들기·다시 만들기 (지운 흐름도 센다)
  FLOW: {
    remaining: (i) => `오늘 남은 실행 흐름 ${i.remaining}/${i.limit}회 · ${NO_CHARGE_NOTE}`,
    exhausted: '오늘 실행 흐름 만들기 횟수를 모두 썼어요. 내일 다시 만들 수 있어요.',
  },
}

const usage = useAiUsageStore()
const item = computed(() => usage.item(props.kind))
const paused = computed(() => usage.isPaused())
const message = computed(() => {
  if (paused.value) return PAUSED_NOTE
  const text = TEXT[props.kind]
  if (!item.value || !text) return ''
  return item.value.remaining === 0 ? text.exhausted : text.remaining(item.value)
})

onMounted(() => {
  if (props.fresh) usage.refresh()
  else usage.load()
})
</script>

<template>
  <p
    :id="id"
    class="m-0 text-xs"
    :class="paused || item?.remaining === 0 ? 'text-warning' : 'text-text-muted'"
    :data-remaining="kind"
    role="status"
  >
    {{ message }}
  </p>
</template>
