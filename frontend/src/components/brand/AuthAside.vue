<script setup>
// 로그인·가입 왼쪽 (UX-17 시안 Login·Join): 이 서비스가 하는 일을 예 하나로 보인다. 코드 한 줄 → 파란 "왜?" → 답.
// 좁으면(1024 미만) 로고만 남기고 폼이 바로 보인다.
import { RouterLink } from 'vue-router'
import QLogo from '@/components/motion/QLogo.vue'

const LINES = [
  { no: 42, text: '// 회원을 찾지 못하면 401' },
  { no: 43, text: 'if (!passwordEncoder.matches(…))', on: true },
  { no: 44, text: '  throw … LOGIN_FAILED' },
]
</script>

<template>
  <div
    data-role="auth-aside"
    class="flex flex-col gap-6 px-5 pt-6 lg:justify-center lg:px-[clamp(28px,5vw,84px)] lg:py-10"
  >
    <RouterLink
      to="/"
      class="flex min-h-11 w-full items-center gap-3 self-start rounded-sm text-text no-underline focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-primary lg:ms-auto lg:max-w-[620px]"
    >
      <QLogo :size="34" decorative />
      <span class="text-lg leading-none font-black tracking-[-0.04em]">왜이코드</span>
    </RouterLink>
    <div
      class="ms-auto hidden w-full max-w-[620px] rounded-md bg-night py-5 font-mono text-sm leading-loose text-night-text lg:block"
      data-role="auth-code"
    >
      <p class="m-0 px-6 text-night-muted">AuthService.java</p>
      <p
        v-for="l in LINES"
        :key="l.no"
        class="m-0 flex px-6 whitespace-pre-wrap"
        :class="l.on ? 'bg-way/40' : 'text-night-muted'"
      >
        <span class="w-[2.6em] shrink-0 text-night-muted">{{ l.no }}</span>{{ l.text }}
      </p>
    </div>
    <p
      class="ms-auto hidden w-full max-w-[620px] text-[clamp(1.75rem,2.7vw,2.5rem)] leading-[1.3] font-black tracking-[-0.045em] text-primary lg:block"
    >
      왜 equals가 아니라<br />matches예요?
    </p>
    <p class="ms-auto hidden w-full max-w-[620px] text-lg break-keep lg:block">
      DB에는 해시만 있어서, 글자를 그대로 비교하면 늘 달라요.
    </p>
  </div>
</template>
