<script setup>
// 자소서 검증 결과 (WP-9 AC25·AC26). 위에 라벨별 개수 요약, 문장 목록(왼쪽)과 고른 문장의 근거 패널(1024 이상은 오른쪽, 그 미만은 아래),
// 아래에 예상 면접 질문(L2)·자소서에 없는 강점(L4)·희망 직무와 맞춰 보기(L6), 맨 위에 "면접 전 복습에 추가"(L5, AC37).
// 문장은 누르거나 ↑↓(useHotkeys)로 고른다. 처음에는 1번 문장.
// FR-1f AC67·AC69: 그 아래 "자소서 ↔ 코드 ↔ 면접 답변"(CoverLetterInterview, 질문 만들기 + 3방향 표).
import { computed, ref, watch } from 'vue'
import { addCoverLetterReview } from '@/api/coverLetters'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import CoverLetterJobMatch from '@/components/coverletter/CoverLetterJobMatch.vue'
import { useHotkeys } from '@/composables/useHotkeys'
import { LABEL_ORDER, countLabels, labelDef } from '@/utils/coverLetterLabels'
import CoverLetterEvidencePanel from '@/components/coverletter/CoverLetterEvidencePanel.vue'
import CoverLetterInterview from '@/components/coverletter/CoverLetterInterview.vue'
import CoverLetterQuestions from '@/components/coverletter/CoverLetterQuestions.vue'
import CoverLetterSentence from '@/components/coverletter/CoverLetterSentence.vue'
import CoverLetterStrengths from '@/components/coverletter/CoverLetterStrengths.vue'
import EvidenceMark from '@/components/common/EvidenceMark.vue'

const props = defineProps({
  check: { type: Object, required: true },
})

const sentences = computed(() => props.check.sentences ?? [])
const counts = computed(() => countLabels(sentences.value))
const selectedNo = ref(sentences.value[0]?.no ?? null)

watch(
  () => props.check.id,
  () => {
    selectedNo.value = sentences.value[0]?.no ?? null
    reviewMessage.value = ''
    reviewError.value = ''
  },
)

// 면접 전 복습에 추가 (AC37). 다시 눌러도 이미 넣은 카드는 skipped로 온다
const reviewing = ref(false)
const reviewMessage = ref('')
const reviewError = ref('')

async function addReview() {
  reviewing.value = true
  reviewError.value = ''
  try {
    const { added, skipped } = await addCoverLetterReview(props.check.id)
    if (added === 0 && skipped === 0) {
      reviewMessage.value = '복습에 넣을 카드가 없어요.'
    } else {
      const parts = []
      if (added > 0) parts.push(`카드 ${added}개를 내일부터 복습해요.`)
      if (skipped > 0) parts.push(`${skipped}개는 이미 복습 중이에요.`)
      reviewMessage.value = parts.join(' ')
    }
  } catch (error) {
    reviewMessage.value = ''
    reviewError.value = errorMessage(error)
  } finally {
    reviewing.value = false
  }
}

const selected = computed(() => sentences.value.find((s) => s.no === selectedNo.value) ?? null)
const selectedQuestions = computed(() =>
  (props.check.questions ?? []).filter((q) => q.sentenceNo === selectedNo.value),
)

function move(step) {
  const index = sentences.value.findIndex((s) => s.no === selectedNo.value)
  const next = sentences.value[Math.min(Math.max(index + step, 0), sentences.value.length - 1)]
  if (next) selectedNo.value = next.no
}

function select(no) {
  if (sentences.value.some((s) => s.no === no)) selectedNo.value = no
}

useHotkeys({ ArrowDown: () => move(1), ArrowUp: () => move(-1) }, { label: '이전·다음 문장' })
</script>

<template>
  <div class="flex flex-col gap-6" data-state="done">
    <div class="flex flex-wrap items-center gap-3" data-section="review">
      <slot name="actions" />
      <BaseButton
        variant="secondary"
        size="sm"
        :loading="reviewing"
        data-action="add-review"
        @click="addReview"
      >
        면접 전 복습에 추가
      </BaseButton>
      <p v-if="reviewMessage" class="m-0 text-sm text-success" role="status" data-message="review">
        {{ reviewMessage }}
      </p>
      <p v-if="reviewError" class="m-0 text-sm text-danger" role="alert" data-error="review">
        {{ reviewError }}
      </p>
    </div>

    <p
      class="m-0 flex flex-wrap items-baseline gap-x-4 gap-y-1"
      aria-label="라벨별 문장 수"
      data-section="label-summary"
    >
      <EvidenceMark
        v-for="label in LABEL_ORDER"
        :key="label"
        :kind="labelDef(label).kind"
        :label="`${labelDef(label).label} ${counts[label]}`"
      />
    </p>

    <div class="grid grid-cols-1 items-start gap-5 lg:grid-cols-[minmax(0,3fr)_minmax(0,2fr)]">
      <ol
        class="m-0 flex list-none flex-col gap-2 rounded-md bg-surface p-2 sm:p-3"
        aria-label="자소서 문장"
      >
        <CoverLetterSentence
          v-for="s in sentences"
          :key="s.no"
          :sentence="s"
          :selected="s.no === selectedNo"
          @select="select"
        />
      </ol>
      <div class="lg:sticky lg:top-20 lg:self-start">
        <CoverLetterEvidencePanel
          v-if="selected"
          :sentence="selected"
          :questions="selectedQuestions"
          :analysis-id="check.analysisId"
        />
      </div>
    </div>

    <CoverLetterInterview :key="check.id" :check="check" />
    <CoverLetterQuestions :questions="check.questions ?? []" @goto="select" />
    <CoverLetterStrengths
      :strengths="check.missingStrengths ?? []"
      :analysis-id="check.analysisId"
    />
    <CoverLetterJobMatch :job-match="check.jobMatch" />
  </div>
</template>
