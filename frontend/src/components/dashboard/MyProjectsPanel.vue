<script setup>
// 대시보드 ② 내 프로젝트 (NU-3 AC17). GET /api/users/me/interview-readiness?limit=10 한 번으로
// 최근 프로젝트 최대 3개를 행으로 보인다: 프로젝트 이름 · 최근 분석 상태(분석 결과 링크) · 설명 준비도
// "질문 n · 답한 질문 m · 잘 답한 질문 k"와 막대 하나(옅은 칸 = 답한 질문, 진한 칸 = 잘 답한 질문) · "면접 연습 →".
// 질문이 없으면 막대 없이 "면접 질문 만들기 →". 실패는 이 구역에만 오류와 다시 시도를 보인다.
// 빈 상태의 분석 요청은 글자 링크다 (AC15: 대시보드 주 버튼은 오늘의 길의 "내 코드 분석 요청" 하나).
// UX-7 AC63: 끝난(DONE) 분석이 있는 행(앞 5개까지)은 학습 길의 지금 단계와 다음 할 일을 한 줄 더 보인다.
// 진행을 못 불러오면 그 줄만 숨긴다. 다 부르면 'loaded'로 행을 알린다 (대시보드 이어서 하기가 최근 분석을 고른다).
import { computed, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchInterviewReadiness } from '@/api/users'
import { errorMessage } from '@/api/http'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { loadJourney } from '@/composables/useJourney'
import { STATUS_LABELS, statusTone } from '@/utils/analysisStatus'
import { journeyAction, journeyStep } from '@/utils/journeyNext'

const SHOWN = 3
// UX-17 AC35: 대시보드에서 공부할 프로젝트를 고를 수 있게 BE 상한까지 받아 'loaded'로 모두 알린다
const LIMIT = 10
// AC63: 학습 길을 부르는 행 수 상한
const JOURNEY_ROWS = 5

const emit = defineEmits(['loaded'])

const data = ref(null)
const loading = ref(true)
const error = ref('')
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchInterviewReadiness({ limit: LIMIT }, { signal: request.signal })
    if (!request.isCurrent()) return
    data.value = result
    loading.value = false
    await loadJourneys(rows.value)
    if (request.isCurrent())
      emit(
        'loaded',
        rows.value.map((p) => ({ ...p, next: lineOf(p)?.action?.label ?? null })),
      )
  } catch (e) {
    if (!request.isCurrent()) return
    error.value = errorMessage(e)
    emit('loaded', [])
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}
load()

const rows = computed(() => data.value?.projects ?? [])
const projects = computed(() => rows.value.slice(0, SHOWN))

// 분석 ID → 학습 길 (못 불러오면 null이라 줄을 그리지 않는다)
const journeys = reactive({})

async function loadJourneys(list) {
  const ids = list
    .slice(0, JOURNEY_ROWS)
    .filter((p) => p.analysisStatus === 'DONE' && p.analysisId != null)
    .map((p) => p.analysisId)
  await Promise.all(
    ids.map(async (id) => {
      try {
        journeys[id] = await loadJourney(id)
      } catch {
        journeys[id] = null
      }
    }),
  )
}

function lineOf(p) {
  const journey = p.analysisStatus === 'DONE' && p.analysisId != null && journeys[p.analysisId]
  if (!journey) return null
  return {
    // 다음 할 일이 흐름이면 그 단계가 버튼 글에 있다. 분석 전체 단계(읽기·정리하기…)를 함께 적으면 서로 어긋나 보인다 (UX-8 AC48)
    step: journey.next?.kind === 'FLOW_UNIT' ? null : journeyStep(journey),
    action: journeyAction(p.analysisId, journey.next, p.projectId),
  }
}

/** 프로젝트 ID → 지금 단계·다음 할 일. 끝난 분석이 아니거나 진행이 없으면 없다 */
const journeyLines = computed(() => {
  const lines = {}
  for (const p of projects.value) {
    const line = lineOf(p)
    if (line) lines[p.projectId] = line
  }
  return lines
})

const percent = (part, total) => (total > 0 ? Math.round((Math.min(part, total) / total) * 100) : 0)
</script>

