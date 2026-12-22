<script setup>
import WayBuddy from '@/components/brand/WayBuddy.vue'
// SC-02 로그인 (F-02). 성공하면 redirect 쿼리 또는 대시보드(F-16)로 이동한다.
// 모양은 물음길 Q-Account 보드 (NU-1h AC-H2): 셸 없는 2단(route meta.layout 'bare'). 왼쪽 그림·오른쪽 폼.
// 셸이 없으므로 "본문으로 건너뛰기"와 <main id="main">을 이 화면이 직접 단다 (랜딩과 같다).
// 시연 선택자: getByLabel('이메일')·getByLabel('비밀번호')·버튼 이름 정확히 "로그인". 비밀번호 보기 버튼은 두지 않는다
// (getByLabel('비밀번호')가 보기 버튼의 aria-label과 겹친다).
// 연출(화면에 하나, 들어올 때 한 번): "?"가 풀려 수준별 설명·개념 카드·퀴즈·복습 세 단계를 지나는 길(QPath).
// 단계 점·이름은 길이 지나갈 때 나타나고, 다 그리면 빛 점이 한 번 지나간다. 동작 줄이기면 모두 끝 상태로 바로 보인다.
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Check, CircleAlert } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'
import QLogo from '@/components/motion/QLogo.vue'
import QPath from '@/components/motion/QPath.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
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
    await router.push(route.query.joined ? welcomeRoute(route.query) : redirectTarget(route.query))
  } catch (error) {
    fieldErrors.value = errorDetails(error)
    formError.value = errorMessage(error)
  } finally {
    submitting.value = false
  }
}

// ── 연출: "?" → 세 단계를 지나는 길 (보드 .q-lgart) ──
const ART_PATH = 'M70 120a80 80 0 1 1 116 72c-21 11-30 25-30 46v20c0 38 23 57 58 57H770'
const DRAW_MS = 1600
const ART_NODES = [
  { x: 350, label: '수준별 설명', delay: 1050 },
  { x: 500, label: '개념 카드', delay: 1250 },
  { x: 650, label: '퀴즈·복습', delay: 1450 },
]
const reduced = useReducedMotion()
// 처음 그린 뒤 한 프레임 뒤에 켜야 투명 → 보임 전환이 일어난다
const entered = ref(false)
let enterFrame = 0
onMounted(() => {
  enterFrame = requestAnimationFrame(() => (entered.value = true))
})
// 다음 프레임 전에 떠나면 예약한 프레임을 지운다
onBeforeUnmount(() => cancelAnimationFrame(enterFrame))

const nodeStyle = (node) =>
  reduced.value ? {} : { transitionDelay: `${node.delay}ms`, transitionDuration: '450ms' }
const flowStyle = {
  offsetPath: `path("${ART_PATH}")`,
  offsetRotate: '0deg',
  opacity: 0,
  animation: `vn-glow-once 1600ms cubic-bezier(.45,0,.2,1) ${DRAW_MS + 300}ms both`,
}

const INPUT =
  'h-12 w-full rounded-sm border-[1.5px] border-border-input bg-surface px-3.5 text-base text-text placeholder:text-text-muted focus-visible:border-primary focus-visible:outline-3 focus-visible:outline-offset-1 focus-visible:outline-primary aria-invalid:border-danger'
const FOOT_LINK =
  'inline-flex min-h-11 items-center rounded-sm px-2 text-sm text-text-muted no-underline hover:text-text hover:underline'
</script>

