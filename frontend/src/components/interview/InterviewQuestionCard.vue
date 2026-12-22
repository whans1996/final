<script setup>
// 면접 질문 하나 (I-1a AC13). 스스로 답해 본 뒤 "핵심 포인트 보기"를 눌러 포인트를 펼친다.
// 근거 칩은 파일 탭의 그 줄들(?tab=files&file=..&lines=12-30)로, 카드 칩은 카드 상세로 간다.
// 포인트 아래에 내 답 쓰기·AI 피드백(I-1b)이 붙는다. 프로젝트 면접 화면(I-1b AC17)에서도 근거가 분석 파일 탭으로 가게
// analysisId를 받아 분석 상세 경로로 보낸다.
// NU-3 AC27: `collapsible`이면 머리 줄이 펼치기 버튼이고, 접히면 번호·분류·질문 첫 줄·답 상태 모양(■◧□–)만 보인다.
// 접혀도 본문은 v-show로 남겨 답 칸의 초안·피드백 조회·답 수 알림이 그대로 이어진다.
// NU-3 AC28: 근거는 `파일이름:a–b`(전체 경로는 title). AU-1 AC46: 층 막대 대신 근거 파일 3개까지(이름·줄 범위·"코드 보기").
// AU-1 AC42: 분류는 유형 라벨(설계 이유·문제 해결·기초 개념·개선)이다.
// UX-7 AC87: 채용 공고 키워드 쪽 질문(관련 카드나 질문 글이 키워드와 맞음)은 왼쪽 굵은 선과 "공고 키워드" 표시로 강조한다.
// UX-8 AC37: 흐름 단원 질문(flowUnitId)은 "로그인 흐름 →" 칩이 그 분석의 그 흐름(?flow=)으로 간다.
// FR-1f AC67: 자소서 문장에서 만든 질문(coverLetterId)은 "자소서" 표시를 붙인다.
import StateIcon from '@/components/common/StateIcon.vue'
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { roomLink } from '@/utils/codeLink'
import BaseButton from '@/components/common/BaseButton.vue'
import EvidenceLinks from '@/components/interview/EvidenceLinks.vue'
import InterviewAnswerBox from '@/components/interview/InterviewAnswerBox.vue'
import { answerState, answerStateKey } from '@/components/interview/answerState'
import { typeLabel } from '@/components/interview/interviewFlow'
import { postingKeywordsOf } from '@/components/interview/postingMatch'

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
  // AU-1 AC43: 한 문제씩 보기에서 지금 질문은 접지 않고 펼쳐 둔다
  forceOpen: { type: Boolean, default: false },
  // UX-7 AC87: 채용 공고 키워드 (GET /api/users/me/career-readiness posting.keywords)
  postingKeywords: { type: Array, default: () => [] },
  // UX-8 AC37: 흐름 단원 id → 이름. 흐름 질문(flowUnitId)에 "로그인 흐름" 칩을 붙인다 (없으면 "흐름 보기")
  flowTitles: { type: Object, default: () => ({}) },
  // FR-1f Codex P2: 한 문제씩 보기에서 지금 보이는 질문인가 (숨겨지면 음성 녹음을 취소한다)
  active: { type: Boolean, default: true },
})

const emit = defineEmits(['answers-change'])

const open = ref(false)
const pointsId = `interview-points-${props.question.id}`
const bodyId = `interview-question-${props.question.id}`

const expanded = ref(!props.collapsible || props.defaultOpen)
const matchedKeywords = computed(() => postingKeywordsOf(props.question, props.postingKeywords))
const firstLine = computed(() => String(props.question.question ?? '').split('\n')[0])

// 답 칸이 알려 주는 상태 (처음은 받은 답 목록으로)
const stateKey = ref(answerStateKey(props.question.answers ?? []))
const state = computed(() => answerState(stateKey.value))

const evidence = computed(() => (props.question.evidence ?? []).slice(0, 3))

function onAnswersChange(value) {
  emit('answers-change', value)
}
</script>

