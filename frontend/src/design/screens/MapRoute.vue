<script setup>
// /analyses/:id/map: ?tab=files면 파일 보기, 아니면 코드 지도
import { useRoute } from 'vue-router'
import FilesScreen from './FilesScreen.vue'
import MainScreen from './MainScreen.vue'

const route = useRoute()
</script>

<template>
  <FilesScreen v-if="route.query.tab === 'files'" />
  <MainScreen v-else />
</template>
