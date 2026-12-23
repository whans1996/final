<script setup>
// 시안(12-23) Interview: 내 코드 질문 하나씩 답하고 피드백
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fetchAnalysisFile } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import {
  fetchAnswer,
  fetchInterview,
  requestInterview,
  retryAnswer,
  submitAnswer,
  transcribeAnswer,
} from '@/api/interviews'
import { gradeLabel } from '@/utils/interviewFormat'
import DcSelect from '../../chrome/DcSelect.vue'
import DcShell from '../../chrome/DcShell.vue'
import { useRecorder } from '../../chrome/useRecorder'
import { useToast } from '../../chrome/useToast'
import FeedbackCard from './FeedbackCard.vue'
import { useProject } from './useProject'

const { project, loading, error, analysisId, options, select, load } = useProject()
const { toast, say } = useToast()
const route = useRoute()

const data = ref(null)
const index = ref(0)
const follow = ref(false)
const all = ref(false)
const text = ref('')
// 받아쓴 글로 시작한 답이면 { delivery } (FR-1e AC60·AC61)
const voice = ref(null)
const hint = ref(false)
const editing = ref(false)
const busy = ref(false)
const failed = ref('')
const lines = ref([])
let alive = true
let contents = {}

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
const clean = (value) => (value ?? '').replaceAll('`', '')

const questions = computed(() => data.value?.questions ?? [])
const question = computed(() => questions.value[index.value] ?? null)
const sorted = (list) => [...(list ?? [])].sort((a, b) => a.id - b.id)
const rootOf = (q) => sorted(q?.answers).findLast((a) => a.followUpOf == null) ?? null
const root = computed(() => rootOf(question.value))
const answer = computed(() =>
  follow.value
    ? (sorted(question.value?.answers).findLast((a) => a.followUpOf === root.value?.id) ?? null)
    : root.value,
)
const done = computed(() => answer.value?.status === 'DONE' && !editing.value)
const title = computed(() =>
  clean(follow.value ? root.value?.feedback?.followUp : question.value?.question),
)
const feedback = computed(() => answer.value?.feedback ?? {})
const evidences = computed(() =>
  [question.value?.evidence ?? []].flat().filter((e) => e?.fileId != null),
)
const rows = computed(() =>
  questions.value.map((q) => ({
    id: q.id,
    t: clean(q.question),
    f: [q.evidence ?? []].flat()[0]?.path?.split('/').pop() ?? '',
    s: rootOf(q)?.feedback?.grade ? gradeLabel(rootOf(q).feedback.grade) : '아직 안 했어요',
  })),
)

function go(i) {
  index.value = i
  follow.value = false
  all.value = false
  editing.value = false
  hint.value = false
  text.value = ''
  voice.value = null
  failed.value = ''
}

async function loadInterview() {
  if (!analysisId.value) return
  try {
    let result = await fetchInterview(analysisId.value)
    data.value = result
    // ?q=질문 번호로 왔으면 그 질문부터
    const wanted = (result.questions ?? []).findIndex((q) => q.id === Number(route.query.q))
    if (wanted > 0) go(wanted)
    while (alive && result.status === 'PENDING') {
      await sleep(2000)
      result = await fetchInterview(analysisId.value)
      data.value = result
    }
  } catch (e) {
    failed.value = errorMessage(e)
  }
}
watch(analysisId, () => {
  contents = {}
  data.value = null
  go(0)
  loadInterview()
})

watch(evidences, async (list) => {
  const out = []
  for (const e of list.slice(0, 3)) {
    try {
      contents[e.fileId] ??= (await fetchAnalysisFile(analysisId.value, e.fileId)).content
      const code = contents[e.fileId]?.split('\n')[(e.startLine ?? 1) - 1] ?? ''
      out.push({ f: `${e.path?.split('/').pop()}:${e.startLine}`, c: code.trim() })
    } catch {
      out.push({ f: `${e.path?.split('/').pop()}:${e.startLine}`, c: '' })
    }
  }
  lines.value = out
})

async function make() {
  try {
    await requestInterview(analysisId.value)
    await loadInterview()
  } catch (e) {
    failed.value = errorMessage(e)
  }
}

