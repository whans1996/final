<script setup>
// SC-11 복습 계획 (F-15 AC9·AC10). 오늘부터 7일의 복습 카드와 밀린 복습을 보고 완료를 체크한다.
// 기간 이동은 서버가 준 today·from을 기준으로 ±7일을 계산한다 (브라우저 시계를 쓰지 않는다).
// 빈 상태 아래에는 맞춤 추천 3개를 보여 준다 (F-16 AC10). 체크나 DONE 삭제에 성공하면 진행 중인 복습 챌린지 달성도를 목록 뒤에 보인다 (#211).
// 체크가 DONE으로 성공하면 그 항목에 ○를 그리고(NU-1f AC-F3, ReviewPlanItem), 오늘 복습을 그 체크로 다 끝내면 배너를 보인다.
// 색종이(U-1c RewardBurst)는 NU-1f에서 지웠다: 물음길 금지 목록 "폭죽을 쓰지 않는다", 화면 대표 연출은 체크 ○ 하나 (spec 5.4·AC-G5, #519).
// 그 체크의 doneAt을 챌린지 달성도의 since로 넘겨 방금 달성을 축하한다 (U-1c AC7~AC9).
// 밀린 복습은 DONE이 되면 목록에서 빠지는데, ○를 다 그릴 때까지(LINGER_MS = RedPen PEN_MS.circle) 체크된 채 남겼다가 뺀다
// (동작 줄이기면 바로 뺀다).
// WP-7 AC31(U9): 오늘·밀린 TODO의 체크는 "알았음"(GOOD) 평가이고 생긴 다음 회차를 기간 안이면 목록에 넣는다. 평가로 끝낸 항목을
// 풀면 평가를 되돌린다(다음 회차를 뺀다). 미래 TODO는 아직 평가할 수 없어(REVIEW_PLAN_003) 지금처럼 완료 체크다. 오늘·밀린 TODO
// 옆에는 "평가하기"(/review?plan=id). 삭제는 그 자리에 "삭제했어요 · 되돌리기"를 UNDO_MS 보이고, 지나거나 화면을 떠날 때·기간을
// 옮길 때 그때 DELETE를 보낸다.
// NU-3 AC9: 복습 한 화면(ReviewHubView)의 "이번 주 계획" 탭(/review?tab=plans)으로 embedded일 때는 제목이 h2이고 바깥 폭을 뺀다.
// 기간 쿼리(?from=&to=)는 다른 쿼리(tab)를 지키며 바꾼다.
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ArrowRight } from 'lucide-vue-next'
import {
  deleteReviewPlan,
  fetchReviewPlans,
  gradeReviewPlan,
  undoGrade,
  updateReviewPlanStatus,
} from '@/api/reviewPlans'
import { errorMessage } from '@/api/http'
import ChallengeProgressNotice from '@/components/challenge/ChallengeProgressNotice.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import NcsPlanAdder from '@/components/reviewplan/NcsPlanAdder.vue'
import ReviewPlanItem from '@/components/reviewplan/ReviewPlanItem.vue'
import RecommendationList from '@/components/recommendation/RecommendationList.vue'
import ReviewDayComplete from '@/components/reward/ReviewDayComplete.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { PEN_MS } from '@/components/motion/RedPen.vue'
import { todayAllDone } from '@/utils/reward'
import { useLatestRequest } from '@/composables/useLatestRequest'

const props = defineProps({
  /** 복습 한 화면의 탭 안 (NU-3 AC9): 제목 h2, 바깥 폭 없음 */
  embedded: { type: Boolean, default: false },
})

const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']
/** 삭제를 되돌릴 수 있는 시간 (WP-7 AC31) */
const UNDO_MS = 5000
const PERIOD_DAYS = 7
/** 방금 끝낸 밀린 복습을 남겨 두는 시간: 체크칸 ○(RedPen circle)를 다 그릴 때까지 (NU-1f AC-F3) */
const LINGER_MS = PEN_MS.circle

const data = ref(null)
const loading = ref(true)
const loadError = ref('')

