<script setup>
// 설정 화면 "비밀번호 변경" 절 (WP-13b AC2·AC3, API는 WP-3 AC17).
// 성공 응답은 로그인과 같은 형식이라 auth store에 새 세션을 넣는다 (서버가 다른 기기의 Refresh 토큰을 폐기).
// 실패하면 입력은 두고 현재 비밀번호 칸만 비운다.
import { reactive, ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'
import PasswordInput from '@/components/common/PasswordInput.vue'
import { changePassword } from '@/api/auth'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { validatePasswordChange } from '@/utils/authValidation'

const auth = useAuthStore()

const form = reactive({ currentPassword: '', newPassword: '', newPasswordConfirm: '' })
const fieldErrors = ref({})
const formError = ref('')
const done = ref('')
const saving = ref(false)

const CODE_MESSAGES = {
  USER_005: '시연 계정은 비밀번호를 바꿀 수 없어요',
  COMMON_429: '잠시 뒤 다시 시도해 주세요 (10분에 5번까지)',
}

async function onSubmit() {
  if (saving.value) return
  formError.value = ''
  done.value = ''
  fieldErrors.value = validatePasswordChange(form)
  if (Object.keys(fieldErrors.value).length > 0) return

  saving.value = true
  try {
    const session = await changePassword({
      currentPassword: form.currentPassword,
      newPassword: form.newPassword,
    })
    auth.setSession(session)
    Object.assign(form, { currentPassword: '', newPassword: '', newPasswordConfirm: '' })
    done.value = '비밀번호를 바꿨어요. 다른 기기는 로그아웃됐어요'
  } catch (error) {
    const code = errorCode(error)
    fieldErrors.value = errorDetails(error)
    if (CODE_MESSAGES[code]) formError.value = CODE_MESSAGES[code]
    else if (Object.keys(fieldErrors.value).length === 0) formError.value = errorMessage(error)
    form.currentPassword = ''
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <form
    class="flex scroll-mt-20 flex-col gap-[18px] rounded-md border border-border bg-surface px-5 py-6 shadow-1 sm:px-8 sm:py-7"
    data-form="password"
    aria-labelledby="settings-password-title"
    novalidate
    @submit.prevent="onSubmit"
  >
    <h2 id="settings-password-title" class="m-0 text-lg">비밀번호 변경</h2>
    <p v-if="formError" class="m-0 text-danger" role="alert">{{ formError }}</p>

    <FormField
      v-slot="{ id, describedBy, invalid }"
      label="현재 비밀번호"
      :error="fieldErrors.currentPassword"
      data-field="currentPassword"
    >
      <PasswordInput
        :id="id"
        v-model="form.currentPassword"
        name="currentPassword"
        autocomplete="current-password"
        :described-by="describedBy"
        :invalid="invalid"
      />
    </FormField>

    <div class="grid grid-cols-1 items-start gap-4 sm:grid-cols-2">
      <FormField
        v-slot="{ id, describedBy, invalid }"
        label="새 비밀번호"
        :error="fieldErrors.newPassword"
        hint="8~64자 영문·숫자·특수문자, 영문과 숫자 모두 포함"
        data-field="newPassword"
      >
        <PasswordInput
          :id="id"
          v-model="form.newPassword"
          name="newPassword"
          autocomplete="new-password"
          :described-by="describedBy"
          :invalid="invalid"
        />
      </FormField>

      <FormField
        v-slot="{ id, describedBy, invalid }"
        label="새 비밀번호 확인"
        :error="fieldErrors.newPasswordConfirm"
        data-field="newPasswordConfirm"
      >
        <PasswordInput
          :id="id"
          v-model="form.newPasswordConfirm"
          name="newPasswordConfirm"
          autocomplete="new-password"
          :described-by="describedBy"
          :invalid="invalid"
        />
      </FormField>
    </div>

    <!-- 알림 영역은 늘 두고(스크린리더가 바뀜을 읽게) 비었을 때만 화면에서 감춘다 -->
    <p
      class="m-0 text-success"
      :class="{ 'sr-only': !done }"
      data-message="password-changed"
      aria-live="polite"
    >
      {{ done }}
    </p>
    <BaseButton
      type="submit"
      variant="secondary"
      :loading="saving"
      loading-label="바꾸는 중…"
      class="self-start"
    >
      비밀번호 바꾸기
    </BaseButton>
  </form>
</template>
