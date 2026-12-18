<script setup>
// 면접 질문 하나 (I-1a AC13). 스스로 답해 본 뒤 "핵심 포인트 보기"를 눌러 포인트를 펼친다.
// 근거 칩은 파일 탭의 그 줄들(?tab=files&file=..&lines=12-30)로, 카드 칩은 카드 상세로 간다.
// 포인트 아래에 내 답 쓰기·AI 피드백(I-1b)이 붙는다. 프로젝트 면접 화면(I-1b AC17)에서도 근거가 분석 파일 탭으로 가게
// analysisId를 받아 분석 상세 경로로 보낸다.
// NU-3 AC27: `collapsible`이면 머리 줄이 펼치기 버튼이고, 접히면 번호·분류·질문 첫 줄·답 상태 모양(■◧□–)만 보인다.
// 접혀도 본문은 v-show로 남겨 답 칸의 초안·피드백 조회·답 수 알림이 그대로 이어진다.
// NU-3 AC28: 근거는 `파일이름:a–b`(전체 경로는 title), 근거 층 막대(LayerStack, 근거 파일이 있는 층에만 파일)와 범례 한 줄.
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import EvidenceLinks from '@/components/interview/EvidenceLinks.vue'
import InterviewAnswerBox from '@/components/interview/InterviewAnswerBox.vue'
import LayerStack, { STACK_LAYERS } from '@/components/replay/LayerStack.vue'
import { answerState, answerStateKey } from '@/components/interview/answerState'
import { evidenceLayers } from '@/components/interview/evidenceLayers'
import { categoryLabel } from '@/utils/interviewFormat'

const props = defineProps({
  question: { type: Object, required: true },
  analysisId: { type: Number, required: true },
  // 이슈 460: 다시 만드는 중·실패한 뒤의 이전 묶음, 보관한 지난 묶음은 읽기만 (답 쓰기 없음)
  readonly: { type: Boolean, default: false },
  // UC-5 D3: 화면에 보일 번호 (묶음마다 1부터). 없으면 question.no
  number: { type: Number, default: null },
  // NU-2 AC4: 목록 위 남은 피드백 줄 id (InterviewAnswerBox noteId)
  noteId: { type: String, default: null },
  // NU-3 AC27: 한 줄로 접을 수 있는 카드인가, 처음에 펼쳐 둘지
  collapsible: { type: Boolean, default: false },
  defaultOpen: { type: Boolean, default: true },
})

const emit = defineEmits(['answers-change'])

const open = ref(false)
const pointsId = `interview-points-${props.question.id}`
const bodyId = `interview-question-${props.question.id}`

const expanded = ref(!props.collapsible || props.defaultOpen)
const firstLine = computed(() => String(props.question.question ?? '').split('\n')[0])

// 답 칸이 알려 주는 상태 (처음은 받은 답 목록으로)
const stateKey = ref(answerStateKey(props.question.answers ?? []))
const state = computed(() => answerState(stateKey.value))

const layers = computed(() => evidenceLayers(props.question.evidence ?? []))
const showStack = computed(() => layers.value.steps.some((s) => STACK_LAYERS.includes(s.layer)))

function onAnswersChange(value) {
  emit('answers-change', value)
}
</script>

<template>
  <article
    class="flex min-w-0 flex-col gap-3 rounded-md border border-border bg-surface p-4"
    :data-question="question.no"
  >
    <h4 v-if="collapsible" class="text-base font-semibold">
      <button
        type="button"
        class="flex w-full min-w-0 flex-wrap items-baseline gap-x-2 gap-y-1 rounded-sm text-start focus-visible:outline-2 focus-visible:outline-primary"
        :aria-expanded="expanded ? 'true' : 'false'"
        :aria-controls="bodyId"
        data-action="toggle-question"
        @click="expanded = !expanded"
      >
        <span class="shrink-0 font-num text-primary">Q{{ number ?? question.no }}</span>
        <span class="shrink-0 text-sm font-normal text-text-muted">{{
          categoryLabel(question.category)
        }}</span>
        <span
          class="min-w-0 flex-1 wrap-anywhere"
          :class="expanded ? '' : 'truncate'"
          data-part="question-text"
          >{{ expanded ? question.question : firstLine }}</span
        >
        <span class="shrink-0 text-sm font-normal text-text-muted" :data-answer-state="stateKey"
          ><span aria-hidden="true" class="me-1 font-num">{{ state.shape }}</span
          >{{ state.label }}</span
        >
      </button>
    </h4>
    <h4 v-else class="flex gap-2 text-base font-semibold">
      <span class="shrink-0 text-primary">Q{{ number ?? question.no }}.</span>
      <span class="min-w-0 wrap-anywhere">{{ question.question }}</span>
    </h4>

    <div
      v-show="expanded"
      :id="bodyId"
      class="flex min-w-0 flex-col gap-3"
      data-part="question-body"
    >
      <EvidenceLinks :evidence="question.evidence" :analysis-id="analysisId" mark short />

      <div
        v-if="expanded && layers.steps.length"
        class="flex flex-col gap-2"
        data-section="evidence-layers"
      >
        <LayerStack v-if="showStack" :steps="layers.steps" class="max-w-sm" />
        <p class="text-sm text-text-muted" data-role="layer-legend">{{ layers.legend }}</p>
      </div>

      <div v-if="question.concepts.length" class="flex flex-wrap items-center gap-2">
        <span class="text-sm text-text-muted">관련 카드</span>
        <RouterLink
          v-for="concept in question.concepts"
          :key="concept.id"
          :to="{ name: 'concept-detail', params: { id: concept.id } }"
          class="rounded-full bg-primary-soft px-2 py-0.5 text-xs font-semibold text-primary no-underline"
          :data-concept="concept.id"
        >
          {{ concept.name }}
        </RouterLink>
      </div>

      <div class="flex flex-col items-start gap-2">
        <BaseButton
          variant="ghost"
          size="sm"
          :aria-expanded="open ? 'true' : 'false'"
          :aria-controls="pointsId"
          data-action="toggle-points"
          @click="open = !open"
        >
          {{ open ? '핵심 포인트 접기' : '핵심 포인트 보기' }}
        </BaseButton>
        <ul
          v-if="open"
          :id="pointsId"
          class="flex flex-col gap-1 self-stretch rounded-sm bg-bg px-4 py-3 ps-8"
          data-points
        >
          <li v-for="(point, index) in question.keyPoints" :key="index" class="wrap-anywhere">
            {{ point }}
          </li>
        </ul>
      </div>

      <InterviewAnswerBox
        :question="question"
        :readonly="readonly"
        :note-id="noteId"
        @change="onAnswersChange"
        @state="stateKey = $event"
      />
    </div>
  </article>
</template>
