<script setup>
// SC-06 내 분석 목록 (F-05a AC16). 공개 배지와 메모 첫 줄을 보여 준다 (F-19 AC15). 수정·공개 설정은 SC-07에서만 한다.
// 삭제는 여기서도 한다 (UX-17 AC27: 분석 화면 ⋯ 안에만 있어 찾기 어려웠다). 끝났거나 실패한 분석만, 확인 창을 거쳐 지운다.
// 머리에 프로젝트별 보기(SC-25) 링크가 있다 (P-1a 5절).
// 검색어·상태·쪽은 주소(?keyword=&status=&page=)에 둔다: 상세에 갔다가 뒤로 오면 같은 조건·같은 쪽이 보인다 (WP-11 U6 AC4).
// UX-18 (시안 projects): 분석 하나가 칸 하나. 맨 위 끝난 분석은 흐름 길(FlowRoutes)까지 펼친다. 상태는 알약 탭으로 거른다.
// 진행 중 막대 위로 빛 하나가 흐른다(vn-glow-dot, 이 화면의 유일한 반복). 목록이 화면 밖이면 멈추고, 동작 줄이기면 빛이 없다.
import { askConfirm } from '@/composables/useConfirmDialog'
import { useDebouncedSearch } from '@/composables/useDebouncedSearch'
import { formatDate } from '@/utils/dateFormat'
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { deleteAnalysis, fetchAnalyses } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { ChevronRight, Plus, Trash2 } from 'lucide-vue-next'
import RowList from '@/components/common/RowList.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { LEVELS } from '@/utils/authValidation'
import { STATUS_LABELS, isInProgress, statusTone } from '@/utils/analysisStatus'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FilterTabs from '@/components/common/FilterTabs.vue'
import SectionTabs from '@/components/common/SectionTabs.vue'
import SearchPill from '@/components/explore/SearchPill.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import FlowRoutes from '@/components/project/FlowRoutes.vue'
import PageNav from '@/components/common/PageNav.vue'

const PAGE_SIZE = 20
/** 서버 검색어 최대 길이 (AnalysisSearchRequest) */
const KEYWORD_MAX = 50
const STATUS_OPTIONS = [
  { value: 'ALL', label: '전체' },
  { value: 'DONE', label: '완료' },
  { value: 'RUNNING', label: '분석 중' },
  { value: 'FAILED', label: '실패' },
]

const route = useRoute()
const router = useRouter()
/** 주소의 조건. 잘못된 값은 없는 것으로 본다 */
const filters = computed(() => {
  const status = String(route.query.status ?? '')
  return {
    keyword: String(route.query.keyword ?? '')
      .trim()
      .slice(0, KEYWORD_MAX),
    status: STATUS_OPTIONS.some((o) => o.value === status && status !== 'ALL') ? status : '',
    page: Math.max(1, Number.parseInt(route.query.page, 10) || 1),
  }
})
const filtered = computed(() => filters.value.keyword !== '' || filters.value.status !== '')
const keywordInput = ref('')

const items = ref([])
const page = ref(1)
const total = ref(0)
const loading = ref(true)
const loadError = ref('')
// 마지막으로 부른 쪽. 실패한 쪽을 "다시 시도"로 다시 부른다 (page는 성공해야 바뀐다, WP-12b AC22)
const requestedPage = ref(1)

// 진행률 막대 위 빛 흐름 (NU-1e AC-E6). 막대(채운 부분)를 0~100 좌표로 늘린 SVG 안에서 빛 띠가 왼→오로 흐른다
const listEl = ref(null)
const { inView: listInView } = useInView(listEl, { threshold: 0 })
const reduced = useReducedMotion()
// 반복 빛은 화면에 하나만 (AC-G5): 진행 중인 첫 행에만 흐른다
const glowId = computed(() => items.value.find((a) => isInProgress(a.status))?.id ?? null)
const glowStyle = computed(() => ({
  offsetPath: 'path("M-16 4 H116")',
  offsetRotate: '0deg',
  opacity: 0,
  animation: 'vn-glow-dot 2400ms linear infinite',
  animationPlayState: listInView.value ? 'running' : 'paused',
}))

