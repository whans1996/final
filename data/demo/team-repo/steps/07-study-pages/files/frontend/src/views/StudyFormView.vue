<script setup>
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { createStudy } from '@/api/studies';

const router = useRouter();
const form = reactive({ title: '', description: '', category: '알고리즘', maxMembers: 4 });
const error = ref('');

async function submit() {
  error.value = '';
  try {
    const response = await createStudy(form);
    // 백엔드가 Location 헤더(/api/studies/{id})로 새 글 주소를 준다
    const id = response.headers.location.split('/').pop();
    router.push({ name: 'study-detail', params: { id } });
  } catch (e) {
    error.value = e.response?.data?.message ?? '모집글을 저장하지 못했습니다.';
  }
}
</script>

<template>
  <main class="page">
    <h1>스터디 모집글 쓰기</h1>
    <form @submit.prevent="submit">
      <label>제목 <input v-model="form.title" maxlength="100" required /></label>
      <label>
        카테고리
        <select v-model="form.category">
          <option>알고리즘</option>
          <option>백엔드</option>
          <option>프론트엔드</option>
          <option>자격증</option>
        </select>
      </label>
      <label>정원 (2~10명) <input v-model.number="form.maxMembers" type="number" min="2" max="10" /></label>
      <label>소개 <textarea v-model="form.description" rows="6" maxlength="2000" required /></label>
      <p v-if="error" class="error" role="alert">{{ error }}</p>
      <button type="submit">등록</button>
    </form>
  </main>
</template>

<style scoped>
.page {
  max-width: 720px;
  margin: 32px auto;
  padding: 0 16px;
}
form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
label {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.error {
  color: #c62828;
}
</style>
