<script setup>
// SC-07 "실행 흐름" 탭 (F-07 AC14~AC16). 개요 apis에서 남은 개수(maxFlows − FAILED가 아닌 흐름)까지 골라 요청하고,
// PENDING이 있으면 3초마다 목록을 다시 불러 모두 끝나면 멈춘다 (탭을 떠나면 unmount로 멈춤).
// readonly(남의 공개 분석, F-19 AC14)면 API 선택·만들기·다시 만들기를 숨기고 흐름 카드만 보여 준다.
// 내 분석이면 AI 사용량을 불러와 AI를 잠시 멈췄을 때 FAILED 다시 만들기를 끄고, 접수가 503 LLM_001이면 다시 불러온다 (WP-2b #383).
// 다른 수준을 보고 있으면 DONE 흐름의 요약·단계 제목·설명을 그 수준 글로 바꾼다 (WP-6 AC13). 단계 개수·순서·파일은 원래와 같다 (AC4).
// 웹 바깥 층(W-1 AC11)의 고정 글도 지금 보이는 수준으로 고른다 (수준 정보가 없으면 주니어).
// WP-5 AC23·AC24: API마다 정상·실패 경로를 따로 고르고(같은 API의 두 시나리오는 다른 흐름), 상한(FAILED 제외)은 서버 설정값 maxFlows다.
// AX-1 AC24: 맨 위 "모든 요청 경로" 접힘을 열면 찾은 API 전부의 코드 경로(RouteList)를 불러오고, 항목의 "자세한 흐름 만들기"는
// 그 API의 정상 경로 흐름을 만든다 (이미 있으면 그 흐름을 고른다).
import { RouterLink, useRoute } from 'vue-router'
import { API_PAGE, prettyApiPath } from '@/utils/apiPath'
import { filterApis, groupApis, recommendApis } from '@/utils/apiPicker'
import { computed, onMounted, ref, watch } from 'vue'
import ScenarioTabs from '@/components/common/ScenarioTabs.vue'
import { deleteFlow, fetchAnalysisFlows, requestAnalysisFlows } from '@/api/analyses'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { SCENARIOS, apiKey, flowKey, scenarioLabel, scenarioOf } from '@/utils/flowScenario'
import { errorCode, errorMessage } from '@/api/http'
import { usePolling } from '@/composables/usePolling'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import AnalysisFlowCard from '@/components/analysis/AnalysisFlowCard.vue'
import RouteList from '@/components/analysis/RouteList.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import MethodBadge from '@/components/analysis/MethodBadge.vue'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { useAiUsageStore } from '@/stores/aiUsage'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'
import { keepRoomQuery } from '@/utils/codeLink'

const route = useRoute()

const POLL_INTERVAL_MS = 3000
// 요청 한 번에 보낼 수 있는 (API, 시나리오) 수 (BE CreateFlowsRequest @Size(max = 3), PR③ Codex)
const MAX_PER_REQUEST = 3
const STATUS_LABELS = { PENDING: '생성 중', DONE: '완료', FAILED: '실패' }
const STATUS_TONES = { PENDING: 'neutral', DONE: 'success', FAILED: 'danger' }

const props = defineProps({
  analysisId: { type: Number, required: true },
  apis: { type: Array, required: true },
  /** 분석당 FAILED가 아닌 흐름 상한. 분석 상세 응답의 maxFlows (서버 설정값, 강사 리뷰 22) */
  maxFlows: { type: Number, required: true },
  readonly: { type: Boolean, default: false },
  // WP-5 AC26 주소의 흐름(?flow=)과 재생 단계(?step=). 그 흐름의 시나리오를 보이고 step이 있으면 재생을 연다
  flowId: { type: Number, default: null },
  step: { type: Number, default: null },
})
// AU-1 AC27: 50개 뒤는 "더 보기"로
const apiLimit = ref(API_PAGE)
// UX-7 AC44: 검색 → 첫 경로 조각별 묶음. 묶음 제목은 그 묶음 첫 행 위에 한 번
const apiQuery = ref('')
const filteredApis = computed(() => filterApis(props.apis, apiQuery.value))
const shownApis = computed(() =>
  groupApis(filteredApis.value)
    .flatMap((g) => g.items.map((api, i) => ({ api, group: i === 0 ? g.key : null })))
    .slice(0, apiLimit.value),
)
const recommended = computed(() => (props.apis.length > 3 ? recommendApis(props.apis) : []))
function pickRecommended(api) {
  const k = key(api, 'NORMAL')
  if (selected.value.includes(k) || isDisabled(api, 'NORMAL')) return
  selected.value = [...selected.value, k]
}

