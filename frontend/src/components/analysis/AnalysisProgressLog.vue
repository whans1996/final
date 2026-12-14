<script setup>
// 분석 진행 기록 (WP-4 AC8, B5·움직임 5): 설명이 저장된 파일 경로를 처음 본 것만 한 줄씩 아래에 더한다.
// 줄 추가는 0.12초 나타남, 동작 줄이기면 바로. 스피너·가짜 진행률은 없다. 새 줄만 화면 낭독기가 읽는다(aria-live).
import { computed, ref, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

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
</script>

<template>
  <section class="flex flex-col gap-2 border-t border-border pt-4" data-section="progress-log">
    <h2 class="m-0 text-sm font-semibold text-text-muted">읽은 파일</h2>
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
