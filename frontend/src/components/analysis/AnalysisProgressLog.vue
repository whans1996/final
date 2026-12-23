<script setup>
// 분석 진행 기록 (WP-4 AC8, B5·움직임 5): 설명이 저장된 파일 경로를 처음 본 것만 한 줄씩 아래에 더한다.
// 줄 추가는 0.12초 나타남, 동작 줄이기면 바로. 스피너·가짜 진행률은 없다. 새 줄만 화면 낭독기가 읽는다(aria-live).
// AU-1 AC57: 읽은 파일이 층 지도(QCodeMap3D) 위에 하나씩 켜진다. 경로로 층(화면·설정 → 컨트롤러 → 서비스 → 저장소·DB)을
// 어림하고 가장 최근 파일이 current 타일로 떠오른다(전환 0.3초 안팎, 동작 줄이기면 색만). 지도는 그림이라 글은 아래 목록이 읽힌다.
import { computed, ref, watch } from 'vue'
import QCodeMap3D from '@/components/motion/QCodeMap3D.vue'
import { PROGRESS_LAYERS, baseName, guessLayer } from '@/utils/progressLayers'
import { useReducedMotion } from '@/composables/useReducedMotion'

const MAP_FILES = 4

const props = defineProps({
  /** 상태 응답 recentFiles (저장 순, 최대 30개) */
  files: { type: Array, default: () => [] },
  /** 분석 상태 (UC-5 D8: 읽은 파일이 아직 없을 때 단계에 맞는 문구) */
  status: { type: String, default: null },
})

const emptyMessage = computed(() => {
  if (props.status === 'FETCHING' || props.status === 'FILTERING') return '코드를 받고 있어요'
  if (props.status === 'SELECTING' || props.status == null) return '파일을 고르고 있어요'
  return '개요를 쓰고 있어요'
})

const reduced = useReducedMotion()
const lines = ref([])

watch(
  () => props.files,
  (files) => {
    const seen = new Set(lines.value)
    const fresh = (files ?? []).filter((path) => !seen.has(path))
    if (fresh.length) lines.value = [...lines.value, ...fresh]
  },
  { immediate: true },
)

// 층마다 가장 최근 파일 MAP_FILES개 (오래된 → 최근)
const mapLayers = computed(() => {
  const files = PROGRESS_LAYERS.map(() => [])
  for (const path of lines.value) files[guessLayer(path)].push(baseName(path))
  return PROGRESS_LAYERS.map((name, i) => ({ name, files: files[i].slice(-MAP_FILES) }))
})
const latest = computed(() => {
  const path = lines.value[lines.value.length - 1]
  return path ? { layer: guessLayer(path), file: baseName(path) } : null
})
</script>

<template>
  <section class="flex flex-col gap-2 border-t-2 border-border pt-4" data-section="progress-log">
    <h2 class="m-0 text-sm font-semibold text-text-muted">읽은 파일</h2>
    <div
      v-if="lines.length"
      class="flex justify-center py-2"
      data-role="progress-map"
      :data-current-layer="latest ? PROGRESS_LAYERS[latest.layer] : undefined"
      :data-current-file="latest?.file"
    >
      <QCodeMap3D
        :layers="mapLayers"
        :current="latest"
        :size="170"
        :gap="38"
        :max-files="MAP_FILES"
      />
    </div>
    <p v-if="!lines.length" class="m-0 text-sm text-text-muted" data-message="log-empty">
      {{ emptyMessage }}
    </p>
    <TransitionGroup
      v-else
      tag="ol"
      class="m-0 flex list-none flex-col gap-1 p-0 font-mono text-sm"
      aria-live="polite"
      :css="!reduced"
      enter-from-class="opacity-0"
      enter-active-class="transition-opacity duration-[120ms]"
    >
      <li v-for="path in lines" :key="path" class="wrap-anywhere" data-log-line>{{ path }}</li>
    </TransitionGroup>
  </section>
</template>
