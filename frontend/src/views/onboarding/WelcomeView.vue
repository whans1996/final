<script setup>
// FR-1b AC18·AC19 가입 직후 3질문 (/welcome, UX-17 시안 S-Level: 셸 없는 한 화면, 왼쪽은 로그인·가입과 같은 예(AuthAside), 오른쪽 흰 판에서 고른다).
// ① 목표 직무 ② 내 프로젝트가 있나 ③ 코드 3줄 자가 진단 → 기본 설명 수준. 카드를 눌러 고르면 0.35초 뒤 다음 질문으로 넘어간다
// (모션 끄기면 바로, 키보드로 고르면 "다음"을 눌러야 넘어간다). 마지막 질문은 "시작하기"를 눌러야 저장한다.
// 마치면 가입 전에 가던 곳(redirect)이 있으면 그리로, 없으면 ②의 답에 따라 분석 시작(/analyses/new)이나 샘플 흐름 체험(/try)으로 간다.
// "건너뛰기"는 가던 곳이나 대시보드로 가고, 어느 쪽이든 BE에 마친 시각을 남겨 PC를 바꿔도 다시 묻지 않는다 (이미 마쳤으면 바로 넘어간다).
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import CodeBlock from '@/components/common/CodeBlock.vue'
import ChoiceCards from '@/components/onboarding/ChoiceCards.vue'
import { CAREER_ROLES } from '@/components/job/careerRoles'
import { fetchCareerGoal, saveCareerGoal } from '@/api/career'
import { errorMessage } from '@/api/http'
import { updateMe } from '@/api/users'
import { useCoachMarks } from '@/components/onboarding/useCoachMarks'
import { useReducedMotion } from '@/composables/useReducedMotion'
import AuthAside from '@/components/brand/AuthAside.vue'
import SkipLink from '@/layouts/SkipLink.vue'
import { redirectTarget } from '@/router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const coach = useCoachMarks()
const reduced = useReducedMotion()

const ADVANCE_MS = 350 // --vn-dur-ui
const QUESTIONS = ['job', 'project', 'level']
const index = ref(0)
const jobRole = ref(null)
const hasProject = ref(null)
const level = ref(null)
const busy = ref(false)
const error = ref('')
const ready = ref(false)
const heading = ref(null)
// 이미 정해 둔 목표의 회사·공고 (직무만 다시 골라도 지우지 않는다)
let keptGoal = { company: null, postingText: null }
let goalKnown = false
let timer = null

// ① 직무: 설정 화면(CareerRolePicker)과 같은 직무 목록을 선택 카드로 그린다
const JOB_OPTIONS = CAREER_ROLES.map((role) => ({
  value: role.value,
  label: role.label,
  hint: role.description,
}))
const PROJECT_OPTIONS = [
  { value: true, label: '있어요', hint: '내 코드를 바로 분석해요' },
  {
    value: false,
    label: '아직 없어요',
    hint: '샘플 프로젝트의 흐름 하나를 먼저 따라가 봐요',
  },
]
// ③ 코드 3줄: 읽히는 만큼 고르면 기본 설명 수준이 된다 (가입 폼의 수준 고르기를 대신한다, AC20)
const CODE = `List<Todo> todos = todoRepository.findByUserId(userId);
todos.removeIf(todo -> todo.isDone());
return ResponseEntity.ok(todos);`
const LEVEL_OPTIONS = [
  {
    value: 'BEGINNER',
    label: '처음 봐요',
    hint: '용어부터 차근차근 설명해요 (입문)',
  },
  {
    value: 'JUNIOR',
    label: '대충 알아요',
    hint: '흐름과 이유 중심으로 설명해요 (주니어)',
  },
  {
    value: 'SENIOR',
    label: '설명할 수 있어요',
    hint: '설계 의도와 트레이드오프 위주로 봐요 (숙련)',
  },
]

const question = computed(() => QUESTIONS[index.value])
const isLast = computed(() => index.value === QUESTIONS.length - 1)
const answered = computed(() => [jobRole.value, hasProject.value, level.value][index.value] != null)

