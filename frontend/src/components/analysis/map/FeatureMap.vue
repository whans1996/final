<script setup>
// UX-17 기능별 지도: 분석이 코드에서 이은 모든 요청 경로(/routes, AX-1 AC24)를 기능(주소 첫 이름)으로 묶어 노선도로 보인다.
// 첫 보기는 대표 흐름(FlowLineMap), 기능을 고르면 그 기능의 API가 지나는 파일을 다섯 개씩 그리고 고른 API의 길을 아래에 설명한다.
// 경로를 아직 만드는 중이면 몇 개까지 읽었는지 알리고 다 되면 저절로 나온다. API가 없는 저장소면 기능 고르기를 숨긴다.
import { computed, ref, watch } from 'vue'
import { ChevronLeft, ChevronRight } from 'lucide-vue-next'
import { fetchRoutes } from '@/api/analyses'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { apiTitle, groupFeatures, plainPath } from '@/utils/features'
import EmptyState from '@/components/common/EmptyState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FlowLineMap from './FlowLineMap.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  units: { type: Array, required: true },
  mine: { type: Boolean, default: false },
  /** 전체 파일 읽기 진행 (fetchFullRun 응답, 만드는 중일 때만) */
  run: { type: Object, default: null },
  /** 흐름·경로를 아직 만드는 중 */
  picking: { type: Boolean, default: false },
  /** 대표 흐름 목록을 아직 불러오는 중 */
  waiting: { type: Boolean, default: false },
})
// links: 그릴 길이 없을 때 파일 연결 보기로 간다
const emit = defineEmits(['select-file', 'replay', 'links'])

const PAGE = 5
const CHIPS = 8
const TOP = 'top'

const routes = ref([])
const loaded = ref(false)
const latest = useLatestRequest()
async function load() {
  const req = latest.begin()
  try {
    const data = await fetchRoutes(props.analysisId)
    if (req.isCurrent()) routes.value = data?.routes ?? []
  } catch {
    // 경로를 못 받아도 대표 흐름과 파일 지도는 그대로 쓴다
    if (req.isCurrent()) routes.value = []
  }
  if (req.isCurrent()) loaded.value = true
}
const features = computed(() => groupFeatures(routes.value))
watch(() => [props.analysisId, props.picking], load, { immediate: true })

const chosen = ref(null)
const feature = computed(() => {
  const found = features.value.find((f) => f.key === chosen.value)
  if (found) return found
  return props.units.length ? null : (features.value[0] ?? null)
})
const chips = computed(() => features.value.slice(0, CHIPS))
const more = computed(() => features.value.slice(CHIPS))

const flows = computed(() =>
  (feature.value?.routes ?? []).map((r) => ({
    unit: {
      id: `${r.method} ${r.path}`,
      title: apiTitle(r.method, r.path),
      method: r.method,
      path: plainPath(r.path),
      source: 'ROUTE',
    },
    steps: r.steps,
  })),
)
const page = ref(0)
const pages = computed(() => Math.max(1, Math.ceil(flows.value.length / PAGE)))
const shown = computed(() => flows.value.slice(page.value * PAGE, (page.value + 1) * PAGE))
const pickedId = ref(null)
const picked = computed(
  () => shown.value.find((f) => f.unit.id === pickedId.value)?.unit.id ?? shown.value[0]?.unit.id,
)
function choose(key) {
  chosen.value = key === TOP ? null : key
  page.value = 0
  pickedId.value = null
}
function jump(id) {
  const at = flows.value.findIndex((f) => f.unit.id === id)
  if (at < 0) return
  page.value = Math.floor(at / PAGE)
  pickedId.value = id
}
const digest = computed(() => props.run?.phases?.find((p) => p.status === 'RUNNING') ?? null)
const CHIP =
  'inline-flex min-h-11 shrink-0 cursor-pointer items-center gap-1.5 rounded-sm border-2 border-border bg-bg px-4 text-sm font-semibold text-text hover:bg-code-bg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary aria-pressed:border-primary aria-pressed:bg-primary-soft aria-pressed:text-primary'
const ARROW =
  'grid size-11 cursor-pointer place-items-center rounded-sm border-2 border-border bg-bg text-text hover:bg-code-bg focus-visible:outline-2 focus-visible:outline-primary disabled:cursor-default disabled:opacity-40'
</script>

