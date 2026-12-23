<script setup>
// 팀 현황 주간 추이 (AU-1 AC50): 최근 4주(월요일 시작) 팀 퀴즈·복습 수를 쌓은 막대로. 막대는 그림(aria-hidden)이고
// 주마다 숫자 글자를 함께 둔다 (색만으로 알리지 않는다). 합계를 숨기는 팀(#454)은 weekly가 null이라 그리지 않는다.
import { computed } from 'vue'

const props = defineProps({
  /** [{ weekStart, quiz, review }] 오래된 순 */
  weeks: { type: Array, required: true },
})

const max = computed(() => Math.max(1, ...props.weeks.map((w) => w.quiz + w.review)))

const isNow = (i) => i === props.weeks.length - 1
const tone = (i) => (isNow(i) ? 'bg-way' : 'bg-rail')
function label(weekStart, i) {
  if (isNow(i)) return '이번 주'
  const [, m, d] = weekStart.split('-').map(Number)
  return `${m}/${d} 주`
}
function pct(n) {
  return `${Math.round((n / max.value) * 100)}%`
}
</script>

<template>
  <section
    class="flex min-w-0 flex-col gap-4 rounded-md bg-surface p-5 sm:p-6"
    data-section="team-weekly"
  >
    <h2 class="m-0 text-lg font-bold">주간 추이</h2>
    <!-- UX-18 시안 teamstatus: 이번 주만 주황 막대. 아래 진한 칸이 퀴즈, 위 연한 칸이 복습이고 수는 글자로 적는다 -->
    <ul class="m-0 flex list-none items-end justify-center gap-2 ps-0 sm:gap-6">
      <li
        v-for="(week, i) in weeks"
        :key="week.weekStart"
        class="flex max-w-28 min-w-0 flex-1 flex-col gap-1.5 text-center text-sm"
        :data-week="week.weekStart"
      >
        <span class="order-3 text-text-muted">{{ `${label(week.weekStart, i)} ` }}</span>
        <span class="order-2 flex h-36 flex-col-reverse" aria-hidden="true">
          <span
            class="w-full shrink-0"
            :class="tone(i)"
            :style="{ height: pct(week.quiz) }"
            data-role="quiz-bar"
          />
          <span
            class="w-full shrink-0 rounded-t-[10px] opacity-55"
            :class="tone(i)"
            :style="{ height: pct(week.review) }"
            data-role="review-bar"
          />
        </span>
        <span
          class="order-1 leading-snug"
          :class="{ 'font-bold': isNow(i) }"
          data-role="week-counts"
        >
          <span class="inline-block">퀴즈 {{ week.quiz }}</span> ·
          <span class="inline-block">복습 {{ week.review }}</span>
        </span>
      </li>
    </ul>
    <p class="m-0 flex justify-center gap-4 text-sm text-text-muted">
      <span class="inline-flex items-center gap-1.5"
        ><span class="size-3 rounded-[4px] bg-way" aria-hidden="true" />퀴즈</span
      >
      <span class="inline-flex items-center gap-1.5"
        ><span class="size-3 rounded-[4px] bg-way opacity-55" aria-hidden="true" />복습</span
      >
    </p>
  </section>
</template>