/** 가입 전에 가던 곳. 없으면 null */
const cameFrom = computed(() =>
  typeof route.query.redirect === 'string' ? redirectTarget(route.query) : null,
)

onMounted(async () => {
  const [data, goal] = await Promise.all([coach.load(), fetchCareerGoal().catch(() => null)])
  if (data?.welcomeDoneAt) {
    await router.replace(cameFrom.value ?? { name: 'dashboard' })
    return
  }
  keepGoal(goal)
  if (goal?.set) jobRole.value = goal.jobRole ?? null
  ready.value = true
})

/** 이미 정한 목표의 회사·공고를 기억한다 (직무만 바꾸고 나머지는 지우지 않게). 못 받았으면 goalKnown이 거짓으로 남는다 */
function keepGoal(goal) {
  if (!goal) return
  goalKnown = true
  if (goal.set) keptGoal = { company: goal.company ?? null, postingText: goal.postingText ?? null }
}
onBeforeUnmount(() => clearTimeout(timer))

async function go(to) {
  clearTimeout(timer)
  index.value = to
  await nextTick()
  heading.value?.focus()
}

function next() {
  clearTimeout(timer)
  if (!answered.value || busy.value) return
  if (isLast.value) finish()
  else go(index.value + 1)
}

function back() {
  if (index.value > 0 && !busy.value) go(index.value - 1)
}

/** 카드를 눌러 골랐다: 잠깐 고른 카드를 보인 뒤 다음 질문으로 (마지막 질문은 넘기지 않는다) */
function onPick() {
  clearTimeout(timer)
  if (isLast.value) return
  const from = index.value
  timer = setTimeout(
    () => {
      if (index.value === from) next()
    },
    reduced.value ? 0 : ADVANCE_MS,
  )
}

/**
 * 3질문 뒤 갈 곳. 가입 전에 가던 곳이 있으면 그리로 가되, 랜딩 가입 버튼은 모두 분석 요청으로 돌아가게
 * 되어 있으므로(landing/links.js) 프로젝트가 없다고 답한 회원은 빈 분석 요청 대신 체험으로 보낸다 (TR-1 AC2)
 */
function nextAfterWelcome() {
  const fallback = hasProject.value ? '/analyses/new' : '/try'
  if (!cameFrom.value) return fallback
  if (!hasProject.value && cameFrom.value === '/analyses/new') return '/try'
  return cameFrom.value
}

