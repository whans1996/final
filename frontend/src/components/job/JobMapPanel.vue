<script setup>
// SC-04 대시보드 "직무 역량 지도" (WP-8 AC22·AC23·AC26). 절마다 따로 불러오고 실패해도 다른 절은 그대로다.
// - 희망 직무가 있으면 GET /api/users/me/job-map의 역을 선로 위 점으로 그린다 (가로, 640px 미만은 세로).
//   점 모양 + 글자로 상태를 알린다 (색만 쓰지 않는다): 완료 채운 점, 진행 중 반쯤 채운 점, 시작 전 빈 점, 카드 준비 중 회색 점선 점,
//   환승역(다른 세분류에서 함께 쓰는 능력단위)은 두 겹 테두리. 역을 누르면 팝오버(BasePopover)에 학습 수·오답·카드 보기·복습 계획에 담기.
//   UC-8 AC9: 역을 처음 열 때 그 능력단위 카드(GET /api/concepts?ncsUnit=)를 한 번 읽어 난이도 → 이름 순 5장을 학습 상태 글자와 보인다.
//   읽기에 실패하면 "카드를 불러오지 못했어요"와 기존 "카드 보기" 링크만 (다시 열면 다시 읽는다). 성공하면 다시 읽지 않는다.
//   "다른 직무 보기"는 ?job=으로 그 직무 지도를 보여 줄 뿐 희망 직무를 바꾸지 않는다 (AC7)
// - 희망 직무가 없으면 안내와 추천 상위 3개(모두 0점이면 6개 직무)를 보이고, 누르면 희망 직무로 저장한 뒤 지도를 그린다 (AC23)
// - 아래 "채용공고" 펼침은 펼칠 때 직무마다 한 번 고용24 공채속보를 부른다. 받은 값은 고치지 않고 보이며 출처를 붙인다 (AC26)
import { formatDate, formatDateTime } from '@/utils/dateFormat'
import { computed, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ExternalLink } from 'lucide-vue-next'
import { fetchJobMap, fetchJobPostings, fetchJobRecommendations, fetchJobs } from '@/api/jobs'
import { updateMe } from '@/api/users'
import { addNcsUnitPlans } from '@/api/reviewPlans'
import { fetchConcepts } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { ncsPlanResultText } from '@/utils/ncsPlanResult'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import BasePopover from '@/components/common/BasePopover.vue'
import RowList from '@/components/common/RowList.vue'
import JobPicker from '@/components/job/JobPicker.vue'
import LearningStatusBadge from '@/components/concept/LearningStatusBadge.vue'

const STATUS = {
  DONE: { label: '완료', shape: 'filled' },
  IN_PROGRESS: { label: '진행 중', shape: 'half' },
  NOT_STARTED: { label: '시작 전', shape: 'empty' },
  NO_CARDS: { label: '카드 준비 중', shape: 'dashed' },
}
const LEGEND = ['DONE', 'IN_PROGRESS', 'NOT_STARTED', 'NO_CARDS']
const RECOMMEND_SHOWN = 3

// ── 6개 직무 (다른 직무 보기·빈 상태 설명·검색 링크). 실패해도 지도는 그린다 ──
const jobList = ref([])
async function loadJobs() {
  try {
    jobList.value = (await fetchJobs()) ?? []
  } catch {
    jobList.value = []
  }
}
loadJobs()
const jobInfo = computed(() => Object.fromEntries(jobList.value.map((j) => [j.code, j])))

// ── 지도 ──
// null이면 희망 직무. 분석 개요의 빈 직무 안내(UC-8 AC11)가 ?job=으로 고른 직무 지도를 연다
const route = useRoute()
const viewJob = ref(typeof route.query.job === 'string' && route.query.job ? route.query.job : null)
const map = ref(null)
// 희망 직무 코드 (viewJob 없이 받은 지도의 직무). 그 직무를 다시 고르면 미리 보기가 아니다 (AU-1 AC59)
const desiredCode = ref(null)
const mapLoading = ref(true)
const mapError = ref('')
const mapLatest = useLatestRequest()

async function loadMap() {
  const request = mapLatest.begin()
  mapLoading.value = true
  mapError.value = ''
  try {
    const result = await fetchJobMap(viewJob.value ?? undefined, { signal: request.signal })
    if (!request.isCurrent()) return
    map.value = result ?? null
    if (viewJob.value === null) desiredCode.value = map.value?.job?.code ?? null
    if (!map.value?.job) loadRecommendations()
  } catch (e) {
    if (!request.isCurrent()) return
    mapError.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) mapLoading.value = false
  }
}
loadMap()

