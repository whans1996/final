<script setup>
// SC-30 면접 준비 (I-1b AC16). 옆 메뉴 "준비 > 면접 준비". 내 프로젝트를 골라 그 프로젝트의 면접 준비(SC-31)로 간다.
// NU-3 AC12: 카드의 장식 코드 층(NU-1g AC-T1)을 빼고 준비도 한 줄("질문 12 · 답 3 · 잘 답함 1")을 보인다.
// 준비도는 최근 분석한 프로젝트 10개까지(GET /api/users/me/interview-readiness?limit=10)라, 질문이 0개면
// "면접 질문을 아직 만들지 않았어요", 목록에 없으면(질문이 있는지 모름) 줄을 숨긴다. 조회가 실패해도 줄만 빼고 카드는 그대로 보인다.
// UX-8 AC41: 메뉴 "포트폴리오·자소서"(?tab=cover-letter)로 오면 프로젝트 링크에 그 tab을 넘겨 고른 프로젝트의 자소서 탭이 열린다.
// ProjectInterviewView가 받는 tab(pitch·cover-letter)만 넘기고 그 밖의 값은 버린다.
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fetchProjects } from '@/api/projects'
import { fetchInterviewReadiness } from '@/api/users'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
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
    readiness.value = new Map((result?.projects ?? []).map((p) => [p.projectId, p]))
  } catch {
    // 준비도 줄만 빠진다. 카드와 면접 준비 이동은 그대로다
  }
}

function readinessLine(projectId) {
  const item = readiness.value?.get(projectId)
  if (!item.questionCount) return '면접 질문을 아직 만들지 않았어요'
  return `질문 ${item.questionCount} · 답 ${item.answeredCount} · 잘 답함 ${item.goodCount}`
}

onMounted(() => {
  load(1)
  loadReadiness()
})
</script>

<template>
  <!-- UX-16 AC24 노선도 시안: 프로젝트를 긴 알약 줄로 쌓고 끝에 "답하러 가기" -->
  <section class="mx-auto flex max-w-[900px] flex-col gap-6 py-8">
    <div class="flex flex-col items-center text-center">
      <h1 class="text-2xl font-black">면접 준비</h1>
      <!-- UX-8 AC45: 한 줄 + 점 3개 -->
      <MoreText
        class="mt-1 items-center [&_ul]:text-left"
        lead="프로젝트를 고르면 최신 버전 분석으로 면접 예상 질문을 보고, 내 답에 AI 피드백을 받아요."
        :points="HOME_POINTS"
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

      <ul class="m-0 flex list-none flex-col gap-3 ps-0">
        <li v-for="project in items" :key="project.id">
          <RouterLink
            :to="projectTo(project.id)"
            class="flex flex-col gap-2 rounded-md bg-surface px-6 py-5 text-text no-underline transition-colors hover:bg-way-soft focus-visible:outline-2 focus-visible:outline-primary"
            :data-project-id="project.id"
          >
            <span class="flex flex-wrap items-center gap-2">
              <strong class="min-w-0 wrap-anywhere text-lg">{{ project.name }}</strong>
              <BaseBadge :tone="project.sourceType === 'URL' ? 'info' : 'neutral'">
                {{ SOURCE_LABELS[project.sourceType] ?? project.sourceType }}
              </BaseBadge>
            </span>
            <span class="text-sm text-text-muted" data-section="latest-version">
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
            <span class="flex flex-wrap items-center gap-2">
              <BaseBadge v-for="level in project.levels" :key="level" tone="primary" data-level>
                {{ levelLabel(level) }}
              </BaseBadge>
            </span>
            <span
              class="self-end rounded-full bg-way px-6 py-2.5 text-sm font-bold text-on-yel"
              aria-hidden="true"
              >{{ cardAction }}</span
            >
          </RouterLink>
        </li>
      </ul>

      <PageNav :page="page" :size="PAGE_SIZE" :total="total" @change="load" />
    </AsyncState>
  </section>
</template>
