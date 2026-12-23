<script setup>
// FR-1f AC67·AC69 자소서 ↔ 코드 ↔ 면접. 코드 근거 확인을 끝낸 자소서에서 "이 자소서로 면접 질문 만들기"를 누르면 강조 문장 3개에서
// 질문 3개를 만들어 말하기 방 목록에 넣는다(202 뒤 3초마다 questionStatus를 다시 본다). 아래 표는 문장 ↔ 코드 근거 ↔ 내 면접 답변을
// 한 줄로 잇는다: 답은 그 분석의 면접 질문(GET /analyses/{id}/interview) 중 이 자소서 것(coverLetterId)의 최근 원래 답이다.
// 쓰는 쪽은 자소서가 바뀌면 key로 다시 마운트한다 (CoverLetterResult).
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchCoverLetter, requestCoverLetterQuestions } from '@/api/coverLetters'
import { errorCode, errorMessage } from '@/api/http'
import { fetchInterview } from '@/api/interviews'
import BaseButton from '@/components/common/BaseButton.vue'
import EvidenceMark from '@/components/common/EvidenceMark.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { usePolling } from '@/composables/usePolling'
import { codeLink, fileLinesLabel, roomLink } from '@/utils/codeLink'
import ConsistencyMark from '@/components/coverletter/ConsistencyMark.vue'
import { labelDef } from '@/utils/coverLetterLabels'

const POLL_INTERVAL_MS = 3000
const MAX_PENDING_POLLS = 120

const props = defineProps({
  /** DONE인 CHECK 검증 (GET /api/cover-letters/{id}) */
  check: { type: Object, required: true },
})

const status = ref(props.check.questionStatus ?? null)
const requesting = ref(false)
const requestError = ref('')
const timedOut = ref(false)
/** 조회가 이어서 실패해 멈췄다 */
const pollFailed = ref(false)
let pendingPolls = 0

// 코드로 확인할 문장만 표에 둔다 (NOT_CODE는 근거도 질문도 없다)
const rows = computed(() => (props.check.sentences ?? []).filter((s) => s.label !== 'NOT_CODE'))
const talkLink = computed(() => roomLink(props.check.analysisId, 'TALK'))

// ── 이 자소서로 만든 면접 질문과 내 답 ──
const questions = ref([])
const answersLoading = ref(false)
const answersError = ref('')
const latest = useLatestRequest()

async function loadQuestions() {
  const request = latest.begin()
  answersLoading.value = true
  answersError.value = ''
  try {
    const interview = await fetchInterview(props.check.analysisId, { signal: request.signal })
    if (!request.isCurrent()) return
    questions.value = (interview?.questions ?? []).filter((q) => q.coverLetterId === props.check.id)
  } catch (error) {
    if (!request.isCurrent()) return
    answersError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) answersLoading.value = false
  }
}

function questionsOf(sentenceNo) {
  return questions.value.filter((q) => q.coverLetterSentenceNo === sentenceNo)
}

/** 그 질문의 최근 원래 답 (꼬리 질문 답은 뺀다) */
function latestAnswer(question) {
  const originals = (question.answers ?? []).filter(
    (a) => a.followUpOf == null && a.followUpNo == null,
  )
  return originals.reduce((best, a) => (best == null || a.id > best.id ? a : best), null)
}

// ── 질문 만들기 ──
async function poll(isCurrent) {
  const result = await fetchCoverLetter(props.check.id)
  if (!isCurrent()) return false
  status.value = result.questionStatus ?? null
  if (status.value !== 'PENDING') {
    if (status.value === 'DONE') loadQuestions()
    return false
  }
  pendingPolls += 1
  if (pendingPolls >= MAX_PENDING_POLLS) {
    timedOut.value = true
    return false
  }
  return true
}
const polling = usePolling(poll, {
  interval: POLL_INTERVAL_MS,
  // 몇 번까지 다시 볼지는 usePolling이 정한다. 멈췄으면 문구와 "다시 확인"을 보인다 (강사 리뷰 14)
  onError: (error, { stopped }) => {
    if (!stopped) return
    requestError.value = errorMessage(error)
    pollFailed.value = true
  },
})

function watchPending(delay = 0) {
  pendingPolls = 0
  timedOut.value = false
  pollFailed.value = false
  requestError.value = ''
  polling.start({ delay })
}

