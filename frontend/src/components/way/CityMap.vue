<script setup>
// 동네 지도 (UX-18 AC9~AC13). 층은 구역, 파일 묶음은 건물, 고른 흐름은 큰길 위 주황 길이다.
// - 구역 이름·건물을 누르면 그 구역이 커지고 파일이 하나씩 보인다. 파일을 누르면 select-file(파일 보기)
// - "다음 건물로 걷기"를 누르면 캐릭터가 길을 따라 걷고, 멈춘 건물의 파일이 하는 일이 아래 칸에 나온다
// - 파일을 다 읽은 건물에는 깃발이 선다 (readIds)
// - touring이면 캐릭터가 네 가지를 차례로 짚는다. 지도 안만 어둡게 하고 누르는 것을 막지 않는다. Esc·건너뛰기·걷기로 닫힌다
// 건물·구역은 모두 버튼이고, 길의 차례는 글 목록으로도 둔다 (그림은 읽지 않는다).
import {
  computed,
  nextTick,
  onBeforeUnmount,
  onMounted,
  ref,
  shallowRef,
  useTemplateRef,
  watch,
} from 'vue'
import { ChevronLeft, ChevronRight, Play, RotateCcw } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import InlineCode from '@/components/common/InlineCode.vue'
import CityBack from '@/components/analysis/map/CityBack.vue'
import CityFailCard from '@/components/analysis/map/CityFailCard.vue'
import CityFlag from '@/components/analysis/map/CityFlag.vue'
import CityGround from '@/components/analysis/map/CityGround.vue'
import { useElementWidth } from '@/composables/useElementWidth'
import { useReducedMotion } from '@/composables/useReducedMotion'
import WayBuddy from './WayBuddy.vue'
import { OUTSIDE, ZONES, backRoad, cityLayout, cityOf, failStop, stopsOf } from './cityLayout'

const props = defineProps({
  /** GET /analyses/{id}/map 응답 */
  map: { type: Object, required: true },
  /** 고른 흐름의 단계 (없으면 길을 그리지 않는다) */
  steps: { type: Array, default: () => [] },
  /** 볼 수 있는 흐름 전부 [{ steps }]: 건물 차례를 정한다 (흐름을 바꿔도 건물이 움직이지 않게) */
  flows: { type: Array, default: () => [] },
  /** 고른 흐름의 이름 */
  title: { type: String, default: '' },
  /** 읽은 파일 id (Set) */
  readIds: { type: Object, default: () => new Set() },
  /** 끝까지 걸은 뒤 갈 곳 (배우기 방) */
  learnTo: { type: [String, Object], default: null },
  /** 같은 요청이 실패하는 길 { steps, summary } (없으면 null). 멈춘 곳과 돌아오는 길을 보인다 */
  fail: { type: Object, default: null },
  /** 캐릭터 안내 중 */
  touring: { type: Boolean, default: false },
})
const emit = defineEmits(['select-file', 'tour-end'])

const city = computed(() => cityOf(props.map, props.flows.length ? props.flows : [props]))
const walkway = computed(() => stopsOf(props.steps, city.value.byFile))
const stops = computed(() => walkway.value.stops)

// 배치는 16px 기준으로 계산하고 rem으로 놓는다 (큰 모니터에서 rem이 커진다, main.css)
const box = useTemplateRef('box')
const boxWidth = useElementWidth(box, 1200)
const scale = computed(
  () => (
    boxWidth.value,
    (parseFloat(getComputedStyle(document.documentElement).fontSize) || 16) / 16
  ),
)
const layout = computed(() =>
  cityLayout(city.value, {
    width: Math.max(280, boxWidth.value / scale.value),
    stops: stops.value,
  }),
)
const rem = (v) => `${v / 16}rem`
const rect = (r) => ({ left: rem(r.x), top: rem(r.y), width: rem(r.w), height: rem(r.h) })