<template>
  <div class="flex flex-col gap-3">
    <div class="flex flex-wrap items-baseline justify-between gap-2">
      <h2 class="m-0">내 프로젝트</h2>
      <RouterLink
        to="/analyses"
        class="inline-flex min-h-11 items-center text-sm"
        data-action="all-projects"
        >내 프로젝트 전체</RouterLink
      >
    </div>

    <p v-if="loading" role="status" class="m-0 text-text-muted">불러오는 중…</p>
    <div v-else-if="error">
      <p class="mb-2 text-danger" role="alert">{{ error }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-projects" @click="load">
        다시 시도
      </BaseButton>
    </div>
    <p v-else-if="projects.length === 0" class="m-0 text-text-muted" data-message="projects-empty">
      아직 분석한 프로젝트가 없어요.
      <RouterLink to="/analyses/new" class="font-semibold">첫 분석을 요청해 보세요</RouterLink>
    </p>
    <ul v-else class="m-0 flex list-none flex-col p-0">
      <li
        v-for="p in projects"
        :key="p.projectId"
        class="flex flex-col gap-3 border-t-2 border-border py-5 first:border-t-0 last:pb-0 lg:flex-row lg:items-center lg:gap-8"
        :data-project-row="p.projectId"
      >
        <div
          class="flex min-w-0 flex-row flex-wrap items-center gap-x-3 gap-y-1 lg:w-72 lg:shrink-0 lg:flex-col lg:items-start"
        >
          <strong class="text-lg leading-snug wrap-anywhere">{{ p.projectName }}</strong>
          <RouterLink
            v-if="p.analysisId"
            :to="`/analyses/${p.analysisId}`"
            class="inline-flex min-h-11 items-center self-start text-sm no-underline hover:opacity-80 lg:min-h-0"
            data-action="open-analysis"
          >
            <BaseBadge :tone="statusTone(p.analysisStatus)">
              {{ STATUS_LABELS[p.analysisStatus] ?? p.analysisStatus }}
            </BaseBadge>
          </RouterLink>
          <span v-else class="text-sm text-text-muted">분석 없음</span>
        </div>

        <div class="flex min-w-0 flex-1 flex-col gap-1.5">
          <span class="font-num text-sm" data-role="readiness"
            >질문 {{ p.questionCount }} · 답한 질문 {{ p.answeredCount }} · 잘 답한 질문
            {{ p.goodCount }}</span
          >
          <div
            v-if="p.questionCount > 0"
            role="progressbar"
            aria-label="설명 준비도"
            aria-valuemin="0"
            :aria-valuemax="p.questionCount"
            :aria-valuenow="Math.min(p.goodCount, p.questionCount)"
            :aria-valuetext="`질문 ${p.questionCount}개 중 답한 질문 ${p.answeredCount}개, 잘 답한 질문 ${p.goodCount}개`"
            class="relative h-2.5 w-full max-w-96 overflow-hidden rounded-full bg-border"
          >
            <span
              class="absolute inset-y-0 left-0 bg-rail"
              data-role="answered-fill"
              :style="{ width: `${percent(p.answeredCount, p.questionCount)}%` }"
            />
            <span
              class="absolute inset-y-0 left-0 bg-ink"
              data-role="good-fill"
              :style="{ width: `${percent(p.goodCount, p.questionCount)}%` }"
            />
          </div>
          <!-- UX-7 AC63: 학습 길 지금 단계와 다음 할 일 -->
          <p
            v-if="journeyLines[p.projectId]"
            class="m-0 flex flex-wrap items-center gap-x-3 text-sm"
            data-role="journey-line"
          >
            <span
              v-if="journeyLines[p.projectId].step"
              class="text-text-muted"
              data-role="journey-step"
              >지금 단계:
              <strong class="text-text">{{ journeyLines[p.projectId].step.label }}</strong></span
            >
            <RouterLink
              v-if="journeyLines[p.projectId].action"
              :to="journeyLines[p.projectId].action.to"
              class="inline-flex min-h-11 items-center font-semibold wrap-anywhere lg:min-h-8"
              data-action="journey-next"
              >{{ journeyLines[p.projectId].action.label }} →</RouterLink
            >
          </p>
        </div>

        <!-- AU-1 AC59: 끝난(DONE) 분석만 면접 준비로 잇는다 (실패·진행 중이면 링크 없음) -->
        <RouterLink
          v-if="p.analysisStatus === 'DONE' && p.questionCount > 0"
          :to="`/projects/${p.projectId}/interview`"
          class="inline-flex min-h-12 shrink-0 items-center self-start rounded-full bg-field px-5 text-sm font-semibold text-text no-underline transition-colors hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary lg:self-center"
          data-action="practice-interview"
          >면접 연습 →</RouterLink
        >
        <RouterLink
          v-else-if="p.analysisStatus === 'DONE'"
          :to="`/projects/${p.projectId}/interview`"
          class="inline-flex min-h-12 shrink-0 items-center self-start rounded-full bg-field px-5 text-sm font-semibold text-text no-underline transition-colors hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary lg:self-center"
          data-action="make-questions"
          >면접 준비 →</RouterLink
        >
      </li>
    </ul>
  </div>
</template>