<template>
  <article
    class="flex min-w-0 flex-col gap-3 rounded-md border-[1.5px] border-ink bg-surface p-5 shadow-1"
    :class="matchedKeywords.length ? 'border-l-4 border-l-primary' : ''"
    :data-question="question.no"
    :data-posting-match="matchedKeywords.length ? 'true' : null"
  >
    <p
      v-if="matchedKeywords.length"
      class="m-0 text-sm font-semibold text-primary"
      data-role="posting-keyword"
    >
      공고 키워드 · {{ matchedKeywords.join(', ') }}
    </p>
    <!-- FR-1f AC67: 자소서 문장에서 만든 질문 -->
    <span
      v-if="question.coverLetterId != null"
      class="self-start rounded-sm border border-ink bg-lav px-2 py-0.5 text-xs font-semibold text-on-yel"
      :data-cover-letter-chip="question.coverLetterId"
      >자소서{{
        question.coverLetterSentenceNo != null ? ` ${question.coverLetterSentenceNo}번 문장` : ''
      }}</span
    >
    <!-- UX-8 AC37: 흐름 단원 면접 질문은 그 흐름으로 가는 칩 (배우기 방 흐름 하나 /learn/:unitId, #604) -->
    <RouterLink
      v-if="question.flowUnitId != null"
      :to="roomLink(analysisId, 'LEARN', { unitId: question.flowUnitId })"
      class="self-start rounded-sm border border-primary px-2 py-0.5 text-xs font-semibold text-primary no-underline"
      :data-flow-chip="question.flowUnitId"
      >{{
        flowTitles[question.flowUnitId] ? `${flowTitles[question.flowUnitId]} 흐름` : '흐름 보기'
      }}
      →</RouterLink
    >
    <h4 v-if="collapsible && !forceOpen" class="text-base font-semibold">
      <button
        type="button"
        class="flex w-full min-w-0 flex-wrap items-baseline gap-x-2 gap-y-1 rounded-sm text-start focus-visible:outline-2 focus-visible:outline-primary"
        :aria-expanded="expanded ? 'true' : 'false'"
        :aria-controls="bodyId"
        data-action="toggle-question"
        @click="expanded = !expanded"
      >
        <span class="shrink-0 rounded-full border-2 border-ink bg-yel px-2 font-cute text-on-yel"
          >Q{{ number ?? question.no }}</span
        >
        <span class="shrink-0 text-sm font-normal text-text-muted" data-role="question-type">{{
          typeLabel(question)
        }}</span>
        <span
          class="min-w-0 flex-1 wrap-anywhere"
          :class="expanded ? '' : 'truncate'"
          data-part="question-text"
          >{{ expanded ? question.question : firstLine }}</span
        >
        <span class="shrink-0 text-sm font-normal text-text-muted" :data-answer-state="stateKey"
          ><StateIcon v-if="state.icon" :state="state.icon" class="me-1" /><span
            v-else
            aria-hidden="true"
            class="me-1 font-num"
            >{{ state.shape }}</span
          >{{ state.label }}</span
        >
      </button>
    </h4>
    <h4 v-else class="flex gap-2 text-base font-semibold">
      <span class="shrink-0 text-primary">Q{{ number ?? question.no }}.</span>
      <span
        v-if="forceOpen"
        class="shrink-0 text-sm font-normal text-text-muted"
        data-role="question-type"
        >{{ typeLabel(question) }}</span
      >
      <span class="min-w-0 wrap-anywhere">{{ question.question }}</span>
    </h4>

    <div
      v-show="expanded || forceOpen"
      :id="bodyId"
      class="flex min-w-0 flex-col gap-3"
      data-part="question-body"
    >
      <EvidenceLinks :evidence="evidence" :analysis-id="analysisId" mark short view-label />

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
        :analysis-id="analysisId"
        :active="active"
        @change="onAnswersChange"
        @state="stateKey = $event"
      />
    </div>
  </article>
</template>
