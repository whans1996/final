<script setup>
// 시안(12-23) Wrong: 마지막 답이 틀린 문항.
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { fetchWrongNotes } from '@/api/quizzes'
import { errorMessage } from '@/api/http'
import DcShell from '../../chrome/DcShell.vue'
import { shortDay } from './dates'

const router = useRouter()
const data = ref(null)
const loading = ref(true)
const error = ref('')

const items = computed(() =>
  (data.value?.groups ?? []).flatMap((group) =>
    group.items.map((item) => ({ ...item, concept: group.concept })),
  ),
)
const title = computed(() =>
  data.value?.totalCount ? `틀린 문항 ${data.value.totalCount}개` : '오답 노트',
)
const clean = (text) => (text ?? '').replaceAll('`', '')

async function load() {
  loading.value = true
  error.value = ''
  try {
    data.value = await fetchWrongNotes()
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}

function retry(item) {
  router.push(
    item.flowUnitId
      ? `/analyses/${item.analysisId}/learn/${item.flowUnitId}?stage=CHECK`
      : `/analyses/${item.analysisId}/quiz`,
  )
}

onMounted(load)
</script>

<template>
  <DcShell current="review" tab="오답노트">
    <div class="pg">
      <p v-if="loading" role="status">불러오는 중</p>
      <p v-else-if="error" class="er" role="alert">
        {{ error }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <template v-else>
        <h1>{{ title }}</h1>
        <div
          v-if="!items.length"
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
          <h2 style="font-size: 32px; font-weight: 900">틀린 문항이 없어요</h2>
          <p>퀴즈에서 틀리면 여기에 모여요.</p>
          <RouterLink class="b or big" to="/analyses">퀴즈 풀러 가기</RouterLink>
        </div>
        <ul v-else class="c" style="gap: 18px; flex: 1">
          <li v-for="w in items" :key="w.questionId" class="w c" style="flex: 1">
            <div class="r">
              <RouterLink
                v-if="w.concept"
                class="t u"
                :to="`/concepts/${w.concept.id}`"
                style="min-height: 44px; border-radius: 22px; white-space: normal"
                >{{ w.concept.name }}</RouterLink
              >
              <span class="s mu g"
                >{{ w.analysisTitle }} · {{ shortDay(w.lastAnsweredAt?.slice(0, 10)) }} · 틀린 횟수
                {{ w.wrongCount }}</span
              >
              <button type="button" class="b or" @click="retry(w)">
                이 문항 다시 풀기<svg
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
              </button>
            </div>
            <h2 style="font-size: 27px; font-weight: 900">{{ clean(w.question) }}</h2>
            <pre v-if="w.code" class="n">{{ w.code }}</pre>
            <ul
              style="
                display: grid;
                grid-template-columns: repeat(auto-fit, minmax(min(420px, 100%), 1fr));
                gap: 10px;
              "
            >
              <li
                v-for="(o, j) in w.choices"
                :key="j"
                :style="`border-radius:20px;padding:12px 20px;background:${j === w.answerIndex ? '#FFD9C7' : '#EDF2F1'};border:4px solid ${j === w.selectedIndex ? '#1F46F0' : 'transparent'};font-weight:700`"
              >
                {{ j === w.answerIndex ? '정답 · ' : j === w.selectedIndex ? '내 답 · ' : ''
                }}{{ clean(o) }}
              </li>
            </ul>
            <p style="font-size: 18px">{{ clean(w.explanation) }}</p>
          </li>
        </ul>
      </template>
    </div>
  </DcShell>
</template>
