<script setup>
// 시안(12-23) Quiz: 한 문항씩 풀고, 제출하면 문항마다 정답을 보고, 마지막에 결과를 정리한다
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import {
  fetchAnalysisQuiz,
  regenerateQuiz,
  reportQuizQuestion,
  submitQuizAttempt,
} from '@/api/quizzes'
import { fetchAnalysis, fetchAnalysisFile, fetchAnalysisStatus } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { todayInSeoul } from '@/utils/seoulDate'
import { dayLabel } from './review/dates'
import DcQRoad from '../chrome/DcQRoad.vue'
import DcShell from '../chrome/DcShell.vue'
import { useToast } from '../chrome/useToast'

const route = useRoute()
const { toast, say } = useToast()
const analysisId = computed(() => Number(route.params.id))

const quiz = ref(null)
const loading = ref(true)
const missing = ref(false)
const failed = ref('')
const ids = ref([])
const index = ref(0)
const answers = ref({})
const sure = ref({})
const attempt = ref(null)
const summary = ref(false)
const busy = ref(false)
const files = ref({})

const clean = (value) => (value ?? '').replaceAll('`', '')
const questions = computed(() =>
  ids.value.map((id) => quiz.value.questions.find((q) => q.id === id)).filter(Boolean),
)
const question = computed(() => questions.value[index.value] ?? null)
const results = computed(() =>
  Object.fromEntries((attempt.value?.results ?? []).map((r) => [r.questionId, r])),
)
const result = computed(() => results.value[question.value?.id] ?? null)
const picked = computed(() => answers.value[question.value?.id])
const last = computed(() => index.value === questions.value.length - 1)
// 문제마다 물음표 하나. 정답을 확인하면 맞힌 곳의 물음표가 길로 풀린다
const road = computed(() =>
  questions.value.map((q, i) => ({
    curled: attempt.value ? !results.value[q.id]?.correct : true,
    state: i === index.value ? 'now' : attempt.value || answers.value[q.id] != null ? 'on' : 'off',
  })),
)
const nextLabel = computed(() => {
  if (attempt.value) return last.value ? '결과 정리 보기' : '다음 문제'
  return last.value ? '제출하고 정답 보기' : '다음'
})

const evidence = computed(() => result.value?.evidence ?? question.value?.evidence ?? null)
const panel = computed(() => {
  const e = evidence.value
  const path = e?.path ?? ''
  const own = question.value?.code
  if (own) {
    const first = e?.startLine ?? 1
    return {
      path,
      rows: own.split('\n').map((t, i) => ({ n: first + i, t: t || ' ', on: false })),
    }
  }
  if (!e) return null
  const lines = files.value[e.fileId]
  const start = e.startLine ?? 1
  const end = e.endLine ?? start
  if (!lines)
    return { path, rows: (e.quote ?? '').split('\n').map((t, i) => ({ n: start + i, t })) }
  const from = Math.max(1, start - 3)
  return {
    path,
    rows: lines
      .slice(from - 1, end + 4)
      .map((t, i) => ({ n: from + i, t: t || ' ', on: from + i >= start && from + i <= end })),
  }
})

watch(
  () => (question.value?.code ? null : evidence.value?.fileId),
  async (fileId) => {
    if (!fileId || files.value[fileId]) return
    try {
      const file = await fetchAnalysisFile(analysisId.value, fileId)
      files.value = { ...files.value, [fileId]: (file.content ?? '').split('\n') }
    } catch {
      // 파일을 못 받으면 근거 인용만 보인다
    }
  },
)

const options = computed(() =>
  (question.value?.choices ?? []).map((text, j) => {
    const graded = !!result.value
    const right = graded && j === result.value.answerIndex
    const mine = picked.value === j
    return {
      text: (right ? '정답 · ' : graded && mine ? '내 답 · ' : '') + clean(text),
      on: mine,
      border: graded
        ? right
          ? '#FF5C1A'
          : mine
            ? '#1F46F0'
            : 'transparent'
        : mine
          ? '#1F46F0'
          : 'transparent',
      bg: right ? '#FFD9C7' : '#fff',
    }
  }),
)
const wrong = computed(() => (attempt.value?.results ?? []).filter((r) => !r.correct))
const nextReview = computed(() => {
  const days = (attempt.value?.reviewAdded ?? []).map((r) => r.planDate).sort()
  return days[0] ? `다음 복습: ${dayLabel(days[0], todayInSeoul())} · ${days.length}장` : ''
})

function start(list) {
  ids.value = list
  index.value = 0
  answers.value = {}
  sure.value = {}
  attempt.value = null
  summary.value = false
}

