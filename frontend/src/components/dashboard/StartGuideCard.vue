<script setup>
// SC-04 대시보드 첫 방문 시작 안내 (UX-7 AC84·AC85). 취업 목표가 없고(set=false) 건너뛰지 않았으면 대시보드 맨 위에 3단계를 보인다.
// ① 직무(채용 직무명 5개) → ② 공고(선택, 회사·본문. 다음을 누르면 PUT /api/users/me/career-goal로 목표 저장) →
// ③ 5문항 자가 진단 → 추천 수준을 골라 PATCH /api/users/me level로 저장. 어느 단계에서든 "건너뛰기"로 닫고 회원마다 localStorage에 기억한다.
// 끝내거나 목표를 저장하면 'done'을 내보내 대시보드가 준비도 패널을 다시 불러온다
import { computed, reactive, ref } from 'vue'
import { fetchCareerGoal, saveCareerGoal } from '@/api/career'
import { useCoachMarks } from '@/components/onboarding/useCoachMarks'
import { updateMe } from '@/api/users'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { LEVELS } from '@/utils/authValidation'
import BaseButton from '@/components/common/BaseButton.vue'
import StepRail from '@/components/common/StepRail.vue'
import CareerRolePicker from '@/components/job/CareerRolePicker.vue'
import { COMPANY_MAX, POSTING_MAX } from '@/components/job/careerRoles'
import {
  DIAGNOSIS_QUESTIONS,
  allAnswered,
  recommendLevel,
  skipKey,
} from '@/components/dashboard/selfDiagnosis'

const emit = defineEmits(['done'])

const auth = useAuthStore()
const visible = ref(false)
const step = ref('job')
const STEPS = [
  { key: 'job', label: '직무' },
  { key: 'posting', label: '공고(선택)' },
  { key: 'diagnosis', label: '자가 진단' },
]

const form = reactive({ jobRole: null, company: '', postingText: '' })
const answers = reactive({})
const level = ref(null)
const busy = ref(false)
const error = ref('')

function skipped() {
  const id = auth.user?.id
  if (id == null) return false
  try {
    return localStorage.getItem(skipKey(id)) === '1'
  } catch {
    return false
  }
}

async function init() {
  if (skipped()) return
  // FR-1b AC19: 가입 직후 3질문을 마치거나 건너뛰었으면 다시 묻지 않는다 (직무·수준을 거기서 정했다)
  const onboarding = await useCoachMarks().load()
  if (onboarding?.welcomeDoneAt) return
  try {
    const goal = await fetchCareerGoal()
    visible.value = !!goal && goal.set === false
  } catch {
    // 안내는 덤이다: 불러오지 못하면 그리지 않는다
    visible.value = false
  }
}
init()

function skip() {
  const id = auth.user?.id
  if (id != null) {
    try {
      localStorage.setItem(skipKey(id), '1')
    } catch {
      // 저장소를 못 쓰면 이번만 닫는다
    }
  }
  visible.value = false
}

