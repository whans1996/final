<script setup>
// 코드 Q&A 답 하나의 출처 (WP-11 AC30, 종류는 FR-1c AC29·AC30). CODE는 `path:L12-30` 버튼(누르면 open-code), CARD는 카드 화면 링크,
// NCS·RECORD는 이름표. 카드 출처가 있으면 "복습에 넣기"(AC35, 기존 복습 담기 API)와 "카드로 저장"(AC36, 카드 내 메모 뒤에 질문·답 요약을 붙임)을 보인다.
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
    const added = results.filter((r) => r.action === 'ADDED').length
    reviewDone.value = added > 0 ? `복습에 ${added}장 넣었어요.` : '이미 복습 계획에 있는 카드예요.'
  } catch (e) {
    actionError.value = errorMessage(e)
  } finally {
    reviewBusy.value = false
  }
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
    for (const card of cards.value) {
      const { content } = await fetchConceptNote(card.conceptId)
      const next = content ? `${content}\n\n${summary()}` : summary()
      await saveConceptNote(card.conceptId, next.slice(0, NOTE_MAX))
    }
    noteDone.value = '카드 내 메모에 저장했어요.'
  } catch (e) {
    actionError.value = errorMessage(e)
  } finally {
    noteBusy.value = false
  }
}
</script>

<template>
  <div v-if="turn.citations.length" class="flex flex-col gap-2" data-citations>
    <ul v-if="code.length" class="m-0 flex list-none flex-wrap gap-2 ps-0">
      <li v-for="(citation, i) in code" :key="`code-${i}`">
        <button
          type="button"
          class="rounded-sm border border-border px-2 py-0.5 text-start font-mono text-xs wrap-anywhere hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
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
          class="rounded-sm border border-border px-2 py-0.5 text-xs text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
        >
          개념 카드 · {{ card.ref }}
        </RouterLink>
      </li>
      <li
        v-for="(item, i) in others"
        :key="`other-${i}`"
        class="rounded-sm bg-surface-2 px-2 py-0.5 text-xs text-text-muted"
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
        variant="ghost"
        :loading="noteBusy"
        :disabled="!!noteDone"
        data-action="save-note"
        @click="saveNote"
      >
        카드로 저장
      </BaseButton>
      <p v-if="reviewDone || noteDone" class="m-0 text-xs text-text-muted" role="status">
        {{ [reviewDone, noteDone].filter(Boolean).join(' ') }}
      </p>
    </div>
    <p v-if="actionError" class="m-0 text-xs text-danger" role="alert">{{ actionError }}</p>
  </div>
</template>
