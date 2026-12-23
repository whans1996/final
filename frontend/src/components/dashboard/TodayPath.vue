<script setup>
// 대시보드 ① 오늘의 길 (NU-3 AC15·AC16, WP-7 AC24·AC25·AC27과 NU-1e AC-E5 길 연출을 이어받음).
// 학습 현황(learning-summary) 한 응답으로 그린다. 상태는 셋이다.
// - 분석이 0개인 새 회원(onboarding.analyzed=false): "첫 여정 5칸" 체크리스트(FR-1g AC84) + 주 버튼 "내 코드 분석 요청" 하나.
//   0만 있는 칸(오늘 복습 0개·0/3·연속 0일)은 그리지 않는다 (AC15)
// - 분석이 있는 회원: ① 오늘 복습 n개 → "복습 시작"(0이면 "오늘 복습할 카드가 없어요", AU-1 AC59) ② 오늘 진행 막대 "오늘 N개 했어요 / 목표 M개"(UX-7 AC3)
//   ③ 다음 개념(학습 경로 다음, 없으면 개념 카드 둘러보기) 세 칸의 한 줄 길 (AC16). 첫 여정 5칸이 남았으면 체크리스트를 길 위에 함께 둔다
// - 면접일이 있으면 길 아래에 "면접까지 D-n · 그날까지 복습 n개" 한 줄. 연속 기록·7일 축하는 FR-1g부터 위 연속 기록 카드(StreakCard)가 맡는다
// UX-18: 세 칸은 표지판이 붙은 줄이다. 새 회원은 첫 여정 다섯 칸이 큰 길이고 캐릭터가 첫 칸에 선다.
// 세 칸은 위에서 아래로 놓인 세 줄이다(이어서 하기 판 옆). 오늘 목표 줄의 짧은 길이 화면에 들어오면 한 번 그려진다(vn-rail-fill).
// 동작 줄이기면 다 그려진 채다.
import StateIcon from '@/components/common/StateIcon.vue'
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { ChevronRight } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import WaySign from '@/components/way/WaySign.vue'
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

// 길 연출: 들어오면 한 번
const PATH_MS = 1500
const PATH_DELAY_MS = 150
const trackEl = ref(null)
const { inView } = useInView(trackEl, { threshold: 0.3 })
const reduced = useReducedMotion()
const started = ref(false)
// 길은 불러오기 뒤에 생기므로 요소와 화면 안 여부를 함께 본다
watch(
  [inView, trackEl],
  ([value, el]) => {
    if (!value || !el || started.value) return
    started.value = true
  },
  { immediate: true, flush: 'post' },
)

const fillStyle = computed(() => {
  if (reduced.value) return undefined
  if (!started.value) return { transform: 'scaleX(0)' }
  return { animation: `vn-rail-fill ${PATH_MS}ms var(--vn-ease) ${PATH_DELAY_MS}ms both` }
})
const newMemberTitle = computed(() =>
  auth.user?.nickname ? `${auth.user.nickname} 님, 첫 길을 놓아 볼까요?` : '첫 길을 놓아 볼까요?',
)
/** 목표 점 (여섯 개까지만 점으로 보인다) */
const goalDots = computed(() => (goal.value.max <= 6 ? goal.value.max : 0))

const ROW =
  'flex min-w-0 flex-wrap items-center gap-x-4 gap-y-3 border-t-2 border-border py-4 first:border-t-0'
</script>

