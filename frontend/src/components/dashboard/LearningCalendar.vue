<script setup>
// 이번 달 학습 달력 (WP-7 AC27, AC23). 7열 <table>에 하루마다 ■ 목표 채움 · 연한 □ 읽기만 · "쉼" 쉬는 날 · 빈칸을
// 색이 아니라 모양·글자로 보이고, 칸마다 aria-label("12월 2일 쉬는 날")을 단다. 이전·다음 달은 밑줄 글자 둘이다.
// 처음은 이번 달이다. 다음 달은 이번 달에서 멈추고, 이전 달은 서버 hasPrevious(가입한 달보다 뒤)일 때만 보인다.
// NU-1e AC-E5: 달력 표는 그림(aria-hidden)이고, 화면 읽기 프로그램은 표 대신 문장 요약(data-calendar-summary)을 읽는다.
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchLearningCalendar } from '@/api/learning'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { todayInSeoul } from '@/utils/seoulDate'

const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']
const STATUS = {
  MET: { mark: '■', label: '목표 채움', class: 'text-text' },
  READ: { mark: '□', label: '읽기만 함', class: 'text-text-muted' },
  FREEZE: { mark: '쉼', label: '쉬는 날', class: 'text-text-muted text-xs' },
  NONE: { mark: '', label: '기록 없음', class: '' },
}

const data = ref(null)
const loading = ref(true)
const error = ref('')
const latest = useLatestRequest()
const thisMonth = todayInSeoul().slice(0, 7)
/** 마지막으로 요청한 달 (다시 시도는 실패한 그 달을 다시 부른다). undefined면 이번 달 */
const requested = ref(undefined)

