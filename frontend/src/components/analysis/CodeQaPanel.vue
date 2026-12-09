<script setup>
// 분석 상세 "묻기" 탭 (WP-11 K2 AC30~AC32). 이 분석의 코드에 묻고 파일:줄 출처가 붙은 답을 받는다.
// 답은 위에 쌓이고(최신순), 출처 `path:L12-30`을 누르면 select-file(fileId, '12-30')로 알려 부모가 ?tab=files&file=&lines=로 그 줄을 칠한다.
// 미리 정한 질문 버튼은 입력창만 채우고(바로 보내지 않음) 보낼 때 presetKey를 함께 보낸다 (학습설계 10.1 "버튼 자리만").
// 파일 탭 "이 줄에 대해 묻기"로 들어오면 attach(파일·줄 범위)가 입력창 위에 칩으로 붙고, ✕를 누르면 clear-attach로 알린다.
// 주인이 아니면 서버가 선정 파일만 근거로 쓰므로 그 안내를 보인다.
import { computed, onMounted, ref, watch } from 'vue'
import { askQuestion, fetchAnalysisFile, fetchQuestions } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useAiUsageStore } from '@/stores/aiUsage'
import { formatLines, lineLabel } from '@/utils/interviewFormat'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 내 분석인지. 아니면 "공개된 선정 파일 안에서만 답해요" 안내 */
  mine: { type: Boolean, default: false },
  /** 붙인 파일·줄 범위 (AC32). { fileId, startLine, endLine } 또는 null */
  attach: { type: Object, default: null },
})
const emit = defineEmits(['select-file', 'clear-attach'])

/** 서버 질문 길이 (CodeQuestionService.QUESTION_MAX) */
const MAX = 500

// AC31: 미리 정한 질문 3개 (presetKey는 서버 PRESET_KEYS)
const PRESETS = [
  { key: 'entry', text: '이 프로젝트는 어디서 시작하나요?' },
  { key: 'storage', text: '데이터는 어디에 저장되나요?' },
  { key: 'errors', text: '오류는 어떻게 처리하나요?' },
]

const ERROR_TEXT = {
  QA_429: '오늘 코드 질문 횟수를 모두 썼어요. 내일 다시 물을 수 있어요.',
  QA_502: '답을 만들지 못했어요. 횟수는 차감되지 않았어요. 잠시 뒤 다시 보내 주세요.',
  LLM_001: 'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
}

const LATE_TEXT =
  '답이 늦어지고 있어요. 서버가 답을 만들면 아래 목록에 보여요. 목록에 없으면 잠시 뒤 다시 보내 주세요.'

const usage = useAiUsageStore()
const draft = ref('')
const presetKey = ref(null)
const sending = ref(false)
const sendError = ref('')
const items = ref([])
const loading = ref(false)
const loadError = ref('')
const attachPath = ref('')
const listRequest = useLatestRequest()

const length = computed(() => [...draft.value.trim()].length)
const blocked = computed(() => usage.isBlocked('QA'))
const canSend = computed(
  () => !sending.value && !blocked.value && length.value > 0 && length.value <= MAX,
)
const noteId = computed(() => `qa-remaining-${props.analysisId}`)

async function load() {
  const request = listRequest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const page = await fetchQuestions(props.analysisId, { page: 1 }, { signal: request.signal })
    if (!request.isCurrent()) return
    items.value = page.items
  } catch (e) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

// 붙인 파일의 경로를 칩에 보인다 (주소에는 id만 있다)
async function loadAttachPath() {
  attachPath.value = ''
  const attach = props.attach
  if (!attach) return
  try {
    const file = await fetchAnalysisFile(props.analysisId, attach.fileId)
    if (props.attach?.fileId === attach.fileId) attachPath.value = file.path
  } catch {
    // 경로를 못 읽어도 줄 범위는 보낸다 (볼 수 없는 파일이면 서버가 404)
  }
}

function usePreset(preset) {
  draft.value = preset.text
  presetKey.value = preset.key
}

// 미리 정한 문장을 고친 뒤 보내도 presetKey는 버튼을 누른 사실로 남긴다. 입력을 다 지우면 잊는다
watch(draft, (value) => {
  if (value.trim() === '') presetKey.value = null
})

