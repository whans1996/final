import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'
import CodeQaPanel from '@/components/analysis/CodeQaPanel.vue'
import CodeQaCitations from '@/components/analysis/CodeQaCitations.vue'
import * as analysesApi from '@/api/analyses'
import { fetchAiUsage } from '@/api/aiUsage'
import { apiError } from '@/views/__tests__/viewTestUtils'
import * as reviewPlansApi from '@/api/reviewPlans'
import * as conceptsApi from '@/api/concepts'

vi.mock('@/api/analyses')
vi.mock('@/api/aiUsage', () => ({ fetchAiUsage: vi.fn() }))
vi.mock('@/api/reviewPlans')
vi.mock('@/api/concepts')

function usage(remaining = 18) {
  return {
    date: '2026-12-10',
    resetsAt: '2099-01-01T00:00:00+09:00',
    aiAvailable: true,
    items: [{ kind: 'QA', limit: 20, used: 20 - remaining, remaining }],
  }
}

const answered = {
  id: 77,
  conversationId: 77,
  question: '주문 저장은 어디서 트랜잭션을 거나요?',
  answer: 'OrderService.save의 @Transactional이 묶습니다 [1].',
  found: true,
  citations: [{ fileId: 4120, path: 'src/order/OrderService.java', startLine: 41, endLine: 55 }],
  presetKey: null,
  createdAt: '2026-12-10T14:06:00',
}

const notFound = {
  id: 78,
  conversationId: 70,
  question: '배포는 어떻게 하나요?',
  answer: '이 분석의 코드에서 근거를 찾지 못했어요. 질문을 파일·함수 이름으로 좁혀 보세요.',
  found: false,
  citations: [],
  presetKey: null,
  createdAt: '2026-12-10T14:05:00',
}

const firstTurn = { ...notFound, id: 70, question: '주문은 어디서 만드나요?', found: true }

const threads = [
  {
    conversationId: 70,
    title: '주문은 어디서 만드나요?',
    turns: 2,
    lastAskedAt: '2026-12-10T14:05:00',
  },
]

