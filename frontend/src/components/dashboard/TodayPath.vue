<script setup>
// 대시보드 ① 오늘의 길 (NU-3 AC15·AC16, WP-7 AC24·AC25·AC27과 NU-1e AC-E5 길 연출을 이어받음).
// 학습 현황(learning-summary) 한 응답으로 그린다. 상태는 셋이다.
// - 분석이 0개인 새 회원(onboarding.analyzed=false): 큰 정거장 셋(샘플 걸어 보기 → 내 코드 분석 → 내 말로 설명)과
//   주 버튼 "내 코드 분석 요청" 하나, 길 옆 도구 (UX-16 AC20). 0만 있는 칸(오늘 복습 0개·0/3·연속 0일)은 그리지 않는다 (AC15)
// - 모양은 노선도 시안의 큰 원 정거장 + 굵은 길 (UX-16 AC20). 지금 할 정거장에 잉크 테두리, 지나온 길은 주황
// - 분석이 있는 회원: ① 오늘 복습 n개 → "복습 시작"(0이면 "오늘 복습할 카드가 없어요", AU-1 AC59) ② 오늘 진행 막대 "오늘 N개 했어요 / 목표 M개"(UX-7 AC3)
//   ③ 다음 개념(학습 경로 다음, 없으면 개념 카드 둘러보기) 세 칸의 한 줄 길 (AC16). 첫 여정 5칸이 남았으면 체크리스트를 길 위에 함께 둔다
// - 면접일이 있으면 길 아래에 "면접까지 D-n · 그날까지 복습 n개" 한 줄. 연속 기록·7일 축하는 FR-1g부터 위 연속 기록 카드(StreakCard)가 맡는다
// 길 연출: 화면에 들어오면 왼→오로 한 번 그려지고(vn-rail-fill) 빛 점이 한 번 지나간다(vn-glow-once, 반복 없음).
// 동작 줄이기면 길이 다 그려진 채이고 빛 점이 없다. 길·번호는 장식이라 aria-hidden이고 읽을 글은 칸 안의 글자다.
import StateIcon from '@/components/common/StateIcon.vue'
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import OnboardingSteps from '@/components/dashboard/OnboardingSteps.vue'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { firstJourneyDone } from '@/utils/firstJourney'
import { useAuthStore } from '@/stores/auth'
import { dDayLabel, todayInSeoul } from '@/utils/seoulDate'

const props = defineProps({
  /** LearningSummaryResponse. 불러오기 전이면 null */
  summary: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  /** 첫 여정의 지도·흐름 칸이 갈 분석 (대시보드 최근 분석) */
  analysisId: { type: Number, default: null },
})

const emit = defineEmits(['retry'])

const onboarding = computed(() => props.summary?.onboarding ?? null)
// 옛 응답(onboarding 없음)은 분석이 있는 회원으로 본다
const isNew = computed(() => !!onboarding.value && !onboarding.value.analyzed)
const auth = useAuthStore()
const showChecklist = computed(() => !firstJourneyDone(onboarding.value, auth.user?.id ?? null))

const goal = computed(() => {
  const s = props.summary
  const max = Math.max(1, s?.dailyGoal ?? 0)
  const done = s?.todayCount ?? 0
  const now = Math.min(done, max)
  return {
    done,
    max,
    now,
    met: done >= max,
    percent: Math.round((now / max) * 100),
    // UX-7 AC3: 퀴즈 답·복습 평가를 함께 세므로 카드 단위 "장"이 아니라 "개"
    text: `오늘 ${done}개 했어요 / 목표 ${max}개`,
  }
})

const target = computed(() => {
  const s = props.summary
  if (!s?.targetDate) return null
  return `면접까지 ${dDayLabel(todayInSeoul(), s.targetDate)} · 그날까지 복습 ${s.plansBeforeTarget ?? 0}개`
})

// 길 연출: 들어오면 한 번. 빛 점은 길 폭(px)을 따라가므로 시작할 때 한 번 잰다
const PATH_MS = 1500
const PATH_DELAY_MS = 150
const trackEl = ref(null)
const glowSvg = ref(null)
const { inView } = useInView(trackEl, { threshold: 0.3 })
const reduced = useReducedMotion()
const started = ref(false)
const glowWidth = ref(0)
// 길은 불러오기 뒤에 생기므로 요소와 화면 안 여부를 함께 본다
watch(
  [inView, trackEl],
  ([value, el]) => {
    if (!value || !el || started.value) return
    started.value = true
    glowWidth.value = Math.round(glowSvg.value?.getBoundingClientRect?.().width ?? 0)
  },
  { immediate: true, flush: 'post' },
)

