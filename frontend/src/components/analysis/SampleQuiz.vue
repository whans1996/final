<script setup>
// 샘플 퀴즈 (WP-4 AC16·AC17). 정답·해설이 든 샘플 퀴즈를 받아 화면에서만 채점한다. 서버에 아무것도 보내지 않으므로
// 회원의 퀴즈 기록·복습 계획에 들어가지 않는다. 끝에 가입(비회원)·분석 요청(회원)과 다른 샘플 보기를 둔다.
// 고른 답·채점 결과는 방 메모리(useRoomMemory)에 두어 지도 방에서 코드를 보고 돌아와도 남는다 (#589).
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchSampleQuiz } from '@/api/samples'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useRoomMemory } from '@/composables/useAnalysisRoom'
import BaseButton from '@/components/common/BaseButton.vue'
import { SIGNUP_TO } from '@/views/landing/links'
import CodeBlock from '@/components/common/CodeBlock.vue'
import InlineCode from '@/components/common/InlineCode.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  guest: { type: Boolean, default: true },
  /** 체험 중인 흐름. 주면 그 흐름의 확인 문항만 푼다 (UX-17 AC41) */
  unitId: { type: Number, default: undefined },
})

/** 코드를 보고 푸는 유형 (QuizQuestion.vue와 같다). 흐름 문항에는 다음 단계 맞히기가 온다 */
const CODE_TYPES = ['CODE_BLANK', 'PREDICT_NEXT']

const questions = ref([])
const loading = ref(true)
const loadError = ref('')
// 설정한 샘플이 아닌 분석에 ?sample=1을 붙여 들어왔다 (404, 리뷰 반영)
const notSample = ref(false)
const fresh = () => ({
  analysisId: props.analysisId,
  unitId: props.unitId,
  answers: {},
  graded: false,
})
const memory = useRoomMemory('sampleQuiz', fresh)
const answers = computed(() => memory.value.answers)
const graded = computed(() => memory.value.graded)
const latest = useLatestRequest()

