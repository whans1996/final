<script setup>
import { onMounted, ref, watch } from 'vue';
import { fetchStudies } from '@/api/studies';
import { useAuthStore } from '@/stores/auth';
import StudyCard from '@/components/StudyCard.vue';

const CATEGORIES = ['전체', '알고리즘', '백엔드', '프론트엔드', '자격증'];

const auth = useAuthStore();
const category = ref('전체');
const studies = ref([]);
const loading = ref(false);
const error = ref('');

async function load() {
  loading.value = true;
  error.value = '';
  try {
    const { data } = await fetchStudies(category.value === '전체' ? null : category.value);
    studies.value = data;
  } catch {
    error.value = '스터디 목록을 불러오지 못했습니다.';
  } finally {
    loading.value = false;
  }
}

onMounted(load);
watch(category, load);
</script>

<template>
  <main class="page">
    <div class="top">
      <h1>스터디 모집</h1>
      <RouterLink v-if="auth.isLoggedIn" :to="{ name: 'study-new' }">모집글 쓰기</RouterLink>
    </div>
    <div class="filters" role="group" aria-label="카테고리">
      <button
        v-for="c in CATEGORIES"
        :key="c"
        type="button"
        :aria-pressed="category === c"
        @click="category = c"
      >
        {{ c }}
      </button>
    </div>
    <p v-if="loading">불러오는 중…</p>
    <p v-else-if="error" role="alert">{{ error }}</p>
    <p v-else-if="studies.length === 0">아직 모집 중인 스터디가 없어요.</p>
    <ul v-else class="list">
      <li v-for="study in studies" :key="study.id"><StudyCard :study="study" /></li>
    </ul>
  </main>
</template>

<style scoped>
.page {
  max-width: 720px;
  margin: 32px auto;
  padding: 0 16px;
}
.top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.filters {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}
.filters button[aria-pressed='true'] {
  background: #3e6ae1;
  color: #fff;
}
.list {
  display: grid;
  gap: 12px;
  padding: 0;
  list-style: none;
}
</style>
