<script setup>
// 셸 선택 (F-29b AC7): meta.layout === 'bare'면 셸 없이, 로그인했으면 AppShell, 아니면 GuestShell.
// 회원이 개념 카드·커뮤니티 같은 공개 화면을 봐도 AppShell이다. 본문 폭은 meta.wide면 1440px, 아니면 1080px.
// 메뉴는 각 route의 meta.nav로 정한다 (F-00b·F-29b). 여기에 링크를 직접 추가하지 않는다.
//
// 회원/비회원 셸은 로그인 상태가 바뀐 순간이 아니라 **내비게이션이 끝날 때** 바꾼다.
// 바로 따라가면 로그아웃·탈퇴(clear 뒤 home 이동) 사이에 지금 화면이 비회원 셸 안에서 다시 마운트되어
// 토큰 없이 API를 부르고, 401 처리로 home 대신 로그인 화면에 간다. 로그인·로그아웃·탈퇴·401은 모두 이동을 동반한다.
import { computed, onUnmounted, ref } from 'vue'
import {
  isNavigationFailure,
  NavigationFailureType,
  RouterView,
  useRoute,
  useRouter,
} from 'vue-router'
import ChunkReloadNotice from '@/components/common/ChunkReloadNotice.vue'
import GuideTour from '@/components/onboarding/GuideTour.vue'
import CommandPalette from '@/components/shell/CommandPalette.vue'
import ConfirmHost from '@/components/common/ConfirmHost.vue'
import HotkeyHelpDialog from '@/components/shell/HotkeyHelpDialog.vue'
import AppShell from '@/layouts/AppShell.vue'
import GuestShell from '@/layouts/GuestShell.vue'
import { screenKey } from '@/composables/useOpenLink'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const memberShell = ref(auth.isLoggedIn)
onUnmounted(
  router.afterEach((to, from, failure) => {
    // 가드가 막거나(떠나기 확인에서 머묾) 새 이동에 밀린 이동은 지금 화면이 그대로이므로 셸도 그대로 둔다.
    // 같은 곳으로의 이동도 셸은 로그인 상태를 따른다 (로그인 상태로는 /(랜딩)에 머물 수 없어 지금은 드물다, LP-1 AC2)
    const stayed = isNavigationFailure(
      failure,
      NavigationFailureType.aborted | NavigationFailureType.cancelled,
    )
    if (stayed) return
    memberShell.value = auth.isLoggedIn
  }),
)

const shell = computed(() => {
  if (route.meta.layout === 'bare') return null
  return memberShell.value ? AppShell : GuestShell
})
</script>

<template>
  <component :is="shell" v-if="shell" :wide="Boolean(route.meta.wide)">
    <RouterView :key="screenKey" />
  </component>
  <RouterView v-else :key="screenKey" />
  <!-- 셸 밖에 한 번: 랜딩(bare)에서도 동작한다 (WP-12b AC9·AC12·AC16) -->
  <CommandPalette />
  <ConfirmHost />
  <HotkeyHelpDialog />
  <!-- UX-17 AC34 따라가는 도움말 (화면을 옮겨 다니므로 셸 밖에 한 번) -->
  <GuideTour />
  <ChunkReloadNotice />
</template>
