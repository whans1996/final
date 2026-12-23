import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import PeerQuestionPanel from '@/components/team/PeerQuestionPanel.vue'
import * as teamsApi from '@/api/teams'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { notificationIcon } from '@/components/notification/notificationIcons'
import { Bell } from 'lucide-vue-next'

vi.mock('@/api/teams', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchPeerQuestions: vi.fn(),
  sendPeerQuestion: vi.fn(),
  answerPeerQuestion: vi.fn(),
  deletePeerQuestion: vi.fn(),
}))

enableAutoUnmount(afterEach)

const ME = { userId: 3, nickname: '동환' }
const V = { userId: 5, nickname: '준섭' }
const W = { userId: 7, nickname: '팀장' }

const question = (id, partial = {}) => ({
  id,
  from: V,
  to: ME,
  question: `질문 ${id}`,
  projectId: 12,
  path: 'backend/team',
  answer: null,
  answeredAt: null,
  createdAt: '2026-12-07T10:00:00+09:00',
  ...partial,
})

function mountPanel(props = {}) {
  return mount(PeerQuestionPanel, {
    props: { teamId: 12, members: [V, W], draft: null, ...props },
    attachTo: document.body,
  })
}

const dialog = () => document.body.querySelector('[role="dialog"]')

describe('PeerQuestionPanel 피어 질문 (WP-10 AC26)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC26 열면 받은 질문을 보이고, 보낸 질문으로 바꾸면 보낸 함을 불러온다', async () => {
    teamsApi.fetchPeerQuestions.mockResolvedValueOnce([question(1)])
    const wrapper = mountPanel()
    await flushPromises()

    expect(teamsApi.fetchPeerQuestions).toHaveBeenCalledWith(12, 'received', expect.anything())
    const row = wrapper.find('[data-question="1"]')
    expect(row.text()).toContain('질문 1')
    expect(row.text()).toContain('준섭')
    expect(row.find('[data-role="question-path"]').text()).toBe('backend/team/')
    expect(wrapper.find('[data-box="received"]').attributes('aria-pressed')).toBe('true')

    teamsApi.fetchPeerQuestions.mockResolvedValueOnce([
      question(2, { from: ME, to: V, answer: '이래서요' }),
      question(3, { from: ME, to: W }),
    ])
    await wrapper.find('[data-box="sent"]').trigger('click')
    await flushPromises()

    expect(teamsApi.fetchPeerQuestions).toHaveBeenLastCalledWith(12, 'sent', expect.anything())
    expect(wrapper.find('[data-question="2"] [data-role="answer"]').text()).toBe('이래서요')
    expect(wrapper.find('[data-question="3"] [data-role="no-answer"]').text()).toBe(
      '아직 답이 없어요',
    )
  })

  it('AC26 받은 질문에 답을 쓰면 글자 수를 세고, 저장하면 답과 "답 고치기"가 보인다', async () => {
    teamsApi.fetchPeerQuestions.mockResolvedValue([question(1)])
    teamsApi.answerPeerQuestion.mockResolvedValue(
      question(1, { answer: '동시 가입', answeredAt: '2026-12-07T11:00:00+09:00' }),
    )
    const wrapper = mountPanel()
    await flushPromises()

    await wrapper.find('[data-question="1"] [data-action="write-answer"]').trigger('click')
    const box = wrapper.find('[data-question="1"] textarea[name="answer"]')
    await box.setValue('동시 가입')
    expect(wrapper.find('[data-question="1"] [data-role="answer-count"]').text()).toBe('5/2000')
    await box.setValue('가'.repeat(2001))
    expect(
      wrapper.find('[data-question="1"] [data-action="save-answer"]').attributes('disabled'),
    ).toBeDefined()
    await box.setValue('동시 가입')
    await wrapper.find('[data-question="1"] [data-action="save-answer"]').trigger('click')
    await flushPromises()

    expect(teamsApi.answerPeerQuestion).toHaveBeenCalledWith(12, 1, '동시 가입')
    expect(wrapper.find('[data-question="1"] [data-role="answer"]').text()).toBe('동시 가입')
    expect(wrapper.find('[data-question="1"] [data-action="write-answer"]').text()).toBe(
      '답 고치기',
    )
    expect(wrapper.find('[data-question="1"] textarea').exists()).toBe(false)
  })

  it('이슈422 initialBox가 sent면 보낸 함으로 열고, 나중에 sent로 바뀌어도 보낸 함으로 옮긴다', async () => {
    teamsApi.fetchPeerQuestions.mockResolvedValue([])
    const wrapper = mountPanel({ initialBox: 'sent' })
    await flushPromises()
    expect(teamsApi.fetchPeerQuestions).toHaveBeenCalledWith(12, 'sent', expect.anything())
    expect(wrapper.find('[data-box="sent"]').attributes('aria-pressed')).toBe('true')

    const other = mountPanel()
    await flushPromises()
    await other.setProps({ initialBox: 'sent' })
    await flushPromises()
    expect(teamsApi.fetchPeerQuestions).toHaveBeenLastCalledWith(12, 'sent', expect.anything())
    expect(other.find('[data-box="sent"]').attributes('aria-pressed')).toBe('true')
  })

  it('이슈422 답을 저장하는 사이 다른 질문의 답을 쓰기 시작했으면 그 초안을 지우지 않는다', async () => {
    teamsApi.fetchPeerQuestions.mockResolvedValue([question(1), question(2)])
    let resolveSave
    teamsApi.answerPeerQuestion.mockReturnValue(new Promise((r) => (resolveSave = r)))
    const wrapper = mountPanel()
    await flushPromises()

    await wrapper.find('[data-question="1"] [data-action="write-answer"]').trigger('click')
    await wrapper.find('[data-question="1"] textarea[name="answer"]').setValue('첫 답')
    await wrapper.find('[data-question="1"] [data-action="save-answer"]').trigger('click')
    await wrapper.find('[data-question="2"] [data-action="write-answer"]').trigger('click')
    await wrapper.find('[data-question="2"] textarea[name="answer"]').setValue('쓰는 중')

    resolveSave(question(1, { answer: '첫 답', answeredAt: '2026-12-07T11:00:00+09:00' }))
    await flushPromises()

    expect(wrapper.find('[data-question="1"] [data-role="answer"]').text()).toBe('첫 답')
    expect(wrapper.find('[data-question="2"] textarea[name="answer"]').element.value).toBe(
      '쓰는 중',
    )
  })

  it('이슈422 리뷰 저장하는 사이 다른 질문으로 옮긴 뒤 앞 저장이 실패하면 그 오류를 옮긴 질문 아래에 보이지 않는다', async () => {
    teamsApi.fetchPeerQuestions.mockResolvedValue([question(1), question(2)])
    let rejectSave
    teamsApi.answerPeerQuestion.mockReturnValue(new Promise((_, r) => (rejectSave = r)))
    const wrapper = mountPanel()
    await flushPromises()

    await wrapper.find('[data-question="1"] [data-action="write-answer"]').trigger('click')
    await wrapper.find('[data-question="1"] textarea[name="answer"]').setValue('첫 답')
    await wrapper.find('[data-question="1"] [data-action="save-answer"]').trigger('click')
    await wrapper.find('[data-question="2"] [data-action="write-answer"]').trigger('click')

    rejectSave(apiError(403, { code: 'TEAM_020', message: '받은 사람만 답할 수 있어요.' }))
    await flushPromises()

    expect(wrapper.find('[data-question="2"] [role="alert"]').exists()).toBe(false)
  })

  it('AC26 답 저장에 실패하면 서버 메시지를 보이고 쓴 글은 그대로다', async () => {
    teamsApi.fetchPeerQuestions.mockResolvedValue([question(1)])
    teamsApi.answerPeerQuestion.mockRejectedValue(
      apiError(403, { code: 'TEAM_020', message: '받은 사람만 답할 수 있어요.' }),
    )
    const wrapper = mountPanel()
    await flushPromises()
    await wrapper.find('[data-question="1"] [data-action="write-answer"]').trigger('click')
    await wrapper.find('[data-question="1"] textarea[name="answer"]').setValue('답')
    await wrapper.find('[data-question="1"] [data-action="save-answer"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-question="1"] [role="alert"]').text()).toBe(
      '받은 사람만 답할 수 있어요.',
    )
    expect(wrapper.find('[data-question="1"] textarea').element.value).toBe('답')
  })

  it('AC26 보낸 질문은 확인 창을 거쳐 지우고 목록에서 뺀다', async () => {
    teamsApi.fetchPeerQuestions.mockResolvedValueOnce([])
    teamsApi.fetchPeerQuestions.mockResolvedValueOnce([question(2, { from: ME, to: V })])
    teamsApi.deletePeerQuestion.mockResolvedValue(undefined)
    const wrapper = mountPanel()
    await flushPromises()
    await wrapper.find('[data-box="sent"]').trigger('click')
    await flushPromises()

    await wrapper.find('[data-question="2"] [data-action="delete-question"]').trigger('click')
    await flushPromises()
    expect(dialog().textContent).toContain('질문 지우기')
    dialog().querySelector('[data-action="confirm"]').click()
    await flushPromises()

    expect(teamsApi.deletePeerQuestion).toHaveBeenCalledWith(12, 2)
    expect(wrapper.find('[data-question="2"]').exists()).toBe(false)
  })

  it('AC26 질문 보내기: draft로 받는 사람·폴더가 채워진 쓰기 창이 열리고, 보내면 보낸 함을 보인다', async () => {
    teamsApi.fetchPeerQuestions.mockResolvedValue([])
    teamsApi.sendPeerQuestion.mockResolvedValue({ id: 9, createdAt: 'x' })
    const wrapper = mountPanel({ draft: { toUserId: 7, projectId: 12, path: 'frontend/src' } })
    await flushPromises()

    const form = wrapper.find('[data-role="question-form"]')
    expect(form.find('select[name="toUserId"]').element.value).toBe('7')
    expect(form.find('[data-role="draft-path"]').text()).toBe('frontend/src/')
    await form.find('textarea[name="question"]').setValue('왜 이렇게 나눴나요?')
    expect(form.find('[data-role="question-count"]').text()).toBe('11/500')
    await form.find('form').trigger('submit')
    await flushPromises()

    expect(teamsApi.sendPeerQuestion).toHaveBeenCalledWith(12, {
      toUserId: 7,
      question: '왜 이렇게 나눴나요?',
      projectId: 12,
      path: 'frontend/src',
    })
    expect(wrapper.find('[data-role="question-form"]').exists()).toBe(false)
    expect(wrapper.find('[data-box="sent"]').attributes('aria-pressed')).toBe('true')
    expect(teamsApi.fetchPeerQuestions).toHaveBeenLastCalledWith(12, 'sent', expect.anything())
  })

  it('AC26 "질문 보내기"로 빈 쓰기 창을 열고, 서버 거절은 필드 아래에 보인다', async () => {
    teamsApi.fetchPeerQuestions.mockResolvedValue([])
    teamsApi.sendPeerQuestion.mockRejectedValue(
      apiError(409, { code: 'TEAM_019', message: '답을 기다리는 질문은 최대 10개입니다.' }),
    )
    const wrapper = mountPanel()
    await flushPromises()

    await wrapper.find('[data-action="new-question"]').trigger('click')
    const form = wrapper.find('[data-role="question-form"]')
    expect(form.find('select[name="toUserId"]').element.value).toBe('')
    expect(form.find('[data-action="send-question"]').attributes('disabled')).toBeDefined()
    await form.find('select[name="toUserId"]').setValue('5')
    await form.find('textarea[name="question"]').setValue('질문')
    await form.find('form').trigger('submit')
    await flushPromises()

    expect(teamsApi.sendPeerQuestion).toHaveBeenCalledWith(12, {
      toUserId: 5,
      question: '질문',
      projectId: null,
      path: null,
    })
    expect(wrapper.find('[data-role="question-form"] [role="alert"]').text()).toBe(
      '답을 기다리는 질문은 최대 10개입니다.',
    )
  })

  it('AC26 목록을 못 불러오면 메시지와 다시 시도', async () => {
    teamsApi.fetchPeerQuestions.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '잠시 후 다시 시도해 주세요.' }),
    )
    teamsApi.fetchPeerQuestions.mockResolvedValueOnce([question(1)])
    const wrapper = mountPanel()
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toContain('잠시 후 다시 시도해 주세요.')
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-question="1"]').exists()).toBe(true)
  })

  it('AC26 받은 질문이 없으면 빈 문구', async () => {
    teamsApi.fetchPeerQuestions.mockResolvedValue([])
    const wrapper = mountPanel()
    await flushPromises()

    expect(wrapper.text()).toContain('아직 받은 질문이 없어요')
  })

  it('AC21·AC23 알림 종류 PEER_QUESTION·PEER_ANSWER에 기본 종이 아닌 아이콘이 있다', () => {
    expect(notificationIcon('PEER_QUESTION')).not.toBe(Bell)
    expect(notificationIcon('PEER_ANSWER')).not.toBe(Bell)
  })
})

describe('PeerQuestionPanel 답 초안 (화면 점검 10)', () => {
  beforeEach(() => vi.resetAllMocks())

  it('점검10 다른 질문의 답하기로 옮겼다 돌아와도 쓰던 답이 남고, 취소하면 지운다', async () => {
    teamsApi.fetchPeerQuestions.mockResolvedValue([question(1), question(2, { answer: '지난 답' })])
    const wrapper = mountPanel()
    await flushPromises()
    const open = (id) =>
      wrapper.get(`[data-question="${id}"] [data-action="write-answer"]`).trigger('click')
    const box = (id) => wrapper.get(`[data-question="${id}"] textarea[name="answer"]`)

    await open(1)
    await box(1).setValue('쓰던 답')
    await open(2)
    expect(box(2).element.value).toBe('지난 답')
    await open(1)
    expect(box(1).element.value).toBe('쓰던 답')
    await wrapper.get('[data-action="cancel-answer"]').trigger('click')
    await open(1)
    expect(box(1).element.value).toBe('')
  })
})