// UX-17: 다 끝난 분석 중 맨 위 하나만 흐름 길을 펼친다 (시안 Projects)
const topId = computed(() => items.value.find((a) => a.status === 'DONE')?.id ?? null)
const badgeTone = (status) => (status === 'DONE' ? 'neutral' : statusTone(status))
const openLabel = (status) =>
  status === 'DONE' ? '열기' : isInProgress(status) ? '진행 보기' : '까닭 보기'

/** 상태 탭을 누르면 바로 거른다 (1쪽부터) */
function onStatus(value) {
  applyFilters({ keyword: keywordInput.value, status: value === 'ALL' ? '' : value })
}

function levelLabel(level) {
  return LEVELS.find((l) => l.value === level)?.label ?? level
}

/** 메모의 첫 줄 (빈 줄은 건너뛴다). 없으면 null. */
function memoFirstLine(memo) {
  return memo?.split('\n').find((line) => line.trim() !== '') ?? null
}

// 페이지를 빠르게 넘기면 이전 요청을 취소하고 늦게 도착한 응답은 버린다 (V-4)
const latest = useLatestRequest()

async function load(target) {
  const request = latest.begin()
  requestedPage.value = target
  loading.value = true
  loadError.value = ''
  const query = { page: target, size: PAGE_SIZE }
  if (filters.value.keyword) query.keyword = filters.value.keyword
  if (filters.value.status) query.status = filters.value.status
  try {
    const result = await fetchAnalyses(query, { signal: request.signal })
    if (!request.isCurrent()) return
    // 주소의 쪽이 마지막 쪽을 넘으면(지운 뒤·옛 주소) 마지막 쪽으로 옮긴다. "아직 분석이 없습니다"로 보이지 않게 (리뷰)
    if (result.items.length === 0 && result.total > 0 && target > 1) {
      const last = Math.ceil(result.total / PAGE_SIZE)
      router.replace({ query: { ...route.query, page: last > 1 ? String(last) : undefined } })
      return
    }
    items.value = result.items
    total.value = result.total
    page.value = result.page
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

const nameOf = (analysis) => analysis.title ?? analysis.projectName ?? '제목 없는 분석'
const canDelete = (analysis) => ['DONE', 'FAILED'].includes(analysis.status)
const deletingId = ref(null)
const deleteError = ref('')
const deletedMessage = ref('')
async function remove(analysis) {
  const name = nameOf(analysis)
  if (
    !(await askConfirm(
      `'${name}' 분석을 삭제할까요? 설명과 흐름, 저장된 코드가 사라지고 되돌릴 수 없어요. 퀴즈 풀이 기록은 남아요.`,
    ))
  )
    return
  deletingId.value = analysis.id
  deleteError.value = ''
  deletedMessage.value = ''
  try {
    await deleteAnalysis(analysis.id)
    deletedMessage.value = `'${name}' 분석을 삭제했어요.`
    // 기다리는 사이 쪽·상태를 바꿨으면 바꾼 조건으로 부른다 (주소가 정본)
    await load(filters.value.page)
  } catch (error) {
    deleteError.value = errorMessage(error)
  } finally {
    deletingId.value = null
  }
}

/** 조건을 주소에 쓴다. 조건이 바뀌면 1쪽으로 간다 */
function applyFilters({ keyword, status }) {
  const query = {}
  const text = String(keyword ?? '')
    .trim()
    .slice(0, KEYWORD_MAX)
  if (text) query.keyword = text
  if (status) query.status = status
  router.replace({ query })
}

// UC-9 U10: 검색어는 입력을 멈추면 0.3초 뒤 (상태는 지금 고른 값 그대로)
const { searchNow } = useDebouncedSearch(
  keywordInput,
  () => applyFilters({ keyword: keywordInput.value, status: filters.value.status }),
  { current: () => filters.value.keyword },
)

function clearFilters() {
  router.replace({ query: {} })
}

function changePage(target) {
  router.push({ query: { ...route.query, page: target > 1 ? String(target) : undefined } })
}

// 주소가 바뀌면 (처음·뒤로 가기 포함) 그 조건으로 다시 부른다. 다른 화면으로 가는 중이면 부르지 않는다
watch(
  () => route.fullPath,
  () => {
    if (route.name !== 'analyses') return
    // 앞뒤 공백만 다르면 그대로 둔다 (쓰는 중인 낱말 사이 공백을 지우지 않게, AC37)
    if (keywordInput.value.trim() !== filters.value.keyword) {
      keywordInput.value = filters.value.keyword
    }
    load(filters.value.page)
  },
  { immediate: true },
)
</script>

<template>
  <section class="flex flex-col gap-5 pt-6 pb-8 sm:gap-6 sm:pt-7">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <h1 class="m-0 flex-1 text-xl font-black whitespace-nowrap sm:text-[2rem]">내 프로젝트</h1>
      <BaseButton :to="{ name: 'analysis-new' }" class="sm:order-3">
        <Plus class="size-5" stroke-width="3" aria-hidden="true" />분석 요청
      </BaseButton>
      <SectionTabs section="projects" class="w-full min-w-0 pt-0! sm:order-2 sm:w-auto" />
    </div>

    <form
      v-if="total > 0 || filtered || loading || loadError"
      class="flex flex-wrap items-center gap-3"
      role="search"
      aria-label="내 분석 검색"
      data-section="analysis-filters"
      @submit.prevent="searchNow"
    >
      <SearchPill
        v-model="keywordInput"
        label="검색어"
        name="keyword"
        :maxlength="KEYWORD_MAX"
        placeholder="분석 이름·메모 찾기"
      />
      <FilterTabs
        :model-value="filters.status || 'ALL'"
        :items="STATUS_OPTIONS"
        label="상태 고르기"
        @update:model-value="onStatus"
      />
    </form>

    <p v-if="deletedMessage" class="m-0 text-sm" role="status" data-message="deleted">
      {{ deletedMessage }}
    </p>
    <p v-if="deleteError" class="m-0 text-sm text-danger" role="alert" data-error="delete">
      {{ deleteError }}
    </p>

    <p v-if="loading" class="m-0 rounded-md bg-surface p-7 text-text-muted" role="status">
      불러오는 중…
    </p>
    <RowList v-else-if="loadError" framed :error="loadError" @retry="load(requestedPage)" />

    <div
      v-else-if="items.length === 0 && filtered"
      class="flex flex-wrap items-center justify-between gap-4 rounded-md bg-surface p-5 sm:p-7"
      data-section="no-match"
    >
      <p class="m-0">조건에 맞는 분석이 없어요.</p>
      <BaseButton variant="secondary" data-action="clear-filters" @click="clearFilters">
        조건 지우기
      </BaseButton>
    </div>

    <div
      v-else-if="items.length === 0"
      class="flex min-h-80 flex-col items-center justify-center gap-4 py-10 text-center"
      data-section="first"
    >
      <WayBuddy :size="150" pose="tilt" mood="curious" class="mb-3" />
      <h2 class="m-0 text-xl font-black">아직 분석이 없어요</h2>
      <p class="m-0">저장소 주소나 ZIP 하나로 시작해요.</p>
      <BaseButton :to="{ name: 'analysis-new' }" data-action="first-request">
        첫 분석 요청하기
      </BaseButton>
      <RouterLink
        :to="{ name: 'samples' }"
        class="flex min-h-11 items-center text-sm font-bold no-underline hover:underline"
        >올릴 코드가 없으면 샘플 보기</RouterLink
      >
    </div>

    <template v-else>
      <ul ref="listEl" data-list="analyses" class="m-0 flex list-none flex-col gap-4 p-0">
        <li
          v-for="analysis in items"
          :key="analysis.id"
          class="flex flex-col gap-4 rounded-md bg-surface p-5 sm:px-6"
        >
          <div class="flex items-center gap-2 sm:gap-3">
            <RouterLink
              :to="{ name: 'analysis-overview', params: { id: analysis.id } }"
              class="group flex min-w-0 flex-1 flex-wrap items-center gap-x-4 gap-y-3 rounded-sm text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-primary"
              :data-analysis-id="analysis.id"
            >
              <span class="flex min-w-0 flex-[1_1_220px] flex-col gap-0.5">
                <span class="flex flex-wrap items-center gap-2.5">
                  <strong
                    class="title text-lg leading-tight font-black tracking-[-0.03em] wrap-anywhere"
                  >
                    {{ nameOf(analysis) }}
                  </strong>
                  <BaseBadge v-if="analysis.isPublic" tone="info" data-badge="public"
                    >공개</BaseBadge
                  >
                </span>
                <span class="text-sm text-text-muted">
                  <template v-if="analysis.versionNumber">v{{ analysis.versionNumber }} · </template
                  >{{ levelLabel(analysis.level) }} · {{ formatDate(analysis.createdAt) }}
                </span>
                <span
                  v-if="memoFirstLine(analysis.memo)"
                  class="mt-1 max-w-full truncate text-sm"
                  data-section="memo"
                  >{{ memoFirstLine(analysis.memo) }}</span
                >
              </span>
              <span
                v-if="isInProgress(analysis.status)"
                class="relative block h-3 min-w-36 flex-[1_1_180px] overflow-hidden rounded-full bg-(--road-next)"
                role="progressbar"
                aria-label="분석 진행률"
                aria-valuemin="0"
                aria-valuemax="100"
                :aria-valuenow="analysis.progress"
              >
                <span
                  class="absolute inset-y-0 left-0 block overflow-hidden rounded-full bg-way transition-[width] duration-400 ease-in-out motion-reduce:transition-none"
                  :style="{ width: `${analysis.progress ?? 0}%` }"
                >
                  <svg
                    v-if="!reduced && analysis.id === glowId"
                    class="absolute inset-0 size-full"
                    viewBox="0 0 100 8"
                    preserveAspectRatio="none"
                    aria-hidden="true"
                    focusable="false"
                  >
                    <g data-role="progress-glow" :style="glowStyle">
                      <rect
                        x="-14"
                        y="-4"
                        width="28"
                        height="8"
                        class="fill-path-glow"
                        opacity="0.7"
                      />
                    </g>
                  </svg>
                </span>
              </span>
              <BaseBadge :tone="badgeTone(analysis.status)" data-status="badge">{{
                STATUS_LABELS[analysis.status] ?? analysis.status
              }}</BaseBadge>
              <span
                class="inline-flex min-h-11 items-center gap-1 text-sm font-bold text-primary group-hover:underline"
                aria-hidden="true"
                >{{ openLabel(analysis.status) }}<ChevronRight class="size-4.5"
              /></span>
            </RouterLink>
            <button
              v-if="canDelete(analysis)"
              type="button"
              class="inline-flex size-11 shrink-0 cursor-pointer items-center justify-center gap-1.5 self-end rounded-sm border-0 bg-transparent text-sm font-bold text-danger hover:bg-danger-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:cursor-default disabled:opacity-60 sm:w-auto sm:self-center sm:px-4"
              :aria-label="`${nameOf(analysis)} 삭제`"
              :disabled="deletingId != null"
              data-action="delete-analysis"
              @click="remove(analysis)"
            >
              <Trash2 class="size-4 shrink-0" aria-hidden="true" />
              <span class="max-sm:hidden">{{
                deletingId === analysis.id ? '삭제 중…' : '삭제'
              }}</span>
            </button>
          </div>
          <FlowRoutes v-if="analysis.id === topId" :analysis-id="analysis.id" />
        </li>
      </ul>

      <PageNav :page="page" :size="PAGE_SIZE" :total="total" @change="changePage" />
    </template>
  </section>
</template>