/** 계획 id → 요청 중 표시할 체크 값 */
const pendingChecked = ref({})
/** 계획 id → 요청 중 여부 */
const busy = ref({})
/** 계획 id → 항목 아래 에러 */
const itemErrors = ref({})
/** 체크·DONE 삭제에 성공할 때마다 올린다. 0이면 챌린지 달성도를 숨긴다 (#211) */
const statusChanges = ref(0)
/** 계획 id → 방금 DONE이 된 체크의 키 (U-1c AC7, ReviewPlanItem pop: 이 항목만 ○를 그린다). 다시 불러오거나 TODO로 되돌리면 지운다 */
const justDone = ref({})
let popSeq = 0
/** 마지막으로 DONE이 된 체크의 doneAt. 챌린지 방금 달성 판정에 쓴다 (U-1c AC9) */
const reviewSince = ref(null)
const reduced = useReducedMotion()
/** ○를 그리는 동안 남긴 밀린 복습 DONE 항목을 빼는 타이머 */
let leaveTimers = []
/** 계획 id → 지우기 직전(되돌리기 가능)인 항목과 타이머 (WP-7 AC31) */
const pendingDeletes = ref({})
const deleteTimers = new Map()
// UC-5 U16: 탭을 닫거나 새로고침해도 되돌리기를 기다리던 삭제가 보내지게 keepalive로 보낸다
// 뒤로 가기 캐시(BFCache)로 다시 보이면 보낸 삭제를 화면에도 반영하고 목록을 다시 부른다 (PR #499 Codex)
function sendDeletesOnHide() {
  for (const [id, timer] of deleteTimers) {
    clearTimeout(timer)
    deleteReviewPlan(id, { keepalive: true }).catch(() => {})
    removeFromLists(id)
  }
  deleteTimers.clear()
  pendingDeletes.value = {}
}
function reloadOnRestore(event) {
  if (event.persisted) load(lastPeriod)
}
window.addEventListener('pagehide', sendDeletesOnHide)
window.addEventListener('pageshow', reloadOnRestore)
onBeforeUnmount(() => {
  window.removeEventListener('pagehide', sendDeletesOnHide)
  window.removeEventListener('pageshow', reloadOnRestore)
  leaveTimers.forEach(clearTimeout)
  // 화면을 떠나면 되돌리기를 기다리던 삭제를 바로 보낸다 (결과는 볼 화면이 없다)
  for (const [id, timer] of deleteTimers) {
    clearTimeout(timer)
    deleteReviewPlan(id).catch(() => {})
  }
  deleteTimers.clear()
})

const isTodo = (item) => item.status === 'TODO'
/** 오늘 복습을 모두 마쳤는지 (U-1c AC8). ○를 그리는 동안 남긴 밀린 복습 DONE 항목은 끝난 것으로 본다 */
const todayDone = computed(() =>
  todayAllDone(data.value && { ...data.value, overdue: data.value.overdue.filter(isTodo) }),
)

function toUtc(date) {
  const [y, m, d] = date.split('-').map(Number)
  return new Date(Date.UTC(y, m - 1, d))
}

function addDays(date, days) {
  const value = toUtc(date)
  value.setUTCDate(value.getUTCDate() + days)
  return value.toISOString().slice(0, 10)
}

/** '2026-11-20' → '11월 20일' */
function monthDay(date) {
  const value = toUtc(date)
  return `${value.getUTCMonth() + 1}월 ${value.getUTCDate()}일`
}

// UX-5 밑줄 글자 버튼 (이전 7일·오늘)
const TEXT_BUTTON =
  'inline-flex min-h-11 cursor-pointer items-center border-0 bg-transparent p-0 text-sm text-text underline underline-offset-4 hover:text-evidence focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:cursor-wait disabled:text-text-muted'

const periodLabel = computed(() =>
  data.value ? `${monthDay(data.value.from)} ~ ${monthDay(data.value.to)}` : '',
)

/** 밀린 복습은 기간이 오늘부터 시작할 때만 보인다 (AC9) */
const overdue = computed(() =>
  data.value && data.value.from === data.value.today ? data.value.overdue : [],
)

const groups = computed(() => {
  const byDate = new Map()
  for (const item of data.value?.items ?? []) {
    if (!byDate.has(item.planDate)) byDate.set(item.planDate, [])
    byDate.get(item.planDate).push(item)
  }
  return [...byDate].map(([date, items]) => ({ date, items }))
})

/** 밀린 복습 개수. ○를 그리는 동안 남긴 DONE 항목은 세지 않는다 */
const overdueCount = computed(() => overdue.value.filter(isTodo).length)

