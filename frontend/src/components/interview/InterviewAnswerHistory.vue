<script setup>
import { isOriginalAnswer } from '@/components/interview/interviewFlow'
// 질문 하나의 이전 답 (I-1b AC13). "이전 답 n개"를 누르면 최신순으로 펼치고, 답을 누르면 그 피드백을 보인다.
// WP-9 AC39(I6): 답마다 "버전 n"(꼬리 답은 "꼬리 답 버전 n")·걸린 시간. 원래 질문의 답이 2개 이상이면 "버전 비교"에서
// 두 버전을 골라 나란히 본다: 글·등급·걸린 시간과 짚은 포인트 변화("새로 짚음 2번 · 놓침 3번").
import { computed, ref } from 'vue'
import { attemptTime } from '@/utils/quizFormat'
import { elapsedLabel, gradeLabel, pointChange } from '@/utils/interviewFormat'
import BaseButton from '@/components/common/BaseButton.vue'
import InterviewFeedback from '@/components/interview/InterviewFeedback.vue'
import AnswerMatch from '@/components/interview/AnswerMatch.vue'

const props = defineProps({
  /** 최신 답을 뺀 이전 답 (최신순) */
  answers: { type: Array, required: true },
  keyPoints: { type: Array, required: true },
  /** 최신 답까지 모든 답 (버전 비교용, 최신순) */
  allAnswers: { type: Array, default: () => [] },
  /** FR-1e AC54·AC56: 이전 답에도 주장별 대조·항목 점수를 보인다 (Codex 리뷰). 없으면 대조를 그리지 않는다 */
  question: { type: Object, default: null },
  analysisId: { type: Number, default: null },
})

const open = ref(false)

// 버전 비교: 원래 질문의 답만 (꼬리 답은 다른 질문이라 섞지 않는다), 버전 오름차순
const versions = computed(() =>
  props.allAnswers.filter(isOriginalAnswer).sort((a, b) => a.version - b.version),
)
const compareOpen = ref(false)
const leftId = ref(null)
const rightId = ref(null)

function openCompare() {
  compareOpen.value = !compareOpen.value
  if (compareOpen.value && leftId.value == null) {
    const list = versions.value
    leftId.value = list.at(-2)?.id ?? null
    rightId.value = list.at(-1)?.id ?? null
  }
}

const compared = computed(() => {
  const picked = [...new Set([leftId.value, rightId.value])]
    .map((id) => versions.value.find((a) => a.id === id))
    .filter(Boolean)
  return picked.sort((a, b) => a.version - b.version)
})

const changeLabel = computed(() => {
  if (compared.value.length < 2) return ''
  const [before, after] = compared.value
  // 두 버전 모두 피드백이 끝났을 때만 센다. 없는 피드백을 빈 포인트로 보면 전부 놓침·새로 짚음이 된다 (Codex 리뷰)
  const notDone = compared.value.find((a) => a.status !== 'DONE' || !a.feedback)
  if (notDone) {
    return notDone.status === 'FAILED'
      ? `${versionLabel(notDone)} 피드백을 받지 못해 포인트 변화를 볼 수 없어요`
      : `${versionLabel(notDone)} 피드백을 기다리는 중이라 포인트 변화를 아직 볼 수 없어요`
  }
  const { gained, lost } = pointChange(before.feedback, after.feedback)
  const parts = []
  if (gained.length) parts.push(`새로 짚음 ${gained.join(', ')}번`)
  if (lost.length) parts.push(`놓침 ${lost.join(', ')}번`)
  return parts.length ? parts.join(' · ') : '짚은 포인트 변화 없음'
})

function versionLabel(answer) {
  return isOriginalAnswer(answer) ? `버전 ${answer.version}` : `꼬리 답 버전 ${answer.version}`
}
const selected = ref(null)

function toggle(id) {
  selected.value = selected.value === id ? null : id
}

function statusLabel(answer) {
  if (answer.status === 'DONE' && answer.feedback) return gradeLabel(answer.feedback.grade)
  if (answer.status === 'FAILED') return '피드백 실패'
  return '만드는 중'
}
</script>

