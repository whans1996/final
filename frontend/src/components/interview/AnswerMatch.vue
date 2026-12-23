<script setup>
import { roomLink } from '@/utils/codeLink'
// 답변↔코드 대조와 항목 점수 (FR-1e AC54·AC56·AC57·AC64).
// 주장마다 "근거 있음 파일:줄"(누르면 지도 방 그 줄) / "코드에서 못 찾음" / "코드와 다를 수 있음"과 이유를 보인다.
// 항목 막대는 근거 일치·왜·트레이드오프·전달력(음성 답만) 0~5와 100점 합계. 표시는 숫자와 글자를 함께 둔다(색만으로 구분하지 않음).
// 꼬리 질문이 코드에서 나왔으면 그 근거 줄을 보인다(답하기 버튼은 InterviewFeedback이 그대로 쓴다).
// 합계가 40점 밑이면 막힌 답이라 "이 흐름 다시 배우기"(배우기 방 그 단원)·"복습에 넣기"(질문의 관련 카드)를 보인다.
import { computed, ref } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ConsistencyMark from '@/components/coverletter/ConsistencyMark.vue'
import EvidenceLinks from '@/components/interview/EvidenceLinks.vue'
import { consistencyDef } from '@/utils/coverLetterConsistency'
import { bulkAddReviewPlans } from '@/api/reviewPlans'
import { lineLabel } from '@/utils/interviewFormat'
import InlineCode from '@/components/common/InlineCode.vue'

const props = defineProps({
  /** DONE 답 (claims·rubric·feedback.followUpEvidence) */
  answer: { type: Object, required: true },
  /** 면접 질문 (concepts·flowUnitId) */
  question: { type: Object, required: true },
  /** 근거 칩을 지도 방으로 잇는다. 없으면 파일:줄 글자만 */
  analysisId: { type: Number, default: null },
  /** 지난 묶음이면 버튼 없이 기록만 */
  readonly: { type: Boolean, default: false },
})

/** 합계가 이 값보다 작으면 막힌 답 (BE AnswerRubric.STUCK_BELOW) */
const STUCK_BELOW = 40

const VERDICTS = {
  SUPPORTED: { label: '근거 있음', mark: '○', tone: 'text-ok', box: 'bg-success-soft' },
  NOT_FOUND: { label: '코드에서 못 찾음', mark: '?', tone: 'text-text', box: 'bg-code-bg' },
  CONTRADICTED: {
    label: '코드와 다를 수 있음',
    mark: '✕',
    tone: 'text-pen',
    box: 'bg-danger-soft',
  },
}

const rubric = computed(() => props.answer.rubric)
// FR-1f AC68: 자소서 질문이면 답이 자소서 문장과 같은 이야기인지 (그 밖의 질문은 null)
const consistency = computed(() => consistencyDef(rubric.value?.consistency))
const claims = computed(() => props.answer.claims ?? [])
const followUpEvidence = computed(() => props.answer.feedback?.followUpEvidence ?? null)

const items = computed(() => {
  const r = rubric.value
  if (!r) return []
  const list = [
    { key: 'evidence', label: '근거 일치', value: r.evidence },
    { key: 'why', label: '왜', value: r.why, tip: r.whyTip },
    { key: 'tradeoff', label: '트레이드오프', value: r.tradeoff, tip: r.tradeoffTip },
    { key: 'delivery', label: '전달력', value: r.delivery },
  ]
  return list.filter((item) => item.value !== null && item.value !== undefined)
})

const stuck = computed(() => rubric.value && rubric.value.total < STUCK_BELOW)
const conceptIds = computed(() => (props.question.concepts ?? []).map((c) => c.id))
// spec 0.1절: 방 주소는 FR-1a의 roomLink로 만든다 (배우기 방 그 단원)
const learnTo = computed(() => {
  const unit = props.question.flowUnitId
  if (!props.analysisId || unit == null) return null
  return roomLink(props.analysisId, 'LEARN', { unitId: unit })
})

const adding = ref(false)
const added = ref(false)
const addError = ref('')
async function addReview() {
  adding.value = true
  addError.value = ''
  try {
    await bulkAddReviewPlans(conceptIds.value)
    added.value = true
  } catch {
    addError.value = '복습에 넣지 못했어요. 잠시 뒤 다시 시도해 주세요.'
  } finally {
    adding.value = false
  }
}

const percent = (value) => `${Math.round((value / 5) * 100)}%`
const score = (value) => (Number.isInteger(value) ? String(value) : value.toFixed(1))
</script>