const job = computed(() => map.value?.job ?? null)
const stations = computed(() => map.value?.stations ?? [])
const summaryText = computed(() => {
  const summary = map.value?.summary
  if (!summary) return ''
  const next = stations.value.find((s) => s.code === map.value.next)
  const head = `${summary.stationCount}역 중 ${summary.done}역 완료`
  return next ? `${head} · 다음 역: ${next.name}` : head
})

function selectJob(code) {
  if (!code || code === job.value?.code) return
  viewJob.value = code === desiredCode.value ? null : code
  loadMap()
}

// ── 역 팝오버: 복습 계획에 담기 (K-2b AC5, 결과 문구는 K-2b AC12와 같다) ──
const plans = reactive({}) // code → { loading, text, error }
async function addPlans(code) {
  plans[code] = { loading: true, text: null, error: '' }
  const state = plans[code]
  try {
    state.text = ncsPlanResultText(await addNcsUnitPlans(code))
  } catch (e) {
    state.error = errorMessage(e)
  } finally {
    state.loading = false
  }
}

// ── 역 팝오버: 능력단위 카드 (UC-8 AC9) ──
const STATION_CARDS = 5
/** 한 번에 읽는 카드 수. 능력단위 카드는 대개 이보다 적어 난이도 → 이름 순을 화면에서 맞춘다 (새 API 없음) */
const STATION_FETCH = 50
const DIFFICULTY_RANK = { BEGINNER: 0, JUNIOR: 1, SENIOR: 2 }
const cards = reactive({}) // code → { loading, error, items, total }

function byDifficultyThenName(a, b) {
  const rank = (c) => DIFFICULTY_RANK[c.difficulty] ?? 3
  return rank(a) - rank(b) || a.name.localeCompare(b.name, 'ko')
}

async function loadCards(station, open) {
  if (!open || station.status === 'NO_CARDS') return
  const prev = cards[station.code]
  if (prev && (prev.loading || !prev.error)) return
  cards[station.code] = { loading: true, error: false, items: [], total: null }
  const state = cards[station.code]
  try {
    const page = await fetchConcepts({ ncsUnit: station.code, size: STATION_FETCH })
    state.items = [...(page?.items ?? [])].sort(byDifficultyThenName).slice(0, STATION_CARDS)
    state.total = page?.total ?? null
  } catch {
    state.error = true
  } finally {
    state.loading = false
  }
}

function dotClass(station) {
  const fill = {
    DONE: 'border-text bg-text',
    IN_PROGRESS: 'border-text bg-surface dark:bg-surface-raised',
    NOT_STARTED: 'border-text bg-surface dark:bg-surface-raised',
    NO_CARDS: 'border-dashed border-text-muted bg-surface dark:bg-surface-raised',
  }[station.status]
  const double = station.related
    ? `outline-2 outline-offset-2 ${station.status === 'NO_CARDS' ? 'outline-dashed outline-text-muted' : 'outline-text'}`
    : ''
  return [fill, double]
}

function statusText(station) {
  const label = STATUS[station.status]?.label ?? station.status
  return station.status === 'IN_PROGRESS' ? `${label} ${station.progress}%` : label
}

// ── 희망 직무가 없을 때 (AC23) ──
const recs = ref(null)
const recsLoading = ref(false)
const recsError = ref('')
const recsLatest = useLatestRequest()

async function loadRecommendations() {
  const request = recsLatest.begin()
  recsLoading.value = true
  recsError.value = ''
  try {
    const result = await fetchJobRecommendations()
    if (!request.isCurrent()) return
    recs.value = result ?? []
  } catch (e) {
    if (!request.isCurrent()) return
    recsError.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) recsLoading.value = false
  }
}

const anyScore = computed(() => (recs.value ?? []).some((r) => r.score > 0))
const pickRows = computed(() => {
  const list = recs.value ?? []
  if (anyScore.value) {
    return list.slice(0, RECOMMEND_SHOWN).map((r) => ({ ...jobInfo.value[r.code], ...r }))
  }
  return jobList.value.length > 0 ? jobList.value : list
})

const saving = ref(false)
const saveError = ref('')
// AU-1 AC59: 고르면 그 직무 지도를 먼저 보이고(미리 보기), "희망 직무로 저장"을 눌러야 저장한다
function pick(code) {
  if (!code) return
  saveError.value = ''
  viewJob.value = code === desiredCode.value ? null : code
  loadMap()
}

async function saveViewed() {
  const code = job.value?.code
  if (saving.value || !code) return
  saving.value = true
  saveError.value = ''
  try {
    await updateMe({ desiredJob: code })
    viewJob.value = null
    await loadMap()
  } catch (e) {
    saveError.value = errorMessage(e)
  } finally {
    saving.value = false
  }
}

