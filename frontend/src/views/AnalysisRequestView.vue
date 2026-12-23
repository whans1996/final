<script setup>
// SC-05 분석 요청 (F-05a AC14, F-05b AC13). ZIP 또는 공개 저장소 주소와 외부 AI 전송 동의(O-1c: OpenAI, 장애 때 GMS)를 받아 접수하고,
// 202면 진행 상태 화면으로 간다.
// ?projectId=가 있으면 그 프로젝트의 새 버전으로 분석한다: 프로젝트를 불러와 입력 방식(저장소 프로젝트는 주소까지)을
// 고정하고 projectId를 함께 보낸다 (P-1a AC15).
// 제출 버튼 근처에 오늘 남은 분석 횟수를 보이고, 다 썼으면 제출을 막는다. 202·429 뒤에는 사용량을 다시 불러온다 (F-28a AC11).
// 버튼이 비활성이면 아래에 빠진 것만 목록으로 보이고(버튼이 aria-describedby로 가리킴), ZIP을 올리는 동안 버튼 글자에
// 진행률을 쓴다. "분석할 수 있는 코드"는 공통 supportedStacks.js 값을 한 줄 펼침으로 보인다 (WP-4 AC10·AC13).
// 저장소 주소 방식은 "고급: 브랜치·하위 폴더" 펼침에서 범위를 받고 형식을 먼저 검사한다. 프로젝트로 들어왔으면 그 조합을 고정한다 (AC24).
// 제출 근처에 "보통 약 n분 걸려요"(AC21), ZIP 방식이면 팀 프로젝트에 연결되지 않는다는 안내(AC26),
// 프로젝트의 최신 커밋을 이미 같은 수준으로 분석했으면 요청 전에 같은 커밋 안내(AC20)를 보인다.
// NU-1e AC-E6: 입력 방식·설명 수준은 고르는 카드형 라디오(고른 카드는 주황 테두리)다.
// UX-18 (시안 new·new2): 읽는 폭(45rem) 한 줄. 캐릭터 → 코드(주소·ZIP) → 설명 수준(언덕) → 옅은 판에서 확인·동의·요청. 안내와 지원 코드는 아래 펼침.
// 주소 모양이 맞거나 ZIP을 고르면 캐릭터가 반긴다(right).
// NU-3 AC23: 팀이 없는 회원에게는 ZIP의 팀 연결 안내를 보이지 않는다 (불러오는 동안은 숨기고, 못 불러오면 보인다).
// NU-3 AC25: 확인 목록은 코드 위치 · 설명 수준 · 동의 순서이고 모두 ■이면 "요청할 수 있어요". 좁은 화면에서는 목록이
// 요청 버튼 바로 위에 오도록 폼이 격자 전체를 감싸고 칸 순서를 입력 → 확인 → 버튼 → 지원 코드로 둔다.
import {
  ArrowRight,
  FileCode2,
  FileUp,
  FolderGit2,
  LockKeyhole,
  MessageSquareText,
} from 'lucide-vue-next'
import StateIcon from '@/components/common/StateIcon.vue'
import { computed, nextTick, onBeforeUnmount, ref, useId, useTemplateRef, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAiUsageStore } from '@/stores/aiUsage'
import { createAnalysis, fetchAnalysisEstimate } from '@/api/analyses'
import { fetchLatestCommit, fetchProject } from '@/api/projects'
import { fetchMyTeams } from '@/api/teams'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { LEVELS } from '@/utils/authValidation'
import { isRepositoryUrl } from '@/utils/repositoryUrl'
import { branchError, normalizeSubdir, subdirError } from '@/utils/sourceScope'
import {
  MAX_ZIP_MB,
  PRIVATE_REPO_NOTE,
  REPO_HOSTS,
  STRUCTURE_STACKS,
  SUMMARY_ONLY,
  UNREAD_NOTE,
} from '@/utils/supportedStacks'
import { SWITCH_CLASS } from '@/utils/switchClass'
import WayBuddy from '@/components/way/WayBuddy.vue'
import WaySign from '@/components/way/WaySign.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import MoreText from '@/components/common/MoreText.vue'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'

// UX-8 AC45 안내 핵심 3개. 면접 질문은 분석 뒤 면접 준비에서 따로 만든다(POST /api/analyses/{id}/interview),
// 코드는 분석·퀴즈·면접·자소서 생성 때 외부 AI로 가므로 "동의한 뒤에만"이라고 쓴다 (reviewer)
const REQUEST_POINTS = [
  '분석이 끝나면 해설·개념 카드·퀴즈가 만들어지고, 면접 질문은 면접 준비에서 만들어요',
  '보통 몇 분 걸리고, 끝나면 내 길에서 이어 가요',
  '코드는 아래에서 동의한 뒤에만 외부 AI로 보내요',
]
// 서버 multipart 한도와 같다 (backend application.yml max-file-size)
const MAX_FILE_BYTES = 10 * 1024 * 1024
const FILE_TOO_LARGE = '10MB 이하의 ZIP 파일만 올릴 수 있어요.'

const auth = useAuthStore()
const aiUsage = useAiUsageStore()
const route = useRoute()
const router = useRouter()

const SOURCES = [
  { value: 'ZIP', label: 'ZIP 업로드', hint: `${MAX_ZIP_MB}MB까지`, icon: FileUp },
  { value: 'URL', label: '저장소 주소', hint: '공개 GitHub·GitLab', icon: FolderGit2 },
]

