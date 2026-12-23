<script setup>
// 시안(12-23)의 공통 틀: 머리말(로고·찾기·알림·내 메뉴) + 84px 왼쪽 메뉴(휴대폰은 아래) + 본문.
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchNotifications } from '@/api/notifications'
import { useAuthStore } from '@/stores/auth'
import { useNotificationsStore } from '@/stores/notifications'
import { useLogout } from '@/components/shell/useLogout'
import { useHotkeys } from '@/composables/useHotkeys'
import DcMenu from './DcMenu.vue'
import SkipLink from '@/layouts/SkipLink.vue'
import { formatRelativeTime } from '@/utils/relativeTime'
import '../design.css'

const props = defineProps({
  /** 지금 있는 메뉴: today·projects·review·prep·explore */
  current: { type: String, default: '' },
  /** 머리말 가운데 묶음 탭에서 지금 것 (빈칸 없이 적어도 된다) */
  tab: { type: String, default: '' },
})

const auth = useAuthStore()
const notifications = useNotificationsStore()
const router = useRouter()
const route = useRoute()
const logout = useLogout()

const RAIL = [
  ['today', '대시보드', '/dashboard', 'M4 5h16v15H4zM4 10h16M8 3v4M16 3v4M9 15l2 2 4-4'],
  [
    'projects',
    '내 프로젝트',
    '/analyses',
    'M5 6h9a4 4 0 0 1 0 8H9a3 3 0 0 0 0 6h10M5 6v.01M19 20v.01',
  ],
  ['review', '복습', '/review', 'M4 12a8 8 0 1 0 3-6.2M4 4v5h5'],
  [
    'prep',
    '면접 준비',
    '/interview',
    'M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3',
  ],
  [
    'explore',
    '둘러보기',
    '/community',
    'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM15.5 8.5l-2 5-5 2 2-5z',
  ],
]

// 시안의 머리말 가운데 탭 (묶음마다)
const TABS = {
  projects: [
    ['내 프로젝트', '/analyses'],
    ['분석 요청', '/analyses/new'],
    ['팀', '/teams'],
    ['개념 카드', '/concepts'],
  ],
  review: [
    ['오늘 복습', '/review'],
    ['복습 계획', '/review?tab=plans'],
    ['오답 노트', '/review?tab=wrong'],
  ],
  explore: [
    ['글', '/community'],
    ['공개 분석', '/showcase'],
    ['소식', '/feed'],
    ['챌린지', '/challenges'],
    ['개발 뉴스', '/news'],
  ],
}
// 면접 준비의 탭은 지금 프로젝트의 주소다
const prepTabs = () => {
  const base = `/projects/${route.params.id}/interview`
  return [
    ['소개·기술 선택', `${base}?tab=pitch`],
    ['면접 질문', base],
    ['자소서', `${base}?tab=cover-letter`],
  ]
}
const tabs = computed(() => {
  if (!props.tab) return []
  return props.current === 'prep' ? prepTabs() : (TABS[props.current] ?? [])
})
const isTab = (label) => label.replaceAll(' ', '') === props.tab.replaceAll(' ', '')

const name = computed(() => auth.user?.nickname ?? '')
const open = ref('')
const list = ref([])

async function toggleBell() {
  open.value = open.value === 'bell' ? '' : 'bell'
  if (open.value !== 'bell') return
  try {
    const page = await fetchNotifications({ page: 1, size: 4 })
    list.value = page.items ?? []
  } catch {
    list.value = []
  }
}
function toggleMenu() {
  open.value = open.value === 'menu' ? '' : 'menu'
}
function pick(item) {
  open.value = ''
  if (!item.read) notifications.markRead(item.id).catch(() => {})
  router.push(item.link)
}
async function readAll() {
  try {
    await notifications.markAllRead()
    list.value = list.value.map((item) => ({ ...item, read: true }))
  } catch {
    // 다음에 열 때 다시 센다
  }
}
function onKey(event) {
  if (event.key === 'Escape') open.value = ''
}
// 좁은 화면에서 지금 탭이 잘려 있지 않게 가운데로 민다
const tabNav = ref(null)
function showCurrentTab() {
  const nav = tabNav.value
  const current = nav?.querySelector('[aria-current=page]')
  if (!current) return
  nav.scrollLeft = current.offsetLeft - nav.offsetLeft - (nav.clientWidth - current.offsetWidth) / 2
}
// 안 읽은 알림 수는 60초마다 다시 센다. 문서가 숨겨져 있으면 건너뛰고 다시 보이면 바로 센다 (NT-1 AC13·AC14)
let counting = null
function recount() {
  if (!auth.isLoggedIn || document.visibilityState === 'hidden') return
  notifications.refreshCount().catch(() => {})
}
useHotkeys({ 'Mod+k': () => (open.value = open.value === 'find' ? '' : 'find') })
onMounted(() => {
  window.addEventListener('keydown', onKey)
  nextTick(showCurrentTab)
  // 글꼴이 늦게 오면 탭 폭이 달라진다
  document.fonts?.ready.then(showCurrentTab)
  recount()
  counting = setInterval(recount, 60_000)
  document.addEventListener('visibilitychange', recount)
})
onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKey)
  clearInterval(counting)
  document.removeEventListener('visibilitychange', recount)
})
</script>

