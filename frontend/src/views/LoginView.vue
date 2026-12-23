<script setup>
// SC-02 로그인 (F-02). 성공하면 redirect 쿼리 또는 대시보드(F-16)로 이동한다.
// 모양은 시안 Login (UX-17): 셸 없는 2단(route meta.layout 'bare'). 왼쪽 예 하나(AuthAside)·오른쪽 폼.
// 셸이 없으므로 "본문으로 건너뛰기"와 <main id="main">을 이 화면이 직접 단다 (랜딩과 같다).
// 시연 선택자: getByLabel('이메일')·getByLabel('비밀번호')·버튼 이름 정확히 "로그인". 비밀번호 보기 버튼은 두지 않는다
// (getByLabel('비밀번호')가 보기 버튼의 aria-label과 겹친다).
import { reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Check, CircleAlert } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import AuthAside from '@/components/brand/AuthAside.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'
import SkipLink from '@/layouts/SkipLink.vue'
import { errorDetails, errorMessage } from '@/api/http'
import { redirectTarget } from '@/router'
import { welcomeRoute } from '@/views/onboarding/welcomeRoute'
import { validateLogin } from '@/utils/authValidation'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const form = reactive({ email: '', password: '' })
const fieldErrors = ref({})
const formError = ref('')
const submitting = ref(false)

async function onSubmit() {
  formError.value = ''
  fieldErrors.value = validateLogin(form)
  if (Object.keys(fieldErrors.value).length > 0) return

  submitting.value = true
  try {
    await auth.login({ email: form.email, password: form.password })
    // 가입은 됐지만 자동 로그인이 실패해 여기로 온 회원(joined)은 3질문부터 (FR-1b AC18)
    // 뒤로 가기에 로그인 화면이 남지 않게 바꿔 쓴다 (UX-17 AC39)
    await router.replace(
      route.query.joined ? welcomeRoute(route.query) : redirectTarget(route.query),
    )
  } catch (error) {
    fieldErrors.value = errorDetails(error)
    formError.value = errorMessage(error)
  } finally {
    submitting.value = false
  }
}

const INPUT =
  'min-h-14 w-full rounded-full border-2 border-border-input bg-field px-5 text-base text-text placeholder:text-text-muted hover:border-text-muted focus-visible:border-primary focus-visible:outline-3 focus-visible:outline-offset-1 focus-visible:outline-primary aria-invalid:border-danger'
const FOOT_LINK =
  'inline-flex min-h-11 items-center rounded-sm px-2 text-sm text-text-muted no-underline hover:text-text hover:underline'
</script>

<template>
  <div class="min-h-screen bg-bg text-text" data-view="login">
    <SkipLink />
    <main
      id="main"
      tabindex="-1"
      class="grid min-h-screen grid-rows-[auto_1fr] outline-none lg:grid-cols-[minmax(0,.85fr)_minmax(0,1fr)] lg:grid-rows-1"
    >
      <AuthAside />

      <div
        class="flex flex-col gap-5 px-5 pt-6 pb-10 lg:justify-center lg:bg-surface lg:px-[clamp(28px,7vw,110px)] lg:py-10 [&>*]:mx-auto [&>*]:w-full [&>*]:max-w-[600px]"
      >
        <h1 class="m-0 text-xl leading-tight font-black tracking-[-0.045em] sm:text-2xl">
          이어서 배워요
        </h1>
        <div v-if="formError" class="flex gap-3 rounded-md bg-danger-soft px-5 py-3.5 text-sm">
          <CircleAlert class="mt-0.5 size-5 shrink-0 text-danger" aria-hidden="true" />
          <p class="m-0 font-semibold" role="alert">{{ formError }}</p>
        </div>
        <div
          v-else-if="route.query.joined"
          class="flex gap-3 rounded-md bg-success-soft px-5 py-3.5 text-sm"
        >
          <Check class="mt-0.5 size-5 shrink-0 text-success" aria-hidden="true" />
          <p class="m-0 font-semibold" role="status">가입됐어요. 로그인해 주세요.</p>
        </div>

        <form class="flex flex-col gap-4.5" novalidate @submit.prevent="onSubmit">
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
              placeholder="you@example.com"
              :aria-describedby="describedBy"
              :aria-invalid="invalid"
              :class="INPUT"
            />
          </FormField>

          <FormField
            v-slot="{ id, describedBy, invalid }"
            label="비밀번호"
            :error="fieldErrors.password"
            data-field="password"
          >
            <input
              :id="id"
              v-model="form.password"
              name="password"
              type="password"
              autocomplete="current-password"
              :aria-describedby="describedBy"
              :aria-invalid="invalid"
              :class="INPUT"
            />
          </FormField>

          <BaseButton
            type="submit"
            class="min-h-15 w-full text-lg"
            :loading="submitting"
            loading-label="로그인 중…"
          >
            로그인
          </BaseButton>
        </form>
        <p class="m-0 flex flex-wrap items-center gap-x-2">
          처음이라면
          <RouterLink
            :to="{ name: 'signup', query: route.query }"
            class="inline-flex min-h-11 items-center font-bold text-text"
            >회원가입</RouterLink
          >
        </p>
        <nav aria-label="안내" data-role="auth-footer" class="-ms-2 flex flex-wrap gap-1">
          <RouterLink to="/terms" :class="FOOT_LINK">이용 안내</RouterLink>
          <RouterLink to="/licenses" :class="FOOT_LINK">참고 문서와 라이선스</RouterLink>
          <RouterLink to="/help" :class="FOOT_LINK">도움말</RouterLink>
        </nav>
      </div>
    </main>
  </div>
</template>
