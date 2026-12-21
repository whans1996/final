<script setup>
// FR-1a 방 틀: 왼쪽 여정 막대(AC4) · 가운데 방(기본 슬롯) · 옆 서랍(AC5~AC7) · 오른쪽 아래 길잡이 버튼.
// 방 안의 개념 이름 링크(/concepts/<id>)를 누르면 화면을 옮기지 않고 서랍 카드 탭을 연다 (AC7, 탭 컴포넌트는 고치지 않는다:
// 링크 클릭을 캡처 단계에서 받아 RouterLink 이동을 막는다). 새 탭 열기(Ctrl·⌘·가운데 버튼)는 그대로 둔다.
// 서랍 묻기 패널에는 0.2절 맥락(drawerContext)을 넘긴다 (AC6, FR-1c가 CodeQaPanel에서 받는다).
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useRoomDrawer } from '@/composables/useRoomDrawer'
import { roomLink } from '@/utils/codeLink'
import CodeQaPanel from '@/components/analysis/CodeQaPanel.vue'
import JourneyRail from './JourneyRail.vue'
import SideDrawer from './SideDrawer.vue'
import DrawerConceptCard from './DrawerConceptCard.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  room: { type: String, default: 'OVERVIEW' },
  nextAction: { type: Object, default: null },
  /** 로그인 회원 (묻기 탭) */
  canAsk: { type: Boolean, default: false },
  mine: { type: Boolean, default: false },
})

const route = useRoute()
const router = useRouter()
const drawer = useRoomDrawer()

// 한 번 연 서랍은 닫아도 지우지 않고 숨긴다 (쓰던 질문이 남는다). 다른 분석으로 가면 새로 그린다
const drawerMounted = ref(false)
watch(
  () => drawer.open.value,
  (open) => {
    if (open) drawerMounted.value = true
  },
  { immediate: true },
)
watch(
  () => props.analysisId,
  () => {
    drawerMounted.value = drawer.open.value
  },
)

// 지도 방에서 고른 파일·줄을 묻기에 붙인다 (WP-11 AC32). 빼기를 누르면 줄만 빼거나, 이 파일을 다시 고를 때까지 붙이지 않는다
const attachDismissed = ref(null)
watch(
  () => drawer.context.value.fileId,
  () => {
    attachDismissed.value = null
  },
)
const attach = computed(() => {
  const c = drawer.context.value
  if (c.room !== 'MAP' || c.fileId == null || attachDismissed.value === c.fileId) return null
  if (c.startLine == null && route.query.tab !== 'files') return null
  return { fileId: c.fileId, startLine: c.startLine, endLine: c.endLine }
})
function clearAttach() {
  if (route.query.lines != null) {
    const query = { ...route.query }
    delete query.lines
    router.replace({ query })
  }
  attachDismissed.value = drawer.context.value.fileId
}
// 답의 출처 줄을 누르면 지도 방 파일 보기로 (서랍은 열린 채)
function selectFile(fileId, lines = null) {
  const keep = {}
  for (const k of ['drawer', 'conversation', 'sample', 'level']) {
    if (route.query[k] != null) keep[k] = route.query[k]
  }
  router.push(roomLink(props.analysisId, 'MAP', { tab: 'files', file: fileId, lines, ...keep }))
}

// 닫으면 서랍을 연 자리(누른 개념 링크, 없으면 길잡이 버튼)로 포커스를 돌린다 (서랍이 숨으면 포커스가 body로 빠지지 않게)
const openButton = ref(null)
let opener = null
function openFromButton() {
  opener = null
  if (props.canAsk) drawer.openAsk()
  else drawer.openCard(null)
}
async function closeDrawer() {
  await drawer.close()
  await nextTick()
  const target = opener?.isConnected ? opener : openButton.value
  opener = null
  target?.focus?.()
}

function onMainClick(event) {
  if (event.defaultPrevented || event.button !== 0) return
  if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return
  const link = event.target?.closest?.('a[href]')
  if (!link || link.hasAttribute('data-no-drawer') || link.target === '_blank') return
  const match = /^\/concepts\/(\d+)\/?$/.exec(link.getAttribute('href') ?? '')
  if (!match) return
  event.preventDefault()
  opener = link
  drawer.openCard(Number(match[1]))
}
</script>

<template>
  <div
    class="grid min-w-0 gap-4 sm:grid-cols-[11rem_minmax(0,1fr)] lg:grid-cols-[12rem_minmax(0,1fr)]"
    :data-room="room"
  >
    <JourneyRail :analysis-id="analysisId" :room="room" :next-action="nextAction" />
    <div class="flex min-w-0 flex-col gap-4" data-role="room-main" @click.capture="onMainClick">
      <slot />
    </div>
    <button
      v-if="!drawer.open.value"
      ref="openButton"
      type="button"
      class="fixed right-4 bottom-20 z-30 rounded-full border-2 border-ink bg-yel px-4 py-3 text-sm font-semibold text-on-yel shadow-sticker focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary sm:bottom-6"
      data-action="open-drawer"
      @click="openFromButton"
    >
      {{ canAsk ? 'AI에게 묻기' : '개념 카드' }}
    </button>
    <SideDrawer
      v-if="drawerMounted"
      :key="analysisId"
      :open="drawer.open.value"
      :tab="drawer.tab.value ?? 'card'"
      :can-ask="canAsk"
      @close="closeDrawer"
      @update:tab="drawer.setTab"
    >
      <template #card>
        <DrawerConceptCard :concept-id="drawer.conceptId.value" :analysis-id="analysisId" />
      </template>
      <template #ask>
        <CodeQaPanel
          :analysis-id="analysisId"
          :mine="mine"
          :attach="attach"
          :conversation-id="drawer.conversationId.value"
          :context="drawer.context.value"
          @select-file="selectFile"
          @clear-attach="clearAttach"
          @select-conversation="drawer.selectConversation"
        />
      </template>
    </SideDrawer>
  </div>
</template>
