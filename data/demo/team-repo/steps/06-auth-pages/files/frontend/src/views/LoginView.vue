<script setup>
import { ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useAuthStore } from '@/stores/auth';

const auth = useAuthStore();
const router = useRouter();
const route = useRoute();

const email = ref('');
const password = ref('');
const error = ref('');
const loading = ref(false);

async function submit() {
  error.value = '';
  loading.value = true;
  try {
    await auth.login(email.value, password.value);
    // 로그인이 필요해 넘어온 경우 원래 가려던 화면으로 돌려보낸다
    router.push(route.query.redirect || '/studies');
  } catch (e) {
    error.value = e.response?.data?.message ?? '로그인에 실패했습니다.';
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <main class="auth-page">
    <h1>로그인</h1>
    <form @submit.prevent="submit">
      <label>
        이메일
        <input v-model="email" type="email" autocomplete="email" required />
      </label>
      <label>
        비밀번호
        <input v-model="password" type="password" autocomplete="current-password" required />
      </label>
      <p v-if="error" class="error" role="alert">{{ error }}</p>
      <button type="submit" :disabled="loading">{{ loading ? '로그인 중…' : '로그인' }}</button>
    </form>
    <p>계정이 없나요? <RouterLink to="/signup">회원 가입</RouterLink></p>
  </main>
</template>

<style scoped>
.auth-page {
  max-width: 360px;
  margin: 64px auto;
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
