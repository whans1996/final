<script setup>
// SC-31 프로젝트별 면접 준비 (I-1b AC17). 기준 분석은 DONE 분석 중 버전 번호가 가장 큰 것, 같으면 가장 나중에 요청한 것이고,
// 분석 고르기(DONE만)로 바꾸면 주소 ?analysisId=에 남는다 (그 프로젝트의 DONE 분석이 아니면 기본값).
// 면접 질문·답·피드백은 SC-07의 면접 준비 탭(InterviewTab)을 그대로 쓴다.
// I-2: 탭 "면접 질문"(기본)·"소개·기술 선택"(?tab=pitch, 분석을 바꿔도 유지), Markdown 내보내기(소개 자료 DONE일 때),
// 새 버전 분석의 면접 질문 갱신 안내(AC14~AC17).
// WP-9: 세 번째 탭 "자소서"(?tab=cover-letter, AC22). 자소서를 쓰던 중(보내지 않은 글)에 탭이나 분석을 바꾸면 탭이 사라져 글이
// 없어지므로 먼저 묻는다 (AC23. 경로가 바뀌는 이동은 탭 안 useLeaveGuard가 묻는다).
// NU-3 AC36: Markdown 복사의 저장소 링크 기본값용으로 프로젝트의 sourceType·sourceUrl과 고른 기준 분석의 공개 여부를
// 내보내기 버튼에 넘긴다 (공개된 저장소 주소 분석이면 "저장소 링크 넣기"가 켜진 채 시작).
// UX-7 AC66: 면접 질문 탭이 "질문 없음(NONE)"을 처음 알리면 화면이 한 번만 질문 만들기를 부른다(사용자 한도 차감).
// 성공하면 탭을 다시 띄워 만드는 중(PENDING)부터 보이고, 실패하면 탭의 "질문 만들기" 버튼을 그대로 두고 오류를 보인다.
// 화면 하나에 한 번뿐이라(분석을 바꿔도 다시 하지 않음) 되풀이되지 않는다.
// UX-7 AC87: 취업 목표의 면접일이 오늘 이후면 머리에 "면접 D-n"을 보이고, 공고 키워드를 면접 질문 탭에 넘겨 그쪽 질문을 강조한다.
// 준비도를 불러오지 못하면 표시만 빠진다 (면접 준비는 그대로).
// UX-17: 머리는 한 줄(이름·순서 안내 | 기준 분석·링크)로 줄여 질문·소개 글이 첫 화면에 들어오게 한다. 첫 화면(SC-30)의 "답하기"는
// ?question=, "리허설 시작"은 ?rehearsal=1로 오고, 분석을 바꾸면 두 값은 주소에서 뺀다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchProject } from '@/api/projects'
import { fetchPitch } from '@/api/pitches'
import { requestInterview } from '@/api/interviews'
import { fetchCareerReadiness } from '@/api/career'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { LEAVE_DIALOG } from '@/composables/useLeaveGuard'
import { doneAnalyses } from '@/utils/interviewFormat'
import { roomLink } from '@/utils/codeLink'
import { dDayLabel, todayInSeoul } from '@/utils/seoulDate'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import CoverLetterTab from '@/components/coverletter/CoverLetterTab.vue'
import InterviewTab from '@/components/interview/InterviewTab.vue'
import InterviewUpdateNotice from '@/components/interview/InterviewUpdateNotice.vue'
import PitchTab from '@/components/interview/PitchTab.vue'
import PortfolioExportButton from '@/components/interview/PortfolioExportButton.vue'
import { levelLabel } from '@/components/project/projectLabels'
import BackLink from '@/components/common/BackLink.vue'

const route = useRoute()
const router = useRouter()

const project = ref(null)
const loading = ref(true)
const notFound = ref(false)
const loadError = ref('')

const projectId = computed(() => Number(route.params.id))
const candidates = computed(() => doneAnalyses(project.value))
const selectedIsPublic = computed(
  () => project.value?.analyses?.find((a) => a.id === selectedId.value)?.isPublic === true,
)
const selectedId = computed(() => {
  const wanted = Number(route.query.analysisId)
  if (candidates.value.some((a) => a.id === wanted)) return wanted
  return candidates.value[0]?.id ?? null
})

function optionLabel(analysis) {
  const version = analysis.versionNumber == null ? '버전 없음' : `v${analysis.versionNumber}`
  return `${version} · ${levelLabel(analysis.level)}`
}

// 자소서 탭에 보내지 않은 글이 있는지 (탭이 알린다). 있으면 탭·분석 바꾸기를 먼저 묻는다 (WP-9 AC23)
const coverLetterDirty = ref(false)
const pendingSwitch = ref(null)
const switchOpen = computed({
  get: () => pendingSwitch.value !== null,
  set: (value) => {
    if (!value) pendingSwitch.value = null
  },
})
const SWITCH_DIALOG = { ...LEAVE_DIALOG, title: '저장하지 않은 자소서가 사라져요' }