<template>
  <section
    v-if="units.length || features.length || picking"
    class="flex min-w-0 flex-col gap-4"
    aria-label="기능별 지도"
    data-section="feature-map"
  >
    <p
      v-if="picking"
      class="m-0 rounded-md bg-surface-2 px-6 py-5"
      role="status"
      data-state="feature-picking"
    >
      <strong>기능별 길을 그리는 중이에요.</strong>
      <span class="text-text-muted">
        파일을 모두 읽으면 여기에 나와요<template v-if="digest?.total">
          (지금 {{ digest.done.toLocaleString() }}/{{ digest.total.toLocaleString() }})</template
        >. 그동안 파일 연결을 볼 수 있어요.</span
      >
    </p>
    <div
      v-if="features.length"
      class="-mx-1 flex items-center gap-2 overflow-x-auto p-1 sm:flex-wrap sm:overflow-visible"
      role="group"
      aria-label="지도에서 볼 기능"
      data-section="feature-chips"
    >
      <button
        v-if="units.length"
        type="button"
        :class="CHIP"
        :aria-pressed="feature == null"
        data-feature="top"
        @click="choose(TOP)"
      >
        대표 흐름 <span class="font-num opacity-70">{{ units.length }}</span>
      </button>
      <button
        v-for="f in chips"
        :key="f.key"
        type="button"
        :class="CHIP"
        :aria-pressed="feature?.key === f.key"
        :data-feature="f.key"
        @click="choose(f.key)"
      >
        {{ f.label }} <span class="font-num opacity-70">{{ f.routes.length }}</span>
      </button>
      <select
        v-if="more.length"
        class="min-h-11 shrink-0 rounded-sm border-2 px-3 text-sm font-semibold"
        :class="
          more.some((f) => f.key === feature?.key)
            ? 'border-primary bg-primary-soft text-primary'
            : 'border-border bg-bg text-text'
        "
        aria-label="다른 기능"
        data-role="more-features"
        :value="more.some((f) => f.key === feature?.key) ? feature.key : ''"
        @change="$event.target.value && choose($event.target.value)"
      >
        <option value="">다른 기능 {{ more.length }}개</option>
        <option v-for="f in more" :key="f.key" :value="f.key">
          {{ f.label }} {{ f.routes.length }}
        </option>
      </select>
    </div>

    <FlowLineMap
      v-if="feature == null && units.length"
      :analysis-id="analysisId"
      :units="units"
      :mine="mine"
      @select-file="(...args) => emit('select-file', ...args)"
      @replay="emit('replay')"
    />
    <template v-else-if="feature">
      <FlowLineMap
        :key="`${feature.key}:${page}`"
        :analysis-id="analysisId"
        :api-flows="shown"
        :picked="picked"
        @pick="pickedId = $event"
        @select-file="(...args) => emit('select-file', ...args)"
      />
      <div v-if="pages > 1" class="flex flex-wrap items-center gap-2" data-section="feature-pager">
        <button
          type="button"
          :class="ARROW"
          :disabled="page === 0"
          aria-label="앞 API 다섯 개"
          @click="page--"
        >
          <ChevronLeft class="size-5" aria-hidden="true" />
        </button>
        <span class="px-1 font-num text-sm" data-field="feature-page"
          >{{ page * PAGE + 1 }}–{{ Math.min(flows.length, (page + 1) * PAGE) }} /
          {{ flows.length }}</span
        >
        <button
          type="button"
          :class="ARROW"
          :disabled="page >= pages - 1"
          aria-label="다음 API 다섯 개"
          @click="page++"
        >
          <ChevronRight class="size-5" aria-hidden="true" />
        </button>
        <select
          class="min-h-11 max-w-full min-w-0 rounded-sm border-2 border-border-input bg-bg px-3 text-sm text-text"
          aria-label="API 골라 보기"
          data-role="feature-jump"
          :value="picked"
          @change="jump($event.target.value)"
        >
          <option v-for="f in flows" :key="f.unit.id" :value="f.unit.id">
            {{ f.unit.title }} · {{ f.unit.method }} {{ f.unit.path }}
          </option>
        </select>
      </div>
    </template>
  </section>
  <EmptyState
    v-else-if="loaded && !waiting"
    message="이 코드에서는 요청이 지나는 길을 찾지 못했어요. 파일끼리의 연결은 볼 수 있어요."
    data-state="no-features"
  >
    <template #action>
      <BaseButton variant="secondary" data-action="open-links" @click="emit('links')">
        파일 연결 보기
      </BaseButton>
    </template>
  </EmptyState>
  <p v-else class="m-0 text-text-muted" role="status">불러오는 중</p>
</template>
