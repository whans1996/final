<script setup>
// 회원 옆 메뉴 (F-29b AC2·AC3·AC4, NU-1c AC-C2 물음길 Q-Rules 06). 폭은 CSS가 정한다: <640 숨김(하단 탭),
// 640~1024 아이콘만 64px, ≥1024 224px(접으면 64px 레일). 접힘 상태만 JS가 들고 localStorage에 저장한다.
// 저장값이 없으면 분석 상세(코드를 넓게 보는 화면)만 접힌 채로 연다 (spec 1.1절 1).
// 지금 위치는 왼쪽 evidence 막대(inset 3px) + 굵은 글자 + aria-current.
import { roomOfRouteName } from '@/utils/codeLink'
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { PanelLeftClose, PanelLeftOpen } from 'lucide-vue-next'
import { navIcon } from '@/utils/navIcons'
import { activeNavPath } from '@/utils/navItems'
import { useSidebarState } from './sidebarState'

const props = defineProps({
  /** navGroups() 결과 `[{ key, label, items: [{ label, to, icon }] }]` */
  groups: { type: Array, required: true },
})

const route = useRoute()
const { collapsed, setCollapsed } = useSidebarState(() => roomOfRouteName(route.name) != null)

// NU-3 AC8: 옆 메뉴에서 빠진 화면은 meta.navSection의 대표 항목(내 프로젝트·면접 질문·오늘 복습)을 지금 위치로 강조한다.
// UX-8 AC41: 쿼리 항목(오답 노트·포트폴리오·자소서)은 주소의 tab이 같을 때만 지금 위치다
const activeTo = computed(() =>
  activeNavPath(
    route.path,
    props.groups.flatMap((g) => g.items),
    route.meta?.navSection,
    route.query,
  ),
)

// 이름: 접히면 항상 sr-only, 아니면 640~1024에서만 sr-only
const labelClass = computed(() => (collapsed.value ? 'sr-only' : 'sr-only lg:not-sr-only'))
// 이름 툴팁: 아이콘만 보일 때(640~1024, 또는 접혔을 때) hover·focus에서 보인다
const tooltipClass = computed(() =>
  collapsed.value
    ? 'group-hover:block group-focus-visible:block'
    : 'group-hover:block group-focus-visible:block lg:group-hover:hidden lg:group-focus-visible:hidden',
)
</script>

<template>
  <aside
    id="app-sidebar"
    :data-collapsed="collapsed ? 'true' : 'false'"
    :class="[
      'sticky top-14 z-20 hidden h-[calc(100dvh-3.5rem)] w-16 shrink-0 flex-col border-r border-border bg-bg sm:flex',
      collapsed ? '' : 'lg:w-56',
    ]"
  >
    <!-- (UX-8 AC41에서 메뉴는 네 묶음 13개다. 관리자·낮은 화면을 위해 스크롤 규칙은 그대로 둔다)
         메뉴 16개가 노트북 높이(1280×800·1366×768)를 넘으므로 펼친 1024 이상에서는 목록만 스크롤하고 접기 버튼은
         아래에 고정한다 (NU-1c ui-verifier: 1280×800에서 접기 버튼이 화면 밖이었다). 아이콘만 보일 때는 이름 툴팁이
         옆으로 나와야 해서(overflow면 잘림) 스크롤을 두지 않는다. 이름 줄이 sr-only라 높이 800이면 36px × 16칸이
         들어가고, 그보다 낮은 화면만 임의 높이 기준으로 스크롤한다 (툴팁은 잘려도 title·aria-label로 이름이 남는다) -->
    <nav
      aria-label="주 메뉴"
      :class="[
        'flex min-h-0 flex-1 flex-col gap-2 py-3 pr-3.5 pl-2.5 [@media(max-height:799px)]:overflow-y-auto',
        collapsed ? '' : 'lg:overflow-y-auto',
      ]"
    >
      <!-- UC-9 U12: 아이콘만 보이는 640~1024에서도 묶음이 갈리게 1px 선, 이름은 title로 늘 단다 -->
      <section
        v-for="group in groups"
        :key="group.key"
        class="flex flex-col gap-0.5 border-t border-border pt-2 first:border-t-0 first:pt-0"
      >
        <h2
          v-if="group.label"
          :class="[
            labelClass,
            'px-2.5 pt-0.5 pb-1 font-cute text-xs tracking-[0.04em] text-text-muted',
          ]"
        >
          {{ group.label }}
        </h2>
        <ul class="flex list-none flex-col gap-0.5 ps-0">
          <li v-for="item in group.items" :key="item.to">
            <RouterLink
              :to="item.to"
              :aria-label="item.label"
              :title="item.label"
              :aria-current="item.to === activeTo ? 'page' : undefined"
              :class="[
                'group relative flex h-10 items-center gap-2.5 rounded-full border-[1.5px] border-transparent px-3 text-sm text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary aria-[current=page]:border-ink aria-[current=page]:shadow-sticker',
                item.to === activeTo ? 'bg-yel font-bold text-on-yel' : '',
                collapsed ? 'justify-center' : 'justify-center lg:justify-start',
              ]"
            >
              <component :is="navIcon(item.icon)" class="size-5 shrink-0" aria-hidden="true" />
              <span :class="labelClass">{{ item.label }}</span>
              <span
                data-tooltip
                aria-hidden="true"
                :class="[
                  'pointer-events-none absolute top-1/2 left-full z-50 ml-2 hidden -translate-y-1/2 rounded-sm bg-text px-2 py-1 text-xs whitespace-nowrap text-bg shadow-1',
                  tooltipClass,
                ]"
              >
                {{ item.label }}
              </span>
            </RouterLink>
          </li>
        </ul>
      </section>
    </nav>
    <div class="hidden shrink-0 border-t border-border p-2 lg:flex">
      <button
        type="button"
        aria-controls="app-sidebar"
        :aria-expanded="collapsed ? 'false' : 'true'"
        :aria-label="collapsed ? '메뉴 펼치기' : '메뉴 접기'"
        :title="collapsed ? '메뉴 펼치기' : '메뉴 접기'"
        :class="[
          'flex h-10 w-full items-center rounded-sm px-3 text-text-muted hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary',
          collapsed ? 'justify-center' : 'justify-start',
        ]"
        @click="setCollapsed(!collapsed)"
      >
        <PanelLeftOpen v-if="collapsed" class="size-5" aria-hidden="true" />
        <PanelLeftClose v-else class="size-5" aria-hidden="true" />
      </button>
    </div>
  </aside>
</template>