// ── 구역 ──
const zoneKey = ref(null)
const zones = computed(() => city.value.zones.filter((z) => z.buildings.length))
const zone = computed(() => zones.value.find((z) => z.key === zoneKey.value) ?? null)
const zoneAt = computed(() => zones.value.indexOf(zone.value))
const onRoute = computed(() => new Set(stops.value.map((s) => s.building.key)))
const readCount = (b) => b.files.filter((f) => props.readIds.has(f.fileId)).length
const allRead = (b) => readCount(b) === b.files.length
/** 구역 안: 흐름이 지나는 묶음은 큰길 위쪽, 나머지는 아래쪽 */
const lots = computed(() => {
  const list = zone.value?.buildings ?? []
  const on = list.filter((b) => onRoute.value.has(b.key))
  const rest = list.filter((b) => !onRoute.value.has(b.key))
  return on.length ? [on, rest] : [list, []]
})
const LOT_FILES = 24
const opened = ref(new Set())
const filesOf = (b) => (opened.value.has(b.key) ? b.files : b.files.slice(0, LOT_FILES))
const panel = useTemplateRef('panel')
async function openZone(key, { building = null, focus = false } = {}) {
  zoneKey.value = key
  if (props.touring) emit('tour-end')
  if (!focus || key == null) return
  await nextTick()
  const el = building
    ? [...(panel.value?.querySelectorAll('[data-lot]') ?? [])].find(
        (n) => n.dataset.lot === building,
      )
    : panel.value
  el?.querySelector('[tabindex="-1"]')?.focus({ preventScroll: !building })
}

// ── 걷기 ──
const at = ref(0)
const walking = shallowRef(null) // 걷는 동안만 큰길 위 자리
const man = useTemplateRef('man')
const BUDDY = computed(() => (layout.value.vertical ? 62 : 74))
const spot = computed(() => {
  const t = walking.value ?? layout.value.stopAt[at.value]
  return t == null ? null : layout.value.point(t)
})
let turn = 0
watch(
  () => props.steps,
  () => {
    turn++
    man.value?.halt?.()
    at.value = 0
    walking.value = null
    showWhy.value = false
    failing.value = false
  },
)
onBeforeUnmount(() => turn++)
async function walkTo(index, { back = false } = {}) {
  const mine = ++turn
  if (props.touring) emit('tour-end')
  const from = walking.value ?? layout.value.stopAt[at.value]
  const to = layout.value.stopAt[index]
  at.value = index
  showWhy.value = false
  zoneKey.value = null
  walking.value = from
  await nextTick()
  const far = Math.abs(to - from)
  follow(to)
  // 처음으로 되돌아갈 때는 걷지 않고 바로 선다
  if (man.value && (index > 0 || back) && far > 0)
    await man.value.walk(
      (k) => {
        if (mine === turn) walking.value = from + (to - from) * k
      },
      Math.min(2600, 900 + far * 3.4),
      (far * 270) / BUDDY.value,
    )
  else man.value?.halt?.()
  if (mine === turn) walking.value = null
}
// ── 실패하는 길 ──
const failing = ref(false)
const stuck = computed(() =>
  props.fail ? failStop(props.fail.steps, stops.value, city.value.byFile) : null,
)
const back = computed(() =>
  failing.value && stuck.value ? backRoad(layout.value, stuck.value.index) : null,
)
const returned = ref(false)
async function showFail(on) {
  turn++
  if (props.touring) emit('tour-end')
  walking.value = null
  showWhy.value = false
  zoneKey.value = null
  returned.value = false
  failing.value = on
  at.value = on ? stuck.value.index : 0
  await nextTick()
  if (!on) return man.value?.halt?.()
  follow(layout.value.stopAt[at.value])
  man.value?.wrong()
}
/** 멈춘 곳 → 첫 건물로 돌아온다. 돌아온 뒤에는 처음부터 다시 걸어가 멈춘다 */
async function walkFail() {
  if (returned.value) {
    returned.value = false
    await walkTo(stuck.value.index)
    if (failing.value && !returned.value) man.value?.wrong()
    return
  }
  returned.value = true
  await walkTo(0, { back: true })
}
const reduced = useReducedMotion()
/** 지도 안의 세로 위치 y(px)가 화면 위에서 gap만큼 아래에 오게 옮긴다 */
function scrollToY(y, gap) {
  if (!box.value) return
  const top = box.value.getBoundingClientRect().top + window.scrollY
  window.scrollTo?.({
    top: Math.max(0, top + y - gap),
    behavior: reduced.value ? 'auto' : 'smooth',
  })
}
/** 세로 지도는 화면보다 길다: 걸어갈 건물이 보이게 함께 내려간다 */
function follow(t) {
  if (layout.value.vertical) scrollToY(t * scale.value, window.innerHeight * 0.42)
}
const stop = computed(() => stops.value[at.value] ?? null)
const last = computed(() => at.value >= stops.value.length - 1)
const next = () => walkTo(last.value ? 0 : at.value + 1)
const nextButton = useTemplateRef('nextButton')
function prev() {
  walkTo(at.value - 1)
  // 첫 건물이면 "이전"이 사라지므로 초점을 옆 단추로 옮긴다
  if (at.value === 0) nextButton.value?.$el?.focus?.({ preventScroll: true })
}
const zoneOf = (b) => [...ZONES, OUTSIDE].find((z) => z.key === b.zone)
const fileName = (step) =>
  String(step.path ?? '')
    .split('/')
    .pop()
