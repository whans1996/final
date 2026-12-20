<script setup>
// "다음 행동" 한 줄 (WP-5 AC11, B6). DONE 분석 상세의 "분석이 끝났습니다" 아래에 둔다.
// 내 분석: (입문이면 안 푼 퀴즈 먼저, UX-7 AC8) DONE 흐름이 없으면 흐름 만들기 → 퀴즈가 READY이고 아직 풀지 않았으면 퀴즈 → 그 밖은 오늘 복습.
// 남의 공개 분석(비회원 포함)은 "코드 지도 보기"만. 흐름·퀴즈를 못 불러오면 그 조건은 건너뛴다(복습으로 떨어진다).
// 판단 전에는 아무것도 그리지 않는다 (줄이 바뀌며 튀지 않게).
// 이슈 466: 흐름·퀴즈를 끝낸 뒤(복습 단계)에는 끝에 "개념 카드"·"이 프로젝트 면접 준비"(프로젝트가 있을 때)를 덧붙여 학습이 이어지게 한다.
// 흐름이 새로 끝나거나(refreshKey) 퀴즈 상태가 바뀌면 다시 판단한다 (Codex #434: 방금 한 일을 계속 권하지 않게).
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchAnalysisFlows } from '@/api/analyses'
import { fetchAnalysisQuiz } from '@/api/quizzes'
import { useLatestRequest } from '@/composables/useLatestRequest'

const props = defineProps({
  analysisId: { type: Number, required: true },
  mine: { type: Boolean, default: false },
  /** 분석 상세 quizStatus (READY·GENERATING·FAILED·null) */
  quizStatus: { type: String, default: null },
  /** 바뀌면 다시 판단한다 (부모가 흐름이 새로 DONE이 될 때 올린다) */
  refreshKey: { type: Number, default: 0 },
  /** 분석이 속한 프로젝트 id. 있으면 끝 단계에 면접 준비 링크 (이슈 466) */
  projectId: { type: Number, default: null },
  /** AX-1 AC43: 카드를 그리지 않고 판단(decided)만 낸다. 분석 결과 머리 바가 그 행동을 한 곳에 보인다 */
  headless: { type: Boolean, default: false },
  /** UX-7 AC8: 분석 수준. 입문(BEGINNER)이면 안 푼 퀴즈를 흐름 만들기보다 먼저 권한다 (지도 → 파일 → 퀴즈 순) */
  level: { type: String, default: null },
})

// 'flow' | 'quiz' | 'review' | 'map' | null(판단 전)
const emit = defineEmits(['decided'])

const kind = ref(props.mine ? null : 'map')
const latest = useLatestRequest()

const ACTIONS = {
  flow: { label: '실행 흐름 하나 만들기 →', to: { query: { tab: 'flows' } } },
  quiz: { label: '확인 퀴즈 풀기 →', to: { query: { tab: 'quiz' } } },
  review: { label: '오늘 복습하기 →', to: '/review' },
  map: { label: '코드 지도 보기 →', to: { query: { tab: 'structure' } } },
}
const action = computed(() => (kind.value ? ACTIONS[kind.value] : null))
// NU-1e AC-E1: 부모(분석 상세)가 탭 바 오른쪽 알약에 같은 행동을 보인다 (흐름·퀴즈를 두 번 부르지 않게)
watch(action, (value) => emit('decided', value ? { kind: kind.value, ...value } : null), {
  immediate: true,
})
const extras = computed(() => {
  if (kind.value !== 'review') return []
  const list = [{ key: 'concepts', label: '개념 카드 보기', to: { query: { tab: 'concepts' } } }]
  if (props.projectId != null) {
    list.push({
      key: 'interview',
      label: '이 프로젝트 면접 준비',
      to: `/projects/${props.projectId}/interview`,
    })
  }
  return list
})

// 못 불러오면 그 조건을 건너뛴다: 흐름은 "있다", 퀴즈는 "풀었다"로 본다
async function hasDoneFlow() {
  try {
    const flows = await fetchAnalysisFlows(props.analysisId)
    return !Array.isArray(flows) || flows.some((f) => f.status === 'DONE')
  } catch {
    return true
  }
}

async function quizUnsolved() {
  try {
    const quiz = await fetchAnalysisQuiz(props.analysisId)
    return quiz != null && quiz.lastAttempt == null
  } catch {
    return false
  }
}

async function decide() {
  const req = latest.begin()
  // UX-7 AC8: 입문은 AI로 새로 만드는 실행 흐름보다 이미 있는 퀴즈를 먼저 푼다
  if (props.level === 'BEGINNER' && props.quizStatus === 'READY') {
    const unsolved = await quizUnsolved()
    if (!req.isCurrent()) return
    if (unsolved) {
      kind.value = 'quiz'
      return
    }
  }
  const flowDone = await hasDoneFlow()
  if (!req.isCurrent()) return
  if (!flowDone) {
    kind.value = 'flow'
    return
  }
  if (props.quizStatus === 'READY') {
    const unsolved = await quizUnsolved()
    if (!req.isCurrent()) return
    if (unsolved) {
      kind.value = 'quiz'
      return
    }
  }
  kind.value = 'review'
}

onMounted(() => {
  if (props.mine) decide()
})

watch(
  () => [props.quizStatus, props.refreshKey],
  () => {
    if (props.mine) decide()
  },
)
</script>

<template>
  <!-- NU-1e AC-E1: 머리 오른쪽 "다음 할 일" 카드 (왼쪽 길 막대 + 큰 주 버튼). 탭 바 알약은 부모가 decided로 받아 그린다.
       NU-2 AC1: 640 미만은 시안 Q-Mobile처럼 낮게 (덧붙인 링크는 숨김) 해 탭 줄이 하단 탭 바 위 첫 화면에 들어오게 한다 -->
  <section
    v-if="action && !headless"
    class="relative overflow-hidden rounded-md border border-border bg-surface py-3 pr-4 pl-5 shadow-1 sm:py-5 sm:pr-5 sm:pl-6"
    aria-labelledby="next-action-title"
    data-section="next-action"
  >
    <span class="absolute inset-y-0 left-0 w-1 bg-primary" aria-hidden="true" />
    <h2 id="next-action-title" class="m-0 mb-1.5 text-xs font-semibold text-text-muted">
      다음 할 일
    </h2>
    <RouterLink
      :to="action.to"
      class="flex min-h-11 items-center justify-between gap-3 rounded-sm bg-primary px-4 text-base font-bold sm:min-h-13 sm:text-lg text-on-solid no-underline hover:bg-primary-pressed focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      :data-next="kind"
      data-e2e="next-action"
      >{{ action.label }}</RouterLink
    >
    <p
      v-if="extras.length"
      class="m-0 mt-4 hidden flex-col gap-1 border-t border-dashed border-border pt-3 sm:flex"
      data-next-extra
    >
      <template v-for="extra in extras" :key="extra.key">
        <span v-if="extra.key === 'interview'" class="text-sm font-semibold"
          >면접에서 “이 코드 왜 이렇게 짰어요?”를 들으면</span
        >
        <RouterLink
          :to="extra.to"
          class="inline-flex min-h-11 items-center font-semibold"
          :data-next-extra-link="extra.key"
          >{{ extra.label }}</RouterLink
        >
      </template>
    </p>
  </section>
</template>
