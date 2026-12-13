<script setup>
// SC-03 회원가입 (F-01). 가입에 성공하면 같은 자격 증명으로 로그인한 뒤 redirect 쿼리 또는 대시보드(F-16)로 이동한다.
// WP-3 AC8: 초대 코드(서버가 요구할 때만), 이용 안내 동의·만 14세 확인(둘 다 켜야 가입 버튼이 눌린다) 최소 칸.
// 비밀번호 보기(U17)는 WP-13b AC1 (PasswordInput).
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'
import PasswordInput from '@/components/common/PasswordInput.vue'
import { fetchSignupOptions, signup } from '@/api/auth'
import { errorDetails, errorMessage } from '@/api/http'
import { redirectTarget } from '@/router'
import { LEVELS, validateSignup } from '@/utils/authValidation'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const form = reactive({ email: '', password: '', nickname: '', level: '', inviteCode: '' })
const agreeTerms = ref(false)
const ageOver14 = ref(false)
const fieldErrors = ref({})
const formError = ref('')
const submitting = ref(false)

// 설정을 받기 전(null)에는 칸을 숨겨 깜빡이지 않게 하고, 못 받으면 코드 칸을 보인다 (안전한 쪽).
// 고지 버전 없이 보내면 서버가 COMMON_400으로 알린다 (spec 5.1절)
const inviteRequired = ref(null)
const termsVersion = ref(null)
const canSubmit = computed(() => agreeTerms.value && ageOver14.value && !submitting.value)
// UC-9 U11: 버튼이 꺼진 이유를 버튼 아래 한 줄로 알리고 버튼이 그 줄을 가리킨다
const missingText = computed(() => {
  if (submitting.value) return ''
  const missing = []
  if (!agreeTerms.value) missing.push('약관 동의')
  if (!ageOver14.value) missing.push('만 14세 이상 확인')
  return missing.length ? `${missing.join('·')}에 체크해야 가입할 수 있어요.` : ''
})

onMounted(async () => {
  try {
    const options = await fetchSignupOptions()
    inviteRequired.value = options.inviteRequired !== false
    termsVersion.value = options.termsVersion ?? null
  } catch {
    inviteRequired.value = true
  }
})

const INVITE_CODE_REQUIRED = '초대 코드를 입력하세요.'

