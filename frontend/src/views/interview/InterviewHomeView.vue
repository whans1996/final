<script setup>
// SC-30 면접 준비 (I-1b AC16). 옆 메뉴 "준비 > 면접 준비". 내 프로젝트를 골라 그 프로젝트의 면접 준비(SC-31)로 간다.
// NU-3 AC12: 카드의 장식 코드 층(NU-1g AC-T1)을 빼고 준비도 한 줄("질문 12 · 답 3 · 잘 답함 1")을 보인다.
// 준비도는 최근 분석한 프로젝트 10개까지(GET /api/users/me/interview-readiness?limit=10)라, 질문이 0개면
// "면접 질문을 아직 만들지 않았어요", 목록에 없으면(질문이 있는지 모름) 줄을 숨긴다. 조회가 실패해도 줄만 빼고 카드는 그대로 보인다.
// UX-8 AC41: 메뉴 "포트폴리오·자소서"(?tab=cover-letter)로 오면 프로젝트 링크에 그 tab을 넘겨 고른 프로젝트의 자소서 탭이 열린다.
// ProjectInterviewView가 받는 tab(pitch·cover-letter)만 넘기고 그 밖의 값은 버린다.
// UX-17: 질문을 만든 프로젝트가 있으면 그 프로젝트의 질문·소개·자소서·리허설을 위에 펼치고, 프로젝트 고르기는 그 아래에 둔다.
import { ArrowRight } from 'lucide-vue-next'
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fetchProjects } from '@/api/projects'
import { fetchInterviewReadiness } from '@/api/users'
import { fetchInterview } from '@/api/interviews'
import { fetchPitch } from '@/api/pitches'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import StateIcon from '@/components/common/StateIcon.vue'
import { answerState, answerStateKey } from '@/components/interview/answerState'
import { shortEvidenceLabel } from '@/components/interview/evidenceLayers'
import { groupByCategory } from '@/utils/interviewFormat'
import MoreText from '@/components/common/MoreText.vue'
import PageNav from '@/components/common/PageNav.vue'
import { SOURCE_LABELS, levelLabel } from '@/components/project/projectLabels'

const PAGE_SIZE = 20
const READINESS_LIMIT = 10
const PASSED_TABS = ['pitch', 'cover-letter']
// UX-8 AC45 안내 핵심 3개 (프로젝트 면접 준비 SC-31의 탭: 소개·기술 선택 · 면접 질문 · 자소서)
const HOME_POINTS = [
  '질문마다 근거가 되는 내 코드 줄을 보며 답을 써요',
  '소개·기술 선택에서 프로젝트 소개와 기술을 고른 이유를 정리해요',
  '자소서는 문장마다 내 코드 근거가 있는지 확인해 줘요',
]

const route = useRoute()
const passedTab = computed(() =>
  PASSED_TABS.includes(route.query.tab) ? String(route.query.tab) : null,
)
const CARD_ACTIONS = { pitch: '1분 소개 보기 →', 'cover-letter': '포트폴리오·자소서 보기 →' }
const cardAction = computed(() => CARD_ACTIONS[passedTab.value] ?? '면접 질문 보기 →')
function projectTo(projectId) {
  return {
    name: 'project-interview',
    params: { id: projectId },
    ...(passedTab.value ? { query: { tab: passedTab.value } } : {}),
  }
}

const items = ref([])
const page = ref(1)
const total = ref(0)
const loading = ref(true)
const loadError = ref('')

// 쪽을 빠르게 넘기거나 화면을 떠나면 이전 요청을 취소하고 늦게 온 응답은 버린다 (V-4)
const latest = useLatestRequest()