const lines = (s) => (s.startLine != null ? `${s.startLine}-${s.endLine ?? s.startLine}` : null)
const read = (step) => emit('select-file', step.fileId, lines(step))
const showWhy = ref(false)
const why = computed(() => stop.value?.steps.find((s) => s.why)?.why ?? null)

function nameOf(b) {
  const order = stops.value.findIndex((s) => s.building.key === b.key)
  return [
    `${b.label ?? b.name}, 파일 ${b.files.length}개`,
    order >= 0 ? `${props.title ? `${props.title} ` : ''}길의 ${order + 1}번째 건물` : null,
    allRead(b) ? '다 읽은 건물' : readCount(b) ? `${readCount(b)}개 읽음` : null,
  ]
    .filter(Boolean)
    .join(', ')
}

// ── 캐릭터 안내 ──
const tourAt = ref(0)
const guide = useTemplateRef('guide')
watch(
  () => props.touring,
  (on) => {
    if (!on) return
    tourAt.value = 0
    zoneKey.value = null
  },
)
const tour = computed(() => {
  const l = layout.value
  const list = []
  const first = l.zones[0]
  if (first)
    list.push({
      title: `구역이 ${['', '한', '두', '세', '네'][l.zones.length]} 곳 있어요`,
      text:
        l.zones.length > 1
          ? `${l.zones.map((z) => z.label).join(', ')} 차례로 요청이 지나가요.`
          : `${first.help}이에요.`,
      spot: { x: first.x + 6, y: 6, w: first.w - 12, h: first.h - 14 },
    })
  const b =
    l.buildings.find((x) => !x.more && allRead(x)) ??
    l.buildings.find((x) => x.key === stops.value[0]?.building.key) ??
    l.buildings[0]
  if (b)
    list.push({
      title: '건물은 파일 묶음이에요',
      text: '누르면 파일이 하나씩 보여요. 다 읽으면 깃발이 서요.',
      spot: { x: b.x - 10, y: Math.max(4, b.y - 44), w: b.w + 20, h: b.h + 60 },
    })
  if (l.route) {
    const [a, z] = [Math.min(...l.stopAt), Math.max(...l.stopAt)]
    const [p, q] = [l.point(a), l.point(z)]
    list.push({
      title: '주황색 길을 따라가요',
      text: '고른 흐름이 지나는 차례예요. 저도 이 길로 걸어요.',
      spot: l.vertical
        ? { x: p[0] - 46, y: a - 30, w: 92, h: Math.min(250, z - a + 60) }
        : { x: a - 34, y: Math.min(p[1], q[1]) - 74, w: z - a + 68, h: 118 },
    })
  }
  if (l.outside)
    list.push({
      title: '길 밖에도 건물이 있어요',
      text: '설정처럼 요청이 직접 지나지 않는 파일이에요.',
      spot: { x: 6, y: l.outside.y + 4, w: l.width - 12, h: l.outside.h - 10 },
    })
  return list
})
const tourStep = computed(() => (props.touring && !zone.value ? tour.value[tourAt.value] : null))
/** 안내 칸은 짚는 곳을 가리지 않는 쪽에 둔다 */
const guideStyle = computed(() => {
  const s = tourStep.value?.spot
  if (!s) return null
  const l = layout.value
  const w = Math.min(560, l.width - 16)
  if (l.vertical) {
    const below = s.y + s.h + 16
    return {
      width: rem(w),
      left: rem((l.width - w) / 2),
      ...(below + 220 < l.height ? { top: rem(below) } : { bottom: rem(l.height - s.y + 16) }),
    }
  }
  const right = s.x + s.w + 20
  const left = right + w < l.width ? right : Math.max(8, Math.min(l.width - w - 20, s.x))
  const low = s.y > l.height / 2
  return { width: rem(w), left: rem(left), ...(low ? { top: rem(56) } : { bottom: rem(20) }) }
})
async function moveTour() {
  if (tourAt.value >= tour.value.length - 1) return emit('tour-end')
  tourAt.value++
  await nextTick()
  if (!layout.value.vertical) return guide.value?.scrollIntoView?.({ block: 'nearest' })
  // 세로 지도: 짚는 곳과 안내 칸이 함께 보이게 둘 중 위쪽을 화면 위에 맞춘다 (위에 붙은 메뉴만큼 뺀다)
  const y = tourStep.value?.spot.y ?? 0
  scrollToY(Math.min(y * scale.value, guide.value?.offsetTop ?? 0), 150)
}
const onKey = (e) => e.key === 'Escape' && tourStep.value && emit('tour-end')
onMounted(() => window.addEventListener('keydown', onKey))
onBeforeUnmount(() => window.removeEventListener('keydown', onKey))

