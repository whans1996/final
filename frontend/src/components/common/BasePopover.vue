<script setup>
// 팝오버 (WP-12a AC9·AC10). #trigger 슬롯(버튼 하나)과 기본 슬롯(내용).
// - 640px 이상: Reka Popover. 트리거 근처에 상자(shadow-2: NU-1a부터 라이트는 그림자 한 단계, 다크는 border-input 1px 선). Esc로 닫히면 포커스가 트리거로 돌아가고,
//   바깥 클릭으로 닫히면 누른 곳으로 간다 (Reka 비모달 기본, spec 9절)
// - 640px 미만: Reka Dialog 아래 시트. 포커스 가둠·Esc·덮개 클릭으로 닫히고, 시트 안 버튼·링크는 44px 이상(min-h-11)
// title은 시트 제목(팝오버에서는 내용의 aria-label). v-model:open으로 열림을 바깥에서 다룰 수 있다
import { onScopeDispose, ref } from 'vue'
import {
  DialogClose,
  DialogContent,
  DialogOverlay,
  DialogPortal,
  DialogRoot,
  DialogTitle,
  DialogTrigger,
  PopoverContent,
  PopoverPortal,
  PopoverRoot,
  PopoverTrigger,
} from 'reka-ui'

defineProps({
  title: { type: String, required: true },
  align: { type: String, default: 'start' }, // 팝오버 정렬 (start·center·end)
})

const open = defineModel('open', { type: Boolean, default: false })

// sm(40rem = 640px) 기준. matchMedia가 없는 환경은 넓은 화면으로 본다
const media = typeof window !== 'undefined' ? window.matchMedia?.('(width >= 40rem)') : null
const wide = ref(media ? media.matches : true)
const onChange = (event) => (wide.value = event.matches)
media?.addEventListener?.('change', onChange)
onScopeDispose(() => media?.removeEventListener?.('change', onChange))
</script>

<template>
  <PopoverRoot v-if="wide" v-model:open="open">
    <PopoverTrigger as-child>
      <slot name="trigger" />
    </PopoverTrigger>
    <PopoverPortal>
      <PopoverContent
        data-popover-panel
        data-mode="popover"
        :aria-label="title"
        :align="align"
        :side-offset="4"
        class="z-50 max-w-sm rounded-sm bg-surface p-3 text-sm text-text shadow-2 dark:bg-surface-raised"
      >
        <slot />
      </PopoverContent>
    </PopoverPortal>
  </PopoverRoot>
  <DialogRoot v-else v-model:open="open">
    <DialogTrigger as-child>
      <slot name="trigger" />
    </DialogTrigger>
    <DialogPortal>
      <DialogOverlay class="fixed inset-0 z-40 bg-black/40" />
      <DialogContent
        data-popover-panel
        data-mode="sheet"
        :aria-describedby="undefined"
        class="fixed inset-x-0 bottom-0 z-50 flex max-h-[80vh] flex-col gap-3 overflow-y-auto bg-surface p-4 text-text shadow-2 dark:bg-surface-raised [&_a]:inline-flex [&_a]:min-h-11 [&_a]:items-center [&_button]:min-h-11"
      >
        <div class="flex items-center justify-between gap-3">
          <DialogTitle class="m-0 text-base font-bold">{{ title }}</DialogTitle>
          <DialogClose
            class="min-h-11 min-w-11 px-2 text-sm font-semibold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-text"
          >
            닫기
          </DialogClose>
        </div>
        <slot />
      </DialogContent>
    </DialogPortal>
  </DialogRoot>
</template>
