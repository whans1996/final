<script setup>
// AX-1 AC40·AC43 분석 머리 한 줄 (UX-17 시안 Overview·Main): 왼쪽 이름(title 슬롯) · 방 링크 자리(#room-links, 흐름 단원 안에서만 채워진다)
// · 오른쪽 상태 배지 · 수준 ▾ · 도구(tools 슬롯: 관리·공유). 상태·수준은 분석이 끝난 뒤(bar)에만 보인다.
// ▾를 누르면 아래에 기본 슬롯(수준 3칸·남은 횟수 안내·"어떻게 골랐나요?" 등)을 펼친다.
// 상태 배지는 AnalysisStatusBadge 그대로라 [data-status=badge]를 유지한다.
import { ChevronDown } from 'lucide-vue-next'
import AnalysisStatusBadge from '@/components/analysis/AnalysisStatusBadge.vue'

defineProps({
  status: { type: String, default: null },
  progress: { type: Number, default: null },
  /** 지금 수준 이름 (예: 주니어). 없으면 ▾만 */
  levelLabel: { type: String, default: '' },
  /** 상태·수준을 보인다 (분석 완료) */
  bar: { type: Boolean, default: true },
})

const open = defineModel('open', { type: Boolean, default: false })
</script>

<template>
  <div class="flex min-w-0 flex-col gap-3" data-section="result-bar">
    <div class="flex min-w-0 flex-wrap items-center gap-x-3 gap-y-1">
      <slot name="title" />
      <div id="room-links" class="contents" />
      <div class="ms-auto flex shrink-0 items-center gap-2">
        <template v-if="bar && status">
          <!-- UX-2: 배지 글자가 이미 "분석 완료"라 같은 글자를 옆에 한 번 더 쓰지 않는다.
               시연 E2E가 기다리는 [data-message=done]은 배지를 감싸 그대로 둔다 -->
          <div data-message="done" role="status">
            <AnalysisStatusBadge :status="status" :progress="progress" />
          </div>
          <button
            type="button"
            class="inline-flex min-h-11 cursor-pointer items-center gap-1.5 rounded-full bg-field px-4.5 text-sm font-bold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            :aria-expanded="open ? 'true' : 'false'"
            aria-controls="result-details"
            data-action="toggle-result-details"
            @click="open = !open"
          >
            {{ levelLabel || '설명 수준' }}
            <ChevronDown
              class="size-4 transition-transform duration-200"
              :class="{ 'rotate-180': open }"
              aria-hidden="true"
            />
            <span class="sr-only">{{
              open ? '수준·고른 기준 접기' : '수준·고른 기준 펼치기'
            }}</span>
          </button>
        </template>
        <slot name="tools" />
      </div>
    </div>
    <div
      v-if="bar"
      v-show="open"
      id="result-details"
      class="flex flex-col gap-3 rounded-md bg-surface p-5"
      :class="{ 'motion-drop': open }"
      data-section="result-details"
    >
      <slot />
    </div>
  </div>
</template>
