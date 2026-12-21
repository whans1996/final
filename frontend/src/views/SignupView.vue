<script setup>
import WayBuddy from '@/components/brand/WayBuddy.vue'
// SC-03 회원가입 (F-01). 가입에 성공하면 같은 자격 증명으로 로그인한 뒤 redirect 쿼리 또는 대시보드(F-16)로 이동한다.
// WP-3 AC8: 초대 코드(서버가 요구할 때만), 이용 안내 동의·만 14세 확인(둘 다 켜야 가입 버튼이 눌린다) 최소 칸.
// 비밀번호 보기(U17)는 WP-13b AC1 (PasswordInput).
// 모양은 물음길 Q-Account 보드 (NU-1h AC-H2): 셸 없는 2단(route meta.layout 'bare'), 왼쪽 "가입하면 이렇게 이어져요"·오른쪽 폼.
// 셸이 없으므로 "본문으로 건너뛰기"와 <main id="main">을 이 화면이 직접 단다.
// 연출(화면에 하나, 포커스할 때): 칸마다 왼쪽에 점과 선이 있고, 지금 포커스한 칸까지 길이 따라 내려간다
// (지나온 칸 = 채운 점·채운 선, 지금 칸 = 테두리 점과 둘레). 동작 줄이기면 선이 바로 끝 상태로 바뀐다. 장식이라 aria-hidden.
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'
import PasswordInput from '@/components/common/PasswordInput.vue'
import QLogo from '@/components/motion/QLogo.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import SkipLink from '@/layouts/SkipLink.vue'
import { fetchSignupOptions, signup } from '@/api/auth'
import { INVITE_NOTE } from '@/views/landing/links'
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

// ── 연출: 지금 칸을 따라 내려가는 길 (보드 .q-stp) ──
const reduced = useReducedMotion()
const stepKeys = computed(() => [
  ...(inviteRequired.value === true ? ['inviteCode'] : []),
  'email',
  'password',
  'nickname',
  'level',
  'consent',
])
const currentStep = ref(null)
const currentIndex = computed(() => Math.max(0, stepKeys.value.indexOf(currentStep.value)))
function stepState(i) {
  if (i < currentIndex.value) return 'done'
  return i === currentIndex.value ? 'current' : 'todo'
}
const DOT = {
  done: 'border-primary bg-primary',
  current: 'border-primary bg-surface ring-[6px] ring-primary-soft',
  todo: 'border-border bg-surface',
}

// 가입 화면 왼쪽 "이렇게 이어져요" (보드 문구)
const FLOW = [
  '공개 GitHub 주소나 ZIP으로 내 코드를 분석해요',
  '고른 수준의 말로 설명을 읽어요',
  '나온 개념을 카드로 정리하고 퀴즈로 확인해요',
  '틀린 것은 복습 계획에 저절로 들어가요',
]

const INPUT =
  'h-12 w-full rounded-sm border-[1.5px] border-border-input bg-surface px-3.5 text-base text-text placeholder:text-text-muted focus-visible:border-primary focus-visible:outline-3 focus-visible:outline-offset-1 focus-visible:outline-primary aria-invalid:border-danger'
</script>

