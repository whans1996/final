<script setup>
defineProps({
  study: { type: Object, required: true },
});
</script>

<template>
  <RouterLink :to="{ name: 'study-detail', params: { id: study.id } }" class="card">
    <span class="category">{{ study.category }}</span>
    <h2>{{ study.title }}</h2>
    <p class="members">
      {{ study.memberCount }} / {{ study.maxMembers }}명
      <span v-if="study.closed" class="closed">모집 마감</span>
    </p>
  </RouterLink>
</template>

<style scoped>
.card {
  display: block;
  padding: 16px;
  border-radius: 12px;
  background: #fff;
  color: inherit;
  text-decoration: none;
  box-shadow: 0 1px 3px rgb(0 0 0 / 8%);
}
.category {
  font-size: 12px;
  color: #3e6ae1;
}
h2 {
  margin: 4px 0 8px;
  font-size: 18px;
}
.closed {
  margin-left: 8px;
  color: #c62828;
}
</style>
