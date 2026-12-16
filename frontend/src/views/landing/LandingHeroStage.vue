<script>
// 랜딩 히어로 무대 (NU-1d AC-D1·AC-D5, 시안 Q-Landing 연출 1 "물음표가 길로").
// "?" 한 획을 그린 뒤 그 꼬리가 길이 되어 층 4장(필터·설정 → 컨트롤러 → 서비스 → 저장소·DB)의 파일을 차례로 지나 끝점에 닿는다
// (QPath 2.4초 한 번). 길이 지나는 파일은 지나갈 때 켜지고, 그 뒤 반복은 길 위 빛 점 하나뿐이다(QPath glow, 화면 밖 멈춤).
// 연출이 끝나면 포인터를 따라 지도가 ±6° 기운다(usePointerTilt). 동작 줄이기면 처음부터 끝 상태이고 기울지 않는다.
// 층 파일은 시연 저장소 studymate(DS-09 demo 분할, data/demo/team-repo)의 실제 파일 이름이다. 새 API 없음.
// 판은 aria-hidden이고, 읽을 글(요청이 지나가는 파일 순서)은 아래 평면 목록이 맡는다.
// 무대 안 좌표는 600×640 상자 기준이다. 좁은 화면은 상자를 통째로 줄인다(scale). 길은 3D로 놓인 파일 타일의 화면 위치를 재서
// 만들고(재지 못하는 jsdom은 기본 위치), 크기·글꼴·기울기가 바뀌면 다시 잰다.

export const W = 600
export const H = 640
export const INTRO_MS = 2400
/** 길이 층의 파일을 지나는 시점 (그리기 시간에 대한 비율, 위층부터) */
export const LIT_AT = [0.5, 0.66, 0.8, 0.93]

export const LAYERS = [
  {
    name: '필터·설정',
    en: 'FILTER · CONFIG',
    files: [
      'SecurityConfig.java',
      'JwtAuthenticationFilter.java',
      'JwtTokenProvider.java',
      'application.yml',
    ],
    route: 1,
  },
  {
    name: '컨트롤러',
    en: 'CONTROLLER',
    files: ['AuthController.java', 'StudyController.java'],
    route: 1,
  },
  { name: '서비스', en: 'SERVICE', files: ['AuthService.java', 'StudyService.java'], route: 1 },
  {
    name: '저장소·DB',
    en: 'REPOSITORY',
    files: [
      'UserRepository.java',
      'StudyRepository.java',
      'StudyMemberRepository.java',
      'RefreshTokenRepository.java',
    ],
    route: 2,
  },
]
export const ROUTE = LAYERS.map((layer) => layer.files[layer.route])

/** "?" 한 획 (위 고리 → 꺾임 → 꼬리 끝 100,194). 길은 이 꼬리에서 이어진다 */
export const QUESTION_D =
  'M 40 104 C 40 58 72 30 104 30 C 140 30 166 56 166 90 C 166 124 140 136 122 147 C 106 157 100 170 100 194'
const TAIL = [100, 194]
/** 재지 못할 때(jsdom·첫 그림) 쓰는 파일 타일 위치 */
const FALLBACK = [
  [262, 214],
  [286, 300],
  [312, 386],
  [350, 478],
]

const f = (n) => Math.round(n * 10) / 10

/**
 * "?" 꼬리에서 시작해 파일 타일 위치들을 차례로 지나 마지막 파일 아래 끝점까지 가는 길.
 * @param {number[][]} points 위층부터 [x, y]
 */
export function routePath(points) {
  let d = QUESTION_D
  let prev = TAIL
  points.forEach(([x, y], i) => {
    if (i === 0) {
      d += ` C ${f(prev[0])} ${f(prev[1] + 70)} ${f(x - 120)} ${f(y)} ${f(x)} ${f(y)}`
    } else {
      // 위아래로만 휘는 S자: 파일 사이를 고리 없이 잇는다
      const dy = y - prev[1]
      d += ` C ${f(prev[0])} ${f(prev[1] + dy * 0.5)} ${f(x)} ${f(y - dy * 0.5)} ${f(x)} ${f(y)}`
    }
    prev = [x, y]
  })
  const end = [prev[0] + 26, prev[1] + 64]
  d += ` C ${f(prev[0] + 6)} ${f(prev[1] + 30)} ${f(end[0] - 10)} ${f(end[1] - 24)} ${f(end[0])} ${f(end[1])}`
  return d
}
</script>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ArrowRight } from 'lucide-vue-next'
import QPath from '@/components/motion/QPath.vue'
import { useInView } from '@/composables/useInView'
import { usePointerTilt } from '@/composables/usePointerTilt'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  // ?motion=off (ui-check·PR 스크린샷): 동작 줄이기처럼 처음부터 끝 상태, 빛 점·기울기 없음
  still: { type: Boolean, default: false },
})

