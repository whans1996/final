<script setup>
// /review 한 주소에 탭 3개(?tab=plans·wrong)
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import PlanScreen from './PlanScreen.vue'
import ReviewScreen from './ReviewScreen.vue'
import WrongScreen from './WrongScreen.vue'

const route = useRoute()
const screen = computed(() =>
  route.query.tab === 'plans'
    ? PlanScreen
    : route.query.tab === 'wrong'
      ? WrongScreen
      : ReviewScreen,
)
</script>

<template>
  <component :is="screen" :key="route.query.tab ?? 'today'" />
</template>