const source = ref('ZIP')
const file = ref(null)
const sourceUrl = ref('')
const level = ref(auth.level)
const consent = ref(false)
// AX-1 AC1: 모든 파일 해설 (기본 켬). 끄면 선별 파일만 해설한다
const fullAnalysis = ref(true)
const submitting = ref(false)
const formError = ref('')
const fieldErrors = ref({})
// 분석 범위 (WP-4 AC24). 빈 값 = 기본 브랜치·저장소 전체
const branch = ref('')
const subdir = ref('')
const advancedOpen = ref(false)
// WP-5 AC32 중점 (선택, 200자). 비우면 보내지 않는다
const FOCUS_MAX = 200
const focus = ref('')
const focusId = useId()
// 최근 분석 소요 시간 중앙값(초, AC21). 없거나 표본이 적으면 null
const typicalSeconds = ref(null)
// ?projectId= 프로젝트의 최신 커밋 비교 (AC20 사전 안내)
const latestCommit = ref(null)
// ZIP 업로드 진행률 (0~100). 주소 요청이거나 아직 진행 이벤트가 없으면 null
const uploadPercent = ref(null)
// 내 팀 조회 상태 (NU-3 AC23): 'loading' | 'none' | 'has' | 'error'.
// 불러오는 동안은 그리지 않아(팀 없는 회원에게 잠깐 보였다 사라지지 않게) 팀이 있거나 못 불러왔을 때만 안내한다
const teamState = ref('loading')

// ?projectId= 프로젝트 (P-1a AC15)
const project = ref(null)
const projectLoading = ref(false)
const projectError = ref('')
const projectNotFound = ref(false)

const hasProjectQuery = computed(() => route.query.projectId != null)
const locked = computed(() => project.value !== null)
const isUrl = computed(() => source.value === 'URL')
const URL_FORMAT_ERROR = '저장소 주소 형식이 아니에요 (예: https://github.com/owner/repo)'
const trimmedUrl = computed(() => sourceUrl.value.trim())
const fileTooLarge = computed(() => !!file.value && file.value.size > MAX_FILE_BYTES)
const fileError = computed(() => (fileTooLarge.value ? FILE_TOO_LARGE : fieldErrors.value.file))
const hasSource = computed(() =>
  isUrl.value ? !!trimmedUrl.value : !!file.value && !fileTooLarge.value,
)
// 프로젝트로 고정한 주소는 서버가 준 값이라 다시 검사하지 않는다. 최종 판정은 서버다
const urlFormatOk = computed(
  () => !isUrl.value || locked.value || isRepositoryUrl(trimmedUrl.value),
)
// 프로젝트로 고정한 조합은 서버 값이라 다시 검사하지 않는다
const branchFormatError = computed(() =>
  isUrl.value && !locked.value ? branchError(branch.value) : '',
)
const subdirFormatError = computed(() =>
  isUrl.value && !locked.value ? subdirError(subdir.value) : '',
)
const branchMessage = computed(() => branchFormatError.value || fieldErrors.value.branch)
const subdirMessage = computed(() => subdirFormatError.value || fieldErrors.value.subdir)
const scopeOk = computed(() => !branchFormatError.value && !subdirFormatError.value)
const levelLabel = computed(() => LEVELS.find((l) => l.value === level.value)?.label ?? '')
const showZipTeamNote = computed(() => teamState.value === 'has' || teamState.value === 'error')
const estimateLabel = computed(() =>
  typicalSeconds.value == null
    ? ''
    : `보통 약 ${Math.max(1, Math.round(typicalSeconds.value / 60))}분 걸려요`,
)
// 최신 커밋을 이미 분석했고 그 커밋의 마지막 DONE 분석이 지금 고른 수준이면 그 분석 id (AC20)
const sameCommitAnalysisId = computed(() => {
  const p = project.value
  const c = latestCommit.value
  if (!p || c?.status !== 'UP_TO_DATE' || !c.analyzedSha) return null
  const version = (p.versions ?? []).find((v) => v.commitSha === c.analyzedSha)
  if (!version) return null
  const last = (p.analyses ?? [])
    .filter((a) => a.versionId === version.id && a.status === 'DONE')
    .sort((a, b) => b.id - a.id)[0]
  return last && last.level === level.value ? last.id : null
})
// projectId로 들어왔으면 프로젝트를 불러온 뒤에만 보낼 수 있다 (못 찾으면 새 프로젝트로 몰래 보내지 않는다)
const canSubmit = computed(
  () =>
    hasSource.value &&
    urlFormatOk.value &&
    scopeOk.value &&
    !!levelLabel.value &&
    consent.value &&
    !submitting.value &&
    !aiUsage.isBlocked('ANALYSIS') &&
    (!hasProjectQuery.value || locked.value),
)

