// FR-1 0.2절 옆 서랍. 상태는 주소에 둔다: ?drawer=ask|card · &conversation=<id>(묻기) · &card=<conceptId>(카드).
// 닫으면 drawer·card를 지우고, 묻던 대화 id는 기억했다가 다시 열 때 붙인다 (UC-5 D6). 다른 묶음은 카드를 서랍으로 열 때
// openCard(conceptId)를 부른다.
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { roomOfRouteName } from '@/utils/codeLink'
import { parseLines } from '@/utils/interviewFormat'
import { useDrawerMemory } from '@/composables/useAnalysisRoom'

const TABS = ['ask', 'card']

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
  const memory = useDrawerMemory() ?? { analysisId: null, conversation: null }
  function remembered() {
    return memory.analysisId === analysisKey() ? memory.conversation : null
  }
  function remember(conversation) {
    memory.analysisId = analysisKey()
    memory.conversation = conversation
  }

  function push(query, replace = false) {
    return replace ? router.replace({ query }) : router.push({ query })
  }
  function openAsk() {
    const query = { ...route.query, drawer: 'ask' }
    const last = remembered()
    if (query.conversation == null && last != null) query.conversation = String(last)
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
  /** 서랍을 닫은 쿼리. 보던 대화는 기억해 두어 다시 열 때 이어 간다 */
  function closedQuery() {
    const query = { ...route.query }
    if (query.conversation != null) remember(query.conversation)
    delete query.drawer
    delete query.card
    delete query.conversation
    return query
  }
  function close() {
    // 바꿔 쓴다: 쌓으면 뒤로 갈 때 닫은 서랍이 다시 열린다 (UX-17 AC39)
    return push(closedQuery(), true)
  }
  function selectConversation(id) {
    const query = { ...route.query }
    if (id == null) {
      delete query.conversation
      remember(null)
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
    closedQuery,
    selectConversation,
  }
}
