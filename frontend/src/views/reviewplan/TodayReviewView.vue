<script setup>
// 오늘 복습 (WP-7 AC10). 밀린·오늘 복습을 한 장씩 본다: 이름·요약 → 스페이스(답 보기)로 본문·예제 → 1~4 키(4버튼)로 평가.
// 평가하면 다음 카드로 가고 "되돌리기"가 3초 보인다(AC4). 마지막 카드 뒤에는 오늘 복습 완료 배너.
// 빈 상태에는 이어서 풀 퀴즈(learning-summary continueQuizzes[0])를 다음 행동으로 잇는다 (G5).
// 복습 계획의 "평가하기"(?plan=id)로 오면 그 카드를 맨 앞에 둔다 (WP-7 AC31). 오늘 복습에 없으면 무시한다.
// 다 마치면 learning-summary를 다시 받아 오늘 연속 학습 7일 기념(FR-1g AC83에서 7일만 남김)이면 글자 배지 한 줄을 보인다 (WP-7 AC24).
// NU-1f AC-F2 (시안 Q-Learn 오늘 복습): 카드는 앞면(이름·요약)·뒷면(답)이 겹친 3D 카드이고 "답 보기"(Space)를 누르면 Y축으로
// 뒤집힌다(대표 연출, 누를 때만). 동작 줄이기면 전환 없이 바로 바뀐다. 보이지 않는 면은 aria-hidden + inert다. "답 보기"·평가 버튼은
// 카드 밖 아래에 있고, 오른쪽(1024 이상) "오늘 복습 순서"는 이미 받은 오늘 목록을 ■(평가함)·▶(지금)·□(남음)로 보인다.
// 답을 펼치거나 평가하면(이미 평가한 카드로 넘어갈 때·되돌리기 포함) 포커스를 카드 영역으로 옮겨, 사라진 버튼·평가 버튼에 포커스가
// 남지 않고 다음 Space·1~4가 바로 듣게 한다 (평가 버튼에 포커스가 있으면 1~4를 받지 않는다, GradeButtons).
// UX-7 AC61: 입문 사용자(useAuthStore level BEGINNER)는 평가 버튼이 두 개("다시 볼래요"=AGAIN·"알겠어요"=GOOD, 1·2 키)이고,
// 주니어·숙련은 4버튼 그대로다. 같은 평가 API를 부른다.
// 뒷면에도 카드 이름 제목(h2)을 둬서 펼친 뒤(앞면 inert) 보이는 면에 제목이 있다.
// NU-3 AC6: 앞면은 제목과 질문 한 줄만 — 내 코드 위치(myCode)가 있으면 "내 코드의 이 줄은 왜 이렇게 썼을까?" + 파일이름:a–b,
// 없으면 "이 개념을 내 말로 설명해 보세요". 개념 요약(답이 되는 정의)은 앞면에서 빼 뒷면 맨 위로 옮기고, 그 아래 "내 코드에서 보기"
// 링크(퀴즈 근거와 같은 분석 파일 탭 주소, EvidenceLink)를 둔다.
// NU-3 AC9: 복습 한 화면(ReviewHubView)의 "오늘" 탭으로 embedded일 때는 제목이 h2이고 바깥 폭·여백과 "복습 계획" 링크를 뺀다(탭이 대신한다).
import StateIcon from '@/components/common/StateIcon.vue'
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fetchTodayReview, gradeReviewPlan, undoGrade } from '@/api/reviewPlans'
import { fetchLearningSummary } from '@/api/learning'
import { fetchAnalysisFile } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseKbd from '@/components/common/BaseKbd.vue'
import CodeBlock from '@/components/concept/CodeBlock.vue'
import MarkdownBody from '@/components/concept/MarkdownBody.vue'
import GradeButtons, { SIMPLE_GRADES } from '@/components/reviewplan/GradeButtons.vue'
import { useAuthStore } from '@/stores/auth'
import SelfExplainPanel from '@/components/concept/SelfExplainPanel.vue'
import MyQuestionTry from '@/components/reviewplan/MyQuestionTry.vue'
import PrerequisiteLine from '@/components/concept/PrerequisiteLine.vue'
import WayBar from '@/components/way/WayBar.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import EvidenceLink from '@/components/quiz/EvidenceLink.vue'
import { useHotkeys } from '@/composables/useHotkeys'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { GRADES, monthDayLabel } from '@/utils/reviewGrade'
import { fileLinesLabel } from '@/utils/codeLink'
import InlineMarkdown from '@/components/concept/InlineMarkdown'