async function request() {
  requesting.value = true
  requestError.value = ''
  try {
    const accepted = await requestCoverLetterQuestions(props.check.id)
    status.value = accepted.questionStatus
    watchPending(POLL_INTERVAL_MS)
  } catch (error) {
    // 다른 탭에서 먼저 요청했으면 409: 지금 상태를 다시 읽어 진행을 이어 보인다 (FR-1f 리뷰)
    if (errorCode(error) === 'COVER_LETTER_409' && (await resyncStatus())) return
    requestError.value = errorMessage(error)
  } finally {
    requesting.value = false
  }
}

/** @returns {Promise<boolean>} 만드는 중이거나 이미 끝나 이어 보일 수 있으면 true */
async function resyncStatus() {
  try {
    const result = await fetchCoverLetter(props.check.id)
    const next = result.questionStatus ?? null
    if (next === 'PENDING') {
      status.value = next
      watchPending(POLL_INTERVAL_MS)
      return true
    }
    if (next === 'DONE') {
      status.value = next
      loadQuestions()
      return true
    }
  } catch {
    // 다시 읽기도 실패하면 처음 에러를 보인다
  }
  return false
}

onMounted(() => {
  if (status.value === 'PENDING') watchPending()
  else if (status.value === 'DONE') loadQuestions()
})

function evidenceTitle(e) {
  return `${e.path}:${e.startLine}${e.endLine !== e.startLine ? `–${e.endLine}` : ''}`
}
</script>