// flows-done: 흐름이 새로 DONE이 됨 (분석 상세 "다음 행동"이 다시 판단한다, WP-5 Codex #434)
// flow-deleted: 흐름을 지움 (부모가 주소의 ?flow=가 그 흐름이면 지운다, WP-5 AC27)
// select-flow(id, { step, replace }): 시나리오를 바꾸거나 재생 단계가 바뀜 (부모가 ?flow=&step=에 남긴다, WP-5 AC26)
const emit = defineEmits(['select-file', 'flows-done', 'flow-deleted', 'select-flow'])
const aiUsage = useAiUsageStore()

const flows = ref(null)
const loadError = ref('')
const selected = ref([])
const submitting = ref(false)
const requestError = ref('')
let lastRequest = []

// 고른 것·흐름은 "메서드 경로 시나리오"로 가른다
const key = (api, scenario) => flowKey({ ...api, scenario })

const flowByKey = computed(() => new Map((flows.value ?? []).map((f) => [flowKey(f), f])))
const remaining = computed(
  () => props.maxFlows - (flows.value ?? []).filter((f) => f.status !== 'FAILED').length,
)
const hasPending = (list) => list.some((f) => f.status === 'PENDING')

const levelStore = useAnalysisExplanationsStore()
// 흐름 id → { flow: 보일 흐름, levelState } (원래·그 수준·만드는 중·빠짐)
const shownFlows = computed(
  () =>
    new Map(
      (flows.value ?? []).map((flow) => {
        // 실패 경로를 찾지 못한 흐름(단계 0개, WP-5 AC25)은 수준 전환 단위가 아니라 늘 원래 글이다
        if (flow.status !== 'DONE' || !(flow.steps ?? []).length)
          return [flow.id, { flow, levelState: 'original' }]
        const view = levelStore.flowView(props.analysisId, flow.id)
        if (view.state !== 'level') return [flow.id, { flow, levelState: view.state }]
        const steps = (flow.steps ?? []).map((step, i) => {
          const leveled = view.item.steps?.[i]
          if (!leveled) return step
          return {
            ...step,
            title: leveled.title ?? step.title,
            description: leveled.description?.text ?? step.description,
          }
        })
        const summary = view.item.summary?.text ?? flow.summary
        return [flow.id, { flow: { ...flow, summary, steps }, levelState: 'level' }]
      }),
    ),
)

// WP-5 AC26: 같은 API의 시나리오 흐름은 카드 하나로 묶고 시나리오 목록으로 바꾼다.
// 보일 흐름은 고른 것(주소 ?flow= 포함) → 정상 → 첫 흐름 순
const chosen = ref({})
const groups = computed(() => {
  const byApi = new Map()
  for (const f of flows.value ?? []) {
    const k = apiKey(f)
    if (!byApi.has(k)) byApi.set(k, [])
    byApi.get(k).push(f)
  }
  return [...byApi.entries()].map(([k, items]) => {
    const shown =
      items.find((f) => f.id === chosen.value[k]) ??
      items.find((f) => scenarioOf(f) === 'NORMAL') ??
      items[0]
    const options = items
      .slice()
      .sort((a, b) => SCENARIOS.indexOf(scenarioOf(a)) - SCENARIOS.indexOf(scenarioOf(b)))
      .map((f) => ({
        value: String(f.id),
        label: scenarioLabel(scenarioOf(f)),
        meta: STATUS_LABELS[f.status],
      }))
    return { key: k, shown, options }
  })
})

watch(
  [() => props.flowId, flows],
  ([id, list]) => {
    const target = (list ?? []).find((f) => f.id === id)
    if (target) chosen.value = { ...chosen.value, [apiKey(target)]: target.id }
  },
  { immediate: true },
)

function selectScenario(group, value) {
  const id = Number(value)
  if (id === group.shown.id) return
  // 재생 중이던 흐름에서 바꾸면 새 흐름도 1단계부터 재생한다
  const replaying = props.step != null && props.flowId === group.shown.id
  chosen.value = { ...chosen.value, [group.key]: id }
  emit('select-flow', id, { step: replaying ? 1 : null, replace: false })
}