/** 되돌리기를 보이는 시간 (AC10) */
const UNDO_MS = 3000

const items = ref([])
const loading = ref(true)
const loadError = ref('')
const index = ref(0)
const revealed = ref(false)
const busy = ref(false)
const actionError = ref('')
/** 방금 평가한 항목 { index, planId, label(보일 문장), nextDate }. UNDO_MS 뒤 지운다 */
const lastGraded = ref(null)
const continueQuiz = ref(null)
const milestone = ref(null)
let undoTimer = null
const route = useRoute()
onBeforeUnmount(() => clearTimeout(undoTimer))

const auth = useAuthStore()
/** 입문 사용자는 두 버튼 (UX-7 AC61) */
const simpleGrades = computed(() => auth.level === 'BEGINNER')

const props = defineProps({
  /** 복습 한 화면의 탭 안 (NU-3 AC9): 제목 h2, 바깥 폭·여백 없음 */
  embedded: { type: Boolean, default: false },
})

const total = computed(() => items.value.length)
const current = computed(() => items.value[index.value] ?? null)
/** 지금 카드의 내 코드 위치 (AC6). 파일이 없으면 null */
const myCode = computed(() => (current.value?.myCode?.fileId != null ? current.value.myCode : null))
/** 내 말로 설명하기가 제안한 평가 (WP-7 AC32). 카드가 바뀌면 지운다 */
const suggestedGrade = ref(null)
watch(
  () => current.value?.plan.id,
  () => {
    suggestedGrade.value = null
  },
)
const finished = computed(() => total.value > 0 && index.value >= total.value)

const reduced = useReducedMotion()
/** 카드 영역 (tabindex -1). 답을 펼치거나 평가한 뒤 포커스를 둔다 */
const box = ref(null)
function focusBox() {
  nextTick(() => {
    const el = box.value
    if (!el) return
    // 화면을 카드 가운데로 끌고 가지 않고, 아래로 내려가 있었을 때만 카드 위로 올린다
    el.focus({ preventScroll: true })
    if (el.getBoundingClientRect().top < 0) el.scrollIntoView?.({ block: 'start' })
  })
}

/** 오른쪽 "오늘 복습 순서": ■ 평가함 · ▶ 지금 · □ 남음 (AC-F2, 새 API 없이 받은 목록 그대로) */
const order = computed(() =>
  items.value.map((item, i) => {
    const state = i < index.value ? 'done' : i === index.value ? 'current' : 'todo'
    return {
      id: item.plan.id,
      name: item.concept.name,
      state,
      mark: { done: '■', current: '▶', todo: '□' }[state],
      note: {
        done: '평가함',
        current: '지금',
        todo: item.overdue ? '밀린 복습' : '오늘',
      }[state],
    }
  }),
)

/** UX-18: 앞면에 그 줄의 코드를 최대 5줄 보인다. 못 불러오면 파일 이름과 줄만 남는다 */
const CODE_LINES = 5
const codeLines = ref('')
const codeRequest = useLatestRequest()
watch(
  myCode,
  async (code) => {
    codeLines.value = ''
    const req = codeRequest.begin()
    if (!code) return
    try {
      const file = await fetchAnalysisFile(code.analysisId, code.fileId)
      if (!req.isCurrent() || typeof file?.content !== 'string') return
      const lines = file.content
        .split('\n')
        .slice(code.startLine - 1, code.endLine)
        .slice(0, CODE_LINES)
      const indents = lines.filter((l) => l.trim()).map((l) => l.length - l.trimStart().length)
      const cut = indents.length ? Math.min(...indents) : 0
      codeLines.value = lines.map((l) => l.slice(cut).trimEnd()).join('\n')
    } catch {
      // 코드 줄만 빠진다
    }
  },
  { immediate: true },
)

