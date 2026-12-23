<script setup>
// SC-07 "면접 준비" 탭 (I-1a AC12~AC14). 주인 + DONE 분석에서만 보인다 (부모가 정한다).
// NONE이면 안내 + 만들기, PENDING이면 3초마다 다시 조회해 끝나면 멈춘다 (탭을 떠나면 unmount로 멈춤).
// 120회(6분) 넘게 PENDING이면 멈추고 "상태 다시 확인"을 보인다. 조회는 useLatestRequest로 늦은 응답을 버린다.
// 질문마다 내 답·피드백(I-1b)이 붙는다. 답이 있으면 다시 만들기 전에 "지난 묶음으로 보관된다"를 먼저 보이고(AC14, 이슈 460),
// 다시 만드는 중에는 이전 묶음을 읽기 전용으로 보이고, FAILED로 남은 이전 묶음에는 답할 수 있다(이슈 473). 보관한 지난 묶음은 접힌 "지난 질문 묶음"에서 연다.
// 피드백을 만드는 중인 답이 있으면 다시 만들기를 막는다. 프로젝트 면접 화면(SC-31)도 이 탭을 그대로 쓴다.
// 상태가 바뀌면 부모에 알린다 (SC-31 면접 질문 갱신 안내, I-2 AC17).
// 탭을 열 때 남은 피드백 횟수를 한 번 다시 불러온다: 탭을 떠난 사이 실패한 피드백은 세지 않아 횟수가 돌아왔을 수 있다.
// 질문 카드(InterviewAnswerBox)들은 load()로 이 값을 함께 쓴다 (F-28a AC12, Codex P2).
// NU-3 AC27(#532): 번호는 범주와 상관없이 Q1부터 잇고, 첫 질문만 펼치고 나머지는 한 줄(번호·분류·첫 줄·답 상태)이며
// 여럿 펼칠 수 있다. "다시 만들기"는 목록 아래에 둔다.
// NU-3 AC32: 질문이 2개 이상이면 "리허설 시작"으로 목록 대신 리허설(RehearsalMode)을 보이고, 끝내면 목록을 다시 불러온다
// (리허설에서 보낸 답이 카드에 보이고, 한도 때문에 저장만 한 답은 카드의 초안으로 다시 읽힌다).
// AU-1 AC43: 질문은 한 번에 하나씩(진행 `2 / 8`, "다음 질문"·"이전") 보이고 "전체 질문 보기"로 범주별 목록을 연다.
// 카드는 모두 마운트해 두고 v-show로 지금 질문만 보인다 (답 수·피드백 대기 상태가 다시 만들기 확인에 그대로 쓰인다).
// AU-1 AC47: 만드는 동안 단계(코드 읽기 → 질문 고르기 → 꼬리 질문 만들기)와 예상 시간을 보인다 (지난 시간으로 단계를 고른다).
// UX-17: 한 문제 보기는 순서 → 큰 질문 → 답 칸·근거 코드 → 이전/다음 순서다. 면접 준비 첫 화면의 "답하기"·"리허설 시작"은
// startQuestionId·startRehearsal로 그 질문이나 리허설을 바로 연다 (처음 질문을 받은 때 한 번).
import { ArrowRight } from 'lucide-vue-next'
import StateIcon from '@/components/common/StateIcon.vue'
import { formatMonthDayTime } from '@/utils/dateFormat'
import { computed, nextTick, onBeforeMount, onMounted, reactive, ref, watch } from 'vue'
import { fetchInterview, fetchInterviewArchives, requestInterview } from '@/api/interviews'
import { fetchFlowUnits } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { PAUSED_NOTE } from '@/utils/aiUsageText'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useAiUsageStore } from '@/stores/aiUsage'
import { usePolling } from '@/composables/usePolling'
import { groupByCategory } from '@/utils/interviewFormat'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import { readInterviewDraft } from '@/components/interview/interviewDraft'
import InterviewQuestionCard from '@/components/interview/InterviewQuestionCard.vue'
import RehearsalMode from '@/components/interview/RehearsalMode.vue'
import WayBar from '@/components/way/WayBar.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'

const POLL_INTERVAL_MS = 3000
const MAX_PENDING_POLLS = 120

