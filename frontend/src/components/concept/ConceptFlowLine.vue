<script setup>
// 카드 상세의 학습 흐름 한 줄 (UC-8 L4): 선수 개념 → 이 개념 → 다음 개념.
// 선수 개념은 모두 보이고 학습함은 "✓" 글자를 붙인다. 다음 개념은 이 카드를 선수로 갖는 공개 카드(이름 순 5장).
// 둘 다 없으면 그리지 않는다. 오늘 복습 카드는 기존 PrerequisiteLine(학습하지 않은 선수만)을 그대로 쓴다
//
// NU-1f AC-F1 (시안 Q-Learn .q-flow): "먼저 보면 좋은 카드 — 지금 카드 — 다음 카드" 세 칸을 길 조각으로 잇는다.
// 이 화면의 대표 연출이다 (AC-G5): 화면에 들어올 때 한 번 앞 조각 → 지금 카드 → 뒤 조각 순서로 그리고, 빛 점 하나가
// 길을 한 번 지나간 뒤 사라진다. 나갔다 들어와도 다시 돌지 않는다. 동작 줄이기면 끝 상태로 바로 보이고 빛 점이 없다 (AC-G3).
// 길 조각·빛 점은 1024 이상 가로 배치에서만 보인다 (좁은 화면은 세 칸을 세로로 쌓는다).
import { computed, nextTick, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  /** 이 카드 이름 */
  name: { type: String, required: true },
  /** [{ id, name, learned }] */
  prerequisites: { type: Array, default: () => [] },
  /** [{ id, name, learned }] */
  nextConcepts: { type: Array, default: () => [] },
})

const root = ref(null)
const track = ref(null)
const { inView } = useInView(root, { threshold: 0.3 })
const reduced = useReducedMotion()

// 한 번 들어오면 그린 상태로 남는다
const started = ref(false)
watch(inView, (value) => value && (started.value = true), { immediate: true })

const motion = computed(() => {
  if (reduced.value) return 'reduced'
  return started.value ? 'play' : 'idle'
})

// 앞 조각 0.15초, 지금 카드 0.75초, 뒤 조각 0.95초에 시작한다 (시안 값)
const SEG_DELAYS = [150, 950]
function segStyle(index) {
  if (motion.value === 'reduced') return undefined
  if (motion.value === 'idle') return { transform: 'scaleX(0)' }
  return { animation: `vn-rail-fill 700ms var(--vn-ease) ${SEG_DELAYS[index]}ms both` }
}

const currentStyle = computed(() => {
  if (motion.value === 'reduced') return undefined
  if (motion.value === 'idle') return { transform: 'scale(0.75)' }
  return { animation: 'vn-rail-pop 450ms var(--vn-ease) 750ms both' }
})

// 빛 점은 길 폭을 재서 그 위를 한 번만 지나간다 (offset-path, 끝나면 지운다)
const dotDone = ref(false)
const trackWidth = ref(0)
watch(
  motion,
  async (value) => {
    if (value !== 'play') return
    await nextTick()
    trackWidth.value = track.value?.clientWidth ?? 0
  },
  { immediate: true },
)
const showDot = computed(() => motion.value === 'play' && !dotDone.value)
const dotStyle = computed(() => ({
  offsetPath: `path("M 0 0 H ${trackWidth.value}")`,
  offsetRotate: '0deg',
  opacity: 0,
  animation: 'vn-glow-once 1700ms var(--vn-ease) 150ms both',
}))

const hasSides = computed(() => props.prerequisites.length > 0 || props.nextConcepts.length > 0)

const GROUP_TITLE = 'm-0 text-sm font-semibold text-text-muted'
const CHIP =
  'inline-flex min-h-11 items-center rounded-sm border-2 border-border bg-bg px-4 py-2 text-[15px] font-semibold text-text no-underline hover:border-primary hover:bg-primary-soft'
// UX-18: 아직 안 간 길 위에 걸은 길(아스팔트)이 깔린다
const SEG = 'relative hidden h-5 border-y-2 border-(--road-next-edge) bg-(--road-next) lg:block'
</script>

<template>
  <nav
    v-if="hasSides"
    ref="root"
    aria-label="학습 흐름"
    data-role="concept-flow"
    :data-motion="motion"
    class="relative flex flex-col items-start gap-3 lg:grid lg:items-center lg:gap-0"
    :class="
      prerequisites.length
        ? 'lg:grid-cols-[minmax(0,1fr)_3rem_auto_3rem_minmax(0,1fr)]'
        : 'lg:grid-cols-[0_0_auto_3rem_minmax(0,1fr)]'
    "
  >
    <span
      ref="track"
      aria-hidden="true"
      class="pointer-events-none absolute inset-x-6 top-1/2 hidden h-0 lg:block"
    >
      <span
        v-if="showDot"
        data-role="flow-dot"
        aria-hidden="true"
        class="absolute top-0 left-0 size-3.5 rounded-full bg-way ring-[3px] ring-bg"
        :style="dotStyle"
        @animationend="dotDone = true"
      />
    </span>

    <div class="flex min-w-0 flex-col items-start gap-1.5 lg:items-end lg:text-right">
      <template v-if="prerequisites.length">
        <p :class="GROUP_TITLE">먼저 보면 좋은 카드</p>
        <ul class="m-0 flex list-none flex-wrap gap-1.5 p-0 lg:justify-end">
          <li v-for="p in prerequisites" :key="p.id">
            <RouterLink :to="`/concepts/${p.id}`" :class="CHIP" data-action="prerequisite"
              ><span v-if="p.learned" class="mr-1.5 text-success" aria-hidden="true">✓</span
              >{{ p.name }}<span v-if="p.learned" class="sr-only"> (학습함)</span></RouterLink
            >
          </li>
        </ul>
      </template>
    </div>
    <span v-if="prerequisites.length" :class="SEG" data-role="flow-seg" aria-hidden="true"
      ><i class="absolute -inset-y-0.5 inset-x-0 origin-left bg-(--road)" :style="segStyle(0)"
    /></span>
    <span v-else class="hidden lg:block" aria-hidden="true" />

    <p
      class="m-0 flex flex-col items-start gap-0.5 max-lg:hidden rounded-sm border-3 border-way bg-way-soft px-5 py-2.5 font-bold text-text lg:items-center"
      aria-current="page"
      data-role="flow-current"
      :style="currentStyle"
    >
      <small class="text-sm font-semibold">지금 카드</small>
      <span class="[overflow-wrap:anywhere]">{{ name }}</span>
    </p>

    <span v-if="nextConcepts.length" :class="SEG" data-role="flow-seg" aria-hidden="true"
      ><i
        class="absolute -inset-y-0.5 inset-x-0 origin-left bg-(--road)"
        :style="segStyle(prerequisites.length ? 1 : 0)"
    /></span>
    <span v-else class="hidden lg:block" aria-hidden="true" />
    <div class="flex min-w-0 flex-col items-start gap-1.5">
      <template v-if="nextConcepts.length">
        <p :class="GROUP_TITLE">다음 카드</p>
        <ul class="m-0 flex list-none flex-wrap gap-1.5 p-0">
          <li v-for="n in nextConcepts" :key="n.id">
            <RouterLink :to="`/concepts/${n.id}`" :class="CHIP" data-action="next-concept"
              ><span v-if="n.learned" class="mr-1.5 text-success" aria-hidden="true">✓</span
              >{{ n.name }}<span v-if="n.learned" class="sr-only"> (학습함)</span></RouterLink
            >
          </li>
        </ul>
      </template>
    </div>
  </nav>
</template>