async function wait(first) {
  let result = first
  for (let i = 0; i < 80 && alive && result.status === 'PENDING'; i++) {
    await sleep(1500)
    result = await fetchAnswer(result.id)
  }
  return result
}

function keep(result) {
  const q = questions.value.find((item) => item.id === result.questionId)
  if (!q) return
  q.answers = [...(q.answers ?? []).filter((a) => a.id !== result.id), result]
}

async function send(again = false) {
  busy.value = true
  failed.value = ''
  const at = analysisId.value
  try {
    const first = again
      ? await retryAnswer(answer.value.id)
      : await submitAnswer(question.value.id, text.value.trim(), {
          source: voice.value ? 'VOICE' : 'TEXT',
          delivery: voice.value?.delivery,
          followUpOf: follow.value ? root.value.id : null,
        })
    const result = await wait(first)
    // 기다리는 동안 다른 분석으로 바꿨으면 그 화면에는 아무것도 하지 않는다
    if (analysisId.value !== at) return
    keep(result)
    editing.value = false
    if (result.status === 'FAILED') failed.value = result.errorMessage ?? '읽지 못했어요'
  } catch (e) {
    failed.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}

function redo() {
  text.value = answer.value.answer
  voice.value = null
  editing.value = true
}

function followUp() {
  follow.value = true
  editing.value = false
  hint.value = false
  text.value = ''
  voice.value = null
}

const spot = () => `${question.value?.id}:${follow.value}`
const { recording, seconds, start, stop, cancel } = useRecorder({
  onError: say,
  onBlob: async (blob, duration) => {
    const at = spot()
    try {
      const result = await transcribeAnswer(question.value.id, blob, duration)
      if (at !== spot()) return
      text.value = `${text.value} ${result.text}`.trim()
      voice.value = { delivery: result.delivery }
      say('받아썼어요. 고친 뒤 보내세요')
    } catch (e) {
      say(errorMessage(e))
    }
  },
})
const clock = computed(
  () => `${Math.floor(seconds.value / 60)}:${String(seconds.value % 60).padStart(2, '0')}`,
)

// 녹음 중에 다른 질문으로 옮기면 그 녹음은 버린다
watch(spot, cancel)

onBeforeUnmount(() => (alive = false))
</script>

<template>
  <DcShell current="prep" tab="면접 질문">
    <div class="pg">
      <p v-if="loading" role="status">불러오는 중</p>
      <p v-else-if="error" class="er" role="alert">
        {{ error }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <div v-else-if="!analysisId" class="c" style="flex: 1; align-items: center">
        <h2 style="font-size: 32px; font-weight: 900">분석이 끝난 버전이 없어요</h2>
        <RouterLink class="b or big" to="/analyses/new">분석 요청</RouterLink>
      </div>
      <template v-else>
        <div class="r">
          <strong style="font-size: 20px">{{
            all ? `질문 ${questions.length}개` : `${index + 1} / ${questions.length || 1}`
          }}</strong>
          <span class="g"></span>
          <button v-if="questions.length" type="button" class="b wt" @click="all = !all">
            {{ all ? '한 개씩 보기' : '전체 질문 보기' }}
          </button>
          <label class="sr" for="bs">기준 분석</label>
          <DcSelect
            id="bs"
            :model-value="analysisId"
            :options="options.map((v) => ({ value: v.id, label: v.label }))"
            @update:model-value="(v) => select(Number(v))"
          />
          <RouterLink class="b wt" :to="`/projects/${project.id}/interview?tab=rehearsal`"
            >모의 면접</RouterLink
          >
        </div>
        <p v-if="failed" class="er" role="alert">
          {{ failed }}
          <button v-if="answer?.status === 'FAILED'" type="button" class="lk" @click="send(true)">
            다시 시도
          </button>
        </p>
        <div
          v-if="!question"
          class="c"
          style="flex: 1; align-items: center; justify-content: center; text-align: center"
        >
          <p v-if="!data || data.status === 'PENDING'" role="status">
            {{ data ? '질문을 만들고 있어요' : '불러오는 중' }}
          </p>
          <template v-else>
            <h2 style="font-size: 32px; font-weight: 900">아직 면접 질문이 없어요</h2>
            <p v-if="data.errorMessage" class="er">{{ data.errorMessage }}</p>
            <button type="button" class="b or big" @click="make">면접 질문 만들기</button>
          </template>
        </div>
        <ol v-else-if="all" class="c" style="flex: 1; gap: 12px">
          <li v-for="(q, i) in rows" :key="q.id" style="flex: 1; display: flex">
            <button type="button" class="w g r" style="border: 0; text-align: left" @click="go(i)">
              <strong class="g" style="font-size: 22px; flex: 1 1 260px">{{ q.t }}</strong>
              <span class="t">{{ q.f }}</span>
              <span class="s" style="font-weight: 700">{{ q.s }}</span>
            </button>
          </li>
        </ol>
        <template v-else>
          <h1 data-coach="talk-room" style="color: #1f46f0; font-size: clamp(30px, 3.8vw, 54px)">
            {{ title }}
          </h1>
          <div
            class="cols"
            style="
              flex: 1;
              display: grid;
              grid-template-columns: minmax(0, 1.25fr) minmax(0, 1fr);
              gap: 20px;
            "
          >
            <section class="w c">
              <template v-if="!done">
                <label class="sr" for="an">내 답</label>
                <textarea
                  id="an"
                  v-model="text"
                  class="ta"
                  maxlength="2000"
                  placeholder="면접관에게 말하듯 답해 보세요."
                  style="flex: 1; min-height: 200px"
                ></textarea>
                <div class="r" style="gap: 8px">
                  <button v-if="!recording" type="button" class="b" @click="start">
                    <svg
                      aria-hidden="true"
                      width="22"
                      height="22"
                      viewBox="0 0 24 24"
                      fill="none"
                      stroke="currentColor"
                      stroke-width="2.4"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                      style="flex: none"
                    >
                      <path
                        d="M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3"
                      /></svg
                    >음성으로 답하기
                  </button>
                  <template v-else>
                    <strong role="status" style="font-size: 20px">녹음 중 {{ clock }}</strong>
                    <button type="button" class="b ik" @click="stop">녹음 마치기</button>
                  </template>
                  <button type="button" class="lk" @click="hint = !hint">
                    {{ hint ? '힌트 닫기' : '힌트 보기' }}
                  </button>
                  <span class="g"></span>
                  <button
                    type="button"
                    class="b or big"
                    :disabled="busy || recording || text.trim().length < 10"
                    @click="send()"
                  >
                    {{ busy ? '읽고 있어요' : '답 보내기' }}
                  </button>
                </div>
                <p v-if="hint" class="drop d" style="padding: 16px 20px">
                  이 코드를 보며 답해 보세요: <span class="mono">{{ lines[0]?.c }}</span>
                </p>
              </template>
              <template v-else>
                <h2>내 답</h2>
                <p style="font-size: 21px; line-height: 1.7">{{ answer.answer }}</p>
                <div class="r" style="margin-top: auto; gap: 8px">
                  <button type="button" class="b" @click="redo">다시 답해 보기</button>
                  <button
                    v-if="!follow && feedback.followUp"
                    type="button"
                    class="b bl"
                    @click="followUp"
                  >
                    꼬리 질문에 답하기
                  </button>
                </div>
              </template>
            </section>
            <section class="w c" aria-live="polite">
              <FeedbackCard
                v-if="done"
                :answer="answer"
                :points="answer.followUpKeyPoints ?? question.keyPoints"
              />
              <template v-else>
                <h2>근거가 될 코드</h2>
                <div v-for="e in lines" :key="e.f" class="n" style="padding: 14px 18px">
                  <p class="mono" style="font-size: 14px; color: #a9bcc3">{{ e.f }}</p>
                  <p class="mono" style="font-size: 15px; overflow-wrap: anywhere">{{ e.c }}</p>
                </div>
              </template>
            </section>
          </div>
          <div class="r">
            <button type="button" class="b wt" :disabled="index === 0" @click="go(index - 1)">
              이전 질문
            </button>
            <span class="g"></span>
            <button
              type="button"
              class="b wt"
              :disabled="index >= questions.length - 1"
              @click="go(index + 1)"
            >
              다음 질문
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
          </div>
        </template>
      </template>
      <div class="r" style="justify-content: flex-end">
        <RouterLink
          class="lk"
          :to="`/projects/${$route.params.id}/interview/manage`"
          data-action="manage"
          >지난 기록 관리</RouterLink
        >
      </div>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