async function savePosting() {
  if (busy.value || !form.jobRole) return
  busy.value = true
  error.value = ''
  try {
    await saveCareerGoal({
      jobRole: form.jobRole,
      company: form.company.trim() || null,
      postingText: form.postingText.trim() || null,
    })
    emit('done')
    step.value = 'diagnosis'
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}

const answered = computed(() => allAnswered(answers))
const recommended = computed(() => (answered.value ? recommendLevel(answers) : null))

function showResult() {
  level.value = recommended.value
}

async function saveLevel() {
  if (busy.value || !level.value) return
  busy.value = true
  error.value = ''
  try {
    const me = await updateMe({ level: level.value })
    auth.updateUser({ level: me?.level ?? level.value })
    visible.value = false
    emit('done')
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}

const INPUT =
  'w-full rounded-sm border border-border-input bg-surface px-3 py-2 text-base text-text'
</script>

<template>
  <section
    v-if="visible"
    class="flex flex-col gap-4 rounded-md border border-border bg-surface px-5 py-6 shadow-1 sm:px-8"
    data-section="start-guide"
    aria-labelledby="start-guide-title"
  >
    <div class="flex flex-wrap items-start justify-between gap-3">
      <div class="flex flex-col gap-1">
        <h2 id="start-guide-title" class="m-0 text-lg">시작 안내</h2>
        <p class="m-0 text-sm text-text-muted">
          목표 직무와 수준을 정하면 대시보드가 그 직무에 맞춰 준비도를 보여 줘요. 1분이면 돼요.
        </p>
      </div>
      <BaseButton variant="ghost" size="sm" data-action="skip-start-guide" @click="skip">
        건너뛰기
      </BaseButton>
    </div>

    <StepRail :steps="STEPS" :model-value="step" label="시작 안내 단계" />
    <p v-if="error" class="m-0 text-danger" role="alert">{{ error }}</p>

    <!-- ① 직무 -->
    <fieldset v-if="step === 'job'" class="m-0 flex flex-col gap-3 border-0 p-0" data-step="job">
      <legend class="mb-2 font-semibold">1. 어떤 직무를 준비하고 있어요?</legend>
      <CareerRolePicker v-model="form.jobRole" name="startGuideRole" />
      <BaseButton
        class="self-start"
        :disabled="!form.jobRole"
        data-action="start-guide-next"
        @click="step = 'posting'"
      >
        다음
      </BaseButton>
    </fieldset>

    <!-- ② 공고 (선택) -->
    <div v-else-if="step === 'posting'" class="flex flex-col gap-3" data-step="posting">
      <p class="m-0 font-semibold">2. 지원하려는 공고가 있으면 붙여 넣어요 (선택)</p>
      <label class="flex flex-col gap-1.5 text-sm font-semibold">
        목표 회사
        <input
          v-model="form.company"
          name="startCompany"
          type="text"
          :maxlength="COMPANY_MAX"
          :class="INPUT"
        />
      </label>
      <label class="flex flex-col gap-1.5 text-sm font-semibold">
        채용 공고 본문
        <textarea
          v-model="form.postingText"
          name="startPosting"
          rows="5"
          :maxlength="POSTING_MAX"
          :class="INPUT"
        />
      </label>
      <p class="m-0 self-end font-num text-sm text-text-muted">
        {{ form.postingText.length.toLocaleString() }} / {{ POSTING_MAX.toLocaleString() }}자 · 나만
        봐요
      </p>
      <div class="flex flex-wrap gap-3">
        <BaseButton variant="secondary" data-action="start-guide-back" @click="step = 'job'">
          이전
        </BaseButton>
        <BaseButton
          :loading="busy"
          loading-label="저장 중…"
          data-action="start-guide-save-goal"
          @click="savePosting"
        >
          {{ form.postingText.trim() ? '저장하고 다음' : '공고 없이 다음' }}
        </BaseButton>
      </div>
    </div>

    <!-- ③ 5문항 자가 진단 → 수준 추천 -->
    <div v-else class="flex flex-col gap-3" data-step="diagnosis">
      <p class="m-0 font-semibold">3. 나와 가까운 쪽을 골라요</p>
      <fieldset
        v-for="(q, i) in DIAGNOSIS_QUESTIONS"
        :key="q.key"
        class="m-0 flex flex-col gap-1 border-0 border-t border-border p-0 pt-2"
        :data-question="q.key"
      >
        <legend class="text-sm">{{ i + 1 }}. {{ q.text }}</legend>
        <span class="flex gap-4 text-sm">
          <label class="inline-flex items-center gap-1">
            <input
              v-model="answers[q.key]"
              type="radio"
              :name="`diag-${q.key}`"
              :value="true"
              class="accent-primary"
            />
            예
          </label>
          <label class="inline-flex items-center gap-1">
            <input
              v-model="answers[q.key]"
              type="radio"
              :name="`diag-${q.key}`"
              :value="false"
              class="accent-primary"
            />
            아니요
          </label>
        </span>
      </fieldset>
      <BaseButton
        v-if="!level"
        class="self-start"
        :disabled="!answered"
        data-action="start-guide-result"
        @click="showResult"
      >
        결과 보기
      </BaseButton>
      <fieldset v-else class="m-0 flex flex-col gap-2 border-0 p-0" data-role="level-result">
        <legend class="mb-1 font-semibold">이 수준으로 설명할게요 (바꿀 수 있어요)</legend>
        <label
          v-for="item in LEVELS"
          :key="item.value"
          class="flex items-baseline gap-2 text-sm"
          :data-level-option="item.value"
        >
          <input
            v-model="level"
            type="radio"
            name="startLevel"
            :value="item.value"
            class="accent-primary"
          />
          <strong>{{ item.label }}</strong>
          <span v-if="item.value === recommended" class="text-primary" data-role="recommended"
            >추천</span
          >
          <span class="text-text-muted">{{ item.description }}</span>
        </label>
        <BaseButton
          class="self-start"
          :loading="busy"
          loading-label="저장 중…"
          data-action="start-guide-save-level"
          @click="saveLevel"
        >
          이 수준으로 시작
        </BaseButton>
      </fieldset>
    </div>
  </section>
</template>
