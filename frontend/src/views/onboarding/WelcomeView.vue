<script setup>
// FR-1b AC18·AC19 가입 직후 3질문 (/welcome): ① 목표 직무 ② 내 프로젝트가 있나 ③ 코드 3줄 자가 진단 → 기본 수준.
// 마치면 ②에 따라 분석 시작(/analyses/new) 또는 샘플 흐름 체험(/try)으로, 가입 전에 가던 곳(redirect)이 있으면 그리로 간다.
// "건너뛰기"는 대시보드로 가고, 어느 쪽이든 BE에 마친 시각을 남겨 PC를 바꿔도 다시 묻지 않는다 (이미 마쳤으면 바로 대시보드).
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import CareerRolePicker from '@/components/job/CareerRolePicker.vue'
import { saveCareerGoal } from '@/api/career'
import { errorMessage } from '@/api/http'
import { updateMe } from '@/api/users'
import { useCoachMarks } from '@/components/onboarding/useCoachMarks'
import { redirectTarget } from '@/router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const coach = useCoachMarks()

const QUESTIONS = 3
const index = ref(0)
const jobRole = ref(null)
const hasProject = ref(null)
const level = ref(null)
const busy = ref(false)
const error = ref('')
const ready = ref(false)

// ③ 코드 3줄: 읽히는 만큼 고르면 기본 설명 수준이 된다 (가입 폼의 수준 고르기를 대신한다, AC20)
const CODE = `@GetMapping("/todos/{id}")
public Todo find(@PathVariable Long id) {
    return todoService.findById(id);
}`
const READ_OPTIONS = [
  { value: 'BEGINNER', label: '처음 보는 말이 많아요', hint: '용어부터 차근차근 설명해요 (입문)' },
  {
    value: 'JUNIOR',
    label: '대충 무슨 일인지 알겠어요',
    hint: '흐름과 이유 중심으로 설명해요 (주니어)',
  },
  { value: 'SENIOR', label: '한눈에 읽혀요', hint: '설계 의도와 트레이드오프 위주로 봐요 (숙련)' },
]

const answered = computed(() => [jobRole.value, hasProject.value, level.value][index.value] != null)

onMounted(async () => {
  const data = await coach.load()
  if (data?.welcomeDoneAt) {
    await router.replace({ name: 'dashboard' })
    return
  }
  ready.value = true
})

function next() {
  if (!answered.value) return
  if (index.value < QUESTIONS - 1) index.value += 1
  else finish()
}

function back() {
  if (index.value > 0) index.value -= 1
}

/** 가입 전에 가던 곳이 있으면 그리로, 없으면 ②의 답으로 */
function destination() {
  if (typeof route.query.redirect === 'string') return redirectTarget(route.query)
  return hasProject.value ? '/analyses/new' : '/try'
}

async function finish() {
  busy.value = true
  error.value = ''
  try {
    if (jobRole.value)
      await saveCareerGoal({ jobRole: jobRole.value, company: null, postingText: null })
    if (level.value) {
      const me = await updateMe({ level: level.value })
      auth.updateUser({ level: me?.level ?? level.value })
    }
    await coach.save({ welcomeDone: true, hasProject: hasProject.value })
    await router.push(destination())
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}

async function skip() {
  busy.value = true
  error.value = ''
  try {
    await coach.save({ welcomeDone: true })
    await router.push({ name: 'dashboard' })
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section
    v-if="ready"
    class="mx-auto flex w-full max-w-2xl min-w-0 flex-col gap-5 px-4 py-8"
    data-view="welcome"
    aria-labelledby="welcome-title"
  >
    <header class="flex flex-wrap items-baseline justify-between gap-2">
      <h1 id="welcome-title" class="m-0 text-2xl font-bold">시작하기 전에 세 가지만 물을게요</h1>
      <button
        type="button"
        class="cursor-pointer border-0 bg-transparent p-1 text-sm text-text-muted underline"
        data-action="welcome-skip"
        :disabled="busy"
        @click="skip"
      >
        건너뛰기
      </button>
    </header>
    <p class="m-0 text-sm text-text-muted" data-field="welcome-progress" aria-live="polite">
      {{ index + 1 }}/{{ QUESTIONS }}
    </p>

    <div v-if="index === 0" data-question="job">
      <h2 class="m-0 mb-3 text-lg font-semibold">1. 어떤 직무를 준비하고 있어요?</h2>
      <CareerRolePicker v-model="jobRole" />
    </div>

    <fieldset
      v-else-if="index === 1"
      class="m-0 flex flex-col gap-2 border-0 p-0"
      data-question="project"
    >
      <legend class="mb-3 p-0 text-lg font-semibold">2. 분석해 볼 내 프로젝트가 있어요?</legend>
      <label
        v-for="opt in [
          { value: true, label: '있어요', hint: '내 코드를 바로 분석해요' },
          {
            value: false,
            label: '아직 없어요',
            hint: '샘플 프로젝트의 흐름 하나를 먼저 따라가 봐요',
          },
        ]"
        :key="String(opt.value)"
        class="grid cursor-pointer grid-cols-[24px_1fr] items-start gap-x-3 rounded-sm border-[1.5px] border-border-input bg-surface px-4 py-3 has-checked:border-primary"
      >
        <input
          v-model="hasProject"
          type="radio"
          name="has-project"
          :value="opt.value"
          class="mt-1 size-5 accent-primary"
        />
        <strong>{{ opt.label }}</strong>
        <span class="col-start-2 text-sm text-text-muted">{{ opt.hint }}</span>
      </label>
    </fieldset>

    <fieldset v-else class="m-0 flex flex-col gap-2 border-0 p-0" data-question="level">
      <legend class="mb-3 p-0 text-lg font-semibold">3. 이 코드 3줄이 얼마나 읽혀요?</legend>
      <pre class="m-0 overflow-x-auto rounded-sm bg-bg p-3 text-sm"><code>{{ CODE }}</code></pre>
      <label
        v-for="opt in READ_OPTIONS"
        :key="opt.value"
        class="grid cursor-pointer grid-cols-[24px_1fr] items-start gap-x-3 rounded-sm border-[1.5px] border-border-input bg-surface px-4 py-3 has-checked:border-primary"
      >
        <input
          v-model="level"
          type="radio"
          name="read-level"
          :value="opt.value"
          class="mt-1 size-5 accent-primary"
        />
        <strong>{{ opt.label }}</strong>
        <span class="col-start-2 text-sm text-text-muted">{{ opt.hint }}</span>
      </label>
      <p class="m-0 text-xs text-text-muted">
        설명 수준은 분석할 때마다, 설정에서 언제든 바꿀 수 있어요.
      </p>
    </fieldset>

    <p v-if="error" class="m-0 text-sm text-danger" role="alert">{{ error }}</p>
    <div class="flex flex-wrap gap-2">
      <BaseButton
        v-if="index > 0"
        variant="secondary"
        :disabled="busy"
        data-action="welcome-back"
        @click="back"
      >
        이전
      </BaseButton>
      <BaseButton :disabled="!answered || busy" data-action="welcome-next" @click="next">
        {{ index < QUESTIONS - 1 ? '다음' : '시작하기' }}
      </BaseButton>
    </div>
  </section>
</template>
