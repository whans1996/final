<script setup>
// SC-03 회원가입 (F-01). 가입에 성공하면 같은 자격 증명으로 로그인한 뒤 redirect 쿼리 또는 대시보드(F-16)로 이동한다.
// WP-3 AC8: 초대 코드(서버가 요구할 때만), 이용 안내 동의·만 14세 확인(둘 다 켜야 가입 버튼이 눌린다) 최소 칸.
// 비밀번호 보기(U17)는 WP-13b AC1 (PasswordInput).
// UX-18 AC19 (시안 signup·signup2): 이메일 → 비밀번호 → 닉네임 → 동의를 한 칸씩 묻는다. "다음"은 지금 칸만 검사하고, 마지막 칸에서 한 번에 보낸다.
// 서버가 앞 칸의 잘못(이미 쓰는 이메일 등)을 알려 주면 그 칸으로 돌아간다. 초대 코드 칸은 마지막 칸에 있다.
import { computed, nextTick, onMounted, reactive, ref, useTemplateRef } from 'vue'
import { Check, Circle } from 'lucide-vue-next'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import StepFrame from '@/components/brand/StepFrame.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'
import PasswordInput from '@/components/common/PasswordInput.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import { fetchSignupOptions, signup } from '@/api/auth'
import { INVITE_NOTE } from '@/views/landing/links'
import { errorDetails, errorMessage } from '@/api/http'
import { welcomeRoute } from '@/views/onboarding/welcomeRoute'
import { validateSignup } from '@/utils/authValidation'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

// 수준 고르기는 가입 뒤 3질문 ③ 자가 진단이 정한다 (FR-1b AC20). 그 전까지 기본은 입문
const form = reactive({ email: '', password: '', nickname: '', level: 'BEGINNER', inviteCode: '' })
const agreeTerms = ref(false)
const ageOver14 = ref(false)
const fieldErrors = ref({})
const formError = ref('')
const submitting = ref(false)

// 기본은 누구나 가입이라 초대 코드 칸은 설정이 요구하거나 서버가 초대 코드 오류를 줄 때만 보인다 (WP-3 AC8).
// 고지 버전 없이는 가입이 늘 거절되므로, 설정을 못 받았으면 "다시 시도"나 제출 때 다시 받는다
const inviteRequired = ref(false)
const termsVersion = ref(null)
const optionsError = ref('')
const canSubmit = computed(() => agreeTerms.value && ageOver14.value && !submitting.value)
// UC-9 U11: 버튼이 꺼진 이유를 버튼 아래 한 줄로 알리고 버튼이 그 줄을 가리킨다
const missingText = computed(() => {
  if (submitting.value) return ''
  const missing = []
  if (!agreeTerms.value) missing.push('약관 동의')
  if (!ageOver14.value) missing.push('만 14세 이상 확인')
  return missing.length ? `${missing.join('·')}에 체크해야 가입할 수 있어요.` : ''
})

let optionsLoading = null
function loadOptions() {
  optionsLoading ??= fetchSignupOptions()
    .then((options) => {
      inviteRequired.value = options.inviteRequired === true
      termsVersion.value = options.termsVersion ?? null
      optionsError.value = ''
    })
    .catch(() => {
      optionsError.value =
        '가입에 필요한 설정을 불러오지 못했어요. 연결을 확인하고 다시 시도해 주세요.'
    })
    .finally(() => {
      optionsLoading = null
    })
  return optionsLoading
}
onMounted(loadOptions)

const INVITE_CODE_REQUIRED = '초대 코드를 입력하세요.'

// ---- 한 칸씩 (UX-18 AC19) ----
const STEPS = ['email', 'password', 'nickname', 'consent']
const step = ref(0)
const current = computed(() => STEPS[step.value])
const isLast = computed(() => step.value === STEPS.length - 1)
const man = useTemplateRef('man')
const formEl = useTemplateRef('formEl')
const TALK = {
  email: '어디로 로그인할까요?',
  password: '비밀번호를 정해요. 안 볼게요!',
  nickname: '뭐라고 부를까요?',
}
const talk = computed(() =>
  isLast.value
    ? `${form.nickname.trim() ? `${form.nickname.trim()} 님, ` : ''}마지막이에요`
    : TALK[current.value],
)
const PASSWORD_RULES = [
  { label: '8자 이상', ok: (v) => v.length >= 8 },
  { label: '영문과 숫자를 함께', ok: (v) => /[A-Za-z]/.test(v) && /\d/.test(v) },
]
const hiding = ref(false)

