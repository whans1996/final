import { defineStore } from 'pinia';
import { computed, ref } from 'vue';
import { login as loginApi } from '@/api/auth';

// 새로고침해도 로그인이 풀리지 않게 토큰과 닉네임을 localStorage에도 둔다.
// Access 토큰이 만료되면 api/client.js가 리프레시 토큰으로 재발급해 localStorage를 바꾼다.
export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref(localStorage.getItem('accessToken'));
  const nickname = ref(localStorage.getItem('nickname'));
  const isLoggedIn = computed(() => Boolean(accessToken.value));

  async function login(email, password) {
    const { data } = await loginApi({ email, password });
    accessToken.value = data.accessToken;
    nickname.value = data.nickname;
    localStorage.setItem('accessToken', data.accessToken);
    localStorage.setItem('refreshToken', data.refreshToken);
    localStorage.setItem('nickname', data.nickname);
  }

  function logout() {
    accessToken.value = null;
    nickname.value = null;
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('nickname');
  }

  return { accessToken, nickname, isLoggedIn, login, logout };
});
