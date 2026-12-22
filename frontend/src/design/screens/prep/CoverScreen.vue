<script setup>
// 시안(12-23) Cover: 자소서 문장이 코드와 맞는지
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { fetchCoverLetter, fetchCoverLetters, requestCoverLetter } from '@/api/coverLetters'
import { errorMessage } from '@/api/http'
import DcShell from '../../chrome/DcShell.vue'
import { useProject } from './useProject'

const { loading, error, analysisId, load } = useProject()

const EXAMPLE =
  '비밀번호를 해시로 저장하고 로그인 때 비교했습니다. 참여 신청의 정원 초과를 완벽히 막았습니다. 비밀번호를 다섯 번 틀리면 계정을 잠갔습니다. 팀원과 매일 회의하며 소통했습니다.'
const LOOK = {
  CONFIRMED: ['확인됨', '#FF5C1A', 'none', '#FFD9C7'],
  PARTIAL: ['일부', '#1F46F0', 'none', '#DCE4FF'],
  NOT_FOUND: ['못 찾음', '#10262E', '2 15', '#DFE8E7'],
  NOT_CODE: ['코드로 확인 불가', '#C0CDCF', '2 15', '#DFE8E7'],
}
const WHY = {
  PARTIAL: '코드에서 일부만 확인했어요',
  NOT_FOUND: '이 문장과 이어지는 코드를 찾지 못했어요',
  NOT_CODE: '코드에 남지 않는 내용이에요',
}

const text = ref('')
const keep = ref(true)
const consent = ref(false)
const busy = ref(false)
const failed = ref('')
const result = ref(null)
let alive = true

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
const at = (e) =>
  `${e.path?.split('/').pop()}:${e.startLine}${e.endLine && e.endLine !== e.startLine ? `-${e.endLine}` : ''}`
const rows = computed(() =>
  (result.value?.sentences ?? []).map((s) => {
    const [label, color, dash, bg] = LOOK[s.label] ?? LOOK.NOT_CODE
    const files = [s.evidence ?? []]
      .flat()
      .filter((e) => e?.path)
      .map(at)
      .join(', ')
    const why =
      s.warning?.message ?? (s.label === 'CONFIRMED' && files ? files : (s.claim ?? WHY[s.label]))
    return { no: s.no, t: s.text ?? s.claim, label, color, dash, bg, why }
  }),
)
const confirmed = computed(() => rows.value.filter((r) => r.label === '확인됨').length)

async function follow(id) {
  let next = await fetchCoverLetter(id)
  while (alive && next.status === 'PENDING') {
    await sleep(2000)
    next = await fetchCoverLetter(id)
  }
  if (next.status === 'FAILED') throw new Error(next.errorMessage ?? '확인하지 못했어요')
  result.value = next
}

watch(analysisId, async (id) => {
  result.value = null
  if (!id) return
  try {
    const list = await fetchCoverLetters(id)
    const latest = (list.items ?? list).find((c) => c.status === 'DONE' && c.mode === 'CHECK')
    if (latest) await follow(latest.id)
  } catch (e) {
    failed.value = errorMessage(e)
  }
})

async function submit() {
  if (busy.value || !consent.value || text.value.trim().length < 10) return
  busy.value = true
  failed.value = ''
  try {
    const accepted = await requestCoverLetter(analysisId.value, {
      mode: 'CHECK',
      text: text.value.trim(),
      consent: true,
      saveOriginal: keep.value,
    })
    await follow(accepted.id)
  } catch (e) {
    failed.value = e.response ? errorMessage(e) : e.message
  } finally {
    busy.value = false
  }
}

function again() {
  result.value = null
  text.value = ''
  consent.value = false
}

onBeforeUnmount(() => (alive = false))
</script>

<template>
  <DcShell current="prep" tab="자소서">
    <div class="pg">
      <p v-if="loading" role="status">불러오는 중</p>
      <p v-else-if="error" class="er" role="alert">
        {{ error }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <template v-else-if="!result">
        <h1>자소서 문장이 코드와 맞는지 봐요</h1>
        <p v-if="failed" class="er" role="alert">{{ failed }}</p>
        <form
          style="flex: 1; display: flex; flex-direction: column; gap: 16px"
          @submit.prevent="submit"
        >
          <div style="flex: 1; display: flex; position: relative">
            <label class="sr" for="cv">자소서</label>
            <textarea
              id="cv"
              v-model="text"
              class="ta"
              maxlength="3000"
              placeholder="프로젝트 경험을 적은 부분을 붙여 넣어 주세요"
              style="
                min-height: 260px;
                background: #fff;
                border-radius: 32px;
                padding: 28px 32px;
                font-size: 20px;
              "
            ></textarea>
            <span class="s mu" style="position: absolute; right: 28px; bottom: 20px"
              >{{ text.length }} / 3000</span
            >
          </div>
          <div class="r" style="gap: 4px 28px">
            <label class="ck"
              ><input v-model="keep" type="checkbox" />원문 저장
              <span class="mu s" style="font-weight: 400">끄면 확인이 끝난 뒤 원문을 지워요</span>
            </label>
            <label class="ck"
              ><input v-model="consent" type="checkbox" />자소서가 AI(외부 LLM)로 보내져요. 결과는
              나만 봐요</label
            >
          </div>
          <div class="r">
            <p class="g s mu" style="flex: 1 1 300px">
              AI 확인은 틀릴 수 있어요. 문장을 고쳐 주거나 대신 쓰지 않아요.
            </p>
            <button type="button" class="lk" @click="text = EXAMPLE">예시 문장 넣기</button>
            <button
              class="b or big"
              :disabled="busy || !consent || !analysisId || text.trim().length < 10"
            >
              {{ busy ? '확인하고 있어요' : '확인하기' }}
            </button>
          </div>
        </form>
      </template>
      <template v-else>
        <div class="r">
          <h1 class="g">코드로 확인한 문장 {{ confirmed }}개</h1>
          <button type="button" class="b wt big" @click="again">새 자소서 확인하기</button>
        </div>
        <ol class="c" style="flex: 1; gap: 14px">
          <li
            v-for="l in rows"
            :key="l.no"
            class="cols"
            style="
              flex: 1;
              display: grid;
              grid-template-columns: minmax(0, 1.2fr) 70px minmax(0, 1fr);
              align-items: center;
              max-height: 190px;
            "
          >
            <p
              style="
                background: #fff;
                border-radius: 26px;
                padding: 20px 28px;
                font-size: 20px;
                font-weight: 700;
                line-height: 1.5;
              "
            >
              {{ l.t }}
            </p>
            <svg class="wm" aria-hidden="true" width="70" height="12">
              <path
                d="M4 6H66"
                :stroke="l.color"
                stroke-width="9"
                :stroke-dasharray="l.dash"
                stroke-linecap="round"
              />
            </svg>
            <div :style="`border-radius:26px;padding:16px 24px;background:${l.bg}`">
              <strong style="font-size: 19px">{{ l.label }}</strong>
              <p class="s">{{ l.why }}</p>
            </div>
          </li>
        </ol>
      </template>
    </div>
  </DcShell>
</template>
