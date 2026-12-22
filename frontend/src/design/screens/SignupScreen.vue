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
          gap: 14px;
          padding: 32px clamp(28px, 7vw, 110px);
          overflow: auto;
        "
      >
        <h1
          style="
            font-size: clamp(30px, 3vw, 44px);
            font-weight: 900;
            letter-spacing: -0.045em;
            line-height: 1.25;
          "
        >
          내 코드를 설명하러 가요
        </h1>
        <div v-if="d.inviteRequired">
          <label for="iv" style="font-weight: 700">초대 코드</label
          ><input
            class="in"
            id="iv"
            type="text"
            autocomplete="off"
            :value="d.iv"
            @input="d.on.iv($event)"
            :aria-invalid="d.b.iv"
            aria-describedby="ive"
          />
          <p id="ive" class="er" role="alert">{{ d.e.iv }}</p>
        </div>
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
          <label for="pw" style="font-weight: 700">비밀번호 (8자 이상)</label
          ><input
            class="in"
            id="pw"
            type="password"
            autocomplete="new-password"
            :value="d.pw"
            @input="d.on.pw($event)"
            :aria-invalid="d.b.pw"
            aria-describedby="pwe"
          />
          <p id="pwe" class="er" role="alert">{{ d.e.pw }}</p>
        </div>
        <div>
          <label for="nk" style="font-weight: 700">닉네임</label
          ><input
            class="in"
            id="nk"
            type="text"
            autocomplete="nickname"
            :value="d.nk"
            @input="d.on.nk($event)"
            :aria-invalid="d.b.nk"
            aria-describedby="nke"
          />
          <p id="nke" class="er" role="alert">{{ d.e.nk }}</p>
        </div>
        <div>
          <label class="ck"
            ><input type="checkbox" :checked="d.a1" @change="d.o1($event)" /><span
              ><RouterLink :to="L['Terms']">약관과 개인정보 처리</RouterLink>에 동의해요</span
            ></label
          ><label class="ck"
            ><input type="checkbox" :checked="d.a2" @change="d.o2($event)" />만 14세
            이상이에요</label
          >
        </div>
        <button class="b" style="background: #ff5c1a" :disabled="d.no">{{ d.bt }}</button>
        <p>
          이미 회원이라면 <RouterLink :to="L['Login']" style="font-weight: 700">로그인</RouterLink>
        </p>
      </form>
    </main>
  </div>
</template>

<script setup>
// SC-03 회원가입 (UX-16 시안 12-23 Join). 초대 코드 칸은 서버가 요구할 때만 (WP-3 AC8).
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchSignupOptions, signup } from '@/api/auth'
import { errorDetails, errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { validateSignup } from '@/utils/authValidation'
import { welcomeRoute } from '@/views/onboarding/welcomeRoute'
import { L } from '../links'
import '../design.css'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const form = reactive({ email: '', password: '', nickname: '', level: 'BEGINNER', inviteCode: '' })
const agreeTerms = ref(false)
const ageOver14 = ref(false)
const errors = ref({})
const submitting = ref(false)
const inviteRequired = ref(null)
const termsVersion = ref(null)

onMounted(async () => {
  try {
    const options = await fetchSignupOptions()
    inviteRequired.value = options.inviteRequired !== false
    termsVersion.value = options.termsVersion ?? null
  } catch {
    inviteRequired.value = true
  }
})

async function go(event) {
  event.preventDefault()
  if (!agreeTerms.value || !ageOver14.value) return
  if (inviteRequired.value === null) inviteRequired.value = true
  errors.value = validateSignup(form)
  if (inviteRequired.value && !form.inviteCode.trim()) {
    errors.value = { ...errors.value, inviteCode: '초대 코드를 입력하세요.' }
  }
  if (Object.keys(errors.value).length > 0) return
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
    const details = errorDetails(error)
    errors.value = Object.keys(details).length ? details : { email: errorMessage(error) }
    submitting.value = false
    return
  }
  try {
    await auth.login({ email: form.email, password: form.password })
    await router.push(welcomeRoute(route.query))
  } catch {
    await router.push({ name: 'login', query: { ...route.query, joined: '1' } })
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
  inviteRequired: inviteRequired.value === true,
  iv: form.inviteCode,
  em: form.email,
  pw: form.password,
  nk: form.nickname,
  on: { iv: set('inviteCode'), em: set('email'), pw: set('password'), nk: set('nickname') },
  b: {
    iv: !!errors.value.inviteCode,
    em: !!errors.value.email,
    pw: !!errors.value.password,
    nk: !!errors.value.nickname,
  },
  e: {
    iv: errors.value.inviteCode ?? '',
    em: errors.value.email ?? '',
    pw: errors.value.password ?? '',
    nk: errors.value.nickname ?? '',
  },
  a1: agreeTerms.value,
  a2: ageOver14.value,
  o1: (event) => (agreeTerms.value = event.target.checked),
  o2: (event) => (ageOver14.value = event.target.checked),
  no: !agreeTerms.value || !ageOver14.value || submitting.value,
  bt: submitting.value ? '가입하고 있어요' : '가입하기',
  go,
}))
</script>
