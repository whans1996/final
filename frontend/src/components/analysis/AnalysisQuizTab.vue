<script setup>
// SC-07 "퀴즈" 탭 (F-14 AC9). 퀴즈를 1회 불러와 문항 수와 지난 풀이를 보여 주고, SC-08 풀이 화면으로 보낸다.
// 생성에 실패했으면(quizStatus FAILED) 남은 횟수만큼 다시 만들 수 있고, 만드는 중(GENERATING)이면 상태를 2초마다 조회해
// READY면 퀴즈를 불러오고 FAILED면 실패 안내로 돌아간다. 탭을 떠나면 폴링을 멈춘다 (L-1a AC10).
// 지난 풀이가 있으면 아래에 "풀이 기록"(회차별 문항 결과)을 보인다 (L-1b AC10).
// 분석 주인에게는 펼침 "문항 관리"로 문항 숨기기·다시 보이기를 둔다 (WP-7 AC19).
// 남은 다시 만들기 횟수가 있으면 펼침 "문항 더 만들기"로 수(3~10)·난이도를 골라 덧붙인다. 같은 폴링으로 READY를 기다리고
// 문항 수가 늘었는지로 결과를 알린다 (WP-7 AC20). 못 만들면 서버가 쓴 횟수를 돌려주므로(AU-1 AC5) 끝날 때 남은 횟수를 다시 받는다.
// AX-1 AC29: 전체 파일 보강 문항(origin EXPANDED)은 "전체 파일에서 더 찾은 문항" 수로 따로 알리고, 문항 관리에서 따로 묶는다.
// UX-7 AC59: 기본은 "한 문항씩"(QuizOneByOne, 이 탭 안에서 푼다)이고 "한 번에 보기"를 고르면 기존 풀이 화면(SC-08) 링크다.
// 고른 방식은 localStorage vibenote.quizMode('one'·'all')에 기억한다.
// #589: 한 문항씩 풀기를 시작했는지는 방 메모리(useRoomMemory)에 두어, 지도 방에서 코드를 보고 돌아오면 풀던 문항에서 잇는다
// (풀던 답·지금 문항은 QuizOneByOne이 sessionStorage에, 제출 뒤 정답 보기는 같은 방 메모리에 둔다).
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fetchAnalysisQuiz, regenerateQuiz } from '@/api/quizzes'
import { fetchAnalysis, fetchAnalysisStatus } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { usePolling } from '@/composables/usePolling'
import { useRoomMemory } from '@/composables/useAnalysisRoom'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import QuizAttemptHistory from '@/components/quiz/QuizAttemptHistory.vue'
import QuizQuestionManager from '@/components/quiz/QuizQuestionManager.vue'
import WayBar from '@/components/way/WayBar.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import QuizOneByOne from '@/components/analysis/QuizOneByOne.vue'
import { attemptTime } from '@/utils/quizFormat'
import { QUIZ_RELOADED } from '@/utils/quizDraft'
import { keepRoomQuery } from '@/utils/codeLink'

const route = useRoute()

const POLL_INTERVAL_MS = 2000
// 6분. LLM 응답 상한(180초) × 형식 오류 재시도 1회보다 길다. 넘으면 서버가 멈춘 것으로 보고 조회를 멈춘다
const MAX_POLLS = 180

const props = defineProps({
  analysisId: { type: Number, required: true },
  // 상세(GET /api/analyses/{id})의 quizStatus·quizRegenerationsLeft
  quizStatus: { type: String, default: null },
  regenerationsLeft: { type: Number, default: 0 },
  // #559: FAILED일 때 서버가 기록한 이유 (LLM_UNAVAILABLE·NO_VALID_QUESTIONS·ALL_REJECTED, 모르면 null)
  failReason: { type: String, default: null },
})
// 탭을 떠났다 돌아오면 상세의 값으로 다시 시작하므로, 바뀐 퀴즈 상태·남은 횟수를 상세에 올린다
// submitted: 탭 안에서 풀이를 제출했다 (부모가 학습 길 진행을 다시 받는다, PR #561 Codex)
const emit = defineEmits(['updated', 'submitted'])

const quiz = ref(null)
const loading = ref(true)
const missing = ref(false)
const loadError = ref('')
const loadRequest = useLatestRequest()

