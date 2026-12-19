<script setup>
// UX-5 화면 맨 위 "뒤로" 링크 하나의 모양. 화면마다 파란 밑줄 "← 내 프로젝트", 흐린 "‹ 챌린지", 검정 버튼
// "← 개념 카드 목록"처럼 제각각이던 것을 흐린 글자 + 왼쪽 꺾쇠 아이콘(44px 누름 높이)으로 맞춘다.
// `to`가 있으면 RouterLink, 없으면 버튼이고 누르면 `click`을 낸다 (이전 화면으로 돌아가기 등).
// 넘긴 class·data-*는 겉 요소에 붙는다. 글은 기본 슬롯이다 ("←"·"‹" 같은 기호는 넣지 않는다).
import { RouterLink } from 'vue-router'
import { ChevronLeft } from 'lucide-vue-next'

defineProps({
  /** 갈 곳 (RouterLink `to`). 없으면 버튼으로 그리고 `click`을 낸다 */
  to: { type: [String, Object], default: null },
})
defineEmits(['click'])

const CLASS =
  'inline-flex min-h-11 cursor-pointer items-center gap-1 self-start border-0 bg-transparent p-0 text-sm font-semibold text-text-muted no-underline hover:text-text focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary'
</script>

<template>
  <RouterLink v-if="to" :to="to" :class="CLASS" data-role="back-link">
    <ChevronLeft class="size-[18px] shrink-0" aria-hidden="true" /><slot />
  </RouterLink>
  <button v-else type="button" :class="CLASS" data-role="back-link" @click="$emit('click', $event)">
    <ChevronLeft class="size-[18px] shrink-0" aria-hidden="true" /><slot />
  </button>
</template>