async function load(target) {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchProjects(
      { page: target, size: PAGE_SIZE },
      { signal: request.signal },
    )
    if (!request.isCurrent()) return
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

// 프로젝트 id → 준비도. null이면 아직 모르거나 조회 실패(줄을 그리지 않는다)
const readiness = ref(null)
const readinessLatest = useLatestRequest()

async function loadReadiness() {
  const request = readinessLatest.begin()
  try {
    const result = await fetchInterviewReadiness(
      { limit: READINESS_LIMIT },
      { signal: request.signal },
    )
    if (!request.isCurrent()) return
    readyProjects.value = result?.projects ?? []
    readiness.value = new Map((result?.projects ?? []).map((p) => [p.projectId, p]))
  } catch {
    // 준비도 줄만 빠진다. 카드와 면접 준비 이동은 그대로다
  }
}

// ── UX-17 가장 최근에 질문을 만든 프로젝트를 위에 펼친다 (질문 4개 · 30초 소개 · 자소서 · 리허설) ──
// 질문을 못 불러오면 이 묶음이 빠지고 프로젝트 고르기만 남는다. 소개를 못 불러오면 소개 글만 빠진다.
const FEATURED_QUESTIONS = 4
const featured = ref(null)
const featuredPitch = ref('')
const STATE_RANK = { NONE: 0, WEAK: 1, FAILED: 1, PARTIAL: 2, PENDING: 3, GOOD: 4 }

async function loadFeaturedPitch(analysisId) {
  try {
    const pitch = await fetchPitch(analysisId)
    if (pitch?.status !== 'DONE') return
    featuredPitch.value = pitch.editedScript?.shortScript ?? pitch.content?.shortScript ?? ''
  } catch {
    // 소개 글 대신 만들기 안내가 보인다
  }
}

const readyProjects = ref(null)
// ?tab=으로 온 때(포트폴리오·자소서)는 프로젝트를 고르는 화면이라 질문을 펼치지 않는다.
// 같은 화면에서 메뉴로 "면접 질문"에 오면 그때 한 번 불러온다 (UX-17 AC39)
let featuredAsked = false
watch([readyProjects, passedTab], ([projects, tab]) => {
  if (!projects || tab || featuredAsked) return
  featuredAsked = true
  loadFeatured(projects)
})

async function loadFeatured(projects) {
  const target = projects.find((p) => p.analysisStatus === 'DONE' && p.questionCount > 0)
  if (!target) return
  loadFeaturedPitch(target.analysisId)
  try {
    const interview = await fetchInterview(target.analysisId)
    const questions = groupByCategory(interview?.questions ?? []).flatMap((g) => g.items)
    if (questions.length) featured.value = { ...target, questions }
  } catch {
    // 아래 프로젝트 고르기로 갈 수 있다
  }
}

const showFeatured = computed(() => !passedTab.value && featured.value !== null)
/** 아직 답하지 않았거나 부족한 질문부터 4개 (같으면 질문 순서대로) */
const featuredQuestions = computed(() =>
  (featured.value?.questions ?? [])
    .map((question) => {
      const key = answerStateKey(question.answers ?? [])
      return { question, key, state: answerState(key) }
    })
    .sort((a, b) => (STATE_RANK[a.key] ?? 0) - (STATE_RANK[b.key] ?? 0))
    .slice(0, FEATURED_QUESTIONS),
)
function featuredTo(query = {}) {
  return {
    name: 'project-interview',
    params: { id: featured.value.projectId },
    query: { analysisId: featured.value.analysisId, ...query },
  }
}

function readinessLine(projectId) {
  const item = readiness.value?.get(projectId)
  if (!item.questionCount) return '면접 질문을 아직 만들지 않았어요'
  return `질문 ${item.questionCount} · 답 ${item.answeredCount} · 잘 답함 ${item.goodCount}`
}

const SIDE_CARD =
  'group flex flex-col gap-2 rounded-md bg-surface p-5 text-text no-underline transition-colors hover:bg-primary-soft focus-visible:outline-3 focus-visible:outline-primary sm:p-7'

onMounted(() => {
  load(1)
  loadReadiness()
})
</script>

<template>
  <section class="flex flex-col gap-5 py-6 lg:py-9">
    <header class="flex flex-wrap items-end justify-between gap-x-8 gap-y-2">
      <h1 class="min-w-0 wrap-anywhere">
        {{
          showFeatured
            ? `${featured.projectName} 면접 준비`
            : passedTab
              ? '포트폴리오·자소서'
              : '면접 준비'
        }}
      </h1>
      <p v-if="showFeatured" class="font-num font-semibold" data-role="featured-counts">
        질문 {{ featured.questionCount }} · 답한 질문 {{ featured.answeredCount }} · 잘 답한 질문
        {{ featured.goodCount }}
      </p>
    </header>

    <div
      v-if="showFeatured"
      class="grid grid-cols-1 gap-5 lg:grid-cols-[minmax(0,8fr)_minmax(0,5fr)]"
      data-section="featured"
    >
      <div class="flex flex-col gap-2 rounded-md bg-surface p-5 sm:p-7">
        <h2 class="text-lg font-bold">내 코드에서 나온 질문</h2>
        <ol class="flex list-none flex-col divide-y divide-border ps-0">
          <li
            v-for="({ question, key, state }, index) in featuredQuestions"
            :key="question.id"
            class="flex flex-wrap items-center gap-x-4 gap-y-3 py-4 last:pb-0"
            :data-featured-question="question.id"
          >
            <div class="flex min-w-0 flex-1 basis-64 flex-col gap-1">
              <strong class="line-clamp-2 leading-snug wrap-anywhere">{{
                question.question
              }}</strong>
              <span
                v-if="question.evidence?.length"
                class="truncate font-mono text-sm text-text-muted"
                >{{ shortEvidenceLabel(question.evidence[0]) }}</span
              >
            </div>
            <span
              class="inline-flex items-center gap-1 rounded-full bg-field px-3 py-1 text-sm font-semibold"
              :data-answer-state="key"
              ><StateIcon v-if="state.icon" :state="state.icon" />{{
                key === 'NONE' ? '아직' : state.label
              }}</span
            >
            <BaseButton
              size="sm"
              class="max-sm:ms-auto"
              :variant="index === 0 ? 'primary' : 'secondary'"
              :to="featuredTo({ question: question.id })"
              :aria-label="`${key === 'NONE' ? '답하기' : '다시 보기'}: ${question.question}`"
              data-action="answer-question"
              >{{ key === 'NONE' ? '답하기' : '다시 보기' }}</BaseButton
            >
          </li>
        </ol>
        <RouterLink
          v-if="featured.questions.length > FEATURED_QUESTIONS"
          :to="featuredTo()"
          class="mt-2 inline-flex min-h-11 items-center self-start font-semibold underline underline-offset-4 hover:text-primary focus-visible:outline-2 focus-visible:outline-primary"
          data-action="all-questions"
          >질문 {{ featured.questions.length }}개 모두 보기</RouterLink
        >
      </div>

      <div class="flex flex-col gap-4">
        <RouterLink :to="featuredTo({ tab: 'pitch' })" :class="SIDE_CARD" data-action="open-pitch">
          <span class="flex items-center justify-between gap-3 text-lg font-bold"
            >30초 소개<ArrowRight class="size-6 shrink-0" aria-hidden="true"
          /></span>
          <span class="line-clamp-4 leading-relaxed wrap-anywhere">{{
            featuredPitch ? `“${featuredPitch}”` : '내 코드로 30초·2분 소개 글을 만들어요.'
          }}</span>
        </RouterLink>
        <RouterLink
          :to="featuredTo({ tab: 'cover-letter' })"
          :class="SIDE_CARD"
          data-action="open-cover-letter"
        >
          <span class="flex items-center justify-between gap-3 text-lg font-bold"
            >자소서 확인<ArrowRight class="size-6 shrink-0" aria-hidden="true"
          /></span>
          <span>문장마다 내 코드 근거가 있는지 찾아 줘요.</span>
        </RouterLink>
        <div
          v-if="featured.questions.length > 1"
          class="flex flex-col gap-2 rounded-md bg-surface-2 p-5 sm:p-7"
        >
          <h2 class="text-lg font-bold">리허설</h2>
          <p>질문 {{ featured.questions.length }}개를 실제 면접처럼 이어서 답해요.</p>
          <RouterLink
            :to="featuredTo({ rehearsal: '1' })"
            class="mt-2 inline-flex min-h-13 items-center justify-center gap-2 rounded-full bg-ink px-6 font-bold text-bg no-underline transition-colors hover:bg-ink/85 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            data-action="start-rehearsal"
            >리허설 시작<ArrowRight class="size-5" aria-hidden="true"
          /></RouterLink>
        </div>
      </div>
    </div>

    <div class="flex flex-col gap-5" :class="showFeatured ? 'pt-6' : ''">
      <div>
        <h2 v-if="showFeatured" class="text-xl font-black">프로젝트 고르기</h2>
        <!-- UX-8 AC45: 한 줄 + 점 3개 -->
        <MoreText
          class="mt-1"
          :lead="
            passedTab
              ? '프로젝트를 고르면 소개 글을 만들고, 자소서 문장마다 내 코드 근거가 있는지 확인해요.'
              : '프로젝트를 고르면 최신 버전 분석으로 면접 예상 질문을 보고, 내 답에 AI 피드백을 받아요.'
          "
          :points="passedTab ? [] : HOME_POINTS"
        />
      </div>

      <AsyncState
        :loading="loading"
        :error="loadError"
        :empty="items.length === 0"
        empty-message="아직 분석한 프로젝트가 없어요"
        @retry="load(page)"
      >
        <template #empty-action>
          <BaseButton :to="{ name: 'analysis-new' }" data-action="first-request">
            분석 요청하기
          </BaseButton>
        </template>

        <ul class="grid list-none grid-cols-1 gap-5 ps-0 sm:grid-cols-2 lg:grid-cols-3">
          <li v-for="project in items" :key="project.id">
            <RouterLink
              :to="projectTo(project.id)"
              class="flex h-full flex-col gap-2 rounded-md bg-surface p-5 text-text no-underline transition-colors hover:bg-primary-soft focus-visible:outline-3 focus-visible:outline-primary sm:p-7"
              :data-project-id="project.id"
            >
              <span class="flex items-start justify-between gap-2">
                <strong class="line-clamp-2 min-w-0 text-lg leading-snug wrap-anywhere">{{
                  project.name
                }}</strong>
                <BaseBadge :tone="project.sourceType === 'URL' ? 'info' : 'neutral'">
                  {{ SOURCE_LABELS[project.sourceType] ?? project.sourceType }}
                </BaseBadge>
              </span>
              <span
                class="line-clamp-2 text-sm text-text-muted wrap-anywhere"
                data-section="latest-version"
              >
                <template v-if="project.latestVersion">
                  <span class="font-semibold text-text">v{{ project.latestVersion.number }}</span>
                  <template v-if="project.latestVersion.commitMessage">
                    · {{ project.latestVersion.commitMessage }}
                  </template>
                </template>
                <template v-else>버전 정하는 중</template>
              </span>
              <span
                v-if="readiness?.has(project.id)"
                class="font-num text-sm font-semibold text-text"
                data-role="readiness"
                >{{ readinessLine(project.id) }}</span
              >
              <span class="mt-auto flex flex-wrap items-center gap-2 pt-2">
                <BaseBadge v-for="level in project.levels" :key="level" tone="primary" data-level>
                  {{ levelLabel(level) }}
                </BaseBadge>
                <span class="ms-auto text-sm font-bold text-primary" aria-hidden="true">{{
                  cardAction
                }}</span>
              </span>
            </RouterLink>
          </li>
        </ul>

        <PageNav :page="page" :size="PAGE_SIZE" :total="total" @change="load" />
      </AsyncState>
    </div>
  </section>
</template>
