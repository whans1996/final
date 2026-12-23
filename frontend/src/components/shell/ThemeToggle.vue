<script setup>
// 헤더 다크 토글 (F-29b AC10). 순서는 themeCycle.js, 상태는 useTheme(F-29a).
// 동작·저장 키(useTheme)·index.html 인라인 스크립트는 그대로라 배포 CSP 해시가 바뀌지 않는다.
import { computed } from 'vue'
import { Monitor, Moon, Sun } from 'lucide-vue-next'
import { FOLLOW_SYSTEM, useTheme } from '@/composables/useTheme'
import { nextTheme, shownTheme, THEME_LABELS } from './themeCycle'

defineProps({
  /** 메뉴 한 줄로 그릴 때의 클래스 (UX-17 내 메뉴·더보기). 비우면 헤더 둥근 단추 */
  row: { type: String, default: '' },
})

const { theme, setTheme } = useTheme()
const shown = computed(() => shownTheme(theme.value, FOLLOW_SYSTEM))
const icon = computed(() => ({ light: Sun, dark: Moon, system: Monitor })[shown.value])
const label = computed(() => `테마: ${THEME_LABELS[shown.value]}`)
</script>

<template>
  <button
    type="button"
    :aria-label="label"
    :title="label"
    :class="
      row ||
      'grid size-11 shrink-0 place-items-center rounded-full bg-field text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary'
    "
    @click="setTheme(nextTheme(theme, FOLLOW_SYSTEM))"
  >
    <component :is="icon" :class="row ? 'size-4' : 'size-5'" aria-hidden="true" />
    <template v-if="row">{{ label }}</template>
  </button>
</template>
