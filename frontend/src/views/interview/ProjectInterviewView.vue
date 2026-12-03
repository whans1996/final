<script setup>
// SC-31 프로젝트별 면접 준비 (I-1b AC17). 기준 분석은 DONE 분석 중 버전 번호가 가장 큰 것, 같으면 가장 나중에 요청한 것이고,
// 분석 고르기(DONE만)로 바꾸면 주소 ?analysisId=에 남는다 (그 프로젝트의 DONE 분석이 아니면 기본값).
// 면접 질문·답·피드백은 SC-07의 면접 준비 탭(InterviewTab)을 그대로 쓴다.
// I-2: 탭 "면접 질문"(기본)·"소개·기술 선택"(?tab=pitch, 분석을 바꿔도 유지), Markdown 내보내기(소개 자료 DONE일 때),
// 새 버전 분석의 면접 질문 갱신 안내(AC14~AC17).
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchProject } from '@/api/projects'
import { fetchPitch } from '@/api/pitches'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { doneAnalyses } from '@/utils/interviewFormat'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import InterviewTab from '@/components/interview/InterviewTab.vue'
import InterviewUpdateNotice from '@/components/interview/InterviewUpdateNotice.vue'
import PitchTab from '@/components/interview/PitchTab.vue'
import PortfolioExportButton from '@/components/interview/PortfolioExportButton.vue'
import { levelLabel } from '@/components/project/projectLabels'

const route = useRoute()
const router = useRouter()

const project = ref(null)
const loading = ref(true)
const notFound = ref(false)
const loadError = ref('')

const projectId = computed(() => Number(route.params.id))
const candidates = computed(() => doneAnalyses(project.value))
const selectedId = computed(() => {
  const wanted = Number(route.query.analysisId)
  if (candidates.value.some((a) => a.id === wanted)) return wanted
  return candidates.value[0]?.id ?? null
})

function optionLabel(analysis) {
  const version = analysis.versionNumber == null ? '버전 없음' : `v${analysis.versionNumber}`
  return `${version} · ${levelLabel(analysis.level)}`
}

function select(event) {
  router.replace({ query: { ...route.query, analysisId: event.target.value } })
}

const TABS = [
  { value: 'interview', label: '면접 질문' },
  { value: 'pitch', label: '소개·기술 선택' },
]

const tab = computed({
  get: () => (route.query.tab === 'pitch' ? 'pitch' : 'interview'),
  set: (value) => {
    const query = { ...route.query }
    if (value === 'pitch') query.tab = 'pitch'
    else delete query.tab
    router.replace({ query })
  },
})

// 선택한 분석의 면접 질문·소개 자료 상태. 탭이 알려 주고, 소개 자료는 내보내기 버튼을 위해 분석을 고를 때 한 번 더 조회한다
const interviewStatus = ref(null)
const pitchStatus = ref(null)
const pitchLatest = useLatestRequest()

async function loadPitchStatus(id) {
  const request = pitchLatest.begin()
  pitchStatus.value = null
  if (id == null) return
  try {
    const result = await fetchPitch(id, { signal: request.signal })
    if (request.isCurrent()) pitchStatus.value = result.status
  } catch {
    // 내보내기 버튼만 비활성으로 남는다. 탭이 열리면 탭이 오류를 보인다
  }
}

// 탭이 알린 상태가 가장 새롭다. 아직 오지 않은 화면의 첫 조회는 버린다 (늦게 와서 PENDING을 DONE으로 덮지 않게)
function onPitchStatus(status) {
  pitchLatest.invalidate()
  pitchStatus.value = status
}

watch(
  selectedId,
  (id) => {
    interviewStatus.value = null
    loadPitchStatus(id)
  },
  { immediate: true },
)

// 다른 프로젝트로 옮기거나 화면을 떠나면 이전 요청을 취소하고 늦게 온 응답은 버린다 (V-4)
const latest = useLatestRequest()

async function load(id) {
  const request = latest.begin()
  loading.value = true
  notFound.value = false
  loadError.value = ''
  try {
    const result = await fetchProject(id, { signal: request.signal })
    if (!request.isCurrent()) return
    project.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    if (errorCode(error) === 'PROJECT_404') notFound.value = true
    else loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(
  projectId,
  (id) => {
    // 이 화면이 아닌 주소로 나가는 중이면 params.id가 없어 NaN이 된다
    if (!Number.isInteger(id)) return
    project.value = null
    load(id)
  },
  { immediate: true },
)
</script>

<template>
  <section class="flex flex-col gap-6 py-8">
    <RouterLink :to="{ name: 'interview-home' }" class="text-sm" data-action="back"
      >← 면접 준비</RouterLink
    >

    <p
      v-if="notFound"
      class="rounded-md border border-border bg-surface px-4 py-6 text-center text-text-muted"
      data-message="not-found"
    >
      프로젝트를 찾을 수 없어요.
    </p>

    <AsyncState v-else :loading="loading" :error="loadError" @retry="load(projectId)">
      <template v-if="project">
        <header class="flex flex-col gap-3">
          <h1 class="min-w-0 wrap-anywhere">{{ project.name }} 면접 준비</h1>
          <RouterLink
            :to="{ name: 'project-detail', params: { id: project.id } }"
            class="self-start text-sm"
            data-action="project"
            >프로젝트 보기</RouterLink
          >
        </header>

        <div
          v-if="candidates.length === 0"
          class="flex flex-col items-start gap-3 rounded-md border border-border bg-surface px-4 py-6"
          data-message="no-done"
        >
          <p class="text-text-muted">아직 완료된 분석이 없어요.</p>
          <BaseButton
            variant="secondary"
            :to="{ name: 'project-detail', params: { id: project.id } }"
          >
            프로젝트로 가기
          </BaseButton>
        </div>

        <template v-else>
          <div class="flex flex-wrap items-center gap-3">
            <label for="interview-analysis" class="text-sm font-semibold">기준 분석</label>
            <select
              id="interview-analysis"
              class="h-10 rounded-sm border border-border bg-surface px-3 text-text"
              :value="selectedId"
              data-select="analysis"
              @change="select"
            >
              <option v-for="analysis in candidates" :key="analysis.id" :value="analysis.id">
                {{ optionLabel(analysis) }}
              </option>
            </select>
            <RouterLink
              :to="{ name: 'analysis-detail', params: { id: selectedId } }"
              class="text-sm"
              data-action="analysis"
              >분석 상세 보기</RouterLink
            >
            <PortfolioExportButton
              :key="selectedId"
              :analysis-id="selectedId"
              :ready="pitchStatus === 'DONE'"
              class="sm:ms-auto"
            />
          </div>
          <BaseTabs v-model="tab" :items="TABS" label="면접 준비">
            <template #interview>
              <div class="flex flex-col gap-4">
                <InterviewUpdateNotice
                  :project="project"
                  :selected-id="selectedId"
                  :selected-status="interviewStatus"
                />
                <InterviewTab
                  :key="selectedId"
                  :analysis-id="selectedId"
                  @status="interviewStatus = $event"
                />
              </div>
            </template>
            <template #pitch>
              <PitchTab :key="selectedId" :analysis-id="selectedId" @status="onPitchStatus" />
            </template>
          </BaseTabs>
        </template>
      </template>
    </AsyncState>
  </section>
</template>