// AC47: 생성 단계 (보통 45초. 지난 초가 at을 넘으면 그 단계)
const PENDING_STEPS = [
  { key: 'read', label: '코드 읽기', at: 0 },
  { key: 'pick', label: '질문 고르기', at: 15 },
  { key: 'follow-ups', label: '꼬리 질문 만들기', at: 30 },
]
const PENDING_ESTIMATE_SECONDS = 45

const props = defineProps({
  analysisId: { type: Number, required: true },
  // UX-7 AC87: 채용 공고 키워드. 맞는 질문을 강조한다 (프로젝트 면접 화면이 준다)
  postingKeywords: { type: Array, default: () => [] },
  startQuestionId: { type: Number, default: null },
  startRehearsal: { type: Boolean, default: false },
})

const emit = defineEmits(['status'])

// UX-8 AC37: 흐름 단원 질문 칩 이름. 흐름 목록을 한 번 받고, 못 받으면 칩은 "흐름 보기"
const flowTitles = ref({})
const flowTitlesLatest = useLatestRequest()
async function loadFlowTitles(id) {
  const req = flowTitlesLatest.begin()
  flowTitles.value = {}
  try {
    const list = await fetchFlowUnits(id, { signal: req.signal })
    if (!req.isCurrent()) return
    flowTitles.value = Object.fromEntries(
      (list?.units ?? []).map((u) => [u.id, u.title?.trim() || `${u.method} ${u.path}`]),
    )
  } catch {
    // 이름 없이 칩만 보인다
  }
}
watch(() => props.analysisId, loadFlowTitles, { immediate: true })
const aiUsage = useAiUsageStore()
// NU-2 AC4: 남은 피드백 줄은 질문 목록 위에 한 번만 두고, 질문마다의 보내기·다시 시도 버튼이 이 id를 가리킨다
const feedbackNoteId = `ai-remaining-feedback-list-${props.analysisId}`

const interview = ref(null)
const loading = ref(true)
const loadError = ref('')
const requestError = ref('')
const submitting = ref(false)
const timedOut = ref(false)
let pendingPolls = 0
const pendingSeconds = ref(0)
const pendingStep = computed(() =>
  PENDING_STEPS.reduce((step, s, i) => (pendingSeconds.value >= s.at ? i : step), 0),
)

// 이슈 460: 보관한 지난 묶음 (펼칠 때 한 번 부른다. 다시 만들기가 끝나면 비우고, 펼쳐 둔 채면 바로 다시 부른다)
const archivesOpen = ref(false)
const archives = ref(null)
const archivesLoading = ref(false)
const archivesError = ref('')

async function loadArchives() {
  archivesLoading.value = true
  archivesError.value = ''
  try {
    archives.value = await fetchInterviewArchives(props.analysisId)
  } catch (error) {
    archivesError.value = errorMessage(error)
  } finally {
    archivesLoading.value = false
  }
}

watch(archivesOpen, (open) => {
  if (open && archives.value == null && !archivesLoading.value) loadArchives()
})

watch(
  () => interview.value?.status,
  (status, previous) => {
    if (status) emit('status', status)
    // 만들기·다시 만들기가 끝나면 사용량을 다시 부른다 (F-28a, Codex P2). 이슈 460부터 답은 지우지 않고 보관해
    // 피드백 횟수는 그대로지만, 질문 생성이 LLM 하루 예산을 써서 "AI 잠시 멈춤"(aiAvailable)이 바뀔 수 있다
    if (previous === 'PENDING' && status && status !== 'PENDING') {
      aiUsage.refresh()
      archives.value = null
      if (archivesOpen.value) loadArchives()
    }
  },
)

const archivedLabel = formatMonthDayTime

// 이슈 460: 다시 만드는 중·실패해도 남아 있는 이전 묶음
// FR-1f AC67: 묶음을 만든 적 없어도(NONE) 자소서 문장에서 만든 질문이 있으면 답할 수 있게 보인다
const previousShown = computed(
  () =>
    (interview.value?.status === 'PENDING' ||
      interview.value?.status === 'FAILED' ||
      interview.value?.status === 'NONE') &&
    (interview.value?.questions?.length ?? 0) > 0,
)

