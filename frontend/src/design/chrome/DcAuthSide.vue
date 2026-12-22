<script setup>
// 로그인·가입의 왼쪽 판 (시안 Login·Join). 좁은 화면에서는 design.css가 숨긴다
import { RouterLink } from 'vue-router'

const LINES = [
  [42, '회원을 찾지 못하면 401'],
  [43, 'if (!passwordEncoder.matches(…))'],
  [44, '  throw … LOGIN_FAILED'],
]
</script>

<template>
  <div
    class="q"
    style="
      display: flex;
      flex-direction: column;
      justify-content: center;
      gap: 22px;
      padding: 40px clamp(28px, 5vw, 84px);
      min-width: 0;
      overflow: hidden;
    "
  >
    <RouterLink
      to="/"
      style="
        display: flex;
        align-items: center;
        gap: 12px;
        text-decoration: none;
        font-weight: 900;
        font-size: 26px;
        letter-spacing: -0.04em;
      "
    >
      <svg
        aria-hidden="true"
        width="40"
        height="40"
        viewBox="0 0 600 900"
        fill="none"
        stroke-width="90"
        stroke-linecap="round"
      >
        <path
          d="M100 330C100 190 200 110 330 110C450 110 540 200 540 320C540 440 420 480 370 516C330 542 320 560 320 600"
          stroke="#1F46F0"
        />
        <path d="M320 740Q320 810 390 810H560" stroke="#FF5C1A" />
      </svg>
      왜이코드
    </RouterLink>
    <div
      style="
        background: #10262e;
        color: #e9f0f1;
        border-radius: 26px;
        padding: 20px 0;
        font-family: 'JetBrains Mono', 'Noto Sans KR Variable', monospace;
        font-size: 15px;
        line-height: 2;
        overflow: hidden;
      "
    >
      <p style="padding: 0 24px; color: #a9bcc3; font-size: 14px">AuthService.java</p>
      <p
        v-for="[no, code] in LINES"
        :key="no"
        :style="`padding:0 24px;white-space:pre;${no === 43 ? 'background:rgba(255,92,26,.4)' : 'opacity:.75'}`"
      >
        <span style="display: inline-block; width: 2.6em; color: #a9bcc3">{{ no }}</span>{{ code }}
      </p>
    </div>
    <p
      style="
        color: #1f46f0;
        font-size: clamp(28px, 2.7vw, 40px);
        font-weight: 900;
        letter-spacing: -0.045em;
        line-height: 1.3;
      "
    >
      왜 equals가 아니라<br />matches예요?
    </p>
    <p style="font-size: 19px">DB에는 해시만 있어서, 글자를 그대로 비교하면 늘 달라요.</p>
  </div>
</template>