let router
async function mountPanel(props = {}) {
  router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/analyses/:id', component: { template: '<div />' } },
      { path: '/dashboard', component: { template: '<div />' } },
    ],
  })
  await router.push('/analyses/42?tab=qa')
  const wrapper = mount(CodeQaPanel, {
    props: { analysisId: 42, mine: true, conversationId: null, ...props },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

/** 부모(AnalysisDetailView)처럼 select-conversation을 prop으로 되돌린다 */
function followSelection(wrapper) {
  return async () => {
    const events = wrapper.emitted('select-conversation') ?? []
    const last = events[events.length - 1]
    if (last) await wrapper.setProps({ conversationId: last[0] })
    await flushPromises()
  }
}

async function type(wrapper, text) {
  await wrapper.find('textarea[name="question"]').setValue(text)
}

async function submit(wrapper) {
  await wrapper.find('form').trigger('submit')
  await flushPromises()
}

describe('CodeQaPanel (WP-11 AC30~AC32, WP-15 AC15·AC16)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    fetchAiUsage.mockResolvedValue(usage())
    analysesApi.fetchConversations.mockResolvedValue({
      items: threads,
      page: 1,
      size: 20,
      total: 1,
    })
    analysesApi.fetchConversation.mockResolvedValue([firstTurn, notFound])
  })

  it('AC15 새 대화로 보내면 목록 맨 위에 대화가 생기고 그 대화를 고른다', async () => {
    analysesApi.askQuestion.mockResolvedValue(answered)
    const wrapper = await mountPanel()
    expect(analysesApi.fetchConversation).not.toHaveBeenCalled()

    await type(wrapper, '  주문 저장은 어디서 트랜잭션을 거나요? ')
    await submit(wrapper)

    expect(analysesApi.askQuestion).toHaveBeenCalledWith(42, {
      question: '주문 저장은 어디서 트랜잭션을 거나요?',
      presetKey: null,
    })
    expect(wrapper.emitted('select-conversation')).toEqual([[77]])
    await followSelection(wrapper)()
    // 방금 받은 턴을 보이고 다시 불러오지 않는다
    expect(analysesApi.fetchConversation).not.toHaveBeenCalled()
    expect(wrapper.findAll('[data-question]').map((q) => q.attributes('data-question'))).toEqual([
      '77',
    ])
    const rows = wrapper.findAll('[data-conversation]')
    expect(rows.map((r) => r.attributes('data-conversation'))).toEqual(['77', '70'])
    expect(rows[0].find('[aria-current="true"]').exists()).toBe(true)
    expect(wrapper.find('textarea').element.value).toBe('')
  })

  it('AC15 고른 대화의 턴을 오래된 순 말풍선으로 보이고 이어 물으면 그 대화에 붙는다', async () => {
    analysesApi.askQuestion.mockResolvedValue({ ...answered, id: 79, conversationId: 70 })
    const wrapper = await mountPanel({ conversationId: 70 })

    expect(analysesApi.fetchConversation).toHaveBeenCalledWith(42, 70, expect.anything())
    expect(wrapper.findAll('[data-question]').map((q) => q.attributes('data-question'))).toEqual([
      '70',
      '78',
    ])
    expect(wrapper.find('[data-question="70"] [data-bubble="question"]').classes()).toContain(
      'self-end',
    )
    expect(wrapper.find('[data-question="70"] [data-bubble="answer"]').classes()).toContain(
      'self-start',
    )

    await type(wrapper, '그럼 롤백은요?')
    await submit(wrapper)

    expect(analysesApi.askQuestion).toHaveBeenCalledWith(42, {
      question: '그럼 롤백은요?',
      presetKey: null,
      conversationId: 70,
    })
    expect(wrapper.emitted('select-conversation')).toBeUndefined()
    expect(wrapper.findAll('[data-question]').map((q) => q.attributes('data-question'))).toEqual([
      '70',
      '78',
      '79',
    ])
    expect(wrapper.find('[data-conversation="70"]').text()).toContain('3턴')
  })

  it('AC15 목록에서 고르면 select-conversation, 새 대화를 누르면 null로 알린다', async () => {
    const wrapper = await mountPanel({ conversationId: 70 })

    await wrapper.find('[data-action="new-conversation"]').trigger('click')
    expect(wrapper.emitted('select-conversation')).toEqual([[null]])
    await wrapper.setProps({ conversationId: null })
    await flushPromises()
    expect(wrapper.find('[data-empty="turns"]').exists()).toBe(true)

    await wrapper.find('[data-action="select-conversation"]').trigger('click')
    expect(wrapper.emitted('select-conversation')[1]).toEqual([70])
    // 좁은 화면 선택 상자도 같다
    await wrapper.find('[data-control="thread-select"]').setValue('70')
    expect(wrapper.emitted('select-conversation')[2]).toEqual([70])
  })

  it('AC15 대화를 지우면 확인한 뒤 지우고 고른 대화였으면 새 대화로', async () => {
    analysesApi.deleteConversation.mockResolvedValue(undefined)
    const wrapper = await mountPanel({ conversationId: 70 })

    await wrapper.find('[data-action="delete-conversation"]').trigger('click')
    expect(analysesApi.deleteConversation).not.toHaveBeenCalled()
    const dialog = wrapper.findComponent({ name: 'ConfirmDialog' })
    expect(dialog.props('open')).toBe(true)
    dialog.vm.$emit('confirm')
    await flushPromises()

    expect(analysesApi.deleteConversation).toHaveBeenCalledWith(42, 70)
    expect(wrapper.findAll('[data-conversation]')).toHaveLength(0)
    expect(wrapper.emitted('select-conversation')).toEqual([[null]])
  })

  it('AC15 대화 목록이 비면 안내, 못 불러오면 다시 시도', async () => {
    analysesApi.fetchConversations.mockResolvedValueOnce({ items: [], page: 1, size: 20, total: 0 })
    const empty = await mountPanel()
    expect(empty.find('[data-section="qa-threads"] [data-empty]').text()).toBe(
      '아직 대화가 없어요. 아래에서 첫 질문을 해 보세요',
    )

    analysesApi.fetchConversations.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    const failed = await mountPanel()
    expect(failed.text()).toContain('서버 오류')
  })

  it('AC16 409는 서버 문구, 400 대화 길이는 새 대화 강조, 404는 목록을 다시 받고 새 대화로', async () => {
    const wrapper = await mountPanel({ conversationId: 70 })
    await type(wrapper, '이어서')

    analysesApi.askQuestion.mockRejectedValueOnce(
      apiError(409, { code: 'QA_409', message: '앞 질문의 답을 기다리는 중이에요' }),
    )
    await submit(wrapper)
    expect(wrapper.find('[data-error="ask"]').text()).toBe('앞 질문의 답을 기다리는 중이에요')

    analysesApi.askQuestion.mockRejectedValueOnce(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: { conversationId: '대화가 길어요. 새 대화를 시작해 주세요' },
      }),
    )
    await submit(wrapper)
    expect(wrapper.find('[data-error="ask"]').text()).toContain('새 대화')
    expect(wrapper.find('[data-action="new-conversation"]').attributes('data-emphasis')).toBe(
      'true',
    )

    analysesApi.askQuestion.mockRejectedValueOnce(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요.' }),
    )
    await submit(wrapper)
    expect(wrapper.find('[data-error="ask"]').text()).toContain('지워졌어요')
    expect(analysesApi.fetchConversations).toHaveBeenCalledTimes(2)
    expect(wrapper.emitted('select-conversation')).toEqual([[null]])
    expect(wrapper.find('textarea').element.value).toBe('이어서')
  })

  it('AC16 주소의 대화가 지워졌으면 목록을 다시 받고 새 대화로', async () => {
    analysesApi.fetchConversation.mockRejectedValueOnce(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요.' }),
    )
    const wrapper = await mountPanel({ conversationId: 99 })

    expect(wrapper.emitted('select-conversation')).toEqual([[null]])
    expect(analysesApi.fetchConversations).toHaveBeenCalledTimes(2)
  })

  it('AC15 보내는 중 다른 대화로 옮기면 그 대화에는 "답을 찾는 중…" 자리가 없고 새로 쓴 글은 지우지 않는다', async () => {
    let resolve
    analysesApi.askQuestion.mockReturnValue(new Promise((r) => (resolve = r)))
    const wrapper = await mountPanel({ conversationId: 70 })
    await type(wrapper, '첫 대화 질문')
    await submit(wrapper)
    expect(wrapper.find('[data-pending]').exists()).toBe(true)

    analysesApi.fetchConversation.mockResolvedValueOnce([])
    await wrapper.setProps({ conversationId: null })
    await flushPromises()
    expect(wrapper.find('[data-pending]').exists()).toBe(false)
    await type(wrapper, '새로 쓰는 중')

    resolve({ ...answered, id: 79, conversationId: 70 })
    await flushPromises()
    expect(wrapper.find('textarea').element.value).toBe('새로 쓰는 중')
    expect(wrapper.findAll('[data-question]')).toHaveLength(0)
    expect(wrapper.find('[data-conversation="70"]').text()).toContain('3턴')
  })

  it('AC15 대화가 20개를 넘으면 "대화 더 보기"로 다음 쪽을 뒤에 붙인다', async () => {
    const page1 = Array.from({ length: 20 }, (_, i) => ({
      conversationId: 100 - i,
      title: `대화 ${i}`,
      turns: 1,
      lastAskedAt: '2026-12-10T10:00:00',
    }))
    analysesApi.fetchConversations
      .mockResolvedValueOnce({ items: page1, page: 1, size: 20, total: 21 })
      .mockResolvedValueOnce({
        items: [
          { conversationId: 60, title: '옛 대화', turns: 1, lastAskedAt: '2026-12-09T09:00:00' },
        ],
        page: 2,
        size: 20,
        total: 21,
      })
    const wrapper = await mountPanel()

    await wrapper.find('[data-action="more-conversations"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchConversations).toHaveBeenLastCalledWith(
      42,
      { page: 2 },
      expect.anything(),
    )
    const rows = wrapper
      .findAll('[data-conversation]')
      .map((r) => r.attributes('data-conversation'))
    expect(rows).toHaveLength(21)
    expect(rows.at(-1)).toBe('60')
    expect(wrapper.find('[data-action="more-conversations"]').exists()).toBe(false)
  })

  it('AC14 답을 기다리는 대화는 지우지 않고 서버 문구를 보인다', async () => {
    analysesApi.deleteConversation.mockRejectedValue(
      apiError(409, { code: 'QA_409', message: '앞 질문의 답을 기다리는 중이에요' }),
    )
    const wrapper = await mountPanel({ conversationId: 70 })

    await wrapper.find('[data-action="delete-conversation"]').trigger('click')
    wrapper.findComponent({ name: 'ConfirmDialog' }).vm.$emit('confirm')
    await flushPromises()

    expect(wrapper.find('[data-error="ask"]').text()).toBe('앞 질문의 답을 기다리는 중이에요')
    expect(wrapper.find('[data-conversation="70"]').exists()).toBe(true)
    expect(wrapper.emitted('select-conversation')).toBeUndefined()
  })

  it('AC15 다른 대화를 부르는 중에 보이던 대화로 돌아오면 늦게 온 응답이 바꾸지 않는다 (Codex 리뷰)', async () => {
    const wrapper = await mountPanel({ conversationId: 70 })
    let resolveB
    analysesApi.fetchConversation.mockReturnValueOnce(new Promise((r) => (resolveB = r)))

    await wrapper.setProps({ conversationId: 80 })
    await wrapper.setProps({ conversationId: 70 })
    resolveB([{ ...answered, id: 81, conversationId: 80 }])
    await flushPromises()

    expect(wrapper.findAll('[data-question]').map((q) => q.attributes('data-question'))).toEqual([
      '70',
      '78',
    ])
    expect(wrapper.text()).not.toContain('불러오는 중')
  })

  it('AC15 아직 받지 않은 쪽의 대화에 이어 물으면 요약을 지어내지 않고 목록을 다시 받는다 (Codex 리뷰)', async () => {
    analysesApi.fetchConversation.mockResolvedValueOnce([
      { ...answered, id: 90, conversationId: 90 },
    ])
    analysesApi.askQuestion.mockResolvedValue({ ...answered, id: 91, conversationId: 90 })
    const wrapper = await mountPanel({ conversationId: 90 })

    await type(wrapper, '이어서')
    await submit(wrapper)

    expect(analysesApi.fetchConversations).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-conversation="90"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-question]')).toHaveLength(2)
  })

  it('AC15 대화를 지운 뒤 더 보기는 받은 개수로 쪽을 정해 건너뛰는 대화가 없다 (Codex 리뷰)', async () => {
    const page1 = Array.from({ length: 20 }, (_, i) => ({
      conversationId: 100 - i,
      title: `대화 ${i}`,
      turns: 1,
      lastAskedAt: '2026-12-10T10:00:00',
    }))
    analysesApi.fetchConversations
      .mockResolvedValueOnce({ items: page1, page: 1, size: 20, total: 22 })
      .mockResolvedValueOnce({
        items: [
          ...page1.slice(1),
          { conversationId: 80, title: '스물한째', turns: 1, lastAskedAt: '2026-12-09T10:00:00' },
        ],
        page: 1,
        size: 20,
        total: 21,
      })
    analysesApi.deleteConversation.mockResolvedValue(undefined)
    const wrapper = await mountPanel()

    await wrapper.findAll('[data-action="delete-conversation"]')[0].trigger('click')
    wrapper.findComponent({ name: 'ConfirmDialog' }).vm.$emit('confirm')
    await flushPromises()
    await wrapper.find('[data-action="more-conversations"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchConversations).toHaveBeenLastCalledWith(
      42,
      { page: 1 },
      expect.anything(),
    )
    expect(wrapper.findAll('[data-conversation]')).toHaveLength(20)
    expect(wrapper.find('[data-conversation="80"]').exists()).toBe(true)
  })

  it('AC15 대화를 불러오는 중에는 이전 대화를 숨기고 보내지 않는다 (Codex 리뷰)', async () => {
    const wrapper = await mountPanel({ conversationId: 70 })
    let resolveB
    analysesApi.fetchConversation.mockReturnValueOnce(new Promise((r) => (resolveB = r)))
    await wrapper.setProps({ conversationId: 80 })
    await type(wrapper, '이어서')

    await submit(wrapper)
    expect(analysesApi.askQuestion).not.toHaveBeenCalled()
    expect(wrapper.find('[data-action="ask-question"]').attributes('disabled')).toBeDefined()
    expect(wrapper.findAll('[data-question]')).toHaveLength(0)

    resolveB([{ ...answered, id: 81, conversationId: 80 }])
    await flushPromises()
    expect(wrapper.find('[data-action="ask-question"]').attributes('disabled')).toBeUndefined()
    expect(wrapper.findAll('[data-question]').map((q) => q.attributes('data-question'))).toEqual([
      '81',
    ])
  })

  it('AC15 보내는 사이 다른 대화에 갔다 돌아오면 답을 받은 뒤 그 대화를 새로 부른다 (Codex 리뷰)', async () => {
    let resolveAsk
    analysesApi.askQuestion.mockReturnValue(new Promise((r) => (resolveAsk = r)))
    const wrapper = await mountPanel({ conversationId: 70 })
    await type(wrapper, '그럼 롤백은요?')
    await submit(wrapper)

    analysesApi.fetchConversation.mockResolvedValueOnce([])
    await wrapper.setProps({ conversationId: 80 })
    await flushPromises()
    let resolveA
    analysesApi.fetchConversation.mockReturnValueOnce(new Promise((r) => (resolveA = r)))
    await wrapper.setProps({ conversationId: 70 })
    const saved = { ...answered, id: 79, conversationId: 70 }
    analysesApi.fetchConversation.mockResolvedValueOnce([firstTurn, notFound, saved])

    resolveAsk(saved)
    await flushPromises()
    resolveA([firstTurn, notFound])
    await flushPromises()

    expect(analysesApi.fetchConversation).toHaveBeenCalledTimes(4)
    expect(wrapper.findAll('[data-question]').map((q) => q.attributes('data-question'))).toEqual([
      '70',
      '78',
      '79',
    ])
  })

  it('이슈453 보내는 사이 다른 대화에 갔다 돌아온 조회가 이미 답을 담았으면 같은 턴을 두 번 붙이지 않는다', async () => {
    let resolveAsk
    analysesApi.askQuestion.mockReturnValue(new Promise((r) => (resolveAsk = r)))
    const wrapper = await mountPanel({ conversationId: 70 })
    await type(wrapper, '그럼 롤백은요?')
    await submit(wrapper)

    analysesApi.fetchConversation.mockResolvedValueOnce([])
    await wrapper.setProps({ conversationId: 80 })
    await flushPromises()
    const saved = { ...answered, id: 79, conversationId: 70, createdAt: '2026-12-10T14:10:00' }
    // 서버가 답을 저장한 뒤 A 조회가 먼저 끝난다
    analysesApi.fetchConversation.mockResolvedValueOnce([firstTurn, notFound, saved])
    await wrapper.setProps({ conversationId: 70 })
    await flushPromises()
    analysesApi.fetchConversations.mockResolvedValueOnce({
      items: [{ ...threads[0], turns: 3, lastAskedAt: saved.createdAt }],
      page: 1,
      size: 20,
      total: 1,
    })
    await wrapper.vm.$.setupState.loadThreads()
    await flushPromises()
    // 보내는 사이 목록을 받았으므로 답을 받은 뒤 목록을 새로 받는다 (시각으로 짐작하지 않는다, Codex 리뷰)
    analysesApi.fetchConversations.mockResolvedValueOnce({
      items: [{ ...threads[0], turns: 3, lastAskedAt: saved.createdAt }],
      page: 1,
      size: 20,
      total: 1,
    })
    const listCalls = analysesApi.fetchConversations.mock.calls.length

    resolveAsk(saved)
    await flushPromises()
    expect(analysesApi.fetchConversations.mock.calls.length).toBe(listCalls + 1)

    expect(wrapper.findAll('[data-question]').map((q) => q.attributes('data-question'))).toEqual([
      '70',
      '78',
      '79',
    ])
    expect(wrapper.vm.$.setupState.threads[0].turns).toBe(3)
  })

  it('이슈453 보내기 전에 받은 목록에 같은 초의 앞 질문이 있어도 새 답은 센다 (Codex 리뷰)', async () => {
    const at = '2026-12-10T14:10:00'
    analysesApi.fetchConversations.mockResolvedValue({
      items: [{ ...threads[0], turns: 2, lastAskedAt: at }],
      page: 1,
      size: 20,
      total: 1,
    })
    const wrapper = await mountPanel({ conversationId: 70 })
    analysesApi.askQuestion.mockResolvedValueOnce({
      ...answered,
      id: 79,
      conversationId: 70,
      createdAt: at,
    })
    await type(wrapper, '같은 초 질문')
    await submit(wrapper)

    expect(wrapper.vm.$.setupState.threads[0].turns).toBe(3)
  })

  it('이슈453 같은 대화에 같은 초로 두 번 물어도 턴 수를 둘 다 센다', async () => {
    const wrapper = await mountPanel({ conversationId: 70 })
    const at = '2026-12-10T14:10:00'
    analysesApi.askQuestion.mockResolvedValueOnce({
      ...answered,
      id: 79,
      conversationId: 70,
      createdAt: at,
    })
    await type(wrapper, '첫 질문')
    await submit(wrapper)
    analysesApi.askQuestion.mockResolvedValueOnce({
      ...answered,
      id: 80,
      conversationId: 70,
      createdAt: at,
    })
    await type(wrapper, '둘째 질문')
    await submit(wrapper)

    expect(wrapper.vm.$.setupState.threads[0].turns).toBe(4)
  })

  it('AC15 대화를 못 불러왔으면 이어 묻지 않고 다시 시도할 수 있다 (Codex 리뷰)', async () => {
    analysesApi.fetchConversation.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    const wrapper = await mountPanel({ conversationId: 70 })
    await type(wrapper, '이어서')

    await submit(wrapper)
    expect(analysesApi.askQuestion).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('서버 오류')

    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-action="ask-question"]').attributes('disabled')).toBeUndefined()
  })

  it('AC30 found false는 회색 안내, 남은 횟수와 주인이 아니면 선정 파일 안내를 보인다', async () => {
    const wrapper = await mountPanel({ mine: false, conversationId: 70 })

    const answer = wrapper.find('[data-question="78"] [data-found]')
    expect(answer.attributes('data-found')).toBe('false')
    expect(answer.classes()).toContain('text-text-muted')
    expect(wrapper.find('[data-remaining="QA"]').text()).toContain('오늘 질문 18회 남음')
    expect(wrapper.find('[data-message="selected-only"]').text()).toBe(
      '공개된 선정 파일 안에서만 답해요.',
    )
    const mineWrapper = await mountPanel({ mine: true })
    expect(mineWrapper.find('[data-message="selected-only"]').exists()).toBe(false)
  })

  it('AC30 출처를 누르면 파일·줄로 알린다', async () => {
    analysesApi.askQuestion.mockResolvedValue(answered)
    const wrapper = await mountPanel()
    await type(wrapper, '질문')
    await submit(wrapper)

    const citation = wrapper.find('[data-action="open-citation"]')
    expect(citation.text()).toContain('L41-L55')
    await citation.trigger('click')
    expect(wrapper.emitted('select-file')).toEqual([[4120, '41-55']])
  })

  it('AC30 보내는 동안 버튼과 말풍선 자리는 "답을 찾는 중…"이고 다시 누를 수 없다', async () => {
    let resolve
    analysesApi.askQuestion.mockReturnValue(new Promise((r) => (resolve = r)))
    const wrapper = await mountPanel()
    await type(wrapper, '질문')

    await submit(wrapper)
    expect(wrapper.find('[data-action="ask-question"]').text()).toContain('답을 찾는 중…')
    expect(wrapper.find('[data-pending]').text()).toContain('답을 찾는 중…')
    await submit(wrapper)
    expect(analysesApi.askQuestion).toHaveBeenCalledTimes(1)

    resolve(answered)
    await flushPromises()
    expect(wrapper.find('[data-action="ask-question"]').text()).toContain('보내기')
    expect(wrapper.find('[data-pending]').exists()).toBe(false)
  })

  it('AC30 429·502는 입력창 아래에 안내하고 빈 질문은 보내지 않는다', async () => {
    const wrapper = await mountPanel()
    await wrapper.find('form').trigger('submit')
    expect(analysesApi.askQuestion).not.toHaveBeenCalled()

    analysesApi.askQuestion.mockRejectedValueOnce(
      apiError(502, { code: 'QA_502', message: '답을 만들지 못했어요. 횟수는 차감되지 않았어요' }),
    )
    await type(wrapper, '질문')
    await submit(wrapper)
    expect(wrapper.find('[data-error="ask"]').text()).toContain('횟수는 차감되지 않았어요')
    expect(wrapper.find('textarea').element.value).toBe('질문')

    analysesApi.askQuestion.mockRejectedValueOnce(
      apiError(429, { code: 'QA_429', message: '오늘 코드 질문 횟수(20회)를 모두 썼어요' }),
    )
    await submit(wrapper)
    expect(wrapper.find('[data-error="ask"]').text()).toContain('모두 썼어요')
  })

  it('AC30 응답 없이 끊기면(시간 초과·연결) 늦어진다고 알리고 목록·대화를 다시 불러온다', async () => {
    const wrapper = await mountPanel({ conversationId: 70 })
    expect(analysesApi.fetchConversations).toHaveBeenCalledTimes(1)
    expect(analysesApi.fetchConversation).toHaveBeenCalledTimes(1)
    analysesApi.askQuestion.mockRejectedValueOnce(
      Object.assign(new Error('timeout of 180000ms exceeded'), { code: 'ECONNABORTED' }),
    )

    await type(wrapper, '질문')
    await submit(wrapper)

    expect(wrapper.find('[data-error="ask"]').text()).toContain('답이 늦어지고 있어요')
    expect(analysesApi.fetchConversations).toHaveBeenCalledTimes(2)
    expect(analysesApi.fetchConversation).toHaveBeenCalledTimes(2)
    expect(wrapper.find('textarea').element.value).toBe('질문')
  })

  it('AC31 미리 정한 질문 버튼은 입력창만 채우고 보낼 때 presetKey가 간다', async () => {
    analysesApi.askQuestion.mockResolvedValue({ ...answered, presetKey: 'storage' })
    const wrapper = await mountPanel()

    const presets = wrapper.findAll('[data-preset]')
    expect(presets.map((p) => p.text())).toEqual([
      '이 프로젝트는 어디서 시작하나요?',
      '데이터는 어디에 저장되나요?',
      '오류는 어떻게 처리하나요?',
    ])
    await wrapper.find('[data-preset="storage"]').trigger('click')
    expect(wrapper.find('textarea').element.value).toBe('데이터는 어디에 저장되나요?')
    expect(analysesApi.askQuestion).not.toHaveBeenCalled()

    await submit(wrapper)
    expect(analysesApi.askQuestion).toHaveBeenCalledWith(42, {
      question: '데이터는 어디에 저장되나요?',
      presetKey: 'storage',
    })
  })

  it('AC32 붙인 파일·줄 범위를 칩으로 보이고 보낼 때 함께 보내며 ✕로 뺀다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue({
      id: 4120,
      path: 'src/order/OrderService.java',
    })
    analysesApi.askQuestion.mockResolvedValue(answered)
    const wrapper = await mountPanel({ attach: { fileId: 4120, startLine: 12, endLine: 30 } })

    expect(wrapper.find('[data-attach]').text()).toContain('src/order/OrderService.java:L12-L30')
    await type(wrapper, '이 부분은 왜 이렇게 했나요?')
    await submit(wrapper)
    expect(analysesApi.askQuestion).toHaveBeenCalledWith(42, {
      question: '이 부분은 왜 이렇게 했나요?',
      presetKey: null,
      fileId: 4120,
      startLine: 12,
      endLine: 30,
    })

    await wrapper.find('[data-action="clear-attach"]').trigger('click')
    expect(wrapper.emitted('clear-attach')).toHaveLength(1)
  })

  it('UC-5 AC15 보내지 않은 질문이 있으면 다른 화면으로 갈 때 묻고, 같은 화면 쿼리 이동은 묻지 않는다', async () => {
    const wrapper = await mountPanel()
    await type(wrapper, '트랜잭션은 어디서?')
    await router.push('/analyses/42?tab=files')
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42?tab=files')

    router.push('/dashboard')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42')
    wrapper.unmount()
  })

  it('UC-5 AC12 질문 검색에 Google Gemini를 쓴다고 적혀 있다', async () => {
    const wrapper = await mountPanel()
    expect(wrapper.find('[data-role="embedding-notice"]').text()).toContain('Google Gemini')
    // UX-7 AC27: 입문자에게 낯선 "임베딩"은 쓰지 않는다
    expect(wrapper.find('[data-role="embedding-notice"]').text()).not.toContain('임베딩')
  })

  it('FR-1c AC37 서랍 맥락이면 방 칩(고정)과 고른 것 칩을 보이고 room·context를 보내며 칩마다 ✕로 그 맥락만 뺀다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue({ id: 9, path: 'src/auth/AuthService.java' })
    analysesApi.askQuestion.mockResolvedValue(answered)
    const context = { room: 'MAP', fileId: 9, startLine: 42, endLine: 60, nodeId: 'module:auth' }
    const wrapper = await mountPanel({ context })

    expect(wrapper.find('[data-room]').text()).toBe('지도')
    expect(wrapper.find('[data-context]').text()).toContain('질문에 함께 보내요')
    expect(wrapper.find('[data-context-chip="file"]').text()).toContain('AuthService.java:L42-L60')
    expect(wrapper.find('[data-context-chip="node"]').text()).toContain('module:auth')
    await type(wrapper, '여기서 무엇을 검사하나요?')
    await submit(wrapper)
    expect(analysesApi.askQuestion).toHaveBeenLastCalledWith(42, {
      question: '여기서 무엇을 검사하나요?',
      presetKey: null,
      room: 'MAP',
      context,
    })

    await wrapper.find('[data-action="clear-context-file"]').trigger('click')
    expect(wrapper.find('[data-context-chip="file"]').exists()).toBe(false)
    expect(wrapper.find('[data-context-chip="node"]').exists()).toBe(true)
    await type(wrapper, '그럼 전체 구조는요?')
    await submit(wrapper)
    expect(analysesApi.askQuestion.mock.lastCall[1].context).toEqual({
      room: 'MAP',
      nodeId: 'module:auth',
    })

    // 같은 내용의 맥락 객체를 새로 넘겨도 뺀 칩은 그대로 빠져 있다 (리뷰)
    await wrapper.setProps({ context: { ...context } })
    await flushPromises()
    expect(wrapper.find('[data-context-chip="file"]').exists()).toBe(false)

    // 서랍이 새 맥락을 넘기면 뺀 칩이 다시 붙는다
    await wrapper.setProps({
      context: { room: 'LEARN', fileId: 9, flowUnitId: 3, stepOrder: 2, quizQuestionId: 5 },
    })
    await flushPromises()
    expect(wrapper.find('[data-room]').text()).toBe('배우기')
    expect(wrapper.find('[data-context-chip="file"]').exists()).toBe(true)
    expect(wrapper.find('[data-context-chip="flow"]').text()).toContain('흐름 2단계')
    expect(wrapper.find('[data-context-chip="quiz"]').text()).toContain('푸는 문항')

    // 서랍에 연 카드도 칩이고 ✕로 빼면 conceptId를 보내지 않는다 (리뷰)
    await wrapper.setProps({ context: { room: 'MAP', conceptId: 15 } })
    await flushPromises()
    await wrapper.find('[data-action="clear-context-card"]').trigger('click')
    await type(wrapper, '카드 없이 물을게요')
    await submit(wrapper)
    expect(analysesApi.askQuestion.mock.lastCall[1].context).toEqual({ room: 'MAP' })
  })

  it('FR-1c AC37 파일 맥락 칩을 빼면 같은 파일의 붙인 파일·줄도 보내지 않고, 주소에서 줄만 지워져도 뺀 채다 (Codex)', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue({ id: 9, path: 'src/auth/AuthService.java' })
    analysesApi.askQuestion.mockResolvedValue(answered)
    // 지도 방 파일 보기: 서랍이 같은 파일을 attach와 context 양쪽으로 넘긴다
    const wrapper = await mountPanel({
      attach: { fileId: 9, startLine: 42, endLine: 60 },
      context: { room: 'MAP', fileId: 9, startLine: 42, endLine: 60, nodeId: 'module:auth' },
    })
    // UX-17 AC36: 같은 파일을 가리키는 칩 두 개를 하나로 합쳤다 (붙인 파일 칩만 보인다)
    expect(wrapper.find('[data-attach]').exists()).toBe(true)
    expect(wrapper.find('[data-context-chip="file"]').exists()).toBe(false)

    await wrapper.find('[data-action="clear-attach"]').trigger('click')
    expect(wrapper.emitted('clear-attach')).toHaveLength(1)
    expect(wrapper.find('[data-context-chip="file"]').exists()).toBe(false)
    expect(wrapper.find('[data-attach]').exists()).toBe(false)
    // 부모가 clear-attach를 처리하기 전에 보내도 파일은 어느 길로도 가지 않는다
    await type(wrapper, '파일 없이 물을게요')
    await submit(wrapper)
    expect(analysesApi.askQuestion).toHaveBeenLastCalledWith(42, {
      question: '파일 없이 물을게요',
      presetKey: null,
      room: 'MAP',
      context: { room: 'MAP', nodeId: 'module:auth' },
    })

    // 부모(RoomLayout)가 주소의 lines만 지우고 file은 남긴다 → 맥락 내용이 바뀌어도 파일은 뺀 채, 다른 칩도 그대로
    await wrapper.find('[data-action="clear-context-node"]').trigger('click')
    await wrapper.setProps({
      attach: null,
      context: { room: 'MAP', fileId: 9, startLine: null, endLine: null, nodeId: 'module:auth' },
    })
    await flushPromises()
    expect(wrapper.find('[data-context-chip="file"]').exists()).toBe(false)
    expect(wrapper.find('[data-context-chip="node"]').exists()).toBe(false)
    await type(wrapper, '여전히 파일 없이')
    await submit(wrapper)
    expect(analysesApi.askQuestion.mock.lastCall[1]).toEqual({
      question: '여전히 파일 없이',
      presetKey: null,
      room: 'MAP',
      context: { room: 'MAP' },
    })

    // 같은 파일에서 줄을 새로 고르면 다시 붙는다
    await wrapper.setProps({
      context: { room: 'MAP', fileId: 9, startLine: 5, endLine: 9, nodeId: 'module:auth' },
    })
    await flushPromises()
    expect(wrapper.find('[data-context-chip="file"]').text()).toContain('AuthService.java:L5-L9')
    expect(wrapper.find('[data-context-chip="node"]').exists()).toBe(false)

    // 다시 빼고 줄이 지워진 뒤 처음과 같은 줄(42-60)을 다시 골라도 붙는다 (새로 고른 것)
    await wrapper.find('[data-action="clear-context-file"]').trigger('click')
    await wrapper.setProps({
      context: { room: 'MAP', fileId: 9, startLine: null, endLine: null, nodeId: 'module:auth' },
    })
    await flushPromises()
    expect(wrapper.find('[data-context-chip="file"]').exists()).toBe(false)
    await wrapper.setProps({
      context: { room: 'MAP', fileId: 9, startLine: 42, endLine: 60, nodeId: 'module:auth' },
    })
    await flushPromises()
    expect(wrapper.find('[data-context-chip="file"]').text()).toContain('AuthService.java:L42-L60')
  })

  it('FR-1c AC37 붙인 줄 범위 칩의 ✕를 누르면 맥락의 같은 파일도 보내지 않는다 (Codex)', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue({ id: 9, path: 'src/auth/AuthService.java' })
    analysesApi.askQuestion.mockResolvedValue(answered)
    const wrapper = await mountPanel({
      attach: { fileId: 9, startLine: 42, endLine: 60 },
      context: { room: 'MAP', fileId: 9, startLine: 42, endLine: 60 },
    })

    await wrapper.find('[data-action="clear-attach"]').trigger('click')
    expect(wrapper.emitted('clear-attach')).toHaveLength(1)
    expect(wrapper.find('[data-context-chip="file"]').exists()).toBe(false)
    expect(wrapper.find('[data-attach]').exists()).toBe(false)
    // 부모가 lines만 지운다: file은 주소에 남아 맥락에 fileId가 계속 온다
    await wrapper.setProps({
      attach: null,
      context: { room: 'MAP', fileId: 9, startLine: null, endLine: null },
    })
    await flushPromises()
    expect(wrapper.find('[data-context-chip="file"]').exists()).toBe(false)
    await type(wrapper, '전체 구조는요?')
    await submit(wrapper)
    expect(analysesApi.askQuestion).toHaveBeenLastCalledWith(42, {
      question: '전체 구조는요?',
      presetKey: null,
      room: 'MAP',
      context: { room: 'MAP' },
    })

    // 다른 파일을 골랐다가 돌아오면 다시 붙는다 (이 파일을 다시 고를 때까지만 뺀다)
    await wrapper.setProps({ context: { room: 'MAP', fileId: 10, startLine: null, endLine: null } })
    await flushPromises()
    expect(wrapper.find('[data-context-chip="file"]').exists()).toBe(true)
    await wrapper.setProps({ context: { room: 'MAP', fileId: 9, startLine: null, endLine: null } })
    await flushPromises()
    expect(wrapper.find('[data-context-chip="file"]').exists()).toBe(true)
    await type(wrapper, '이 파일은요?')
    await submit(wrapper)
    expect(analysesApi.askQuestion.mock.lastCall[1].context).toEqual({
      room: 'MAP',
      fileId: 9,
      startLine: null,
      endLine: null,
    })
  })

  it('AC32 맥락에 없는 파일을 붙였으면 맥락 파일 칩을 빼도 붙인 파일은 그대로 보낸다 (Codex)', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue({
      id: 4120,
      path: 'src/order/OrderService.java',
    })
    analysesApi.askQuestion.mockResolvedValue(answered)
    const wrapper = await mountPanel({
      attach: { fileId: 4120, startLine: 12, endLine: 30 },
      context: { room: 'MAP', fileId: 9, startLine: null, endLine: null },
    })

    await wrapper.find('[data-action="clear-context-file"]').trigger('click')
    expect(wrapper.emitted('clear-attach')).toBeUndefined()
    expect(wrapper.find('[data-attach]').exists()).toBe(true)
    await type(wrapper, '이 줄은요?')
    await submit(wrapper)
    expect(analysesApi.askQuestion).toHaveBeenLastCalledWith(42, {
      question: '이 줄은요?',
      presetKey: null,
      fileId: 4120,
      startLine: 12,
      endLine: 30,
      room: 'MAP',
      context: { room: 'MAP' },
    })
  })

  it('FR-1c AC33 문항을 풀며 배우기 방에서 물은 답(코치)에만 "힌트 모드 — 정답 대신 되물어요" 이름표가 붙는다', async () => {
    analysesApi.fetchConversation.mockResolvedValue([
      {
        ...answered,
        conversationId: 70,
        room: 'LEARN',
        context: { room: 'LEARN', quizQuestionId: 5 },
      },
      // 배우기 방이어도 문항 없이 물었으면(BE가 코치로 답하지 않으면 문항을 빼고 저장) 이름표 없음 (리뷰)
      {
        ...answered,
        id: 80,
        conversationId: 70,
        room: 'LEARN',
        context: { room: 'LEARN', flowUnitId: 3 },
      },
      { ...notFound, id: 79, conversationId: 70, room: 'MAP' },
    ])
    const wrapper = await mountPanel({ conversationId: 70 })

    const badges = wrapper.findAll('[data-badge="hint-mode"]')
    expect(badges).toHaveLength(1)
    expect(badges[0].text()).toBe('힌트 모드 — 정답 대신 되물어요')
  })

  it('FR-1c AC29 출처는 종류별로: 코드만 번호, 카드는 카드 화면 링크, NCS·기록은 이름표', async () => {
    analysesApi.fetchConversation.mockResolvedValue([
      {
        ...answered,
        conversationId: 70,
        citations: [
          { ...answered.citations[0], kind: 'CODE' },
          { kind: 'CARD', conceptId: 15, ref: '트랜잭션' },
          { kind: 'NCS', ref: '데이터베이스 구현' },
          { kind: 'RECORD', ref: '내 학습 기록: 틀린 문항 1개' },
        ],
      },
    ])
    const wrapper = await mountPanel({ conversationId: 70 })

    const code = wrapper.findAll('[data-action="open-citation"]')
    expect(code).toHaveLength(1)
    expect(code[0].text()).toContain('[1]')
    expect(wrapper.find('[data-kind="CARD"] a').attributes('href')).toBe('/concepts/15')
    expect(wrapper.find('[data-kind="NCS"]').text()).toBe('NCS · 데이터베이스 구현')
    expect(wrapper.find('[data-kind="RECORD"]').text()).toContain('틀린 문항 1개')
  })

  it('FR-1c AC35·AC36 카드 출처가 있으면 복습에 넣고, 카드 내 메모 뒤에 질문·답 요약을 붙인다', async () => {
    analysesApi.fetchConversation.mockResolvedValue([
      {
        ...answered,
        conversationId: 70,
        citations: [{ kind: 'CARD', conceptId: 15, ref: '트랜잭션' }],
      },
    ])
    reviewPlansApi.bulkAddReviewPlans.mockResolvedValue({
      results: [{ conceptId: 15, action: 'ADDED', planDate: '2026-12-22' }],
    })
    conceptsApi.fetchConceptNote.mockResolvedValue({ content: '내 메모', updatedAt: null })
    conceptsApi.saveConceptNote.mockResolvedValue({ content: 'x', updatedAt: 'y' })
    const wrapper = await mountPanel({ conversationId: 70 })

    await wrapper.find('[data-action="add-review"]').trigger('click')
    await flushPromises()
    expect(reviewPlansApi.bulkAddReviewPlans).toHaveBeenCalledWith([15])
    expect(wrapper.text()).toContain('복습에 1장 넣었어요.')

    await wrapper.find('[data-action="save-note"]').trigger('click')
    await flushPromises()
    const [id, content] = conceptsApi.saveConceptNote.mock.lastCall
    expect(id).toBe(15)
    expect(
      content.startsWith('내 메모\n\n[AI에게 물은 것] 주문 저장은 어디서 트랜잭션을 거나요?'),
    ).toBe(true)
    expect(wrapper.text()).toContain('카드 내 메모에 저장했어요.')
  })

  it('FR-1c AC35·AC36 이미 있거나 공개 전인 카드는 따로 알리고, 메모가 2000자를 넘으면 자르지 않고 알린다 (계약 검사)', async () => {
    analysesApi.fetchConversation.mockResolvedValue([
      {
        ...answered,
        conversationId: 70,
        citations: [
          { kind: 'CARD', conceptId: 15, ref: '트랜잭션' },
          { kind: 'CARD', conceptId: 16, ref: '격리 수준' },
        ],
      },
    ])
    reviewPlansApi.bulkAddReviewPlans.mockResolvedValue({
      results: [
        { conceptId: 15, action: 'ALREADY_PLANNED', planDate: null },
        { conceptId: 16, action: 'NOT_PUBLISHED', planDate: null },
      ],
    })
    conceptsApi.fetchConceptNote.mockImplementation(async (id) => ({
      content: id === 15 ? 'x'.repeat(1990) : null,
      updatedAt: null,
    }))
    conceptsApi.saveConceptNote.mockResolvedValue({ content: 'x', updatedAt: 'y' })
    const wrapper = await mountPanel({ conversationId: 70 })

    await wrapper.find('[data-action="add-review"]').trigger('click')
    await flushPromises()
    expect(wrapper.text()).toContain('1장은 이미 복습 계획에 있어요.')
    expect(wrapper.text()).toContain('1장은 아직 공개 전이라 넣지 못했어요.')

    await wrapper.find('[data-action="save-note"]').trigger('click')
    await flushPromises()
    expect(conceptsApi.saveConceptNote).toHaveBeenCalledTimes(1)
    expect(conceptsApi.saveConceptNote.mock.lastCall[0]).toBe(16)
    expect(wrapper.text()).toContain('1장은 메모가 2000자를 넘어 저장하지 못했어요.')
  })
  it('FR-1c AC36 같은 카드를 두 답에서 연달아 저장해도 앞 요약이 사라지지 않게 차례로 붙인다 (Codex 리뷰)', async () => {
    let stored = '내 메모'
    conceptsApi.fetchConceptNote.mockImplementation(async () => ({
      content: stored,
      updatedAt: null,
    }))
    conceptsApi.saveConceptNote.mockImplementation(async (id, content) => {
      await new Promise((resolve) => setTimeout(resolve, 5))
      stored = content
      return { content, updatedAt: 'y' }
    })
    const testRouter = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/:p(.*)*', component: { template: '<div />' } }],
    })
    const turn = (question) => ({
      ...answered,
      question,
      citations: [{ kind: 'CARD', conceptId: 15, ref: '트랜잭션' }],
    })
    const a = mount(CodeQaCitations, {
      props: { turn: turn('첫 질문') },
      global: { plugins: [testRouter] },
    })
    const b = mount(CodeQaCitations, {
      props: { turn: turn('둘째 질문') },
      global: { plugins: [testRouter] },
    })

    await Promise.all([
      a.find('[data-action="save-note"]').trigger('click'),
      b.find('[data-action="save-note"]').trigger('click'),
    ])
    await vi.waitFor(() => expect(conceptsApi.saveConceptNote).toHaveBeenCalledTimes(2))
    await vi.waitFor(() => expect(stored).toContain('둘째 질문'))
    expect(stored).toContain('[AI에게 물은 것] 첫 질문')
    expect(stored.startsWith('내 메모')).toBe(true)
  })
})

