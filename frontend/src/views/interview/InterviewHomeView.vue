<script setup>
// SC-30 면접 준비 (I-1b AC16). 옆 메뉴 "준비 > 면접 준비". 내 프로젝트를 골라 그 프로젝트의 면접 준비(SC-31)로 간다.
// NU-3 AC12: 카드의 장식 코드 층(NU-1g AC-T1)을 빼고 준비도 한 줄("질문 12 · 답 3 · 잘 답함 1")을 보인다.
// 준비도는 최근 분석한 프로젝트 10개까지(GET /api/users/me/interview-readiness?limit=10)라, 질문이 0개면
// "면접 질문을 아직 만들지 않았어요", 목록에 없으면(질문이 있는지 모름) 줄을 숨긴다. 조회가 실패해도 줄만 빼고 카드는 그대로 보인다.
// UX-8 AC41: 메뉴 "포트폴리오·자소서"(?tab=cover-letter)로 오면 프로젝트 링크에 그 tab을 넘겨 고른 프로젝트의 자소서 탭이 열린다.
// ProjectInterviewView가 받는 tab(pitch·cover-letter)만 넘기고 그 밖의 값은 버린다.
// UX-18: 질문을 만든 프로젝트가 있으면 면접까지 가는 길(소개·질문·자소서·리허설)과 다음 질문을 위에 둔다.
// UX-17: 질문을 만든 프로젝트가 있으면 그 프로젝트의 질문·소개·자소서·리허설을 위에 펼치고, 프로젝트 고르기는 그 아래에 둔다.
import { ChevronRight, FileText, Mic, PencilLine } from 'lucide-vue-next'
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
import InlineCode from '@/components/common/InlineCode.vue'
import StateIcon from '@/components/common/StateIcon.vue'
import WayRoad from '@/components/way/WayRoad.vue'
import WaySign from '@/components/way/WaySign.vue'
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

const nextOne = computed(() => featuredQuestions.value[0] ?? null)
const otherQuestions = computed(() => featuredQuestions.value.slice(1))
/** UX-18: 면접까지 가는 길. 아는 것만 적는다 (자소서·리허설을 마쳤는지는 여기서 모른다) */
const roadStops = computed(() => {
  const f = featured.value
  if (!f) return []
  return [
    {
      key: 'pitch',
      label: '소개',
      note: featuredPitch.value ? '다 썼어요' : null,
      known: Boolean(featuredPitch.value),
      to: featuredTo({ tab: 'pitch' }),
    },
    {
      key: 'questions',
      label: '질문',
      note: `${f.questionCount}개 중 ${f.answeredCount}개`,
      known: f.answeredCount >= f.questionCount,
      to: featuredTo(),
    },
    {
      key: 'cover-letter',
      label: '자소서',
      known: false,
      to: featuredTo({ tab: 'cover-letter' }),
    },
    ...(f.questions.length > 1
      ? [{ key: 'rehearsal', label: '리허설', known: false, to: featuredTo({ rehearsal: '1' }) }]
      : []),
  ]
})

const SIDE_ROW =
  'flex min-h-16 items-center gap-4 py-3.5 pe-2 text-text no-underline hover:bg-code-bg focus-visible:outline-3 focus-visible:outline-primary'

onMounted(() => {
  load(1)
  loadReadiness()
})
</script>

