<script>
// 같은 카드 메모의 읽기·붙이기·저장은 화면의 모든 답(인스턴스) 사이에서 차례로 한다. 두 턴이 동시에 저장하면 둘 다 같은 기존 메모에 붙여
// 뒤 저장이 앞 요약을 지우기 때문이다 (Codex 리뷰)
const noteQueues = new Map()

function inNoteQueue(conceptId, task) {
  const run = (noteQueues.get(conceptId) ?? Promise.resolve()).then(task)
  const tail = run.catch(() => {})
  noteQueues.set(conceptId, tail)
  tail.then(() => {
    if (noteQueues.get(conceptId) === tail) noteQueues.delete(conceptId)
  })
  return run
}
</script>

<script setup>
// 코드 Q&A 답 하나의 출처 (WP-11 AC30, 종류는 FR-1c AC29·AC30). CODE는 `path:L12-30` 버튼(누르면 open-code), CARD는 카드 화면 링크,
// NCS·RECORD는 이름표. 카드 출처가 있으면 "복습에 넣기"(AC35, 기존 복습 담기 API)와 "카드로 저장"(AC36, 카드 내 메모 뒤에 질문·답 요약을 붙임)을 보인다.
// UX-17 AC36: 답 아래 한 묶음(bg 바탕 + 이름)으로 보인다. bg-bg라 안의 보조 버튼은 흰 바탕이 된다.
// 답 본문의 [k]는 CODE 출처의 k번째라 CODE만 번호를 단다.
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { bulkAddReviewPlans } from '@/api/reviewPlans'
import { fetchConceptNote, saveConceptNote } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import { lineLabel } from '@/utils/interviewFormat'
import BaseButton from '@/components/common/BaseButton.vue'
import FilePath from '@/components/analysis/FilePath.vue'

const props = defineProps({
  /** CodeQuestionResponse 한 턴 ({ question, answer, citations }) */
  turn: { type: Object, required: true },
  /** 복습·메모 버튼을 보일지 (로그인한 회원만) */
  actions: { type: Boolean, default: true },
})
const emit = defineEmits(['open-code'])

/** 카드 메모 서버 상한 (ConceptNoteService) */
const NOTE_MAX = 2000

const code = computed(() => props.turn.citations.filter((c) => (c.kind ?? 'CODE') === 'CODE'))
const cards = computed(() => props.turn.citations.filter((c) => c.kind === 'CARD'))
const others = computed(() =>
  props.turn.citations.filter((c) => c.kind === 'NCS' || c.kind === 'RECORD'),
)

/** 묶음의 이름: 코드만이면 "근거", 카드·NCS·기록이 섞이면 관련 자료까지 */
const title = computed(() =>
  cards.value.length || others.value.length ? '근거와 관련 자료' : '근거',
)

const reviewBusy = ref(false)
const reviewDone = ref('')
const noteBusy = ref(false)
const noteDone = ref('')
const actionError = ref('')

async function addReview() {
  reviewBusy.value = true
  actionError.value = ''
  try {
    const { results } = await bulkAddReviewPlans(cards.value.map((c) => c.conceptId))
    reviewDone.value = reviewMessage(results)
  } catch (e) {
    actionError.value = errorMessage(e)
  } finally {
    reviewBusy.value = false
  }
}

/** 복습 담기 결과 문구 (ADDED·ALREADY_PLANNED·NOT_PUBLISHED를 나눠 센다) */
function reviewMessage(results) {
  const count = (action) => results.filter((r) => r.action === action).length
  const parts = []
  if (count('ADDED')) parts.push(`복습에 ${count('ADDED')}장 넣었어요.`)
  if (count('ALREADY_PLANNED'))
    parts.push(`${count('ALREADY_PLANNED')}장은 이미 복습 계획에 있어요.`)
  if (count('NOT_PUBLISHED'))
    parts.push(`${count('NOT_PUBLISHED')}장은 아직 공개 전이라 넣지 못했어요.`)
  return parts.join(' ')
}

