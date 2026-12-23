<script setup>
// FR-1a 지도 방 (/analyses/:id/map). 하위 보기 ?tab=features(기본, 동네 지도)·structure(파일 연결)·files(파일)·flows(실행 흐름)·guide(보는 법).
// UX-18 AC9~AC13: 첫 보기는 동네 지도(TownMap)이고 노선도(FeatureMap)는 그 아래 접어 둔다. 지도를 그릴 수 없으면 노선도를 바로 보인다.
// UX-17 AC29: 기능이 지나는 길과 파일끼리의 연결을 한 쪽에 쌓지 않고 보기를 나눈다. 기능 지도에 그릴 것이 없거나(API 없음),
// 흐름 겹치기·바뀐 파일·둘러보기·팀 겹치기 주소로 왔으면 파일 연결이 기본이다.
// 예전 분석 화면의 탭 세 개를 그대로 넣는다 (AC12: 탭 컴포넌트는 고치지 않는다):
// - 파일 연결(WP-5 AC5): ?flow= 겹친 흐름, ?tour=1 둘러보기, ?changed=1&base= 바뀐 파일만(AX-1 AC42), 개념 다시 뽑기 안내(WP-5 AC35·AC36),
//   지도 아래 "더 보기: 내 직무에서 먼저 볼 파일"(UX-7 AC10, ?job=이면 펼침).
// - 파일(F-06): ?file=&lines= 줄 강조(I-1a AC12·AC15), 다른 파일을 고르면 lines를 지운다. 위에 코드 검색(WP-11 AC14),
//   줄을 칠했으면 "이 줄에 대해 묻기"로 서랍 묻기를 연다 (맥락은 서랍이 주소에서 읽는다, FR-1 0.2절).
// - 실행 흐름(WP-5 AC26): ?flow=&step=.
// 한 번 연 보기만 그리고 다른 보기로 가도 지우지 않는다 (UC-5 D4, TabActiveScope가 숨긴 보기의 폴링을 멈춘다).
// 한 보기가 선별 파일·흐름을 바꾸면 숨긴 다른 보기는 다시 그린다 (PR #499 Codex).
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAnalysisRoomContext } from '@/composables/useAnalysisRoom'
import { useRoomDrawer } from '@/composables/useRoomDrawer'
import { parseLines } from '@/utils/interviewFormat'
import TabActiveScope from '@/components/common/TabActiveScope.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import AnalysisConceptRerun from '@/components/analysis/AnalysisConceptRerun.vue'
import AnalysisStructureTab from '@/components/analysis/AnalysisStructureTab.vue'
import AnalysisFilesTab from '@/components/analysis/AnalysisFilesTab.vue'
import AnalysisFlowsTab from '@/components/analysis/AnalysisFlowsTab.vue'
import CodeSearchBox from '@/components/analysis/CodeSearchBox.vue'
import TeamMapOverlay from '@/components/team/TeamMapOverlay.vue'
import JobFocusNote from '@/components/job/JobFocusNote.vue'
import CityGuide from '@/components/analysis/map/CityGuide.vue'
import FeatureMap from '@/components/analysis/map/FeatureMap.vue'
import TownMap from '@/components/analysis/map/TownMap.vue'
import FactBadge from '@/components/analysis/room/FactBadge.vue'
import CustomUnitPicker from '@/components/analysis/flow/CustomUnitPicker.vue'
import { keepRoomQuery, roomLink } from '@/utils/codeLink'
import { markMapSeen } from '@/utils/firstJourney'

const ALL_VIEWS = [
  { name: 'features', label: '지도' },
  { name: 'structure', label: '파일 연결' },
  { name: 'files', label: '파일' },
  { name: 'flows', label: '실행 흐름' },
  { name: 'guide', label: '보는 법' },
]
const DATA_DEPENDENT = new Set(['files', 'flows'])

const route = useRoute()
const router = useRouter()
const ctx = useAnalysisRoomContext()
const { analysis, mine, auth, flowUnits, sampleMode } = ctx
const drawer = useRoomDrawer()

// 내 분석의 지도 방을 열면 대시보드 첫 여정 "지도 보기" 칸을 채운다 (FR-1g AC84, #580).
// 비회원과 샘플·남의 공개 분석 구경은 남기지 않는다 (첫 여정은 내 분석으로 걷는 길이다)
watch(
  () => (mine.value ? (auth.user?.id ?? null) : null),
  (userId) => markMapSeen(userId),
  { immediate: true },
)