const status = ref(props.quizStatus)
const failReason = ref(props.failReason)
// #559: 실패 이유마다 무엇이 일어났고 무엇을 하면 되는지 알린다. 이유를 모르면 흔한 원인을 보인다
const FAIL_TEXTS = {
  LLM_UNAVAILABLE:
    'AI 서비스가 응답하지 않아 문항을 받지 못했어요. 잠시 뒤 다시 만들면 대부분 해결돼요.',
  ALL_REJECTED:
    'AI가 만든 문항을 다시 점검했더니 정답이 하나로 정해지지 않는 문항뿐이라 모두 뺐어요. 다시 만들면 다른 문항으로 시도해요.',
  NO_VALID_QUESTIONS:
    'AI가 코드에서 근거를 확인할 수 있는 문항을 만들지 못했어요. 설정·문서 파일이 많거나 핵심 파일이 아주 길면 생길 수 있어요. 다시 만들면 다른 문항으로 시도해요.',
}
const failText = computed(
  () =>
    FAIL_TEXTS[failReason.value] ??
    'AI가 코드에서 근거를 확인할 수 있는 문항을 충분히 만들지 못했어요. 설정·문서 파일이 많거나 핵심 파일이 아주 길면 생길 수 있어요. 다시 만들면 다른 문항으로 시도해요.',
)
const left = ref(props.regenerationsLeft)
const requesting = ref(false)
const regenerateError = ref('')
const slow = ref(false)
let polls = 0

// ── WP-7 AC20 문항 더 만들기 ──
const MORE_COUNTS = [3, 4, 5, 6, 7, 8, 9, 10]
const DIFFICULTIES = [
  { value: 'EASY', label: '쉽게' },
  { value: 'NORMAL', label: '보통' },
  { value: 'HARD', label: '어렵게' },
]
const more = ref({ count: 5, difficulty: 'NORMAL' })
/** 덧붙이기 전 문항 수. null이 아니면 다음 READY에서 결과를 알린다 */
let countBeforeMore = null
/** 마지막으로 끝난 만들기가 쓴 횟수를 서버가 돌려줬는지 */
let refunded = false
const moreResult = ref('')

