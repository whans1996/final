<script setup>
import { useRouter } from 'vue-router';
import { useAuthStore } from '@/stores/auth';

const auth = useAuthStore();
const router = useRouter();

function logout() {
  auth.logout();
  router.push({ name: 'login' });
}
</script>

<template>
  <header class="header">
    <RouterLink to="/studies" class="logo">스터디메이트</RouterLink>
    <nav v-if="auth.isLoggedIn">
      <span>{{ auth.nickname }}님</span>
      <button type="button" @click="logout">로그아웃</button>
    </nav>
    <nav v-else>
      <RouterLink to="/login">로그인</RouterLink>
    </nav>
  </header>
</template>

<style scoped>
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 24px;
  background: #fff;
  border-bottom: 1px solid #e4e7eb;
}
.logo {
  font-weight: 700;
  color: #3e6ae1;
  text-decoration: none;
}
nav {
  display: flex;
  gap: 12px;
  align-items: center;
}
</style>
