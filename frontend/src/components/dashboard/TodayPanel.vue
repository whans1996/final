<script setup>
// 대시보드 "오늘 할 일" (WP-7 AC27·AC24·AC25). 학습 현황(learning-summary)의 오늘 복습 수·목표량 진행·연속을 한 줄씩,
// 기념일이면 "7일 연속 학습했어요" 글자 배지 하나(폭죽·카운터 없음), 면접일이 있으면 "면접까지 D-8 · 그날까지 복습 n개",
// 그 옆(1024 이상)·아래에 이번 달 달력(LearningCalendar, 스스로 불러옴)을 둔다.
// UC-8 AC7: 학습 현황의 nextConcept가 있으면 "다음에 배울 개념" 칸(카드 링크 + "○○ 분석의 n단계")을 둔다.
// NU-1e AC-E5 (Q-Home-Analyze 보드 "오늘 할 일 길"): 칸마다 번호 역(1·2·3·4)을 두고 640 이상에서 가로 길로 잇는다.
// 길이 화면에 들어오면 왼→오로 한 번 그려지고(vn-rail-fill) 빛 점이 한 번 지나간다(vn-glow-once, 반복 없음).
// 동작 줄이기면 길이 다 그려진 채로 보이고 빛 점이 없다. 길·번호는 장식이라 aria-hidden이고, 읽을 글은 칸 안의 글자다.
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import LearningCalendar from '@/components/dashboard/LearningCalendar.vue'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { dDayLabel, todayInSeoul } from '@/utils/seoulDate'

const props = defineProps({
  summary: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
})

const emit = defineEmits(['retry'])

const met = computed(() => !!props.summary && props.summary.todayCount >= props.summary.dailyGoal)
const target = computed(() => {
  const s = props.summary
  if (!s?.targetDate) return null
  return `면접까지 ${dDayLabel(todayInSeoul(), s.targetDate)} · 그날까지 복습 ${s.plansBeforeTarget ?? 0}개`
})

// 길 위의 칸(역). 다음 개념·면접일은 있을 때만 칸이 생기고, 번호는 보이는 순서대로 붙인다
const stops = computed(() => {
  const s = props.summary
  if (!s) return []
  return ['review', 'goal', s.nextConcept ? 'next' : null, target.value ? 'target' : null].filter(
    Boolean,
  )
})
const stopNo = (key) => stops.value.indexOf(key) + 1
// Tailwind가 클래스를 찾을 수 있게 칸 수별로 그대로 적는다
const COLS = { 2: 'sm:grid-cols-2', 3: 'sm:grid-cols-3', 4: 'sm:grid-cols-4' }

// 길 연출: 들어오면 한 번. 빛 점은 길 폭(px)을 따라가므로 시작할 때 한 번 잰다 (한 번 지나가고 끝나서 다시 재지 않는다)
const PATH_MS = 1500
const PATH_DELAY_MS = 150
const trackEl = ref(null)
const glowSvg = ref(null)
const { inView } = useInView(trackEl, { threshold: 0.3 })
const reduced = useReducedMotion()
const started = ref(false)
const glowWidth = ref(0)
watch(
  inView,
  (value) => {
    if (!value || started.value) return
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
    <h2 class="m-0">오늘 할 일</h2>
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
    <div
      v-else-if="summary"
      class="grid grid-cols-1 items-start gap-9 lg:grid-cols-[minmax(0,1fr)_300px]"
    >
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
        <ol
          class="relative z-[1] m-0 grid list-none grid-cols-1 gap-5 p-0"
          :class="COLS[stops.length]"
        >
          <li :class="STOP" data-today-review>
            <span :class="NODE" class="bg-evidence text-on-solid" aria-hidden="true">{{
              stopNo('review')
            }}</span>
            <b class="text-lg">오늘 복습 {{ summary.todayReviewCount }}개</b>
            <BaseButton
              v-if="summary.todayReviewCount > 0"
              size="sm"
              to="/review"
              data-action="start-today"
            >
              시작
            </BaseButton>
          </li>
          <li :class="STOP" data-goal>
            <span :class="NODE" class="bg-surface text-evidence" aria-hidden="true">{{
              stopNo('goal')
            }}</span>
            <b class="text-lg"
              >오늘
              <span class="font-num"
                >{{ met ? '■' : '□' }} {{ summary.todayCount }} / {{ summary.dailyGoal }}</span
              ></b
            >
            <small class="text-sm text-text-muted">연속 {{ summary.streak }}일</small>
            <p v-if="summary.milestone" class="m-0" role="status" data-milestone>
              <BaseBadge tone="primary">{{ summary.milestone }}일 연속 학습했어요</BaseBadge>
            </p>
          </li>
          <li v-if="summary.nextConcept" :class="STOP" data-next-concept>
            <span :class="NODE" class="bg-surface text-evidence" aria-hidden="true">{{
              stopNo('next')
            }}</span>
            <b class="text-lg">다음에 배울 개념</b>
            <small class="text-sm text-text-muted">
              <RouterLink
                :to="`/concepts/${summary.nextConcept.concept.id}`"
                class="font-semibold"
                data-action="next-concept"
              >
                {{ summary.nextConcept.concept.name }}
              </RouterLink>
              · {{ summary.nextConcept.analysisTitle }} 분석의 {{ summary.nextConcept.stage }}단계
            </small>
          </li>
          <li v-if="target" :class="STOP">
            <span :class="NODE" class="bg-surface text-evidence" aria-hidden="true">{{
              stopNo('target')
            }}</span>
            <b class="text-lg" data-target>{{ target }}</b>
          </li>
        </ol>
      </div>
      <LearningCalendar />
    </div>
  </div>
</template>
