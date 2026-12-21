// FR-1 0.2절 옆 서랍. 상태는 주소에 둔다: ?drawer=ask|card · &conversation=<id>(묻기) · &card=<conceptId>(카드).
// 닫으면 drawer·card를 지우고, 묻던 대화 id는 기억했다가 다시 열 때 붙인다 (UC-5 D6). 다른 묶음은 카드를 서랍으로 열 때
// openCard(conceptId)를 부른다.
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { roomOfRouteName } from '@/utils/codeLink'
import { parseLines } from '@/utils/interviewFormat'

const TABS = ['ask', 'card']
// 같은 탭에서 닫았다 다시 여는 묻기 대화 (분석마다)
const rememberedConversation = new Map()

function positiveInt(value) {
  const n = Number(value)
  return Number.isInteger(n) && n > 0 ? n : null
}

/**
 * 서랍 묻기 패널에 넘기는 맥락 (FR-1 0.2절 drawerContext). 주소만 보고 정한다.
 * @param {import('vue-router').RouteLocationNormalizedLoaded} route
 */
export function drawerContextOf(route) {
  const room = roomOfRouteName(route.name) ?? 'OVERVIEW'
  const q = route.query ?? {}
  const fileId = room === 'MAP' ? positiveInt(q.file) : null
  const lines = fileId != null ? parseLines(q.lines) : null
  const flowUnitId = room === 'LEARN' ? positiveInt(route.params?.unitId) : null
  return {
    room,
    fileId,
    startLine: lines?.start ?? null,
    endLine: lines?.end ?? null,
    nodeId: room === 'MAP' && typeof q.node === 'string' ? q.node : null,
    flowUnitId,
    stepOrder: flowUnitId != null ? positiveInt(q.step) : null,
    quizQuestionId: positiveInt(q.question),
    conceptId: positiveInt(q.card),
  }
}

export function useRoomDrawer() {
  const route = useRoute()
  const router = useRouter()

  const tab = computed(() => (TABS.includes(route.query.drawer) ? route.query.drawer : null))
  const open = computed(() => tab.value !== null)
  const conceptId = computed(() => positiveInt(route.query.card))
  const conversationId = computed(() => positiveInt(route.query.conversation))
  const context = computed(() => drawerContextOf(route))
  const analysisKey = () => String(route.params.id ?? '')

  function push(query, replace = false) {
    if (replace) router.replace({ query })
    else router.push({ query })
  }
  function openAsk() {
    const query = { ...route.query, drawer: 'ask' }
    const remembered = rememberedConversation.get(analysisKey())
    if (query.conversation == null && remembered != null) query.conversation = String(remembered)
    push(query)
  }
  function openCard(id) {
    const query = { ...route.query, drawer: 'card' }
    if (id != null) query.card = String(id)
    push(query)
  }
  function setTab(next) {
    if (next === 'ask') openAsk()
    else if (next === 'card') openCard(null)
  }
  function close() {
    const query = { ...route.query }
    if (query.conversation != null) rememberedConversation.set(analysisKey(), query.conversation)
    delete query.drawer
    delete query.card
    delete query.conversation
    push(query)
  }
  function selectConversation(id) {
    const query = { ...route.query }
    if (id == null) {
      delete query.conversation
      rememberedConversation.delete(analysisKey())
    } else query.conversation = String(id)
    push(query, true)
  }

  return {
    tab,
    open,
    conceptId,
    conversationId,
    context,
    openAsk,
    openCard,
    setTab,
    close,
    selectConversation,
  }
}