/** 다 마치면 캐릭터가 한 번 기뻐한다 */
const doneBuddy = ref(null)
watch(finished, (done) => done && nextTick(() => doneBuddy.value?.done?.()))

/** planId 카드를 맨 앞으로 옮긴다 (없으면 그대로) */
function startingWith(list, planId) {
  const at = list.findIndex((item) => item.plan.id === planId)
  return at > 0 ? [list[at], ...list.slice(0, at), ...list.slice(at + 1)] : list
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await fetchTodayReview()
    items.value = startingWith(data.items, Number(route.query.plan))
    index.value = 0
    revealed.value = false
    if (data.items.length === 0) loadContinueQuiz()
  } catch (e) {
    loadError.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}

// AU-1 AC39: 빈 화면 추천을 고르는 진행 상태 (learning-summary onboarding). 모르면 분석은 있고 퀴즈는 안 푼 것으로 본다
const progress = ref({ analyzed: true, quizzed: false })
// UX-7 AC20: 오늘 복습이 없을 때 다음 복습 예고와 새 개념 1장
const nextReview = ref(null)
const nextConcept = ref(null)

async function loadContinueQuiz() {
  try {
    const summary = await fetchLearningSummary()
    continueQuiz.value = summary.continueQuizzes?.[0] ?? null
    nextReview.value = summary.nextReview ?? null
    nextConcept.value = summary.nextConcept?.concept ?? null
    progress.value = {
      analyzed: summary.onboarding?.analyzed ?? true,
      quizzed: summary.onboarding?.quizzed ?? false,
    }
  } catch {
    continueQuiz.value = null
  }
}

// 마지막 평가까지 반영된 연속을 본다. 실패하면 배지만 빼고 완료 화면은 그대로다
const milestoneRequest = useLatestRequest()
watch(finished, async (done) => {
  // 되돌리기로 완료가 풀리면 늦게 온 응답을 버린다
  const req = milestoneRequest.begin()
  if (!done) {
    milestone.value = null
    return
  }
  try {
    const summary = await fetchLearningSummary()
    if (req.isCurrent()) milestone.value = summary.milestone ?? null
  } catch {
    if (req.isCurrent()) milestone.value = null
  }
})

function reveal() {
  if (!current.value || revealed.value) return
  revealed.value = true
  focusBox()
}

function showUndo(entry) {
  clearTimeout(undoTimer)
  lastGraded.value = entry
  undoTimer = setTimeout(() => (lastGraded.value = null), UNDO_MS)
}

/** 되돌리기 줄 문구. 두 버튼은 "다시 볼래요"처럼 문장이라 "…를 골랐어요"로 쓴다 (UX-7 AC61) */
function gradedText(value) {
  if (simpleGrades.value) {
    return `"${SIMPLE_GRADES.find((g) => g.value === value)?.label ?? value}"를 골랐어요`
  }
  return `${GRADES.find((g) => g.value === value).label}으로 평가했어요`
}

async function grade(value) {
  const item = current.value
  if (!item || busy.value) return
  busy.value = true
  actionError.value = ''
  try {
    const result = await gradeReviewPlan(item.plan.id, value)
    showUndo({
      index: index.value,
      planId: item.plan.id,
      label: gradedText(value),
      nextDate: result.nextPlan?.planDate ?? null,
    })
    index.value += 1
    revealed.value = false
    focusBox()
  } catch (e) {
    if (errorCode(e) === 'REVIEW_PLAN_002') {
      // 다른 탭·화면에서 이미 평가한 카드면 그 카드에 갇히지 않고 다음 카드로 (PR 리뷰)
      actionError.value = '다른 화면에서 이미 평가한 카드라 다음 카드로 넘어갔어요.'
      index.value += 1
      revealed.value = false
      focusBox()
    } else {
      actionError.value = errorMessage(e)
    }
  } finally {
    busy.value = false
  }
}