/** 이 기간에 아직 남은 복습 수 (큰 제목, UX-17) */
const todoCount = computed(
  () => overdueCount.value + (data.value?.items ?? []).filter(isTodo).length,
)
/** 지금 시작할 복습(오늘·밀린)이 있는지 */
const hasDue = computed(
  () => overdueCount.value > 0 || (data.value?.items ?? []).some((item) => isDue(item)),
)
/** 날짜 칸의 큰 이름: 오늘 · 내일 · 요일 */
function dayName(date) {
  if (date === data.value.today) return '오늘'
  if (date === addDays(data.value.today, 1)) return '내일'
  return `${WEEKDAYS[toUtc(date).getUTCDay()]}요일`
}
const DAY =
  'grid grid-cols-1 gap-x-6 gap-y-3 rounded-md p-4 sm:p-5 lg:grid-cols-[9.5rem_minmax(0,1fr)]'

const isEmpty = computed(() => overdue.value.length === 0 && groups.value.length === 0)

/** 빈 상태가 보이는 중인지 (불러오기·에러가 아닐 때) */
const showingEmpty = computed(
  () => !loading.value && !loadError.value && !!data.value && isEmpty.value,
)

// 추천은 처음 빈 상태가 될 때 한 번만 부른다. 이후에는 숨기기만 해서 기간을 옮겨도 다시 부르지 않는다 (F-16 AC10)
const recommendationsStarted = ref(false)
watch(showingEmpty, (empty) => {
  if (empty) recommendationsStarted.value = true
})

// 다시 시도가 실패한 그 기간을 다시 부르도록 마지막 요청 기간을 기억한다 (undefined = 오늘부터)
let lastPeriod

// K-2b "능력단위로 담기"를 한 번이라도 열었는지 (열 때 NcsPlanAdder를 마운트)
const ncsAddOpened = ref(false)
function onNcsAddToggle(event) {
  if (event.target.open) ncsAddOpened.value = true
}

// 능력단위 담기(@added)는 불러오는 중에도 다시 부를 수 있어, 먼저 보낸 응답이 늦게 와 방금 담은 항목을 덮지 않게 최신 요청만 반영한다 (#250)
const latest = useLatestRequest()

const route = useRoute()
const router = useRouter()
const DATE = /^\d{4}-\d{2}-\d{2}$/

// UC-5 U16: 보고 있는 기간을 주소(?from=&to=)에 남겨 새로고침·뒤로 가기에도 그 기간을 보인다. "오늘"이면 지운다
function syncPeriodQuery(period) {
  const query = { ...route.query }
  if (period?.from && period?.to) Object.assign(query, { from: period.from, to: period.to })
  else {
    delete query.from
    delete query.to
  }
  if (query.from === route.query.from && query.to === route.query.to) return
  router.replace({ query })
}

function periodFromQuery() {
  const { from, to } = route.query
  return typeof from === 'string' && typeof to === 'string' && DATE.test(from) && DATE.test(to)
    ? { from, to }
    : undefined
}