// 재생을 열면 기록에 남기고(push), 단계를 옮기거나 닫으면 지금 기록을 바꾼다(replace)
// UX-18: 재생을 열면 길이 넓게 보이게 한 줄로 두고 API 고르기는 아래로 내린다
const replaying = computed(() => props.flowId != null && props.step != null)
function onReplay(flow, step) {
  const open = props.flowId === flow.id && props.step != null
  emit('select-flow', flow.id, { step, replace: open || step == null })
}

function isDisabled(api, scenario) {
  const k = key(api, scenario)
  if (flowByKey.value.has(k) || submitting.value) return true
  return (
    !selected.value.includes(k) &&
    selected.value.length >= Math.min(remaining.value, MAX_PER_REQUEST)
  )
}

// 이슈 458: 만들던 흐름이 FAILED로 끝났다 (FAILED는 하루 한도에서 빠지므로 남은 횟수가 바뀐다)
function hasNewFailed(before, after) {
  const pending = new Set(before.filter((f) => f.status === 'PENDING').map((f) => f.id))
  return after.some((f) => f.status === 'FAILED' && pending.has(f.id))
}

function hasNewDone(before, after) {
  const done = new Set(before.filter((f) => f.status === 'DONE').map((f) => f.id))
  return after.some((f) => f.status === 'DONE' && !done.has(f.id))
}

async function poll(isCurrent) {
  const result = await fetchAnalysisFlows(props.analysisId)
  if (!isCurrent()) return false
  const before = flows.value
  flows.value = result
  loadError.value = ''
  // 흐름이 새로 DONE이 되면 새 문단에 고치기·신고가 붙게 원래 수준 설명을 다시 읽는다 (WP-6 PR② Codex)
  if (before && hasNewDone(before, result)) {
    levelStore.refreshOriginal(props.analysisId)
    emit('flows-done')
  }
  if (!props.readonly && hasNewFailed(before ?? [], result)) aiUsage.refresh()
  return hasPending(result)
}

const polling = usePolling(poll, {
  interval: POLL_INTERVAL_MS,
  // 몇 번까지 다시 볼지는 usePolling이 정한다. 보일 것이 아직 없으면 첫 실패부터, 있으면 멈췄을 때만 알린다 (강사 리뷰 14)
  onError: (error, { stopped }) => {
    if (stopped || flows.value === null) loadError.value = errorMessage(error)
  },
})

onMounted(() => {
  polling.start()
  // 남의 공개 분석(readonly)은 다시 만들기가 없으므로 내 사용량을 부르지 않는다
  if (!props.readonly) aiUsage.load()
})

async function submit(endpoints) {
  lastRequest = endpoints
  submitting.value = true
  requestError.value = ''
  try {
    const result = await requestAnalysisFlows(props.analysisId, endpoints)
    if (hasNewDone(flows.value ?? [], result)) emit('flows-done')
    flows.value = result
    // 이슈 458: 흐름 하루 사용량이 늘었다
    aiUsage.refresh()
    loadError.value = ''
    const made = new Set(result.map(flowKey))
    selected.value = selected.value.filter((k) => !made.has(k))
    // 방금 받은 목록이 최신이므로 다음 조회는 한 주기 뒤에 한다
    if (hasPending(result)) polling.start({ delay: POLL_INTERVAL_MS })
  } catch (error) {
    requestError.value = errorMessage(error)
    // 비상 스위치·하루 상한(WP-2b #383): 사용량을 다시 불러 다시 만들기를 끈다. 멈춤이 확인되면 다시 만들기 자리에
    // 같은 안내가 보이므로 서버 문구를 비운다 (사용량을 못 불러오면 서버 문구를 그대로 둔다)
    if (errorCode(error) === 'LLM_001') {
      await aiUsage.refresh()
      if (aiUsage.isPaused()) requestError.value = ''
    }
    // 이슈 458: 하루 한도를 다 썼다. 사용량을 다시 불러 버튼을 끄고 남은 횟수 줄에 안내한다
    if (errorCode(error) === 'ANALYSIS_032') aiUsage.refresh()
    // 400(한도·apis에 없음)·409는 목록이 바뀌었을 수 있으므로 다시 불러 남은 개수를 맞춘다
    const status = error.response?.status
    if (status >= 400 && status < 500) polling.start()
  } finally {
    submitting.value = false
  }
}