async function goStep(i) {
  step.value = i
  await nextTick()
  formEl.value?.querySelector(`[data-step="${STEPS[i]}"] input`)?.focus()
}
/** 지금 칸만 검사하고 다음 칸으로. 마지막 칸이면 가입을 보낸다 */
function onNext() {
  if (isLast.value) return onSubmit()
  const error = validateSignup(form)[current.value]
  fieldErrors.value = { ...fieldErrors.value, [current.value]: error }
  if (error) {
    man.value?.wrong()
    return
  }
  man.value?.right()
  goStep(step.value + 1)
}
/** 잘못이 있는 첫 칸으로 간다 (초대 코드·동의는 마지막 칸) */
function showFirstError() {
  man.value?.wrong()
  const i = STEPS.findIndex((key) => fieldErrors.value[key])
  if (i >= 0) goStep(i)
}

async function onSubmit() {
  if (!canSubmit.value) return
  if (termsVersion.value === null) {
    submitting.value = true
    await loadOptions()
    submitting.value = false
    if (optionsError.value) return
  }
  formError.value = ''
  fieldErrors.value = validateSignup(form)
  if (inviteRequired.value && !form.inviteCode.trim()) {
    fieldErrors.value = { ...fieldErrors.value, inviteCode: INVITE_CODE_REQUIRED }
  }
  if (Object.keys(fieldErrors.value).length > 0) {
    showFirstError()
    return
  }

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
    if (fieldErrors.value.inviteCode) inviteRequired.value = true
    if (Object.keys(fieldErrors.value).length === 0) formError.value = errorMessage(error)
    showFirstError()
    submitting.value = false
    return
  }
  try {
    await auth.login({ email: form.email, password: form.password })
    // 막 가입한 회원은 3질문부터 (FR-1b AC18). 가던 곳(redirect)은 3질문을 마친 뒤 간다
    // 뒤로 가기에 가입 화면이 남지 않게 바꿔 쓴다 (UX-17 AC39)
    await router.replace(welcomeRoute(route.query))
  } catch {
    // 가입은 끝났으므로 다시 제출하게 두지 않고(409) 로그인 화면에서 이어 가게 한다
    await router.replace({ name: 'login', query: { ...route.query, joined: '1' } })
  } finally {
    submitting.value = false
  }
}

// 초대 코드는 서버가 요구할 때만 마지막 칸(동의) 위에 둔다
const fieldKeys = computed(() => [
  'email',
  'password',
  'nickname',
  ...(inviteRequired.value ? ['inviteCode'] : []),
  'consent',
])
const shown = (key) => key === current.value || (key === 'inviteCode' && isLast.value)

const INPUT =
  'min-h-14 w-full rounded-sm border-2 border-border-input bg-bg px-4.5 text-base text-text placeholder:text-text-muted hover:border-text-muted focus-visible:border-primary focus-visible:outline-2 focus-visible:outline-offset-0 focus-visible:outline-primary aria-invalid:border-danger'
</script>