async function onSubmit() {
  if (!agreeTerms.value || !ageOver14.value) return
  // 설정을 받기 전에 누르면 코드가 필요한 것으로 보고 칸을 보인다
  if (inviteRequired.value === null) inviteRequired.value = true
  formError.value = ''
  fieldErrors.value = validateSignup(form)
  if (inviteRequired.value && !form.inviteCode.trim()) {
    fieldErrors.value = { ...fieldErrors.value, inviteCode: INVITE_CODE_REQUIRED }
  }
  if (Object.keys(fieldErrors.value).length > 0) return

  submitting.value = true
  try {
    const { inviteCode, ...rest } = form
    await signup({
      ...rest,
      inviteCode: inviteRequired.value ? inviteCode.trim() : undefined,
      agreeTerms: true,
      ageOver14: true,
      termsVersion: termsVersion.value,
    })
  } catch (error) {
    fieldErrors.value = errorDetails(error)
    if (Object.keys(fieldErrors.value).length === 0) formError.value = errorMessage(error)
    submitting.value = false
    return
  }
  try {
    await auth.login({ email: form.email, password: form.password })
    await router.push(redirectTarget(route.query))
  } catch {
    // 가입은 끝났으므로 다시 제출하게 두지 않고(409) 로그인 화면에서 이어 가게 한다
    await router.push({ name: 'login', query: { ...route.query, joined: '1' } })
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="mx-auto max-w-[480px] py-8">
    <h1>회원가입</h1>
    <form class="mt-6 flex flex-col gap-4" novalidate @submit.prevent="onSubmit">
      <p v-if="formError" class="m-0 text-danger" role="alert">{{ formError }}</p>

      <FormField
        v-if="inviteRequired === true"
        v-slot="{ id, describedBy, invalid }"
        label="초대 코드"
        :error="fieldErrors.inviteCode"
        hint="받은 초대 코드 12자 (대소문자·- 상관없음)"
        data-field="inviteCode"
      >
        <input
          :id="id"
          v-model="form.inviteCode"
          name="inviteCode"
          type="text"
          autocomplete="off"
          autocapitalize="characters"
          spellcheck="false"
          :aria-describedby="describedBy"
          :aria-invalid="invalid"
          class="rounded-sm border border-border bg-surface px-3 py-2 font-mono text-text uppercase aria-invalid:border-danger"
        />
      </FormField>

      <FormField
        v-slot="{ id, describedBy, invalid }"
        label="이메일"
        :error="fieldErrors.email"
        data-field="email"
      >
        <input
          :id="id"
          v-model="form.email"
          name="email"
          type="email"
          autocomplete="email"
          :aria-describedby="describedBy"
          :aria-invalid="invalid"
          class="rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger"
        />
      </FormField>

      <FormField
        v-slot="{ id, describedBy, invalid }"
        label="비밀번호"
        :error="fieldErrors.password"
        hint="8~64자 영문·숫자·특수문자, 영문과 숫자 모두 포함"
        data-field="password"
      >
        <!-- U17 비밀번호 보기 (WP-13b AC1). 보기 버튼이 확인 칸 역할을 해 확인 칸은 두지 않는다 -->
        <PasswordInput
          :id="id"
          v-model="form.password"
          name="password"
          autocomplete="new-password"
          :described-by="describedBy"
          :invalid="invalid"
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
          class="rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger"
        />
      </FormField>

      <!-- 수준 고르기는 설명이 붙은 라디오 카드 묶음이라 FormField 대신 fieldset으로 둔다 (CD-1b AC8) -->
      <fieldset class="m-0 flex flex-col gap-2 border-0 p-0">
        <legend class="text-sm font-semibold">내 학습 수준</legend>
        <p class="m-0 text-sm text-text-muted">
          설명의 기본 난이도가 됩니다. 분석할 때마다 바꿀 수 있어요.
        </p>
        <label
          v-for="item in LEVELS"
          :key="item.value"
          class="grid cursor-pointer grid-cols-[auto_1fr] gap-x-2 rounded-sm border border-border bg-surface p-3 has-checked:border-primary has-checked:bg-primary-soft"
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

      <!-- WP-3 AC8: 둘 다 켜야 가입 버튼이 눌린다. 버전이 바뀌었다는 서버 응답은 termsVersion 아래에 보인다 -->
      <fieldset class="m-0 flex flex-col gap-2 border-0 p-0" data-field="consent">
        <legend class="sr-only">동의</legend>
        <label class="flex items-start gap-2">
          <input
            v-model="agreeTerms"
            type="checkbox"
            name="agreeTerms"
            class="mt-1 accent-primary"
          />
          <span>
            <RouterLink :to="{ name: 'terms' }" target="_blank" data-role="terms-link"
              >이용 안내·개인정보 처리 방침</RouterLink
            >을 읽었고 동의합니다.
          </span>
        </label>
        <label class="flex items-start gap-2">
          <input v-model="ageOver14" type="checkbox" name="ageOver14" class="mt-1 accent-primary" />
          <span>만 14세 이상입니다.</span>
        </label>
        <p
          v-for="key in ['agreeTerms', 'ageOver14', 'termsVersion']"
          v-show="fieldErrors[key]"
          :key="key"
          class="m-0 text-sm text-danger"
          :data-error="key"
        >
          {{ fieldErrors[key] }}
        </p>
      </fieldset>

      <BaseButton
        type="submit"
        :disabled="!canSubmit"
        :loading="submitting"
        loading-label="가입 중…"
        :aria-describedby="missingText ? 'signup-submit-missing' : undefined"
      >
        가입하기
      </BaseButton>
      <p
        v-if="missingText"
        id="signup-submit-missing"
        class="m-0 text-sm text-text-muted"
        data-message="submit-missing"
      >
        {{ missingText }}
      </p>
    </form>
    <p class="mt-6 text-center text-text-muted">
      이미 계정이 있나요?
      <RouterLink :to="{ name: 'login', query: route.query }">로그인</RouterLink>
    </p>
  </section>
</template>
