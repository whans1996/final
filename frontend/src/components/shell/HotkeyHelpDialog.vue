<script setup>
// 단축키 도움말 (WP-12b AC12). 입력창 밖에서 ?·명령창 "단축키 보기"·도움말 화면 링크로 연다. App.vue가 셸 밖에 한 번 마운트한다.
// 표: 늘 있는 키(Mod+K·?·Esc) + registeredHotkeys()가 주는 지금 화면의 키(label 있는 등록, 화면을 떠나면 빠짐)
import {
  DialogClose,
  DialogContent,
  DialogOverlay,
  DialogPortal,
  DialogRoot,
  DialogTitle,
} from 'reka-ui'
import { computed } from 'vue'
import BaseKbd from '@/components/common/BaseKbd.vue'
import { registeredHotkeys, useHotkeys } from '@/composables/useHotkeys'
import { hotkeyHelpOpen, openHotkeyHelp } from '@/composables/useShellDialogs'

const ALWAYS = [
  { label: '명령창 열기·닫기', combos: [['Mod', 'K']] },
  { label: '단축키 도움말', combos: [['?']] },
  { label: '대화상자·메뉴 닫기', combos: [['Esc']] },
]

/** 'Mod+k' → ['Mod', 'K'], '[' → ['['] */
const caps = (combo) =>
  (combo.endsWith('++') ? [...combo.slice(0, -2).split('+'), '+'] : combo.split('+'))
    .filter(Boolean)
    .map((part) => (part.length === 1 ? part.toUpperCase() : part))

const rows = computed(() => [
  ...ALWAYS,
  ...registeredHotkeys().map((h) => ({ label: h.label, combos: h.keys.map(caps) })),
])

useHotkeys({ '?': openHotkeyHelp })
</script>

<template>
  <DialogRoot v-model:open="hotkeyHelpOpen">
    <DialogPortal>
      <DialogOverlay class="fixed inset-0 z-40 bg-black/40" />
      <DialogContent
        class="fixed top-1/2 left-1/2 z-50 flex max-h-[80vh] w-[calc(100%-2rem)] max-w-md -translate-x-1/2 -translate-y-1/2 flex-col gap-4 overflow-y-auto rounded-sm border border-text bg-surface p-6 text-text dark:bg-surface-raised"
        :aria-describedby="undefined"
      >
        <div class="flex items-center justify-between gap-3">
          <DialogTitle class="m-0 text-lg font-bold">단축키</DialogTitle>
          <DialogClose
            class="h-8 rounded-sm px-2 text-sm text-text-muted hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-text"
          >
            닫기
          </DialogClose>
        </div>
        <table class="w-full border-collapse text-sm">
          <thead class="sr-only">
            <tr>
              <th scope="col">키</th>
              <th scope="col">하는 일</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(row, i) in rows" :key="`${i}-${row.label}`" class="border-b border-border">
              <td class="py-2 pr-4 whitespace-nowrap">
                <span class="inline-flex flex-wrap gap-1">
                  <BaseKbd v-for="(combo, i) in row.combos" :key="i" :keys="combo" />
                </span>
              </td>
              <td class="py-2">{{ row.label }}</td>
            </tr>
          </tbody>
        </table>
      </DialogContent>
    </DialogPortal>
  </DialogRoot>
</template>