<template>
  <div
    class="wc root zr"
    style="
      display: grid;
      grid-template-columns: 84px minmax(0, 1fr);
      grid-template-rows: 64px minmax(0, 1fr);
      background: #edf2f1;
      font-size: 17px;
      line-height: 1.55;
    "
  >
    <SkipLink />
    <header
      style="
        order: -2;
        grid-column: 1 / -1;
        display: flex;
        align-items: center;
        gap: 12px;
        padding: 0 20px;
        background: #fff;
      "
    >
      <RouterLink
        :to="auth.isLoggedIn ? '/dashboard' : '/'"
        :aria-label="auth.isLoggedIn ? '왜이코드, 대시보드로' : '왜이코드, 처음으로'"
        style="
          display: flex;
          align-items: center;
          gap: 10px;
          min-height: 44px;
          text-decoration: none;
          font-weight: 900;
          font-size: 20px;
          letter-spacing: -0.03em;
        "
      >
        <svg
          aria-hidden="true"
          width="32"
          height="32"
          viewBox="8 -8 156 132"
          fill="none"
          stroke-width="20"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path
            d="M24 38C24 18 40 6 60 6C80 6 94 20 94 37C94 54 80 58 70 64C62 69 60 74 60 80"
            stroke="#1F46F0"
          />
          <path d="M60 98Q60 110 72 110H116" stroke="#FF5C1A" />
          <circle cx="148" cy="110" r="12" fill="#FF5C1A" />
        </svg>
        <span class="wm">왜이코드</span>
      </RouterLink>
      <nav
        v-if="tabs.length"
        ref="tabNav"
        aria-label="보기"
        style="
          display: flex;
          gap: 2px;
          margin: 0 auto;
          background: #edf2f1;
          border-radius: 24px;
          padding: 4px;
          overflow-x: auto;
          min-width: 0;
        "
      >
        <RouterLink
          v-for="[label, to] in tabs"
          :key="to"
          :to="to"
          :aria-current="isTab(label) ? 'page' : undefined"
          :style="`border-radius:20px;min-height:44px;padding:0 clamp(12px,1.5vw,22px);display:flex;align-items:center;font-size:16px;font-weight:700;white-space:nowrap;text-decoration:none;${isTab(label) ? 'background:#10262E;color:#fff' : ''}`"
          >{{ label }}</RouterLink
        >
      </nav>
      <span v-else style="flex: 1"></span>
      <button
        type="button"
        aria-label="찾기 (Ctrl K)"
        style="
          border: 0;
          display: grid;
          place-items: center;
          width: 44px;
          height: 44px;
          flex: none;
          border-radius: 22px;
          background: #edf2f1;
        "
        @click="open = open === 'find' ? '' : 'find'"
      >
        <svg
          aria-hidden="true"
          width="20"
          height="20"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="2.4"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path d="M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM16 16l5 5" />
        </svg>
      </button>
      <RouterLink
        v-if="!auth.isLoggedIn"
        class="b"
        :to="{ path: '/login', query: { redirect: route.fullPath } }"
        >로그인</RouterLink
      >
      <template v-else>
        <button
          type="button"
          :aria-label="notifications.unreadCount ? `알림 ${notifications.unreadCount}개` : '알림'"
          :aria-expanded="open === 'bell'"
          style="
            border: 0;
            position: relative;
            display: grid;
            place-items: center;
            width: 44px;
            height: 44px;
            flex: none;
            border-radius: 22px;
            background: #edf2f1;
          "
          @click="toggleBell"
        >
          <svg
            aria-hidden="true"
            width="20"
            height="20"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="2.4"
            stroke-linecap="round"
            stroke-linejoin="round"
          >
            <path d="M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4" />
          </svg>
          <span
            v-if="notifications.unreadCount"
            style="
              position: absolute;
              right: 9px;
              top: 8px;
              width: 11px;
              height: 11px;
              border-radius: 6px;
              background: #ff5c1a;
              border: 2px solid #fff;
            "
          ></span>
        </button>
        <button
          type="button"
          class="wm"
          :aria-label="`${name} 메뉴`"
          :aria-expanded="open === 'menu'"
          style="
            border: 0;
            display: grid;
            place-items: center;
            width: 44px;
            height: 44px;
            flex: none;
            border-radius: 22px;
            background: #dce4ff;
            color: #14308f;
            font-weight: 800;
          "
          @click="toggleMenu"
        >
          {{ name.charAt(0) }}
        </button>
      </template>
    </header>

    <main
      id="main"
      tabindex="-1"
      style="min-width: 0; min-height: 0; overflow: auto; position: relative; order: 0"
    >
      <slot />
      <DcMenu v-if="open === 'find'" @close="open = ''" />
    </main>

    <nav
      class="rail"
      aria-label="주 메뉴"
      style="
        background: #fff;
        display: flex;
        flex-direction: column;
        gap: 4px;
        padding: 12px 6px;
        order: -1;
      "
    >
      <RouterLink
        v-for="[key, label, to, d] in RAIL"
        :key="key"
        :to="to"
        :aria-current="current === key ? 'page' : undefined"
        :style="`display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;height:68px;border-radius:14px;text-decoration:none;font-size:13px;font-weight:700;white-space:nowrap;background:${current === key ? '#FFD9C7' : 'transparent'}`"
      >
        <svg
          aria-hidden="true"
          width="24"
          height="24"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="2"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path :d="d" />
        </svg>
        {{ label }}
      </RouterLink>
      <button
        type="button"
        class="mo"
        style="
          display: none;
          border: 0;
          background: none;
          flex: 1;
          flex-direction: column;
          align-items: center;
          justify-content: center;
          gap: 4px;
          height: 68px;
          font-size: 13px;
          font-weight: 700;
        "
        @click="open = open === 'find' ? '' : 'find'"
      >
        <svg
          aria-hidden="true"
          width="24"
          height="24"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="4"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path d="M5 12h.01M12 12h.01M19 12h.01" />
        </svg>
        더보기
      </button>
    </nav>

    <section v-if="open === 'bell'" class="drop pop" aria-label="알림" style="width: 380px">
      <div class="r" style="padding: 6px 10px">
        <strong class="g" style="font-size: 19px">알림</strong>
        <button type="button" class="lk" @click="readAll">모두 읽음</button>
      </div>
      <button v-for="item in list" :key="item.id" type="button" class="mi" @click="pick(item)">
        <span
          :style="`flex:none;width:12px;height:12px;border-radius:6px;background:${item.read ? '#E4EBEA' : '#FF5C1A'}`"
        ></span>
        <span class="g"
          >{{ item.title ?? item.message }}<br /><span class="s mu">{{
            formatRelativeTime(item.createdAt)
          }}</span></span
        >
      </button>
      <p v-if="!list.length" class="s mu" style="padding: 8px 12px">새 알림이 없어요</p>
      <RouterLink class="mi" to="/notifications" style="font-weight: 800"
        >모든 알림 보기</RouterLink
      >
    </section>

    <nav v-if="open === 'menu'" class="drop pop" aria-label="내 메뉴" style="width: 240px">
      <strong style="padding: 8px 12px; font-size: 19px">{{ name }}</strong>
      <RouterLink class="mi" :to="`/users/${auth.user?.id}`">내 프로필</RouterLink>
      <RouterLink class="mi" to="/me/settings">설정</RouterLink>
      <RouterLink class="mi" to="/help">도움말</RouterLink>
      <button type="button" class="mi" @click="logout">로그아웃</button>
    </nav>
    <span hidden>{{ route.path }}</span>
  </div>
</template>
