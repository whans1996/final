<script setup>
// 로고 옆 이름 (12-23 사용자 "waycode, 왜이코드 두 가지가 다 들어가게"): 한글 이름 아래 영문 이름을 한 묶음으로 둔다.
// "왜 이 코드?"와 "코드의 길(way)"이라는 두 뜻이 함께 읽히게 Way를 굵게 쓴다. 헤더·첫 화면·로그인·바닥글이 같이 쓴다.
defineProps({
  /** 큰 자리(첫 화면·로그인)면 true */
  large: { type: Boolean, default: false },
  /** 한 줄로 이어 쓴다 (바닥글) */
  inline: { type: Boolean, default: false },
})
</script>

<template>
  <span
    class="inline-flex whitespace-nowrap"
    :class="inline ? 'items-baseline gap-1.5' : 'flex-col gap-1'"
    data-role="brand-name"
  >
    <span
      data-wordmark="ko"
      class="leading-none font-black tracking-[-0.03em] text-text"
      :class="inline ? '' : large ? 'text-xl' : 'text-lg'"
      >왜이코드</span
    >
    <span
      data-wordmark="en"
      class="font-num leading-none text-text-muted"
      :class="large || inline ? 'text-sm' : 'text-xs'"
      ><b class="font-black text-text">Way</b>Code</span
    >
  </span>
</template>
