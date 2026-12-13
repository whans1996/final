<script setup>
// SC-19 내 정보 수정·탈퇴 (F-03 AC10). 저장하면 헤더 닉네임·수준(store)에 바로 반영한다.
// WP-13b AC6: 절 순서 프로필(정보 수정·희망 직무·학습 목표 WP-7 AC25) → 비밀번호 변경 → 로그인 기기 → 알림 → 탈퇴. 탈퇴는 ConfirmDialog(danger)로 한 번 더 묻는다.
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import FormField from '@/components/common/FormField.vue'
import PasswordInput from '@/components/common/PasswordInput.vue'
import DesiredJobForm from '@/components/job/DesiredJobForm.vue'
import LearningGoalSection from '@/components/settings/LearningGoalSection.vue'
import NotificationSettingsSection from '@/components/settings/NotificationSettingsSection.vue'
import PasswordChangeSection from '@/components/settings/PasswordChangeSection.vue'
import SessionSection from '@/components/settings/SessionSection.vue'
import { fetchMe, updateMe, withdraw } from '@/api/users'
import { errorDetails, errorMessage } from '@/api/http'
import { BIO_MAX, LEVELS, validateProfile } from '@/utils/authValidation'

const auth = useAuthStore()
const router = useRouter()

const loading = ref(true)
const loadError = ref('')
const email = ref('')
const desiredJob = ref(null) // WP-8 AC21 희망 직무 (따로 저장)
const learningGoal = reactive({ dailyGoal: 3, targetDate: null }) // WP-7 AC25 (따로 저장)

const form = reactive({ nickname: '', bio: '', level: '' })
const fieldErrors = ref({})
const formError = ref('')
const saved = ref(false)
const saving = ref(false)

const leave = reactive({ password: '', confirmed: false })
const leaveErrors = ref({})
const leaveError = ref('')
const leaving = ref(false)
const leaveDialogOpen = ref(false)
const canLeave = computed(() => !!leave.password && leave.confirmed && !leaving.value)

const TEAM_NOTICE = '팀장인 팀은 가장 먼저 가입한 팀원에게 넘어가고, 혼자인 팀은 삭제됩니다.'

function fillForm(me) {
  email.value = me.email
  form.nickname = me.nickname
  form.bio = me.bio ?? ''
  form.level = me.level
  desiredJob.value = me.desiredJob ?? null
  learningGoal.dailyGoal = me.dailyGoal ?? 3
  learningGoal.targetDate = me.targetDate ?? null
}

// UC-9 U14: 불러오기 실패면 "다시 시도"로 다시 부른다
async function loadMe() {
  loading.value = true
  loadError.value = ''
  try {
    fillForm(await fetchMe())
  } catch (error) {
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
  }
}

onMounted(loadMe)

async function onSave() {
  formError.value = ''
  saved.value = false
  fieldErrors.value = validateProfile(form)
  if (Object.keys(fieldErrors.value).length > 0) return

  saving.value = true
  try {
    const me = await updateMe({ nickname: form.nickname.trim(), bio: form.bio, level: form.level })
    fillForm(me)
    auth.updateUser({ nickname: me.nickname, level: me.level })
    saved.value = true
  } catch (error) {
    fieldErrors.value = errorDetails(error)
    if (Object.keys(fieldErrors.value).length === 0) formError.value = errorMessage(error)
  } finally {
    saving.value = false
  }
}

function askWithdraw() {
  if (!canLeave.value) return
  leaveDialogOpen.value = true
}

async function onWithdraw() {
  if (!canLeave.value) return
  leaveErrors.value = {}
  leaveError.value = ''
  leaving.value = true
  try {
    await withdraw(leave.password)
  } catch (error) {
    leaveErrors.value = errorDetails(error)
    if (!leaveErrors.value.password) leaveError.value = errorMessage(error)
    leaving.value = false
    // 오류는 폼(비밀번호 칸 아래·폼 위)에 보이므로 확인창을 닫는다
    leaveDialogOpen.value = false
    return
  }
  leaving.value = false
  leaveDialogOpen.value = false
  // 서버가 refresh 쿠키와 모든 기기의 토큰을 이미 폐기했으므로 이 기기의 상태만 비운다
  auth.clear()
  await router.push({ name: 'home' })
}
</script>

