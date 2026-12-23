<script setup>
// SC-25 내 프로젝트 목록 (P-1a AC14). 분석이 하나 이상 남은 내 프로젝트를 마지막 분석 요청 최신순으로 보여 준다.
// UX-7 AC64: 프로젝트(저장소) 하나에 카드 하나. 카드 아래에 최근 분석의 진행 막대와 실패 사유·"다시 시도"를 두고
// 이전 분석은 접어 둔다. 프로젝트 목록 응답에는 분석 상태가 없어 내 분석 목록(최신 100개)을 함께 불러 프로젝트별로 묶고,
// 실패 사유는 실패한 최근 분석만 상태 API로 묻는다. 이 둘이 실패하면 상태 줄만 숨긴다.
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ChevronRight, Plus } from 'lucide-vue-next'
import { fetchProjects } from '@/api/projects'
import { fetchAnalyses, fetchAnalysisStatus, rerunAnalysis } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { usePolling } from '@/composables/usePolling'
import { formatRelativeTime } from '@/utils/relativeTime'
import { formatDate } from '@/utils/dateFormat'
import { shortSha } from '@/components/project/projectLabels'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import SectionTabs from '@/components/common/SectionTabs.vue'
import PageNav from '@/components/common/PageNav.vue'
import { SOURCE_LABELS, levelLabel } from '@/components/project/projectLabels'
import WayBuddy from '@/components/way/WayBuddy.vue'
import ProjectAnalysisStatus from '@/components/project/ProjectAnalysisStatus.vue'

const PAGE_SIZE = 20
// AC64: 프로젝트별 최근 분석을 찾을 내 분석 목록 크기 (서버 상한 100)
const ANALYSIS_SIZE = 100

const items = ref([])
const page = ref(1)
const total = ref(0)
const loading = ref(true)
const loadError = ref('')

// 쪽을 빠르게 넘기면 이전 요청을 취소하고 늦게 온 응답은 버린다 (V-4)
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
    loadAnalyses()
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

// ── AC64 프로젝트별 최근 분석 상태 ──
const analyses = ref([])
const failureReasons = reactive({})
const retrying = reactive({})
const retryErrors = reactive({})
const analysesLatest = useLatestRequest()

async function loadAnalyses() {
  const request = analysesLatest.begin()
  try {
    const result = await fetchAnalyses({ page: 1, size: ANALYSIS_SIZE }, { signal: request.signal })
    if (!request.isCurrent()) return
    analyses.value = result?.items ?? []
    loadFailureReasons()
    if (inProgress.value.length > 0) statusPoller.start({ delay: STATUS_POLL_MS })
    else statusPoller.stop()
  } catch {
    if (request.isCurrent()) analyses.value = []
  }
}

/** 프로젝트 ID → { latest, older } (내 분석 목록이 최신순이라 처음 것이 최근) */
const byProject = computed(() => {
  const groups = {}
  for (const a of analyses.value) {
    if (a.projectId == null) continue
    if (!groups[a.projectId]) groups[a.projectId] = { latest: a, older: [] }
    else groups[a.projectId].older.push(a)
  }
  return groups
})

// 지금 쪽에 보이는 프로젝트의 최근 분석 중 아직 진행 중인 것은 상태 API로 다시 물어 막대·실패 사유를 고친다.
// 모두 끝나거나(DONE·FAILED) 화면을 떠나면 멈춘다 (PR #561 Codex, frontend/CLAUDE.md 폴링 규칙)
const STATUS_POLL_MS = 3000
const inProgress = computed(() =>
  items.value
    .map((p) => byProject.value[p.id]?.latest)
    .filter((a) => a && a.status !== 'DONE' && a.status !== 'FAILED'),
)
const statusPoller = usePolling(
  async (isCurrent) => {
    const targets = inProgress.value
    if (targets.length === 0) return false
    const results = await Promise.all(
      targets.map((a) => fetchAnalysisStatus(a.id).catch(() => null)),
    )
    if (!isCurrent()) return false
    const fresh = new Map()
    targets.forEach((a, i) => {
      const r = results[i]
      if (!r?.status) return
      fresh.set(a.id, { status: r.status, progress: r.progress })
      if (r.status === 'FAILED') failureReasons[a.id] = r.errorMessage ?? ''
    })
    if (fresh.size > 0) {
      analyses.value = analyses.value.map((a) =>
        fresh.has(a.id) ? { ...a, ...fresh.get(a.id) } : a,
      )
    }
    return inProgress.value.length > 0
  },
  { interval: STATUS_POLL_MS },
)

// 지금 쪽에 보이는 프로젝트 중 최근 분석이 실패한 것만 사유를 묻는다
async function loadFailureReasons() {
  const failed = items.value
    .map((p) => byProject.value[p.id]?.latest)
    .filter((a) => a?.status === 'FAILED' && !(a.id in failureReasons))
  await Promise.all(
    failed.map(async (a) => {
      try {
        const status = await fetchAnalysisStatus(a.id)
        failureReasons[a.id] = status?.errorMessage ?? ''
      } catch {
        failureReasons[a.id] = ''
      }
    }),
  )
}

