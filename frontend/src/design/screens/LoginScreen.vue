<template>
  <div class="wc" style="display: contents">
    <main
      id="main"
      tabindex="-1"
      class="sp"
      style="
        height: 100vh;
        min-height: 680px;
        display: grid;
        grid-template-columns: minmax(0, 0.85fr) minmax(0, 1fr);
        background: #edf2f1;
        color: #10262e;
        font-family: 'Noto Sans KR Variable', 'Apple SD Gothic Neo', sans-serif;
        font-size: 17px;
        line-height: 1.55;
      "
    >
      <div class="q" aria-hidden="true" style="position: relative; overflow: hidden">
        <svg
          viewBox="0 0 600 900"
          width="100%"
          height="100%"
          preserveAspectRatio="xMaxYMid slice"
          fill="none"
          stroke-width="62"
          stroke-linecap="round"
          stroke-linejoin="round"
          style="position: absolute; inset: 0"
        >
          <path
            d="M150 330C150 210 220 150 330 150C430 150 500 220 500 320C500 420 420 450 370 486C330 512 320 540 320 570"
            stroke="#1F46F0"
          ></path>
          <path d="M320 690Q320 760 390 760H660" stroke="#FF5C1A"></path>
        </svg>
      </div>
      <form
        @submit="d.go($event)"
        novalidate
        style="
          background: #fff;
          display: flex;
          flex-direction: column;
          justify-content: center;
          gap: 18px;
          padding: 32px clamp(28px, 7vw, 110px);
        "
      >
        <h1 style="font-size: clamp(30px, 3vw, 44px); font-weight: 900; letter-spacing: -0.045em">
          이어서 배워요
        </h1>
        <div>
          <label for="em" style="font-weight: 700">이메일</label
          ><input
            class="in"
            id="em"
            type="email"
            autocomplete="email"
            :value="d.em"
            @input="d.on.em($event)"
            :aria-invalid="d.b.em"
            aria-describedby="eme"
          />
          <p id="eme" class="er" role="alert">{{ d.e.em }}</p>
        </div>
        <div>
          <label for="pw" style="font-weight: 700">비밀번호</label
          ><input
            class="in"
            id="pw"
            type="password"
            autocomplete="current-password"
            :value="d.pw"
            @input="d.on.pw($event)"
            :aria-invalid="d.b.pw"
            aria-describedby="pwe"
          />
          <p id="pwe" class="er" role="alert">{{ d.e.pw }}</p>
        </div>
        <button class="b" style="background: #ff5c1a">{{ d.bt }}</button>
        <p>처음이라면 <RouterLink :to="L['Join']" style="font-weight: 700">회원가입</RouterLink></p>
      </form>
    </main>
  </div>
</template>

<script setup>
// SC-02 로그인 (UX-16 시안 12-23 Login)
import { computed, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { errorDetails, errorMessage } from '@/api/http'
import { redirectTarget } from '@/router'
import { useAuthStore } from '@/stores/auth'
import { validateLogin } from '@/utils/authValidation'
import { welcomeRoute } from '@/views/onboarding/welcomeRoute'
import { L } from '../links'
import '../design.css'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const form = reactive({ email: '', password: '' })
const errors = ref({})
const submitting = ref(false)

async function go(event) {
  event.preventDefault()
  errors.value = validateLogin(form)
  if (Object.keys(errors.value).length > 0) return
  submitting.value = true
  try {
    await auth.login({ email: form.email, password: form.password })
    // 가입은 됐지만 자동 로그인이 실패해 여기로 온 회원(joined)은 3질문부터 (FR-1b AC18)
    await router.push(route.query.joined ? welcomeRoute(route.query) : redirectTarget(route.query))
  } catch (error) {
    const details = errorDetails(error)
    errors.value = Object.keys(details).length ? details : { password: errorMessage(error) }
  } finally {
    submitting.value = false
  }
}

const set = (key) => (event) => {
  form[key] = event.target.value
  errors.value = { ...errors.value, [key]: '' }
}

const d = computed(() => ({
  app: {},
  em: form.email,
  pw: form.password,
  on: { em: set('email'), pw: set('password') },
  b: { em: !!errors.value.email, pw: !!errors.value.password },
  e: { em: errors.value.email ?? '', pw: errors.value.password ?? '' },
  bt: submitting.value ? '로그인하고 있어요' : '로그인',
  go,
}))
</script>
