<script setup>
// 다크 토글 (F-29b AC10, UX-16부터 화면 맨 아래: 셸 본문 끝·랜딩 푸터). 순서는 themeCycle.js, 상태는 useTheme(F-29a).
// NU-1c AC-C4: 물음길 아이콘 버튼 모양(Q-Rules 06 .q-ib: 1.5px 선·surface·잉크 아이콘)만 바꿨다.
// 동작·저장 키(useTheme)·index.html 인라인 스크립트는 그대로라 배포 CSP 해시가 바뀌지 않는다.
import { computed } from 'vue'
import { Monitor, Moon, Sun } from 'lucide-vue-next'
import { FOLLOW_SYSTEM, useTheme } from '@/composables/useTheme'
import { nextTheme, shownTheme, THEME_LABELS } from './themeCycle'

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
    class="flex size-11 shrink-0 items-center justify-center rounded-sm border-[1.5px] border-border-input bg-surface text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary sm:size-9"
    @click="setTheme(nextTheme(theme, FOLLOW_SYSTEM))"
  >
    <component :is="icon" class="size-5" aria-hidden="true" />
  </button>
</template>