<template>
  <div class="flex h-full min-w-0 flex-col gap-4">
    <h2 class="sr-only">오늘의 길</h2>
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
      <!-- AC15 새 회원: 첫 여정 다섯 칸 + 주 버튼 하나만 -->
      <template v-if="isNew">
        <div class="flex flex-col gap-1 sm:items-center sm:text-center">
          <p class="m-0 min-w-0 text-xl font-black wrap-anywhere sm:text-[2rem]">
            {{ newMemberTitle }}
          </p>
          <p class="m-0 text-base text-text-muted">내 저장소 주소를 넣으면 길이 생겨요.</p>
        </div>
        <OnboardingSteps
          v-if="showChecklist"
          :onboarding="onboarding"
          :analysis-id="analysisId"
          large
        />
        <div class="flex flex-col items-center gap-1">
          <BaseButton
            to="/analyses/new"
            class="min-h-15 px-8! text-lg! max-sm:w-full"
            data-action="new-analysis"
            >내 코드 분석 요청</BaseButton
          >
          <RouterLink
            to="/samples"
            class="inline-flex min-h-11 items-center text-sm font-bold no-underline hover:underline"
            data-action="see-samples"
            >샘플 먼저 보기</RouterLink
          >
        </div>
      </template>

      <template v-else>
        <div ref="trackEl" class="flex min-w-0 flex-1 flex-col" data-role="today-path">
          <ol class="m-0 flex flex-1 list-none flex-col p-0">
            <li :class="ROW" data-stop="review" data-today-review>
              <WaySign :size="40" />
              <template v-if="summary.todayReviewCount > 0">
                <b class="min-w-0 flex-1 text-base">오늘 복습 {{ summary.todayReviewCount }}개</b>
                <BaseButton variant="secondary" size="sm" to="/review" data-action="start-review"
                  >복습 시작</BaseButton
                >
              </template>
              <!-- AU-1 AC59: 0장은 "끝"이 아니라 할 카드가 없는 것. UX-7 AC2: 막다른 칸 대신 새 개념 1장으로 잇는다 -->
              <template v-else>
                <b class="min-w-0 flex-1 text-base" data-message="no-review-today"
                  >오늘 복습할 카드가 없어요</b
                >
                <BaseButton
                  variant="secondary"
                  size="sm"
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
            <li :class="ROW" data-stop="goal" data-goal>
              <WaySign :size="40" :known="goal.met" />
              <div class="flex min-w-0 flex-1 flex-col">
                <b class="text-base">{{ goal.text }}</b>
                <small class="text-sm text-text-muted">
                  <StateIcon :state="goal.met ? 'done' : 'todo'" />
                  {{ goal.met ? '목표 달성' : `목표까지 ${goal.max - goal.done}개` }}
                </small>
              </div>
              <div
                role="progressbar"
                aria-label="오늘 학습 목표"
                aria-valuemin="0"
                :aria-valuemax="goal.max"
                :aria-valuenow="goal.now"
                :aria-valuetext="goal.text"
                class="relative h-6 w-32 shrink-0"
              >
                <span class="absolute inset-x-0 top-2 h-2 rounded-full bg-rail" />
                <span
                  class="absolute top-2 left-0 block h-2 overflow-hidden rounded-full"
                  data-role="goal-fill"
                  :style="{ width: `${goal.percent}%` }"
                >
                  <span
                    class="block h-full origin-left bg-way"
                    data-role="today-path-line"
                    aria-hidden="true"
                    :style="fillStyle"
                  />
                </span>
                <span
                  v-for="n in goalDots"
                  :key="n"
                  class="absolute top-0 size-6 -translate-x-full rounded-full border-4"
                  :class="n <= goal.now ? 'border-way bg-way' : 'border-rail bg-surface'"
                  :style="{ left: `${(n / goalDots) * 100}%` }"
                />
              </div>
            </li>
            <li :class="ROW" data-stop="next" data-next-concept>
              <WaySign :size="40" />
              <div class="flex min-w-0 flex-1 flex-col">
                <template v-if="summary.nextConcept">
                  <b class="text-base wrap-anywhere"
                    >다음 개념,
                    <RouterLink
                      :to="`/concepts/${summary.nextConcept.concept.id}`"
                      class="text-text no-underline hover:underline"
                      data-action="next-concept"
                      >{{ summary.nextConcept.concept.name }}</RouterLink
                    ></b
                  >
                  <small class="text-sm wrap-anywhere text-text-muted">
                    {{ summary.nextConcept.analysisTitle }} 학습 경로
                    {{ summary.nextConcept.stage }}번째
                  </small>
                </template>
                <template v-else>
                  <b class="text-base">다음 개념</b>
                  <RouterLink
                    to="/concepts"
                    class="inline-flex min-h-11 items-center self-start text-sm"
                    data-action="browse-concepts"
                  >
                    개념 카드 둘러보기
                  </RouterLink>
                </template>
              </div>
              <ChevronRight class="size-5 shrink-0" aria-hidden="true" />
            </li>
          </ol>
        </div>
        <p v-if="target" class="m-0 text-sm font-semibold" data-target>{{ target }}</p>
        <OnboardingSteps v-if="showChecklist" :onboarding="onboarding" :analysis-id="analysisId" />
      </template>
    </template>
  </div>
</template>
