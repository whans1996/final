<script setup>
// UX-17 AC34 헤더의 도움말 단추: 처음부터 끝까지 한 번 따라가 보는 도움말을 연다 (회원·비회원 셸 공통).
import { CircleHelp } from 'lucide-vue-next'
import { useGuideTour } from '@/components/onboarding/useGuideTour'

const { start, preparing } = useGuideTour()
</script>

<template>
  <button
    type="button"
    data-action="open-guide"
    aria-label="도움말: 사용법 따라가기"
    title="도움말: 사용법 따라가기"
    :disabled="preparing"
    class="flex size-11 shrink-0 items-center justify-center gap-1.5 rounded-full bg-field text-base font-semibold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary lg:w-auto lg:px-4"
    @click="start"
  >
    <CircleHelp class="size-5" :stroke-width="2.4" aria-hidden="true" /><span class="max-lg:hidden"
      >도움말</span
    >
  </button>
</template>
