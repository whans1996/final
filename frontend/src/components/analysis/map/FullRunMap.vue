<script setup>
// 코드 지도 탭의 층 지도 (AX-1 AC18~AC20). /full-run과 /map을 함께 받고, 전체 실행이 PENDING·RUNNING이면 3초마다 둘 다 다시 받아
// 새로 채워진 요약을 그 자리에 보인다 (AC19). 펼친 상태는 LayerMap이 지니므로 다시 받아도 닫히지 않는다.
// AC32 기준 분석(base)이 있으면 "바뀐 파일만" 스위치를 보인다. 패널의 테스트 이름을 누르면 그 파일을 연다 (AC26).
import { computed, ref, watch } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FullRunProgress from '@/components/analysis/FullRunProgress.vue'
import LayerMap from '@/components/analysis/map/LayerMap.vue'
import MapNodePanel from '@/components/analysis/map/MapNodePanel.vue'
import { fetchAnalysisMap, fetchFullRun, startFullRun } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { usePolling } from '@/composables/usePolling'

const props = defineProps({
  analysisId: { type: Number, required: true },
  mine: { type: Boolean, default: false },
  // 구조 간선 (펼친 파일 사이 "이어진 파일")
  edges: { type: Array, default: () => [] },
  // AX-1 AC42: 처음부터 "바뀐 파일만"을 켠다 (기준 분석이 있을 때만 보인다)
  initialChanged: { type: Boolean, default: false },
  // AX-1 AC42: 예전 바뀐 부분 주소의 기준 분석(?base=). 지도와 줄 비교가 그 기준을 쓴다
  initialBase: { type: Number, default: null },
})

const POLL_MS = 3000
const ACTIVE = new Set(['PENDING', 'RUNNING'])

const run = ref(null)
const map = ref(null)
const loading = ref(true)
const loadError = ref('')
const selectedFile = ref(null)
const restarting = ref(false)
const restartError = ref('')
const changedOnly = ref(props.initialChanged)

const poller = usePolling(
  async (isCurrent) => {
    try {
      const [r, m] = await Promise.all([
        fetchFullRun(props.analysisId),
        fetchAnalysisMap(props.analysisId, { base: props.initialBase }),
      ])
      if (!isCurrent()) return false
      run.value = r
      map.value = m
      loadError.value = ''
      return ACTIVE.has(r.status)
    } catch (e) {
      if (!isCurrent()) return false
      // 처음 불러오기 실패만 화면 오류로 보인다. 폴링 중 실패는 다음 차례에 다시 받는다
      if (!map.value) {
        loadError.value = errorMessage(e)
        return false
      }
      return true
    } finally {
      if (isCurrent()) loading.value = false
    }
  },
  { interval: POLL_MS },
)

function load() {
  loading.value = !map.value
  loadError.value = ''
  poller.start()
}

watch(
  () => props.analysisId,
  () => {
    map.value = null
    run.value = null
    selectedFile.value = null
    changedOnly.value = props.initialChanged
    load()
  },
  { immediate: true },
)

async function restart() {
  restarting.value = true
  restartError.value = ''
  try {
    run.value = await startFullRun(props.analysisId)
    poller.start({ delay: POLL_MS })
  } catch (e) {
    restartError.value = errorMessage(e)
  } finally {
    restarting.value = false
  }
}

// 다시 받은 지도에서 열린 파일을 새 값으로 바꾼다 (요약이 막 채워졌을 수 있다)
watch(map, (m) => {
  if (!selectedFile.value || !m) return
  for (const layer of m.layers)
    for (const mod of layer.modules)
      for (const f of mod.files) if (f.fileId === selectedFile.value.fileId) selectedFile.value = f
})

const hasLayers = computed(() => (map.value?.layers ?? []).length > 0)
const baseId = computed(() => map.value?.base?.analysisId ?? null)
// 기준 분석이 없으면 스위치가 없으므로 거르지 않는다 (예전 ?tab=changes 주소로 와서 initialChanged가 켜졌어도 빈 지도가 되지 않게, AX-1 ui 점검)
const filterChanged = computed(() => changedOnly.value && baseId.value != null)

function findFile(fileId) {
  for (const layer of map.value?.layers ?? [])
    for (const mod of layer.modules) for (const f of mod.files) if (f.fileId === fileId) return f
  return null
}

function openFileId(fileId) {
  const f = findFile(fileId)
  if (f) selectedFile.value = f
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4" data-section="full-run-map">
    <p v-if="loading" class="m-0 text-text-muted">지도를 불러오는 중이에요…</p>
    <div v-else-if="loadError" class="flex flex-col items-start gap-3">
      <p class="m-0 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-map" @click="load"
        >다시 시도</BaseButton
      >
    </div>
    <template v-else>
      <FullRunProgress
        :run="run"
        :mine="mine"
        :restarting="restarting"
        :error="restartError"
        @restart="restart"
      />
      <label
        v-if="hasLayers && baseId != null"
        class="flex items-center gap-2 text-sm"
        data-section="changed-filter"
      >
        <input v-model="changedOnly" type="checkbox" data-action="toggle-changed" />
        바뀐 파일만
        <span class="text-text-muted">
          (기준: {{ map.base.versionNumber != null ? `v${map.base.versionNumber}` : '이전 분석' }})
        </span>
      </label>
      <div
        v-if="hasLayers"
        class="grid gap-4"
        :class="selectedFile ? 'lg:grid-cols-[minmax(0,1fr)_minmax(0,22rem)]' : ''"
      >
        <LayerMap
          :layers="map.layers"
          :selected-file-id="selectedFile?.fileId ?? null"
          :edges="edges"
          :changed-only="filterChanged"
          :deleted-files="map.deletedFiles ?? []"
          @select-file="selectedFile = $event"
        />
        <MapNodePanel
          v-if="selectedFile"
          class="lg:sticky lg:top-28 lg:self-start"
          :analysis-id="analysisId"
          :file="selectedFile"
          :base-id="baseId"
          @close="selectedFile = null"
          @select-file="openFileId"
        />
      </div>
      <p v-else class="m-0 text-text-muted" data-message="empty-map">
        지도에 그릴 코드 파일이 없어요.
      </p>
    </template>
  </div>
</template>
