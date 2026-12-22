<script setup>
// /projects/:id/interview 한 주소에서 ?tab=으로 고르는 면접 준비 화면
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import CoverScreen from './CoverScreen.vue'
import InterviewScreen from './InterviewScreen.vue'
import IntroScreen from './IntroScreen.vue'
import RehearsalScreen from './RehearsalScreen.vue'

const SCREENS = { pitch: IntroScreen, 'cover-letter': CoverScreen, rehearsal: RehearsalScreen }
const route = useRoute()
const screen = computed(() => SCREENS[route.query.tab] ?? InterviewScreen)
</script>

<template>
  <component :is="screen" :key="`${route.params.id}-${route.query.tab ?? ''}`" />
</template>
