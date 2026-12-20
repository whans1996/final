<script setup>
// 대시보드 ① 오늘의 길 (NU-3 AC15·AC16, WP-7 AC24·AC25·AC27과 NU-1e AC-E5 길 연출을 이어받음).
// 학습 현황(learning-summary) 한 응답으로 그린다. 상태는 셋이다.
// - 분석이 0개인 새 회원(onboarding.analyzed=false): "처음 오셨네요" 체크리스트 + 주 버튼 "내 코드 분석 요청" 하나.
//   0만 있는 칸(오늘 복습 0개·0/3·연속 0일)은 그리지 않는다 (AC15)
// - 분석이 있는 회원: ① 오늘 복습 n개 → "복습 시작"(0이면 "오늘 복습할 카드가 없어요", AU-1 AC59) ② 오늘 진행 막대 "오늘 N개 했어요 / 목표 M개"(UX-7 AC3)
//   ③ 다음 개념(학습 경로 다음, 없으면 개념 카드 둘러보기) 세 칸의 한 줄 길 (AC16). 퀴즈를 아직 안 풀었으면 체크리스트를 길 위에 함께 둔다
// - 면접일이 있으면 길 아래에 "면접까지 D-n · 그날까지 복습 n개" 한 줄, 연속 기념일이면 ② 안에 글자 배지 하나
// 길 연출: 화면에 들어오면 왼→오로 한 번 그려지고(vn-rail-fill) 빛 점이 한 번 지나간다(vn-glow-once, 반복 없음).
// 동작 줄이기면 길이 다 그려진 채이고 빛 점이 없다. 길·번호는 장식이라 aria-hidden이고 읽을 글은 칸 안의 글자다.
import StateIcon from '@/components/common/StateIcon.vue'
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import OnboardingSteps from '@/components/dashboard/OnboardingSteps.vue'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { onboardingDone } from '@/utils/onboarding'
import { dDayLabel, todayInSeoul } from '@/utils/seoulDate'

const props = defineProps({
  /** LearningSummaryResponse. 불러오기 전이면 null */
  summary: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
})

const emit = defineEmits(['retry'])

const onboarding = computed(() => props.summary?.onboarding ?? null)
// 옛 응답(onboarding 없음)은 분석이 있는 회원으로 본다
const isNew = computed(() => !!onboarding.value && !onboarding.value.analyzed)
const showChecklist = computed(() => !onboardingDone(onboarding.value))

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

const NODE =
  'absolute top-0 left-0 z-[1] flex size-9 items-center justify-center rounded-full border-2 border-evidence font-num text-sm font-bold'
// 640 미만은 번호 원을 제목 왼쪽에 두고(세로로 길어지지 않게, NU-1e 화면 점검), 이상은 길 위에 둔다
const STOP = 'relative flex min-w-0 flex-col items-start gap-1.5 min-h-9 pl-12 sm:pt-12 sm:pl-0'
</script>

<template>
  <div class="flex flex-col gap-3">
    <h2 class="m-0">오늘의 길</h2>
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
      <OnboardingSteps
        v-if="showChecklist"
        :onboarding="onboarding"
        :continue-quiz="summary.continueQuizzes?.[0] ?? null"
      />

      <!-- AC15 새 회원: 주 버튼 하나만 -->
      <div v-if="isNew">
        <BaseButton to="/analyses/new" data-action="new-analysis">내 코드 분석 요청</BaseButton>
      </div>

      <template v-else>
        <div ref="trackEl" class="relative" data-role="today-path">
          <!-- 길: 회색 바탕 선 위에 파란 선이 한 번 그려지고 빛 점이 한 번 지나간다 (640 미만은 칸이 세로로 쌓여 선을 숨긴다) -->
          <span
            class="absolute inset-x-[18px] top-[17px] hidden h-0.5 bg-border sm:block"
            aria-hidden="true"
          />
          <span
            class="absolute inset-x-[18px] top-[17px] hidden h-0.5 origin-left bg-evidence sm:block"
            aria-hidden="true"
            data-role="today-path-line"
            :style="fillStyle"
          />
          <svg
            ref="glowSvg"
            class="pointer-events-none absolute inset-x-[18px] top-[10px] z-[2] hidden h-4 overflow-visible sm:block"
            aria-hidden="true"
            focusable="false"
          >
            <g v-if="showGlow" data-role="today-glow" :style="glowStyle">
              <circle r="9" class="fill-path-glow" opacity="0.3" />
              <circle r="5" class="fill-path-glow" />
            </g>
          </svg>
          <ol class="relative z-[1] m-0 grid list-none grid-cols-1 gap-5 p-0 sm:grid-cols-3">
            <li :class="STOP" data-stop="review" data-today-review>
              <span :class="NODE" class="bg-evidence text-on-solid" aria-hidden="true">1</span>
              <template v-if="summary.todayReviewCount > 0">
                <b class="text-lg">오늘 복습 {{ summary.todayReviewCount }}개</b>
                <BaseButton size="sm" to="/review" data-action="start-review">복습 시작</BaseButton>
              </template>
              <!-- AU-1 AC59: 0장은 "끝"이 아니라 할 카드가 없는 것. UX-7 AC2: 막다른 칸 대신 새 개념 1장으로 잇는다 -->
              <template v-else>
                <b class="text-lg" data-message="no-review-today">오늘 복습할 카드가 없어요</b>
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
            </li>
            <li :class="STOP" class="w-full" data-stop="goal" data-goal>
              <span :class="NODE" class="bg-surface text-evidence" aria-hidden="true">2</span>
              <b class="text-lg">{{ goal.text }}</b>
              <div
                role="progressbar"
                aria-label="오늘 학습 목표"
                aria-valuemin="0"
                :aria-valuemax="goal.max"
                :aria-valuenow="goal.now"
                :aria-valuetext="goal.text"
                class="h-2 w-full max-w-60 overflow-hidden rounded-full border border-border-input bg-surface"
              >
                <span
                  class="block h-full bg-evidence"
                  data-role="goal-fill"
                  :style="{ width: `${goal.percent}%` }"
                />
              </div>
              <small class="text-sm text-text-muted">
                <StateIcon :state="goal.met ? 'done' : 'todo'" />
                {{ goal.met ? '목표 달성' : `목표까지 ${goal.max - goal.done}개` }}
                <template v-if="summary.streak > 0"> · 연속 {{ summary.streak }}일</template>
              </small>
              <p v-if="summary.milestone" class="m-0" role="status" data-milestone>
                <BaseBadge tone="primary">{{ summary.milestone }}일 연속 학습했어요</BaseBadge>
              </p>
            </li>
            <li :class="STOP" data-stop="next" data-next-concept>
              <span :class="NODE" class="bg-surface text-evidence" aria-hidden="true">3</span>
              <b class="text-lg">다음 개념</b>
              <small v-if="summary.nextConcept" class="text-sm text-text-muted">
                <RouterLink
                  :to="`/concepts/${summary.nextConcept.concept.id}`"
                  class="font-semibold"
                  data-action="next-concept"
                  >{{ summary.nextConcept.concept.name }}</RouterLink
                >
                · {{ summary.nextConcept.analysisTitle }} 학습 경로
                {{ summary.nextConcept.stage }}번째
              </small>
              <RouterLink v-else to="/concepts" class="text-sm" data-action="browse-concepts">
                개념 카드 둘러보기
              </RouterLink>
            </li>
          </ol>
        </div>
        <p v-if="target" class="m-0 text-sm" data-target>{{ target }}</p>
      </template>
    </template>
  </div>
</template>