<template>
  <section class="flex flex-col gap-5 py-6 lg:py-9">
    <header class="flex flex-wrap items-end justify-between gap-x-8 gap-y-2">
      <h1 class="m-0 min-w-0 text-xl font-black wrap-anywhere">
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

    <div v-if="showFeatured" class="flex flex-col gap-8" data-section="featured">
      <WayRoad :stops="roadStops" :at="1" label="면접 준비 길" goal="면접" />
      <div class="grid grid-cols-1 items-start gap-x-8 gap-y-6 lg:grid-cols-2">
        <div class="flex min-w-0 flex-col gap-3">
          <div
            v-if="nextOne"
            class="flex flex-col items-start gap-3 rounded-md border-2 border-b-5 border-way bg-way-soft/50 p-5 sm:p-6"
            :data-featured-question="nextOne.question.id"
          >
            <h2 class="m-0 flex w-full items-center justify-between gap-3 text-base font-bold">
              다음 질문
              <span
                class="inline-flex items-center gap-1 text-sm font-semibold"
                :data-answer-state="nextOne.key"
                ><StateIcon v-if="nextOne.state.icon" :state="nextOne.state.icon" />{{
                  nextOne.key === 'NONE' ? '아직' : nextOne.state.label
                }}</span
              >
            </h2>
            <strong class="text-lg leading-snug wrap-anywhere"
              ><InlineCode :text="nextOne.question.question"
            /></strong>
            <span
              v-if="nextOne.question.evidence?.length"
              class="max-w-full truncate font-mono text-sm text-text-muted"
              >{{ shortEvidenceLabel(nextOne.question.evidence[0]) }}</span
            >
            <BaseButton
              :to="featuredTo({ question: nextOne.question.id })"
              :aria-label="`${nextOne.key === 'NONE' ? '답하기' : '다시 보기'}: ${nextOne.question.question}`"
              data-action="answer-question"
              >{{ nextOne.key === 'NONE' ? '답하기' : '다시 보기' }}</BaseButton
            >
          </div>
          <ol class="m-0 flex list-none flex-col divide-y divide-border ps-0">
            <li
              v-for="{ question, key, state } in otherQuestions"
              :key="question.id"
              :data-featured-question="question.id"
            >
              <RouterLink
                :to="featuredTo({ question: question.id })"
                :class="SIDE_ROW"
                :aria-label="`${key === 'NONE' ? '답하기' : '다시 보기'}: ${question.question}`"
                data-action="answer-question"
              >
                <WaySign :known="key === 'GOOD'" :size="34" />
                <span class="line-clamp-2 min-w-0 flex-1 font-semibold wrap-anywhere"
                  ><InlineCode :text="question.question"
                /></span>
                <span
                  class="inline-flex shrink-0 items-center gap-1 text-sm text-text-muted"
                  :data-answer-state="key"
                  ><StateIcon v-if="state.icon" :state="state.icon" />{{
                    key === 'NONE' ? '아직' : state.label
                  }}</span
                >
              </RouterLink>
            </li>
          </ol>
          <RouterLink
            v-if="featured.questions.length > FEATURED_QUESTIONS"
            :to="featuredTo()"
            class="inline-flex min-h-11 items-center self-start font-bold text-primary no-underline hover:underline focus-visible:outline-2 focus-visible:outline-primary"
            data-action="all-questions"
            >질문 {{ featured.questions.length }}개 모두 보기</RouterLink
          >
        </div>

        <div class="flex min-w-0 flex-col divide-y-2 divide-border">
          <RouterLink :to="featuredTo({ tab: 'pitch' })" :class="SIDE_ROW" data-action="open-pitch">
            <FileText class="size-6 shrink-0" aria-hidden="true" />
            <span class="flex min-w-0 flex-1 flex-col gap-0.5"
              ><strong>30초 소개</strong>
              <span class="line-clamp-2 text-[15px] text-text-muted wrap-anywhere">{{
                featuredPitch ? `“${featuredPitch}”` : '내 코드로 30초·2분 소개 글을 만들어요.'
              }}</span></span
            >
            <ChevronRight class="size-5 shrink-0" aria-hidden="true" />
          </RouterLink>
          <RouterLink
            :to="featuredTo({ tab: 'cover-letter' })"
            :class="SIDE_ROW"
            data-action="open-cover-letter"
          >
            <PencilLine class="size-6 shrink-0" aria-hidden="true" />
            <span class="flex min-w-0 flex-1 flex-col gap-0.5"
              ><strong>자소서 확인</strong>
              <span class="text-[15px] text-text-muted"
                >문장마다 내 코드 근거가 있는지 찾아 줘요.</span
              ></span
            >
            <ChevronRight class="size-5 shrink-0" aria-hidden="true" />
          </RouterLink>
          <RouterLink
            v-if="featured.questions.length > 1"
            :to="featuredTo({ rehearsal: '1' })"
            :class="SIDE_ROW"
            data-action="start-rehearsal"
          >
            <Mic class="size-6 shrink-0" aria-hidden="true" />
            <span class="flex min-w-0 flex-1 flex-col gap-0.5"
              ><strong>리허설 시작</strong>
              <span class="text-[15px] text-text-muted"
                >질문 {{ featured.questions.length }}개를 실제 면접처럼 이어서 답해요.</span
              ></span
            >
            <ChevronRight class="size-5 shrink-0" aria-hidden="true" />
          </RouterLink>
        </div>
      </div>
    </div>

    <div class="flex flex-col gap-5" :class="showFeatured ? 'pt-6' : ''">
      <div>
        <h2 v-if="showFeatured" class="m-0 text-lg font-bold">프로젝트 고르기</h2>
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
              class="flex h-full flex-col gap-2 rounded-md bg-surface p-5 text-text no-underline transition-colors hover:bg-code-bg focus-visible:outline-3 focus-visible:outline-primary"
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
