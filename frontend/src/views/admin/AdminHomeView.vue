<script setup>
// 관리자 홈 (F-00b AC9, NU-1h AC-H3 시안 Q-Settings-Admin "관리자"). 관리 화면마다 카드 하나(3열).
// 카드 목록은 관리 메뉴와 같은 meta.adminNav(adminNavItems)라 새 관리 화면이 붙으면 카드도 따라 생긴다.
// 연출은 하나: 카드에 포인터를 올리거나 키보드로 포커스하면 카드 아래에 파란 길이 왼→오로 그려지고 끝에 점이 붙는다.
// 동작 줄이기면 그리는 시간 없이 바로 끝 상태다. 설명 글은 시안 보드 문구이고, 모르는 화면은 이름만 보인다.
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { BookOpen, ChartColumn, Flag, MessageCircle, Ticket, Trophy } from 'lucide-vue-next'
import { adminNavItems } from '@/utils/navItems'
import { useReducedMotion } from '@/composables/useReducedMotion'

const CARDS = {
  'admin-concepts': {
    icon: BookOpen,
    description: 'AI 초안을 검수하고, 카드를 공개·숨김으로 바꿔요. NCS 능력단위도 여기서 맞춰요.',
  },
  'admin-challenges': {
    icon: Trophy,
    description: '복습·퀴즈·분석 횟수로 기간 챌린지를 열고 고쳐요.',
  },
  'admin-explanation-reports': {
    icon: ChartColumn,
    description: '"틀렸어요" 신고와 수준 안 맞음 비율을 기간별로 봐요.',
  },
  'admin-quiz-reports': {
    icon: Flag,
    description: '학습자가 신고한 문항을 근거 코드와 함께 보고 인정·기각해요.',
  },
  'admin-community-reports': {
    icon: MessageCircle,
    description: '신고된 글·댓글을 지우거나 무시해요.',
  },
  'admin-signup-invites': {
    icon: Ticket,
    description: '초대 코드를 만들고, 쓰인 수와 만료를 봐요.',
  },
}

const route = useRoute()
const reduced = useReducedMotion()

// matched[0]은 /admin 부모 route 레코드다 (AdminLayout과 같은 목록). 메뉴의 "관리자 홈"(지금 이 화면)은 카드로 두지 않는다 (NU-3 AC31)
const cards = computed(() =>
  adminNavItems(route.matched[0])
    .filter((item) => item.to.name !== 'admin-home')
    .map((item) => ({ ...item, ...CARDS[item.to.name] })),
)

// 길 그리기: 동작 줄이기면 transition 없이 바로 끝 상태
const pathMotion = computed(() =>
  reduced.value ? '' : 'transition-[width] duration-500 ease-[var(--vn-ease)]',
)
const dotMotion = computed(() => (reduced.value ? '' : 'transition-opacity delay-300'))
</script>

<template>
  <div>
    <h1 class="m-0 text-2xl">관리자</h1>
    <p class="mt-2 max-w-[44em] text-base text-text-muted">관리할 항목을 고르세요.</p>
    <ul
      v-if="cards.length"
      class="m-0 mt-7 grid list-none grid-cols-1 gap-4 p-0 sm:grid-cols-2 lg:grid-cols-3"
    >
      <li v-for="card in cards" :key="card.to.name">
        <RouterLink
          :to="card.to"
          class="group relative flex h-full min-h-[170px] flex-col gap-2 rounded-md border border-border bg-surface p-[22px] pb-10 text-text no-underline shadow-1 hover:border-evidence focus-visible:border-evidence focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary dark:bg-surface-raised"
          :data-admin-card="card.to.name"
        >
          <component
            :is="card.icon"
            v-if="card.icon"
            class="size-[26px] text-evidence"
            aria-hidden="true"
          />
          <b class="text-lg font-bold">{{ card.label }}</b>
          <span v-if="card.description" class="text-sm text-text-muted">{{
            card.description
          }}</span>
          <!-- 포인터·포커스 때 그려지는 길 (장식) -->
          <span
            class="pointer-events-none absolute bottom-[18px] left-[22px] h-0.5 w-0 rounded-full bg-evidence group-hover:w-[calc(100%-44px)] group-focus-visible:w-[calc(100%-44px)]"
            :class="pathMotion"
            aria-hidden="true"
            data-role="card-path"
          >
            <span
              class="absolute -top-1 -right-0.5 size-2.5 rounded-full bg-evidence opacity-0 group-hover:opacity-100 group-focus-visible:opacity-100"
              :class="dotMotion"
            />
          </span>
        </RouterLink>
      </li>
    </ul>
  </div>
</template>