<template>
  <div class="min-h-screen bg-bg text-text" data-view="signup">
    <SkipLink />
    <main id="main" tabindex="-1" class="grid min-h-screen outline-none lg:grid-cols-[420px_1fr]">
      <div
        data-role="auth-art"
        class="relative flex flex-col gap-5 overflow-hidden bg-night px-4 pt-8 pb-8 text-night-text sm:px-8 lg:gap-7 lg:pt-14 lg:pb-12 lg:pl-16"
      >
        <RouterLink
          to="/"
          class="flex min-h-11 items-center gap-2.5 self-start rounded-sm text-night-text no-underline focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-yel"
        >
          <QLogo :size="27" decorative color-class="text-yel" />
          <span class="text-lg leading-none font-black tracking-[-0.02em]">왜이코드</span>
          <span class="font-num text-xs font-medium text-night-muted">WayCode</span>
        </RouterLink>
        <p class="m-0 hidden text-2xl leading-tight font-black break-keep lg:block">
          가입하면<br />이렇게 이어져요
        </p>
        <ol data-role="signup-flow" class="m-0 hidden list-none flex-col gap-3.5 ps-0 lg:flex">
          <li v-for="(text, i) in FLOW" :key="text" class="flex items-baseline gap-3 break-keep">
            <span class="min-w-5 font-num text-sm font-semibold text-yel">0{{ i + 1 }}</span>
            <span>{{ text }}</span>
          </li>
        </ol>
        <p
          v-if="inviteRequired === true"
          class="m-0 text-sm break-keep text-night-muted lg:mt-auto lg:text-base"
        >
          {{ INVITE_NOTE }}
        </p>
        <!-- UX-9 왜이코드 길: 밤 바탕을 지나는 발자국 길과 길잡이 (장식) -->
        <svg
          class="pointer-events-none absolute inset-0 hidden size-full lg:block"
          viewBox="0 0 600 700"
          preserveAspectRatio="none"
          aria-hidden="true"
          focusable="false"
        >
          <path
            d="M40 650 C 200 600 120 420 300 380 S 520 220 560 60"
            fill="none"
            class="stroke-way"
            stroke-width="6"
            stroke-linecap="round"
            stroke-dasharray="1 16"
          />
        </svg>
        <WayBuddy :size="112" walking class="absolute top-[46%] left-[46%] hidden lg:block" />
      </div>

      <div
        class="flex flex-col gap-5 bg-surface px-4 pt-8 pb-10 sm:px-8 lg:pt-14 lg:pr-[120px] lg:pb-16 lg:pl-24"
      >
        <h1 class="m-0 text-2xl">회원가입</h1>
        <form class="flex flex-col" novalidate @submit.prevent="onSubmit">
          <p v-if="formError" class="m-0 mb-4 text-danger" role="alert">{{ formError }}</p>

          <div
            v-for="(key, i) in stepKeys"
            :key="key"
            class="relative ps-11"
            :class="i < stepKeys.length - 1 ? 'pb-6.5' : 'pb-6'"
            :data-step="key"
            :data-step-state="stepState(i)"
            @focusin="currentStep = key"
          >
            <!-- 장식: 칸 사이를 잇는 선(지나온 칸까지 채움)과 칸의 점 -->
            <span
              v-if="i < stepKeys.length - 1"
              aria-hidden="true"
              class="absolute top-3.5 -bottom-3.5 left-[11px] w-[3px] overflow-hidden rounded-full bg-border"
            >
              <span
                data-role="step-fill"
                class="block size-full origin-top bg-primary"
                :class="[
                  i < currentIndex ? 'scale-y-100' : 'scale-y-0',
                  reduced ? '' : 'transition-transform duration-500 ease-(--vn-ease)',
                ]"
              />
            </span>
            <span
              aria-hidden="true"
              data-role="step-dot"
              class="absolute top-1.5 left-1 size-[17px] rounded-full border-[3px]"
              :class="[DOT[stepState(i)], reduced ? '' : 'transition-colors duration-300']"
            />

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

            <!-- 수준 고르기는 설명이 붙은 라디오 카드 묶음이라 FormField 대신 fieldset으로 둔다 (CD-1b AC8) -->
            <fieldset
              v-else-if="key === 'level'"
              class="m-0 flex min-w-0 flex-col gap-2 border-0 p-0"
              data-field="level"
            >
              <legend class="mb-0.5 p-0 text-sm font-semibold">내 학습 수준</legend>
              <p class="m-0 text-sm leading-normal text-text-muted">
                설명의 기본 난이도가 돼요. 분석할 때마다 바꿀 수 있어요.
              </p>
              <div class="grid gap-2.5">
                <label
                  v-for="item in LEVELS"
                  :key="item.value"
                  class="grid cursor-pointer grid-cols-[24px_1fr] items-start gap-x-3 gap-y-1 rounded-sm border-[1.5px] border-border-input bg-surface px-4 py-3.5 hover:border-primary has-checked:border-primary has-checked:ring-4 has-checked:ring-primary-soft"
                >
                  <input
                    v-model="form.level"
                    type="radio"
                    name="level"
                    :value="item.value"
                    class="mt-[3px] size-5 accent-primary"
                  />
                  <strong class="text-base">{{ item.label }}</strong>
                  <span class="col-start-2 text-sm leading-normal text-text-muted">
                    {{ item.description }}
                  </span>
                </label>
              </div>
              <p v-if="fieldErrors.level" class="m-0 text-sm text-danger" data-error="level">
                {{ fieldErrors.level }}
              </p>
            </fieldset>

            <!-- WP-3 AC8: 둘 다 켜야 가입 버튼이 눌린다. 버전이 바뀌었다는 서버 응답은 termsVersion 아래에 보인다 -->
            <fieldset
              v-else-if="key === 'consent'"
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

          <div class="flex flex-col gap-2.5 ps-11">
            <BaseButton
              type="submit"
              class="min-h-12 w-full"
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
          </div>
        </form>
        <p class="m-0 ps-11 text-sm text-text-muted">
          이미 계정이 있나요?
          <RouterLink :to="{ name: 'login', query: route.query }">로그인</RouterLink>
        </p>
      </div>
    </main>
  </div>
</template>
