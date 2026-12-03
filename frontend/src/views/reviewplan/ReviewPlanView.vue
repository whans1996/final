<script setup>
// SC-11 복습 계획 (F-15 AC9·AC10). 오늘부터 7일의 복습 카드와 밀린 복습을 보고 완료를 체크한다.
// 기간 이동은 서버가 준 today·from을 기준으로 ±7일을 계산한다 (브라우저 시계를 쓰지 않는다).
// 빈 상태 아래에는 맞춤 추천 3개를 보여 준다 (F-16 AC10). 체크나 DONE 삭제에 성공하면 진행 중인 복습 챌린지 달성도를 목록 뒤에 보인다 (#211).
// 체크가 DONE으로 성공하면 그 항목을 튀기고, 오늘 복습을 그 체크로 다 끝내면 배너와 색종이를 보인다.
// 그 체크의 doneAt을 챌린지 달성도의 since로 넘겨 방금 달성을 축하한다 (U-1c AC7~AC9).
// 밀린 복습은 DONE이 되면 목록에서 빠지는데, 튀는 동안(POP_MS)은 체크된 채 남겼다가 뺀다 (동작 줄이기면 바로 뺀다).
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { deleteReviewPlan, fetchReviewPlans, updateReviewPlanStatus } from '@/api/reviewPlans'
import { errorMessage } from '@/api/http'
import ChallengeProgressNotice from '@/components/challenge/ChallengeProgressNotice.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import NcsPlanAdder from '@/components/reviewplan/NcsPlanAdder.vue'
import ReviewPlanItem from '@/components/reviewplan/ReviewPlanItem.vue'
import RecommendationList from '@/components/recommendation/RecommendationList.vue'
import ReviewDayComplete from '@/components/reward/ReviewDayComplete.vue'
import RewardBurst from '@/components/reward/RewardBurst.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { POP_MS, todayAllDone } from '@/utils/reward'
import { useLatestRequest } from '@/composables/useLatestRequest'

const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']
const PERIOD_DAYS = 7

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
/** 계획 id → 방금 DONE이 된 체크의 튀기 키 (U-1c AC7). 다시 불러오거나 TODO로 되돌리면 지운다 */
const justDone = ref({})
let popSeq = 0
/** 마지막으로 DONE이 된 체크의 doneAt. 챌린지 방금 달성 판정에 쓴다 (U-1c AC9) */
const reviewSince = ref(null)
const burst = ref(null)
const reduced = useReducedMotion()
/** 튀는 동안 남긴 밀린 복습 DONE 항목을 빼는 타이머 */
let leaveTimers = []
onBeforeUnmount(() => leaveTimers.forEach(clearTimeout))

const isTodo = (item) => item.status === 'TODO'
/** 오늘 복습을 모두 마쳤는지 (U-1c AC8). 튀는 동안 남긴 밀린 복습 DONE 항목은 끝난 것으로 본다 */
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

/** '2026-11-20' → '11월 20일 (금)' */
function dayLabel(date) {
  return `${monthDay(date)} (${WEEKDAYS[toUtc(date).getUTCDay()]})`
}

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

/** 밀린 복습 개수. 튀는 동안 남긴 DONE 항목은 세지 않는다 */
const overdueCount = computed(() => overdue.value.filter(isTodo).length)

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