// 퀴즈가 없는 까닭: 만들기 실패면 다시 만들 수 있다 (L-1a, #559)
const FAIL_TEXTS = {
  LLM_UNAVAILABLE: 'AI 서비스가 응답하지 않아 문제를 받지 못했어요.',
  ALL_REJECTED: '만든 문제를 다시 점검했더니 정답이 하나로 정해지지 않아 모두 뺐어요.',
  NO_VALID_QUESTIONS: '코드에서 근거를 확인할 수 있는 문제를 만들지 못했어요.',
}
const quizState = ref(null) // { status, reason, left, mine }
const remaking = ref(false)
let poll = 0

async function readQuizState() {
  try {
    const a = await fetchAnalysis(analysisId.value)
    quizState.value = {
      status: a.quizStatus,
      reason: a.quizFailReason,
      left: a.quizRegenerationsLeft ?? 0,
      mine: !!a.mine,
    }
    if (a.quizStatus === 'GENERATING') waitQuiz()
  } catch {
    quizState.value = null
  }
}

function waitQuiz(n = 0) {
  clearTimeout(poll)
  if (n >= 180) return
  poll = setTimeout(async () => {
    try {
      const s = await fetchAnalysisStatus(analysisId.value)
      if (s.quizStatus === 'GENERATING') return waitQuiz(n + 1)
      await load()
    } catch {
      waitQuiz(n + 1)
    }
  }, 2000)
}
onBeforeUnmount(() => clearTimeout(poll))

async function remake() {
  remaking.value = true
  try {
    const result = await regenerateQuiz(analysisId.value)
    quizState.value = {
      ...quizState.value,
      status: result.quizStatus,
      left: result.quizRegenerationsLeft,
    }
    waitQuiz()
  } catch (e) {
    say(errorMessage(e))
  } finally {
    remaking.value = false
  }
}