<template>
  <section v-if="rubric || claims.length" class="flex flex-col gap-6" data-section="answer-match">
    <!-- UX-18: 왼쪽 내 말, 오른쪽 내 코드. 근거가 있으면 그 줄을 함께 보인다 -->
    <div v-if="claims.length" class="flex flex-col gap-3" data-section="claims">
      <h5 class="text-base font-bold">내 말 ↔ 내 코드</h5>
      <ul class="m-0 flex list-none flex-col gap-3 p-0">
        <li
          v-for="(claim, index) in claims"
          :key="index"
          class="grid min-w-0 gap-x-5 gap-y-3 rounded-sm p-4 sm:grid-cols-[minmax(0,4fr)_minmax(0,6fr)]"
          :class="VERDICTS[claim.verdict].box"
          :data-claim="index + 1"
          :data-verdict="claim.verdict"
        >
          <div class="flex min-w-0 flex-col gap-1">
            <span class="text-sm font-bold text-text-muted">내 말</span>
            <p class="m-0 text-[17px] leading-relaxed font-semibold wrap-anywhere">
              “{{ claim.text }}”
            </p>
          </div>
          <div class="flex min-w-0 flex-col gap-2">
            <p class="m-0 text-base" :class="VERDICTS[claim.verdict].tone">
              <span class="me-1.5 font-num font-black" aria-hidden="true">{{
                VERDICTS[claim.verdict].mark
              }}</span><span class="font-bold" data-role="verdict">{{
                VERDICTS[claim.verdict].label
              }}</span>
            </p>
            <template v-if="claim.evidence">
              <EvidenceLinks
                v-if="analysisId"
                :evidence="[claim.evidence]"
                :analysis-id="analysisId"
                :panel="!readonly"
                :code-lines="2"
                short
              />
              <span v-else class="font-mono text-sm" data-role="evidence-text"
                >{{ claim.evidence.path }}:{{ lineLabel(claim.evidence) }}</span
              >
            </template>
            <span class="text-[15px] wrap-anywhere"><InlineCode :text="claim.reason" /></span>
          </div>
        </li>
      </ul>
    </div>

    <div v-if="rubric" class="flex flex-col gap-3" data-section="rubric">
      <h5 class="flex items-baseline justify-between gap-2 text-base font-bold">
        항목 점수
        <span class="font-num text-xl font-black" data-role="total"
          >{{ rubric.total }}<span class="text-sm font-normal text-text-muted">/100</span></span
        >
      </h5>
      <ul class="m-0 grid list-none gap-x-8 gap-y-3 p-0 sm:grid-cols-2">
        <li
          v-for="item in items"
          :key="item.key"
          class="grid grid-cols-[1fr_auto] content-start items-center gap-x-2 gap-y-1 text-[15px]"
          :data-rubric="item.key"
        >
          <span class="font-semibold">{{ item.label }}</span>
          <span class="text-end font-num text-text-muted">{{ score(item.value) }}/5</span>
          <span
            class="col-span-2 h-2.5 overflow-hidden rounded-full bg-(--road-next)"
            role="meter"
            aria-valuemin="0"
            aria-valuemax="5"
            :aria-valuenow="item.value"
            :aria-label="`${item.label} ${score(item.value)}점 (5점 만점)`"
            ><span class="block h-full rounded-full bg-way" :style="{ width: percent(item.value) }"
          /></span>
          <span
            v-if="item.tip"
            class="col-span-2 wrap-anywhere text-sm text-text-muted"
            data-role="rubric-tip"
            >{{ item.tip }}</span
          >
        </li>
      </ul>
      <p
        v-if="consistency"
        class="m-0 flex flex-wrap items-center gap-2 text-sm"
        data-role="consistency"
        :data-consistency="rubric.consistency"
      >
        <span class="text-text-muted">자소서와 견주면</span>
        <ConsistencyMark :value="rubric.consistency" />
      </p>
    </div>

    <div
      v-if="followUpEvidence"
      class="flex flex-col gap-1 text-sm"
      data-section="follow-up-evidence"
    >
      <span class="text-text-muted">꼬리 질문은 이 코드에서 나왔어요</span>
      <EvidenceLinks
        v-if="analysisId"
        :evidence="[followUpEvidence]"
        :analysis-id="analysisId"
        short
      />
      <span v-else class="font-mono text-sm"
        >{{ followUpEvidence.path }}:{{ lineLabel(followUpEvidence) }}</span
      >
    </div>

    <div v-if="stuck && !readonly" class="flex flex-col gap-2" data-section="stuck">
      <p class="m-0">아직 막히는 부분이 있어요. 흐름을 다시 보고 복습에 넣어 두세요.</p>
      <div class="flex flex-wrap gap-2">
        <BaseButton
          v-if="learnTo"
          :to="learnTo"
          variant="secondary"
          size="sm"
          data-action="relearn"
        >
          이 흐름 다시 배우기
        </BaseButton>
        <BaseButton
          v-if="conceptIds.length"
          variant="secondary"
          size="sm"
          :loading="adding"
          :disabled="added"
          data-action="add-review"
          @click="addReview"
        >
          {{ added ? '복습에 넣었어요' : '복습에 넣기' }}
        </BaseButton>
      </div>
      <p v-if="addError" class="text-sm text-danger" role="alert" data-error="add-review">
        {{ addError }}
      </p>
    </div>
  </section>
</template>
