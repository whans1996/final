<script setup>
// 단원·퀴즈 화면의 아래 줄 (UX-17 → UX-18 시안 read·check): 화면 폭을 다 쓰는 줄 하나에 왼쪽은 조용한 이동, 오른쪽은 지금 할 일 버튼 하나.
// 내용이 길어도 화면 아래에 붙어 있다. 채점한 뒤에는 이 자리에 QuizFeedback이 대신 온다.
// 분석 방 안이면(RoomLayout이 unitRail·askInRoom을 준다) 방 네 개와 "AI에게 묻기"도 이 줄에 둔다: 단원 화면에는 위쪽 메뉴가 없다.
import { inject } from 'vue'
import { MessageCircleQuestion } from 'lucide-vue-next'
import JourneyRail from '@/components/analysis/room/JourneyRail.vue'

defineProps({
  /** "AI에게 묻기"를 이 줄에 둔다 (머리 줄에 이미 있는 화면은 끈다) */
  ask: { type: Boolean, default: true },
  /** 오른쪽 버튼이 둘 이상이면 한 줄에 들어가게 넓게 */
  wide: { type: Boolean, default: false },
})
const askInRoom = inject('askInRoom', null)
const unitRail = inject('unitRail', null)
</script>

<template>
  <div
    class="sticky bottom-[var(--bar-bottom,calc(4rem+env(safe-area-inset-bottom)))] z-20 mt-auto before:absolute before:inset-y-0 before:left-1/2 before:-z-1 before:w-screen before:-translate-x-1/2 before:border-t-2 before:border-border before:bg-bg sm:bottom-0"
    data-role="flow-bar"
  >
    <div
      class="mx-auto flex w-full flex-wrap items-center gap-x-2 gap-y-1 py-3 sm:py-4"
      :class="wide ? 'max-w-[64rem]' : 'max-w-[45rem]'"
    >
      <JourneyRail
        v-if="unitRail?.active"
        :analysis-id="unitRail.analysisId"
        :room="unitRail.room"
        compact
        class="-ms-2 max-sm:hidden"
      />
      <slot name="back" />
      <button
        v-if="ask && askInRoom"
        type="button"
        class="inline-flex min-h-11 cursor-pointer items-center gap-1.5 rounded-sm border-0 bg-transparent px-2 text-xs font-bold text-primary hover:bg-primary-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary max-sm:min-w-11 max-sm:justify-center"
        data-action="open-drawer"
        @click="askInRoom.open($event)"
      >
        <MessageCircleQuestion class="size-5" aria-hidden="true" />
        <span class="max-sm:sr-only">{{ askInRoom.label }}</span>
      </button>
      <div class="ms-auto flex min-w-0 flex-wrap items-center justify-end gap-2.5">
        <slot />
      </div>
    </div>
  </div>
</template>