async function load() {
  clearTimeout(poll)
  quizState.value = null
  loading.value = true
  missing.value = false
  failed.value = ''
  try {
    quiz.value = await fetchAnalysisQuiz(analysisId.value)
    const all = quiz.value.questions.map((q) => q.id)
    const only = String(route.query.only ?? '')
      .split(',')
      .map(Number)
      .filter((id) => all.includes(id))
    start(only.length ? only : all)
  } catch (e) {
    if (errorCode(e) === 'QUIZ_404') {
      missing.value = true
      await readQuizState()
    } else failed.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}
watch(analysisId, load, { immediate: true })

function choose(j) {
  if (!result.value) answers.value = { ...answers.value, [question.value.id]: j }
}

async function next() {
  if (picked.value === undefined || busy.value) return
  if (!last.value) {
    index.value += 1
    return
  }
  if (attempt.value) {
    summary.value = true
    return
  }
  busy.value = true
  try {
    const payload = questions.value.map((q) => ({
      questionId: q.id,
      selectedIndex: answers.value[q.id],
      confident: sure.value[q.id] === true,
    }))
    attempt.value = await submitQuizAttempt(quiz.value.quizId, payload, {
      partial: payload.length < quiz.value.questions.length,
    })
    index.value = 0
  } catch (e) {
    say(errorMessage(e))
  } finally {
    busy.value = false
  }
}

async function report() {
  try {
    await reportQuizQuestion(question.value.id, { reason: 'WRONG_ANSWER' })
    say('신고했어요. 관리자가 확인해요')
  } catch (e) {
    say(errorMessage(e))
  }
}
</script>

<template>
  <DcShell current="projects">
    <div class="pg">
      <p v-if="loading" role="status">불러오는 중</p>
      <p v-else-if="failed" class="er" role="alert">
        {{ failed }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <div
        v-else-if="missing || !questions.length"
        class="c"
        style="flex: 1; align-items: center; justify-content: center; text-align: center"
      >
        <template v-if="quizState?.status === 'GENERATING'">
          <h1 role="status">퀴즈를 만드는 중이에요</h1>
        </template>
        <template v-else-if="quizState?.status === 'FAILED'">
          <h1>퀴즈를 만들지 못했어요</h1>
          <p data-message="quiz-failed-reason">
            {{ FAIL_TEXTS[quizState.reason] ?? FAIL_TEXTS.NO_VALID_QUESTIONS }}
          </p>
          <template v-if="quizState.mine">
            <button
              v-if="quizState.left > 0"
              type="button"
              class="b or big"
              data-action="regenerate"
              :disabled="remaking"
              @click="remake"
            >
              퀴즈 다시 만들기 (남은 {{ quizState.left }}회)
            </button>
            <p v-else>다시 만들기 횟수를 모두 썼어요.</p>
          </template>
        </template>
        <h1 v-else>아직 퀴즈가 없어요</h1>
        <RouterLink class="b wt" :to="`/analyses/${analysisId}/map`">코드 지도 보기</RouterLink>
      </div>
      <template v-else-if="!summary">
        <div class="r">
          <span class="t k">{{ index + 1 }} / {{ questions.length }}</span>
          <DcQRoad
            :points="road"
            :height="58"
            :delay="attempt ? 170 : 0"
            label="푼 문제"
            style="flex: 1 1 200px"
          />
        </div>
        <div
          class="cols"
          :style="`flex:0 0 auto;display:grid;grid-template-columns:${panel ? 'minmax(0,1.2fr) minmax(0,1fr)' : 'minmax(0,1fr)'};gap:20px`"
        >
          <div
            v-if="panel"
            class="n mono"
            style="padding: 16px 0 18px; overflow: hidden; align-self: start"
          >
            <p style="padding: 0 24px 10px; font-size: 14px; color: #a9bcc3">{{ panel.path }}</p>
            <p
              v-for="line in panel.rows"
              :key="line.n"
              :style="`padding:3px 20px 3px 66px;text-indent:-42px;font-size:15px;line-height:1.75;white-space:pre-wrap;overflow-wrap:anywhere;background:${line.on ? 'rgba(255,92,26,.34)' : 'transparent'}`"
            >
              <span style="display: inline-block; width: 42px; text-indent: 0; color: #a9bcc3">{{
                line.n
              }}</span>{{ line.t }}
            </p>
          </div>
          <section class="c">
            <h1 style="font-size: 34px">{{ clean(question.question) }}</h1>
            <button
              v-for="(o, j) in options"
              :key="j"
              type="button"
              class="op"
              data-choice
              :aria-pressed="o.on"
              :style="`border-color:${o.border};background:${o.bg}`"
              @click="choose(j)"
            >
              {{ o.text }}
            </button>
            <label v-if="!attempt" class="ck"
              ><input v-model="sure[question.id]" type="checkbox" />확신해요</label
            >
            <div aria-live="polite">
              <div v-if="result" class="drop w" data-part="explanation">
                <strong style="font-size: 20px">{{
                  result.correct ? '맞았어요' : '틀렸어요'
                }}</strong>
                <p style="font-size: 18px">{{ clean(result.explanation) }}</p>
              </div>
            </div>
          </section>
        </div>
        <div class="r">
          <button v-if="result" type="button" class="b wt" @click="report">문제 신고</button>
          <span class="g"></span>
          <button
            type="button"
            class="b or big"
            data-action="submit"
            :disabled="picked === undefined || busy"
            @click="next"
          >
            {{ nextLabel }}
          </button>
        </div>
      </template>
      <div
        v-else
        style="flex: 1; display: flex; flex-direction: column; justify-content: center; gap: 24px"
      >
        <p class="big1" style="font-size: clamp(70px, 10vw, 130px)" data-message="score">
          {{ attempt.score }} / {{ attempt.total }}
        </p>
        <h1>{{ wrong.length ? '틀린 개념만 다시 보면 돼요' : '모두 맞았어요' }}</h1>
        <p v-if="nextReview" style="font-size: 20px">{{ nextReview }}</p>
        <div class="r" style="gap: 10px">
          <template v-if="wrong.length">
            <button type="button" class="b or big" @click="start(wrong.map((r) => r.questionId))">
              틀린 {{ wrong.length }}문제만 다시 풀기
              <svg
                aria-hidden="true"
                width="22"
                height="22"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="3"
                stroke-linecap="round"
                stroke-linejoin="round"
                style="flex: none"
              >
                <path d="M4 12H20M14 6l6 6-6 6" />
              </svg>
            </button>
            <RouterLink class="b wt big" to="/review?tab=wrong"
              >틀린 {{ wrong.length }}문제 오답 노트에서 다시 보기</RouterLink
            >
          </template>
          <button type="button" class="b wt big" @click="start(quiz.questions.map((q) => q.id))">
            처음부터 다시 풀기
          </button>
          <RouterLink class="b wt big" to="/interview">면접 질문에 답해 보기</RouterLink>
        </div>
      </div>
      <div v-if="quiz" class="r" style="justify-content: flex-end">
        <RouterLink class="lk" :to="`/analyses/${analysisId}/tools?view=quiz`" data-action="manage"
          >풀이 기록·문제 관리</RouterLink
        >
      </div>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