const fillStyle = computed(() => {
  if (reduced.value) return undefined
  if (!started.value) return { transform: 'scaleX(0)' }
  return { animation: `vn-rail-fill ${PATH_MS}ms var(--vn-ease) ${PATH_DELAY_MS}ms both` }
})
const showGlow = computed(() => started.value && !reduced.value)
const glowStyle = computed(() => ({
  offsetPath: `path("M0 8 H${glowWidth.value}")`,
  offsetRotate: '0deg',
  opacity: 0,
  animation: `vn-glow-once ${PATH_MS}ms var(--vn-ease) ${PATH_DELAY_MS}ms both`,
}))

// 지금 정거장: 복습할 카드 → 오늘 목표 → 다음 개념 순으로 처음 남은 것
const current = computed(() => {
  if ((props.summary?.todayReviewCount ?? 0) > 0) return 0
  return goal.value.met ? 2 : 1
})
// 지나온 길 길이 (첫 정거장 가운데 → 지금 정거장 가운데). style은 그리기 연출이 쓰므로 class로 둔다
const FILL_WIDTH = ['w-0', 'w-1/3', 'w-2/3']

const FIRST = [
  { key: 'sample', title: '샘플 걸어 보기', desc: '로그인 흐름 4단계', to: '/samples' },
  { key: 'analyze', title: '내 코드 분석', desc: '저장소 주소 하나' },
  { key: 'explain', title: '내 말로 설명', desc: '면접 질문 답하기', to: '/interview' },
]
const TOOLS = [
  { key: 'map', label: '코드 지도', to: '/analyses' },
  { key: 'concepts', label: '개념 카드', to: '/concepts' },
  { key: 'review', label: '복습', to: '/review' },
]

// 640 미만은 원을 왼쪽에 두고 세로로, 이상은 원 아래 글을 가운데 정렬
const STOP =
  'relative flex min-w-0 items-center gap-4 sm:flex-col sm:items-center sm:gap-5 sm:px-3 sm:text-center'
const STOP_BODY = 'flex min-w-0 flex-col items-start gap-2 sm:items-center'
const CIRCLE =
  'relative z-[1] grid size-18 shrink-0 place-items-center rounded-full text-2xl font-black sm:size-35'
const circleTone = (i, now) => {
  if (i < now) return 'bg-way text-on-yel'
  if (i === now) return 'bg-way text-on-yel outline-8 outline-text'
  return 'border-8 border-border-input bg-surface text-text'
}
</script>