<template>
  <div class="min-h-screen bg-bg text-text" data-view="login">
    <SkipLink />
    <main
      id="main"
      tabindex="-1"
      class="grid min-h-screen outline-none lg:grid-cols-[minmax(0,1fr)_600px]"
    >
      <div
        data-role="auth-art"
        class="relative flex flex-col gap-4 overflow-hidden bg-night px-4 pt-8 pb-8 text-night-text sm:px-8 lg:gap-7 lg:pt-14 lg:pr-0 lg:pb-12 lg:pl-16"
      >
        <RouterLink
          to="/"
          class="flex min-h-11 items-center gap-2.5 self-start rounded-sm text-night-text no-underline focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-yel"
        >
          <QLogo :size="30" decorative color-class="text-yel" />
          <span class="text-xl leading-none font-black tracking-[-0.02em]">왜이코드</span>
          <span class="font-num text-xs font-medium text-night-muted">WayCode</span>
        </RouterLink>
        <p
          class="relative z-10 -my-2 bg-night py-2 w-fit max-w-[12em] text-xl leading-tight font-black tracking-[-0.03em] break-keep lg:text-2xl"
        >
          AI가 쓴 내 코드,<br /><span class="text-yel">왜 이렇게 짰는지</span><br />말할 수 있게.
        </p>
        <p
          class="relative z-10 -my-2 bg-night py-2 hidden max-w-[32em] text-base break-keep text-night-muted lg:block"
        >
          어제 멈춘 곳에서 이어 가요. 로그인하면 대시보드에 오늘 할 복습과 이어 볼 분석이 먼저
          보여요.
        </p>
        <!-- 장식 그림: 읽을 글은 위 두 문단이 말한다 -->
        <div
          data-role="login-art"
          class="relative mt-auto hidden aspect-[780/470] w-full max-w-[780px] lg:block"
          aria-hidden="true"
        >
          <QPath
            :d="ART_PATH"
            view-box="0 0 780 470"
            :draw-ms="DRAW_MS"
            :stroke-width="10"
            color-class="text-night-line"
            class="absolute inset-0 size-full"
          />
          <svg viewBox="0 0 780 470" class="absolute inset-0 size-full overflow-visible">
            <g
              v-for="node in ART_NODES"
              :key="node.label"
              data-role="art-node"
              :class="[
                reduced || entered ? 'opacity-100' : 'opacity-0',
                reduced ? '' : 'transition-opacity',
              ]"
              :style="nodeStyle(node)"
            >
              <circle
                :cx="node.x"
                cy="315"
                r="12"
                class="fill-surface stroke-evidence"
                stroke-width="4"
              />
              <text
                :x="node.x"
                y="365"
                text-anchor="middle"
                class="fill-night-text text-base font-semibold"
              >
                {{ node.label }}
              </text>
            </g>
            <circle
              v-if="!reduced && entered"
              data-role="art-flow"
              r="9"
              class="fill-path-glow"
              :style="flowStyle"
            />
          </svg>
        </div>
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
        class="flex flex-col gap-5 bg-surface px-4 pt-8 pb-10 sm:px-8 lg:px-[72px] lg:pt-[72px] lg:pb-14"
      >
        <h1 class="m-0 text-2xl">로그인</h1>
        <div
          v-if="formError"
          class="flex gap-3 rounded-sm border border-l-4 border-border border-l-danger bg-surface px-4 py-3.5 text-sm"
        >
          <CircleAlert class="mt-0.5 size-5 shrink-0 text-danger" aria-hidden="true" />
          <p class="m-0 font-semibold" role="alert">{{ formError }}</p>
        </div>
        <div
          v-else-if="route.query.joined"
          class="flex gap-3 rounded-sm border border-l-4 border-border border-l-success bg-surface px-4 py-3.5 text-sm"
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
            class="min-h-12 w-full"
            :loading="submitting"
            loading-label="로그인 중…"
          >
            로그인
          </BaseButton>
        </form>
        <p class="m-0 text-center text-sm text-text-muted">
          계정이 없나요?
          <RouterLink :to="{ name: 'signup', query: route.query }">회원가입</RouterLink>
        </p>
        <nav
          aria-label="안내"
          data-role="auth-footer"
          class="mt-auto flex flex-wrap justify-center gap-1"
        >
          <RouterLink to="/terms" :class="FOOT_LINK">이용 안내</RouterLink>
          <RouterLink to="/licenses" :class="FOOT_LINK">참고 문서와 라이선스</RouterLink>
          <RouterLink to="/help" :class="FOOT_LINK">도움말</RouterLink>
        </nav>
      </div>
    </main>
  </div>
</template>
