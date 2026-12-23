<script setup>
// 시안(12-23) Plan: 이번 주에 다시 볼 카드를 날짜 묶음으로.
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { fetchReviewPlans, gradeReviewPlan, updateReviewPlanStatus } from '@/api/reviewPlans'
import { errorMessage } from '@/api/http'
import DcShell from '../../chrome/DcShell.vue'
import { addDays, daysBetween, shortDay } from './dates'

const WHY = { WRONG: '오답', WISH: '저장', MANUAL: '직접', INTERVIEW: '면접', NCS: '능력단위' }
const WEEKDAY = ['일', '월', '화', '수', '목', '금', '토']

const router = useRouter()
const today = ref('')
const late = ref([])
const week = ref([])
const busy = ref(false)
const loading = ref(true)
const error = ref('')

const days = computed(() => {
  const groups = []
  const push = (t, date, bg, list, soft) => {
    if (!list.length) return
    groups.push({
      t,
      s: shortDay(date),
      bg,
      items: list.map((plan) => ({
        plan,
        bg: soft ? '#EDF2F1' : '#fff',
        due: plan.planDate <= today.value,
      })),
    })
  }
  push('밀린 복습', late.value[0]?.planDate, '#FFD9C7', late.value, false)
  push(
    '오늘',
    today.value,
    '#FFD9C7',
    week.value.filter((p) => p.planDate === today.value),
    false,
  )
  const dates = [...new Set(week.value.map((p) => p.planDate))]
    .filter((d) => d > today.value)
    .sort()
  for (const date of dates) {
    const name =
      daysBetween(today.value, date) === 1
        ? '내일'
        : `${WEEKDAY[new Date(`${date}T00:00:00Z`).getUTCDay()]}요일`
    push(
      name,
      date,
      '#fff',
      week.value.filter((p) => p.planDate === date),
      true,
    )
  }
  return groups
})

const count = computed(() => late.value.length + week.value.length)
const due = computed(
  () => late.value.length > 0 || week.value.some((p) => p.planDate <= today.value),
)
const title = computed(() => (count.value ? `이번 주에 ${count.value}장을 다시 봐요` : '복습 계획'))

async function load() {
  loading.value = true
  error.value = ''
  try {
    const first = await fetchReviewPlans()
    today.value = first.today
    const data = await fetchReviewPlans({ from: first.today, to: addDays(first.today, 7) })
    late.value = (data.overdue ?? []).filter((p) => p.status === 'TODO')
    week.value = (data.items ?? []).filter((p) => p.status === 'TODO')
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}

function rate(row) {
  router.push(row.due ? `/review?plan=${row.plan.id}` : `/concepts/${row.plan.concept.id}`)
}

async function ok(row) {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    // 평가는 오늘·밀린 계획만 받는다. 미래 계획은 상태만 바꾼다
    if (row.due) await gradeReviewPlan(row.plan.id, 'GOOD')
    else await updateReviewPlanStatus(row.plan.id, 'DONE')
    late.value = late.value.filter((p) => p.id !== row.plan.id)
    week.value = week.value.filter((p) => p.id !== row.plan.id)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}

onMounted(load)
</script>

<template>
  <DcShell current="review" tab="복습계획">
    <div class="pg">
      <p v-if="loading" role="status">불러오는 중</p>
      <template v-else>
        <div class="r">
          <h1 class="g">{{ title }}</h1>
          <RouterLink class="b wt" to="/review/plans/manage" data-action="manage"
            >계획 관리</RouterLink
          >
          <RouterLink v-if="due" class="b or big" to="/review"
            >복습 시작<svg
              aria-hidden="true"
              width="22"
              height="22"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="3"
              stroke-linecap="round"
              stroke-linejoin="round"
              style="flex: none"
            >
              <path d="M4 12H20M14 6l6 6-6 6" />
            </svg>
          </RouterLink>
        </div>
        <p v-if="error" class="er" role="alert">
          {{ error }} <button type="button" class="lk" @click="load">다시 시도</button>
        </p>
        <div
          v-if="!count && !error"
          style="
            flex: 1;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            text-align: center;
            gap: 16px;
            min-height: 320px;
          "
        >
          <svg
            aria-hidden="true"
            width="220"
            height="30"
            fill="none"
            stroke-width="12"
            stroke-linecap="round"
          >
            <path d="M8 15H90" stroke="#FF5C1A" />
            <path d="M130 15H212" stroke="#C0CDCF" stroke-dasharray="1 22" />
          </svg>
          <h2 style="font-size: 32px; font-weight: 900">아직 복습할 카드가 없어요</h2>
          <p>기능을 읽으면서 카드를 복습에 추가해 보세요.</p>
          <RouterLink class="b or big" to="/analyses">배우러 가기</RouterLink>
        </div>
        <ol class="c" style="gap: 14px">
          <li
            v-for="d in days"
            :key="d.t + d.s"
            class="cols"
            :style="`display:grid;grid-template-columns:150px minmax(0,1fr);gap:16px;background:${d.bg};border-radius:28px;padding:20px 26px`"
          >
            <p>
              <strong style="font-size: 24px; font-weight: 900">{{ d.t }}</strong><br /><span
                class="s"
                >{{ d.s }}</span
              >
            </p>
            <ul class="c" style="gap: 8px">
              <li
                v-for="c in d.items"
                :key="c.plan.id"
                class="r"
                :style="`background:${c.bg};border-radius:20px;padding:8px 10px 8px 18px;gap:12px`"
              >
                <button
                  type="button"
                  style="
                    border: 0;
                    background: none;
                    text-align: left;
                    min-height: 44px;
                    flex: 1 1 200px;
                    font-weight: 800;
                    font-size: 18px;
                  "
                  @click="router.push(`/concepts/${c.plan.concept.id}`)"
                >
                  {{ c.plan.concept.name }}
                </button>
                <span class="t" style="background: #fff">{{ WHY[c.plan.reason] ?? '직접' }}</span>
                <button type="button" class="b wt" @click="rate(c)">복습하기</button>
                <button
                  type="button"
                  class="b ik"
                  :disabled="busy"
                  :aria-label="`${c.plan.concept.name} 복습 완료`"
                  @click="ok(c)"
                >
                  <svg
                    aria-hidden="true"
                    width="20"
                    height="20"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="3.4"
                    stroke-linecap="round"
                    stroke-linejoin="round"
                    style="flex: none"
                  >
                    <path d="M4 12l6 6L20 6" /></svg
                  >복습 완료
                </button>
              </li>
            </ul>
          </li>
        </ol>
      </template>
    </div>
  </DcShell>
</template>
