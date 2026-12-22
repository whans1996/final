<script setup>
// 시안(12-23) Prep: 어떤 프로젝트로 준비할지 고르기
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchInterviewReadiness } from '@/api/users'
import { errorMessage } from '@/api/http'
import DcShell from '../../chrome/DcShell.vue'

const route = useRoute()
const router = useRouter()
const items = ref([])
const picked = ref(null)
const loading = ref(true)
const error = ref('')

const PATHS = [
  'M10 12C60 12 60 32 110 32H310',
  'M10 60C60 60 60 42 110 42H310',
  'M10 78C60 78 60 98 110 98H200C240 98 250 82 310 82',
  'M10 112C60 112 60 108 110 108H200C240 108 250 92 310 92',
]
const color = (p, i) => {
  const step = (p.questionCount || 1) / PATHS.length
  if (i < Math.round(p.goodCount / step)) return '#FF5C1A'
  if (i < Math.round(p.answeredCount / step)) return '#1F46F0'
  return '#C0CDCF'
}
const current = computed(
  () => items.value.find((p) => p.projectId === picked.value) ?? items.value[0] ?? null,
)

const to = (tab) => ({
  path: `/projects/${current.value.projectId}/interview`,
  query: tab ? { tab } : {},
})

function go(p) {
  picked.value = p.projectId
  const tab = ['pitch', 'cover-letter'].includes(route.query.tab) ? route.query.tab : null
  router.push(to(tab))
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await fetchInterviewReadiness()
    items.value = (data.projects ?? []).filter((p) => p.analysisStatus === 'DONE')
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<template>
  <DcShell current="prep">
    <div class="pg">
      <h1>어떤 프로젝트로 준비할까요?</h1>
      <p v-if="loading" role="status">불러오는 중</p>
      <p v-else-if="error" class="er" role="alert">
        {{ error }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <div
        v-else-if="!current"
        style="
          flex: 1;
          display: flex;
          flex-direction: column;
          align-items: center;
          justify-content: center;
          text-align: center;
          gap: 16px;
          min-height: 320px;
        "
      >
        <svg
          aria-hidden="true"
          width="220"
          height="30"
          fill="none"
          stroke-width="12"
          stroke-linecap="round"
        >
          <path d="M8 15H90" stroke="#FF5C1A" />
          <path d="M130 15H212" stroke="#C0CDCF" stroke-dasharray="1 22" />
        </svg>
        <h2 style="font-size: 32px; font-weight: 900">준비할 프로젝트가 없어요</h2>
        <p>분석이 끝나면 내 코드로 면접 질문을 만들어요.</p>
        <RouterLink class="b or big" to="/analyses/new">분석 요청</RouterLink>
      </div>
      <div
        v-else
        class="g2"
        style="flex: 1; grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr)"
      >
        <div class="c">
          <button
            v-for="p in items"
            :key="p.projectId"
            type="button"
            class="w"
            :style="`border:0;text-align:left;display:flex;flex-direction:column;gap:20px;flex:1;${items.length > 1 && p === current ? 'box-shadow:inset 0 0 0 4px #FF5C1A' : ''}`"
            @click="go(p)"
          >
            <span style="flex: 1; display: grid; align-items: center; width: 100%">
              <svg
                aria-hidden="true"
                viewBox="0 0 320 124"
                width="100%"
                :height="items.length > 1 ? 120 : 260"
                fill="none"
                stroke-linecap="round"
                stroke-width="8"
              >
                <path v-for="(d, i) in PATHS" :key="d" :d="d" :stroke="color(p, i)" />
              </svg>
            </span>
            <span class="r" style="width: 100%">
              <span class="g"
                ><strong style="font-size: 32px; font-weight: 900; letter-spacing: -0.04em">{{
                  p.projectName
                }}</strong
                ><br />질문 {{ p.questionCount }} · 답한 질문 {{ p.answeredCount }} · 잘 답한 질문
                {{ p.goodCount }}</span
              >
              <svg
                aria-hidden="true"
                width="22"
                height="22"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="3"
                stroke-linecap="round"
                stroke-linejoin="round"
                style="flex: none"
              >
                <path d="M4 12H20M14 6l6 6-6 6" />
              </svg>
            </span>
          </button>
        </div>
        <section class="d c" style="justify-content: center; gap: 18px">
          <RouterLink class="b wt big" :to="to('pitch')" style="justify-content: space-between"
            >소개·기술 선택</RouterLink
          >
          <RouterLink class="b wt big" :to="to()" style="justify-content: space-between"
            >면접 질문</RouterLink
          >
          <RouterLink
            class="b wt big"
            :to="to('cover-letter')"
            style="justify-content: space-between"
            >자소서 확인</RouterLink
          >
          <RouterLink class="b wt big" :to="to('rehearsal')" style="justify-content: space-between"
            >모의 면접</RouterLink
          >
        </section>
      </div>
    </div>
  </DcShell>
</template>
