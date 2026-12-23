<script setup>
// 한 칸씩 묻는 화면의 틀 (UX-18 시안 signup·welcome): 위에는 닫기와 진행 길만, 아래에는 늘 보이는 버튼 줄. 메뉴가 없다.
// 셸 없는(bare) 화면이 쓰므로 "본문으로 건너뛰기"와 <main id="main">을 여기서 단다. `close` 슬롯이 없으면 처음 화면으로 가는 X다.
import { RouterLink } from 'vue-router'
import { X } from 'lucide-vue-next'
import WayBar from '@/components/way/WayBar.vue'
import SkipLink from '@/layouts/SkipLink.vue'

defineProps({
  value: { type: Number, required: true },
  max: { type: Number, required: true },
  label: { type: String, required: true },
  valueText: { type: String, default: null },
  /** 본문 폭 45rem (아니면 32rem) */
  wide: { type: Boolean, default: false },
})
</script>

<template>
  <div class="flex min-h-dvh flex-col bg-bg text-text">
    <SkipLink />
    <header
      class="mx-auto flex w-full max-w-[60rem] items-center gap-3 px-3 pt-6 sm:gap-5 sm:px-6 lg:pt-8"
    >
      <slot name="close">
        <RouterLink
          to="/"
          aria-label="닫고 처음 화면으로"
          class="grid size-11 shrink-0 place-items-center rounded-sm text-text hover:bg-surface-2 focus-visible:outline-2 focus-visible:outline-primary"
        >
          <X class="size-6.5" aria-hidden="true" />
        </RouterLink>
      </slot>
      <WayBar :value="value" :max="max" :label="label" :value-text="valueText" />
      <slot name="aside" />
    </header>
    <main
      id="main"
      tabindex="-1"
      class="mx-auto flex w-full flex-1 flex-col px-5 pt-6 pb-8 outline-none sm:justify-center sm:px-6"
      :class="wide ? 'max-w-[45rem]' : 'max-w-[32rem]'"
    >
      <slot />
    </main>
    <footer
      v-if="$slots.footer"
      class="sticky bottom-0 z-10 border-t-2 border-border bg-bg pb-[env(safe-area-inset-bottom)]"
    >
      <div
        class="mx-auto flex min-h-22 w-full items-center justify-between gap-3 px-5 py-3 sm:px-6"
        :class="wide ? 'max-w-[45rem]' : 'max-w-[32rem]'"
      >
        <slot name="footer" />
      </div>
    </footer>
  </div>
</template>