async function send() {
  if (!canSend.value) return
  sending.value = true
  sendError.value = ''
  const body = { question: draft.value.trim(), presetKey: presetKey.value }
  if (props.attach) {
    body.fileId = props.attach.fileId
    body.startLine = props.attach.startLine
    body.endLine = props.attach.endLine
  }
  const analysisId = props.analysisId
  try {
    const answer = await askQuestion(analysisId, body)
    // 보내는 사이 다른 분석으로 옮겼으면 이 목록에 넣지 않는다 (다음 목록 불러오기가 보인다)
    if (analysisId !== props.analysisId) return
    items.value = [answer, ...items.value]
    draft.value = ''
    presetKey.value = null
    usage.refresh()
  } catch (e) {
    if (analysisId !== props.analysisId) return
    if (!e?.response) {
      // 응답 없이 끊김(시간 초과·연결): 서버는 답을 만들어 저장했을 수 있으니 목록과 남은 횟수를 다시 본다
      sendError.value = LATE_TEXT
      load()
      usage.refresh()
      return
    }
    const code = errorCode(e)
    sendError.value = ERROR_TEXT[code] ?? errorMessage(e)
    if (code === 'QA_429' || code === 'QA_502' || code === 'LLM_001') usage.refresh()
  } finally {
    sending.value = false
  }
}

function openCitation(citation) {
  emit('select-file', citation.fileId, formatLines(citation))
}

watch(
  () => props.analysisId,
  () => {
    items.value = []
    load()
  },
)
watch(() => props.attach, loadAttachPath, { deep: true })

onMounted(() => {
  load()
  loadAttachPath()
})
</script>

<template>
  <section class="flex min-w-0 flex-col gap-4" data-section="code-qa" aria-label="코드에 묻기">
    <form class="flex flex-col gap-2" @submit.prevent="send">
      <p v-if="!mine" class="m-0 text-sm text-text-muted" data-message="selected-only">
        공개된 선정 파일 안에서만 답해요.
      </p>
      <div class="flex flex-wrap gap-2" role="group" aria-label="미리 정한 질문">
        <button
          v-for="preset in PRESETS"
          :key="preset.key"
          type="button"
          class="rounded-sm border border-border px-3 py-1 text-xs text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
          :data-preset="preset.key"
          @click="usePreset(preset)"
        >
          {{ preset.text }}
        </button>
      </div>
      <p
        v-if="attach"
        class="m-0 flex items-center gap-1 self-start rounded-sm bg-primary-soft px-2 py-1 font-mono text-xs"
        data-attach
      >
        <span>{{ attachPath || `파일 ${attach.fileId}` }}:{{ lineLabel(attach) }}</span>
        <button
          type="button"
          class="ms-1 rounded-sm px-1 hover:bg-surface focus-visible:outline-2 focus-visible:outline-primary"
          aria-label="붙인 줄 범위 빼기"
          data-action="clear-attach"
          @click="emit('clear-attach')"
        >
          ✕
        </button>
      </p>
      <label class="flex flex-col gap-1 text-sm font-semibold">
        질문
        <textarea
          v-model="draft"
          name="question"
          rows="3"
          :maxlength="MAX"
          placeholder="예: 주문 저장은 어디서 트랜잭션을 거나요?"
          class="rounded-sm border border-border bg-surface px-3 py-2 font-normal text-text"
          @keydown.ctrl.enter.prevent="send"
        />
      </label>
      <div class="flex flex-wrap items-center justify-between gap-2">
        <AiRemainingNote :id="noteId" kind="QA" />
        <BaseButton
          type="submit"
          size="sm"
          :disabled="!canSend"
          :loading="sending"
          loading-label="답을 찾는 중…"
          :aria-describedby="noteId"
          data-action="ask-question"
        >
          보내기
        </BaseButton>
      </div>
      <p v-if="sendError" class="m-0 text-sm text-danger" role="alert" data-error="ask">
        {{ sendError }}
      </p>
    </form>

    <AsyncState
      :loading="loading && items.length === 0"
      :error="loadError"
      :empty="!loading && items.length === 0"
      empty-message="아직 한 질문이 없어요. 코드에 대해 궁금한 것을 물어보세요."
      @retry="load"
    >
      <ol class="flex list-none flex-col border-y border-border ps-0" data-list="questions">
        <li
          v-for="item in items"
          :key="item.id"
          class="flex flex-col gap-2 border-b border-border py-3 last:border-b-0"
          :data-question="item.id"
        >
          <p class="m-0 text-sm font-semibold text-text">Q. {{ item.question }}</p>
          <p
            class="m-0 text-sm whitespace-pre-line"
            :class="item.found ? 'text-text' : 'text-text-muted'"
            :data-found="String(item.found)"
          >
            {{ item.answer }}
          </p>
          <ul v-if="item.citations.length" class="flex list-none flex-wrap gap-2 ps-0">
            <li v-for="(citation, i) in item.citations" :key="i">
              <button
                type="button"
                class="rounded-sm border border-border px-2 py-0.5 text-start font-mono text-xs wrap-anywhere hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
                data-action="open-citation"
                @click="openCitation(citation)"
              >
                [{{ i + 1 }}] <FilePath :path="citation.path" />:{{ lineLabel(citation) }}
              </button>
            </li>
          </ul>
        </li>
      </ol>
    </AsyncState>
  </section>
</template>
