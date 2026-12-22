<script setup>
// 640 미만 메뉴 드로어 (F-29b AC5·AC6·AC14). Reka UI Dialog가 포커스 가두기·되돌리기·Esc·바깥 클릭을 맡는다.
// 메뉴(링크)를 고르면 닫는다. 그룹 메뉴 아래에 셸마다 다른 항목(계정 메뉴·로그인)을 기본 슬롯으로 받는다.
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { X } from 'lucide-vue-next'
import {
  DialogClose,
  DialogContent,
  DialogOverlay,
  DialogPortal,
  DialogRoot,
  DialogTitle,
} from 'reka-ui'
import { navIcon } from '@/utils/navIcons'
import { activeNavPath } from '@/utils/navItems'

const props = defineProps({
  /** navGroups() 모양 `[{ key, label, items: [{ label, to, icon }] }]` */
  groups: { type: Array, default: () => [] },
  title: { type: String, default: '메뉴' },
  /** 회원 셸의 "전체" 메뉴 (UX-16 AC19): 화면 전체를 덮는 남색 판에 묶음을 나란히 둔다. 비회원은 오른쪽 드로어 */
  full: { type: Boolean, default: false },
})
const open = defineModel('open', { type: Boolean, default: false })

// UX-8 AC41 (Codex 리뷰 PR #567): 지금 위치는 옆 메뉴(AppSidebar)와 같은 activeNavPath로 정한다.
// RouterLink 기본 판정은 쿼리를 보지 않아 /review와 /review?tab=wrong이 함께 aria-current가 됐다
const route = useRoute()
const activeTo = computed(() =>
  activeNavPath(
    route.path,
    props.groups.flatMap((g) => g.items),
    route.meta?.navSection,
    route.query,
  ),
)

// 안의 링크·버튼(data-drawer-close)을 누르면 닫는다
function closeOnPick(event) {
  if (event.target.closest('a, [data-drawer-close]')) open.value = false
}

const row = computed(() =>
  props.full
    ? 'flex min-h-11 w-full items-center gap-3 rounded-sm px-2 text-left text-lg whitespace-nowrap text-night-muted no-underline hover:text-night-text focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-yel'
    : 'flex h-11 w-full items-center gap-3 rounded-sm px-3 text-sm text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary',
)
</script>

<template>
  <DialogRoot v-model:open="open">
    <DialogPortal>
      <DialogOverlay class="fixed inset-0 z-40 bg-black/40" />
      <DialogContent
        :aria-describedby="undefined"
        :data-full="full ? 'true' : undefined"
        :class="
          full
            ? 'fixed inset-0 z-50 flex flex-col gap-6 overflow-y-auto bg-night p-5 pb-[calc(24px+env(safe-area-inset-bottom))] text-night-text sm:p-10'
            : 'fixed inset-y-0 right-0 z-50 flex w-72 max-w-[85vw] flex-col gap-2 overflow-y-auto border-l border-border bg-surface p-3 pb-[calc(12px+env(safe-area-inset-bottom))] text-text shadow-2 dark:bg-surface-raised'
        "
        @click="closeOnPick"
      >
        <div
          :class="[
            'flex items-center justify-between px-1',
            full ? 'mx-auto w-full max-w-[1240px]' : '',
          ]"
        >
          <DialogTitle :class="full ? 'text-xl font-black' : 'text-base font-bold'">{{
            title
          }}</DialogTitle>
          <DialogClose
            aria-label="메뉴 닫기"
            class="flex size-11 sm:size-9 items-center justify-center rounded-full focus-visible:outline-2"
            :class="
              full
                ? 'bg-night-2 text-night-text focus-visible:outline-yel'
                : 'text-text-muted hover:bg-primary-soft focus-visible:outline-primary'
            "
          >
            <X class="size-5" aria-hidden="true" />
          </DialogClose>
        </div>
        <div v-if="$slots.top" class="mx-auto w-full max-w-[1240px] text-text">
          <slot name="top" :close="() => (open = false)" />
        </div>
        <div
          :class="
            full
              ? 'mx-auto grid w-full max-w-[1240px] grid-cols-[repeat(auto-fit,minmax(180px,1fr))] items-start gap-x-6 gap-y-7'
              : 'contents'
          "
        >
          <nav aria-label="전체 메뉴" :class="full ? 'contents' : 'flex flex-col gap-3'">
            <section v-for="group in groups" :key="group.key" class="flex flex-col gap-1">
              <h3
                v-if="group.label"
                :class="
                  full
                    ? 'm-0 px-2 text-xl font-black'
                    : 'px-3 text-xs font-semibold text-text-muted'
                "
              >
                {{ group.label }}
              </h3>
              <ul class="flex list-none flex-col ps-0">
                <li v-for="item in group.items" :key="item.to">
                  <RouterLink
                    :to="item.to"
                    :aria-current="item.to === activeTo ? 'page' : undefined"
                    :class="[
                      row,
                      item.to === activeTo
                        ? full
                          ? 'font-bold text-night-text underline underline-offset-8'
                          : 'bg-primary-soft font-bold'
                        : '',
                    ]"
                  >
                    <component
                      v-if="!full"
                      :is="navIcon(item.icon)"
                      class="size-5"
                      aria-hidden="true"
                    />
                    {{ item.label }}
                  </RouterLink>
                </li>
              </ul>
            </section>
          </nav>
          <div
            v-if="$slots.default"
            :class="
              full ? 'flex flex-col gap-1' : 'mt-2 flex flex-col gap-1 border-t border-border pt-3'
            "
          >
            <h3 v-if="full" class="m-0 px-2 text-xl font-black">나</h3>
            <slot :row-class="row" />
          </div>
        </div>
      </DialogContent>
    </DialogPortal>
  </DialogRoot>
</template>