const groups = computed(() => groupByCategory(interview.value?.questions ?? []))
/** 묶음 없이(NONE) 먼저 생긴 질문이 어디서 왔는지: 흐름 단원이거나 자소서 문장이다 */
const earlyFrom = computed(() => {
  const list = interview.value?.questions ?? []
  const letter = list.some((q) => q.coverLetterId != null)
  const flow = list.some((q) => q.coverLetterId == null)
  return letter && flow ? '흐름과 자소서 문장에서' : letter ? '자소서 문장에서' : '흐름에서'
})
// 범주 순서로 이은 질문 (번호는 이 순서로 Q1부터, AC27)
const ordered = computed(() => groups.value.flatMap((g) => g.items))
const numberOf = computed(() => new Map(ordered.value.map((q, i) => [q.id, i + 1])))

// AC43: 한 문제씩 보기
const viewAll = ref(false)
const currentIndex = ref(0)
const currentId = computed(() => ordered.value[currentIndex.value]?.id ?? null)
watch(
  () => ordered.value.length,
  (length) => {
    if (currentIndex.value >= length) currentIndex.value = 0
  },
)
function shown(q) {
  return viewAll.value || q.id === currentId.value
}
function moveQuestion(step) {
  const target = currentIndex.value + step
  if (target < 0 || target >= ordered.value.length) return
  currentIndex.value = target
  // 다음 질문의 제목부터 읽게 한다 (답 칸 아래 버튼을 눌러 화면이 내려가 있을 수 있다)
  nextTick(() => {
    const title = document.getElementById(`interview-title-${currentId.value}`)
    title?.focus({ preventScroll: true })
    title?.scrollIntoView?.({ block: 'nearest' })
  })
}

/** 지난 묶음은 그 묶음 안에서 범주 순서로 잇는다 */
function orderedSet(questions) {
  return groupByCategory(questions ?? []).flatMap((g) => g.items)
}

// 리허설 (AC32)
const REHEARSAL_MIN = 2
const rehearsing = ref(false)
const canRehearse = computed(() => ordered.value.length >= REHEARSAL_MIN)

// 첫 화면에서 고른 질문·리허설로 바로 연다. 질문을 처음 받은 때 한 번만
const stopStart = watch(
  () => interview.value?.status === 'DONE' && ordered.value.length > 0,
  (ready) => {
    if (!ready) return
    const index = ordered.value.findIndex((q) => q.id === props.startQuestionId)
    if (index > 0) currentIndex.value = index
    // UX-18: 고른 질문으로 바로 왔으면 질문과 답 칸이 첫 화면에 함께 보이게 올린다
    if (index >= 0 && !props.startRehearsal) {
      nextTick(() => {
        const title = document.getElementById(`interview-title-${props.startQuestionId}`)
        title?.focus({ preventScroll: true })
        title?.scrollIntoView?.({ block: 'start' })
      })
    }
    if (props.startRehearsal && canRehearse.value) rehearsing.value = true
    stopStart()
  },
)

// 리허설에서 보낸 답을 먼저 목록에 넣는다. 다시 받기 전에 답 칸이 열리면 남긴 꼬리 초안이 원래 답을 못 찾아 맥락을 버린다
function endRehearsal(sent = []) {
  if (interview.value && sent.length) {
    interview.value = {
      ...interview.value,
      questions: interview.value.questions.map((q) => {
        const known = new Set((q.answers ?? []).map((a) => a.id))
        const added = sent.filter((a) => a.questionId === q.id && !known.has(a.id))
        if (!added.length) return q
        return { ...q, answers: [...added, ...(q.answers ?? [])].sort((a, b) => b.id - a.id) }
      }),
    }
  }
  rehearsing.value = false
  reload()
}

// 질문 id → { pending, count } (답 영역이 알려 준다)
const answerState = reactive({})
const confirmingRegenerate = ref(false)
const currentStates = computed(() =>
  (interview.value?.questions ?? []).map((q) => answerState[q.id]).filter(Boolean),
)
const answerTotal = computed(() => currentStates.value.reduce((sum, st) => sum + st.count, 0))
const feedbackPending = computed(() => currentStates.value.some((st) => st.pending))

function onAnswersChange(questionId, state) {
  answerState[questionId] = state
}

/** 확인창을 열 때 센 보내지 않은 답 수. 다시 만들면 질문 번호가 바뀌어 초안은 어디에도 보이지 않는다 */
const unsentCount = ref(0)