<template>
  <section class="mx-auto max-w-[560px] py-8">
    <h1>내 정보</h1>
    <p v-if="loading" class="text-text-muted">불러오는 중…</p>
    <div v-else-if="loadError" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="loadMe">
        다시 시도
      </BaseButton>
    </div>

    <template v-else>
      <form
        class="mt-6 flex flex-col gap-4 rounded-sm border bg-surface p-6 border-border"
        data-form="profile"
        novalidate
        @submit.prevent="onSave"
      >
        <h2 class="m-0 text-lg">정보 수정</h2>
        <p v-if="formError" class="m-0 text-danger" role="alert">{{ formError }}</p>

        <FormField v-slot="{ id }" label="이메일" data-field="email">
          <input
            :id="id"
            :value="email"
            name="email"
            type="email"
            disabled
            class="rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger disabled:bg-bg disabled:text-text-muted"
          />
        </FormField>

        <FormField
          v-slot="{ id, describedBy, invalid }"
          label="닉네임"
          :error="fieldErrors.nickname"
          hint="2~20자, 한글·영문·숫자·_"
          data-field="nickname"
        >
          <input
            :id="id"
            v-model="form.nickname"
            name="nickname"
            type="text"
            autocomplete="nickname"
            :aria-describedby="describedBy"
            :aria-invalid="invalid"
            class="rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger disabled:bg-bg disabled:text-text-muted"
          />
        </FormField>

        <FormField
          v-slot="{ id, describedBy, invalid }"
          label="소개"
          :error="fieldErrors.bio"
          :hint="`${form.bio.trim().length} / ${BIO_MAX}`"
          data-field="bio"
        >
          <textarea
            :id="id"
            v-model="form.bio"
            name="bio"
            rows="4"
            :aria-describedby="describedBy"
            :aria-invalid="invalid"
            class="resize-y rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger disabled:bg-bg disabled:text-text-muted"
          ></textarea>
        </FormField>

        <!-- 수준 고르기는 설명이 붙은 라디오 카드 묶음이라 FormField 대신 fieldset으로 둔다 (CD-1b AC8) -->
        <fieldset class="m-0 flex flex-col gap-2 border-0 p-0">
          <legend class="text-sm font-semibold">내 학습 수준</legend>
          <p class="m-0 text-sm text-text-muted">새로 요청하는 분석 설명의 기본 난이도가 됩니다.</p>
          <label
            v-for="item in LEVELS"
            :key="item.value"
            class="grid cursor-pointer grid-cols-[auto_1fr] gap-x-2 rounded-sm border border-border p-3 has-checked:border-primary has-checked:bg-primary-soft"
          >
            <input
              v-model="form.level"
              type="radio"
              name="level"
              :value="item.value"
              class="row-span-2 self-center accent-primary"
            />
            <strong>{{ item.label }}</strong>
            <span class="text-sm text-text-muted">{{ item.description }}</span>
          </label>
          <p v-if="fieldErrors.level" class="m-0 text-sm text-danger" data-error="level">
            {{ fieldErrors.level }}
          </p>
        </fieldset>

        <p v-if="saved" class="m-0 text-primary" data-message="profile-saved" role="status">
          저장했습니다.
        </p>
        <BaseButton type="submit" :loading="saving" loading-label="저장 중…"> 저장하기 </BaseButton>
      </form>

      <DesiredJobForm :desired-job="desiredJob" @saved="desiredJob = $event?.desiredJob ?? null" />
      <LearningGoalSection
        :daily-goal="learningGoal.dailyGoal"
        :target-date="learningGoal.targetDate"
        @saved="
          Object.assign(learningGoal, {
            dailyGoal: $event.dailyGoal,
            targetDate: $event.targetDate,
          })
        "
      />

      <PasswordChangeSection class="mt-6" />
      <SessionSection class="mt-6" />
      <NotificationSettingsSection class="mt-6" />

      <form
        class="mt-6 flex flex-col gap-4 rounded-sm border bg-surface p-6 border-danger/40"
        data-form="withdraw"
        novalidate
        @submit.prevent="askWithdraw"
      >
        <h2 class="m-0 text-lg text-danger">회원 탈퇴</h2>
        <p class="m-0 text-text-muted" data-role="withdraw-notice">
          탈퇴하면 이메일·닉네임·소개가 지워지고 모든 기기에서 로그아웃됩니다. 내 분석(업로드한
          코드와 결과)은 모두 삭제됩니다. {{ TEAM_NOTICE }} 작성한 글과 댓글은 "탈퇴한 사용자"로
          남습니다.
        </p>
        <p v-if="leaveError" class="m-0 text-danger" role="alert">{{ leaveError }}</p>

        <FormField
          v-slot="{ id, describedBy, invalid }"
          label="현재 비밀번호"
          :error="leaveErrors.password"
          data-field="withdraw-password"
        >
          <PasswordInput
            :id="id"
            v-model="leave.password"
            name="withdraw-password"
            autocomplete="current-password"
            :described-by="describedBy"
            :invalid="invalid"
          />
        </FormField>

        <label class="flex items-start gap-2">
          <input
            v-model="leave.confirmed"
            type="checkbox"
            name="withdraw-confirm"
            class="mt-1.5 accent-danger"
          />
          <span>탈퇴하면 되돌릴 수 없다는 것을 확인했습니다.</span>
        </label>

        <BaseButton variant="danger" type="submit" data-action="withdraw" :disabled="!canLeave">
          탈퇴하기
        </BaseButton>
      </form>

      <ConfirmDialog
        v-model:open="leaveDialogOpen"
        title="정말 탈퇴할까요?"
        :message="`되돌릴 수 없어요. ${TEAM_NOTICE}`"
        confirm-label="탈퇴하기"
        danger
        :loading="leaving"
        @confirm="onWithdraw"
      />
    </template>
  </section>
</template>
