<script setup>
// 지도 방 첫 보기 (UX-18 AC9~AC13): 동네 지도에 걸을 길을 골라 얹는다.
// 길은 대표 흐름(단원)이 먼저고, 나머지 요청 경로(/routes)는 "다른 길"에서 고른다. 대표 흐름이 없으면 요청 경로 앞의 것을 쓴다.
// 지도를 그릴 수 없으면(파일 없음·못 받음) ready=false를 알려 부모가 노선도를 대신 편다.
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { fetchAnalysisFlows, fetchAnalysisMap, fetchRoutes } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import CityMap from '@/components/way/CityMap.vue'
import { useGuideTour } from '@/components/onboarding/useGuideTour'
import { flowTitle } from '@/components/analysis/flow/flowStages'
import { useFlowDetails } from '@/components/analysis/flow/useFlowDetails'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { keepRoomQuery, roomLink } from '@/utils/codeLink'
import { apiTitle, groupFeatures, mergeSteps } from '@/utils/features'

const props = defineProps({
  analysisId: { type: Number, required: true },
  units: { type: Array, default: () => [] },
  mine: { type: Boolean, default: false },
  readIds: { type: Object, default: () => new Set() },
  /** 흐름을 만드는 중. 끝나면 지도와 길을 다시 받는다 */
  picking: { type: Boolean, default: false },
  /** 다른 보기에서 파일·흐름이 바뀌면 부모가 올린다 */
  version: { type: Number, default: 0 },
  /** 오를 때마다 캐릭터 안내를 연다 ("보는 법"의 캐릭터 안내 보기) */
  tourTick: { type: Number, default: 0 },
})
const emit = defineEmits(['select-file', 'state', 'make-fail'])

const TOUR_KEY = 'vibenote.mapTour'
const CHIPS = 6

const map = ref(null)
const routes = ref([])
/** 실행 흐름 가운데 실패하는 길 (WP-5 AC23 scenario=FAILURE) */
const failures = ref([])
const loading = ref(true)
const error = ref('')
const latest = useLatestRequest()
async function load() {
  const req = latest.begin()
  loading.value = map.value == null
  error.value = ''
  const [city, paths, runs] = await Promise.allSettled([
    Promise.resolve(fetchAnalysisMap(props.analysisId)),
    Promise.resolve(fetchRoutes(props.analysisId)),
    Promise.resolve(fetchAnalysisFlows(props.analysisId)),
  ])
  if (!req.isCurrent()) return
  if (city.status === 'fulfilled') map.value = city.value ?? null
  else if (map.value == null) error.value = errorMessage(city.reason)
  // 요청 경로를 못 받아도 대표 흐름으로 걷는다
  routes.value = (paths.status === 'fulfilled' && paths.value?.routes) || []
  failures.value = ((runs.status === 'fulfilled' && runs.value) || []).filter(
    (f) => f.scenario === 'FAILURE' && f.status === 'DONE' && f.steps?.length,
  )
  loading.value = false
}
watch(
  () => props.analysisId,
  () => (map.value = null),
)
watch(() => [props.analysisId, props.picking, props.version], load, { immediate: true })
const ready = computed(() =>
  (map.value?.layers ?? []).some((l) => l.modules?.some((m) => m.files?.length)),
)
watch(
  () => (loading.value ? 'loading' : ready.value ? 'ready' : 'none'),
  (state) => emit('state', state),
  { immediate: true },
)

const { flows: unitFlows, loading: flowsLoading } = useFlowDetails(
  () => props.analysisId,
  () => props.units,
)
const sameApi = (a, b) => a.method === b.method && a.path === b.path
const flows = computed(() => {
  const own = unitFlows.value.map((f) => ({
    id: `unit-${f.unit.id}`,
    title: flowTitle(f.unit),
    unit: f.unit,
    steps: mergeSteps(f.steps),
  }))
  const rest = groupFeatures(routes.value).flatMap((g) =>
    g.routes
      .filter((r) => !unitFlows.value.some((f) => sameApi(f.unit, r)))
      .map((r) => ({
        id: `${r.method} ${r.path}`,
        method: r.method,
        path: r.path,
        title: apiTitle(r.method, r.path),
        group: g.label,
        steps: mergeSteps(r.steps),
      })),
  )
  return [...own, ...rest]
})
const own = computed(() => flows.value.filter((f) => f.unit))
const chips = computed(() => (own.value.length ? own.value : flows.value.slice(0, CHIPS)))
const others = computed(() => {
  const groups = new Map()
  for (const f of flows.value.filter((x) => !chips.value.includes(x))) {
    if (!groups.has(f.group)) groups.set(f.group, [])
    groups.get(f.group).push(f)
  }
  return [...groups].map(([label, items]) => ({ label, items }))
})
const pickedId = ref(null)
/** 고르지 않았으면 배우던 흐름(네 단계가 남은 첫 흐름) */
const picked = computed(
  () =>
    flows.value.find((f) => f.id === pickedId.value) ??
    own.value.find((f) => props.mine && f.unit.nextStage !== 'DONE') ??
    flows.value[0] ??
    null,
)
const inOthers = computed(() => picked.value != null && !chips.value.includes(picked.value))
const NO_STEPS = []
/** 고른 길과 같은 요청의 실패하는 길 */
const fail = computed(() => {
  const p = picked.value
  if (!p) return null
  const found = failures.value.find((f) => sameApi(f, p.unit ?? p))
  return found
    ? {
        summary: found.summary ?? '',
        steps: found.steps.map((s) => ({ ...s, order: s.no, sentence: s.description ?? s.title })),
      }
    : null
})
const route = useRoute()
const learnTo = computed(() =>
  picked.value?.unit
    ? roomLink(props.analysisId, 'LEARN', {
        ...keepRoomQuery(route.query),
        unitId: picked.value.unit.id,
      })
    : null,
)