async function undo() {
  const entry = lastGraded.value
  if (!entry || busy.value) return
  busy.value = true
  actionError.value = ''
  try {
    await undoGrade(entry.planId)
    clearTimeout(undoTimer)
    lastGraded.value = null
    index.value = entry.index
    revealed.value = true
    // 되돌리기 버튼이 사라져 포커스가 body로 떨어지지 않게
    focusBox()
  } catch (e) {
    actionError.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}

// 스페이스는 펼칠 카드가 있을 때만 받는다. 빈·완료 화면에서는 페이지 스크롤로 둔다 (버튼·링크 포커스는 useHotkeys가 비킨다)
let disposeReveal = null
watch(
  () => Boolean(current.value) && !revealed.value && !finished.value,
  (on) => {
    disposeReveal?.()
    disposeReveal = on ? useHotkeys({ ' ': reveal }, { label: '답 보기' }) : null
  },
  { immediate: true },
)
onBeforeUnmount(() => disposeReveal?.())

load()
</script>

<template>
  <section class="mx-auto max-w-[1000px]">
    <!-- AU-1 AC38: 복습 한 화면 안에서는 탭 이름이 제목을 대신한다 -->
    <component
      :is="props.embedded ? 'h2' : 'h1'"
      :class="props.embedded ? 'sr-only' : 'mb-2 text-2xl font-bold text-text'"
      >오늘 복습</component
    >
    <!-- 이슈 466: 하단 탭 "복습"이 이 화면으로 오므로 계획 목록은 여기서 연다 (복습 한 화면 안에서는 탭이 대신한다, NU-3 AC9) -->
    <RouterLink v-if="!props.embedded" to="/review?tab=plans" data-action="review-plans"
      >복습 계획</RouterLink
    >
    <!-- UX-18: 몇 장인지 말하고, 평가할 때마다 캐릭터가 길을 걷는다 -->
    <div
      v-if="total && !finished"
      class="mb-5 flex flex-wrap items-end gap-x-6 gap-y-2 max-sm:gap-y-6"
      data-role="review-way"
    >
      <strong class="text-lg font-black max-sm:basis-full" data-message="today-count"
        >오늘은 {{ total }}장이에요</strong
      >
      <WayBar
        :value="index"
        :max="total"
        label="오늘 복습 길"
        :value-text="`${total}장 가운데 ${index}장 평가함`"
      />
      <span class="shrink-0 font-num font-bold" data-position>{{ index + 1 }} / {{ total }}</span>
    </div>

    <AsyncState
      :loading="loading"
      :error="loadError"
      :empty="total === 0"
      empty-message="오늘 복습할 카드가 없어요"
      @retry="load"
    >
      <template #empty-action>
        <!-- AU-1 AC39: 분석 없음 → 분석 요청, 분석만 있음 → 퀴즈 풀기, 퀴즈를 풀었음 → 오답 노트. 면접은 분석이 있을 때만 -->
        <p
          v-if="nextReview"
          class="m-0 mb-3 text-center text-sm text-text-muted"
          data-message="next-review"
        >
          다음 복습은 {{ monthDayLabel(nextReview.date) }} · {{ nextReview.count }}장이에요.
        </p>
        <div class="flex flex-wrap justify-center gap-2" data-role="empty-next">
          <BaseButton
            v-if="progress.analyzed"
            variant="secondary"
            :to="nextConcept ? `/concepts/${nextConcept.id}` : '/concepts'"
            data-action="empty-new-concept"
          >
            새 개념 1장 배우기
          </BaseButton>
          <BaseButton
            v-if="!progress.analyzed"
            variant="secondary"
            to="/analyses/new"
            data-action="empty-analyze"
          >
            분석 요청하기
          </BaseButton>
          <BaseButton
            v-else-if="continueQuiz && !progress.quizzed"
            variant="secondary"
            :to="`/analyses/${continueQuiz.analysisId}/quiz`"
            data-action="continue-quiz"
          >
            퀴즈 이어서 풀기 · {{ continueQuiz.analysisTitle }}
          </BaseButton>
          <BaseButton
            v-else-if="!progress.quizzed"
            variant="secondary"
            to="/analyses"
            data-action="empty-quiz"
          >
            퀴즈 풀기
          </BaseButton>
          <BaseButton v-else variant="secondary" to="/review?tab=wrong" data-action="empty-wrong">
            오답 노트 보기
          </BaseButton>
          <BaseButton
            v-if="progress.analyzed"
            variant="ghost"
            to="/interview"
            data-action="empty-interview"
          >
            면접 질문에 답해 보기
          </BaseButton>
        </div>
      </template>

      <!-- UX-17: 카드가 한 줄을 다 쓰고, 내 말로 설명하기와 순서(17.5rem)는 그 아래 두 칸이다 -->
      <div
        class="grid grid-cols-1 items-start gap-6 lg:grid-cols-[minmax(0,1fr)_17.5rem]"
        data-role="today-layout"
      >
        <div
          ref="box"
          class="min-w-0 scroll-mt-36 outline-none lg:col-span-2"
          tabindex="-1"
          role="region"
          aria-label="오늘 복습 카드"
        >
          <!-- 늘 있는 status 영역 안의 내용만 바꿔 스크린리더가 읽게 한다 (PR 리뷰) -->
          <div role="status">
            <p
              v-if="lastGraded"
              class="motion-drop mb-3 flex flex-wrap items-center gap-x-3 rounded-sm bg-primary-soft px-5 text-text"
              data-undo
            >
              <span
                >{{ lastGraded.label
                }}<template v-if="lastGraded.nextDate">
                  · {{ monthDayLabel(lastGraded.nextDate) }}에 다시 볼게요</template
                ></span
              >
              <button
                type="button"
                class="min-h-11 cursor-pointer font-bold text-primary hover:underline focus-visible:outline-2 focus-visible:outline-primary"
                :disabled="busy"
                @click="undo"
              >
                되돌리기
              </button>
            </p>
          </div>

          <p v-if="actionError" role="alert" class="mb-3 text-sm text-danger">{{ actionError }}</p>

          <div
            v-if="finished"
            class="flex min-h-[420px] flex-col items-center justify-center gap-4 px-6 py-10 text-center"
            data-finished
          >
            <WayBuddy ref="doneBuddy" :size="150" mood="happy" pose="ex" />
            <p class="m-0 text-2xl font-black text-text" role="status" data-message="today-done">
              오늘 복습을 모두 마쳤어요
            </p>
            <p v-if="milestone" class="m-0" role="status" data-milestone>
              <BaseBadge tone="primary">{{ milestone }}일 연속 학습했어요</BaseBadge>
            </p>
            <div class="mt-1 flex flex-wrap justify-center gap-2">
              <BaseButton variant="secondary" to="/review?tab=plans">복습 계획 보기</BaseButton>
              <BaseButton variant="ghost" to="/dashboard">내 길로</BaseButton>
            </div>
          </div>

          <div v-else-if="current" :key="current.plan.id">
            <!-- 3D 뒤집기 카드 (AC-F2). 두 면이 같은 칸에 겹치고 높이는 긴 쪽을 따른다 -->
            <div class="perspective-[1600px]">
              <article
                class="grid transform-3d grid-cols-1"
                :class="[
                  revealed ? 'rotate-y-180' : 'rotate-y-0',
                  reduced ? '' : 'transition-transform duration-600 ease-(--vn-ease)',
                ]"
                :data-revealed="revealed"
                :data-motion="reduced ? 'instant' : 'flip'"
                data-card
              >
                <div
                  class="col-start-1 row-start-1 flex min-h-[max(300px,calc(100svh-430px))] min-w-0 flex-col items-center justify-center gap-4 rounded-md bg-surface px-5 py-8 text-center backface-hidden sm:px-12 lg:min-h-[max(340px,calc(100svh-460px))]"
                  :aria-hidden="revealed ? 'true' : undefined"
                  :inert="revealed || undefined"
                  data-face="front"
                >
                  <p class="m-0 text-sm text-text-muted">
                    <template v-if="current.overdue"
                      >밀린 복습 · {{ monthDayLabel(current.plan.planDate) }}</template
                    >
                    <template v-else>오늘 복습</template>
                    · {{ current.concept.category }}
                  </p>
                  <h2 class="m-0 max-w-full text-lg font-bold wrap-anywhere text-primary">
                    {{ current.concept.name }}
                  </h2>
                  <!-- AC6: 요약(답)은 뒷면에. 앞면은 떠올릴 질문 한 줄 -->
                  <p
                    class="m-0 max-w-full text-xl font-black break-words text-text sm:text-2xl"
                    data-part="front-prompt"
                  >
                    <template v-if="myCode"
                      >내 코드의 이 줄은 왜 이렇게 썼을까?
                      <code
                        class="mt-3 block font-mono text-base font-normal tracking-normal [overflow-wrap:anywhere]"
                        :title="myCode.filePath ?? undefined"
                        data-part="my-code-ref"
                        >{{
                          fileLinesLabel(myCode.filePath, myCode.startLine, myCode.endLine)
                        }}</code
                      ></template
                    >
                    <template v-else>이 개념을 내 말로 설명해 보세요</template>
                  </p>
                  <pre
                    v-if="codeLines"
                    class="m-0 w-full max-w-[45rem] overflow-x-auto rounded-r-sm border-l-5 border-way bg-highlight-line px-4 py-3 text-start font-mono text-[15px] leading-relaxed text-on-highlight"
                    tabindex="0"
                    aria-label="내 코드"
                    data-part="my-code-lines"
                  ><code>{{ codeLines }}</code></pre>
                  <p class="m-0 rounded-sm bg-primary-soft px-4 py-2.5 font-semibold">
                    먼저 머릿속으로 답해 봐요
                  </p>
                </div>
                <div
                  class="col-start-1 row-start-1 flex min-h-[340px] min-w-0 rotate-y-180 flex-col gap-3 rounded-md bg-surface px-6 py-7 backface-hidden sm:px-12 sm:py-10"
                  :aria-hidden="revealed ? undefined : 'true'"
                  :inert="!revealed || undefined"
                  data-face="back"
                >
                  <div
                    v-if="revealed"
                    class="mx-auto flex w-full max-w-[45rem] min-w-0 flex-col gap-3"
                    data-answer
                  >
                    <p class="m-0 text-sm font-bold text-text-muted">답</p>
                    <h2 class="m-0 text-2xl font-black break-words text-text">
                      {{ current.concept.name }}
                    </h2>
                    <p
                      v-if="current.concept.summary"
                      class="m-0 text-lg break-words text-text"
                      data-part="summary"
                    >
                      <InlineMarkdown :source="current.concept.summary" />
                    </p>
                    <EvidenceLink
                      v-if="myCode"
                      :analysis-id="myCode.analysisId"
                      :evidence="myCode"
                      label="내 코드에서 보기"
                      action="open-my-code"
                    />
                    <MarkdownBody v-if="current.concept.body" :source="current.concept.body" />
                    <CodeBlock
                      v-if="current.concept.exampleCode"
                      :code="current.concept.exampleCode"
                    />
                    <section
                      v-if="current.myQuestions?.length"
                      class="mt-2 flex flex-col gap-4"
                      data-section="my-questions"
                    >
                      <h3 class="m-0 text-base">내 문항 풀어 보기</h3>
                      <MyQuestionTry
                        v-for="question in current.myQuestions"
                        :key="`${current.plan.id}-${question.id}`"
                        :question="question"
                      />
                    </section>
                    <RouterLink
                      :to="`/concepts/${current.concept.id}`"
                      class="inline-flex min-h-11 items-center self-start font-bold text-primary no-underline hover:underline"
                    >
                      카드 전체 보기
                    </RouterLink>
                  </div>
                </div>
              </article>
            </div>

            <!-- 카드 밖: 답 보기 · 평가 (AC-F2). 답을 펼치면 긴 답을 읽는 동안에도 평가가 화면 아래에 남는다 -->
            <div v-if="!revealed" class="mt-5 flex justify-center">
              <BaseButton class="w-full sm:w-auto sm:min-w-64" data-action="reveal" @click="reveal">
                답 보기 <BaseKbd class="max-sm:hidden" :keys="['Space']" />
              </BaseButton>
            </div>
            <div
              v-show="revealed"
              class="sticky bottom-[calc(76px+env(safe-area-inset-bottom))] z-10 mt-5 border-t-2 border-border bg-bg py-3 sm:bottom-0 sm:py-4"
              data-role="grade-bar"
            >
              <p class="mb-2 text-center font-bold max-sm:sr-only" data-message="grade-hint">
                얼마나 기억났나요?
                <span class="max-sm:hidden">({{ simpleGrades ? '1·2' : '1~4' }} 키)</span>
              </p>
              <GradeButtons
                :dates="current.gradePreview"
                :disabled="busy"
                :suggested="suggestedGrade"
                :simple="simpleGrades"
                hotkeys
                @grade="grade"
              />
            </div>
          </div>
        </div>

        <!-- WP-7 AC32: 답을 보기 전에 내 말로 설명해 보고, 제안 평가를 위 버튼에 강조한다 -->
        <div
          v-if="current && !finished"
          class="min-w-0 [&>[data-section=self-explain]]:mt-0"
          data-role="explain-first"
        >
          <SelfExplainPanel
            :key="`self-explain-${current.plan.id}`"
            :concept-id="current.concept.id"
            compact
            :guard-query="embedded ? ['tab'] : []"
            @suggest="suggestedGrade = $event"
          />
          <PrerequisiteLine
            class="mt-4 [&_a]:inline-flex [&_a]:min-h-11 [&_a]:items-center"
            :prerequisites="current.prerequisites ?? []"
          />
        </div>

        <aside
          :class="finished ? 'lg:col-span-2' : ''"
          class="min-w-0 lg:sticky lg:top-18"
          aria-labelledby="today-review-order"
          data-section="today-order"
        >
          <h2 id="today-review-order" class="m-0 mb-2 text-lg font-bold text-text">
            오늘 복습 순서
          </h2>
          <ol class="m-0 flex list-none flex-col p-0">
            <li
              v-for="row in order"
              :key="row.id"
              class="flex items-baseline gap-3 border-t border-border py-2.5 first:border-t-0"
              :class="row.state === 'current' ? 'font-bold text-text' : 'text-text'"
              :data-order-state="row.state"
              :aria-current="row.state === 'current' ? 'step' : undefined"
            >
              <StateIcon v-if="row.state !== 'current'" :state="row.state" />
              <span v-else class="font-mono text-text-muted" aria-hidden="true">{{
                row.mark
              }}</span>
              <span class="min-w-0 flex-1 break-words">{{ row.name }}</span>
              <span class="shrink-0 text-sm font-normal text-text-muted">{{ row.note }}</span>
            </li>
          </ol>
        </aside>
      </div>
    </AsyncState>
  </section>
</template>