/** 기능 지도에 그릴 것이 있는가. 샘플 둘러보기는 파일 연결 하나로 설명한다 */
const hasFeatures = computed(
  () =>
    !sampleMode.value &&
    (flowUnits.value.length > 0 ||
      ctx.flowPicking.value ||
      (analysis.value?.overview?.apis?.length ?? 0) > 0),
)
// "보는 법"은 동네 지도를 설명하므로 지도가 있을 때만 둔다
const VIEWS = computed(() =>
  ALL_VIEWS.filter((v) => !['features', 'guide'].includes(v.name) || hasFeatures.value),
)
const defaultView = computed(() => {
  const q = route.query
  return hasFeatures.value && !(q.flow || q.team || q.changed || q.tour) ? 'features' : 'structure'
})
const activeView = computed(() =>
  VIEWS.value.some((v) => v.name === route.query.tab) ? route.query.tab : defaultView.value,
)
const tabItems = computed(() =>
  VIEWS.value.map((v) => ({
    value: v.name,
    label: v.label,
    attrs: { 'data-tab': v.name },
  })),
)
// 화살표 키로 옮길 때는 기록을 쌓지 않는다 (WP-5 리뷰)
let keyNav = false
const viewModel = computed({
  get: () => activeView.value,
  set: (name) => {
    selectView(name, { replace: keyNav })
    keyNav = false
  },
})
function selectView(name, { replace = false } = {}) {
  if (name === activeView.value) return
  const to = { query: { ...route.query, tab: name } }
  if (replace) router.replace(to)
  else router.push(to)
}

// 동네 지도를 그렸나 ('loading' | 'ready' | 'none'). 못 그리면 노선도를 대신 편다
const townState = ref('loading')
const lineMapOpen = ref(false)
const tourTick = ref(0)
function startCityTour() {
  tourTick.value++
  selectView('features')
}

const visited = ref(new Set())
watch(
  activeView,
  (name) => {
    if (!visited.value.has(name)) visited.value = new Set([...visited.value, name])
  },
  { immediate: true },
)
const epoch = ref({})
const mapDataVersion = ref(0)
const filesSelectionVersion = ref(0)
const conceptLinksVersion = ref(0)
function onFlowsDone() {
  invalidateOthers('flows')
  ctx.flowsDoneTick.value++
}
function invalidateOthers(source) {
  const current = activeView.value
  if (current !== source && DATA_DEPENDENT.has(current)) {
    epoch.value = { ...epoch.value, [current]: (epoch.value[current] ?? 0) + 1 }
  }
  visited.value = new Set(
    [...visited.value].filter((t) => t === source || t === current || !DATA_DEPENDENT.has(t)),
  )
  if (source !== 'structure') mapDataVersion.value++
}
function onMapSelectionChanged(file) {
  filesSelectionVersion.value++
  invalidateOthers('structure')
  ctx.onSelectionChanged(file)
}
function onFilesSelectionChanged(file) {
  invalidateOthers('files')
  ctx.onSelectionChanged(file)
}

const selectedFlowId = computed(() => {
  const id = Number(route.query.flow)
  return Number.isInteger(id) && id > 0 ? id : null
})
const selectedStep = computed(() => {
  const step = Number(route.query.step)
  return selectedFlowId.value && Number.isInteger(step) && step > 0 ? step : null
})
const selectedFileId = computed(() => {
  const id = Number(route.query.file)
  return Number.isInteger(id) && id > 0 ? id : null
})
const focusLayer = computed(() =>
  selectedFileId.value === null && typeof route.query.layer === 'string' ? route.query.layer : null,
)
const highlightLines = computed(() => (selectedFileId.value ? parseLines(route.query.lines) : null))
const changedOnlyInitial = computed(() => route.query.changed === '1')
const changedBase = computed(() => {
  const n = Number(route.query.base)
  return Number.isInteger(n) && n > 0 ? n : null
})
const unselectedCount = computed(() => {
  const a = analysis.value
  if (!a || a.indexedFileCount == null) return null
  return Math.max(0, a.indexedFileCount - (a.fileCount ?? 0))
})

// FR-1h AC97 (#596): ?team=&teamProject=이면 코드 지도 위에 그 팀 프로젝트의 작성 × 이해를 겹친다 (로그인한 내 분석만)
const teamOverlay = computed(() => {
  const teamId = Number(route.query.team)
  const projectId = Number(route.query.teamProject)
  const valid = [teamId, projectId].every((n) => Number.isInteger(n) && n > 0)
  return valid && auth.isLoggedIn && mine.value ? { teamId, projectId } : null
})

