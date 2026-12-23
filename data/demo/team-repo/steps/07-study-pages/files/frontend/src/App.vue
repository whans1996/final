<script setup>
import AppHeader from '@/components/AppHeader.vue';
</script>

<template>
  <AppHeader />
  <RouterView />
</template>

<style>
body {
  margin: 0;
  font-family: system-ui, -apple-system, 'Apple SD Gothic Neo', sans-serif;
  color: #1f2933;
  background: #f7f8fa;
}
</style>