<template>
  <StepFrame
    data-view="signup"
    :value="step + 0.6"
    :max="STEPS.length"
    label="가입 진행"
    :value-text="`${STEPS.length}칸 가운데 ${step + 1}번째`"
  >
    <h1 class="sr-only">회원가입</h1>
    <div class="flex items-end gap-4">
      <WayBuddy ref="man" :size="150" :mood="hiding ? 'sleep' : isLast ? 'smile' : 'idle'" />
      <p
        :key="current"
        class="way-pop m-0 mb-5 rounded-[18px_18px_18px_5px] bg-primary px-4 py-2.5 text-base leading-snug font-bold break-keep text-on-solid"
        data-role="signup-say"
      >
        {{ talk }}
      </p>
    </div>
    <form
      id="signup-form"
      ref="formEl"
      class="mt-6 flex flex-col gap-4"
      novalidate
      @submit.prevent="onNext"
    >
      <p
        v-if="formError"
        class="m-0 rounded-sm bg-danger-soft px-4.5 py-3.5 text-sm font-semibold text-danger"
        role="alert"
      >
        {{ formError }}
      </p>
      <div v-if="optionsError" class="flex flex-wrap items-center gap-3">
        <p class="m-0 text-sm text-danger" role="alert" data-error="signup-options">
          {{ optionsError }}
        </p>
        <BaseButton variant="secondary" size="sm" data-action="retry-options" @click="loadOptions">
          다시 시도
        </BaseButton>
      </div>

      <div v-for="key in fieldKeys" v-show="shown(key)" :key="key" :data-step="key">
        <FormField
          v-if="key === 'inviteCode'"
          v-slot="{ id, describedBy, invalid }"
          label="초대 코드"
          :error="fieldErrors.inviteCode"
          :hint="`${INVITE_NOTE} 12자이고 대소문자·-는 상관없어요.`"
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
            placeholder="XXXX-XXXX-XXXX"
            :aria-describedby="describedBy"
            :aria-invalid="invalid"
            :class="[INPUT, 'font-mono uppercase']"
          />
        </FormField>

        <FormField
          v-else-if="key === 'email'"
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
            :class="INPUT"
          />
        </FormField>

        <FormField
          v-else-if="key === 'password'"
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
            @focusin="hiding = true"
            @focusout="hiding = false"
          />
        </FormField>

        <FormField
          v-else-if="key === 'nickname'"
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
            :class="INPUT"
          />
        </FormField>

        <ul
          v-if="key === 'password'"
          class="m-0 mt-3 flex list-none flex-col gap-1.5 p-0"
          data-role="password-rules"
        >
          <li
            v-for="rule in PASSWORD_RULES"
            :key="rule.label"
            class="flex items-center gap-2 text-base font-semibold"
            :class="rule.ok(form.password) ? 'text-success' : 'text-text-muted'"
          >
            <component
              :is="rule.ok(form.password) ? Check : Circle"
              class="size-5.5"
              stroke-width="3"
              aria-hidden="true"
            />
            {{ rule.label
            }}<span class="sr-only">{{ rule.ok(form.password) ? ' (맞음)' : ' (아직)' }}</span>
          </li>
        </ul>

        <!-- WP-3 AC8: 둘 다 켜야 가입 버튼이 눌린다. 버전이 바뀌었다는 서버 응답은 termsVersion 아래에 보인다 -->
        <fieldset
          v-if="key === 'consent'"
          class="m-0 flex min-w-0 flex-col gap-1 border-0 p-0"
          data-field="consent"
        >
          <legend class="mb-0.5 p-0 text-sm font-semibold">동의</legend>
          <label class="flex min-h-11 cursor-pointer items-start gap-3 py-2.5">
            <input
              v-model="agreeTerms"
              type="checkbox"
              name="agreeTerms"
              class="mt-[3px] size-[22px] shrink-0 accent-primary"
            />
            <span>
              <RouterLink :to="{ name: 'terms' }" target="_blank" data-role="terms-link"
                >이용 안내·개인정보 처리 방침</RouterLink
              >을 읽었고 동의합니다.
            </span>
          </label>
          <label class="flex min-h-11 cursor-pointer items-start gap-3 py-2.5">
            <input
              v-model="ageOver14"
              type="checkbox"
              name="ageOver14"
              class="mt-[3px] size-[22px] shrink-0 accent-primary"
            />
            <span>만 14세 이상이에요.</span>
          </label>
          <p
            v-for="errorKey in ['agreeTerms', 'ageOver14', 'termsVersion']"
            v-show="fieldErrors[errorKey]"
            :key="errorKey"
            class="m-0 text-sm text-danger"
            :data-error="errorKey"
          >
            {{ fieldErrors[errorKey] }}
          </p>
        </fieldset>
      </div>

      <p
        v-if="isLast && missingText"
        id="signup-submit-missing"
        class="m-0 text-sm text-text-muted"
        data-message="submit-missing"
      >
        {{ missingText }}
      </p>
      <p v-if="!isLast" class="m-0 text-sm text-text-muted">
        이메일, 비밀번호, 닉네임, 동의를 한 번에 하나씩 물어요.
      </p>
    </form>
    <p v-if="step === 0" class="m-0 mt-2 flex flex-wrap items-center gap-x-2">
      이미 회원이라면
      <RouterLink
        :to="{ name: 'login', query: route.query }"
        class="inline-flex min-h-11 items-center font-bold no-underline underline-offset-4 hover:underline"
        >로그인</RouterLink
      >
    </p>
    <template #footer>
      <BaseButton
        v-if="step > 0"
        variant="ghost"
        class="-ms-6"
        data-action="signup-back"
        :disabled="submitting"
        @click="goStep(step - 1)"
        >이전</BaseButton
      >
      <BaseButton
        type="submit"
        form="signup-form"
        class="ms-auto min-h-14 px-8 text-lg"
        :disabled="isLast && !canSubmit"
        :loading="submitting"
        loading-label="가입 중…"
        :aria-describedby="isLast && missingText ? 'signup-submit-missing' : undefined"
      >
        {{ isLast ? '가입하기' : '다음' }}
      </BaseButton>
    </template>
  </StepFrame>
</template>