async function finish() {
  busy.value = true
  error.value = ''
  try {
    if (jobRole.value) {
      // 처음에 목표를 못 받았으면 저장 전에 다시 받는다 (모르는 채 저장하면 회사·공고를 지운다)
      if (!goalKnown) keepGoal(await fetchCareerGoal())
      await saveCareerGoal({ jobRole: jobRole.value, ...keptGoal })
    }
    if (level.value) {
      const me = await updateMe({ level: level.value })
      auth.updateUser({ level: me?.level ?? level.value })
    }
    await coach.save({ welcomeDone: true, hasProject: hasProject.value })
    await router.replace(nextAfterWelcome())
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}

async function skip() {
  clearTimeout(timer)
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    await coach.save({ welcomeDone: true })
    await router.replace(cameFrom.value ?? { name: 'dashboard' })
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div class="min-h-screen bg-bg text-text" data-view="welcome">
    <SkipLink />
    <main
      id="main"
      tabindex="-1"
      class="grid min-h-screen grid-rows-[auto_1fr] outline-none lg:grid-cols-[minmax(0,.85fr)_minmax(0,1fr)] lg:grid-rows-1"
    >
      <AuthAside />

      <div
        class="flex min-w-0 flex-col gap-6 px-5 pt-6 pb-10 lg:justify-center lg:bg-surface lg:px-[clamp(28px,7vw,110px)] lg:py-10 [&>*]:mx-auto [&>*]:w-full [&>*]:max-w-[600px]"
      >
        <p v-if="!ready" class="m-0 text-text-muted" data-state="welcome-loading">불러오는 중…</p>
        <template v-else>
          <header class="flex items-center justify-between gap-3">
            <div class="flex items-center gap-3">
              <ol class="m-0 flex list-none items-center ps-0" aria-hidden="true">
                <li
                  v-for="(q, i) in QUESTIONS"
                  :key="q"
                  class="flex items-center before:h-1.5 before:w-8 before:bg-rail before:transition-colors before:duration-300 first:before:hidden sm:before:w-14"
                  :class="i <= index ? 'before:bg-way' : ''"
                >
                  <span
                    class="size-6 rounded-full border-4 transition-colors duration-300"
                    :class="
                      i < index
                        ? 'border-way bg-way'
                        : i === index
                          ? 'border-ink bg-surface'
                          : 'border-rail bg-surface'
                    "
                  />
                </li>
              </ol>
              <p
                class="m-0 font-num text-sm text-text-muted"
                data-field="welcome-progress"
                aria-live="polite"
              >
                <span class="sr-only">질문 </span>{{ index + 1 }} / {{ QUESTIONS.length }}
              </p>
            </div>
            <button
              type="button"
              class="min-h-11 cursor-pointer rounded-full border-0 bg-transparent px-3 text-sm font-semibold text-text-muted hover:bg-surface hover:text-text"
              data-action="welcome-skip"
              :disabled="busy"
              @click="skip"
            >
              건너뛰기
            </button>
          </header>
          <h1 class="m-0 -mb-3 text-base font-medium text-text-muted">
            시작하기 전에 세 가지만 물을게요
          </h1>

          <section
            :key="question"
            class="motion-drop flex flex-col gap-6"
            :data-question="question"
          >
            <h2
              id="welcome-question"
              ref="heading"
              tabindex="-1"
              class="m-0 text-xl leading-tight font-black tracking-[-0.045em] break-keep outline-none sm:text-2xl"
            >
              <template v-if="question === 'job'">어떤 직무를 준비하고 있어요?</template>
              <template v-else-if="question === 'project'"
                >분석해 볼 내 프로젝트가 있어요?</template
              >
              <template v-else>이 코드 3줄, 얼마나 읽혀요?</template>
            </h2>

            <ChoiceCards
              v-if="question === 'job'"
              v-model="jobRole"
              name="welcome-job"
              labelledby="welcome-question"
              :options="JOB_OPTIONS"
              :disabled="busy"
              two-columns
              @pick="onPick"
            />
            <ChoiceCards
              v-else-if="question === 'project'"
              v-model="hasProject"
              name="welcome-project"
              labelledby="welcome-question"
              :options="PROJECT_OPTIONS"
              :disabled="busy"
              two-columns
              @pick="onPick"
            />
            <template v-else>
              <CodeBlock :code="CODE" lang="java" label="Java" />
              <ChoiceCards
                v-model="level"
                name="welcome-level"
                labelledby="welcome-question"
                :options="LEVEL_OPTIONS"
                :disabled="busy"
                @pick="onPick"
              />
              <p class="m-0 text-sm text-text-muted">
                설명 수준은 분석할 때마다, 설정에서 언제든 바꿀 수 있어요.
              </p>
            </template>
          </section>

          <p v-if="error" class="m-0 text-sm text-danger" role="alert">{{ error }}</p>
          <div class="flex flex-wrap items-center justify-between gap-3">
            <button
              v-if="index > 0"
              type="button"
              class="inline-flex min-h-12 cursor-pointer items-center gap-1.5 rounded-full border-0 bg-surface px-5 font-semibold text-text hover:bg-primary-soft"
              data-action="welcome-back"
              :disabled="busy"
              @click="back"
            >
              <span aria-hidden="true">← </span>이전
            </button>
            <BaseButton
              class="ml-auto min-h-14 px-8 text-lg"
              :disabled="!answered"
              :loading="busy"
              loading-label="저장 중…"
              data-action="welcome-next"
              @click="next"
            >
              {{ isLast ? '시작하기' : '다음' }}
            </BaseButton>
          </div>
        </template>
      </div>
    </main>
  </div>
</template>
