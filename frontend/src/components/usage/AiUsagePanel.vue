<script setup>
// SC-04 대시보드 "오늘 AI 사용량" (F-28a AC13). 종류마다 이름·쓴 횟수/한도 막대·남은 횟수, 맨 아래 다시 채워지는 시각.
// AU-1 AC59: 한도 면제(시연) 계정은 절을 그리지 않고, 오늘 쓴(0이 아닌) 기능만 화면 이름으로 보인다.
import { computed, onMounted } from 'vue'
import { useAiUsageStore } from '@/stores/aiUsage'
import AsyncState from '@/components/common/AsyncState.vue'

const NAMES = {
  ANALYSIS: '분석',
  INTERVIEW_FEEDBACK: '면접 답 피드백',
  FILE_EXPLANATION: '파일 설명',
  SELF_EXPLANATION: '내 말로 설명하기', // WP-7 AC33 (화면 이름, AU-1 AC59)
  COVER_LETTER: '자소서', // WP-9 AC8
  QA: '묻기', // WP-11 AC25
  FLOW: '실행 흐름', // 이슈 458
  SPEECH: '음성 받아쓰기', // FR-1e AC62
  // WP-4 AC3 추천 이유 LLM 호출 (한도를 넘으면 규칙 이유로 답하고 막지 않는다)
  RECOMMENDATION: '추천 카드',
}

const usage = useAiUsageStore()
const usedItems = computed(() => (usage.usage?.items ?? []).filter((item) => item.used > 0))

function percent(item) {
  if (item.limit <= 0) return 100
  return Math.min(100, Math.round((item.used / item.limit) * 100))
}

onMounted(() => {
  usage.refresh()
})
</script>

<template>
  <section v-if="!usage.usage?.exempt" class="flex min-w-0 flex-col gap-3" data-section="ai-usage">
    <h2 class="m-0">오늘 AI 사용량</h2>
    <AsyncState
      :loading="usage.loading && !usage.usage"
      :error="usage.usage ? '' : usage.error ? '불러오지 못했어요' : ''"
      @retry="usage.refresh()"
    >
      <template v-if="usage.usage">
        <p
          v-if="usedItems.length === 0"
          class="m-0 text-sm text-text-muted"
          data-message="no-usage"
        >
          오늘은 아직 AI 기능을 쓰지 않았어요
        </p>
        <ul v-else class="m-0 flex list-none flex-col gap-3 p-0">
          <li
            v-for="item in usedItems"
            :key="item.kind"
            class="flex flex-col gap-1"
            :data-usage="item.kind"
          >
            <div class="flex items-baseline justify-between gap-2 text-sm">
              <span class="font-semibold">{{ NAMES[item.kind] ?? item.kind }}</span>
              <span class="text-text-muted">
                {{ item.used }}/{{ item.limit }}회 ·
                <strong :class="item.remaining === 0 ? 'text-warning' : 'text-text'"
                  >{{ item.remaining }}회 남음</strong
                >
              </span>
            </div>
            <div
              class="h-2 overflow-hidden rounded-full bg-bg"
              role="progressbar"
              :aria-label="`${NAMES[item.kind] ?? item.kind} 사용량`"
              :aria-valuenow="Math.min(item.used, item.limit)"
              :aria-valuetext="`${item.used}/${item.limit}회, ${item.remaining}회 남음`"
              aria-valuemin="0"
              :aria-valuemax="item.limit"
            >
              <div
                class="h-full rounded-full"
                :class="item.remaining === 0 ? 'bg-warning' : 'bg-primary'"
                :style="{ width: `${percent(item)}%` }"
              />
            </div>
          </li>
        </ul>
        <p class="m-0 text-xs text-text-muted" data-message="resets">
          자정(한국 시간)에 다시 채워져요
        </p>
      </template>
    </AsyncState>
  </section>
</template>
