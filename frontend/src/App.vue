<script setup>
// meta.layout === 'bare'면 화면이 스스로 틀을 그리고, 아니면 시안 틀(DcLayout) 안에 넣는다
import { RouterView, useRoute } from 'vue-router'
import ChunkReloadNotice from '@/components/common/ChunkReloadNotice.vue'
import CommandPalette from '@/components/shell/CommandPalette.vue'
import ConfirmHost from '@/components/common/ConfirmHost.vue'
import CoachHost from '@/components/onboarding/CoachHost.vue'
import { useAuthStore } from '@/stores/auth'
import HotkeyHelpDialog from '@/components/shell/HotkeyHelpDialog.vue'
import DcLayout from '@/design/chrome/DcLayout.vue'

const route = useRoute()
const auth = useAuthStore()
</script>

<template>
  <RouterView v-if="route.meta.layout === 'bare'" />
  <DcLayout v-else>
    <RouterView />
  </DcLayout>
  <!-- 셸 밖에 한 번: 랜딩(bare)에서도 동작한다 (WP-12b AC9·AC12·AC16) -->
  <!-- 시안 틀이 있는 화면의 Ctrl K는 DcShell의 찾기가 받는다 -->
  <CommandPalette v-if="route.name === 'home'" />
  <ConfirmHost />
  <!-- 말풍선 도움말은 앱에 하나 (FR-1b AC21·AC22) -->
  <CoachHost v-if="auth.isLoggedIn" />
  <HotkeyHelpDialog />
  <ChunkReloadNotice />
</template>