function selectFlow(flowId, { step = null, replace = false } = {}) {
  const query = { ...route.query, tab: route.query.tab ?? activeView.value }
  delete query.step
  if (flowId == null) delete query.flow
  else {
    query.flow = String(flowId)
    if (step != null) query.step = String(step)
  }
  if (replace) router.replace({ query })
  else router.push({ query })
}
function onFlowDeleted(flowId) {
  invalidateOthers('flows')
  if (selectedFlowId.value === flowId) selectFlow(null, { replace: true })
}
function selectFile(fileId, lines = null) {
  const query = { ...route.query, tab: 'files', file: String(fileId) }
  for (const key of ['lines', 'flow', 'step', 'stage']) delete query[key]
  if (lines) query.lines = String(lines)
  router.push({ query })
}
// FR-1d AC46: 선택 단원을 만들면 배우기 방 그 단원으로 간다 (만드는 중이면 단원 화면이 2초마다 기다린다)
function onCustomUnitCreated({ unitId } = {}) {
  // 방 사이에서 유지되는 흐름 목록을 바로 갱신하고, 만드는 중이면 끝날 때까지 따라간다 (AC48)
  ctx.onFlowChanged()
  router.push(
    roomLink(analysis.value.id, 'LEARN', { ...keepRoomQuery(route.query), unitId: unitId ?? null }),
  )
}
function onTourDone() {
  if (auth.isLoggedIn) ctx.journey.finishTour()
}

const jobFocusOpen = ref(Boolean(route.query.job))
const {
  focus: jobFocus,
  error: jobFocusError,
  selectedJob: jobFocusSelected,
  jobs: jobFocusJobs,
  load: loadJobFocus,
  selectJob: selectFocusJob,
  fileIds: jobFileIds,
} = ctx.jobFocus
</script>