const motionReduced = useReducedMotion()
const reduced = computed(() => motionReduced.value || props.still)
const stage = ref(null)
const box = ref(null)
// 길이 지나는 파일 타일의 기준점 (렌더에는 쓰지 않는다)
const anchors = []

const { inView } = useInView(stage, { threshold: 0.2 })
const { style: tiltStyle } = usePointerTilt(stage)

const lit = ref(reduced.value ? ROUTE.length : 0)
const phase = ref(reduced.value ? 'done' : 'draw')
const points = ref(FALLBACK)
const scale = ref(1)

const d = computed(() => routePath(points.value))
const end = computed(() => {
  const last = points.value.at(-1)
  return [last[0] + 26, last[1] + 64]
})

// 지도 판: 연출이 끝난 뒤에만 포인터 기울기를 받는다
const sceneStyle = computed(() =>
  phase.value === 'done' && !reduced.value
    ? tiltStyle.value
    : { '--tilt-x': '0deg', '--tilt-y': '0deg' },
)

let timers = []
function finish() {
  timers.forEach(clearTimeout)
  timers = []
  lit.value = ROUTE.length
  phase.value = 'done'
}
function start() {
  if (reduced.value) return finish()
  LIT_AT.forEach((at, i) => {
    timers.push(setTimeout(() => (lit.value = Math.max(lit.value, i + 1)), INTRO_MS * at))
  })
  timers.push(setTimeout(finish, INTRO_MS))
}

// 한 번 들어오면 시작한다 (QPath도 같은 때 그리기 시작한다)
let started = false
watch(
  inView,
  (value) => {
    if (!value || started) return
    started = true
    start()
  },
  { immediate: true },
)
watch(reduced, (value) => value && finish())

// 파일 타일의 화면 위치를 무대 상자(600×640) 좌표로 잰다
let frame = 0
function measure() {
  frame = 0
  const el = box.value
  const rect = el?.getBoundingClientRect?.()
  if (!rect?.width) return
  const s = rect.width / W
  const next = anchors.map((a) => {
    const r = a?.getBoundingClientRect?.()
    return r ? [(r.left - rect.left) / s, (r.top + r.height / 2 - rect.top) / s] : null
  })
  if (next.length === ROUTE.length && next.every(Boolean))
    points.value = next.map(([x, y]) => [f(x), f(y)])
}
function remeasure() {
  if (frame || typeof requestAnimationFrame !== 'function') return
  frame = requestAnimationFrame(measure)
}

// 좁은 화면은 상자를 통째로 줄인다 (폭 600 미만)
function resize() {
  const width = stage.value?.clientWidth
  if (width) scale.value = Math.min(1, width / W)
  remeasure()
}

// 파일이 켜지면 타일이 떠오르므로(translateZ) 다시 잰다: 켜질 때 한 번, 떠오르기가 끝날 때(transitionend) 한 번.
// 끝(done)이 되면 기울기가 0°에서 지금 값으로 바뀌므로 그때도 잰다
watch(tiltStyle, remeasure)
watch([lit, phase], () => nextTick(remeasure))
watch(scale, () => nextTick(remeasure))

let observer = null
onMounted(() => {
  resize()
  if (typeof ResizeObserver === 'function' && stage.value) {
    observer = new ResizeObserver(resize)
    observer.observe(stage.value)
  }
  document.fonts?.ready?.then?.(remeasure)
})
onBeforeUnmount(() => {
  timers.forEach(clearTimeout)
  observer?.disconnect()
  if (frame) cancelAnimationFrame(frame)
})

function setAnchor(i) {
  return (el) => {
    anchors[i] = el
  }
}

const planes = LAYERS.map((layer, i) => ({ ...layer, z: (LAYERS.length - 1 - i) * 100 }))
</script>