/** 질문·답 요약 한 덩어리 (답은 앞 300자) */
function summary() {
  const answer = props.turn.answer.replace(/\s+/g, ' ').trim()
  const short = answer.length > 300 ? `${answer.slice(0, 300)}…` : answer
  return `[AI에게 물은 것] ${props.turn.question}\n→ ${short}`
}

async function saveNote() {
  noteBusy.value = true
  actionError.value = ''
  try {
    let full = 0
    for (const card of cards.value) {
      const saved = await inNoteQueue(card.conceptId, async () => {
        const { content } = await fetchConceptNote(card.conceptId)
        const next = content ? `${content}\n\n${summary()}` : summary()
        // 메모 상한을 넘으면 붙인 요약이 잘려 사라지므로 저장하지 않고 알린다 (계약 검사)
        if (next.length > NOTE_MAX) return false
        await saveConceptNote(card.conceptId, next)
        return true
      })
      if (!saved) full += 1
    }
    noteDone.value =
      full === 0
        ? '카드 내 메모에 저장했어요.'
        : full === cards.value.length
          ? `카드 내 메모가 ${NOTE_MAX}자를 넘어 저장하지 못했어요. 카드 화면에서 메모를 줄여 주세요.`
          : `${full}장은 메모가 ${NOTE_MAX}자를 넘어 저장하지 못했어요.`
  } catch (e) {
    actionError.value = errorMessage(e)
  } finally {
    noteBusy.value = false
  }
}
</script>

<template>
  <section
    v-if="turn.citations.length"
    class="flex min-w-0 flex-col gap-3 rounded-sm bg-bg p-4 text-sm"
    :aria-label="title"
    data-citations
    data-role="answer-sources"
  >
    <h3 class="m-0 text-sm font-bold">{{ title }}</h3>
    <ul v-if="code.length" class="m-0 flex list-none flex-wrap gap-2 ps-0">
      <li v-for="(citation, i) in code" :key="`code-${i}`">
        <button
          type="button"
          class="min-h-11 rounded-sm bg-surface-2 px-3 py-1 text-start font-mono text-sm wrap-anywhere text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
          data-action="open-citation"
          @click="emit('open-code', citation)"
        >
          [{{ i + 1 }}] <FilePath :path="citation.path" />:{{ lineLabel(citation) }}
        </button>
      </li>
    </ul>
    <ul
      v-if="cards.length || others.length"
      class="m-0 flex list-none flex-wrap items-center gap-2 ps-0"
    >
      <li v-for="card in cards" :key="`card-${card.conceptId}`" data-kind="CARD">
        <RouterLink
          :to="`/concepts/${card.conceptId}`"
          class="inline-flex min-h-11 items-center rounded-sm bg-surface-2 px-3 text-sm text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
        >
          개념 카드 · {{ card.ref }}
        </RouterLink>
      </li>
      <li
        v-for="(item, i) in others"
        :key="`other-${i}`"
        class="px-1 text-sm text-text-muted"
        :data-kind="item.kind"
      >
        {{ item.kind === 'NCS' ? `NCS · ${item.ref}` : item.ref }}
      </li>
    </ul>
    <div v-if="actions && cards.length" class="flex flex-wrap items-center gap-2">
      <BaseButton
        size="sm"
        variant="secondary"
        :loading="reviewBusy"
        :disabled="!!reviewDone"
        data-action="add-review"
        @click="addReview"
      >
        복습에 넣기
      </BaseButton>
      <BaseButton
        size="sm"
        variant="secondary"
        :loading="noteBusy"
        :disabled="!!noteDone"
        data-action="save-note"
        @click="saveNote"
      >
        카드로 저장
      </BaseButton>
      <p v-if="reviewDone || noteDone" class="m-0 text-sm text-text-muted" role="status">
        {{ [reviewDone, noteDone].filter(Boolean).join(' ') }}
      </p>
    </div>
    <p v-if="actionError" class="m-0 text-sm text-danger" role="alert">{{ actionError }}</p>
  </section>
</template>