<template>
  <div class="flex flex-wrap items-start gap-2 border-t border-border pt-3" data-section="history">
    <BaseButton
      variant="ghost"
      size="sm"
      :aria-expanded="open ? 'true' : 'false'"
      data-action="toggle-history"
      @click="open = !open"
    >
      {{ open ? '이전 답 접기' : `이전 답 ${answers.length}개` }}
    </BaseButton>
    <BaseButton
      v-if="versions.length >= 2"
      variant="ghost"
      size="sm"
      :aria-expanded="compareOpen ? 'true' : 'false'"
      data-action="toggle-compare"
      @click="openCompare"
    >
      {{ compareOpen ? '버전 비교 닫기' : '버전 비교' }}
    </BaseButton>
    <section v-if="compareOpen" class="flex w-full flex-col gap-2" data-section="compare">
      <div class="flex flex-wrap items-center gap-2 text-sm">
        <label :for="`compare-left-${versions[0].questionId}`">비교할 버전</label>
        <select
          :id="`compare-left-${versions[0].questionId}`"
          v-model="leftId"
          class="min-h-11 rounded-sm border-2 border-border-input bg-bg px-3 focus-visible:outline-2 focus-visible:outline-primary"
          data-input="compare-left"
        >
          <option v-for="a in versions" :key="a.id" :value="a.id">버전 {{ a.version }}</option>
        </select>
        <span aria-hidden="true">↔</span>
        <select
          v-model="rightId"
          aria-label="비교할 다른 버전"
          class="min-h-11 rounded-sm border-2 border-border-input bg-bg px-3 focus-visible:outline-2 focus-visible:outline-primary"
          data-input="compare-right"
        >
          <option v-for="a in versions" :key="a.id" :value="a.id">버전 {{ a.version }}</option>
        </select>
      </div>
      <p v-if="compared.length === 2" class="text-sm font-semibold" data-compare-change>
        {{ changeLabel }}
      </p>
      <p v-else class="text-sm text-text-muted" data-compare-same>
        서로 다른 두 버전을 골라 주세요.
      </p>
      <div class="grid gap-2 sm:grid-cols-2">
        <div
          v-for="a in compared"
          :key="a.id"
          class="flex min-w-0 flex-col gap-1 border-t border-border pt-2"
          :data-compare-version="a.version"
        >
          <span class="flex flex-wrap gap-2 text-sm text-text-muted">
            <span class="font-semibold">버전 {{ a.version }}</span>
            <span>{{ statusLabel(a) }}</span>
            <span v-if="a.elapsedSeconds != null">{{ elapsedLabel(a.elapsedSeconds) }}</span>
          </span>
          <p class="wrap-anywhere text-sm">{{ a.answer }}</p>
        </div>
      </div>
    </section>
    <ul v-if="open" class="flex w-full list-none flex-col gap-2 ps-0" data-history>
      <li
        v-for="answer in answers"
        :key="answer.id"
        class="flex flex-col gap-3 rounded-sm border-2 border-border px-5 py-3"
        :data-history-answer="answer.id"
      >
        <button
          type="button"
          class="flex min-h-11 w-full flex-col items-start justify-center gap-1 rounded-sm text-start focus-visible:outline-2 focus-visible:outline-primary"
          :aria-expanded="selected === answer.id ? 'true' : 'false'"
          data-action="select-history"
          @click="toggle(answer.id)"
        >
          <span class="flex flex-wrap gap-2 text-sm text-text-muted">
            <span class="font-semibold" data-version>{{ versionLabel(answer) }}</span>
            <span>{{ attemptTime(answer.createdAt) }}</span>
            <span v-if="answer.elapsedSeconds != null" data-elapsed>{{
              elapsedLabel(answer.elapsedSeconds)
            }}</span>
            <span class="font-semibold">{{ statusLabel(answer) }}</span>
          </span>
          <span class="line-clamp-2 wrap-anywhere text-sm">{{ answer.answer }}</span>
        </button>
        <template v-if="selected === answer.id">
          <InterviewFeedback
            v-if="answer.status === 'DONE' && answer.feedback"
            :feedback="answer.feedback"
            :key-points="
              !isOriginalAnswer(answer) && answer.followUpKeyPoints
                ? answer.followUpKeyPoints
                : keyPoints
            "
          />
          <p v-else-if="answer.status === 'FAILED'" class="text-sm text-danger">
            {{ answer.errorMessage }}
          </p>
          <AnswerMatch
            v-if="question && answer.status === 'DONE' && (answer.claims || answer.rubric)"
            :answer="answer"
            :question="question"
            :analysis-id="analysisId"
            readonly
          />
        </template>
      </li>
    </ul>
  </div>
</template>