// 이슈 458: 흐름 하루 한도를 다 썼거나 AI를 멈췄으면 새로 만들기를 끈다
const flowBlocked = computed(() => aiUsage.isBlocked('FLOW'))

// 멈춘 동안 FAILED 흐름을 다시 보내는 "다시 시도"는 끈다 (WP-2b, 카드의 다시 만들기와 같은 규칙)
function retryBlocked() {
  return (
    aiUsage.isPaused() &&
    lastRequest.some((e) => flowByKey.value.get(flowKey(e))?.status === 'FAILED')
  )
}

function requestSelected() {
  const endpoints = props.apis.flatMap(({ method, path }) =>
    SCENARIOS.filter((scenario) => selected.value.includes(key({ method, path }, scenario))).map(
      (scenario) => ({ method, path, scenario }),
    ),
  )
  submit(endpoints)
}

// AX-1 AC24 "모든 요청 경로": 처음 열 때만 목록을 불러온다 (닫아도 그대로 둔다)
const routesOpened = ref(false)
function onRoutesToggle(event) {
  if (event.target.open) routesOpened.value = true
}

function makeFlow({ method, path }) {
  const existing = flowByKey.value.get(key({ method, path }, 'NORMAL'))
  if (existing) {
    emit('select-flow', existing.id, { step: null, replace: false })
    return
  }
  if (!props.apis.some((api) => api.method === method && api.path === path)) {
    requestError.value = '이 API는 실행 흐름 선택지에 없어 자세한 흐름을 만들 수 없어요.'
    return
  }
  if (remaining.value <= 0) {
    requestError.value = `실행 흐름은 분석 하나에 ${props.maxFlows}개까지 만들 수 있어요.`
    return
  }
  submit([{ method, path, scenario: 'NORMAL' }])
}

function retryFlow(flow) {
  submit([{ method: flow.method, path: flow.path, scenario: scenarioOf(flow) }])
}

// WP-5 AC27 흐름 삭제: 확인 창 한 번 → DELETE → 목록에서 뺀다 (상한 칸이 빈다).
// 거절(만드는 중 409·없음 404)이면 서버 문구를 보이고 목록을 다시 불러 맞춘다
const deleteTarget = ref(null)
const deleteOpen = ref(false)
const deleting = ref(false)
const deleteError = ref('')
const deleteTitle = computed(() =>
  deleteTarget.value
    ? `${apiKey(deleteTarget.value)} (${scenarioLabel(scenarioOf(deleteTarget.value))}) 흐름을 지울까요?`
    : '',
)

function askDelete(flow) {
  deleteTarget.value = flow
  deleteError.value = ''
  deleteOpen.value = true
}