async function load(month) {
  requested.value = month
  const request = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchLearningCalendar(month)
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

const month = computed(() => data.value?.month ?? thisMonth)
const monthLabel = computed(() => {
  const [y, m] = month.value.split('-').map(Number)
  return `${y}년 ${m}월`
})

function shift(ym, delta) {
  const [y, m] = ym.split('-').map(Number)
  const d = new Date(Date.UTC(y, m - 1 + delta, 1))
  return `${d.getUTCFullYear()}-${String(d.getUTCMonth() + 1).padStart(2, '0')}`
}

const days = computed(() => data.value?.days ?? [])
const hasPrev = computed(() => !!data.value?.hasPrevious)
const hasNext = computed(() => month.value < thisMonth)

// UC-9 U19: 이번 달이 처음이고(이전 달 없음) 기록이 하나도 없으면 빈 달력 대신 안내 한 줄과 오늘 복습 링크, 달력은 접어 둔다
const noRecords = computed(
  () =>
    month.value === thisMonth &&
    !hasPrev.value &&
    days.value.every((d) => !d.status || d.status === 'NONE'),
)
const showEmptyCalendar = ref(false)

// 그림(표) 대신 읽는 문장 요약 (NU-1e AC-E5). 이번 달이면 오늘 상태도 한 문장 더한다
const summaryText = computed(() => {
  const [, m] = month.value.split('-').map(Number)
  const count = (status) => days.value.filter((d) => d.status === status).length
  const parts = [`목표를 채운 날은 ${count('MET')}일`]
  if (count('READ')) parts.push(`읽기만 한 날은 ${count('READ')}일`)
  if (count('FREEZE')) parts.push(`쉬는 날은 ${count('FREEZE')}일`)
  let text = `${m}월에 ${parts.join(', ')}이에요.`
  if (month.value === thisMonth) {
    const today = days.value.find((d) => d.date === todayInSeoul())?.status
    if (today === 'MET') text += ' 오늘은 목표를 채웠어요.'
    else if (today === 'FREEZE') text += ' 오늘은 쉬는 날이에요.'
    else text += ' 오늘은 아직 채우지 않았어요.'
  }
  return text
})

/** 주마다 7칸. 그달이 아닌 칸은 null, 기록 범위 밖(가입 전·오늘 뒤) 날은 status 없음 */
const weeks = computed(() => {
  const [y, m] = month.value.split('-').map(Number)
  const first = new Date(Date.UTC(y, m - 1, 1)).getUTCDay()
  const length = new Date(Date.UTC(y, m, 0)).getUTCDate()
  const byDate = new Map(days.value.map((d) => [d.date, d]))
  const cells = Array.from({ length: first }, () => null)
  for (let day = 1; day <= length; day++) {
    const date = `${month.value}-${String(day).padStart(2, '0')}`
    cells.push({ day, date, record: byDate.get(date) ?? null })
  }
  while (cells.length % 7) cells.push(null)
  return Array.from({ length: cells.length / 7 }, (_, i) => cells.slice(i * 7, i * 7 + 7))
})

function cellLabel(cell) {
  const [, m] = month.value.split('-').map(Number)
  const base = `${m}월 ${cell.day}일`
  if (!cell.record) return base
  const status = STATUS[cell.record.status]
  return cell.record.count > 0
    ? `${base} ${status.label}, ${cell.record.count}개`
    : `${base} ${status.label}`
}
</script>

<template>
  <div class="flex flex-col gap-2" data-section="learning-calendar">
    <div class="flex flex-wrap items-baseline justify-between gap-2">
      <h3 class="m-0 text-base" data-month>{{ monthLabel }}</h3>
      <span class="flex gap-3 text-sm">
        <button
          v-if="hasPrev"
          type="button"
          class="cursor-pointer border-0 bg-transparent p-0 text-text-muted underline"
          data-action="prev-month"
          @click="load(shift(month, -1))"
        >
          이전 달
        </button>
        <button
          v-if="hasNext"
          type="button"
          class="cursor-pointer border-0 bg-transparent p-0 text-text underline"
          data-action="next-month"
          @click="load(shift(month, 1))"
        >
          다음 달
        </button>
      </span>
    </div>
    <p v-if="loading" role="status" class="m-0 text-sm text-text-muted">불러오는 중…</p>
    <div v-else-if="error" role="alert" class="flex flex-wrap items-center gap-2 text-sm">
      <span class="text-danger">{{ error }}</span>
      <button
        type="button"
        class="cursor-pointer border-0 bg-transparent p-0 underline"
        data-action="retry-calendar"
        @click="load(requested)"
      >
        다시 시도
      </button>
    </div>
    <div
      v-else-if="noRecords && !showEmptyCalendar"
      class="flex flex-col items-start gap-1 text-sm"
      data-message="calendar-empty"
    >
      <p class="m-0">첫 퀴즈를 풀면 여기에 ■가 채워져요.</p>
      <span class="flex flex-wrap gap-3">
        <RouterLink :to="{ name: 'today-review' }" data-action="calendar-start"
          >오늘 복습</RouterLink
        >
        <button
          type="button"
          class="cursor-pointer border-0 bg-transparent p-0 text-text-muted underline"
          data-action="show-calendar"
          @click="showEmptyCalendar = true"
        >
          달력 보기
        </button>
      </span>
    </div>
    <table
      v-else
      class="w-full table-fixed border-collapse text-center text-sm"
      aria-hidden="true"
      data-role="calendar-picture"
    >
      <caption class="sr-only">
        {{
          monthLabel
        }}
        학습 달력
      </caption>
      <thead>
        <tr>
          <th
            v-for="w in WEEKDAYS"
            :key="w"
            scope="col"
            class="py-1 text-xs font-normal text-text-muted"
          >
            {{ w }}
          </th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(week, i) in weeks" :key="i">
          <td
            v-for="(cell, j) in week"
            :key="j"
            class="h-10 border border-border align-top"
            :aria-label="cell ? cellLabel(cell) : undefined"
            :data-date="cell?.date"
            :data-status="cell?.record?.status"
          >
            <template v-if="cell">
              <span class="block text-xs text-text-muted" aria-hidden="true">{{ cell.day }}</span>
              <span
                v-if="cell.record"
                aria-hidden="true"
                :class="STATUS[cell.record.status].class"
                >{{ STATUS[cell.record.status].mark }}</span
              >
            </template>
          </td>
        </tr>
      </tbody>
    </table>
    <template v-if="!loading && !error && !(noRecords && !showEmptyCalendar)">
      <p class="m-0 text-xs text-text-muted" aria-hidden="true">
        ■ 목표 채움 · □ 읽기만 함 · 쉼 쉬는 날(달마다 2번)
      </p>
      <p class="sr-only" data-calendar-summary>{{ summaryText }}</p>
    </template>
  </div>
</template>
