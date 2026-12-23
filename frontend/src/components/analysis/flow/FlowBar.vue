<script setup>
// UX-17 배우기 화면 아래 줄 (시안 S-Why): 왼쪽에 지도·이전, 오른쪽에 지금 할 일 버튼 하나. 내용이 길어도 화면 아래에 붙어 있다.
// 휴대폰에서는 하단 탭 위에 붙는다. "AI에게 묻기"는 떠 있는 버튼이 주황 버튼을 가리지 않게 이 줄에 둔다 (RoomLayout이 준다).
import { inject } from 'vue'
import { MessageCircleQuestion } from 'lucide-vue-next'

const askInRoom = inject('askInRoom', null)
</script>

<template>
  <div
    class="sticky bottom-[var(--bar-bottom,calc(4rem+env(safe-area-inset-bottom)))] z-20 mt-auto flex flex-wrap items-center gap-2 bg-bg py-3 sm:bottom-0 lg:gap-3"
    data-role="flow-bar"
  >
    <slot name="back" />
    <button
      v-if="askInRoom"
      type="button"
      class="inline-flex min-h-12 cursor-pointer items-center gap-2 rounded-full bg-surface px-3.5 font-semibold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary sm:px-5"
      data-action="open-drawer"
      @click="askInRoom.open($event)"
    >
      <MessageCircleQuestion class="size-5 text-primary" aria-hidden="true" />
      <span class="max-sm:sr-only">{{ askInRoom.label }}</span>
    </button>
    <div class="ms-auto flex min-w-0 flex-wrap items-center justify-end gap-2 lg:gap-3">
      <slot />
    </div>
  </div>
</template>