// 버튼이 비활성인 이유 (WP-4 AC13). 요청 중이면 목록 대신 버튼 글자로 알린다
// UC-5 N1: 코드 위치·동의 두 줄은 늘 □/■로 보여, 동의를 눌러도 버튼 아래 높이가 바뀌지 않는다.
// 그 밖의 막힘(형식·한도·프로젝트)은 생길 때만 □ 줄로 더한다
const checklist = computed(() => {
  const rows = []
  let sourceText = '코드 위치를 정했어요'
  if (!hasSource.value) {
    sourceText =
      fileTooLarge.value && !isUrl.value
        ? FILE_TOO_LARGE
        : 'ZIP 파일을 고르거나 저장소 주소를 입력하세요'
  } else if (!urlFormatOk.value) {
    sourceText = URL_FORMAT_ERROR
  }
  rows.push({ key: 'source', text: sourceText, done: hasSource.value && urlFormatOk.value })
  if (!scopeOk.value) {
    rows.push({ key: 'scope', text: '브랜치·폴더 형식을 확인해 주세요 (고급 칸)', done: false })
  }
  rows.push({
    key: 'level',
    text: levelLabel.value ? `설명 수준: ${levelLabel.value}` : '설명 수준을 골라 주세요',
    done: !!levelLabel.value,
  })
  rows.push({
    key: 'consent',
    text: consent.value ? '외부 AI 전송에 동의했어요' : '외부 AI 전송에 동의해 주세요',
    done: consent.value,
  })
  for (const text of blockers.value) rows.push({ key: text, text, done: false })
  return rows
})
const ready = computed(() => !submitting.value && checklist.value.every((row) => row.done))
const missing = computed(() =>
  submitting.value ? [] : checklist.value.filter((row) => !row.done).map((row) => row.text),
)
const blockers = computed(() => {
  const items = []
  if (aiUsage.isBlocked('ANALYSIS')) {
    items.push('오늘 분석 횟수를 모두 썼어요 (KST 자정에 다시 열려요)')
  }
  if (hasProjectQuery.value && !locked.value) {
    // 버튼이 프로젝트 때문에 꺼진 이유도 목록에 남긴다 (리뷰 반영)
    if (projectLoading.value) items.push('프로젝트를 불러오는 중이에요')
    else if (projectNotFound.value) items.push('프로젝트를 찾을 수 없어요')
    else if (projectError.value) items.push('프로젝트를 불러오지 못했어요 (위에서 다시 시도)')
  }
  return items
})
const submitDescribedBy = computed(() =>
  missing.value.length ? 'missing-list ai-remaining-analysis' : 'ai-remaining-analysis',
)
const submitLoadingLabel = computed(() =>
  uploadPercent.value == null ? '요청 중…' : `올리는 중 ${uploadPercent.value}%`,
)

// 방식을 바꾸면 다른 방식의 입력값과 그 필드 오류를 비운다 (ZIP 칸은 v-if로 다시 그려져 선택이 사라진다).
// 프로젝트로 고정할 때는 주소를 넣은 채로 방식을 바꾸므로 비우지 않는다
watch(source, () => {
  if (locked.value) return
  file.value = null
  sourceUrl.value = ''
  branch.value = ''
  subdir.value = ''
  fieldErrors.value = {
    ...fieldErrors.value,
    file: undefined,
    sourceUrl: undefined,
    branch: undefined,
    subdir: undefined,
  }
})

const projectRequest = useLatestRequest()

function unlock() {
  const wasLocked = locked.value
  project.value = null
  projectLoading.value = false
  projectError.value = ''
  projectNotFound.value = false
  latestCommit.value = null
  if (wasLocked) source.value = 'ZIP' // watch(source)가 입력값을 비운다
}

async function loadProject(raw) {
  const request = projectRequest.begin()
  const id = Number(raw)
  if (!Number.isInteger(id) || id <= 0) {
    projectNotFound.value = true
    return
  }
  projectLoading.value = true
  try {
    const result = await fetchProject(id, { signal: request.signal })
    if (!request.isCurrent()) return
    project.value = result
    source.value = result.sourceType === 'URL' ? 'URL' : 'ZIP'
    file.value = null
    sourceUrl.value = result.sourceType === 'URL' ? (result.sourceUrl ?? '') : ''
    branch.value = result.sourceRef ?? ''
    subdir.value = result.sourceSubdir ?? ''
    fieldErrors.value = {}
    if (result.sourceType === 'URL') loadLatestCommit(result.id, request)
  } catch (error) {
    if (!request.isCurrent()) return
    if (errorCode(error) === 'PROJECT_404') projectNotFound.value = true
    else projectError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) projectLoading.value = false
  }
}

// 사전 안내용이라 실패하면 안내만 빠진다 (AC20)
async function loadLatestCommit(id, request) {
  try {
    const result = await fetchLatestCommit(id, { signal: request.signal })
    if (request.isCurrent()) latestCommit.value = result ?? null
  } catch {
    // 안내 없이 둔다
  }
}

// 예상 시간은 참고용이라 실패하면 보이지 않는다 (AC21)
async function loadEstimate() {
  try {
    const result = await fetchAnalysisEstimate()
    typicalSeconds.value = result?.typicalSeconds ?? null
  } catch {
    typicalSeconds.value = null
  }
}
loadEstimate()

// 안내 하나를 위한 조회라 실패하면 안내를 그대로 둔다 (AC23)
async function loadTeams() {
  try {
    const teams = await fetchMyTeams()
    teamState.value = !Array.isArray(teams) ? 'error' : teams.length > 0 ? 'has' : 'none'
  } catch {
    teamState.value = 'error'
  }
}
loadTeams()

// 같은 화면에서 쿼리만 바뀌는 경우(프로젝트 → 메뉴의 "분석 요청")도 따라간다. 다른 화면으로 떠나는 중이면 건드리지 않는다
watch(
  () => route.query.projectId,
  (raw) => {
    if (route.name !== 'analysis-new') return
    projectRequest.invalidate()
    unlock()
    if (raw != null) loadProject(Array.isArray(raw) ? raw[0] : raw)
  },
  { immediate: true },
)

// ?sourceUrl= 주소 채우기 (T-1a AC16, 팀 프로젝트의 "내 수준으로 분석"). projectId가 있으면 그쪽이 먼저다.
// 요청은 사람이 동의하고 "분석 요청"을 눌러야 보낸다. 방식 전환 watch가 입력을 비운 뒤에 채운다
watch(
  () => route.query.sourceUrl,
  async (raw) => {
    if (route.name !== 'analysis-new' || route.query.projectId != null) return
    const url = Array.isArray(raw) ? raw[0] : raw
    if (typeof url !== 'string' || url.length > 500 || !url.startsWith('http')) return
    source.value = 'URL'
    await nextTick()
    sourceUrl.value = url
  },
  { immediate: true },
)