function regenerate() {
  if (!confirmingRegenerate.value) {
    unsentCount.value = (interview.value?.questions ?? []).filter((q) =>
      readInterviewDraft(q.id),
    ).length
    if (answerTotal.value > 0 || unsentCount.value > 0) {
      confirmingRegenerate.value = true
      return
    }
  }
  confirmingRegenerate.value = false
  create()
}
const latest = useLatestRequest()
const regenerateFailed = ref(false)

async function poll(isCurrent) {
  const request = latest.begin()
  try {
    const result = await fetchInterview(props.analysisId, { signal: request.signal })
    if (!request.isCurrent() || !isCurrent()) return false
    // 이슈 473: 다시 만드는 중(PENDING)을 지켜보다 실패로 DONE에 돌아온 때만 안내한다 (지난 실패 안내가 매번 남지 않게)
    regenerateFailed.value =
      interview.value?.status === 'PENDING' && result.status === 'DONE' && !!result.errorCode
    interview.value = result
    loadError.value = ''
    if (result.status !== 'PENDING') return false
    pendingPolls += 1
    pendingSeconds.value = (pendingPolls * POLL_INTERVAL_MS) / 1000
    if (pendingPolls >= MAX_PENDING_POLLS) {
      timedOut.value = true
      return false
    }
    return true
  } catch (error) {
    if (!request.isCurrent()) return false
    throw error // 몇 번까지 다시 볼지는 usePolling이 정한다 (강사 리뷰 14)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

const polling = usePolling(poll, {
  interval: POLL_INTERVAL_MS,
  // 보일 것이 아직 없으면 첫 실패부터 알리고(뒤에서는 계속 다시 본다), 있으면 멈췄을 때만 알린다
  onError: (error, { stopped }) => {
    if (stopped || !interview.value) loadError.value = errorMessage(error)
  },
})

function reload() {
  pendingPolls = 0
  pendingSeconds.value = 0
  timedOut.value = false
  requestError.value = ''
  polling.start()
}

async function create() {
  submitting.value = true
  requestError.value = ''
  try {
    const result = await requestInterview(props.analysisId)
    latest.invalidate()
    interview.value = result
    pendingPolls = 0
    pendingSeconds.value = 0
    timedOut.value = false
    // 방금 받은 응답이 최신이므로 다음 조회는 한 주기 뒤에 한다
    polling.start({ delay: POLL_INTERVAL_MS })
  } catch (error) {
    requestError.value = errorMessage(error)
    // 비상 스위치·하루 상한(WP-2b #383): 사용량을 다시 불러 다시 만들기를 끈다. 멈춤이 확인되면 다시 만들기 자리에
    // 같은 안내가 보이므로 서버 문구를 비운다 (사용량을 못 불러오면 서버 문구를 그대로 둔다)
    if (errorCode(error) === 'LLM_001') {
      await aiUsage.refresh()
      if (aiUsage.isPaused()) requestError.value = ''
    }
  } finally {
    submitting.value = false
  }
}

onBeforeMount(() => {
  aiUsage.refresh()
})

onMounted(reload)
</script>

<template>
  <div class="mx-auto flex w-full max-w-[45rem] min-w-0 flex-col gap-5" data-section="interview">
    <div
      v-if="requestError"
      class="flex flex-col items-start gap-3 rounded-md bg-danger-soft p-5"
      role="alert"
      data-error="request"
    >
      <p class="text-danger">{{ requestError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="reload">
        다시 시도
      </BaseButton>
    </div>

    <AsyncState
      :loading="loading && !interview"
      :error="interview ? '' : loadError"
      @retry="reload"
    >
      <template v-if="interview">
        <!-- 이미 받은 상태가 있는데 다시 조회(폴링)가 실패하면 폴링이 멈추므로 다시 시도를 준다 (AC14, Codex 리뷰) -->
        <div
          v-if="loadError"
          class="flex flex-col items-start gap-3 rounded-md bg-danger-soft p-5"
          role="alert"
          data-error="load"
        >
          <p class="text-danger">{{ loadError }}</p>
          <BaseButton variant="secondary" size="sm" data-action="retry-poll" @click="reload">
            다시 시도
          </BaseButton>
        </div>

        <div
          v-if="interview.status === 'NONE'"
          class="flex flex-col items-start gap-5"
          data-state="none"
        >
          <p class="text-text-muted">
            이 프로젝트 코드로 면접 예상 질문을 만들어요. 질문마다 근거 코드와 답의 핵심 포인트를
            함께 보여 드려요.
          </p>
          <BaseButton :loading="submitting" data-action="create" @click="create">
            질문 만들기
          </BaseButton>
        </div>

        <div
          v-else-if="interview.status === 'PENDING'"
          class="flex flex-col items-start gap-4"
          data-state="pending"
        >
          <WayBuddy :size="124" prop="scarf" pose="tilt" mood="think" />
          <p role="status" class="m-0 text-xl font-bold">면접 질문을 만드는 중이에요…</p>
          <ol class="flex list-none flex-wrap gap-x-6 gap-y-2 ps-0" data-role="pending-steps">
            <li
              v-for="(step, i) in PENDING_STEPS"
              :key="step.key"
              :data-step="step.key"
              :aria-current="i === pendingStep ? 'step' : undefined"
              :class="i === pendingStep ? 'font-semibold' : 'text-text-muted'"
            >
              <StateIcon
                :state="i < pendingStep ? 'done' : i === pendingStep ? 'partial' : 'todo'"
                class="me-1"
              />{{ step.label }}
            </li>
          </ol>
          <p class="text-sm text-text-muted" data-message="pending-estimate">
            보통 {{ PENDING_ESTIMATE_SECONDS }}초쯤 걸려요. 이 탭을 떠나도 계속 만들어요.
          </p>
          <template v-if="timedOut">
            <p class="text-warning" data-message="timeout">예상보다 오래 걸리고 있어요.</p>
            <BaseButton variant="secondary" size="sm" data-action="recheck" @click="reload">
              상태 다시 확인
            </BaseButton>
          </template>
        </div>

        <div
          v-else-if="interview.status === 'FAILED'"
          class="flex flex-col items-start gap-5"
          data-state="failed"
        >
          <p class="text-danger">{{ interview.errorMessage }}</p>
          <BaseButton
            :loading="submitting"
            :disabled="aiUsage.isPaused()"
            data-action="retry-failed"
            @click="create"
          >
            다시 만들기
          </BaseButton>
          <p v-if="aiUsage.isPaused()" class="text-text-muted" data-message="paused">
            {{ PAUSED_NOTE }}
          </p>
        </div>

        <template v-else-if="interview.status === 'DONE'">
          <!-- 이슈 473: 다시 만들기가 실패해 이전 묶음으로 돌아온 경우 (상태는 DONE, 실패는 errorCode로만 온다) -->
          <p
            v-if="regenerateFailed && interview.errorCode"
            class="rounded-md bg-warning-soft px-5 py-4"
            role="status"
            data-message="regenerate-failed"
          >
            {{ interview.errorMessage }} 지금 질문을 그대로 두었어요.{{
              interview.errorCode === 'LLM_502' ? '' : ' 다시 만들기 횟수는 돌려 드렸어요.'
            }}
          </p>
          <div
            v-if="interview.ownedPaths?.length"
            class="flex flex-wrap items-center gap-2 text-sm text-text-muted"
            data-owned-paths
          >
            <span>담당 폴더 기준으로 만든 질문이에요:</span>
            <span
              v-for="path in interview.ownedPaths"
              :key="path"
              class="inline max-w-full rounded-[10px] bg-code-bg px-3 py-1 font-mono text-sm text-text box-decoration-clone"
              data-owned-path
              ><FilePath :path="path"
            /></span>
          </div>
          <!-- 팀 프로젝트 분석일 때만 담당을 고르라는 안내 (WP-9 AC27, T4. 개인 프로젝트에는 담당이 없다) -->
          <p
            v-else-if="interview.teamProject"
            class="text-sm text-text-muted"
            data-message="no-ownership"
          >
            팀 프로젝트에서 담당 폴더를 고른 뒤 다시 만들면 '내가 안 만든 부분' 질문도 만들어요.
          </p>
          <div v-if="!viewAll && !rehearsing && ordered.length > 1" class="flex pt-3">
            <WayBar
              :value="currentIndex + 0.5"
              :max="ordered.length"
              label="면접 질문 진행"
              :value-text="`${ordered.length}개 가운데 ${currentIndex + 1}번째`"
            />
          </div>
          <div class="flex flex-wrap items-center justify-between gap-x-5 gap-y-1">
            <div class="contents sm:flex sm:flex-wrap sm:items-baseline sm:gap-x-4">
              <p
                v-if="!viewAll && !rehearsing"
                class="font-num text-lg font-bold"
                data-role="question-progress"
              >
                {{ currentIndex + 1 }} / {{ ordered.length }}
              </p>
              <AiRemainingNote
                :id="feedbackNoteId"
                class="max-sm:order-last max-sm:basis-full"
                kind="INTERVIEW_FEEDBACK"
              />
            </div>
            <div
              v-if="!rehearsing"
              class="-me-3 flex flex-wrap items-center"
              data-section="question-nav"
            >
              <BaseButton
                variant="ghost"
                size="sm"
                :aria-pressed="viewAll ? 'true' : 'false'"
                data-action="toggle-all-questions"
                @click="viewAll = !viewAll"
              >
                {{ viewAll ? '한 문제씩 보기' : '전체 질문 보기' }}
              </BaseButton>
              <BaseButton
                variant="ghost"
                size="sm"
                :disabled="!canRehearse"
                :title="
                  canRehearse ? '질문을 하나씩 실제 면접처럼 답하고 끝에 돌아봐요.' : undefined
                "
                :aria-describedby="canRehearse ? undefined : 'interview-rehearsal-min'"
                data-action="start-rehearsal"
                @click="rehearsing = true"
              >
                리허설 시작
              </BaseButton>
              <p
                v-if="!canRehearse"
                id="interview-rehearsal-min"
                class="basis-full text-sm text-text-muted"
                data-message="rehearsal-min"
              >
                질문이 2개 이상이면 리허설을 할 수 있어요.
              </p>
            </div>
          </div>
          <RehearsalMode
            v-if="rehearsing"
            :questions="ordered"
            :note-id="feedbackNoteId"
            @close="endRehearsal"
          />
          <template v-else>
            <section
              v-for="group in groups"
              v-show="viewAll || group.items.some((q) => q.id === currentId)"
              :key="group.category"
              class="flex flex-col gap-3"
              :data-category="group.category"
            >
              <h3 v-show="viewAll" class="mt-4 mb-0 text-lg font-bold">{{ group.label }}</h3>
              <div v-for="q in group.items" v-show="shown(q)" :key="q.id" :data-slot="q.id">
                <InterviewQuestionCard
                  :question="q"
                  :number="numberOf.get(q.id)"
                  :analysis-id="analysisId"
                  :note-id="feedbackNoteId"
                  :posting-keywords="postingKeywords"
                  :flow-titles="flowTitles"
                  collapsible
                  :force-open="!viewAll"
                  :default-open="numberOf.get(q.id) === 1"
                  :active="shown(q)"
                  @answers-change="onAnswersChange(q.id, $event)"
                />
              </div>
            </section>
            <div
              v-if="!viewAll && ordered.length > 1"
              class="flex flex-wrap items-center justify-between gap-3"
              data-section="question-step"
            >
              <BaseButton
                v-if="currentIndex > 0"
                variant="ghost"
                data-action="prev-question"
                @click="moveQuestion(-1)"
              >
                이전 질문
              </BaseButton>
              <BaseButton
                v-if="currentIndex < ordered.length - 1"
                variant="secondary"
                class="ms-auto"
                data-action="next-question"
                @click="moveQuestion(1)"
              >
                다음 질문<ArrowRight class="size-5" aria-hidden="true" />
              </BaseButton>
            </div>
            <div
              class="flex flex-wrap items-center gap-3 border-t border-border pt-5"
              data-state="done"
            >
              <BaseButton
                variant="secondary"
                size="sm"
                :loading="submitting"
                :disabled="interview.regenerationsLeft <= 0 || feedbackPending"
                data-action="regenerate"
                @click="regenerate"
              >
                다시 만들기 (남은 {{ interview.regenerationsLeft }}회)
              </BaseButton>
              <p
                v-if="interview.regenerationsLeft <= 0"
                class="text-sm text-text-muted"
                data-message="no-regenerations"
              >
                다시 만들기 횟수를 모두 썼어요.
              </p>
              <p
                v-else-if="feedbackPending"
                class="text-sm text-text-muted"
                data-message="feedback-pending"
              >
                피드백을 만드는 중에는 다시 만들 수 없어요.
              </p>
            </div>
            <div
              v-if="confirmingRegenerate && !feedbackPending"
              class="motion-drop flex flex-col items-start gap-4 rounded-md bg-warning-soft p-5"
              role="alert"
              data-confirm="regenerate"
            >
              <p class="text-sm">
                <template v-if="answerTotal > 0"
                  >작성한 답 {{ answerTotal }}개와 피드백은 지우지 않고 "지난 질문 묶음"에
                  보관해요.</template
                >
                다시 만들기가 실패하면 지금 질문이 그대로 남아요.
              </p>
              <p v-if="unsentCount > 0" class="text-sm font-semibold" data-message="unsent-drafts">
                보내지 않은 답 {{ unsentCount }}개는 보관되지 않아요. 필요하면 먼저 보내거나 복사해
                두세요.
              </p>
              <div class="flex flex-wrap gap-2">
                <BaseButton
                  size="sm"
                  :loading="submitting"
                  data-action="confirm-regenerate"
                  @click="regenerate"
                >
                  {{ answerTotal > 0 ? '보관하고 다시 만들기' : '다시 만들기' }}
                </BaseButton>
                <BaseButton
                  variant="secondary"
                  size="sm"
                  data-action="cancel-regenerate"
                  @click="confirmingRegenerate = false"
                >
                  취소
                </BaseButton>
              </div>
            </div>
          </template>
        </template>

        <!-- 이슈 460: 다시 만드는 중에는 이전 묶음과 내 답을 읽기 전용으로, FAILED로 남았으면 답할 수 있게 보인다 (이슈 473) -->
        <template v-if="previousShown">
          <p class="text-sm text-text-muted" data-message="previous-set">
            {{
              interview.status === 'NONE'
                ? `${earlyFrom} 만든 질문이에요. 질문 만들기를 누르면 프로젝트 질문이 더해져요.`
                : interview.status === 'PENDING'
                  ? '새 질문을 만드는 동안 이전 질문과 내 답을 그대로 볼 수 있어요.'
                  : '다시 만들기에 실패해 이전 질문과 내 답을 그대로 두었어요. 계속 답할 수 있어요.'
            }}
          </p>
          <AiRemainingNote
            v-if="interview.status !== 'PENDING'"
            :id="feedbackNoteId"
            kind="INTERVIEW_FEEDBACK"
          />
          <section
            v-for="group in groups"
            :key="group.category"
            class="flex flex-col gap-3"
            :data-category="group.category"
            data-previous
          >
            <h3 class="text-lg">{{ group.label }}</h3>
            <InterviewQuestionCard
              v-for="q in group.items"
              :key="q.id"
              :question="q"
              :number="numberOf.get(q.id)"
              :analysis-id="analysisId"
              collapsible
              :default-open="numberOf.get(q.id) === 1"
              :readonly="interview.status === 'PENDING' && q.coverLetterId == null"
              :note-id="feedbackNoteId"
              :posting-keywords="postingKeywords"
              :flow-titles="flowTitles"
              @answers-change="onAnswersChange(q.id, $event)"
            />
          </section>
        </template>

        <!-- 이슈 460: 보관한 지난 묶음 (다시 만들기 성공 때 이전 묶음을 지우지 않고 남긴다) -->
        <BaseDisclosure
          v-if="interview.archivedSetCount > 0"
          v-model:open="archivesOpen"
          :label="`지난 질문 묶음 (${interview.archivedSetCount})`"
          data-section="archives"
        >
          <p v-if="archivesLoading" role="status" class="text-sm text-text-muted">불러오는 중…</p>
          <div v-else-if="archivesError" class="flex flex-col items-start gap-2" role="alert">
            <p class="text-sm text-danger">{{ archivesError }}</p>
            <BaseButton
              variant="secondary"
              size="sm"
              data-action="retry-archives"
              @click="loadArchives"
            >
              다시 시도
            </BaseButton>
          </div>
          <div v-else-if="archives" class="flex flex-col gap-6">
            <section
              v-for="set in archives"
              :key="set.generation"
              class="flex flex-col gap-3"
              :data-archive="set.generation"
            >
              <h3 class="text-base">
                {{ set.generation }}번째 묶음 · {{ archivedLabel(set.archivedAt) }} 보관
              </h3>
              <InterviewQuestionCard
                v-for="(q, i) in orderedSet(set.questions)"
                :key="q.id"
                :question="q"
                :number="i + 1"
                collapsible
                :default-open="i === 0"
                :analysis-id="analysisId"
                readonly
              />
            </section>
          </div>
        </BaseDisclosure>
      </template>
    </AsyncState>
  </div>
</template>