async function load(period) {
  const deletes = flushDeletes()
  const request = latest.begin()
  lastPeriod = period
  syncPeriodQuery(period)
  loading.value = true
  loadError.value = ''
  try {
    // 지운 항목이 DELETE보다 먼저 처리된 GET 응답으로 다시 나타나지 않게 삭제가 끝난 뒤 부른다 (reviewer 권장)
    if (deletes.length) await Promise.allSettled(deletes)
    if (!request.isCurrent()) return
    const result = await fetchReviewPlans(period)
    if (!request.isCurrent()) return
    data.value = result
    itemErrors.value = {}
    justDone.value = {}
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

function move(days) {
  const from = addDays(data.value.from, days)
  load({ from, to: addDays(from, PERIOD_DAYS - 1) })
}

function checkedOf(item) {
  return pendingChecked.value[item.id] ?? item.status === 'DONE'
}

function replace(updated) {
  const items = data.value.items.map((item) => (item.id === updated.id ? updated : item))
  const linger = !reduced.value && data.value.overdue.some((item) => item.id === updated.id)
  const overdueItems = data.value.overdue
    .map((item) => (item.id === updated.id ? updated : item))
    // 다른 항목은 그대로 둔다 (○를 그리는 중인 DONE 항목은 자기 타이머가 뺀다)
    .filter((item) => item.id !== updated.id || isTodo(item) || linger)
  data.value = { ...data.value, items, overdue: overdueItems }
  if (linger && !isTodo(updated)) {
    leaveTimers.push(setTimeout(() => dropDoneOverdue(updated.id), LINGER_MS))
  }
}

/** ○를 다 그렸는데 되돌리기 요청 중이라 빼기를 미룬 밀린 복습 id. 요청이 끝나면 다시 본다 */
const deferredDrops = new Set()

/** ○를 다 그린 밀린 복습 항목을 뺀다. 그 사이 TODO로 되돌렸거나 되돌리는 중이면 남긴다 */
function dropDoneOverdue(id) {
  if (!data.value) return
  if (busy.value[id]) {
    deferredDrops.add(id)
    return
  }
  const overdueItems = data.value.overdue.filter((item) => item.id !== id || isTodo(item))
  if (overdueItems.length !== data.value.overdue.length) {
    data.value = { ...data.value, overdue: overdueItems }
  }
}

function removeFromLists(id) {
  data.value = {
    ...data.value,
    items: data.value.items.filter((item) => item.id !== id),
    overdue: data.value.overdue.filter((item) => item.id !== id),
  }
}

async function run(item, request, onSuccess) {
  busy.value = { ...busy.value, [item.id]: true }
  itemErrors.value = { ...itemErrors.value, [item.id]: '' }
  try {
    onSuccess(await request())
  } catch (error) {
    itemErrors.value = { ...itemErrors.value, [item.id]: errorMessage(error) }
  } finally {
    busy.value = { ...busy.value, [item.id]: false }
  }
}

/** 오늘·밀린 TODO인지 (평가 버튼을 보이고 체크를 평가로 보낸다, WP-7 AC31) */
const isDue = (item) => isTodo(item) && !!data.value && item.planDate <= data.value.today

/** 기간 안의 날짜면 목록에 넣는다 (날짜 순, 같은 날은 뒤에) */
function insertPlan(next) {
  if (!next || next.planDate < data.value.from || next.planDate > data.value.to) return
  if (data.value.items.some((item) => item.id === next.id)) return
  const items = [...data.value.items]
  const at = items.findIndex((item) => item.planDate > next.planDate)
  items.splice(at === -1 ? items.length : at, 0, next)
  data.value = { ...data.value, items }
}

/** 평가를 되돌리면 서버가 지운 다음 회차(같은 카드의 다른 TODO)를 뺀다 */
function dropNextOf(plan) {
  const isNext = (item) =>
    item.id !== plan.id && item.concept.id === plan.concept.id && isTodo(item)
  data.value = {
    ...data.value,
    items: data.value.items.filter((item) => !isNext(item)),
    overdue: data.value.overdue.filter((item) => !isNext(item)),
  }
}

/** 체크 요청: 오늘·밀린 TODO는 알았음 평가, 평가로 끝낸 항목 풀기는 평가 되돌리기, 나머지는 상태 바꾸기 */
async function checkRequest(item, checked) {
  if (checked && isDue(item)) {
    const { plan, nextPlan } = await gradeReviewPlan(item.id, 'GOOD')
    insertPlan(nextPlan)
    return plan
  }
  if (!checked && item.status === 'DONE' && item.grade) {
    const { plan } = await undoGrade(item.id)
    dropNextOf(plan)
    return plan
  }
  return updateReviewPlanStatus(item.id, checked ? 'DONE' : 'TODO')
}

async function toggle(item, checked) {
  pendingChecked.value = { ...pendingChecked.value, [item.id]: checked }
  await run(
    item,
    () => checkRequest(item, checked),
    (updated) => {
      replace(updated)
      markJustDone(item, updated)
      statusChanges.value += 1
    },
  )
  const rest = { ...pendingChecked.value }
  delete rest[item.id]
  pendingChecked.value = rest
  if (deferredDrops.delete(item.id)) dropDoneOverdue(item.id)
}

function markJustDone(before, updated) {
  const rest = { ...justDone.value }
  delete rest[updated.id]
  if (before.status !== 'DONE' && updated.status === 'DONE') {
    rest[updated.id] = ++popSeq
    reviewSince.value = updated.doneAt
  }
  justDone.value = rest
}

/** 삭제를 누르면 그 자리에 되돌리기를 UNDO_MS 보이고, 지나면 지운다 (WP-7 AC31) */
function remove(item) {
  if (pendingDeletes.value[item.id]) return
  pendingDeletes.value = { ...pendingDeletes.value, [item.id]: true }
  deleteTimers.set(
    item.id,
    setTimeout(() => commitDelete(item), UNDO_MS),
  )
}

function undoRemove(item) {
  clearTimeout(deleteTimers.get(item.id))
  deleteTimers.delete(item.id)
  const rest = { ...pendingDeletes.value }
  delete rest[item.id]
  pendingDeletes.value = rest
}

/** 기간을 옮기거나 다시 부르기 전에 기다리던 삭제를 바로 보낸다. 보낸 요청들의 Promise를 돌려준다 */
function flushDeletes() {
  const sent = []
  for (const id of deleteTimers.keys()) {
    const item = [...(data.value?.items ?? []), ...(data.value?.overdue ?? [])].find(
      (candidate) => candidate.id === id,
    )
    clearTimeout(deleteTimers.get(id))
    deleteTimers.delete(id)
    sent.push(item ? commitDelete(item) : deleteReviewPlan(id).catch(() => {}))
  }
  pendingDeletes.value = {}
  return sent
}

function commitDelete(item) {
  deleteTimers.delete(item.id)
  const rest = { ...pendingDeletes.value }
  delete rest[item.id]
  pendingDeletes.value = rest
  return run(
    item,
    () => deleteReviewPlan(item.id),
    () => {
      removeFromLists(item.id)
      // DONE 계획을 지우면 서버 달성도가 줄어든다 (F-25 AC5)
      if (item.status === 'DONE') statusChanges.value += 1
    },
  )
}

load(periodFromQuery())

// 같은 화면에서 주소의 기간만 바뀌면(사이드바 "복습 계획", 뒤로·앞으로) 그 기간을 다시 부른다 (PR 501 Codex).
// load가 쓰는 router.replace는 lastPeriod와 같아 다시 부르지 않는다
const samePeriod = (a, b) =>
  (a?.from ?? null) === (b?.from ?? null) && (a?.to ?? null) === (b?.to ?? null)
watch(
  () => [route.path, route.query.from, route.query.to],
  ([path], [prevPath]) => {
    if (path !== prevPath) return
    const period = periodFromQuery()
    if (!samePeriod(period, lastPeriod)) load(period)
  },
)
</script>

<template>
  <section class="flex flex-col gap-4">
    <!-- AU-1 AC38: 복습 한 화면 안에서는 탭 이름이 제목을 대신한다 (읽기 프로그램용 제목만 남김) -->
    <component :is="props.embedded ? 'h2' : 'h1'" :class="props.embedded ? 'sr-only' : 'm-0'"
      >복습 계획</component
    >
    <!-- UX-17 (시안 Plan): 몇 장인지 크게, 시작은 주황 하나 -->
    <div v-if="data" class="flex flex-wrap items-center justify-between gap-x-6 gap-y-3">
      <p class="m-0 text-2xl font-black" data-message="week-count">
        <template v-if="data.from !== data.today">이 기간에 {{ todoCount }}장을 다시 봐요</template>
        <template v-else-if="todoCount">이번 주에 {{ todoCount }}장을 다시 봐요</template>
        <template v-else>이번 주 복습이 없어요</template>
      </p>
      <BaseButton
        v-if="hasDue"
        to="/review"
        class="min-h-16 px-8! max-sm:w-full"
        data-action="start-due"
        >복습 시작<ArrowRight class="size-5 shrink-0" aria-hidden="true"
      /></BaseButton>
    </div>

    <div v-if="data" class="flex flex-wrap items-center justify-between gap-x-6 gap-y-2">
      <!-- UX-5 (금지 목록 "같은 크기 이전·다음 버튼"): 앞으로 가는 "다음 7일"만 알약 버튼, "이전 7일"·"오늘"은 밑줄 글자 -->
      <div class="flex flex-wrap items-center gap-x-4 gap-y-2">
        <strong class="font-num text-base max-sm:basis-full" data-message="period">{{
          periodLabel
        }}</strong>
        <button
          type="button"
          :class="TEXT_BUTTON"
          data-action="prev"
          :disabled="loading"
          @click="move(-PERIOD_DAYS)"
        >
          이전 7일
        </button>
        <button
          type="button"
          :class="TEXT_BUTTON"
          data-action="today"
          :disabled="loading"
          @click="load()"
        >
          오늘
        </button>
        <BaseButton
          variant="secondary"
          size="sm"
          data-action="next"
          :disabled="loading"
          @click="move(PERIOD_DAYS)"
        >
          다음 7일
        </BaseButton>
      </div>
      <p class="m-0 text-sm text-text-muted">
        틀린 문항은
        <RouterLink
          to="/review?tab=wrong"
          class="inline-flex min-h-11 items-center"
          data-action="wrong-notes"
          >오답 노트</RouterLink
        >에서 다시 볼 수 있어요.
      </p>
    </div>

    <p v-if="loading" class="text-text-muted">불러오는 중…</p>

    <div
      v-else-if="loadError"
      class="flex flex-col items-center gap-3 rounded-md bg-danger-soft px-4 py-6 text-center"
    >
      <p class="text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="load(lastPeriod)">
        다시 시도
      </BaseButton>
    </div>

    <template v-else-if="data">
      <EmptyState v-if="isEmpty" message="이 기간에 복습할 카드가 없어요.">
        <template #action>
          <BaseButton to="/concepts" data-action="browse-concepts">개념 카드 둘러보기</BaseButton>
        </template>
      </EmptyState>

      <section v-if="overdue.length > 0" :class="[DAY, 'bg-way-soft']" data-section="overdue">
        <h2 class="m-0 text-lg font-bold lg:pt-2">밀린 복습 {{ overdueCount }}개</h2>
        <ul class="m-0 flex min-w-0 flex-col gap-2 p-0">
          <ReviewPlanItem
            v-for="item in overdue"
            :key="item.id"
            :item="item"
            soft
            :checked="checkedOf(item)"
            :busy="!!busy[item.id]"
            :error="itemErrors[item.id]"
            :pop="justDone[item.id] ?? null"
            :deleted="!!pendingDeletes[item.id]"
            :grade-link="isDue(item) ? `/review?plan=${item.id}` : null"
            @toggle="toggle(item, $event)"
            @remove="remove(item)"
            @undo-remove="undoRemove(item)"
          />
        </ul>
      </section>

      <template v-for="group in groups" :key="group.date">
        <section
          :class="[DAY, group.date === data.today ? 'bg-way-soft' : 'bg-surface']"
          :data-date="group.date"
        >
          <ReviewDayComplete v-if="group.date === data.today && todayDone" class="lg:col-span-2" />
          <h2
            class="m-0 flex flex-wrap items-baseline gap-x-2 text-lg font-bold lg:flex-col lg:pt-2"
          >
            {{ dayName(group.date) }}
            <span class="text-sm font-normal text-text-muted">{{ monthDay(group.date) }}</span>
          </h2>
          <ul class="m-0 flex min-w-0 flex-col gap-2 p-0">
            <ReviewPlanItem
              v-for="item in group.items"
              :key="item.id"
              :item="item"
              :soft="group.date === data.today"
              :checked="checkedOf(item)"
              :busy="!!busy[item.id]"
              :error="itemErrors[item.id]"
              :pop="justDone[item.id] ?? null"
              :deleted="!!pendingDeletes[item.id]"
              :grade-link="isDue(item) ? `/review?plan=${item.id}` : null"
              @toggle="toggle(item, $event)"
              @remove="remove(item)"
              @undo-remove="undoRemove(item)"
            />
          </ul>
        </section>
      </template>
    </template>

    <!-- 체크하던 목록을 밀지 않게 목록 뒤에 둔다 (#211) -->
    <ChallengeProgressNotice
      v-if="statusChanges > 0"
      goal-type="REVIEW_COUNT"
      :refresh-key="statusChanges"
      :since="reviewSince"
    />

    <div v-if="recommendationsStarted" v-show="showingEmpty" data-section="empty-recommendations">
      <RecommendationList title="이런 카드부터 시작해 보세요" :size="3" hide-on-empty-or-error />
    </div>

    <details
      v-if="data"
      class="rounded-md bg-surface-2 px-5 sm:px-7 [&[open]]:pb-5"
      data-section="ncs-add"
      @toggle="onNcsAddToggle"
    >
      <summary
        class="flex min-h-16 cursor-pointer items-center font-semibold focus-visible:outline-2 focus-visible:outline-primary"
        data-action="open-ncs-add"
        title="직무 능력(NCS 능력단위)을 고르면 그 능력과 이어진 카드를 최대 5장 복습 계획에 넣어요"
      >
        직무 능력별로 담기
      </summary>
      <!-- 처음 열 때 마운트해 능력단위 목록을 그때 부른다 (닫힌 details도 내용을 렌더링한다) -->
      <div v-if="ncsAddOpened" class="motion-drop">
        <NcsPlanAdder :today="data.today" @added="load(lastPeriod)" />
      </div>
    </details>
  </section>
</template>
