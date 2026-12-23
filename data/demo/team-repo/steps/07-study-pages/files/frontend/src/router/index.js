import { createRouter, createWebHistory } from 'vue-router';
import { useAuthStore } from '@/stores/auth';
import LoginView from '@/views/LoginView.vue';
import SignupView from '@/views/SignupView.vue';
import StudyListView from '@/views/StudyListView.vue';
import StudyDetailView from '@/views/StudyDetailView.vue';
import StudyFormView from '@/views/StudyFormView.vue';

const routes = [
  { path: '/', redirect: '/studies' },
  { path: '/login', name: 'login', component: LoginView },
  { path: '/signup', name: 'signup', component: SignupView },
  { path: '/studies', name: 'studies', component: StudyListView },
  { path: '/studies/new', name: 'study-new', component: StudyFormView, meta: { requiresAuth: true } },
  { path: '/studies/:id', name: 'study-detail', component: StudyDetailView, props: true },
];

const router = createRouter({ history: createWebHistory(), routes });

// 로그인이 필요한 화면은 로그인으로 보내고, 로그인 뒤 돌아올 주소를 query에 남긴다
router.beforeEach((to) => {
  const auth = useAuthStore();
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } };
  }
  return true;
});

export default router;
