<script setup>
// 시안(12-23) Rehearsal: 질문을 이어서 답하는 리허설
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { fetchAnswer, fetchInterview, submitAnswer } from '@/api/interviews'
import { errorMessage } from '@/api/http'
import { askConfirm } from '@/composables/useConfirmDialog'
import { gradeLabel } from '@/utils/interviewFormat'
import DcShell from '../../chrome/DcShell.vue'
import FeedbackCard from './FeedbackCard.vue'
import { useProject } from './useProject'

const router = useRouter()
const { project, loading, error, analysisId, load } = useProject()

const LIMITS = [0, 60, 120, 180]
const questions = ref([])
const ready = ref(false)
const phase = ref(0)
const limit = ref(1)
const index = ref(0)
const follow = ref(false)
const text = ref('')
const seconds = ref(0)
const busy = ref(false)
const failed = ref('')
const log = ref([])
let timer
let alive = true

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
const clean = (value) => (value ?? '').replaceAll('`', '')
const mm = (s) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`
const question = computed(() => questions.value[index.value] ?? null)
const last = computed(() => log.value.at(-1) ?? null)
const title = computed(() =>
  clean(follow.value ? followRoot.value?.feedback?.followUp : question.value?.question),
)
const followRoot = ref(null)
const clock = computed(() => {
  const max = LIMITS[limit.value]
  if (!max) return ''
  return max > seconds.value ? mm(max - seconds.value) : '시간이 지났어요'
})
const road = computed(() =>
  questions.value.map((_, k) => ({
    flex: k ? 1 : 0,
    line: k <= index.value ? '#FF5C1A' : '#C0CDCF',
    fill: k < index.value ? '#FF5C1A' : '#fff',
    ring: k <= index.value ? '#FF5C1A' : '#C0CDCF',
  })),
)
const hasFollow = computed(() => !follow.value && !!last.value?.answer?.feedback?.followUp)
const nextLabel = computed(() =>
  index.value === questions.value.length - 1 ? '돌아보기' : follow.value ? '다음 질문' : '넘어가기',
)

watch(analysisId, async (id) => {
  if (!id) return
  ready.value = false
  try {
    questions.value = (await fetchInterview(id)).questions ?? []
  } catch (e) {
    failed.value = errorMessage(e)
  } finally {
    ready.value = true
  }
})

function tick() {
  clearInterval(timer)
  seconds.value = 0
  timer = setInterval(() => (seconds.value += 1), 1000)
}
function ask(i, isFollow = false) {
  index.value = i
  follow.value = isFollow
  text.value = ''
  failed.value = ''
  phase.value = 1
  tick()
}
function nextQuestion() {
  if (index.value >= questions.value.length - 1) {
    clearInterval(timer)
    phase.value = 3
    return
  }
  ask(index.value + 1)
}
function record(answer) {
  log.value.push({
    i: index.value,
    follow: follow.value,
    q: (follow.value ? '꼬리: ' : '') + title.value,
    answer,
    sec: seconds.value,
    key: log.value.length,
  })
}

async function send() {
  busy.value = true
  failed.value = ''
  clearInterval(timer)
  try {
    let answer = await submitAnswer(question.value.id, text.value.trim(), {
      source: 'TEXT',
      followUpOf: follow.value ? followRoot.value.id : null,
      elapsedSeconds: seconds.value,
    })
    for (let i = 0; i < 80 && alive && answer.status === 'PENDING'; i++) {
      await sleep(1500)
      answer = await fetchAnswer(answer.id)
    }
    if (answer.status === 'FAILED') throw new Error(answer.errorMessage ?? '읽지 못했어요')
    if (!follow.value) followRoot.value = answer
    record(answer)
    phase.value = 2
  } catch (e) {
    failed.value = e.response ? errorMessage(e) : e.message
  } finally {
    busy.value = false
  }
}

function skip() {
  record(null)
  nextQuestion()
}

async function quit() {
  const ok = await askConfirm(
    '모의 면접을 그만할까요? 지금까지 보낸 답은 면접 질문에 남아 있어요.',
    {
      confirmLabel: '그만하기',
      danger: false,
    },
  )
  if (ok) router.push(`/projects/${project.value.id}/interview`)
}

onBeforeUnmount(() => {
  alive = false
  clearInterval(timer)
})
</script>

<template>
  <DcShell current="prep">
    <div class="pg">
      <p v-if="loading" role="status">불러오는 중</p>
      <p v-else-if="error" class="er" role="alert">
        {{ error }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <template v-else>
        <div
          v-if="phase === 0"
          style="
            flex: 1;
            display: flex;
            flex-direction: column;
            justify-content: center;
            align-items: center;
            text-align: center;
            gap: 26px;
          "
        >
          <h1 style="font-size: clamp(36px, 5vw, 68px)">
            {{ questions.length ? `${questions.length}개` : '면접' }} 질문에 이어서 답해요
          </h1>
          <p style="font-size: 20px">글로 답하고, 질문마다 피드백과 꼬리 질문을 받아요.</p>
          <p v-if="failed" class="er" role="alert">{{ failed }}</p>
          <div class="r" style="justify-content: center">
            <strong>질문마다 시간</strong>
            <div
              role="group"
              aria-label="질문마다 시간"
              style="
                display: inline-flex;
                gap: 4px;
                background: #fff;
                border-radius: 26px;
                padding: 4px;
                width: fit-content;
                max-width: 100%;
                overflow-x: auto;
                flex: none;
              "
            >
              <button
                v-for="(label, i) in ['끄기', '1분', '2분', '3분']"
                :key="label"
                type="button"
                :aria-pressed="limit === i"
                :style="`border:0;border-radius:22px;min-height:44px;padding:0 18px;font-weight:700;white-space:nowrap;background:${limit === i ? '#10262E' : 'transparent'};color:${limit === i ? '#fff' : '#10262E'}`"
                @click="limit = i"
              >
                {{ label }}
              </button>
            </div>
          </div>
          <button v-if="questions.length" type="button" class="b or big" @click="ask(0)">
            모의 면접 시작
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
          <RouterLink v-else-if="ready" class="b or big" :to="`/projects/${project.id}/interview`"
            >면접 질문부터 만들기</RouterLink
          >
        </div>
        <template v-else-if="phase < 3">
          <div class="r">
            <strong style="font-size: 20px">질문 {{ index + 1 }} / {{ questions.length }}</strong>
            <div
              role="img"
              aria-label="모의 면접 진행"
              style="display: flex; align-items: center; flex: 1 1 200px; max-width: 320px"
            >
              <template v-for="(k, i) in road" :key="i">
                <span :style="`flex:${k.flex};height:10px;background:${k.line}`"></span>
                <span
                  :style="`flex:none;width:24px;height:24px;border-radius:50%;box-sizing:border-box;background:${k.fill};border:5px solid ${k.ring}`"
                ></span>
              </template>
            </div>
            <span class="g"></span>
            <strong role="timer" style="font-size: 30px; font-weight: 900">{{ clock }}</strong>
            <button type="button" class="lk" @click="quit">그만하기</button>
          </div>
          <h1 style="color: #1f46f0; font-size: clamp(30px, 3.8vw, 54px)">{{ title }}</h1>
          <p v-if="failed" class="er" role="alert">{{ failed }}</p>
          <section
            v-if="phase === 1"
            style="flex: 1; display: flex; flex-direction: column; gap: 16px"
          >
            <label class="sr" for="ra">내 답</label>
            <textarea
              id="ra"
              v-model="text"
              class="ta"
              maxlength="2000"
              placeholder="면접관에게 말하듯 답해 보세요."
              style="
                flex: 1;
                min-height: 240px;
                background: #fff;
                font-size: 21px;
                border-radius: 32px;
                padding: 28px 32px;
              "
            ></textarea>
            <div class="r">
              <button type="button" class="b wt big" :disabled="busy" @click="skip">
                답하지 않고 넘어가기
              </button>
              <span class="g"></span>
              <button
                type="button"
                class="b or big"
                :disabled="busy || text.trim().length < 10"
                @click="send"
              >
                {{ busy ? '읽고 있어요' : '제출하고 다음' }}
              </button>
            </div>
          </section>
          <template v-else>
            <div
              class="cols"
              style="
                flex: 1;
                display: grid;
                grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
                gap: 20px;
              "
            >
              <section class="w c">
                <h2>내 답</h2>
                <p style="font-size: 20px; line-height: 1.7">{{ last.answer.answer }}</p>
              </section>
              <section class="w"><FeedbackCard :answer="last.answer" /></section>
            </div>
            <div class="r">
              <span class="g"></span>
              <button v-if="hasFollow" type="button" class="b bl big" @click="ask(index, true)">
                꼬리 질문 답하기
              </button>
              <button type="button" class="b or big" @click="nextQuestion">{{ nextLabel }}</button>
            </div>
          </template>
        </template>
        <template v-else>
          <h1>돌아보기</h1>
          <section class="w g" style="overflow-x: auto">
            <table
              style="width: 100%; border-collapse: collapse; font-size: 17px; min-width: 760px"
            >
              <tr>
                <th
                  v-for="h in ['질문', '결과', '잘 말한 점', '빠진 점', '걸린 시간', '']"
                  :key="h"
                  scope="col"
                  style="text-align: left; padding: 12px 10px; color: #4c6470"
                >
                  {{ h }}
                </th>
              </tr>
              <tr v-for="r in log" :key="r.key">
                <td style="border-top: 2px solid #e4ebea; padding: 16px 10px; font-weight: 700">
                  {{ r.q }}
                </td>
                <td style="border-top: 2px solid #e4ebea; padding: 16px 10px">
                  {{ r.answer ? gradeLabel(r.answer.feedback?.grade) : '답하지 않음' }}
                </td>
                <td style="border-top: 2px solid #e4ebea; padding: 16px 10px">
                  {{ r.answer ? (r.answer.feedback?.coveredPoints?.length ?? 0) : '-' }}
                </td>
                <td style="border-top: 2px solid #e4ebea; padding: 16px 10px">
                  {{ r.answer ? (r.answer.feedback?.missedPoints?.length ?? 0) : '-' }}
                </td>
                <td style="border-top: 2px solid #e4ebea; padding: 16px 10px">{{ mm(r.sec) }}</td>
                <td style="border-top: 2px solid #e4ebea; padding: 10px">
                  <button type="button" class="b" @click="ask(r.i, r.follow)">다시 답하기</button>
                </td>
              </tr>
            </table>
          </section>
          <div class="r">
            <span class="g"></span>
            <RouterLink class="b or big" :to="`/projects/${project.id}/interview`"
              >면접 질문 목록으로</RouterLink
            >
          </div>
        </template>
      </template>
    </div>
  </DcShell>
</template>
