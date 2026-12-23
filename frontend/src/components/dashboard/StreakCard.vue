<script setup>
// FR-1g 연속 기록 (AC82·AC83): 연속 n일 · 이번 달 남은 쉼(프리즈) n개. 축하는 7일 연속 때만 (BE milestone이 7일만 준다).
// UX-18: "이번 주" 칸. 월~일 일곱 칸에 걸은 날(발자국)·쉰 날(의자)을 학습 달력 API로 채운다. 못 받으면 일곱 칸만 뺀다.
// XP·리그·리더보드는 없다 (결정 21). 연속이 0이면 "0일" 대신 시작 안내 한 줄.
import { computed, ref } from 'vue'
import { Armchair, Footprints } from 'lucide-vue-next'
import { fetchLearningCalendar } from '@/api/learning'
import BaseBadge from '@/components/common/BaseBadge.vue'
import FactLine from '@/components/common/FactLine.vue'
import { todayInSeoul } from '@/utils/seoulDate'

const props = defineProps({
  /** LearningSummaryResponse */
  summary: { type: Object, required: true },
})

const streak = computed(() => props.summary.streak ?? 0)
const facts = computed(() => [
  {
    label: '이번 달 남은 쉼',
    value: `${props.summary.freezesLeft ?? 0}개`,
    attrs: { 'data-stat': 'freezes-left' },
  },
])

// 이번 주 (월요일부터). 주가 두 달에 걸치면 두 달을 함께 부른다
const DAY_MS = 86_400_000
const today = todayInSeoul()
const week = (() => {
  const base = Date.parse(`${today}T00:00:00Z`)
  const monday = base - ((new Date(base).getUTCDay() + 6) % 7) * DAY_MS
  return ['월', '화', '수', '목', '금', '토', '일'].map((name, i) => ({
    name,
    date: new Date(monday + i * DAY_MS).toISOString().slice(0, 10),
  }))
})()
const records = ref(null)
async function loadWeek() {
  try {
    const months = [...new Set(week.map((d) => d.date.slice(0, 7)))].filter(
      (m) => m <= today.slice(0, 7),
    )
    // 가입한 달보다 앞은 400이라 그 달만 없는 것으로 본다
    const results = await Promise.allSettled(months.map((m) => fetchLearningCalendar(m)))
    const days = results.flatMap((r) => r.value?.days ?? [])
    if (results.some((r) => r.value)) records.value = new Map(days.map((d) => [d.date, d.status]))
  } catch {
    // 일곱 칸 없이 연속 기록만 보인다
  }
}
loadWeek()
const DAY_STATES = {
  MET: { icon: Footprints, text: '목표를 채웠어요', class: 'bg-way-soft' },
  READ: { icon: Footprints, text: '읽기만 했어요', class: 'bg-code-bg' },
  FREEZE: { icon: Armchair, text: '쉬어 갔어요', class: 'bg-primary-soft' },
}
const EMPTY_DAY = { icon: null, text: '', class: 'bg-code-bg text-text-muted' }
const weekDays = computed(() =>
  week.map((d) => ({
    ...d,
    ...(DAY_STATES[records.value?.get(d.date)] ?? EMPTY_DAY),
    today: d.date === today,
  })),
)
</script>

<template>
  <div class="flex h-full flex-col gap-3" data-role="streak">
    <div class="flex flex-wrap items-baseline justify-between gap-x-3">
      <h2 class="m-0 text-lg">이번 주</h2>
      <span v-if="streak > 0" class="text-sm font-bold" data-field="streak"
        >연속 {{ streak }}일</span
      >
    </div>
    <ol v-if="records" class="m-0 grid list-none grid-cols-7 gap-1.5 p-0 sm:gap-2" data-role="week">
      <li
        v-for="d in weekDays"
        :key="d.date"
        class="flex min-h-16 flex-col items-center justify-end gap-1 rounded-[12px] pb-1.5 text-sm font-bold"
        :class="[d.class, d.today ? 'ring-2 ring-way' : '']"
        :data-day="d.date"
        :aria-current="d.today ? 'date' : undefined"
      >
        <component :is="d.icon" v-if="d.icon" class="size-5.5" aria-hidden="true" />
        <span>{{ d.name }}</span>
        <span v-if="d.text" class="sr-only">{{ d.text }}</span>
      </li>
    </ol>
    <p v-if="!(streak > 0)" class="m-0 text-sm font-semibold" data-field="streak-start">
      오늘 목표를 채우면 연속 기록이 시작돼요
    </p>
    <FactLine
      :items="facts"
      class="font-sans! text-xs"
      title="하루 쉬어도 쉼이 남아 있으면 연속이 이어져요."
    />
    <p class="sr-only">하루 쉬어도 쉼이 남아 있으면 연속이 이어져요.</p>
    <p v-if="summary.milestone === 7" class="m-0" role="status" data-milestone>
      <BaseBadge tone="primary">7일 연속 학습했어요</BaseBadge>
    </p>
  </div>
</template>
