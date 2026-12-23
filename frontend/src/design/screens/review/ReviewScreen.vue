<script setup>
// 시안(12-23) Review: 오늘 복습 카드 뒤집기. 앞면은 질문 한 줄, 뒷면은 답과 평가.
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchReviewPlans, fetchTodayReview, gradeReviewPlan, undoGrade } from '@/api/reviewPlans'
import { errorCode, errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import DcQRoad from '../../chrome/DcQRoad.vue'
import DcShell from '../../chrome/DcShell.vue'
import EvidenceLink from '@/components/quiz/EvidenceLink.vue'
import MyQuestionTry from '@/components/reviewplan/MyQuestionTry.vue'
import { addDays, dayLabel, shortDay } from './dates'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const items = ref([])
const today = ref('')
const index = ref(0)
const open = ref(false)
const busy = ref(false)
const last = ref(null)
const nextPlan = ref(null)
const loading = ref(true)
const error = ref('')
let timer

const card = computed(() => items.value[index.value] ?? null)
const concept = computed(() => card.value?.concept ?? {})
const code = computed(() => (card.value?.myCode?.fileId != null ? card.value.myCode : null))
const question = computed(() =>
  code.value ? '내 코드의 이 줄은 왜 이렇게 썼을까?' : '이 개념을 직접 설명해 보세요',
)
const where = computed(() => {
  if (!code.value?.filePath) return ''
  const file = code.value.filePath.split('/').pop()
  const { startLine: a, endLine: b } = code.value
  return a ? `${file}:${a}${b && b !== a ? `–${b}` : ''}` : file
})
/** 본문 첫 문단을 글자만 */
const detail = computed(() => {
  const first = (concept.value.body ?? '')
    .split(/\n\s*\n/)
    .map((p) => p.trim())
    .find((p) => p && !/^(#|```|\||>|-|\d+\.)/.test(p))
  return (first ?? '').replace(/[`*_]/g, '').replace(/\[([^\]]+)\]\([^)]*\)/g, '$1')
})

// 카드마다 물음표 하나. 기억난 카드는 길로 풀리고 '다시'를 고른 카드는 말린 채 남는다
const grades = ref({})
const road = computed(() =>
  items.value.map((_, i) => ({
    curled: !(i < index.value && grades.value[i] !== 'AGAIN'),
    state: i < index.value ? 'on' : i === index.value ? 'now' : 'off',
  })),
)

const RATES = computed(() =>
  auth.level === 'BEGINNER'
    ? [
        ['다시 볼래요', 'AGAIN', '#fff'],
        ['복습 완료', 'GOOD', '#FF5C1A'],
      ]
    : [
        ['다시', 'AGAIN', '#fff'],
        ['어려움', 'HARD', '#fff'],
        ['복습 완료', 'GOOD', '#FF5C1A'],
        ['쉬움', 'EASY', '#fff'],
      ],
)

const doneTitle = computed(() =>
  items.value.length ? '오늘 복습을 모두 마쳤어요' : '오늘 복습할 카드가 없어요',
)
const doneText = computed(() =>
  nextPlan.value
    ? `다음 복습은 ${shortDay(nextPlan.value.date)}, ${nextPlan.value.count}장이에요.`
    : '기능을 읽으면서 카드를 복습에 추가해 보세요.',
)

async function loadNext() {
  if (!today.value) return
  try {
    const data = await fetchReviewPlans({
      from: addDays(today.value, 1),
      to: addDays(today.value, 31),
    })
    const todo = (data.items ?? []).filter((p) => p.status === 'TODO')
    nextPlan.value = todo.length
      ? {
          date: todo[0].planDate,
          count: todo.filter((p) => p.planDate === todo[0].planDate).length,
        }
      : null
  } catch {
    nextPlan.value = null
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await fetchTodayReview()
    items.value = data.items ?? []
    today.value = data.today
    const at = items.value.findIndex((item) => String(item.plan.id) === String(route.query.plan))
    if (at > 0) items.value.unshift(...items.value.splice(at, 1))
    index.value = 0
    grades.value = {}
    if (!items.value.length) await loadNext()
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}

async function rate(grade) {
  const item = card.value
  if (!item || busy.value) return
  busy.value = true
  error.value = ''
  try {
    const result = await gradeReviewPlan(item.plan.id, grade)
    const date = result.nextPlan?.planDate
    clearTimeout(timer)
    last.value = { planId: item.plan.id, index: index.value, date }
    timer = setTimeout(() => (last.value = null), 3000)
    open.value = false
    grades.value = { ...grades.value, [index.value]: grade }
    index.value += 1
  } catch (e) {
    if (errorCode(e) === 'REVIEW_PLAN_002') {
      open.value = false
      index.value += 1
    }
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
  if (!card.value) await loadNext()
}

async function back() {
  const entry = last.value
  if (!entry || busy.value) return
  busy.value = true
  try {
    await undoGrade(entry.planId)
    clearTimeout(timer)
    last.value = null
    index.value = entry.index
    open.value = false
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}

function full() {
  router.push(`/concepts/${concept.value.id}`)
}

function onKey(event) {
  if (event.code !== 'Space' || /BUTTON|INPUT|TEXTAREA|^A$/.test(event.target.tagName)) return
  if (!card.value) return
  event.preventDefault()
  open.value = true
}

onMounted(() => {
  window.addEventListener('keydown', onKey)
  load()
})
onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKey)
  clearTimeout(timer)
})
</script>

<template>
  <DcShell current="review" tab="오늘복습">
    <div class="pg">
      <p v-if="loading" role="status">불러오는 중</p>
      <template v-else>
        <p v-if="error" class="er" role="alert" style="text-align: center">
          {{ error }}
          <button v-if="!items.length" type="button" class="lk" @click="load">다시 시도</button>
        </p>
        <template v-if="card">
          <div
            class="r"
            style="
              justify-content: center;
              gap: 12px 20px;
              flex-wrap: nowrap;
              width: 100%;
              max-width: 980px;
              margin: 0 auto;
            "
          >
            <DcQRoad :points="road" :height="62" label="오늘 복습할 카드" style="flex: 1 1 200px" />
            <strong style="white-space: nowrap">{{ index + 1 }} / {{ items.length }}</strong>
          </div>
          <div style="flex: 1; perspective: 1800px; min-height: min(360px, 42vh); display: grid">
            <div
              :key="card.plan.id"
              class="fl"
              :style="`position:relative;display:grid;transform-style:preserve-3d;transform:rotateY(${open ? 180 : 0}deg);width:100%;max-width:980px;margin:0 auto`"
            >
              <section
                :aria-hidden="open"
                :inert="open"
                style="
                  grid-area: 1/1;
                  backface-visibility: hidden;
                  -webkit-backface-visibility: hidden;
                  background: #fff;
                  border-radius: 36px;
                  padding: clamp(22px, 3.4vw, 48px);
                  display: flex;
                  flex-direction: column;
                  justify-content: center;
                  align-items: center;
                  text-align: center;
                  gap: 22px;
                  min-width: 0;
                "
              >
                <p style="font-size: 20px; font-weight: 800; color: #1f46f0">{{ concept.name }}</p>
                <h1 data-coach="review-today" style="font-size: clamp(28px, 3.4vw, 50px)">
                  {{ question }}
                </h1>
                <p class="mono" style="overflow-wrap: anywhere">{{ where }}</p>
              </section>
              <section
                :aria-hidden="!open"
                :inert="!open"
                style="
                  grid-area: 1/1;
                  backface-visibility: hidden;
                  -webkit-backface-visibility: hidden;
                  transform: rotateY(180deg);
                  background: #1f46f0;
                  color: #fff;
                  border-radius: 36px;
                  padding: clamp(22px, 3.4vw, 48px);
                  display: flex;
                  flex-direction: column;
                  justify-content: center;
                  align-items: center;
                  text-align: center;
                  gap: 22px;
                  min-width: 0;
                "
              >
                <p
                  style="
                    font-size: clamp(24px, 2.7vw, 40px);
                    font-weight: 900;
                    letter-spacing: -0.04em;
                    line-height: 1.4;
                    text-wrap: balance;
                  "
                >
                  {{ concept.summary }}
                </p>
                <p
                  style="
                    font-size: 18px;
                    max-width: 38em;
                    display: -webkit-box;
                    -webkit-line-clamp: 4;
                    -webkit-box-orient: vertical;
                    overflow: hidden;
                  "
                >
                  {{ detail }}
                </p>
                <button v-if="open" type="button" class="lk" style="color: #fff" @click="full">
                  카드 자세히 보기
                </button>
              </section>
            </div>
          </div>
          <!-- 답을 연 뒤에만: 근거 줄과 내가 만든 문항 -->
          <div v-if="open && (code || card.myQuestions?.length)" class="c" style="gap: 14px">
            <div v-if="code" class="legacy" style="text-align: center">
              <EvidenceLink
                :analysis-id="code.analysisId"
                :evidence="code"
                label="내 코드에서 보기"
                action="open-my-code"
              />
            </div>
            <details v-if="card.myQuestions?.length" class="w" data-section="my-questions">
              <summary style="font-weight: 800; cursor: pointer">내 문항 풀어 보기</summary>
              <div class="legacy c" style="gap: 16px; margin-top: 12px">
                <MyQuestionTry
                  v-for="mine in card.myQuestions"
                  :key="`${card.plan.id}-${mine.id}`"
                  :question="mine"
                />
              </div>
            </details>
          </div>
          <div class="r" style="justify-content: center; gap: 10px">
            <button
              v-if="!open"
              type="button"
              class="b bl big"
              style="min-width: 260px"
              @click="open = true"
            >
              답 보기 (Space)
            </button>
            <template v-else>
              <button
                v-for="[label, grade, bg] in RATES"
                :key="grade"
                type="button"
                class="b big"
                :disabled="busy"
                :style="`background:${bg};flex-direction:column;gap:0;line-height:1.35;min-width:150px`"
                @click="rate(grade)"
              >
                {{ label
                }}<span style="font-size: 14px; font-weight: 500">{{
                  dayLabel(card.gradePreview?.[grade], today)
                }}</span>
              </button>
            </template>
          </div>
        </template>
        <div
          v-else-if="!error"
          style="
            flex: 1;
            display: flex;
            flex-direction: column;
            justify-content: center;
            align-items: center;
            text-align: center;
            gap: 22px;
          "
        >
          <h1 style="font-size: clamp(36px, 5vw, 68px)">{{ doneTitle }}</h1>
          <p style="font-size: 20px">{{ doneText }}</p>
          <div class="r" style="justify-content: center">
            <RouterLink class="b wt big" to="/review?tab=plans">복습 계획 보기</RouterLink>
            <RouterLink class="b or big" to="/dashboard"
              >대시보드로<svg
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
            </RouterLink>
          </div>
        </div>
        <div v-if="last?.date" class="r" role="status" style="justify-content: center">
          <span>{{ dayLabel(last.date, today) }}에 다시 봐요</span>
          <button type="button" class="lk" @click="back">되돌리기</button>
        </div>
      </template>
    </div>
  </DcShell>
</template>