<template>
  <div class="flex min-w-0 flex-col gap-3">
    <div
      ref="stage"
      data-role="hero-stage"
      :data-phase="phase"
      class="relative w-full touch-pan-y"
      :style="{ height: `${H * scale}px` }"
    >
      <div
        ref="box"
        class="absolute top-0 left-1/2 origin-top"
        :style="{
          width: `${W}px`,
          height: `${H}px`,
          transform: `translateX(-50%) scale(${scale})`,
        }"
      >
        <div
          data-role="hero-scene"
          aria-hidden="true"
          class="absolute inset-0 [perspective:1900px] [perspective-origin:50%_20%]"
          :style="sceneStyle"
        >
          <div
            data-role="hero-map"
            class="absolute top-[440px] left-[340px] h-[190px] w-[340px] [transform-style:preserve-3d]"
            :style="{
              transform:
                'translate(-50%, -50%) rotateX(calc(55deg + var(--tilt-x, 0deg))) rotateZ(calc(-45deg + var(--tilt-y, 0deg)))',
            }"
          >
            <div
              v-for="(plane, i) in planes"
              :key="plane.name"
              :data-layer="plane.name"
              class="absolute inset-0 flex flex-col justify-between gap-2 rounded-md border-[1.5px] border-evidence/30 bg-surface/85 px-4 py-3 shadow-1 [transform-style:preserve-3d]"
              :style="{ transform: `translateZ(${plane.z}px)` }"
            >
              <p class="m-0 flex items-baseline gap-2 text-base font-bold text-text">
                {{ plane.name }}
                <small class="font-num text-xs font-bold tracking-wider text-text-muted">{{
                  plane.en
                }}</small>
              </p>
              <div class="flex flex-wrap gap-2 [transform-style:preserve-3d]">
                <span
                  v-for="(file, j) in plane.files"
                  :key="file"
                  :data-route="j === plane.route ? i : undefined"
                  @transitionend="j === plane.route && remeasure()"
                  :data-lit="j === plane.route ? String(lit > i) : undefined"
                  class="relative rounded-sm border-[1.5px] px-2.5 py-2 font-mono text-xs leading-none font-bold"
                  :class="
                    j !== plane.route
                      ? 'border-border-input bg-surface text-text'
                      : lit > i
                        ? 'border-evidence bg-evidence text-on-solid shadow-1'
                        : 'border-dashed border-evidence bg-surface text-text'
                  "
                  :style="
                    j === plane.route && lit > i && !reduced
                      ? {
                          transform: 'translateZ(16px)',
                          transition:
                            'transform var(--vn-dur-ui) var(--vn-ease), background-color var(--vn-dur-ui)',
                        }
                      : j === plane.route && lit > i
                        ? { transform: 'translateZ(16px)' }
                        : undefined
                  "
                  ><i
                    v-if="j === plane.route"
                    :ref="setAnchor(i)"
                    class="absolute top-1/2 -left-0.5 size-px"
                  />{{ file }}</span
                >
              </div>
            </div>
          </div>

          <QPath
            :d="d"
            :view-box="`0 0 ${W} ${H}`"
            :draw-ms="INTRO_MS"
            :stroke-width="5"
            :glow="!props.still"
            :threshold="0.2"
            class="pointer-events-none absolute inset-0 size-full"
          />
          <svg
            :viewBox="`0 0 ${W} ${H}`"
            class="pointer-events-none absolute inset-0 size-full overflow-visible"
            focusable="false"
          >
            <circle
              v-for="(point, i) in points"
              v-show="lit > i"
              :key="i"
              :cx="point[0]"
              :cy="point[1]"
              r="5"
              class="fill-bg stroke-evidence"
              stroke-width="3"
            />
            <g v-show="phase === 'done'">
              <circle
                :cx="end[0]"
                :cy="end[1]"
                r="18"
                fill="none"
                class="stroke-evidence"
                stroke-width="2"
                opacity="0.5"
              />
              <circle :cx="end[0]" :cy="end[1]" r="10" class="fill-evidence" />
            </g>
          </svg>
        </div>
      </div>
    </div>

    <div class="flex flex-col gap-1.5 text-sm text-text-muted">
      <p class="m-0">
        <span class="font-mono text-text">studymate</span>의 스터디 참여 요청이 지나가는 길
      </p>
      <ol
        aria-label="요청이 지나가는 파일 순서"
        class="m-0 flex list-none flex-wrap items-center gap-x-2 gap-y-1.5 p-0"
      >
        <li v-for="(file, i) in ROUTE" :key="file" class="inline-flex items-center gap-2">
          <span class="font-mono text-xs text-text">{{ file }}</span>
          <ArrowRight v-if="i < ROUTE.length - 1" class="size-4 text-evidence" aria-hidden="true" />
        </li>
      </ol>
    </div>
  </div>
</template>