describe('CodeQaPanel 읽는 칸·쓰는 칸 (UX-17 AC36)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    fetchAiUsage.mockResolvedValue(usage())
    analysesApi.fetchConversations.mockResolvedValue({
      items: threads,
      page: 1,
      size: 20,
      total: 1,
    })
    analysesApi.fetchConversation.mockResolvedValue([firstTurn, notFound])
  })

  it('UX-17 AC36 대화는 혼자 스크롤되는 읽는 칸에, 입력은 그 밖의 쓰는 칸에 있다', async () => {
    const wrapper = await mountPanel({ conversationId: 70 })
    const reading = wrapper.get('[data-role="qa-reading"]')
    const writing = wrapper.get('[data-role="qa-writing"]')

    expect(reading.classes()).toContain('overflow-y-auto')
    expect(reading.findAll('[data-question]')).toHaveLength(2)
    expect(reading.find('textarea').exists()).toBe(false)
    expect(writing.find('textarea[name="question"]').exists()).toBe(true)
    expect(writing.find('[data-remaining="QA"]').exists()).toBe(true)
  })

  it('UX-17 AC36 추천 질문은 빈 화면에만 바로 보이고, 대화 중에는 한 번 접어 둔다', async () => {
    const empty = await mountPanel()
    expect(empty.findAll('[data-empty="turns"] [data-preset]')).toHaveLength(3)
    expect(empty.find('[data-role="more-presets"]').exists()).toBe(false)

    const wrapper = await mountPanel({ conversationId: 70 })
    expect(wrapper.findAll('[data-preset]')).toHaveLength(0)
    await wrapper.get('[data-role="more-presets"] button').trigger('click')
    expect(wrapper.findAll('[data-preset]')).toHaveLength(3)
    await wrapper.get('[data-preset="errors"]').trigger('click')
    expect(wrapper.get('textarea').element.value).toBe('오류는 어떻게 처리하나요?')
    expect(analysesApi.askQuestion).not.toHaveBeenCalled()
  })

  it('UX-17 AC36 근거는 답 아래 한 묶음이고, 출처가 없으면 묶음도 없다', async () => {
    analysesApi.fetchConversation.mockResolvedValue([{ ...answered, conversationId: 70 }, notFound])
    const wrapper = await mountPanel({ conversationId: 70 })

    const sources = wrapper.get('[data-question="77"] [data-role="answer-sources"]')
    expect(sources.get('h3').text()).toBe('근거')
    expect(sources.findAll('[data-action="open-citation"]')).toHaveLength(1)
    expect(wrapper.find('[data-question="78"] [data-role="answer-sources"]').exists()).toBe(false)
  })

  it('UX-17 AC36 답 본문의 [1]을 누르면 그 근거 줄을 연다', async () => {
    analysesApi.fetchConversation.mockResolvedValue([{ ...answered, conversationId: 70 }])
    const wrapper = await mountPanel({ conversationId: 70 })

    await wrapper.get('[data-action="open-inline-citation"]').trigger('click')
    expect(wrapper.emitted('select-file')).toEqual([[4120, '41-55']])
  })

  it('UX-17 AC36 기다리는 동안 무엇을 하는지 글로 알린다', async () => {
    analysesApi.askQuestion.mockReturnValue(new Promise(() => {}))
    const wrapper = await mountPanel()
    await type(wrapper, '질문')
    await submit(wrapper)

    expect(wrapper.get('[data-pending] [role="status"]').text()).toContain('근거로 답을 써요')
    expect(wrapper.find('[data-empty="turns"]').exists()).toBe(false)
  })

  it('UX-17 AC36 실패하면 이유 옆 "다시 보내기"로 같은 질문을 다시 보내고, 한도를 다 썼으면 버튼이 없다', async () => {
    const wrapper = await mountPanel()
    analysesApi.askQuestion.mockRejectedValueOnce(apiError(502, { code: 'QA_502', message: 'x' }))
    await wrapper.get('[data-preset="entry"]').trigger('click')
    await submit(wrapper)

    analysesApi.askQuestion.mockRejectedValueOnce(apiError(429, { code: 'QA_429', message: 'x' }))
    await wrapper.get('[data-action="resend-question"]').trigger('click')
    await flushPromises()
    expect(analysesApi.askQuestion).toHaveBeenCalledTimes(2)
    expect(analysesApi.askQuestion.mock.calls[1]).toEqual(analysesApi.askQuestion.mock.calls[0])
    expect(wrapper.get('[data-error="ask"]').text()).toContain('모두 썼어요')
    expect(wrapper.find('[data-action="resend-question"]').exists()).toBe(false)
  })

  it('UX-17 AC36 답을 기다리다 다른 대화로 옮겼으면 앞 대화의 실패에 "다시 보내기"를 붙이지 않는다', async () => {
    const wrapper = await mountPanel({ conversationId: 70 })
    let fail
    analysesApi.askQuestion.mockReturnValueOnce(new Promise((_, reject) => (fail = reject)))
    await type(wrapper, '질문')
    await submit(wrapper)
    await wrapper.setProps({ conversationId: 71 })
    fail(apiError(502, { code: 'QA_502', message: 'x' }))
    await flushPromises()
    expect(wrapper.get('[data-error="ask"]').text()).toContain('앞 대화')
    expect(wrapper.find('[data-action="resend-question"]').exists()).toBe(false)
  })

  it('UX-17 AC36 답이 늦어 끊겼으면 다시 보내기 대신 답이 왔는지 다시 본다 (횟수를 두 번 쓰지 않게)', async () => {
    const wrapper = await mountPanel({ conversationId: 70 })
    analysesApi.askQuestion.mockRejectedValueOnce(new Error('timeout'))
    await type(wrapper, '질문')
    await submit(wrapper)
    expect(wrapper.find('[data-action="resend-question"]').exists()).toBe(false)

    const saved = { ...answered, id: 79, conversationId: 70 }
    analysesApi.fetchConversation.mockResolvedValueOnce([firstTurn, notFound, saved])
    await wrapper.get('[data-action="check-answer"]').trigger('click')
    await flushPromises()
    expect(analysesApi.askQuestion).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-question="79"]').exists()).toBe(true)
    expect(wrapper.find('[data-error="ask"]').exists()).toBe(false)
  })

  it('UX-17 AC36 새 답이 오면 답의 시작이 보이게 스크롤하고, 질문이 길면 질문보다 답을 먼저 보인다', async () => {
    const tops = { 79: { turn: 900, answer: 960 }, 80: { turn: 900, answer: 1500 } }
    const rect = vi
      .spyOn(HTMLElement.prototype, 'getBoundingClientRect')
      .mockImplementation(function () {
        const id = this.closest('[data-question]')?.dataset.question
        const top = !tops[id] ? 0 : this.dataset.bubble ? tops[id].answer : tops[id].turn
        return { top, left: 0, right: 0, bottom: 0, width: 0, height: 0 }
      })
    const wrapper = await mountPanel({ conversationId: 70 })
    const box = wrapper.get('[data-role="qa-reading"]').element
    Object.defineProperty(box, 'clientHeight', { value: 400 })

    box.scrollTop = 0
    analysesApi.askQuestion.mockResolvedValueOnce({ ...answered, id: 79, conversationId: 70 })
    await type(wrapper, '짧은 질문')
    await submit(wrapper)
    expect(box.scrollTop).toBe(900 - 16)

    box.scrollTop = 0
    Object.defineProperty(box, 'scrollHeight', { value: 0, configurable: true })
    analysesApi.askQuestion.mockResolvedValueOnce({ ...answered, id: 80, conversationId: 70 })
    await type(wrapper, '긴 질문')
    await submit(wrapper)
    expect(box.scrollTop).toBe(1500 - 400 * 0.3 - 16)
    rect.mockRestore()
  })

  it('UX-17 AC36 쓰던 글이 있을 때 추천 질문을 누르면 되돌릴 수 있고, 추천 질문끼리 바꿀 때는 처음 쓰던 글을 지킨다', async () => {
    const wrapper = await mountPanel()
    await type(wrapper, '내가 쓰던 긴 질문')
    await wrapper.get('[data-preset="entry"]').trigger('click')
    await wrapper.get('[data-preset="storage"]').trigger('click')
    expect(wrapper.get('textarea').element.value).toBe('데이터는 어디에 저장되나요?')

    await wrapper.get('[data-action="restore-draft"]').trigger('click')
    expect(wrapper.get('textarea').element.value).toBe('내가 쓰던 긴 질문')
    expect(wrapper.find('[data-action="restore-draft"]').exists()).toBe(false)

    // 되돌린 글은 추천 질문이 아니다
    analysesApi.askQuestion.mockResolvedValue(answered)
    await submit(wrapper)
    expect(analysesApi.askQuestion.mock.lastCall[1]).toEqual({
      question: '내가 쓰던 긴 질문',
      presetKey: null,
    })
  })

  it('UX-17 AC36 빈 입력칸이거나 추천 질문을 고쳐 쓰기 시작했으면 되돌리기를 보이지 않는다', async () => {
    const wrapper = await mountPanel()
    await wrapper.get('[data-preset="entry"]').trigger('click')
    expect(wrapper.find('[data-action="restore-draft"]').exists()).toBe(false)

    await type(wrapper, '내 글')
    await wrapper.get('[data-preset="entry"]').trigger('click')
    expect(wrapper.find('[data-action="restore-draft"]').exists()).toBe(true)
    await type(wrapper, '이 프로젝트는 어디서 시작하나요? 자세히')
    expect(wrapper.find('[data-action="restore-draft"]').exists()).toBe(false)
  })

  it('UX-17 AC36 줄을 고르지 않은 파일은 칩에 파일 이름만 보인다 (Lnull이 붙던 것)', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue({ id: 9, path: 'src/auth/AuthService.java' })
    const wrapper = await mountPanel({ attach: { fileId: 9, startLine: null, endLine: null } })
    expect(wrapper.get('[data-attach]').text()).toBe('src/auth/AuthService.java')
  })
})

