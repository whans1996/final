<script setup>
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { signup } from '@/api/auth';

const router = useRouter();
const form = reactive({ email: '', password: '', nickname: '' });
const error = ref('');
const loading = ref(false);

async function submit() {
  error.value = '';
  if (form.password.length < 8) {
    error.value = '비밀번호는 8자 이상이어야 합니다.';
    return;
  }
  loading.value = true;
  try {
    await signup(form);
    router.push({ name: 'login' });
  } catch (e) {
    error.value = e.response?.data?.message ?? '회원 가입에 실패했습니다.';
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <main class="auth-page">
    <h1>회원 가입</h1>
    <form @submit.prevent="submit">
      <label>
        이메일
        <input v-model="form.email" type="email" autocomplete="email" required />
      </label>
      <label>
        비밀번호 (8자 이상)
        <input v-model="form.password" type="password" autocomplete="new-password" required />
      </label>
      <label>
        닉네임
        <input v-model="form.nickname" minlength="2" maxlength="30" required />
      </label>
      <p v-if="error" class="error" role="alert">{{ error }}</p>
      <button type="submit" :disabled="loading">가입하기</button>
    </form>
    <p>이미 계정이 있나요? <RouterLink to="/login">로그인</RouterLink></p>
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
