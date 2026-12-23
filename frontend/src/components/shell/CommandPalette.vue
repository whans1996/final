<script setup>
// 명령창 (WP-12b AC9~AC11, B2). Mod+K(맥 ⌘K, 그 밖 Ctrl K)·헤더 버튼으로 열고, 화면 이동과 목록 검색을 한곳에서 한다.
// App.vue가 셸 밖에 한 번 마운트한다(랜딩·비회원·회원 모두). 포커스 가두기·Esc·덮개 클릭·포커스 되돌리기는 Reka Dialog가 맡는다.
// 목록은 combobox + listbox: 포커스는 입력에 둔 채 aria-activedescendant로 활성 항목을 옮긴다 (선택 = 연한 바탕 + 굵게, UX-17).
// 입력은 v-model 대신 input 이벤트로 받는다: v-model은 한글을 조합하는 동안 값을 올리지 않아 마지막 글자가 빠진다 (UX-17 AC37).
// 열린 동안 포커스는 대화상자 안이라 useHotkeys가 키를 받지 않으므로(대화상자 우선), 다시 Mod+K로 닫는 것은 입력의 keydown이 한다.
import { computed, nextTick, ref, useTemplateRef, watch } from 'vue'
import {
  DialogContent,
  DialogDescription,
  DialogOverlay,
  DialogPortal,
  DialogRoot,
  DialogTitle,
} from 'reka-ui'
import { useRoute, useRouter } from 'vue-router'
import { isMac, useHotkeys } from '@/composables/useHotkeys'
import { openHotkeyHelp, openPalette, paletteOpen } from '@/composables/useShellDialogs'
import { useAuthStore } from '@/stores/auth'
import { commandSections, flatItems } from '@/utils/commandItems'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const input = useTemplateRef('input')

const query = ref('')
const active = ref(0)

const sections = computed(() =>
  commandSections(
    router.options.routes,
    { isLoggedIn: auth.isLoggedIn, isAdmin: auth.isAdmin, user: auth.user },
    query.value,
  ),
)
const items = computed(() => flatItems(sections.value))
// 입력했는데 맞는 화면이 없으면 "찾는 화면이 없어요" (검색 묶음은 입력하면 늘 생기므로 화면 묶음으로 본다, AC10)
const noScreens = computed(
  () => query.value.trim() !== '' && !sections.value.some((s) => s.key === 'screens'),
)
const hasSearch = computed(() => sections.value.some((s) => s.key === 'search'))
const indexOf = computed(() => new Map(items.value.map((item, i) => [item.id, i])))
const optionId = (i) => `command-option-${i}`
const activeId = computed(() => (items.value.length ? optionId(active.value) : undefined))

watch(paletteOpen, (open) => {
  if (!open) return
  query.value = ''
  active.value = 0
})
watch(query, () => {
  active.value = 0
})

// 열려 있지 않을 때의 Mod+K (입력창 포커스 중에도 받는다. useHotkeys는 조합 키를 입력 중에도 넘긴다)
useHotkeys({ 'Mod+k': () => (paletteOpen.value ? (paletteOpen.value = false) : openPalette()) })

function focusInput(event) {
  event.preventDefault()
  input.value?.focus()
}

async function scrollActiveIntoView() {
  await nextTick()
  document.getElementById(activeId.value ?? '')?.scrollIntoView?.({ block: 'nearest' })
}

function move(to) {
  if (!items.value.length) return
  active.value = Math.min(Math.max(to, 0), items.value.length - 1)
  scrollActiveIntoView()
}

function isModK(event) {
  const mod = isMac() ? event.metaKey : event.ctrlKey
  return mod && (event.key.toLowerCase() === 'k' || event.code === 'KeyK')
}

function onKeydown(event) {
  // 조합을 끝내는 Enter는 고르기가 아니다. Safari는 isComposing 없이 keyCode 229만 준다 (AC37)
  if (event.isComposing || event.keyCode === 229) return
  if (isModK(event)) paletteOpen.value = false
  else if (event.key === 'ArrowDown') move(active.value + 1)
  else if (event.key === 'ArrowUp') move(active.value - 1)
  else if (event.key === 'Home') move(0)
  else if (event.key === 'End') move(items.value.length - 1)
  else if (event.key === 'Enter') run(items.value[active.value])
  else return
  event.preventDefault()
}

function run(item) {
  if (!item) return
  if (item.kind === 'action') {
    openHotkeyHelp()
    return
  }
  paletteOpen.value = false
  // 화면 항목이 지금 화면이면 닫기만 한다 (AC11)
  if (item.kind === 'screen' && isCurrentScreen(router.resolve(item.to))) return
  router.push(item.to)
}

// UX-8 AC41: 같은 경로라도 메뉴 탭(?tab=wrong "오답 노트")이 다르면 다른 화면이다 ("오늘 복습" ↔ "오답 노트")
function isCurrentScreen(target) {
  return target.path === route.path && (target.query.tab ?? '') === (route.query.tab ?? '')
}
</script>

<template>
  <DialogRoot v-model:open="paletteOpen">
    <DialogPortal>
      <DialogOverlay class="fixed inset-0 z-40 bg-black/40" />
      <DialogContent
        class="fixed top-[12vh] left-1/2 z-50 flex w-[calc(100%-2rem)] max-w-lg -translate-x-1/2 flex-col overflow-hidden rounded-md bg-surface text-text dark:bg-surface-raised"
        @open-auto-focus="focusInput"
      >
        <DialogTitle class="sr-only">명령창</DialogTitle>
        <DialogDescription class="sr-only">
          화면 이름이나 검색어를 입력하고 위아래 화살표로 고른 뒤 Enter를 누르세요
        </DialogDescription>
        <input
          ref="input"
          :value="query"
          type="text"
          role="combobox"
          aria-expanded="true"
          aria-autocomplete="list"
          aria-controls="command-listbox"
          :aria-activedescendant="activeId"
          aria-label="화면 이동·검색"
          placeholder="화면 이동·검색"
          autocomplete="off"
          class="h-16 w-full border-b-2 border-border bg-transparent px-6 text-base text-text outline-none placeholder:text-text-muted"
          @input="query = $event.target.value"
          @keydown="onKeydown"
        />
        <div
          id="command-listbox"
          role="listbox"
          aria-label="명령"
          class="max-h-[60vh] overflow-y-auto p-3"
        >
          <p v-if="!items.length || noScreens" class="m-0 px-4 py-3 text-text-muted">
            찾는 화면이 없어요{{ hasSearch ? '. 아래에서 검색해 보세요' : '' }}
          </p>
          <div
            v-for="section in sections"
            :key="section.key"
            role="group"
            :aria-label="section.label"
          >
            <p aria-hidden="true" class="m-0 px-4 pt-2 pb-1 text-sm font-semibold text-text-muted">
              {{ section.label }}
            </p>
            <div
              v-for="item in section.items"
              :id="optionId(indexOf.get(item.id))"
              :key="item.id"
              role="option"
              :aria-selected="indexOf.get(item.id) === active ? 'true' : 'false'"
              class="flex min-h-11 cursor-pointer items-center rounded-sm px-4 py-2 text-base wrap-anywhere"
              :class="indexOf.get(item.id) === active && 'bg-primary-soft font-bold'"
              @mousemove="active = indexOf.get(item.id)"
              @click="run(item)"
            >
              {{ item.label }}
            </div>
          </div>
        </div>
      </DialogContent>
    </DialogPortal>
  </DialogRoot>
</template>
