<script setup>
// 시안(12-23) Wrong: 마지막 답이 틀린 문항.
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { fetchWrongNotes } from '@/api/quizzes'
import { errorMessage } from '@/api/http'
import { splitSentences } from '@/utils/coverLetterLabels'
import DcShell from '../../chrome/DcShell.vue'
import { shortDay } from './dates'

const router = useRouter()
const data = ref(null)
const loading = ref(true)
const error = ref('')
// 문제는 접어 두고 누른 것 하나만 펼친다
const openId = ref(null)
const toggle = (id) => (openId.value = openId.value === id ? null : id)

const items = computed(() =>
  (data.value?.groups ?? []).flatMap((group) =>
    group.items.map((item) => ({ ...item, concept: group.concept })),
  ),
)
const title = computed(() =>
  data.value?.totalCount ? `틀린 문제 ${data.value.totalCount}개` : '오답 노트',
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
          <h2 style="font-size: 32px; font-weight: 900">틀린 문제가 없어요</h2>
          <p>퀴즈에서 틀리면 여기에 모여요.</p>
          <RouterLink class="b or big" to="/analyses">퀴즈 풀러 가기</RouterLink>
        </div>
        <ul v-else class="c" style="gap: 20px">
          <li
            v-for="(w, i) in items"
            :key="w.questionId"
            class="w"
            style="padding: 0; overflow: hidden"
          >
            <button
              type="button"
              class="r acc"
              :aria-expanded="openId === w.questionId"
              :aria-controls="`wrong-${w.questionId}`"
              style="
                width: 100%;
                border: 0;
                background: none;
                text-align: left;
                gap: 20px;
                padding: 28px 32px;
              "
              @click="toggle(w.questionId)"
            >
              <span
                class="t k"
                style="min-height: 44px; border-radius: 22px; padding: 0 18px; flex: none"
                >문제 {{ i + 1 }}</span
              >
              <span class="g">
                <strong style="display: block; font-size: 20px; line-height: 1.5">{{
                  clean(w.question)
                }}</strong>
                <span class="s mu" style="display: block; margin-top: 8px"
                  >{{ w.concept ? `${w.concept.name} · ` : '' }}{{ w.analysisTitle }} ·
                  {{ shortDay(w.lastAnsweredAt?.slice(0, 10)) }} · 틀린 횟수
                  {{ w.wrongCount }}</span
                >
              </span>
              <svg
                aria-hidden="true"
                width="24"
                height="24"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="3"
                stroke-linecap="round"
                stroke-linejoin="round"
                :style="`flex:none;transform:rotate(${openId === w.questionId ? 180 : 0}deg)`"
              >
                <path d="M6 9l6 6 6-6" />
              </svg>
            </button>
            <div
              v-if="openId === w.questionId"
              :id="`wrong-${w.questionId}`"
              class="c"
              style="gap: 28px; margin: 0 32px; padding: 28px 0 32px; border-top: 2px solid #edf2f1"
            >
              <pre v-if="w.code" class="n">{{ w.code }}</pre>
              <ul
                style="
                  display: grid;
                  grid-template-columns: repeat(auto-fit, minmax(min(420px, 100%), 1fr));
                  gap: 16px;
                "
              >
                <li
                  v-for="(o, j) in w.choices"
                  :key="j"
                  :style="`border-radius:20px;padding:18px 24px;line-height:1.6;background:${j === w.answerIndex ? '#FFD9C7' : '#EDF2F1'};border:4px solid ${j === w.selectedIndex ? '#1F46F0' : 'transparent'};font-weight:700`"
                >
                  {{ j === w.answerIndex ? '정답 · ' : j === w.selectedIndex ? '내 답 · ' : ''
                  }}{{ clean(o) }}
                </li>
              </ul>
              <div v-if="w.explanation" class="c" style="gap: 12px">
                <p
                  v-for="(line, k) in splitSentences(clean(w.explanation))"
                  :key="k"
                  style="font-size: 18px; line-height: 1.9"
                >
                  {{ line }}
                </p>
              </div>
              <div class="r" style="justify-content: space-between">
                <RouterLink
                  v-if="w.concept"
                  class="t u"
                  :to="`/concepts/${w.concept.id}`"
                  style="min-height: 44px; border-radius: 22px; white-space: normal"
                  >개념 카드: {{ w.concept.name }}</RouterLink
                >
                <button type="button" class="b or" style="margin-left: auto" @click="retry(w)">
                  이 문제 다시 풀기<svg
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
            </div>
          </li>
        </ul>
      </template>
    </div>
  </DcShell>
</template>