<template>
  <section
    class="flex flex-col gap-4 border-t-2 border-border pt-6"
    aria-labelledby="cover-letter-interview-title"
    data-section="cover-letter-interview"
    :data-question-status="status ?? 'NONE'"
  >
    <h3 id="cover-letter-interview-title" class="m-0 text-lg font-bold">
      자소서 ↔ 코드 ↔ 면접 답변
    </h3>

    <div class="flex flex-wrap items-center gap-3" data-role="question-request">
      <p v-if="rows.length === 0" class="m-0 text-sm text-text-muted" data-state="no-sentence">
        코드로 확인할 문장이 없어 면접 질문을 만들 수 없어요.
      </p>
      <template v-else-if="status === 'PENDING'">
        <p v-if="timedOut || pollFailed" class="m-0 text-sm" role="status" data-state="timed-out">
          {{ pollFailed ? '만드는 상태를 확인하지 못했어요.' : '아직 만드는 중이에요.' }}
          <button
            type="button"
            class="ms-1 min-h-11 cursor-pointer font-bold text-primary hover:underline"
            data-action="recheck-questions"
            @click="watchPending()"
          >
            다시 확인
          </button>
        </p>
        <p v-else class="m-0 text-sm" role="status" data-state="pending">
          자소서 문장으로 면접 질문을 만드는 중이에요. 끝나면 말하기 방 목록에 들어가요.
        </p>
      </template>
      <template v-else-if="status === 'DONE'">
        <p class="m-0 text-sm" role="status" data-state="done">
          {{
            answersLoading
              ? '말하기 방에 “자소서” 표시가 붙은 질문을 넣었어요.'
              : `말하기 방에 “자소서” 표시가 붙은 질문 ${questions.length}개를 넣었어요.`
          }}
        </p>
        <BaseButton :to="talkLink" variant="secondary" size="sm" data-action="open-talk">
          말하기 방에서 답하기
        </BaseButton>
      </template>
      <template v-else>
        <BaseButton
          size="sm"
          :loading="requesting"
          loading-label="요청하는 중…"
          data-action="request-questions"
          @click="request"
        >
          {{ status === 'FAILED' ? '면접 질문 다시 만들기' : '이 자소서로 면접 질문 만들기' }}
        </BaseButton>
        <p v-if="status === 'FAILED'" class="m-0 text-sm text-danger" data-state="failed">
          질문을 만들지 못했어요. 다시 시도해 주세요.
        </p>
        <p v-else class="m-0 text-sm text-text-muted">
          코드 근거가 확인된 문장 3개에서 질문 3개를 만들어요.
        </p>
      </template>
      <p v-if="requestError" class="m-0 text-sm text-danger" role="alert" data-error="questions">
        {{ requestError }}
      </p>
    </div>

    <!-- 640px 미만은 문장마다 세 칸을 위아래로 쌓고(칸 이름을 글자로), 그 이상만 표로 놓는다 (FR-1f 리뷰, 가로 스크롤 없이) -->
    <div v-if="rows.length > 0" class="sm:overflow-x-auto">
      <table
        class="block w-full text-sm sm:table sm:min-w-[40rem] sm:border-collapse"
        data-role="three-way"
      >
        <caption class="sr-only">
          자소서 문장, 그 문장의 코드 근거, 그 문장으로 만든 면접 질문에 내가 한 답
        </caption>
        <thead class="hidden sm:table-header-group">
          <tr class="border-b border-border text-left">
            <th scope="col" class="w-2/5 py-2 pe-3 font-semibold">자소서 문장</th>
            <th scope="col" class="w-1/5 py-2 pe-3 font-semibold">코드 근거</th>
            <th scope="col" class="py-2 font-semibold">내 면접 답변</th>
          </tr>
        </thead>
        <tbody class="block sm:table-row-group">
          <tr
            v-for="s in rows"
            :key="s.no"
            class="flex flex-col gap-2 border-b border-border py-3 align-top sm:table-row sm:py-0"
            :data-row-sentence="s.no"
          >
            <td class="block sm:table-cell sm:py-2 sm:pe-3">
              <span class="block text-sm text-text-muted sm:hidden">자소서 문장</span>
              <p class="m-0 wrap-anywhere">
                <span class="me-1 font-num text-text-muted">{{ s.no }}</span>{{ s.text ?? s.claim }}
              </p>
              <EvidenceMark
                class="text-sm"
                :kind="labelDef(s.label).kind"
                :label="labelDef(s.label).label"
              />
            </td>
            <td class="block sm:table-cell sm:py-2 sm:pe-3" data-cell="evidence">
              <span class="block text-sm text-text-muted sm:hidden">코드 근거</span>
              <ul v-if="s.evidence?.length" class="m-0 flex list-none flex-col gap-1 p-0">
                <li v-for="(e, index) in s.evidence" :key="index">
                  <RouterLink
                    :to="codeLink(check.analysisId, e)"
                    :title="evidenceTitle(e)"
                    class="font-mono text-sm wrap-anywhere"
                    data-action="open-evidence"
                    >{{ fileLinesLabel(e.path, e.startLine, e.endLine) }}</RouterLink
                  >
                </li>
              </ul>
              <span v-else class="text-text-muted">근거 없음</span>
            </td>
            <td class="block sm:table-cell sm:py-2" data-cell="answers">
              <span class="block text-sm text-text-muted sm:hidden">내 면접 답변</span>
              <p v-if="status !== 'DONE'" class="m-0 text-text-muted" data-state="no-question">
                질문을 만들면 여기에 내 답이 이어져요.
              </p>
              <p v-else-if="answersLoading" class="m-0 text-text-muted" role="status">
                불러오는 중
              </p>
              <p v-else-if="answersError" class="m-0 text-danger" role="alert">
                {{ answersError }}
                <button
                  type="button"
                  class="ms-1 min-h-11 cursor-pointer font-bold text-primary hover:underline"
                  data-action="retry-answers"
                  @click="loadQuestions"
                >
                  다시 시도
                </button>
              </p>
              <p
                v-else-if="questionsOf(s.no).length === 0"
                class="m-0 text-text-muted"
                data-state="not-picked"
              >
                이 문장으로 만든 질문은 없어요.
              </p>
              <ul v-else class="m-0 flex list-none flex-col gap-2 p-0">
                <li
                  v-for="q in questionsOf(s.no)"
                  :key="q.id"
                  class="flex flex-col gap-1"
                  :data-question="q.id"
                >
                  <p class="m-0 font-semibold wrap-anywhere">Q. {{ q.question }}</p>
                  <template v-if="latestAnswer(q)">
                    <p class="m-0 line-clamp-3 wrap-anywhere" data-role="answer">
                      {{ latestAnswer(q).answer }}
                    </p>
                    <p
                      class="m-0 flex flex-wrap items-center gap-x-3 gap-y-1 text-sm"
                      data-role="answer-result"
                    >
                      <span v-if="latestAnswer(q).status === 'PENDING'" class="text-text-muted"
                        >코드와 대조하는 중</span
                      >
                      <span v-else-if="latestAnswer(q).rubric" class="font-num" data-role="total"
                        >{{ latestAnswer(q).rubric.total }}/100점</span
                      >
                      <ConsistencyMark :value="latestAnswer(q).rubric?.consistency ?? null" />
                    </p>
                  </template>
                  <p v-else class="m-0 text-text-muted" data-state="unanswered">
                    아직 답하지 않았어요.
                    <RouterLink :to="talkLink" class="ms-1" data-action="answer-in-talk"
                      >말하기 방에서 답하기</RouterLink
                    >
                  </p>
                </li>
              </ul>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>