async function confirmDelete() {
  const target = deleteTarget.value
  if (!target) return
  deleting.value = true
  try {
    await deleteFlow(props.analysisId, target.id)
    flows.value = (flows.value ?? []).filter((f) => f.id !== target.id)
    emit('flow-deleted', target.id)
  } catch (error) {
    deleteError.value = errorMessage(error)
    polling.start()
  } finally {
    deleting.value = false
    deleteOpen.value = false
    deleteTarget.value = null
  }
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4">
    <p v-if="flows === null && !loadError" class="text-text-muted">실행 흐름을 불러오는 중…</p>

    <div v-if="loadError" class="flex flex-wrap items-center gap-3">
      <p class="text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="polling.start()">
        다시 시도
      </BaseButton>
    </div>

    <details
      class="border-b-2 border-border pb-2"
      data-section="all-routes"
      @toggle="onRoutesToggle"
    >
      <summary class="cursor-pointer py-2 text-base font-semibold">모든 요청 경로</summary>
      <p class="mt-1 mb-3 text-sm text-text-muted">
        찾은 API마다 화면 호출 → 컨트롤러 → 서비스 → 매퍼까지 코드로 이은 길이에요. 줄 번호를 누르면
        그 코드로 가요.
      </p>
      <RouteList
        v-if="routesOpened"
        :analysis-id="analysisId"
        :readonly="readonly"
        @select-file="(fileId, lines) => emit('select-file', fileId, lines)"
        @make-flow="makeFlow"
      />
    </details>

    <!-- 이전 전 배치를 지키려고 768px 기준을 그대로 둔다 (sm·lg와 다름, CD-1b와 같은 예외) -->
    <div
      v-if="flows !== null"
      class="grid grid-cols-1 items-start gap-6"
      :class="{ 'min-[769px]:grid-cols-[minmax(0,2fr)_minmax(0,3fr)]': !readonly && !replaying }"
    >
      <section
        v-if="!readonly"
        class="flex min-w-0 flex-col gap-3"
        :class="
          replaying
            ? 'order-last border-t-2 border-border pt-5'
            : 'min-[769px]:sticky min-[769px]:top-32 min-[769px]:max-h-[calc(100dvh-9rem)] min-[769px]:overflow-y-auto'
        "
        aria-label="API 선택"
      >
        <h2 class="text-base">API 고르기</h2>
        <p v-if="apis.length === 0" class="text-text-muted" data-message="no-apis">
          탐지된 API가 없어 실행 흐름을 만들 수 없어요.
        </p>
        <template v-else>
          <p v-if="remaining <= 0" class="text-text-muted" data-message="limit">
            실행 흐름은 분석 하나에 {{ maxFlows }}개까지 만들 수 있어요.
          </p>
          <p v-else class="text-text-muted">
            요청이 들어와 응답이 나갈 때까지의 흐름을 설명해요. 실행 흐름을 {{ remaining }}개 더
            만들 수 있어요. 한 번에 {{ MAX_PER_REQUEST }}개까지 고를 수 있어요. 실패 경로는 검증
            실패나 예외가 나는 길을 따라가요.
          </p>

          <!-- UC-5 D2: API가 많아도 만들기 버튼과 남은 횟수가 목록 위에 보이게 -->
          <div class="flex flex-col gap-1" data-section="flow-request-actions">
            <BaseButton
              class="self-start"
              data-action="request-flows"
              :disabled="selected.length === 0 || submitting || flowBlocked"
              aria-describedby="flow-usage-note"
              @click="requestSelected"
            >
              실행 흐름 만들기 ({{ selected.length }}개)
            </BaseButton>
            <AiRemainingNote id="flow-usage-note" kind="FLOW" />
          </div>

          <div
            v-if="recommended.length"
            class="flex flex-col gap-1 text-sm"
            data-section="recommended-apis"
          >
            <p class="m-0 font-semibold">처음이면 이 API부터 보세요</p>
            <div class="flex flex-wrap gap-2">
              <button
                v-for="api in recommended"
                :key="apiKey(api)"
                type="button"
                class="min-h-11 rounded-sm border-2 border-border bg-bg px-3 font-mono text-sm hover:bg-code-bg aria-pressed:border-primary aria-pressed:bg-primary-soft aria-pressed:text-primary"
                :aria-pressed="selected.includes(key(api, 'NORMAL')) ? 'true' : 'false'"
                :data-recommended="apiKey(api)"
                @click="pickRecommended(api)"
              >
                {{ api.method }} {{ prettyApiPath(api.path) }}
              </button>
            </div>
          </div>
          <label v-if="apis.length > 5" class="flex flex-col gap-1 text-sm">
            <span class="font-semibold">API 찾기</span>
            <input
              v-model="apiQuery"
              type="search"
              class="min-h-11 rounded-sm border-2 border-border-input bg-bg px-3.5"
              placeholder="예: login, studies, POST"
              data-role="api-search"
            />
          </label>
          <p
            v-if="apiQuery && filteredApis.length === 0"
            class="m-0 text-sm text-text-muted"
            data-message="no-api-match"
          >
            "{{ apiQuery }}"에 맞는 API가 없어요.
          </p>
          <ul class="flex list-none flex-col gap-3 ps-0">
            <li
              v-for="{ api, group } in shownApis"
              :key="apiKey(api)"
              class="flex min-w-0 flex-col gap-1"
              :data-api-row="apiKey(api)"
            >
              <p
                v-if="group"
                class="m-0 mt-1 border-b border-border pb-1 text-sm font-bold text-text-muted"
                :data-api-group="group"
              >
                {{ group }}
              </p>
              <p class="m-0 flex min-w-0 items-center gap-2">
                <MethodBadge :method="api.method" />
                <span class="min-w-0 text-sm" :title="api.path"
                  ><FilePath :path="prettyApiPath(api.path)"
                /></span>
              </p>
              <div class="flex flex-wrap gap-x-4 gap-y-1 ps-1">
                <label
                  v-for="scenario in SCENARIOS"
                  :key="scenario"
                  class="flex cursor-pointer items-center gap-1.5 text-sm"
                >
                  <input
                    v-model="selected"
                    type="checkbox"
                    class="flex-none"
                    :value="key(api, scenario)"
                    :data-api="apiKey(api)"
                    :data-scenario="scenario"
                    :disabled="isDisabled(api, scenario)"
                  />
                  {{ scenarioLabel(scenario) }}
                  <BaseBadge
                    v-if="flowByKey.has(key(api, scenario))"
                    :tone="STATUS_TONES[flowByKey.get(key(api, scenario)).status] ?? 'neutral'"
                    class="flex-none"
                    :data-status="flowByKey.get(key(api, scenario)).status"
                  >
                    {{ STATUS_LABELS[flowByKey.get(key(api, scenario)).status] }}
                  </BaseBadge>
                </label>
              </div>
            </li>
          </ul>
          <BaseButton
            v-if="filteredApis.length > shownApis.length"
            variant="secondary"
            size="sm"
            class="self-start"
            data-action="more-apis"
            @click="apiLimit += API_PAGE"
          >
            더 보기 ({{ filteredApis.length - shownApis.length }}개 남음)
          </BaseButton>
        </template>

        <div v-if="requestError" class="flex flex-wrap items-center gap-3">
          <p class="text-danger" role="alert">{{ requestError }}</p>
          <BaseButton
            variant="secondary"
            size="sm"
            data-action="retry-request"
            :disabled="submitting || retryBlocked()"
            @click="submit(lastRequest)"
          >
            다시 시도
          </BaseButton>
        </div>
      </section>

      <section class="flex min-w-0 flex-col gap-3" aria-label="실행 흐름">
        <p v-if="deleteError" class="text-danger" role="alert" data-error="delete">
          {{ deleteError }}
        </p>
        <!-- UX-7 AC65: 대표 흐름 대신 기본 투어가 있으므로 빈 상태는 지도 따라 읽기로 안내한다 -->
        <div v-if="flows.length === 0" class="flex flex-col gap-1" data-message="flows-empty">
          <p class="m-0 text-text-muted">아직 만든 실행 흐름이 없어요.</p>
          <p class="m-0 text-sm text-text-muted">
            먼저 코드 지도에서 요청이 지나가는 길을 따라가 보세요.
            <RouterLink
              :to="{ query: { ...keepRoomQuery(route?.query), tab: 'structure', tour: '1' } }"
              data-action="empty-tour"
              >지도 따라 읽기 →</RouterLink
            >
          </p>
        </div>
        <div
          v-for="group in groups"
          :key="group.key"
          class="flex min-w-0 flex-col gap-2"
          :data-flow-group="group.key"
        >
          <ScenarioTabs
            v-if="group.options.length > 1"
            :model-value="String(group.shown.id)"
            :items="group.options"
            :label="`${group.key} 시나리오`"
            @update:model-value="(value) => selectScenario(group, value)"
          />
          <AnalysisFlowCard
            :key="group.shown.id"
            :flow="shownFlows.get(group.shown.id)?.flow ?? group.shown"
            :level-state="shownFlows.get(group.shown.id)?.levelState ?? 'original'"
            :level="levelStore.shownLevel ?? 'JUNIOR'"
            :analysis-id="analysisId"
            :busy="submitting || remaining <= 0 || aiUsage.isExhausted('FLOW')"
            :paused="aiUsage.isPaused()"
            :readonly="readonly"
            :replay-step="group.shown.id === flowId ? step : null"
            @retry="retryFlow"
            @delete="askDelete"
            @replay="(value) => onReplay(group.shown, value)"
            @select-file="(fileId, lines) => emit('select-file', fileId, lines)"
          />
        </div>
      </section>
    </div>

    <ConfirmDialog
      v-if="!readonly"
      v-model:open="deleteOpen"
      :title="deleteTitle"
      message="지우면 이 흐름의 설명과 다른 수준 설명도 함께 사라져요. 같은 API로 다시 만들 수 있어요."
      confirm-label="삭제"
      danger
      :loading="deleting"
      @confirm="confirmDelete"
    />
  </div>
</template>