async function retry(project) {
  const latestAnalysis = byProject.value[project.id]?.latest
  if (!latestAnalysis || retrying[project.id]) return
  retrying[project.id] = true
  retryErrors[project.id] = ''
  try {
    await rerunAnalysis(latestAnalysis.id)
    // 실패한 분석은 지워지고 새 분석이 접수된다. 목록을 다시 불러 새 상태를 보인다
    await load(page.value)
  } catch (error) {
    retryErrors[project.id] = errorMessage(error)
  } finally {
    retrying[project.id] = false
  }
}

onMounted(() => load(1))
</script>

<template>
  <section class="flex flex-col gap-5 pt-6 pb-8 sm:gap-6 sm:pt-7">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <h1 class="m-0 flex-1 text-xl font-black sm:text-[2rem]">저장소별 버전</h1>
      <BaseButton :to="{ name: 'analysis-new' }" class="sm:order-3">
        <Plus class="size-5" stroke-width="3" aria-hidden="true" />분석 요청
      </BaseButton>
      <SectionTabs section="projects" class="w-full min-w-0 pt-0! sm:order-2 sm:w-auto" />
    </div>

    <AsyncState :loading="loading" :error="loadError" :empty="false" @retry="load(page)">
      <div
        v-if="items.length === 0"
        class="flex min-h-80 flex-col items-center justify-center gap-4 py-10 text-center"
      >
        <WayBuddy :size="150" pose="tilt" mood="curious" class="mb-3" />
        <h2 class="m-0 text-xl font-black">아직 분석한 프로젝트가 없어요</h2>
        <p class="m-0">저장소 주소나 ZIP 하나로 시작해요.</p>
        <BaseButton :to="{ name: 'analysis-new' }" data-action="first-request">
          첫 분석 요청하기
        </BaseButton>
      </div>

      <template v-else>
        <ul class="m-0 flex list-none flex-col gap-4 p-0">
          <li
            v-for="project in items"
            :key="project.id"
            class="grid gap-x-10 gap-y-5 rounded-md bg-surface p-5 sm:px-6"
            :class="{ 'lg:grid-cols-[minmax(0,1.2fr)_minmax(0,1fr)]': byProject[project.id] }"
            :data-project-card="project.id"
          >
            <RouterLink
              :to="{ name: 'project-detail', params: { id: project.id } }"
              class="group flex flex-wrap items-center gap-x-4 gap-y-3 rounded-sm text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-primary"
              :data-project-id="project.id"
            >
              <span class="flex min-w-0 flex-[1_1_220px] flex-col gap-1">
                <strong class="text-lg leading-tight font-black tracking-[-0.03em] wrap-anywhere">{{
                  project.name
                }}</strong>
                <span class="text-sm text-text-muted" data-section="latest-version">
                  <span data-source>{{
                    SOURCE_LABELS[project.sourceType] ?? project.sourceType
                  }}</span>
                  ·
                  <template v-if="project.latestVersion">
                    <span class="font-semibold text-text">v{{ project.latestVersion.number }}</span>
                    <!-- AU-1 AC62: 긴 커밋 메시지 대신 짧은 해시·날짜 (메시지는 툴팁) -->
                    <template v-if="project.latestVersion.commitSha">
                      ·
                      <code
                        class="font-mono text-xs"
                        data-role="version-sha"
                        :title="project.latestVersion.commitMessage ?? undefined"
                        >{{ shortSha(project.latestVersion.commitSha) }}</code
                      >
                    </template>
                    <template
                      v-if="project.latestVersion.committedAt ?? project.latestVersion.createdAt"
                    >
                      ·
                      <span data-role="version-date">{{
                        formatDate(
                          project.latestVersion.committedAt ?? project.latestVersion.createdAt,
                        )
                      }}</span>
                    </template>
                  </template>
                  <template v-else>버전 정하는 중</template>
                </span>
                <span class="text-sm text-text-muted">
                  버전 {{ project.versionCount }}개 · 마지막 분석
                  {{ formatRelativeTime(project.lastAnalyzedAt) }}
                </span>
              </span>
              <span class="flex flex-wrap items-center gap-1.5">
                <BaseBadge v-for="level in project.levels" :key="level" data-level>
                  {{ levelLabel(level) }}
                </BaseBadge>
              </span>
              <span
                class="inline-flex min-h-11 items-center gap-1 text-sm font-bold text-primary group-hover:underline"
                aria-hidden="true"
                >버전 보기<ChevronRight class="size-4.5"
              /></span>
            </RouterLink>
            <!-- UX-7 AC64: 최근 분석 진행·실패 사유·다시 시도, 이전 분석은 접기 -->
            <ProjectAnalysisStatus
              v-if="byProject[project.id]"
              class="self-center"
              :latest="byProject[project.id].latest"
              :older="byProject[project.id].older"
              :failure-reason="failureReasons[byProject[project.id].latest.id] ?? ''"
              :can-retry="project.sourceType === 'URL'"
              :retrying="!!retrying[project.id]"
              :retry-error="retryErrors[project.id] ?? ''"
              @retry="retry(project)"
            />
          </li>
        </ul>
        <p class="m-0 text-text-muted">
          같은 저장소는 한 프로젝트로 묶여요. 다시 분석하면 버전이 늘고 바뀐 부분을 견줘 볼 수
          있어요.
        </p>
        <PageNav :page="page" :size="PAGE_SIZE" :total="total" @change="load" />
      </template>
    </AsyncState>
  </section>
</template>