// ── 채용공고 (AC26) ──
const postingsOpen = ref(false)
const postings = reactive({}) // code → { loading, error, data }

async function loadPostings(code) {
  postings[code] = { loading: true, error: '', data: null }
  const state = postings[code]
  try {
    state.data = (await fetchJobPostings(code)) ?? null
  } catch (e) {
    state.error = errorMessage(e)
  } finally {
    state.loading = false
  }
}

watch([postingsOpen, () => job.value?.code], ([open, code]) => {
  if (open && code && !postings[code]) loadPostings(code)
})

const posting = computed(() => (job.value ? (postings[job.value.code] ?? null) : null))
const postingItems = computed(() => {
  const data = posting.value?.data
  return data?.available ? (data.items ?? []) : []
})

const httpUrl = (url) => (typeof url === 'string' && /^https?:\/\//.test(url) ? url : null)
const searchUrl = computed(
  () =>
    httpUrl(posting.value?.data?.searchUrl) ??
    httpUrl(jobInfo.value[job.value?.code]?.jobSearch?.url),
)
const fetchedText = (value) => formatDateTime(value)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-3" data-section="job-map">
    <h2 class="m-0">직무 역량 지도</h2>

    <p v-if="mapLoading" role="status" class="m-0 py-3 text-text-muted">불러오는 중</p>
    <div v-else-if="mapError" role="alert" class="flex flex-wrap items-center gap-3 py-3">
      <p class="m-0 text-danger">{{ mapError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-job-map" @click="loadMap">
        다시 시도
      </BaseButton>
    </div>

    <!-- AC23 희망 직무가 없을 때 -->
    <div v-else-if="!job" class="flex flex-col gap-3" data-role="job-map-empty">
      <p class="m-0">희망 직무를 정하면 그 직무의 능력단위 지도를 보여 드려요.</p>
      <p v-if="recs && anyScore" class="m-0 text-sm text-text-muted">
        내 학습 기록과 분석한 코드로 본 추천이에요. 누르면 지도를 먼저 보여 드리고, 저장을 눌러야
        정해져요.
      </p>
      <p v-else-if="recs" class="m-0 text-sm text-text-muted">
        누르면 지도를 먼저 보여 드리고, 저장을 눌러야 정해져요.
      </p>
      <p v-if="saveError" role="alert" class="m-0 text-sm text-danger">{{ saveError }}</p>
      <RowList
        v-if="recsLoading || recsError || !recs || pickRows.length === 0"
        :loading="recsLoading || (!recs && !recsError)"
        :error="recsError"
        :empty="pickRows.length === 0"
        @retry="loadRecommendations"
      />
      <JobPicker v-else :jobs="pickRows" mode="action" :disabled="saving" @pick="pick">
        <template v-if="anyScore" #meta="{ job: row }">
          <BaseBadge v-if="row.recommended" tone="primary" data-role="recommended">추천</BaseBadge>
          <span class="text-sm text-text-muted" data-role="rec-counts"
            >학습 {{ row.learnedCount }}장·내 코드 개념 {{ row.codeConceptCount }}개</span
          >
        </template>
      </JobPicker>
      <RouterLink to="/me/settings" class="self-start text-sm">내 정보에서 고르기</RouterLink>
    </div>

    <!-- AC22 지도 -->
    <template v-else>
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div class="flex min-w-0 flex-col gap-1">
          <p class="m-0">
            <strong>{{ job.name }}</strong>
            <span class="ms-2 text-sm text-text-muted">{{ job.subClass }}</span>
          </p>
          <p class="m-0 text-sm" data-role="job-map-summary">{{ summaryText }}</p>
          <!-- AU-1 AC59: 희망 직무가 아닌 직무를 보는 중이면 저장 버튼 -->
          <div
            v-if="viewJob"
            class="mt-1 flex flex-wrap items-center gap-2"
            data-role="job-preview"
          >
            <span class="text-sm text-text-muted">미리 보는 중이에요</span>
            <BaseButton
              size="sm"
              :loading="saving"
              loading-label="저장하는 중…"
              data-action="save-job"
              @click="saveViewed"
            >
              희망 직무로 저장
            </BaseButton>
          </div>
          <p v-if="viewJob && saveError" role="alert" class="m-0 text-sm text-danger">
            {{ saveError }}
          </p>
        </div>
        <label v-if="jobList.length > 0" class="flex flex-col gap-1 text-sm">
          <span class="text-text-muted">다른 직무 보기</span>
          <select
            :value="job.code"
            class="h-9 rounded-sm border border-border bg-surface px-2 text-text"
            data-role="other-job"
            @change="selectJob($event.target.value)"
          >
            <option v-for="j in jobList" :key="j.code" :value="j.code">{{ j.name }}</option>
          </select>
        </label>
      </div>

      <ul
        class="m-0 flex list-none flex-wrap gap-x-4 gap-y-1 p-0 text-xs text-text-muted"
        data-role="legend"
        aria-label="역 모양"
      >
        <li v-for="status in LEGEND" :key="status" class="flex items-center gap-1.5">
          <span
            aria-hidden="true"
            class="relative block size-3 overflow-hidden rounded-full border-2"
            :class="dotClass({ status, related: false })"
          >
            <span
              v-if="status === 'IN_PROGRESS'"
              class="absolute inset-y-0 left-0 w-1/2 bg-text"
            ></span>
          </span>
          {{ STATUS[status].label }}
        </li>
        <li class="flex items-center gap-1.5">
          <span
            aria-hidden="true"
            class="block size-3 rounded-full border-2 border-text outline-2 outline-offset-1 outline-text"
          ></span>
          환승역
        </li>
      </ul>

      <ol class="m-0 flex list-none flex-col p-0 sm:flex-row sm:overflow-x-auto sm:pt-1 sm:pb-2">
        <li
          v-for="(station, index) in stations"
          :key="station.code"
          class="relative flex min-w-0 pb-4 sm:min-w-20 sm:flex-1 sm:justify-center sm:pb-0"
          :data-station="station.code"
          :data-status="station.status"
          :data-related="station.related ? 'true' : undefined"
        >
          <!-- 다음 역까지 선로 (세로: 점 중심에서 아래로, 가로: 점 중심에서 오른쪽으로) -->
          <span
            v-if="index < stations.length - 1"
            aria-hidden="true"
            class="absolute top-2.5 left-2 h-full w-1 bg-border sm:top-2 sm:left-1/2 sm:h-1 sm:w-full"
          ></span>
          <BasePopover :title="station.name" @update:open="loadCards(station, $event)">
            <template #trigger>
              <button
                type="button"
                class="relative z-10 flex cursor-pointer items-start gap-3 rounded-sm px-0 text-start text-text hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-text sm:flex-col sm:items-center sm:gap-1 sm:px-1 sm:text-center"
                data-action="open-station"
              >
                <span
                  data-dot
                  :data-shape="STATUS[station.status]?.shape"
                  :data-double="station.related ? 'true' : undefined"
                  aria-hidden="true"
                  class="relative block size-5 shrink-0 overflow-hidden rounded-full border-2"
                  :class="dotClass(station)"
                >
                  <span
                    v-if="station.status === 'IN_PROGRESS'"
                    class="absolute inset-y-0 left-0 w-1/2 bg-text"
                  ></span>
                </span>
                <span class="flex min-w-0 flex-col">
                  <span
                    class="text-sm wrap-anywhere"
                    :class="
                      station.code === map.next ? 'bg-highlight px-0.5 text-on-highlight' : ''
                    "
                    >{{ station.name }}</span
                  >
                  <span class="text-xs text-text-muted">
                    {{ statusText(station) }}<template v-if="station.related"> · 환승</template>
                    <span v-if="station.code === map.next" class="sr-only"> · 다음 역</span>
                  </span>
                </span>
              </button>
            </template>

            <div class="flex flex-col gap-2" :data-station-panel="station.code">
              <p class="m-0 font-bold">{{ station.name }}</p>
              <p class="m-0 text-text-muted">
                {{ station.subClass
                }}<template v-if="station.related">
                  · 환승역 (다른 세분류에서 함께 쓰는 능력단위)</template
                >
              </p>
              <p v-if="station.status === 'NO_CARDS'" class="m-0">카드 준비 중</p>
              <template v-else>
                <p class="m-0 flex flex-wrap items-center gap-2">
                  <span>{{ station.learnedCount }}/{{ station.conceptCount }}장 학습</span>
                  <BaseBadge v-if="station.wrongNoteCount > 0" tone="danger" data-role="wrong-badge"
                    >오답 {{ station.wrongNoteCount }}</BaseBadge
                  >
                </p>
                <p
                  v-if="cards[station.code]?.loading"
                  role="status"
                  class="m-0 text-sm text-text-muted"
                >
                  카드 불러오는 중
                </p>
                <p
                  v-else-if="cards[station.code]?.error"
                  class="m-0 text-sm text-text-muted"
                  data-role="station-cards-error"
                >
                  카드를 불러오지 못했어요
                </p>
                <ul
                  v-else-if="cards[station.code]?.items.length"
                  class="m-0 flex list-none flex-col gap-1 p-0 text-sm"
                  data-role="station-cards"
                >
                  <li
                    v-for="card in cards[station.code].items"
                    :key="card.id"
                    class="flex flex-wrap items-center gap-2"
                  >
                    <RouterLink :to="`/concepts/${card.id}`" data-action="open-station-card">{{
                      card.name
                    }}</RouterLink>
                    <LearningStatusBadge :status="card.learningStatus ?? null" />
                  </li>
                </ul>
                <div class="flex flex-wrap items-center gap-3">
                  <RouterLink
                    :to="{ path: '/concepts', query: { ncsUnit: station.code } }"
                    data-action="open-ncs-cards"
                    >카드 보기<template v-if="cards[station.code]?.total">
                      (전체 {{ cards[station.code].total }}장)</template
                    ></RouterLink
                  >
                  <BaseButton
                    size="sm"
                    variant="secondary"
                    :loading="plans[station.code]?.loading"
                    data-action="add-ncs-plans"
                    @click="addPlans(station.code)"
                  >
                    복습 계획에 담기
                  </BaseButton>
                </div>
                <div
                  v-if="plans[station.code]?.text"
                  class="flex flex-col gap-1"
                  role="status"
                  data-role="ncs-result"
                >
                  <p class="m-0">{{ plans[station.code].text.added }}</p>
                  <p v-if="plans[station.code].text.skipped" class="m-0 text-text-muted">
                    {{ plans[station.code].text.skipped }}
                  </p>
                  <p v-if="plans[station.code].text.remaining" class="m-0 text-text-muted">
                    {{ plans[station.code].text.remaining }}
                  </p>
                </div>
                <p v-if="plans[station.code]?.error" class="m-0 text-danger" role="alert">
                  {{ plans[station.code].error }}
                </p>
              </template>
            </div>
          </BasePopover>
        </li>
      </ol>

      <!-- AC26 채용공고 -->
      <div class="border-t border-border pt-3" data-section="job-postings">
        <BaseDisclosure v-model:open="postingsOpen" label="채용공고">
          <div class="flex flex-col gap-2">
            <p v-if="!posting || posting.loading" role="status" class="m-0 text-text-muted">
              불러오는 중
            </p>
            <div v-else-if="posting.error" role="alert" class="flex flex-wrap items-center gap-3">
              <p class="m-0 text-danger">{{ posting.error }}</p>
              <BaseButton
                variant="secondary"
                size="sm"
                data-action="retry-postings"
                @click="loadPostings(job.code)"
              >
                다시 시도
              </BaseButton>
            </div>
            <template v-else-if="postingItems.length > 0">
              <ul class="m-0 list-none border-t border-border p-0">
                <li
                  v-for="(item, index) in postingItems"
                  :key="`${index}-${item.title}`"
                  class="flex flex-col gap-0.5 border-b border-border py-2"
                  data-posting
                >
                  <strong class="wrap-anywhere" data-role="posting-title" v-text="item.title" />
                  <span class="text-sm text-text-muted">
                    {{ item.company }} · ~{{ formatDate(item.endDate) || item.endDate }} 마감
                  </span>
                  <a
                    v-if="httpUrl(item.url)"
                    :href="httpUrl(item.url)"
                    target="_blank"
                    rel="noopener noreferrer"
                    class="inline-flex items-center gap-1 self-start text-sm"
                    data-action="open-posting"
                  >
                    공고 원문<span class="sr-only"> (새 탭)</span>
                    <ExternalLink class="size-3.5" aria-hidden="true" />
                  </a>
                </li>
              </ul>
              <p class="m-0 text-xs text-text-muted">
                출처: 고용24 공채속보 (한국고용정보원) · 조회
                {{ fetchedText(posting.data.fetchedAt) }}
              </p>
            </template>
            <p v-else class="m-0 text-text-muted" data-message="no-postings">
              지금 보여 줄 공채가 없어요
            </p>
            <a
              v-if="searchUrl"
              :href="searchUrl"
              target="_blank"
              rel="noopener noreferrer"
              class="inline-flex items-center gap-1 self-start text-sm"
              data-action="job-search"
              >{{ job.name }} 채용공고 더 보기 (고용24)<span class="sr-only"> (새 탭)</span
              ><ExternalLink class="size-3.5" aria-hidden="true"
            /></a>
          </div>
        </BaseDisclosure>
      </div>
    </template>
  </div>
</template>
