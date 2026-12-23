<script setup>
import { onMounted, ref } from 'vue';
import { fetchStudy, joinStudy } from '@/api/studies';
import { useAuthStore } from '@/stores/auth';

const props = defineProps({ id: { type: String, required: true } });

const auth = useAuthStore();
const study = ref(null);
const message = ref('');

async function load() {
  const { data } = await fetchStudy(props.id);
  study.value = data;
}

async function join() {
  message.value = '';
  try {
    await joinStudy(props.id);
    message.value = '참여 신청을 했어요.';
    await load();
  } catch (e) {
    message.value = e.response?.data?.message ?? '참여 신청에 실패했습니다.';
  }
}

onMounted(load);
</script>

<template>
  <main v-if="study" class="page">
    <span class="category">{{ study.category }}</span>
    <h1>{{ study.title }}</h1>
    <p class="members">{{ study.memberCount }} / {{ study.maxMembers }}명</p>
    <p class="description">{{ study.description }}</p>
    <button v-if="auth.isLoggedIn && !study.closed" type="button" @click="join">참여 신청</button>
    <p v-else-if="study.closed">모집이 마감되었습니다.</p>
    <p v-else><RouterLink :to="{ name: 'login', query: { redirect: $route.fullPath } }">로그인</RouterLink>하면 참여 신청을 할 수 있어요.</p>
    <p v-if="message" role="status">{{ message }}</p>
  </main>
</template>

<style scoped>
.page {
  max-width: 720px;
  margin: 32px auto;
  padding: 0 16px;
}
.category {
  color: #3e6ae1;
}
.description {
  white-space: pre-line;
}
</style>
