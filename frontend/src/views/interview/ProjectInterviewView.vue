<script setup>
// SC-31 프로젝트별 면접 준비 (I-1b AC17). 기준 분석은 DONE 분석 중 버전 번호가 가장 큰 것, 같으면 가장 나중에 요청한 것이고,
// 분석 고르기(DONE만)로 바꾸면 주소 ?analysisId=에 남는다 (그 프로젝트의 DONE 분석이 아니면 기본값).
// 면접 질문·답·피드백은 SC-07의 면접 준비 탭(InterviewTab)을 그대로 쓴다. I-2가 이 화면에 소개 스크립트·내보내기를 붙인다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchProject } from '@/api/projects'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { doneAnalyses } from '@/utils/interviewFormat'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import InterviewTab from '@/components/interview/InterviewTab.vue'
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
          </div>
          <InterviewTab :key="selectedId" :analysis-id="selectedId" />
        </template>
      </template>
    </AsyncState>
  </section>
</template>