<template>
  <div class="flex flex-col gap-5">
    <h2 v-if="!isNew" class="sr-only">오늘의 길</h2>
    <p v-if="loading" role="status" class="m-0 text-text-muted">불러오는 중…</p>
    <div v-else-if="error">
      <p class="mb-2 text-danger" role="alert">{{ error }}</p>
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="retry-today-panel"
        @click="emit('retry')"
      >
        다시 시도
      </BaseButton>
    </div>
    <template v-else-if="summary">
      <!-- AC15 새 회원: 정거장 셋과 주 버튼 하나. 첫 여정 5칸은 분석이 끝난 뒤부터 (UX-16 AC17) -->
      <template v-if="isNew">
        <div class="relative" data-role="first-path">
          <span
            class="absolute inset-x-[16.666%] top-[62px] hidden h-4 rounded-full bg-border sm:block"
            aria-hidden="true"
          />
          <ol
            class="relative m-0 grid list-none grid-cols-1 gap-6 p-0 sm:grid-cols-3 sm:gap-0"
            aria-label="길 순서"
          >
            <li v-for="(s, i) in FIRST" :key="s.key" :class="STOP" :data-station="s.key">
              <span :class="[CIRCLE, circleTone(i, 1)]" aria-hidden="true">{{ i + 1 }}</span>
              <div :class="STOP_BODY">
                <b class="text-lg sm:text-xl">{{ s.title }}</b>
                <span class="text-sm text-text-muted">{{ s.desc }}</span>
                <span v-if="s.key === 'analyze'" data-coach="analyze-start">
                  <BaseButton to="/analyses/new" data-action="new-analysis"
                    >내 코드 분석 요청</BaseButton
                  >
                </span>
                <RouterLink
                  v-else-if="s.key === 'sample'"
                  :to="s.to"
                  class="inline-flex min-h-11 items-center font-bold"
                  data-coach="first-flow"
                  >샘플 열기 →</RouterLink
                >
                <RouterLink v-else :to="s.to" class="inline-flex min-h-11 items-center font-bold"
                  >면접 질문 →</RouterLink
                >
              </div>
            </li>
          </ol>
        </div>
        <ul class="m-0 flex list-none flex-wrap justify-center gap-2 p-0" aria-label="길 옆 도구">
          <li v-for="tool in TOOLS" :key="tool.key">
            <RouterLink
              :to="tool.to"
              class="inline-flex min-h-11 items-center rounded-full bg-surface px-5 text-sm font-bold text-text no-underline hover:bg-way-soft"
              :data-tool="tool.key"
              :data-coach="
                tool.key === 'map' ? 'map' : tool.key === 'review' ? 'today-path' : undefined
              "
              >{{ tool.label }}</RouterLink
            >
          </li>
        </ul>
      </template>

      <template v-else>
        <OnboardingSteps v-if="showChecklist" :onboarding="onboarding" :analysis-id="analysisId" />
        <div ref="trackEl" class="relative pt-2" data-role="today-path">
          <!-- 길: 굵은 바탕 선 위에 지나온 만큼 주황 선이 한 번 그려지고 빛 점이 한 번 지나간다 (640 미만은 세로라 선을 숨긴다) -->
          <span
            class="absolute inset-x-[16.666%] top-[70px] hidden h-4 rounded-full bg-border sm:block"
            aria-hidden="true"
          />
          <span
            class="absolute top-[70px] left-[16.666%] hidden h-4 origin-left rounded-full bg-way sm:block"
            :class="FILL_WIDTH[current]"
            aria-hidden="true"
            data-role="today-path-line"
            :style="fillStyle"
          />
          <svg
            ref="glowSvg"
            class="pointer-events-none absolute inset-x-[16.666%] top-[70px] z-[2] hidden h-4 overflow-visible sm:block"
            aria-hidden="true"
            focusable="false"
          >
            <g v-if="showGlow" data-role="today-glow" :style="glowStyle">
              <circle r="9" class="fill-path-glow" opacity="0.3" />
              <circle r="5" class="fill-path-glow" />
            </g>
          </svg>
          <ol class="relative m-0 grid list-none grid-cols-1 gap-6 p-0 sm:grid-cols-3 sm:gap-0">
            <li :class="STOP" data-stop="review" data-today-review>
              <span :class="[CIRCLE, circleTone(0, current)]" aria-hidden="true">1</span>
              <div :class="STOP_BODY">
                <template v-if="summary.todayReviewCount > 0">
                  <b class="text-lg sm:text-xl">오늘 복습 {{ summary.todayReviewCount }}개</b>
                  <BaseButton size="sm" to="/review" data-action="start-review"
                    >복습 시작</BaseButton
                  >
                </template>
                <!-- AU-1 AC59: 0장은 "끝"이 아니라 할 카드가 없는 것. UX-7 AC2: 막다른 칸 대신 새 개념 1장으로 잇는다 -->
                <template v-else>
                  <b class="text-lg sm:text-xl" data-message="no-review-today"
                    >오늘 복습할 카드가 없어요</b
                  >
                  <BaseButton
                    size="sm"
                    variant="secondary"
                    :to="
                      summary.nextConcept
                        ? `/concepts/${summary.nextConcept.concept.id}`
                        : '/concepts'
                    "
                    data-action="learn-new-concept"
                  >
                    새 개념 1장 배우기
                  </BaseButton>
                </template>
              </div>
            </li>
            <li :class="STOP" data-stop="goal" data-goal>
              <span :class="[CIRCLE, circleTone(1, current)]" aria-hidden="true">2</span>
              <div :class="[STOP_BODY, 'w-full']">
                <b class="text-lg sm:text-xl">{{ goal.text }}</b>
                <div
                  role="progressbar"
                  aria-label="오늘 학습 목표"
                  aria-valuemin="0"
                  :aria-valuemax="goal.max"
                  :aria-valuenow="goal.now"
                  :aria-valuetext="goal.text"
                  class="h-2 w-full max-w-48 overflow-hidden rounded-full bg-border"
                >
                  <span
                    class="block h-full bg-way"
                    data-role="goal-fill"
                    :style="{ width: `${goal.percent}%` }"
                  />
                </div>
                <small class="text-sm text-text-muted">
                  <StateIcon :state="goal.met ? 'done' : 'todo'" />
                  {{ goal.met ? '목표 달성' : `목표까지 ${goal.max - goal.done}개` }}
                </small>
              </div>
            </li>
            <li :class="STOP" data-stop="next" data-next-concept>
              <span :class="[CIRCLE, circleTone(2, current)]" aria-hidden="true">3</span>
              <div :class="STOP_BODY">
                <b class="text-lg sm:text-xl">다음 개념</b>
                <template v-if="summary.nextConcept">
                  <RouterLink
                    :to="`/concepts/${summary.nextConcept.concept.id}`"
                    class="font-bold"
                    data-action="next-concept"
                    >{{ summary.nextConcept.concept.name }}</RouterLink
                  >
                  <small class="text-sm text-text-muted">
                    {{ summary.nextConcept.analysisTitle }} 학습 경로
                    {{ summary.nextConcept.stage }}번째
                  </small>
                </template>
                <RouterLink v-else to="/concepts" class="text-sm" data-action="browse-concepts">
                  개념 카드 둘러보기
                </RouterLink>
              </div>
            </li>
          </ol>
        </div>
        <p v-if="target" class="m-0 text-center text-sm" data-target>{{ target }}</p>
      </template>
    </template>
  </div>
</template>