const allAnswered = computed(
  () => questions.value.length > 0 && questions.value.every((q) => answers.value[q.id] != null),
)
const score = computed(
  () => questions.value.filter((q) => answers.value[q.id] === q.answerIndex).length,
)

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  notSample.value = false
  // 다른 분석·다른 흐름의 답은 버린다. 같으면 방을 다녀온 것이라 그대로 둔다
  if (memory.value.analysisId !== props.analysisId || memory.value.unitId !== props.unitId)
    memory.value = fresh()
  try {
    const result = await fetchSampleQuiz(props.analysisId, props.unitId)
    if (!request.isCurrent()) return
    questions.value = result.questions ?? []
    keepKnownAnswers()
  } catch (error) {
    if (!request.isCurrent()) return
    questions.value = []
    if (errorCode(error) === 'ANALYSIS_404') notSample.value = true
    else loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

// 다시 받은 문항에 없는 답은 버리고, 그래서 덜 푼 상태가 되면 채점도 푼다
function keepKnownAnswers() {
  const known = Object.fromEntries(
    questions.value
      .filter((q) => answers.value[q.id] != null)
      .map((q) => [q.id, answers.value[q.id]]),
  )
  const complete = questions.value.length > 0 && questions.value.every((q) => known[q.id] != null)
  memory.value = { ...memory.value, answers: known, graded: graded.value && complete }
}

function choose(questionId, index) {
  if (graded.value) return
  memory.value = { ...memory.value, answers: { ...answers.value, [questionId]: index } }
}

function grade() {
  memory.value = { ...memory.value, graded: true }
}

function retry() {
  memory.value = fresh()
}

watch([() => props.analysisId, () => props.unitId], load, { immediate: true })
</script>

<template>
  <div class="flex flex-col gap-4" data-section="sample-quiz">
    <p v-if="loading" role="status" class="m-0 text-text-muted">불러오는 중</p>
    <p v-else-if="notSample" class="m-0 text-text-muted" data-message="not-sample">
      이 분석은 샘플이 아니에요.
      <RouterLink :to="{ name: 'samples' }" class="ms-1">샘플 목록 보기</RouterLink>
    </p>
    <div v-else-if="loadError" role="alert" class="flex flex-wrap items-center gap-3">
      <p class="m-0 text-danger">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-sample-quiz" @click="load">
        다시 시도
      </BaseButton>
    </div>
    <p v-else-if="questions.length === 0" class="m-0 text-text-muted">이 샘플에는 퀴즈가 없어요</p>
    <template v-else>
      <p class="m-0 text-sm text-text-muted">결과는 이 화면에서만 채점하고 저장하지 않아요.</p>
      <ol class="m-0 flex list-none flex-col gap-4 p-0">
        <li
          v-for="(q, qi) in questions"
          :key="q.id"
          class="flex flex-col gap-3 border-t-2 border-border pt-6"
          :data-question-id="q.id"
        >
          <fieldset class="m-0 flex flex-col gap-2 border-0 p-0">
            <legend class="mb-3 text-lg font-bold wrap-anywhere">
              {{ qi + 1 }}. <InlineCode :text="q.question" />
            </legend>
            <!-- 유형 (WP-7 AC18, #415): CODE_BLANK·PREDICT_NEXT는 코드 상자, OX는 두 칸을 한 줄에 (QuizQuestion.vue와 같은 모양) -->
            <CodeBlock
              v-if="CODE_TYPES.includes(q.type) && q.code"
              :code="q.code"
              data-part="code"
            />
            <div
              :class="q.type === 'OX' ? 'grid grid-cols-2 gap-2' : 'flex flex-col gap-2'"
              data-choices
            >
              <label
                v-for="(choice, ci) in q.choices"
                :key="ci"
                class="press flex min-h-13 cursor-pointer items-center gap-3 rounded-sm bg-bg px-5 py-3 [--edge:var(--vn-edge)] [--line:var(--vn-edge)] has-[:checked]:[--edge:var(--vn-primary)] has-[:checked]:[--line:var(--vn-primary)] has-[:checked]:bg-primary-soft has-[:checked]:font-semibold data-[result=answer]:bg-success-soft! data-[result=wrong]:bg-danger-soft!"
                :data-choice="ci"
                :data-result="
                  graded
                    ? ci === q.answerIndex
                      ? 'answer'
                      : answers[q.id] === ci
                        ? 'wrong'
                        : undefined
                    : undefined
                "
              >
                <input
                  type="radio"
                  class="size-[18px] shrink-0 accent-primary"
                  :name="`sample-q-${q.id}`"
                  :value="ci"
                  :checked="answers[q.id] === ci"
                  :disabled="graded"
                  @change="choose(q.id, ci)"
                />
                <span class="wrap-anywhere">
                  <InlineCode :raw="q.type === 'CODE_BLANK'" :text="choice" />
                  <template v-if="graded && ci === q.answerIndex"> · 정답</template>
                  <template v-else-if="graded && answers[q.id] === ci"> · 내 답</template>
                </span>
              </label>
            </div>
          </fieldset>
          <p
            v-if="graded"
            class="m-0 text-sm wrap-anywhere"
            :data-verdict="answers[q.id] === q.answerIndex ? 'correct' : 'wrong'"
          >
            <strong>{{ answers[q.id] === q.answerIndex ? '맞았어요' : '틀렸어요' }}</strong>
            <template v-if="q.explanation"> · <InlineCode :text="q.explanation" /></template>
          </p>
        </li>
      </ol>
      <div v-if="!graded" class="flex flex-col items-start gap-1">
        <BaseButton :disabled="!allAnswered" data-action="grade" @click="grade">
          채점하기
        </BaseButton>
        <p v-if="!allAnswered" class="m-0 text-sm text-text-muted">모든 문제에 답을 골라 주세요</p>
      </div>
      <div
        v-else
        class="flex flex-col gap-3 border-t-2 border-border pt-5"
        data-section="sample-result"
      >
        <p class="m-0 font-semibold" role="status" data-message="score">
          {{ questions.length }}문제 중 {{ score }}개 맞았어요
        </p>
        <div class="flex flex-wrap items-center gap-3">
          <BaseButton
            :to="guest ? SIGNUP_TO : { name: 'analysis-new' }"
            data-action="sample-quiz-cta"
          >
            {{ guest ? '가입하고 내 코드로 분석하기' : '내 코드로 분석하기' }}
          </BaseButton>
          <RouterLink :to="{ name: 'samples' }" data-action="other-samples"
            >다른 샘플 보기</RouterLink
          >
          <button
            type="button"
            class="min-h-11 cursor-pointer text-sm font-bold text-primary hover:underline"
            data-action="retry-quiz"
            @click="retry"
          >
            다시 풀기
          </button>
        </div>
      </div>
    </template>
  </div>
</template>
