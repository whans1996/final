<script setup>
// FR-1a 방 틀: 헤더 가운데 방 탭(AC4, UX-17) · 방(기본 슬롯) · 옆 서랍(AC5~AC7). 길잡이 버튼은 분석 머리 줄(AnalysisDetailView)이 그리고 여기 open을 부른다.
// 방 안의 개념 이름 링크(/concepts/<id>)를 누르면 화면을 옮기지 않고 서랍 카드 탭을 연다 (AC7, 탭 컴포넌트는 고치지 않는다:
// 링크 클릭을 캡처 단계에서 받아 RouterLink 이동을 막는다). 새 탭 열기(Ctrl·⌘·가운데 버튼)는 그대로 둔다.
// 서랍 묻기 패널에는 0.2절 맥락(drawerContext)을 넘긴다 (AC6, FR-1c가 CodeQaPanel에서 받는다).
import { computed, inject, nextTick, provide, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ArrowRight } from 'lucide-vue-next'
import { nextActionTo } from './nextActionTo'
import { useMediaQuery } from '@/composables/useMediaQuery'
import { useRoomDrawer } from '@/composables/useRoomDrawer'
import { keepRoomQuery, roomLink } from '@/utils/codeLink'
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
const nextTo = computed(() => nextActionTo(props.nextAction?.to, props.analysisId, route.query))
// UX-17: 회원 셸이 헤더 가운데 자리를 준다. 없으면(비회원 샘플·시험) 방 머리에 그대로 그린다
const tabsTarget = inject('shellTabsTarget', null)
// UX-18: 흐름 단원은 메뉴 없이 한 화면에 하나만 보인다. 방 네 개는 단원의 아래 줄(FlowBar)에 작게 남는다
const inUnit = computed(() => route.params.unitId != null)
provide('unitRail', {
  get active() {
    return inUnit.value
  },
  get analysisId() {
    return props.analysisId
  },
  get room() {
    return props.room
  },
})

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
// 답의 출처 줄을 누르면 지도 방 파일 보기로. 640px 이상은 서랍을 연 채, 미만은 아래 시트가 그 줄을 덮으므로 닫고 보인다
// (한 번만 이동해 뒤로 가기가 보던 답으로 돌아온다. UX-17 AC36)
const narrow = useMediaQuery('(max-width: 639px)')
async function selectFile(fileId, lines = null) {
  const closing = narrow.value
  const query = closing ? drawer.closedQuery() : route.query
  await router.push(
    roomLink(props.analysisId, 'MAP', {
      ...keepRoomQuery(query),
      tab: 'files',
      file: fileId,
      lines,
    }),
  )
  if (closing) focusOpener({ preventScroll: true })
}

// 닫으면 서랍을 연 자리(누른 개념 링크, 없으면 길잡이 버튼)로 포커스를 돌린다 (서랍이 숨으면 포커스가 body로 빠지지 않게)
let opener = null
function openFromButton(event) {
  opener = event?.currentTarget ?? null
  if (props.canAsk) drawer.openAsk()
  else drawer.openCard(null)
}
// 단원 화면에서는 아래 줄(FlowBar)이 이 버튼을 대신 그린다 (떠 있는 버튼이 "다음 단계"를 가리지 않게)
provide('askInRoom', {
  open: openFromButton,
  get label() {
    return props.canAsk ? 'AI에게 묻기' : '개념 카드'
  },
})
defineExpose({ open: openFromButton })
async function closeDrawer() {
  await drawer.close()
  focusOpener()
}
async function focusOpener(options) {
  await nextTick()
  const target = opener?.isConnected
    ? opener
    : document.querySelector('[data-action="open-drawer"]:not([aria-haspopup])') // 폰 전체 메뉴 버튼(AppShell)도 이름이 같다
  opener = null
  target?.focus?.(options)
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
  <div class="flex min-w-0 flex-1 flex-col gap-4 sm:gap-6" :data-room-view="room">
    <Teleport v-if="!inUnit" defer :to="tabsTarget ?? 'body'" :disabled="!tabsTarget">
      <JourneyRail :analysis-id="analysisId" :room="room" :next-action="nextAction" />
    </Teleport>
    <!-- 1100px 미만은 헤더에 자리가 없어 다음 할 일을 방 머리에 한 줄로 -->
    <RouterLink
      v-if="nextAction && !inUnit"
      :to="nextTo"
      class="flex min-h-12 items-center justify-between gap-3 rounded-sm bg-way-soft px-4 text-sm font-bold text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary min-[68.75rem]:hidden"
      data-action="room-next"
      ><span class="truncate"
        ><span class="sr-only">다음 할 일: </span>{{ nextAction.label.replace(/\s*→$/, '') }}</span
      ><ArrowRight class="size-5 shrink-0" aria-hidden="true"
    /></RouterLink>
    <div
      class="flex min-w-0 flex-1 flex-col gap-4"
      data-role="room-main"
      @click.capture="onMainClick"
    >
      <slot />
    </div>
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