const GROUND = [
  'bg-(--city-ground)',
  'bg-(--zone-1)',
  'bg-(--zone-2)',
  'bg-(--zone-3)',
  'bg-(--zone-4)',
]
const INK = [
  'text-text-muted',
  'text-(--zone-text-1)',
  'text-(--zone-text-2)',
  'text-(--zone-text-3)',
  'text-(--zone-text-4)',
]
const PLATE =
  'press cursor-pointer rounded-[10px] border-0 leading-tight focus-visible:z-3 focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-primary before:pointer-events-none before:absolute before:inset-[5px] before:rounded-[6px] before:border-2'
const PLAIN =
  'bg-(--bldg) text-text [--edge:var(--bldg-edge)] [--line:var(--bldg-edge)] before:border-(--bldg-in) hover:[--line:var(--vn-primary)]'
const LIT =
  'bg-(--bldg-on) text-(--buddy-ink) [--edge:var(--bldg-on-edge)] [--line:var(--bldg-on-edge)] before:border-(--bldg-on-in) hover:[--line:var(--buddy-ink)]'
const SEG =
  'min-h-11 min-w-0 flex-1 cursor-pointer rounded-[13px] border-2 border-transparent bg-transparent px-1.5 text-sm font-bold whitespace-nowrap text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary sm:px-4 aria-pressed:border-primary aria-pressed:bg-primary-soft aria-pressed:text-primary'
</script>

