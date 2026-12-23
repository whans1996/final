<script setup>
// 팀 현황 주간 추이 (AU-1 AC50): 최근 4주(월요일 시작) 팀 퀴즈·복습 수를 가로 막대로. 막대는 그림(aria-hidden)이고
// 주마다 숫자 글자를 함께 둔다 (색만으로 알리지 않는다). 합계를 숨기는 팀(#454)은 weekly가 null이라 그리지 않는다.
import { computed } from 'vue'

const props = defineProps({
  /** [{ weekStart, quiz, review }] 오래된 순 */
  weeks: { type: Array, required: true },
})

const max = computed(() => Math.max(1, ...props.weeks.map((w) => w.quiz + w.review)))

function label(weekStart, i) {
  if (i === props.weeks.length - 1) return '이번 주'
  const [, m, d] = weekStart.split('-').map(Number)
  return `${m}/${d} 주`
}
function pct(n) {
  return `${Math.round((n / max.value) * 100)}%`
}
</script>

<template>
  <section
    class="flex min-w-0 flex-col gap-3 rounded-md bg-surface p-5 sm:p-7"
    data-section="team-weekly"
  >
    <h2 class="m-0 text-lg font-bold">주간 추이</h2>
    <ul class="m-0 flex list-none flex-col gap-3 ps-0">
      <li
        v-for="(week, i) in weeks"
        :key="week.weekStart"
        class="grid grid-cols-[4.5rem_1fr] items-center gap-x-3 gap-y-1 text-sm sm:grid-cols-[4.5rem_1fr_9rem]"
        :data-week="week.weekStart"
      >
        <span class="font-num text-text-muted">{{ label(week.weekStart, i) }}</span>
        <span class="flex h-3 min-w-0 overflow-hidden rounded-full bg-field" aria-hidden="true">
          <span class="h-full bg-primary" :style="{ width: pct(week.quiz) }" data-role="quiz-bar" />
          <span
            class="h-full bg-success"
            :style="{ width: pct(week.review) }"
            data-role="review-bar"
          />
        </span>
        <span class="col-start-2 font-num sm:col-start-auto" data-role="week-counts">
          퀴즈 {{ week.quiz }} · 복습 {{ week.review }}
        </span>
      </li>
    </ul>
    <p class="m-0 flex gap-3 text-sm text-text-muted">
      <span class="inline-flex items-center gap-1"
        ><span class="size-2.5 rounded-full bg-primary" aria-hidden="true" />퀴즈</span
      >
      <span class="inline-flex items-center gap-1"
        ><span class="size-2.5 rounded-full bg-success" aria-hidden="true" />복습</span
      >
    </p>
  </section>
</template>
