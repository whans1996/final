<script setup>
// 640 미만 회원 하단 탭 5칸 (F-29b AC5, NU-1c AC-C3 물음길 Q-Rules 06). 엄지로 바로 누를 4곳(bottomTabs.js)
// + 더보기(드로어). 지금 탭은 연주황 바탕 + aria-current(UX-17), 칸마다 터치 목표 44px 이상.
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { Ellipsis } from 'lucide-vue-next'
import { navIcon } from '@/utils/navIcons'
import { activeNavPath } from '@/utils/navItems'
import { BOTTOM_TABS } from './bottomTabs'

defineProps({
  /** 더보기 드로어가 열려 있는지 (aria-expanded) */
  moreOpen: { type: Boolean, default: false },
})
const emit = defineEmits(['more'])
const route = useRoute()
// NU-3 AC8: 분석 요청·프로젝트·샘플(meta.navSection 'projects')에서는 "프로젝트" 탭이 지금 위치다
const activeTo = computed(() =>
  activeNavPath(route.path, BOTTOM_TABS, route.meta?.navSection, route.query),
)

const tab =
  'flex min-h-11 min-w-0 flex-col items-center justify-center gap-1 text-xs font-semibold tracking-[-0.04em] whitespace-nowrap text-text no-underline aria-[current=page]:bg-way-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary'
</script>

<template>
  <nav
    aria-label="하단 탭"
    class="fixed inset-x-0 bottom-0 z-30 grid h-[calc(68px+env(safe-area-inset-bottom))] grid-cols-5 bg-surface pb-[env(safe-area-inset-bottom)] sm:hidden"
  >
    <RouterLink
      v-for="item in BOTTOM_TABS"
      :key="item.to"
      :to="item.to"
      :aria-current="item.to === activeTo ? 'page' : undefined"
      :class="tab"
    >
      <component :is="navIcon(item.icon)" class="size-6" aria-hidden="true" />
      {{ item.label }}
    </RouterLink>
    <button
      type="button"
      aria-haspopup="dialog"
      :aria-expanded="moreOpen ? 'true' : 'false'"
      :class="tab"
      @click="emit('more')"
    >
      <Ellipsis class="size-6" aria-hidden="true" />
      더보기
    </button>
  </nav>
</template>
