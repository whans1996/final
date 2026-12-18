<script setup>
// 최근 12주 학습 히트맵 (AU-1 AC50). GET /api/users/me/learning-heatmap 응답으로 주(열) × 요일(행, 월~일) 칸을 그리고,
// 하루 퀴즈 답 + 복습 평가 수를 진하기 4단계로 보인다. 칸은 그림(aria-hidden)이고 화면 읽기 프로그램은 요약 문장을 읽는다.
import { computed, ref } from 'vue'
import { fetchLearningHeatmap } from '@/api/learning'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'

const WEEKS = 12
const DAY_LABELS = ['월', '화', '수', '목', '금', '토', '일']
// 0 · 1~2 · 3~5 · 6 이상. 색만이 아니라 범례 글자로도 단계를 알린다
const LEVELS = [
  { min: 0, class: 'bg-surface-2', label: '없음' },
  { min: 1, class: 'bg-primary/25', label: '1~2' },
  { min: 3, class: 'bg-primary/60', label: '3~5' },
  { min: 6, class: 'bg-primary', label: '6 이상' },
]

const data = ref(null)
const loading = ref(true)
const error = ref('')
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchLearningHeatmap(WEEKS)
    if (!request.isCurrent()) return
    data.value = result ?? null
  } catch (e) {
    if (!request.isCurrent()) return
    error.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}
load()

/** 'YYYY-MM-DD' + n일 (UTC로 계산해 시간대와 무관) */
function addDays(iso, n) {
  const d = new Date(`${iso}T00:00:00Z`)
  d.setUTCDate(d.getUTCDate() + n)
  return d.toISOString().slice(0, 10)
}

function level(count) {
  let found = LEVELS[0]
  for (const l of LEVELS) if (count >= l.min) found = l
  return found
}

/** 열 = 주, 칸 = 월~일. 오늘 뒤 칸은 null(빈칸) */
const weeks = computed(() => {
  if (!data.value) return []
  const byDate = new Map((data.value.days ?? []).map((d) => [d.date, d]))
  const cols = []
  for (let w = 0; ; w++) {
    const start = addDays(data.value.from, w * 7)
    if (start > data.value.to) break
    const cells = []
    for (let i = 0; i < 7; i++) {
      const date = addDays(start, i)
      if (date > data.value.to) {
        cells.push(null)
        continue
      }
      const day = byDate.get(date)
      const quiz = day?.quiz ?? 0
      const review = day?.review ?? 0
      cells.push({ date, quiz, review, count: quiz + review, level: level(quiz + review) })
    }
    cols.push({ start, cells })
  }
  return cols
})

const totals = computed(() => {
  const days = data.value?.days ?? []
  return {
    days: days.length,
    quiz: days.reduce((s, d) => s + d.quiz, 0),
    review: days.reduce((s, d) => s + d.review, 0),
  }
})

function cellTitle(cell) {
  const [, m, d] = cell.date.split('-').map(Number)
  return `${m}월 ${d}일 퀴즈 ${cell.quiz} · 복습 ${cell.review}`
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-3" data-role="learning-heatmap">
    <p v-if="loading" class="m-0 text-sm text-text-muted">불러오는 중…</p>
    <div v-else-if="error" class="flex flex-wrap items-center gap-2 text-sm" role="alert">
      <span>{{ error }}</span>
      <button type="button" class="underline" data-action="retry-heatmap" @click="load">
        다시 시도
      </button>
    </div>
    <template v-else-if="data">
      <p class="m-0 text-sm" data-role="heatmap-summary">
        최근 {{ WEEKS }}주 동안 {{ totals.days }}일 공부했어요 · 퀴즈 {{ totals.quiz }}개 · 복습
        {{ totals.review }}개
      </p>
      <div class="flex gap-1 overflow-x-auto pb-1" aria-hidden="true">
        <div class="flex flex-col gap-1 pe-1 text-xs leading-none text-text-muted">
          <span v-for="(label, i) in DAY_LABELS" :key="label" class="flex h-3 items-center">
            {{ i % 2 === 0 ? label : '' }}
          </span>
        </div>
        <div v-for="col in weeks" :key="col.start" class="flex flex-col gap-1" data-week>
          <span
            v-for="(cell, i) in col.cells"
            :key="i"
            class="size-3 rounded-[3px]"
            :class="cell ? cell.level.class : ''"
            :title="cell ? cellTitle(cell) : undefined"
            :data-date="cell?.date"
            :data-count="cell?.count"
          />
        </div>
      </div>
      <p
        class="m-0 flex flex-wrap items-center gap-2 text-xs text-text-muted"
        data-role="heatmap-legend"
      >
        <span>하루 퀴즈·복습 수</span>
        <span v-for="l in LEVELS" :key="l.label" class="inline-flex items-center gap-1">
          <span class="size-3 rounded-[3px]" :class="l.class" aria-hidden="true" />{{ l.label }}
        </span>
      </p>
    </template>
  </div>
</template>
