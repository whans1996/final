<script setup>
// SC-02 로그인 (F-02). 성공하면 redirect 쿼리 또는 대시보드(F-16)로 이동한다.
// 모양은 UX-18 시안 login: 셸 없는 한 단(route meta.layout 'bare'). 캐릭터가 이메일을 쓸 때 칸을 보고, 비밀번호를 쓸 때 눈을 감고, 틀리면 고개를 숙인다.
// 셸이 없으므로 "본문으로 건너뛰기"와 <main id="main">을 이 화면이 직접 단다 (랜딩과 같다).
// 시연 선택자: getByLabel('이메일')·getByLabel('비밀번호')·버튼 이름 정확히 "로그인". 비밀번호 보기 버튼은 두지 않는다
// (getByLabel('비밀번호')가 보기 버튼의 aria-label과 겹친다).
import { reactive, ref, useTemplateRef } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Check, CircleAlert } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import BrandName from '@/components/brand/BrandName.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'
import QLogo from '@/components/motion/QLogo.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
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
// 캐릭터: 이메일을 쓰면 칸을 보고, 비밀번호를 쓰면 눈을 감는다. 틀리면 고개를 숙인다 (사유는 글로 적는다)
const man = useTemplateRef('man')
const mood = ref('idle')

async function onSubmit() {
  formError.value = ''
  fieldErrors.value = validateLogin(form)
  if (Object.keys(fieldErrors.value).length > 0) {
    man.value?.wrong()
    return
  }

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
    man.value?.wrong()
  } finally {
    submitting.value = false
  }
}

const INPUT =
  'min-h-14 w-full rounded-sm border-2 border-border-input bg-bg px-4.5 text-base text-text placeholder:text-text-muted hover:border-text-muted focus-visible:border-primary focus-visible:outline-2 focus-visible:outline-offset-0 focus-visible:outline-primary aria-invalid:border-danger'
const FOOT_LINK =
  'inline-flex min-h-11 items-center rounded-sm px-2 text-sm font-semibold no-underline underline-offset-4 hover:underline'
</script>

<template>
  <div class="min-h-dvh bg-bg text-text" data-view="login">
    <SkipLink />
    <main
      id="main"
      tabindex="-1"
      class="mx-auto flex min-h-dvh w-full max-w-[31rem] flex-col px-5 pt-5 pb-10 outline-none sm:justify-center sm:px-6 sm:py-10"
    >
      <RouterLink
        to="/"
        class="flex min-h-11 items-center gap-3 self-start rounded-sm text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      >
        <QLogo :size="40" decorative />
        <BrandName large />
      </RouterLink>

      <div class="mt-5 flex items-end justify-between gap-3">
        <h1 class="m-0 pb-1 text-xl leading-[1.28] font-black tracking-[-0.035em] sm:text-2xl">
          이어서<br />걸어 볼까요?
        </h1>
        <WayBuddy ref="man" class="me-2" :size="156" :mood="mood" />
      </div>

      <div
        v-if="formError"
        class="mt-5 flex gap-3 rounded-sm bg-danger-soft px-4.5 py-3.5 text-sm text-danger"
      >
        <CircleAlert class="mt-0.5 size-5 shrink-0" aria-hidden="true" />
        <p class="m-0 font-semibold" role="alert">{{ formError }}</p>
      </div>
      <div
        v-else-if="route.query.joined"
        class="mt-5 flex gap-3 rounded-sm bg-success-soft px-4.5 py-3.5 text-sm text-success"
      >
        <Check class="mt-0.5 size-5 shrink-0" aria-hidden="true" />
        <p class="m-0 font-semibold" role="status">가입됐어요. 로그인해 주세요.</p>
      </div>

      <form class="mt-5 flex flex-col gap-4.5" novalidate @submit.prevent="onSubmit">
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
            @focus="mood = 'focus'"
            @blur="mood = 'idle'"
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
            @focus="mood = 'sleep'"
            @blur="mood = 'idle'"
          />
        </FormField>

        <BaseButton
          type="submit"
          class="mt-1 min-h-15 w-full text-lg"
          :loading="submitting"
          loading-label="로그인 중…"
        >
          로그인
        </BaseButton>
      </form>
      <p class="m-0 mt-4 flex flex-wrap items-center justify-center gap-x-2">
        처음이라면
        <RouterLink
          :to="{ name: 'signup', query: route.query }"
          class="inline-flex min-h-11 items-center font-bold no-underline underline-offset-4 hover:underline"
          >회원가입</RouterLink
        >
      </p>
      <nav
        aria-label="안내"
        data-role="auth-footer"
        class="mt-2 flex flex-wrap justify-center gap-x-1"
      >
        <RouterLink to="/terms" :class="FOOT_LINK">이용 안내</RouterLink>
        <RouterLink to="/licenses" :class="FOOT_LINK">참고 문서와 라이선스</RouterLink>
        <RouterLink to="/help" :class="FOOT_LINK">도움말</RouterLink>
      </nav>
    </main>
  </div>
</template>