function guarded(action) {
  if (coverLetterDirty.value) pendingSwitch.value = action
  else action()
}

function confirmSwitch() {
  const action = pendingSwitch.value
  pendingSwitch.value = null
  coverLetterDirty.value = false
  action?.()
}

// 첫 화면에서 고른 질문·리허설은 그 분석을 처음 열 때만 쓴다
const startQuestionId = computed(() => Number(route.query.question) || null)
const startRehearsal = computed(() => route.query.rehearsal === '1')
function keptQuery() {
  const query = { ...route.query }
  delete query.question
  delete query.rehearsal
  return query
}

function select(event) {
  const value = event.target.value
  // 머물기면 고르기 값을 지금 분석으로 되돌린다 (:value가 바뀌지 않아 DOM이 다시 그려지지 않는다)
  if (coverLetterDirty.value) event.target.value = String(selectedId.value)
  guarded(() => router.replace({ query: { ...keptQuery(), analysisId: value } }))
}

// UX-7 AC25: 추천 순서(소개 → 질문 → 자소서)대로 번호를 붙여 둔다. 기본 탭(주소 없음)은 예전대로 면접 질문
const HEAD_LINK =
  'inline-flex min-h-11 items-center rounded-full px-1.5 font-semibold text-text no-underline sm:px-3 transition-colors hover:bg-text/5 focus-visible:outline-2 focus-visible:outline-primary'

const TABS = [
  { value: 'pitch', label: '① 소개·기술 선택' },
  { value: 'interview', label: '② 면접 질문' },
  { value: 'cover-letter', label: '③ 자소서' },
]
const QUERY_TABS = ['pitch', 'cover-letter']