// ?advanced=1 (AU-1 AC18): 저장소 주소 방식으로 바꾸고 고급 설정(하위 폴더)을 펼친다. 크기 실패 화면의 버튼은 뺐다
// (아카이브 크기 초과에는 하위 폴더가 효과가 없어, Codex #549). 주소로 바로 여는 링크로만 쓴다
watch(
  () => route.query.advanced,
  async (raw) => {
    if (route.name !== 'analysis-new' || route.query.projectId != null || raw !== '1') return
    if (route.query.sourceUrl == null) {
      source.value = 'URL'
      await nextTick()
    }
    advancedOpen.value = true
  },
  { immediate: true },
)

function retryProject() {
  const raw = route.query.projectId
  projectError.value = ''
  loadProject(Array.isArray(raw) ? raw[0] : raw)
}

/** UX-5 고른 파일 크기 한 줄 (1MB 미만은 KB) */
function formatBytes(bytes) {
  if (!Number.isFinite(bytes)) return ''
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))}KB`
  return `${(bytes / 1024 / 1024).toFixed(1)}MB`
}

function onFileChange(event) {
  file.value = event.target.files?.[0] ?? null
  fieldErrors.value = { ...fieldErrors.value, file: undefined }
}

function onUrlInput() {
  fieldErrors.value = { ...fieldErrors.value, sourceUrl: undefined }
}

/** 칸을 떠날 때 형식이 틀렸으면 바로 아래에도 알린다 (휴대폰에서는 "요청 전에 확인"이 멀다) */
function onUrlBlur() {
  if (hasSource.value && !urlFormatOk.value) {
    fieldErrors.value = { ...fieldErrors.value, sourceUrl: URL_FORMAT_ERROR }
  }
}

function onScopeInput(name) {
  fieldErrors.value = { ...fieldErrors.value, [name]: undefined }
}

let left = false
onBeforeUnmount(() => {
  left = true
})

async function onSubmit() {
  if (!canSubmit.value) return
  formError.value = ''
  fieldErrors.value = {}
  submitting.value = true
  uploadPercent.value = null
  try {
    const payload = isUrl.value
      ? { sourceUrl: trimmedUrl.value, level: level.value, consent: true }
      : { file: file.value, level: level.value, consent: true }
    payload.fullAnalysis = fullAnalysis.value
    if (locked.value) payload.projectId = project.value.id
    if (isUrl.value) {
      const ref = branch.value.trim()
      const dir = normalizeSubdir(subdir.value)
      if (ref) payload.branch = ref
      if (dir) payload.subdir = dir
    }
    const focusText = focus.value.trim()
    if (focusText) payload.focus = focusText
    const options = isUrl.value
      ? {}
      : { onUploadProgress: (percent) => (uploadPercent.value = percent) }
    const { analysisId } = await createAnalysis(payload, options)
    aiUsage.refresh()
    // 올리는 동안 다른 화면으로 떠났으면 끌고 가지 않는다. 뒤로 가기에 빈 요청 폼이 남지 않게 바꿔 쓴다 (UX-17 AC39)
    if (left) return
    await router.replace({ name: 'analysis-overview', params: { id: analysisId } })
  } catch (error) {
    formError.value = errorMessage(error)
    fieldErrors.value = errorDetails(error)
    if (fieldErrors.value.branch || fieldErrors.value.subdir) advancedOpen.value = true
    if (['ANALYSIS_429', 'LLM_001'].includes(errorCode(error))) aiUsage.refresh()
  } finally {
    submitting.value = false
    uploadPercent.value = null
  }
}

const inputClass =
  'rounded-sm border-2 border-border-input bg-bg px-4.5 py-2 min-h-14 w-full font-normal text-text aria-[invalid=true]:border-danger read-only:bg-code-bg read-only:text-text-muted focus-visible:border-primary focus-visible:outline-2 focus-visible:outline-primary'
// 고르는 카드 (UX-18): 아래가 두꺼운 칸, 고르면 주황 테두리·연한 주황. 라디오는 카드 전체를 덮는 투명 칸이다 (누르기·키보드 그대로)
const choiceClass =
  'press relative flex min-h-19 cursor-pointer rounded-sm bg-surface-raised px-4 py-3 leading-snug [--edge:var(--vn-edge)] [--line:var(--vn-edge)] hover:bg-code-bg has-[:checked]:bg-way-soft has-[:checked]:[--edge:var(--vn-way)] has-[:checked]:[--line:var(--vn-way)] has-[:focus-visible]:outline-3 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-primary has-[:disabled]:cursor-not-allowed has-[:disabled]:opacity-50'
const choiceInputClass =
  'absolute inset-0 size-full cursor-pointer opacity-0 disabled:cursor-not-allowed'
/** 수준 카드의 언덕: 뒤로 갈수록 가파르다 (장식) */
const HILLS = LEVELS.map((_, n) => ({
  ground: `M4 56Q34 ${50 - n * 4} 92 ${50 - n * 13}V60H4z`,
  lane: `M12 53Q38 ${49 - n * 4} 88 ${48 - n * 12}`,
}))
// 코드 자리가 채워지면 캐릭터가 반긴다
const buddy = useTemplateRef('buddy')
const sourceOk = computed(() => hasSource.value && urlFormatOk.value)
watch(sourceOk, (ok) => {
  if (ok) buddy.value?.right()
})
/** 내 코드가 가는 길 (장식 그림, 글은 위 한 문장이 말한다) */
const TRANSFER_STEPS = [
  { icon: FileCode2, label: '내 코드' },
  { icon: LockKeyhole, label: '비밀값 가림' },
  { icon: MessageSquareText, label: 'OpenAI가 설명' },
]
</script>

<template>
  <section class="mx-auto flex w-full max-w-[45rem] flex-col gap-5 pt-6 pb-8 sm:gap-6 sm:pt-8">
    <div class="flex flex-col items-center gap-6 text-center">
      <h1 class="m-0 text-xl font-black sm:text-[2rem]">어떤 코드를 볼까요?</h1>
      <WayBuddy ref="buddy" :size="132" pose="tilt" :mood="sourceOk ? 'happy' : 'curious'" />
    </div>

    <div
      v-if="hasProjectQuery"
      class="rounded-md bg-surface px-5 py-4 text-sm"
      data-section="project"
    >
      <p v-if="projectLoading" class="text-text-muted" role="status">프로젝트를 불러오는 중…</p>
      <p v-else-if="projectNotFound" class="text-danger" role="alert">
        프로젝트를 찾을 수 없어요.
        <RouterLink :to="{ name: 'analysis-new' }" class="ms-1">새 프로젝트로 요청하기</RouterLink>
      </p>
      <div v-else-if="projectError" class="flex flex-wrap items-center gap-2" role="alert">
        <p class="text-danger">{{ projectError }}</p>
        <BaseButton variant="secondary" size="sm" data-action="retry-project" @click="retryProject">
          다시 시도
        </BaseButton>
        <RouterLink :to="{ name: 'analysis-new' }">새 프로젝트로 요청하기</RouterLink>
      </div>
      <p v-else-if="project">
        <RouterLink
          :to="{ name: 'project-detail', params: { id: project.id } }"
          class="font-semibold wrap-anywhere"
          >{{ project.name }}</RouterLink
        >
        프로젝트의 새 버전으로 분석해요.
        <span class="text-text-muted">
          {{
            project.sourceType !== 'URL'
              ? '같은 프로젝트의 새 ZIP 파일을 올려 주세요.'
              : project.sourceRef
                ? `${project.sourceRef} 브랜치의 최신 커밋을 받아요.`
                : '기본 브랜치의 최신 커밋을 받아요.'
          }}
          <template v-if="project.sourceSubdir">{{ project.sourceSubdir }} 폴더만 봐요.</template>
        </span>
      </p>
      <p
        v-if="sameCommitAnalysisId != null"
        class="mt-2 text-sm text-text-muted"
        data-message="same-commit"
      >
        이전 분석과 같은 커밋·같은 수준이에요. 바뀐 파일이 없어 지금 요청해도 이전 설명을 다시 써요.
        <RouterLink :to="{ name: 'analysis-overview', params: { id: sameCommitAnalysisId } }"
          >이전 분석 보기</RouterLink
        >
      </p>
    </div>

    <!-- 좁으면 고르기 → 요청 전에 확인(동의·빠진 것·버튼) → 안내 순서로 쌓인다 (NU-3 AC25) -->
    <form class="flex flex-col gap-7" novalidate @submit.prevent="onSubmit">
      <div class="flex min-w-0 flex-col gap-6" data-section="request-input">
        <p v-if="formError" class="m-0 font-semibold text-danger" role="alert">{{ formError }}</p>
        <!-- projectId 오류(저장소 주소가 다름·방식 불일치)는 고정된 입력 칸 대신 폼 위에 보인다 (P-1a AC5) -->
        <p v-if="fieldErrors.projectId" class="m-0 text-sm text-danger" data-error="projectId">
          {{ fieldErrors.projectId }}
        </p>

        <fieldset class="m-0 min-w-0 border-0 p-0">
          <legend class="sr-only">입력 방식</legend>
          <div class="grid grid-cols-2 gap-3">
            <label
              v-for="item in SOURCES"
              :key="item.value"
              :class="[choiceClass, 'items-center gap-3']"
            >
              <input
                v-model="source"
                type="radio"
                name="source"
                :value="item.value"
                :disabled="locked && source !== item.value"
                :class="choiceInputClass"
              />
              <component
                :is="item.icon"
                class="size-6.5 shrink-0 max-sm:hidden"
                aria-hidden="true"
              />
              <span class="flex min-w-0 flex-col">
                <b class="text-base font-bold">{{ item.label }}</b>
                <small class="text-xs text-text-muted">{{ item.hint }}</small>
              </span>
            </label>
          </div>
        </fieldset>

        <div v-if="isUrl" class="motion-drop flex flex-col gap-2">
          <label class="flex flex-col gap-2 font-semibold">
            <span>저장소 주소</span>
            <span class="relative block">
              <input
                v-model="sourceUrl"
                name="sourceUrl"
                type="url"
                inputmode="url"
                autocomplete="off"
                maxlength="500"
                placeholder="https://github.com/owner/repo"
                :class="[inputClass, 'min-h-16! pe-16! sm:text-[1.25rem]']"
                :readonly="locked"
                :aria-invalid="!!fieldErrors.sourceUrl"
                @input="onUrlInput"
                @blur="onUrlBlur"
              />
              <span class="pointer-events-none absolute inset-y-0 right-4 flex items-center">
                <WaySign :known="sourceOk" :size="34" />
              </span>
            </span>
            <small
              v-if="fieldErrors.sourceUrl"
              class="text-sm font-semibold text-danger"
              data-error="sourceUrl"
            >
              {{ fieldErrors.sourceUrl }}
            </small>
            <small class="text-sm font-normal text-text-muted">
              공개 GitHub·GitLab(gitlab.com) 저장소의 기본 브랜치를 분석해요 (다른 브랜치·폴더는
              아래 고급 칸). 저장소 주소만 입력하세요.
            </small>
            <small class="text-sm font-normal text-text-muted">
              저장소 아카이브 200MB 이하 · 큰 저장소는 중요한 파일 30개를 골라 설명해요
            </small>
          </label>
          <BaseDisclosure
            v-model:open="advancedOpen"
            label="고급: 브랜치·하위 폴더"
            data-section="advanced-scope"
          >
            <div class="grid gap-3 sm:grid-cols-2">
              <label class="flex flex-col gap-1 font-semibold">
                <span>브랜치</span>
                <input
                  v-model="branch"
                  name="branch"
                  type="text"
                  autocomplete="off"
                  maxlength="100"
                  placeholder="비우면 기본 브랜치"
                  :class="inputClass"
                  :readonly="locked"
                  :aria-invalid="!!branchMessage"
                  @input="onScopeInput('branch')"
                />
                <small
                  v-if="branchMessage"
                  class="text-sm font-normal text-danger"
                  data-error="branch"
                >
                  {{ branchMessage }}
                </small>
              </label>
              <label class="flex flex-col gap-1 font-semibold">
                <span>하위 폴더</span>
                <input
                  v-model="subdir"
                  name="subdir"
                  type="text"
                  autocomplete="off"
                  maxlength="200"
                  placeholder="비우면 저장소 전체 (예: backend)"
                  :class="inputClass"
                  :readonly="locked"
                  :aria-invalid="!!subdirMessage"
                  @input="onScopeInput('subdir')"
                />
                <small
                  v-if="subdirMessage"
                  class="text-sm font-normal text-danger"
                  data-error="subdir"
                >
                  {{ subdirMessage }}
                </small>
              </label>
              <p class="m-0 text-sm font-normal text-text-muted sm:col-span-2">
                주소·브랜치·폴더 조합마다 프로젝트가 따로 생겨요. 팀 프로젝트에는 기본 브랜치·전체로
                분석한 것만 연결돼요.
              </p>
            </div>
          </BaseDisclosure>
        </div>

        <div v-if="!isUrl" class="flex flex-col gap-2">
          <!-- UX-5·UX-17: 점선 칸 어디를 눌러도(끌어다 놓아도) 파일을 고른다. 실제 입력(name=file)이 칸 전체를 투명하게 덮어
               누르기·키보드·시연 E2E(setInputFiles)가 그대로 된다 -->
          <label
            class="relative flex min-w-0 flex-wrap items-center gap-x-4 gap-y-2 rounded-sm border-2 border-dashed bg-bg px-5 py-5 transition-colors hover:bg-primary-soft has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary"
            :class="fileError ? 'border-danger' : file ? 'border-way' : 'border-border-input'"
          >
            <span class="sr-only">프로젝트 ZIP 파일</span>
            <span
              class="press inline-flex min-h-12 shrink-0 items-center rounded-sm bg-surface-raised px-5 font-bold [--edge:var(--vn-edge)] [--line:var(--vn-edge)]"
              data-role="file-button"
            >
              <!-- 보이는 글은 읽지 않는다: 입력의 이름은 "프로젝트 ZIP 파일", 고른 파일은 브라우저가 읽는다 -->
              <span aria-hidden="true">{{ file ? '다른 파일 고르기' : 'ZIP 파일 고르기' }}</span>
              <input
                name="file"
                type="file"
                accept=".zip,application/zip"
                class="absolute inset-0 size-full cursor-pointer opacity-0"
                :aria-invalid="!!fileError"
                @change="onFileChange"
              />
            </span>
            <span
              class="min-w-0 flex-1 basis-32 font-semibold"
              :class="file ? 'break-all text-text' : 'break-keep text-text-muted'"
              data-field="file-name"
              aria-hidden="true"
              >{{
                file ? `${file.name} · ${formatBytes(file.size)}` : '아직 고른 파일이 없어요'
              }}</span
            >
          </label>
          <small v-if="fileError" class="text-sm font-semibold text-danger" data-error="file">
            {{ fileError }}
          </small>
          <small v-else class="text-sm text-text-muted">
            ZIP {{ MAX_ZIP_MB }}MB 이하 · 큰 프로젝트는 중요한 파일 30개를 골라 설명해요
          </small>
          <small v-if="showZipTeamNote" class="text-sm text-text-muted" data-message="zip-team"
            >ZIP 분석은 팀 프로젝트에 연결되지 않아요. 팀과 함께 보려면 저장소 주소로
            분석하세요.</small
          >
        </div>

        <fieldset class="m-0 flex min-w-0 flex-col gap-2 border-0 p-0">
          <legend class="mb-3 text-lg font-black">얼마나 자세히 설명할까요?</legend>
          <div
            class="grid grid-cols-[repeat(auto-fit,minmax(min(180px,100%),1fr))] gap-3 break-keep"
            data-role="level-cards"
          >
            <label
              v-for="(item, i) in LEVELS"
              :key="item.value"
              :class="[
                choiceClass,
                'items-center gap-x-4 gap-y-1 sm:flex-col sm:px-3 sm:py-4 sm:text-center',
              ]"
            >
              <input
                v-model="level"
                type="radio"
                name="level"
                :value="item.value"
                :class="choiceInputClass"
              />
              <svg class="h-12 w-18 shrink-0" viewBox="0 0 96 64" aria-hidden="true">
                <path :d="HILLS[i].ground" class="fill-(--road)" />
                <path
                  :d="HILLS[i].lane"
                  fill="none"
                  class="stroke-(--road-line)"
                  stroke-width="4"
                  stroke-dasharray="9 8"
                />
              </svg>
              <span class="flex min-w-0 flex-col gap-0.5">
                <b class="text-base font-bold">{{ item.label }}</b>
                <small class="text-xs leading-snug text-text-muted">{{ item.description }}</small>
              </span>
            </label>
          </div>
          <small
            v-if="fieldErrors.level"
            class="text-sm font-semibold text-danger"
            data-error="level"
          >
            {{ fieldErrors.level }}
          </small>
        </fieldset>

        <div class="flex flex-col gap-5">
          <!-- WP-5 AC32: 무엇을 중점으로 볼지 (선택, 200자) -->
          <label class="flex min-w-0 flex-col gap-2 font-semibold">
            <span>중점 (선택)</span>
            <input
              v-model="focus"
              name="focus"
              type="text"
              autocomplete="off"
              :maxlength="FOCUS_MAX"
              placeholder="예: 로그인과 권한 처리 위주로"
              :class="inputClass"
              :aria-invalid="!!fieldErrors.focus"
              :aria-describedby="`${focusId}-count`"
              @input="onScopeInput('focus')"
            />
            <small
              :id="`${focusId}-count`"
              class="text-sm font-normal text-text-muted"
              data-role="focus-count"
            >
              {{ focus.length }}/{{ FOCUS_MAX }}자 · 적으면 이 부분을 먼저 골라 설명해요
            </small>
            <small
              v-if="fieldErrors.focus"
              class="text-sm font-semibold text-danger"
              data-error="focus"
            >
              {{ fieldErrors.focus }}
            </small>
          </label>

          <!-- AU-1 AC61: "모든 파일 해설"은 동의 박스 밖 분석 옵션이다 -->
          <fieldset class="m-0 min-w-0 border-0 p-0 text-sm" data-role="analysis-options">
            <legend class="mb-1 text-base font-semibold">분석 옵션</legend>
            <label class="flex min-h-13 cursor-pointer items-center gap-3 text-base">
              <input
                v-model="fullAnalysis"
                type="checkbox"
                role="switch"
                name="fullAnalysis"
                :class="SWITCH_CLASS"
                :aria-checked="fullAnalysis"
                aria-describedby="full-analysis-hint"
              />
              <span class="font-semibold">모든 파일 해설</span>
            </label>
            <p id="full-analysis-hint" class="m-0 text-text-muted">
              {{
                fullAnalysis
                  ? '나머지 코드 파일에도 짧은 해설과 폴더별 요약을 붙여요. 분석이 끝난 뒤 이어서 채워요.'
                  : '분석 때는 자세히 설명할 파일만 보내요. 나중에 결과 화면에서 켤 수 있어요.'
              }}
            </p>
          </fieldset>
        </div>
      </div>

      <aside
        class="flex min-w-0 flex-col gap-4 rounded-md bg-surface-2 p-5 sm:p-7"
        aria-labelledby="request-check-heading"
      >
        <h2 id="request-check-heading" class="m-0 text-lg font-black">요청 전에 확인</h2>
        <div class="flex flex-col gap-1" data-role="consent-box">
          <!-- AU-1 AC61: 동의 박스 제목은 한 문장 (AX-1 AC1 도식을 문장으로). 긴 안내는 "자세히" 안으로 -->
          <p class="m-0 font-semibold" data-role="transfer-flow">
            내 코드는 비밀값을 가린 뒤 OpenAI로 보내 설명을 만들어요
          </p>
          <div
            class="my-3 flex items-start justify-between gap-1 text-center text-sm font-bold sm:justify-around"
            aria-hidden="true"
          >
            <template v-for="(step, i) in TRANSFER_STEPS" :key="step.label">
              <ArrowRight v-if="i" class="mt-1.5 size-5 shrink-0" />
              <span class="flex flex-col items-center gap-1.5">
                <component :is="step.icon" class="size-8" stroke-width="1.8" />{{ step.label }}
              </span>
            </template>
          </div>
          <details class="text-sm" data-role="transfer-detail">
            <summary
              class="inline-flex min-h-11 cursor-pointer items-center font-semibold underline underline-offset-4"
            >
              자세히
            </summary>
            <!-- WP-3 AC10: 사용자에게는 내부 이름(SSAFY GMS) 대신 "교육용 AI 게이트웨이"로 쓴다.
               O-1c AC9: 기본은 OpenAI 직접 호출, 게이트웨이는 장애 때 폴백.
               #544: 전송 범위는 BE 코드가 정본이다. 선정 파일은 SecretRedactor 가림만,
               모든 파일 해설의 값 제거는 ConfigValueStripper.isConfig 형식만, 미리 임베딩은 FullEmbedder(설정 파일 제외),
               주인 묻기는 선정 밖 파일도 후보(CodeQuestionService), 읽지 않는 파일은 ZipArchiveReader.isIgnored -->
            <div data-role="transfer-notice" class="flex flex-col gap-2">
              <ul class="flex list-disc flex-col gap-1.5 pl-5">
                <li>
                  분석을 위해 선정한 주요 파일이 외부 AI 모델(OpenAI)로 전송돼요.
                  application.yml·build.gradle·package.json 같은 설정 파일도 포함될 수 있어요.
                  키처럼 보이는 문자열이나 password·secret 같은 이름의 값처럼 비밀로 보이는 값만
                  가린 원문이 가요.
                </li>
                <li>
                  모든 파일 해설을 켜면 나머지 코드 파일도 짧은 해설·폴더별 요약·보강 퀴즈를
                  만들려고 보내요. 이때 yml·yaml·properties·application*.json 파일과
                  vite.config.js처럼 이름에 .config.가 든 파일은 값을 모두 지우고 키 이름만 보내요.
                  그 밖의 파일(package.json·build.gradle 등)은 비밀로 보이는 값만 가려요. 분석이
                  끝나면 묻기 탭 검색을 위해 설정 파일을 뺀 코드 조각과 파일 요약을 Google Gemini
                  임베딩으로 미리 보내요.
                </li>
                <li>
                  묻기 탭에서 질문하면 질문과 관련 코드 조각을 찾으려고 Google Gemini 임베딩으로
                  보내고, 묻기 탭 답변을 만들려고 찾은 조각을 OpenAI로 보내요. 내 분석에서는
                  선정하지 않은 파일의 조각도 쓰일 수 있어요. 파일 목록의 "AI 설명 받기"는 고른
                  파일을 OpenAI로 보내요.
                </li>
                <li><code>.env</code>·키 파일(.pem 등)·숨은 폴더는 아예 읽지 않아요.</li>
                <li>
                  장애 때는 교육용 AI 게이트웨이를 거쳐 같은 모델로 보낼 수 있어요. 둘 다 쓸 수 없을
                  때 서버에 로컬 AI가 있으면 그것으로 간이 분석하며, 이때는 외부로 전송되지 않아요.
                </li>
              </ul>
              <p>
                비공개·민감한 코드는 올리지 마세요.
                <RouterLink :to="{ name: 'terms' }" target="_blank" data-role="terms-link"
                  >이용 안내·개인정보 처리 방침</RouterLink
                >
              </p>
            </div>
          </details>
          <label class="flex min-h-11 cursor-pointer items-center gap-3 font-semibold">
            <input
              v-model="consent"
              type="checkbox"
              name="consent"
              class="size-6 shrink-0 cursor-pointer accent-primary"
            />
            <span>위 내용을 확인했고 코드 전송에 동의합니다.</span>
          </label>
          <small
            v-if="fieldErrors.consent"
            class="text-sm font-semibold text-danger"
            data-error="consent"
          >
            {{ fieldErrors.consent }}
          </small>
        </div>

        <div class="flex flex-col gap-3">
          <ul
            id="missing-list"
            class="m-0 flex list-none flex-col gap-1 p-0"
            data-section="missing"
          >
            <li
              v-for="row in checklist"
              :key="row.key"
              class="flex items-start gap-2.5"
              :class="row.done ? 'text-text-muted' : 'font-semibold'"
              :data-row="row.key"
              :data-done="row.done ? 'true' : 'false'"
            >
              <StateIcon :state="row.done ? 'done' : 'todo'" />
              <span
                ><span class="sr-only">{{ row.done ? '됨: ' : '남음: ' }}</span
                >{{ row.text }}</span
              >
            </li>
          </ul>
          <p v-if="ready" class="m-0 text-sm font-semibold text-success" data-message="ready">
            요청할 수 있어요
          </p>
          <BaseButton
            type="submit"
            class="min-h-16! w-full text-lg!"
            :disabled="!canSubmit"
            :loading="submitting"
            :loading-label="submitLoadingLabel"
            :aria-describedby="submitDescribedBy"
          >
            분석 요청<ArrowRight class="size-5.5" stroke-width="3" aria-hidden="true" />
          </BaseButton>
          <div class="flex flex-wrap gap-x-3 gap-y-1">
            <AiRemainingNote id="ai-remaining-analysis" kind="ANALYSIS" fresh />
            <p v-if="estimateLabel" class="m-0 text-xs text-text-muted" data-message="estimate">
              {{ estimateLabel }}
            </p>
          </div>
        </div>
      </aside>

      <section class="flex min-w-0 flex-col gap-1">
        <details data-section="request-points">
          <summary
            class="inline-flex min-h-11 cursor-pointer list-none items-center gap-1.5 text-sm font-semibold hover:underline [&::-webkit-details-marker]:hidden"
          >
            <span aria-hidden="true" class="font-mono">▸</span>분석하면 무엇을 볼 수 있나요
          </summary>
          <!-- UX-8 AC45: 한 줄 + 점 3개 -->
          <MoreText
            lead="AI로 만든 프로젝트를 ZIP으로 올리거나 공개 저장소 주소를 입력하면 주요 파일을 골라 내 수준에 맞게 설명해 드려요."
            :points="REQUEST_POINTS"
          />
        </details>
        <BaseDisclosure label="분석할 수 있는 코드" data-section="supported-stacks">
          <div class="flex flex-col gap-2 text-sm">
            <p class="m-0">구조와 실행 흐름까지 봐요</p>
            <ul class="m-0 flex flex-col gap-1 ps-5">
              <li v-for="stack in STRUCTURE_STACKS" :key="stack.name">
                {{ stack.name }} <span class="text-text-muted">{{ stack.files.join(' ') }}</span>
              </li>
            </ul>
            <p class="m-0">
              설명·요약만 해요 <span class="text-text-muted">{{ SUMMARY_ONLY.join(' ') }}</span>
            </p>
            <p class="m-0 text-text-muted">{{ UNREAD_NOTE }}</p>
            <p class="m-0 text-text-muted">
              ZIP {{ MAX_ZIP_MB }}MB 이하 · 주소는 {{ REPO_HOSTS.join('·') }} 공개 저장소.
              {{ PRIVATE_REPO_NOTE }}
            </p>
          </div>
        </BaseDisclosure>
      </section>
    </form>
  </section>
</template>