// ── 처음 한 번 보이는 캐릭터 안내 ── 따라가는 도움말이 떠 있으면 겹치지 않게 다음으로 미룬다
const guide = useGuideTour()
const touring = ref(false)
function seen() {
  try {
    return localStorage.getItem(TOUR_KEY) === 'seen'
  } catch {
    return true // 저장소를 못 쓰면 올 때마다 뜨므로 아예 띄우지 않는다 ("보는 법"에서 볼 수 있다)
  }
}
function endTour() {
  touring.value = false
  try {
    localStorage.setItem(TOUR_KEY, 'seen')
  } catch {
    // 이번에만 닫힌다
  }
}
const settled = computed(() => ready.value && !flowsLoading.value)
onMounted(() =>
  watch(
    settled,
    (on) => {
      if (on && !seen() && !guide.tour.value) touring.value = true
    },
    { immediate: true },
  ),
)
watch(
  () => props.tourTick,
  () => (touring.value = true),
  // 이 보기를 처음 그리면서 안내를 청했을 수도 있다
  { immediate: props.tourTick > 0 },
)

const CHIP =
  'min-h-11 max-w-64 shrink-0 cursor-pointer truncate rounded-sm border-2 border-border bg-surface-raised px-4 text-sm font-bold text-text hover:border-primary focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary aria-pressed:border-primary aria-pressed:bg-primary-soft aria-pressed:text-primary'
</script>

<template>
  <p v-if="loading" class="m-0 py-24 text-center text-text-muted" role="status">
    동네 지도를 그리는 중이에요…
  </p>
  <div v-else-if="error" class="flex flex-col items-start gap-3">
    <p class="m-0 text-danger" role="alert">{{ error }}</p>
    <BaseButton variant="secondary" size="sm" data-action="retry-city" @click="load"
      >다시 시도</BaseButton
    >
  </div>
  <CityMap
    v-else-if="ready"
    :map="map"
    :flows="flows"
    :steps="picked?.steps ?? NO_STEPS"
    :title="picked?.title ?? ''"
    :read-ids="readIds"
    :learn-to="learnTo"
    :fail="fail"
    :touring="touring"
    @select-file="(...args) => emit('select-file', ...args)"
    @tour-end="endTour"
  >
    <template #flows>
      <div
        v-if="flows.length"
        class="-m-1 flex items-center gap-2 overflow-x-auto p-1 [scrollbar-width:none]"
        role="group"
        aria-label="지도에서 걸을 길"
        data-section="feature-chips"
      >
        <button
          v-for="f in chips"
          :key="f.id"
          type="button"
          :class="CHIP"
          :aria-pressed="picked?.id === f.id"
          :title="f.title"
          :data-city-flow="f.id"
          @click="pickedId = f.id"
        >
          {{ f.title }}
        </button>
        <select
          v-if="others.length"
          class="min-h-11 max-w-56 shrink-0 cursor-pointer rounded-sm border-2 bg-surface-raised px-3 text-sm font-bold"
          :class="
            inOthers ? 'border-primary bg-primary-soft! text-primary' : 'border-border text-text'
          "
          aria-label="다른 길"
          data-role="city-more-flows"
          :value="inOthers ? picked.id : ''"
          @change="$event.target.value && (pickedId = $event.target.value)"
        >
          <option value="">다른 길 {{ flows.length - chips.length }}개</option>
          <optgroup v-for="g in others" :key="g.label" :label="g.label">
            <option v-for="f in g.items" :key="f.id" :value="f.id">{{ f.title }}</option>
          </optgroup>
        </select>
      </div>
    </template>
  </CityMap>
  <p
    v-if="ready && !loading && mine && picked && !fail"
    class="m-0 flex flex-wrap items-center gap-x-1 text-sm text-text-muted"
  >
    이 길이 실패하면 어디서 멈추는지도 볼 수 있어요.
    <button
      type="button"
      class="min-h-11 cursor-pointer rounded-sm border-0 bg-transparent px-1 font-bold text-primary hover:underline focus-visible:outline-2 focus-visible:outline-primary"
      data-action="make-fail"
      @click="emit('make-fail')"
    >
      실행 흐름에서 만들기
    </button>
  </p>
</template>