const tab = computed({
  get: () => (QUERY_TABS.includes(route.query.tab) ? route.query.tab : 'interview'),
  set: (value) => {
    if (value === tab.value) return
    guarded(() => {
      const query = keptQuery()
      if (QUERY_TABS.includes(value)) query.tab = value
      else delete query.tab
      router.replace({ query })
    })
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

// ── AC66 처음 열 때 질문 자동 만들기 (화면에 한 번) ──
let autoCreateTried = false
const autoCreating = ref(false)
const autoCreateError = ref('')
// 자동 만들기가 끝나면 탭을 다시 띄워 새 상태를 읽게 한다
const interviewTabRun = ref(0)

async function autoCreate(id) {
  autoCreating.value = true
  autoCreateError.value = ''
  try {
    await requestInterview(id)
    if (id === selectedId.value) interviewTabRun.value += 1
  } catch (error) {
    autoCreateError.value = errorMessage(error)
  } finally {
    autoCreating.value = false
  }
}

// 같은 수준의 이전 버전 분석이 있으면 자동으로 만들지 않는다. 그때는 "이전 버전 질문 보기" 안내(I-2 AC17)와
// 만들기 버튼 중에서 사용자가 고른다 (한도를 쓰지 않고 이전 질문으로 충분할 수 있다)
function hasOlderSameLevel(id) {
  const list = candidates.value
  const current = list.find((a) => a.id === id)
  if (!current || current.versionNumber == null) return false
  return list.some(
    (a) =>
      a.id !== id &&
      a.level === current.level &&
      a.versionNumber != null &&
      a.versionNumber < current.versionNumber,
  )
}

function onInterviewStatus(status) {
  interviewStatus.value = status
  if (status !== 'NONE' || autoCreateTried || selectedId.value == null) return
  if (hasOlderSameLevel(selectedId.value)) return
  autoCreateTried = true
  autoCreate(selectedId.value)
}

// ── UX-7 AC87 면접 D-day·공고 키워드 (화면에 한 번) ──
const career = ref(null)
async function loadCareer() {
  try {
    career.value = (await fetchCareerReadiness()) ?? null
  } catch {
    // 표시만 빠진다
  }
}
loadCareer()
const postingKeywords = computed(() => career.value?.posting?.keywords ?? [])
const interviewDday = computed(() => {
  const date = career.value?.interviewDate
  const today = todayInSeoul()
  return date && date >= today ? dDayLabel(today, date) : null
})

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
  <section class="flex flex-col gap-4 py-5">
    <BackLink v-if="!project" :to="{ name: 'interview-home' }" class="self-start" data-action="back"
      >면접 준비</BackLink
    >

    <p
      v-if="notFound"
      class="rounded-md bg-surface p-7 text-center text-text-muted"
      data-message="not-found"
    >
      프로젝트를 찾을 수 없어요.
    </p>

    <AsyncState v-else :loading="loading" :error="loadError" @retry="load(projectId)">
      <template v-if="project">
        <header class="flex flex-col gap-1">
          <div class="flex flex-wrap items-center justify-between gap-x-1 gap-y-1">
            <BackLink :to="{ name: 'interview-home' }" data-action="back">면접 준비</BackLink>
            <div class="flex flex-wrap items-center text-sm">
              <template v-if="candidates.length">
                <label for="interview-analysis" class="me-2 font-semibold max-sm:sr-only"
                  >기준 분석</label
                >
                <select
                  id="interview-analysis"
                  class="min-h-11 max-w-40 sm:me-1 rounded-full border-0 bg-field px-4 font-semibold text-text focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
                  :value="selectedId"
                  data-select="analysis"
                  @change="select"
                >
                  <option v-for="analysis in candidates" :key="analysis.id" :value="analysis.id">
                    {{ optionLabel(analysis) }}
                  </option>
                </select>
                <RouterLink :to="roomLink(selectedId)" :class="HEAD_LINK" data-action="analysis"
                  >분석 상세 보기</RouterLink
                >
              </template>
              <RouterLink
                :to="{ name: 'project-detail', params: { id: project.id } }"
                :class="HEAD_LINK"
                data-action="project"
                >프로젝트 보기</RouterLink
              >
            </div>
          </div>
          <div class="flex flex-wrap items-baseline gap-x-5 gap-y-1">
            <h1 class="min-w-0 text-xl leading-tight wrap-anywhere">
              {{ project.name }} 면접 준비
            </h1>
            <!-- 좁은 화면은 번호가 붙은 탭이 순서를 말해 준다 -->
            <p
              v-if="candidates.length"
              class="m-0 text-sm text-text-muted max-sm:hidden"
              data-role="interview-steps"
            >
              이 순서로 준비해 보세요: ① 1분 소개를 내 말로 → ② 면접 질문에 답하기 → ③ 자소서 문장
              확인
            </p>
          </div>
          <p
            v-if="interviewDday || postingKeywords.length"
            class="m-0 flex flex-wrap gap-x-3 text-sm"
            data-role="career-interview"
          >
            <strong v-if="interviewDday" class="font-num" data-field="interview-dday"
              >면접 {{ interviewDday }}</strong
            >
            <span
              v-if="postingKeywords.length"
              class="text-text-muted"
              data-field="posting-keywords"
              >공고 키워드 {{ postingKeywords.length }}개 · 이 키워드가 들어간 질문에 표시가
              붙어요</span
            >
          </p>
        </header>

        <div
          v-if="candidates.length === 0"
          class="flex flex-col items-start gap-5 rounded-md bg-surface p-7"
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
          <BaseTabs v-model="tab" :items="TABS" label="면접 준비">
            <template #interview>
              <div class="flex flex-col gap-4">
                <InterviewUpdateNotice
                  :project="project"
                  :selected-id="selectedId"
                  :selected-status="interviewStatus"
                />
                <p
                  v-if="autoCreating"
                  role="status"
                  class="m-0 text-sm text-text-muted"
                  data-message="auto-create"
                >
                  아직 질문이 없어서 지금 만들고 있어요…
                </p>
                <p
                  v-else-if="autoCreateError"
                  role="alert"
                  class="m-0 text-sm text-danger"
                  data-error="auto-create"
                >
                  {{ autoCreateError }}
                </p>
                <!-- 자동 만들기 요청 중에는 탭(만들기 버튼)을 숨겨 두 번 요청하지 않게 한다 -->
                <InterviewTab
                  v-show="!autoCreating"
                  :key="`${selectedId}-${interviewTabRun}`"
                  :analysis-id="selectedId"
                  :posting-keywords="postingKeywords"
                  :start-question-id="startQuestionId"
                  :start-rehearsal="startRehearsal"
                  @status="onInterviewStatus"
                />
              </div>
            </template>
            <template #pitch>
              <PitchTab :key="selectedId" :analysis-id="selectedId" @status="onPitchStatus" />
            </template>
            <template #cover-letter>
              <CoverLetterTab
                :key="selectedId"
                :analysis-id="selectedId"
                @dirty="coverLetterDirty = $event"
              />
            </template>
          </BaseTabs>
          <!-- UX-7 AC25: 내보내기는 준비가 끝난 뒤 하는 일이라 화면 아래에 둔다 (소개 자료가 없으면 꺼져 있다) -->
          <div
            class="flex flex-wrap items-center gap-3 border-t border-border pt-5"
            data-role="export-bottom"
          >
            <PortfolioExportButton
              :key="selectedId"
              :analysis-id="selectedId"
              :ready="pitchStatus === 'DONE'"
              :source-type="project.sourceType"
              :source-url="project.sourceUrl"
              :is-public="selectedIsPublic"
              class="self-start"
            />
          </div>
          <ConfirmDialog
            v-model:open="switchOpen"
            v-bind="SWITCH_DIALOG"
            @confirm="confirmSwitch"
          />
        </template>
      </template>
    </AsyncState>
  </section>
</template>
