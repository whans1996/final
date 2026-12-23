<script setup>
// UX-8 AC32 흐름 면접 단계: 그 흐름의 면접 질문 2개. 답하기는 기존 면접 카드(InterviewQuestionCard → InterviewAnswerBox)와 API 그대로다.
// 흐름 상세의 질문은 id·글만 주므로, 분석 면접 질문(GET /analyses/{id}/interview)을 받아 같은 id의 질문(핵심 포인트·지난 답 포함)을 그린다.
// 면접 질문이 아직 없으면(면접 질문을 만들기 전) 흐름 상세의 질문 글만 보이고 면접 화면으로 보낸다. "모든 면접 질문 보기"는 /projects/:id/interview.
// UX-18 AC14: 여기서 낸 답의 피드백이 왔고 네 단계가 다 끝나 있으면 피드백 아래에 "길 완성"을 보인다(답할 때마다 한 번).
// 다 끝난 흐름을 열기만 하면 다음에 갈 곳 버튼만 둔다.
import { computed, ref, watch } from 'vue'
import { fetchInterview } from '@/api/interviews'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import InlineCode from '@/components/common/InlineCode.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FlowBar from './FlowBar.vue'
import FlowCelebration from './FlowCelebration.vue'
import InterviewQuestionCard from '@/components/interview/InterviewQuestionCard.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  unitId: { type: Number, default: null },
  /** 흐름 상세 interview { available, questions: [{ id, question, stepOrders, lastGrade }] } */
  interview: { type: Object, required: true },
  projectId: { type: Number, default: null },
  /** 흐름 이름 */
  title: { type: String, default: '' },
  /** 네 단계를 모두 끝낸 흐름인가 (stagesDone이 모두 참) */
  complete: { type: Boolean, default: false },
  /** 피드백까지 받은 답 수 (progress.interviewAnswered). 실패한 답은 세지 않는다 */
  answered: { type: Number, default: 0 },
})
// finished: 길 완성이 보인다 (부모가 위쪽 길의 캐릭터를 내려 움직이는 캐릭터를 하나로 둔다)
const emit = defineEmits(['answered', 'go-step', 'finished'])

/** 길 완성을 보인 횟수 (답마다 캐릭터를 새로 한 번 편다) */
const celebrated = ref(0)
watch(
  () => props.answered,
  (now, before) => {
    if (!props.complete || now <= before) return
    celebrated.value += 1
    emit('finished')
  },
)

const full = ref(null)
const loading = ref(true)
const error = ref('')
const latest = useLatestRequest()

async function load() {
  const req = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const data = await fetchInterview(props.analysisId, { signal: req.signal })
    if (!req.isCurrent()) return
    full.value = data
  } catch (e) {
    if (req.isCurrent()) error.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}
watch(() => props.analysisId, load, { immediate: true })

const byId = computed(() => new Map((full.value?.questions ?? []).map((q) => [q.id, q])))
const questions = computed(() =>
  (props.interview.questions ?? []).map((q, i) => ({
    ...q,
    no: i + 1,
    full: byId.value.get(q.id) ?? null,
  })),
)
const interviewTo = computed(() =>
  props.projectId != null
    ? {
        name: 'project-interview',
        params: { id: String(props.projectId) },
        query: { analysisId: String(props.analysisId) },
      }
    : null,
)

// 답 칸(InterviewAnswerBox)은 { pending, count }를 처음 한 번(받은 답 목록)과 바뀔 때마다 보낸다.
// 처음 값은 기억만 하고, 답이 늘었거나 채점이 끝났을 때(pending true → false) 진행을 다시 받게 answered를 낸다
const seen = new Map()
function onAnswersChange(questionId, state) {
  const now = { pending: state?.pending === true, count: state?.count ?? 0 }
  const before = seen.get(questionId)
  seen.set(questionId, now)
  if (!before) return
  const finished = before.pending && !now.pending
  if (!now.pending && (finished || now.count > before.count)) emit('answered')
}
</script>

<template>
  <div class="flex min-w-0 flex-1 flex-col" data-section="flow-interview">
    <div class="mx-auto flex w-full max-w-[45rem] min-w-0 flex-col gap-4 pb-6">
      <p v-if="questions.length === 0" class="m-0 text-text-muted" data-message="no-interview">
        이 흐름의 면접 질문이 아직 없어요.
      </p>
      <template v-else>
        <p v-if="loading" class="m-0 text-text-muted">불러오는 중…</p>
        <div v-else-if="error" class="flex flex-col items-start gap-2">
          <p class="m-0 text-sm text-danger" role="alert">{{ error }}</p>
          <BaseButton
            variant="secondary"
            size="sm"
            data-action="retry-flow-interview"
            @click="load"
          >
            다시 시도
          </BaseButton>
        </div>
        <div v-else class="flex flex-col gap-4">
          <template v-for="q in questions" :key="q.id">
            <InterviewQuestionCard
              v-if="q.full"
              :question="q.full"
              :number="q.no"
              :analysis-id="analysisId"
              @answers-change="(state) => onAnswersChange(q.id, state)"
            />
            <article
              v-else
              class="flex flex-col gap-1 border-t-2 border-border py-5"
              :data-flow-question="q.id"
            >
              <p class="m-0 text-lg font-black break-keep wrap-anywhere">
                {{ q.no }}. <InlineCode :text="q.question" />
              </p>
              <p class="m-0 text-sm text-text-muted">면접 화면에서 답할 수 있어요.</p>
            </article>
          </template>
        </div>
        <p
          v-if="questions.some((q) => q.stepOrders?.length)"
          class="m-0 flex flex-wrap items-center gap-2 text-sm"
        >
          <span class="text-text-muted">관련 단계</span>
          <button
            v-for="order in [...new Set(questions.flatMap((q) => q.stepOrders ?? []))].sort(
              (a, b) => a - b,
            )"
            :key="order"
            type="button"
            class="min-h-11 cursor-pointer rounded-sm px-2 text-sm font-bold text-primary hover:bg-primary-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary"
            :data-action="`interview-step-${order}`"
            @click="emit('go-step', order)"
          >
            {{ order }}단계
          </button>
        </p>
      </template>
      <FlowCelebration
        v-if="celebrated"
        :key="celebrated"
        complete
        :title="title"
        :unit-id="unitId"
        class="pt-4"
      />
    </div>
    <FlowBar :wide="complete">
      <template #back>
        <slot name="back" />
        <BaseButton
          v-if="complete && interviewTo"
          variant="ghost"
          size="sm"
          class="px-2!"
          :to="interviewTo"
          data-action="all-interview"
        >
          모든 면접 질문 보기
        </BaseButton>
      </template>
      <BaseButton
        v-if="!complete && interviewTo"
        variant="secondary"
        :to="interviewTo"
        data-action="all-interview"
      >
        모든 면접 질문 보기
      </BaseButton>
      <template v-if="complete">
        <BaseButton variant="secondary" to="/dashboard" data-action="complete-home">
          내 길로
        </BaseButton>
        <BaseButton to="/review" data-action="complete-review">오늘 복습하기</BaseButton>
      </template>
    </FlowBar>
  </div>
</template>