<template>
  <div class="flex min-w-0 flex-col gap-3" data-section="map-room">
    <!-- 다시 할 것(개념 추출 실패·설명 못 만든 파일)은 어느 보기에서나 먼저 보인다 -->
    <AnalysisConceptRerun
      v-if="mine && activeView !== 'files'"
      :analysis-id="analysis.id"
      :concept-status="analysis.conceptStatus ?? null"
      :reruns-left="analysis.conceptRerunsLeft ?? 0"
      :failed-file-count="ctx.failedFileCount.value"
      @updated="ctx.onUpdated"
      @open-files="selectView('files')"
    />
    <BaseTabs
      v-model="viewModel"
      :items="tabItems"
      keep-mounted
      label="지도 보기"
      data-tabs="map"
      bar
      @keydown.capture="keyNav = true"
      @pointerdown.capture="keyNav = false"
    >
      <template v-for="view in VIEWS" :key="view.name" #[view.name]>
        <TabActiveScope
          v-if="visited.has(view.name)"
          :key="`${view.name}:${epoch[view.name] ?? 0}`"
          :active="activeView === view.name"
          class="flex min-w-0 flex-col gap-5"
          :class="view.name === 'features' ? '' : 'pt-3'"
          :data-panel="view.name"
        >
          <template v-if="view.name === 'features'">
            <TownMap
              :analysis-id="analysis.id"
              :units="flowUnits"
              :mine="mine"
              :read-ids="ctx.journey.readIds.value"
              :picking="ctx.flowPicking.value"
              :version="mapDataVersion"
              :tour-tick="tourTick"
              @state="townState = $event"
              @make-fail="selectView('flows')"
              @select-file="selectFile"
            />
            <p
              v-if="townState === 'ready'"
              class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted"
            >
              건물·길 <FactBadge kind="code" /> 단계 설명 <FactBadge kind="ai" />
            </p>
            <component
              :is="townState === 'none' || ctx.flowPicking.value ? 'div' : 'details'"
              v-if="townState !== 'loading'"
              class="min-w-0"
              data-fold="line-map"
              @toggle="lineMapOpen = $event.target.open"
            >
              <summary
                v-if="townState === 'ready' && !ctx.flowPicking.value"
                class="flex min-h-12 w-fit cursor-pointer items-center font-bold text-primary hover:underline"
              >
                노선도로 보기
              </summary>
              <FeatureMap
                v-if="lineMapOpen || townState === 'none' || ctx.flowPicking.value"
                class="mt-3"
                :analysis-id="analysis.id"
                :units="flowUnits"
                :mine="mine"
                :run="ctx.flowFullRun.value"
                :picking="ctx.flowPicking.value"
                :waiting="ctx.flowListLoading.value"
                @select-file="selectFile"
                @replay="selectView('flows')"
                @links="selectView('structure')"
              />
            </component>
          </template>
          <template v-else-if="view.name === 'structure'">
            <TeamMapOverlay
              v-if="teamOverlay"
              class="mb-4"
              :team-id="teamOverlay.teamId"
              :project-id="teamOverlay.projectId"
            />
            <!-- data-coach: FR-1b AC22 이 방을 처음 열 때 한 번 뜨는 말풍선 자리. 동네 지도가 있으면 캐릭터 안내가 대신한다 -->
            <p
              v-if="hasFeatures"
              class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted"
            >
              층·API·연결 <FactBadge kind="code" /> 파일 설명 글 <FactBadge kind="ai" />
            </p>
            <p
              v-else
              class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted"
              data-coach="map-room"
            >
              층·API·연결 <FactBadge kind="code" /> 파일 설명 글 <FactBadge kind="ai" />
            </p>
            <AnalysisStructureTab
              :analysis-id="analysis.id"
              :flow-id="selectedFlowId"
              :apis="analysis.overview?.apis ?? []"
              :mine="mine"
              :active="activeView === 'structure'"
              :data-version="mapDataVersion"
              :total-files="analysis.indexedFileCount ?? null"
              :initial-changed="changedOnlyInitial"
              :initial-base="changedBase"
              :concepts-version="conceptLinksVersion"
              :auto-tour="route.query.tour === '1'"
              @tour-done="onTourDone"
              @select-flow="(...args) => activeView === 'structure' && selectFlow(...args)"
              @selection-changed="onMapSelectionChanged"
              @flows-changed="invalidateOthers('structure')"
            />
            <details
              class="rounded-md bg-surface px-5 py-4"
              data-fold="job-focus"
              :open="jobFocusOpen"
              @toggle="jobFocusOpen = $event.target.open"
            >
              <summary class="cursor-pointer text-sm font-semibold">
                더 보기: 내 직무에서 먼저 볼 파일
              </summary>
              <JobFocusNote
                class="mt-2"
                :focus="jobFocus"
                :jobs="jobFocusJobs"
                :selected-job="jobFocusSelected"
                :error="jobFocusError"
                @select-file="selectFile"
                @select-job="selectFocusJob"
                @retry="loadJobFocus"
              />
            </details>
          </template>
          <template v-else-if="view.name === 'files'">
            <CodeSearchBox
              :analysis-id="analysis.id"
              @select="(fileId, line) => selectFile(fileId, line)"
            />
            <div
              v-if="auth.isLoggedIn && highlightLines"
              class="flex justify-end"
              data-section="ask-lines"
            >
              <BaseButton
                variant="secondary"
                size="sm"
                data-action="ask-lines"
                @click="drawer.openAsk()"
              >
                이 줄에 대해 묻기
              </BaseButton>
            </div>
            <AnalysisFilesTab
              :analysis-id="analysis.id"
              :reading-order="analysis.overview?.readingOrder ?? []"
              :selected-file-id="selectedFileId"
              :highlight="highlightLines"
              :focus-layer="focusLayer"
              :mine="mine"
              :unselected-count="mine ? unselectedCount : null"
              :job-file-ids="jobFileIds"
              :selection-version="filesSelectionVersion"
              :evidence-version="conceptLinksVersion"
              @select="(id, lines) => activeView === 'files' && selectFile(id, lines)"
              @explained="ctx.onFileExplained"
              @selection-changed="onFilesSelectionChanged"
            />
            <CustomUnitPicker
              v-if="mine && ctx.flowList.value?.status !== 'OFF'"
              :analysis-id="analysis.id"
              :file-id="selectedFileId"
              @created="onCustomUnitCreated"
            />
          </template>
          <AnalysisFlowsTab
            v-else-if="view.name === 'flows'"
            :analysis-id="analysis.id"
            :apis="analysis.overview?.apis ?? []"
            :max-flows="analysis.maxFlows"
            :readonly="!mine"
            :flow-id="selectedFlowId"
            :step="selectedStep"
            @select-file="selectFile"
            @select-flow="selectFlow"
            @flow-deleted="onFlowDeleted"
            @flows-done="onFlowsDone"
          />
          <CityGuide v-else-if="view.name === 'guide'" @tour="startCityTour" />
        </TabActiveScope>
      </template>
    </BaseTabs>
  </div>
</template>