async function load(period) {
  const request = latest.begin()
  lastPeriod = period
  loading.value = true
  loadError.value = ''
  try {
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
    // 다른 항목은 그대로 둔다 (튀는 중인 DONE 항목은 자기 타이머가 뺀다)
    .filter((item) => item.id !== updated.id || isTodo(item) || linger)
  data.value = { ...data.value, items, overdue: overdueItems }
  if (linger && !isTodo(updated)) {
    leaveTimers.push(setTimeout(() => dropDoneOverdue(updated.id), POP_MS))
  }
}

/** 튀기가 끝났는데 되돌리기 요청 중이라 빼기를 미룬 밀린 복습 id. 요청이 끝나면 다시 본다 */
const deferredDrops = new Set()

/** 튀기가 끝난 밀린 복습 항목을 뺀다. 그 사이 TODO로 되돌렸거나 되돌리는 중이면 남긴다 */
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

async function toggle(item, checked) {
  pendingChecked.value = { ...pendingChecked.value, [item.id]: checked }
  await run(
    item,
    () => updateReviewPlanStatus(item.id, checked ? 'DONE' : 'TODO'),
    (updated) => {
      const wasTodayDone = todayDone.value
      replace(updated)
      markJustDone(item, updated)
      statusChanges.value += 1
      if (!wasTodayDone && todayDone.value) nextTick(() => burst.value?.fire())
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

function remove(item) {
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

load()
</script>

<template>
  <section class="review-plans">
    <h1>복습 계획</h1>
    <p class="text-sm text-text-muted">
      틀린 문항은
      <RouterLink to="/wrong-notes" data-action="wrong-notes">오답 노트</RouterLink>에서 다시 볼 수
      있어요.
    </p>

    <div v-if="data" class="period">
      <strong data-message="period">{{ periodLabel }}</strong>
      <div class="period-nav">
        <button type="button" data-action="prev" :disabled="loading" @click="move(-PERIOD_DAYS)">
          ◀ 이전 7일
        </button>
        <button type="button" data-action="today" :disabled="loading" @click="load()">오늘</button>
        <button type="button" data-action="next" :disabled="loading" @click="move(PERIOD_DAYS)">
          다음 7일 ▶
        </button>
      </div>
    </div>

    <details
      v-if="data"
      class="mt-3 rounded-md border border-border bg-surface px-4 py-3"
      data-section="ncs-add"
      @toggle="onNcsAddToggle"
    >
      <summary class="cursor-pointer font-semibold" data-action="open-ncs-add">
        능력단위로 담기
      </summary>
      <!-- 처음 열 때 마운트해 능력단위 목록을 그때 부른다 (닫힌 details도 내용을 렌더링한다) -->
      <div v-if="ncsAddOpened" class="mt-3">
        <NcsPlanAdder :today="data.today" @added="load(lastPeriod)" />
      </div>
    </details>

    <p v-if="loading" class="hint">불러오는 중…</p>

    <div v-else-if="loadError" class="error-box">
      <p class="form-error" role="alert">{{ loadError }}</p>
      <button
        type="button"
        class="outline-button"
        data-action="retry-load"
        @click="load(lastPeriod)"
      >
        다시 시도
      </button>
    </div>

    <template v-else-if="data">
      <EmptyState v-if="isEmpty" message="이 기간에 복습할 카드가 없습니다.">
        <template #action>
          <RouterLink to="/concepts" class="link-button" data-action="browse-concepts">
            개념 카드 둘러보기
          </RouterLink>
        </template>
      </EmptyState>

      <section v-if="overdue.length > 0" class="day overdue" data-section="overdue">
        <h2>밀린 복습 {{ overdueCount }}개</h2>
        <ul class="plans">
          <ReviewPlanItem
            v-for="item in overdue"
            :key="item.id"
            :item="item"
            :checked="checkedOf(item)"
            :busy="!!busy[item.id]"
            :error="itemErrors[item.id]"
            :pop="justDone[item.id] ?? null"
            @toggle="toggle(item, $event)"
            @remove="remove(item)"
          />
        </ul>
      </section>

      <section v-for="group in groups" :key="group.date" class="day" :data-date="group.date">
        <ReviewDayComplete v-if="group.date === data.today && todayDone" />
        <h2>{{ dayLabel(group.date) }}<span v-if="group.date === data.today"> · 오늘</span></h2>
        <ul class="plans">
          <ReviewPlanItem
            v-for="item in group.items"
            :key="item.id"
            :item="item"
            :checked="checkedOf(item)"
            :busy="!!busy[item.id]"
            :error="itemErrors[item.id]"
            :pop="justDone[item.id] ?? null"
            @toggle="toggle(item, $event)"
            @remove="remove(item)"
          />
        </ul>
      </section>
    </template>

    <!-- 체크하던 목록을 밀지 않게 목록 뒤에 둔다 (#211) -->
    <ChallengeProgressNotice
      v-if="statusChanges > 0"
      class="challenges"
      goal-type="REVIEW_COUNT"
      :refresh-key="statusChanges"
      :since="reviewSince"
      @just-completed="burst?.fire()"
    />

    <div
      v-if="recommendationsStarted"
      v-show="showingEmpty"
      class="empty-recommendations"
      data-section="empty-recommendations"
    >
      <RecommendationList title="이런 카드부터 시작해 보세요" :size="3" hide-on-empty-or-error />
    </div>
    <RewardBurst ref="burst" />
  </section>
</template>

<style scoped>
.review-plans {
  max-width: 760px;
  margin: 0 auto;
}

.challenges {
  margin-top: var(--space-6);
}

h1 {
  margin-bottom: var(--space-4);
}

.period {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-bottom: var(--space-4);
}

.period-nav {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.period-nav button,
.outline-button {
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  background: var(--color-surface);
  color: var(--color-text);
  cursor: pointer;
}

.period-nav button:disabled {
  cursor: default;
  opacity: 0.6;
}

.hint {
  color: var(--color-text-muted);
}

.form-error {
  color: var(--color-danger);
}

.day {
  margin-top: var(--space-6);
}

.day h2 {
  margin: 0 0 var(--space-3);
  font-size: 1.05em;
}

.overdue h2 {
  color: var(--color-danger);
}

.plans {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin: 0;
  padding: 0;
}

.empty-recommendations {
  margin-top: var(--space-6);
}

.link-button {
  padding: var(--space-2) var(--space-4);
  border-radius: var(--radius);
  background: var(--color-primary);
  color: #fff;
  text-decoration: none;
}
</style>