describe('CodeQaPanel 방 이동 (화면 점검 6)', () => {
  it('점검6 같은 분석의 다른 방으로는 묻지 않고, 다른 분석이나 다른 화면으로 가면 묻는다', async () => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    analysesApi.fetchQaConversations?.mockResolvedValue?.({ items: [], total: 0 })
    vi.mocked(fetchAiUsage).mockResolvedValue(usage())
    const Blank = { template: '<div />' }
    const rooms = createRouter({
      history: createMemoryHistory(),
      routes: [
        {
          path: '/analyses/:id(\\d+)',
          component: Blank,
          children: [
            { path: '', component: Blank },
            { path: 'map', component: Blank },
            { path: 'talk', component: Blank },
          ],
        },
        { path: '/analyses/:id(\\d+)/quiz', component: Blank },
      ],
    })
    await rooms.push('/analyses/42/map')
    const wrapper = mount(CodeQaPanel, {
      props: { analysisId: 42, mine: true, conversationId: null },
      global: { plugins: [rooms] },
    })
    await flushPromises()
    await type(wrapper, '트랜잭션은 어디서?')
    await rooms.push('/analyses/42/talk?drawer=ask')
    expect(rooms.currentRoute.value.path).toBe('/analyses/42/talk')
    expect(wrapper.get('textarea[name="question"]').element.value).toBe('트랜잭션은 어디서?')

    for (const to of ['/analyses/42/quiz', '/analyses/43/map']) {
      rooms.push(to)
      await flushPromises()
      expect(rooms.currentRoute.value.path).toBe('/analyses/42/talk')
    }
    wrapper.unmount()
  })
})