<template>
  <section class="flex min-w-0 flex-col gap-3" aria-label="동네 지도" data-section="city-map">
    <div class="flex min-w-0 flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
      <div class="min-w-0 empty:hidden lg:flex-1"><slot name="flows" /></div>
      <div
        class="flex w-full shrink-0 rounded-sm border-2 border-border bg-surface-raised lg:w-auto"
        role="group"
        aria-label="지도에서 볼 구역"
        data-section="city-zones"
      >
        <button
          type="button"
          :class="SEG"
          :aria-pressed="zone == null"
          data-zone="ALL"
          @click="openZone(null)"
        >
          전체
        </button>
        <button
          v-for="z in zones"
          :key="z.key"
          type="button"
          :class="SEG"
          :aria-pressed="zone?.key === z.key"
          :data-zone="z.key"
          @click="openZone(z.key)"
        >
          {{ z.key === OUTSIDE.key ? '길 밖' : z.label }}
        </button>
      </div>
    </div>

    <!-- 좁은 화면에서 아래 칸이 지도 위에 붙어 따라온다 (이 상자 안에서만) -->
    <div class="flex min-w-0 flex-col gap-3">
      <div ref="box" class="min-w-0">
        <!-- 전체 지도 -->
        <div
          v-if="zone == null"
          class="relative w-full overflow-hidden rounded-md bg-(--city-ground)"
          :style="{ height: rem(layout.height) }"
          data-section="city"
          :data-vertical="layout.vertical ? 'true' : 'false'"
          :data-at="at"
          :data-walking="walking == null ? 'false' : 'true'"
        >
          <CityGround class="absolute top-0 left-0" :layout="layout" />
          <CityBack v-if="back" :layout="layout" :back="back" />
          <button
            v-for="a in [...layout.zones, ...(layout.outside ? [layout.outside] : [])]"
            :key="a.key"
            type="button"
            class="absolute z-1 -mx-2 -my-1.5 cursor-pointer rounded-sm border-0 bg-transparent px-2 py-1.5 font-bold whitespace-nowrap underline-offset-4 hover:underline focus-visible:outline-3 focus-visible:outline-primary"
            :class="[INK[a.tone], a.tone ? 'text-lg' : 'text-base']"
            :style="{ left: rem(a.labelX), top: rem(a.labelY) }"
            :aria-label="`${a.label} 구역 크게 보기: ${a.help}`"
            :data-city-zone="a.key"
            @click="openZone(a.key, { focus: true })"
          >
            {{ a.label }}
          </button>
          <template v-for="b in layout.buildings" :key="b.key">
            <button
              v-if="b.more"
              type="button"
              class="absolute z-1 cursor-pointer rounded-[10px] border-2 border-dashed border-(--bldg-edge) bg-(--bldg)/60 text-sm font-bold text-text hover:border-primary focus-visible:outline-3 focus-visible:outline-primary"
              :style="rect(b)"
              :data-city-more="b.zone"
              @click="openZone(b.zone, { focus: true })"
            >
              건물 {{ b.more }}개 더
            </button>
            <button
              v-else
              type="button"
              class="absolute z-1 flex flex-col items-center justify-center gap-0.5 px-2.5 text-center"
              :class="[PLATE, onRoute.has(b.key) ? LIT : PLAIN]"
              :style="rect(b)"
              :aria-label="`${nameOf(b)}. 안의 파일 보기`"
              :title="b.summary ?? undefined"
              :data-building="b.key"
              :data-on-route="onRoute.has(b.key) ? 'true' : 'false'"
              :data-read="allRead(b) ? 'true' : 'false'"
              @click="openZone(b.zone, { building: b.key, focus: true })"
            >
              <b
                class="line-clamp-2 text-sm leading-tight break-keep wrap-anywhere"
                :class="{ 'line-clamp-1!': b.off }"
                >{{ b.label ?? b.name }}</b
              >
              <span class="text-xs" :class="onRoute.has(b.key) ? '' : 'text-text-muted'"
                >파일 {{ b.files.length
                }}<template v-if="readCount(b) && !allRead(b)">
                  · {{ readCount(b) }} 읽음</template
                ></span
              >
              <CityFlag
                v-if="allRead(b)"
                class="pointer-events-none absolute right-1.5 bottom-[calc(100%-4px)] origin-bottom-left"
                :height="layout.vertical ? '1.9rem' : '2.6rem'"
              />
            </button>
          </template>
          <span
            v-if="spot && !tourStep"
            class="pointer-events-none absolute z-2"
            :style="{
              left: rem(spot[0]),
              top: rem(spot[1]),
              transform: 'translate(-50%, calc(-96.3% + 4px))',
            }"
            data-way="walker"
          >
            <WayBuddy ref="man" :size="Math.round(BUDDY * scale)" />
          </span>

          <template v-if="tourStep">
            <div
              class="pointer-events-none absolute z-4 rounded-md shadow-[0_0_0_200rem] shadow-(color:--buddy-ink)/66 transition-all duration-400 motion-reduce:transition-none"
              :style="rect(tourStep.spot)"
              aria-hidden="true"
            />
            <div
              ref="guide"
              class="absolute z-5 flex items-end gap-2 sm:gap-4"
              :style="guideStyle"
              role="dialog"
              aria-label="지도 보는 법"
              data-section="city-tour"
            >
              <WayBuddy :size="Math.round((layout.vertical ? 88 : 138) * scale)" pose="tilt" />
              <div class="flex min-w-0 flex-1 flex-col gap-1.5 rounded-md bg-surface-raised p-5">
                <div aria-live="polite">
                  <h3 class="m-0 text-lg">{{ tourStep.title }}</h3>
                  <p class="m-0 mt-1.5">{{ tourStep.text }}</p>
                </div>
                <p class="m-0 font-num text-sm text-text-muted" data-field="tour-step">
                  {{ tourAt + 1 }} / {{ tour.length }}
                </p>
                <div class="flex items-center justify-between gap-2">
                  <button
                    type="button"
                    class="-ms-2 min-h-11 cursor-pointer rounded-sm border-0 bg-transparent px-2 font-bold text-primary hover:underline focus-visible:outline-2 focus-visible:outline-primary"
                    data-action="city-tour-skip"
                    @click="emit('tour-end')"
                  >
                    건너뛰기
                  </button>
                  <BaseButton size="sm" data-action="city-tour-next" @click="moveTour">
                    {{ tourAt < tour.length - 1 ? '다음' : '지도 보기' }}
                  </BaseButton>
                </div>
              </div>
            </div>
          </template>
        </div>

        <!-- 한 구역 크게 -->
        <div
          v-else
          :key="zone.key"
          ref="panel"
          class="way-zoom flex flex-col gap-4 overflow-hidden rounded-md p-4 sm:p-6"
          :class="GROUND[zone.tone]"
          data-section="city-zone"
          :data-zone-open="zone.key"
        >
          <div class="flex flex-wrap items-baseline gap-x-3">
            <h3
              class="m-0 text-xl font-bold focus-visible:outline-2 focus-visible:outline-primary"
              :class="INK[zone.tone]"
              tabindex="-1"
            >
              {{ zone.label }}
            </h3>
            <span class="text-sm">{{ zone.help }}</span>
          </div>
          <template v-for="(group, gi) in lots" :key="gi">
            <svg
              v-if="gi === 1 && zone.tone && onRoute.size"
              class="-mx-6 block h-14 w-[calc(100%+3rem)]"
              viewBox="0 0 1200 56"
              preserveAspectRatio="xMidYMid slice"
              fill="none"
              aria-hidden="true"
            >
              <path d="M0 28H1200" class="stroke-(--city-road-edge)" stroke-width="50" />
              <path d="M0 28H1200" class="stroke-(--city-road)" stroke-width="46" />
              <path
                v-if="lots[0].some((b) => onRoute.has(b.key))"
                d="M0 28H1200"
                class="stroke-way"
                stroke-width="10"
              />
              <path
                d="M593 18l14 10-14 10"
                class="stroke-(--buddy-ink)"
                stroke-width="4"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
            </svg>
            <div
              v-if="group.length"
              class="grid gap-4"
              :class="group.length > 1 ? 'md:grid-cols-2' : ''"
            >
              <section
                v-for="b in group"
                :key="b.key"
                class="flex min-w-0 flex-col gap-3 rounded-sm bg-surface-raised/55 px-4 pt-3.5 pb-4"
                :aria-label="b.label ?? b.name"
                :data-lot="b.key"
              >
                <div class="flex min-w-0 items-center gap-2">
                  <h4
                    class="m-0 min-w-0 text-base wrap-anywhere focus-visible:outline-2 focus-visible:outline-primary"
                    tabindex="-1"
                  >
                    {{ b.label ?? b.name }}
                    <span class="text-sm font-semibold text-text-muted"
                      >파일 {{ b.files.length
                      }}<template v-if="readCount(b)">
                        · {{ allRead(b) ? '다 읽음' : `${readCount(b)}개 읽음` }}</template
                      ></span
                    >
                  </h4>
                  <CityFlag v-if="allRead(b)" height="1.75rem" />
                </div>
                <p v-if="b.summary" class="m-0 line-clamp-2 text-sm">
                  <InlineCode :text="b.summary" />
                </p>
                <ul class="m-0 flex list-none flex-wrap gap-x-3 gap-y-3.5 p-0">
                  <li v-for="f in filesOf(b)" :key="f.fileId" class="max-w-full">
                    <button
                      type="button"
                      class="relative inline-flex min-h-12 max-w-full items-center gap-1.5 px-4 py-2 text-left text-sm font-bold wrap-anywhere"
                      :class="[PLATE, steps.some((s) => s.fileId === f.fileId) ? LIT : PLAIN]"
                      :title="f.role ?? undefined"
                      :aria-label="`${f.name} 읽기${readIds.has(f.fileId) ? ' (읽음)' : ''}`"
                      :data-city-file="f.fileId"
                      @click="emit('select-file', f.fileId)"
                    >
                      {{ f.name }}
                      <CityFlag v-if="readIds.has(f.fileId) && !allRead(b)" height="1.25rem" />
                    </button>
                  </li>
                  <li v-if="b.files.length > filesOf(b).length">
                    <BaseButton
                      variant="ghost"
                      size="sm"
                      data-action="city-more-files"
                      @click="opened = new Set([...opened, b.key])"
                      >파일 {{ b.files.length - LOT_FILES }}개 더</BaseButton
                    >
                  </li>
                </ul>
              </section>
            </div>
          </template>
          <div class="flex justify-between gap-3">
            <BaseButton
              variant="secondary"
              size="sm"
              data-action="city-zone-prev"
              @click="openZone(zones[zoneAt - 1]?.key ?? null, { focus: true })"
            >
              <ChevronLeft class="size-4" aria-hidden="true" />
              {{ zones[zoneAt - 1]?.label ?? '전체 지도' }}
            </BaseButton>
            <BaseButton
              variant="secondary"
              size="sm"
              data-action="city-zone-next"
              @click="openZone(zones[zoneAt + 1]?.key ?? null, { focus: true })"
            >
              {{ zones[zoneAt + 1]?.label ?? '전체 지도' }}
              <ChevronRight class="size-4" aria-hidden="true" />
            </BaseButton>
          </div>
        </div>
      </div>

      <CityFailCard
        v-if="failing && stuck"
        :step="stuck.step"
        :zone="zoneOf(stops[stuck.index].building)?.label"
        :first="stops[0].steps[0]"
        :first-zone="zoneOf(stops[0].building)?.label"
        :summary="fail.summary"
        :back="returned"
        :can-return="stuck.index > 0"
        @walk="walkFail"
        @read="read"
        @close="showFail(false)"
      />
      <!-- 캐릭터가 선 건물 -->
      <div
        v-else-if="stop"
        class="relative z-10 flex min-w-0 flex-col gap-3 rounded-md border-2 border-b-[5px] border-way bg-bg before:absolute before:inset-0 before:-z-1 before:rounded-[inherit] before:bg-way-soft/30 isolate px-5 py-3 max-lg:sticky max-lg:bottom-3 max-sm:bottom-[calc(76px+env(safe-area-inset-bottom))] lg:flex-row lg:items-center lg:justify-between lg:gap-6"
        :class="{ 'max-lg:invisible': tourStep }"
        data-section="city-here"
        :data-stop="at + 1"
      >
        <div class="flex min-w-0 flex-1 flex-col gap-1.5" aria-live="polite">
          <div class="flex flex-col gap-x-8 gap-y-1.5 lg:flex-row">
            <div
              v-for="(s, i) in stop.steps"
              :key="s.order ?? i"
              class="min-w-0 lg:first:max-w-[62%] lg:first:shrink-0"
            >
              <p class="m-0 flex flex-wrap items-center gap-x-2.5 gap-y-1">
                <strong
                  class="wrap-anywhere"
                  :class="i ? 'text-base' : 'text-lg'"
                  data-field="city-file"
                  >{{ fileName(s) }}</strong
                >
                <span
                  v-if="i === 0"
                  class="rounded-[8px] bg-surface-2 px-2.5 py-0.5 text-sm font-bold"
                  data-field="city-zone-name"
                  >{{ zoneOf(stop.building)?.label }}</span
                >
                <span v-if="i === 0" class="font-num text-sm text-text-muted"
                  >{{ at + 1 }}/{{ stops.length }}<span class="sr-only">번째 건물</span></span
                >
                <button
                  v-if="i === 0 && why"
                  type="button"
                  class="-my-2 min-h-11 cursor-pointer rounded-sm border-0 bg-transparent px-1 text-sm font-bold text-primary hover:underline focus-visible:outline-2 focus-visible:outline-primary"
                  :aria-expanded="showWhy ? 'true' : 'false'"
                  data-action="city-why"
                  @click="showWhy = !showWhy"
                >
                  왜 여기로 와요?
                </button>
                <button
                  v-if="i === 0 && stuck"
                  type="button"
                  class="min-h-9 cursor-pointer rounded-[10px] border-0 bg-danger-soft px-3 text-sm font-bold text-danger hover:underline focus-visible:outline-2 focus-visible:outline-primary"
                  data-action="city-fail"
                  @click="showFail(true)"
                >
                  실패하면 어디서 멈춰요?
                </button>
              </p>
              <p v-if="s.sentence" class="m-0 mt-0.5" data-field="city-sentence">
                <InlineCode :text="s.sentence" />
              </p>
            </div>
          </div>
          <p
            v-if="showWhy && why"
            class="way-pop m-0 mt-1 rounded-sm bg-primary px-4 py-3 text-on-solid"
            data-field="city-why"
          >
            <InlineCode :text="why" />
          </p>
        </div>
        <div class="flex shrink-0 flex-wrap items-center gap-2 sm:gap-2.5">
          <BaseButton
            v-if="at > 0"
            variant="secondary"
            size="sm"
            class="max-sm:px-3"
            aria-label="이전 건물로 걷기"
            data-action="city-prev"
            @click="prev"
          >
            <ChevronLeft class="size-4" aria-hidden="true" />
          </BaseButton>
          <BaseButton
            variant="secondary"
            size="sm"
            class="max-sm:px-3"
            data-action="city-read"
            @click="read(stop.steps[0])"
          >
            이 파일 읽기
          </BaseButton>
          <BaseButton
            v-if="last && learnTo"
            :to="learnTo"
            size="sm"
            class="order-last"
            data-action="city-learn"
          >
            이 길 배우기
          </BaseButton>
          <BaseButton
            v-if="stops.length > 1"
            ref="nextButton"
            :variant="last && learnTo ? 'secondary' : 'primary'"
            size="sm"
            class="max-sm:flex-1 max-sm:px-3 max-[22.4rem]:min-w-full"
            data-action="city-next"
            @click="next"
          >
            <component :is="last ? RotateCcw : Play" class="size-4" aria-hidden="true" />
            {{ last ? '처음부터 걷기' : '다음 건물로 걷기' }}
          </BaseButton>
        </div>
      </div>
    </div>
    <p
      v-if="walkway.missing.length"
      class="m-0 text-sm text-text-muted"
      data-message="city-missing"
    >
      지도에 없는 파일은 건너뛰었어요: {{ walkway.missing.map(fileName).join(', ') }}
    </p>
    <ol v-if="stops.length" class="sr-only" :aria-label="`${title} 길의 차례`">
      <li v-for="(s, i) in stops" :key="i">
        {{ zoneOf(s.building)?.label }} {{ s.building.name }}:
        {{ s.steps.map(fileName).join(', ') }}
      </li>
    </ol>
  </section>
</template>