async function load() {
  const req = loadRequest.begin()
  loading.value = true
  missing.value = false
  loadError.value = ''
  try {
    const result = await fetchAnalysisQuiz(props.analysisId)
    if (!req.isCurrent()) return
    quiz.value = result
    if (countBeforeMore !== null) {
      const added = result.questions.length - countBeforeMore
      moreResult.value =
        added > 0
          ? `${added}문항을 더 만들었어요.`
          : `새 문항을 만들지 못했어요.${refunded ? ' 쓴 횟수는 돌아왔어요.' : ''}`
      countBeforeMore = null
    }
  } catch (error) {
    if (!req.isCurrent()) return
    if (errorCode(error) === 'QUIZ_404') missing.value = true
    else loadError.value = errorMessage(error)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}

/** 서버가 아는 남은 횟수. 못 받으면 null이고, 화면은 요청 때 받은 값을 그대로 둔다 */
async function fetchLeft() {
  try {
    return (await fetchAnalysis(props.analysisId))?.quizRegenerationsLeft ?? null
  } catch {
    return null
  }
}

async function poll(isCurrent) {
  polls += 1
  // 조회를 더 하지 않을 때는 "오래 걸린다" 안내와 다시 확인 버튼을 보인다
  const giveUp = () => {
    slow.value = true
    return false
  }
  try {
    const result = await fetchAnalysisStatus(props.analysisId)
    if (!isCurrent()) return false
    regenerateError.value = ''
    if (result.quizStatus === 'GENERATING') return polls < MAX_POLLS || giveUp()
    const serverLeft = await fetchLeft()
    if (!isCurrent()) return false
    refunded = serverLeft !== null && serverLeft > left.value
    if (serverLeft !== null) left.value = serverLeft
    status.value = result.quizStatus
    failReason.value = result.quizFailReason ?? null
    emit('updated', {
      quizStatus: result.quizStatus,
      quizFailReason: failReason.value,
      ...(serverLeft !== null ? { quizRegenerationsLeft: serverLeft } : {}),
    })
    if (result.quizStatus === 'READY') load()
    else missing.value = true
    return false
  } catch (error) {
    if (!isCurrent()) return false
    // 일시적인 오류일 수 있으니 메시지를 보여 주고 다음 주기에 다시 조회한다
    regenerateError.value = errorMessage(error)
    return polls < MAX_POLLS || giveUp()
  }
}

const polling = usePolling(poll, { interval: POLL_INTERVAL_MS })

function startPolling(options) {
  polls = 0
  slow.value = false
  polling.start(options)
}

function startGenerating() {
  status.value = 'GENERATING'
  loading.value = false
  missing.value = true
  // 방금 GENERATING이 되었으므로 첫 조회도 한 주기 뒤에 한다
  startPolling({ delay: POLL_INTERVAL_MS })
}

async function requestMore() {
  countBeforeMore = quiz.value?.questions.length ?? 0
  moreResult.value = ''
  await regenerate({ ...more.value })
  if (regenerateError.value) countBeforeMore = null
}

async function regenerate(options) {
  requesting.value = true
  regenerateError.value = ''
  try {
    // FAILED 다시 만들기는 본문 없이(L-1a 그대로), 문항 더 만들기만 옵션을 보낸다
    const result = options
      ? await regenerateQuiz(props.analysisId, options)
      : await regenerateQuiz(props.analysisId)
    left.value = result.quizRegenerationsLeft
    emit('updated', {
      quizStatus: result.quizStatus,
      quizRegenerationsLeft: result.quizRegenerationsLeft,
    })
    startGenerating()
  } catch (error) {
    regenerateError.value = errorMessage(error)
  } finally {
    requesting.value = false
  }
}

onMounted(() => {
  if (status.value === 'GENERATING') startGenerating()
  else load()
})

// ── UX-7 AC59 푸는 방식 ──
const MODE_KEY = 'vibenote.quizMode'
const MODES = [
  { value: 'one', label: '한 문항씩' },
  { value: 'all', label: '한 번에 보기' },
]
function savedMode() {
  try {
    return localStorage.getItem(MODE_KEY) === 'all' ? 'all' : 'one'
  } catch {
    return 'one'
  }
}
const mode = ref(savedMode())
/** 한 문항씩 풀기를 시작했는지 */
const solvingMemory = useRoomMemory(`quizSolving:${props.analysisId}`, () => false)
const solving = ref(solvingMemory.value)
/** 한 문항씩 푸는 동안에는 안내를 한 줄로 줄여 첫 보기까지 화면 안에 들어오게 한다 (UX-17 AC33) */
const compact = computed(() => solving.value && mode.value === 'one')
watch(solving, (on) => {
  solvingMemory.value = on
})
function setMode(value) {
  mode.value = value
  try {
    localStorage.setItem(MODE_KEY, value)
  } catch {
    // 저장소를 못 쓰면 이번 화면에서만 바뀐다
  }
}
// 푸는 사이 문항이 바뀌어 제출이 막히면(QUIZ_400) 퀴즈를 다시 불러온다. 고른 답은 초안에서 이어진다
const staleNotice = ref('')
function onStale() {
  staleNotice.value = QUIZ_RELOADED
  load()
}
/** 전체 풀이를 제출하면 "지난 풀이"와 풀이 기록을 바로 고친다 (일부만 다시 푼 풀이는 지난 풀이에서 빠진다, WP-7 AC16) */
function onSubmitted({ attempt, partial }) {
  staleNotice.value = ''
  emit('submitted', { partial })
  if (partial || !quiz.value) return
  const { attemptId, score, total, createdAt } = attempt
  quiz.value = { ...quiz.value, lastAttempt: { attemptId, score, total, createdAt } }
}

const expandedCount = computed(
  () => (quiz.value?.questions ?? []).filter((q) => q.origin === 'EXPANDED').length,
)
// UX-8 AC35: 흐름 단원 확인 문항(origin FLOW, flowUnitId)은 "흐름 확인 문항" 묶음으로 센다
const flowCount = computed(
  () =>
    (quiz.value?.questions ?? []).filter((q) => q.flowUnitId != null || q.origin === 'FLOW').length,
)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-6">
    <p v-if="loading" class="text-text-muted">퀴즈를 불러오는 중…</p>

    <div v-else-if="status === 'GENERATING' && slow" class="flex flex-col items-start gap-3">
      <p data-message="generating-slow">
        퀴즈를 만드는 데 예상보다 오래 걸리고 있어요. 잠시 뒤 상태를 다시 확인해 주세요.
      </p>
      <BaseButton variant="secondary" size="sm" data-action="recheck" @click="startPolling()">
        상태 다시 확인
      </BaseButton>
    </div>

    <p
      v-else-if="status === 'GENERATING'"
      class="text-text-muted"
      role="status"
      data-message="generating"
    >
      퀴즈를 만드는 중이에요…
    </p>

    <div v-else-if="missing && status === 'FAILED'" class="flex flex-col items-start gap-3">
      <p>퀴즈를 만들지 못했어요.</p>
      <!-- #559: 이유 없이 실패만 보이지 않게, 흔한 원인과 할 수 있는 일을 알린다 -->
      <p class="m-0 text-sm text-text-muted" data-message="quiz-failed-reason">
        {{ failText }}
      </p>
      <BaseButton
        v-if="left > 0"
        variant="secondary"
        size="sm"
        data-action="regenerate"
        :disabled="requesting"
        @click="regenerate()"
      >
        퀴즈 다시 만들기 (남은 {{ left }}회)
      </BaseButton>
      <template v-else>
        <p class="text-text-muted" data-message="regenerations-used">
          다시 만들기 횟수를 모두 썼어요.
        </p>
        <!-- UC-5 U17: 퀴즈 없이도 이어서 배울 곳 -->
        <span class="flex flex-wrap gap-x-4 gap-y-1 text-sm" data-section="quiz-empty-actions">
          <RouterLink
            :to="{ query: { ...keepRoomQuery(route?.query), tab: 'concepts' } }"
            data-action="quiz-empty-concepts"
            >개념 탭에서 복습하기</RouterLink
          >
          <RouterLink :to="{ name: 'today-review' }" data-action="quiz-empty-today"
            >오늘 복습</RouterLink
          >
        </span>
      </template>
    </div>

    <EmptyState v-else-if="missing" message="이 분석은 퀴즈를 만들지 못했어요.">
      <template #action>
        <span class="flex flex-wrap gap-x-4 gap-y-1 text-sm" data-section="quiz-empty-actions">
          <RouterLink
            :to="{ query: { ...keepRoomQuery(route?.query), tab: 'concepts' } }"
            data-action="quiz-empty-concepts"
            >개념 탭에서 복습하기</RouterLink
          >
          <RouterLink :to="{ name: 'today-review' }" data-action="quiz-empty-today"
            >오늘 복습</RouterLink
          >
        </span>
      </template>
    </EmptyState>

    <div
      v-else-if="loadError"
      class="flex flex-col items-start gap-2 rounded-md bg-danger-soft px-4 py-3"
    >
      <p class="text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="load">
        다시 시도
      </BaseButton>
    </div>

    <template v-else-if="quiz">
      <section
        class="flex gap-x-6 gap-y-3"
        :class="
          compact
            ? 'flex-wrap items-center justify-between'
            : 'items-center rounded-md bg-surface p-5 sm:p-7'
        "
        aria-label="퀴즈 풀기"
      >
        <WayBuddy v-if="!compact" :size="116" class="shrink-0 max-sm:hidden" mood="curious" />
        <div :class="compact ? 'contents' : 'flex min-w-0 flex-1 flex-col items-start gap-3'">
          <p class="m-0 font-bold" :class="compact ? '' : 'text-xl'" data-message="count">
            객관식 {{ quiz.questions.length }}문항
          </p>
          <WayBar
            v-if="quiz.lastAttempt && !compact"
            class="w-full flex-none!"
            :value="quiz.lastAttempt.score"
            :max="quiz.lastAttempt.total"
            :buddy="0"
            label="지난 풀이 점수"
            :value-text="`${quiz.lastAttempt.total}문항 가운데 ${quiz.lastAttempt.score}문항 맞음`"
          />
          <p
            v-if="expandedCount > 0 && !compact"
            class="m-0 text-sm text-text-muted"
            data-message="expanded-count"
          >
            <!-- UX-7 AC21: "그중 …더 찾은" 대신 두 묶음을 나란히. 흐름 확인 문항은 아래 줄에서 따로 센다 (UX-8 AC35) -->
            핵심 파일 {{ quiz.questions.length - expandedCount - flowCount }}개 + 다른 파일
            {{ expandedCount }}개
          </p>
          <p
            v-if="flowCount > 0 && !compact"
            class="m-0 text-sm text-text-muted"
            data-message="flow-count"
          >
            흐름 확인 문항 {{ flowCount }}개 · 흐름 화면에서 흐름마다 따로 풀 수도 있어요
          </p>
          <p
            v-if="quiz.lastAttempt"
            class="m-0 text-text-muted"
            :class="compact ? 'flex-1 text-sm' : ''"
            data-message="last-attempt"
          >
            지난 풀이 {{ quiz.lastAttempt.score }}/{{ quiz.lastAttempt.total }} ·
            {{ attemptTime(quiz.lastAttempt.createdAt) }}
          </p>
          <!-- UC-2: 관리자가 신고를 인정해 보이는 문항이 0개가 될 수 있다 -->
          <p v-if="quiz.questions.length === 0" class="text-text-muted" data-message="no-visible">
            풀 문항이 남지 않았어요. 신고로 무효가 된 문항은 퀴즈에서 빠져요.
          </p>
          <template v-else>
            <!-- UX-7 AC59: 푸는 방식 고르기 -->
            <div
              role="group"
              aria-label="푸는 방식"
              class="grid w-full max-w-md grid-cols-2 rounded-sm border-2 border-border text-sm"
              data-role="quiz-mode"
            >
              <button
                v-for="m in MODES"
                :key="m.value"
                type="button"
                class="-m-0.5 min-h-12 cursor-pointer rounded-sm border-2 px-4 font-bold focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
                :class="
                  mode === m.value
                    ? 'border-primary bg-primary-soft text-primary'
                    : 'border-transparent hover:bg-field'
                "
                :aria-pressed="mode === m.value"
                data-action="quiz-mode"
                :data-mode="m.value"
                @click="setMode(m.value)"
              >
                {{ m.label }}
              </button>
            </div>
            <BaseButton
              v-if="mode === 'all'"
              :to="`/analyses/${analysisId}/quiz`"
              data-action="start-quiz"
            >
              {{ quiz.lastAttempt ? '다시 풀기' : '퀴즈 풀기' }}
            </BaseButton>
            <BaseButton v-else-if="!solving" data-action="start-quiz" @click="solving = true">
              {{ quiz.lastAttempt ? '다시 풀기' : '퀴즈 풀기' }}
            </BaseButton>
          </template>
        </div>
      </section>
      <!-- "한 번에 보기"로 바꿔도 풀던 답이 사라지지 않게 숨기기만 한다 (PR #561 Codex) -->
      <QuizOneByOne
        v-if="solving && quiz.questions.length > 0"
        v-show="mode === 'one'"
        :key="quiz.questions.map((q) => q.id).join(',')"
        :analysis-id="analysisId"
        :quiz="quiz"
        :result-memory-key="`quizOneResult:${analysisId}`"
        :notice="staleNotice"
        @submitted="onSubmitted"
        @restart="staleNotice = ''"
        @stale="onStale"
      />
      <p v-if="moreResult" class="m-0 text-sm" role="status" data-message="more-result">
        {{ moreResult }}
      </p>
      <div
        v-if="quiz.owner"
        class="flex flex-col gap-2 border-y-2 border-border py-3"
        data-section="quiz-manage"
      >
        <BaseDisclosure label="문항 관리" data-disclosure="question-manager">
          <QuizQuestionManager :analysis-id="analysisId" :quiz="quiz" @updated="quiz = $event" />
        </BaseDisclosure>
        <BaseDisclosure
          v-if="left > 0"
          :label="`문항 더 만들기 (남은 ${left}회)`"
          data-disclosure="more-questions"
        >
          <form
            class="flex flex-col gap-3"
            data-form="more-questions"
            @submit.prevent="requestMore"
          >
            <label class="flex items-center gap-2 text-sm">
              <span class="font-semibold">문항 수</span>
              <select
                v-model.number="more.count"
                name="count"
                class="min-h-11 rounded-sm border-2 border-border-input bg-bg px-3 text-text"
              >
                <option v-for="n in MORE_COUNTS" :key="n" :value="n">{{ n }}개</option>
              </select>
            </label>
            <fieldset class="m-0 flex flex-wrap items-center gap-3 border-0 p-0 text-sm">
              <legend class="float-left me-2 font-semibold">난이도</legend>
              <label v-for="d in DIFFICULTIES" :key="d.value" class="flex items-center gap-1">
                <input
                  v-model="more.difficulty"
                  type="radio"
                  name="difficulty"
                  :value="d.value"
                  class="accent-primary"
                />
                {{ d.label }}
              </label>
            </fieldset>
            <p class="m-0 text-xs text-text-muted">
              지금 문항과 겹치지 않게 덧붙여요. 지난 풀이·오답 기록은 그대로이고, 다시 만들기 횟수를
              1회 써요.
            </p>
            <BaseButton
              type="submit"
              size="sm"
              class="self-start"
              :loading="requesting"
              loading-label="요청 중…"
              data-action="request-more"
              >문항 더 만들기</BaseButton
            >
          </form>
        </BaseDisclosure>
      </div>
      <QuizAttemptHistory
        v-if="quiz.lastAttempt"
        :key="quiz.lastAttempt.attemptId"
        :quiz-id="quiz.quizId"
      />
    </template>

    <p v-if="regenerateError" class="text-danger" role="alert" data-error="regenerate">
      {{ regenerateError }}
    </p>
  </div>
</template>
