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
// UX-17: 한 문제 보기(forceOpen)는 판 없이 질문을 크게 두고, 답 칸 판과 "근거가 될 코드" 판을 나란히 둔다.
import InlineCode from '@/components/common/InlineCode.vue'
import StateIcon from '@/components/common/StateIcon.vue'
import { withFlow } from '@/utils/journeyNext'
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
const CHIP = 'inline-flex min-h-8 items-center rounded-full px-3 text-sm font-semibold no-underline'
const pointsId = `interview-points-${props.question.id}`
const bodyId = `interview-question-${props.question.id}`

const expanded = ref(!props.collapsible || props.defaultOpen)
// 접힌 한 줄에는 흐름으로 가는 칩을 숨긴다 (공고 키워드·자소서 표시는 접혀도 보인다)
const chipsShown = computed(
  () =>
    props.forceOpen ||
    matchedKeywords.value.length > 0 ||
    props.question.coverLetterId != null ||
    (props.question.flowUnitId != null && expanded.value),
)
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
    class="flex min-w-0 flex-col"
    :class="forceOpen ? 'gap-5' : 'gap-3 rounded-md bg-surface p-5 sm:p-7'"
    :data-question="question.no"
    :data-posting-match="matchedKeywords.length ? 'true' : null"
  >
    <div v-show="chipsShown" class="flex flex-wrap items-center gap-2">
      <span
        v-if="forceOpen && typeLabel(question)"
        :class="[CHIP, 'bg-surface-2 text-text']"
        data-role="question-type"
        >{{ typeLabel(question) }}</span
      >
      <p
        v-if="matchedKeywords.length"
        :class="[CHIP, 'm-0 bg-primary-soft text-primary']"
        data-role="posting-keyword"
      >
        공고 키워드 · {{ matchedKeywords.join(', ') }}
      </p>
      <!-- FR-1f AC67: 자소서 문장에서 만든 질문 -->
      <span
        v-if="question.coverLetterId != null"
        :class="[CHIP, 'bg-lav text-on-way']"
        :data-cover-letter-chip="question.coverLetterId"
        >자소서{{
          question.coverLetterSentenceNo != null ? ` ${question.coverLetterSentenceNo}번 문장` : ''
        }}</span
      >
      <!-- UX-8 AC37: 흐름 단원 면접 질문은 그 흐름으로 가는 칩 (배우기 방 흐름 하나 /learn/:unitId, #604) -->
      <RouterLink
        v-if="question.flowUnitId != null"
        v-show="forceOpen || expanded"
        :to="roomLink(analysisId, 'LEARN', { unitId: question.flowUnitId })"
        :class="[
          CHIP,
          'min-h-11 bg-primary-soft text-primary transition-colors hover:bg-primary hover:text-on-solid focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary',
        ]"
        :data-flow-chip="question.flowUnitId"
        >{{
          flowTitles[question.flowUnitId] ? withFlow(flowTitles[question.flowUnitId]) : '흐름 보기'
        }}
        →</RouterLink
      >
    </div>
    <h4 v-if="collapsible && !forceOpen" class="text-base font-semibold">
      <button
        type="button"
        class="flex min-h-11 w-full min-w-0 flex-wrap items-center gap-x-3 gap-y-1 rounded-sm text-start hover:text-primary focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-primary"
        :aria-expanded="expanded ? 'true' : 'false'"
        :aria-controls="bodyId"
        data-action="toggle-question"
        @click="expanded = !expanded"
      >
        <span class="shrink-0 font-num font-black text-primary">Q{{ number ?? question.no }}</span>
        <span class="shrink-0 text-sm font-normal text-text-muted" data-role="question-type">{{
          typeLabel(question)
        }}</span>
        <span
          class="order-last min-w-0 basis-full wrap-anywhere sm:order-none sm:flex-1 sm:basis-0"
          :class="expanded ? 'text-lg font-bold' : 'truncate'"
          data-part="question-text"
          >{{ expanded ? question.question : firstLine }}</span
        >
        <span
          class="ms-auto shrink-0 rounded-full bg-field px-3 py-1 text-sm font-semibold text-text"
          :data-answer-state="stateKey"
          ><StateIcon v-if="state.icon" :state="state.icon" class="me-1" /><span
            v-else
            aria-hidden="true"
            class="me-1 font-num"
            >{{ state.shape }}</span
          >{{ state.label }}</span
        >
      </button>
    </h4>
    <h2
      v-else-if="forceOpen"
      :id="`interview-title-${question.id}`"
      tabindex="-1"
      class="scroll-mt-24 text-xl leading-tight font-black tracking-tight wrap-anywhere text-primary focus:outline-none sm:text-2xl"
    >
      <span class="sr-only">Q{{ number ?? question.no }}. </span
      ><InlineCode :text="question.question" />
    </h2>
    <h4 v-else class="flex gap-2 text-xl leading-snug font-bold">
      <span class="shrink-0 text-primary">Q{{ number ?? question.no }}.</span>
      <span class="min-w-0 wrap-anywhere"><InlineCode :text="question.question" /></span>
    </h4>

    <div
      v-show="expanded || forceOpen"
      :id="bodyId"
      class="grid min-w-0 grid-cols-1 items-start"
      :class="forceOpen ? 'gap-5 lg:grid-cols-[minmax(0,11fr)_minmax(0,9fr)]' : 'gap-5'"
      data-part="question-body"
    >
      <InterviewAnswerBox
        :class="forceOpen ? 'rounded-md bg-surface p-5 sm:p-7' : ''"
        :question="question"
        :readonly="readonly"
        :note-id="noteId"
        :analysis-id="analysisId"
        :active="active"
        @change="onAnswersChange"
        @state="stateKey = $event"
      >
        <template #tools>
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
        </template>
        <template #points>
          <ul
            v-if="open"
            :id="pointsId"
            class="motion-drop flex flex-col gap-1.5 self-stretch rounded-sm bg-surface-2 py-4 ps-9 pe-5"
            data-points
          >
            <li v-for="(point, index) in question.keyPoints" :key="index" class="wrap-anywhere">
              {{ point }}
            </li>
          </ul>
        </template>
      </InterviewAnswerBox>

      <div
        class="flex min-w-0 flex-col gap-4"
        :class="forceOpen ? 'rounded-md bg-surface p-5 sm:p-7' : ''"
      >
        <template v-if="evidence.length">
          <h3 v-if="forceOpen" class="text-lg font-bold">근거가 될 코드</h3>
          <EvidenceLinks
            :key="forceOpen ? 'panel' : 'chips'"
            :evidence="evidence"
            :analysis-id="analysisId"
            :panel="forceOpen"
            :active="active"
            :mark="!forceOpen"
            short
            view-label
          />
        </template>

        <div v-if="question.concepts.length" class="flex flex-wrap items-center gap-2">
          <span class="text-sm text-text-muted">관련 카드</span>
          <RouterLink
            v-for="concept in question.concepts"
            :key="concept.id"
            :to="{ name: 'concept-detail', params: { id: concept.id } }"
            class="inline-flex min-h-11 items-center rounded-full bg-primary-soft px-4 text-sm font-semibold text-primary no-underline transition-colors hover:bg-primary hover:text-on-solid focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            :data-concept="concept.id"
          >
            {{ concept.name }}
          </RouterLink>
        </div>
      </div>
    </div>
  </article>
</template>
