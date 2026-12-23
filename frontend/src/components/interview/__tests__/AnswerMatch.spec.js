import { describe, expect, it, vi, beforeEach } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import AnswerMatch from '@/components/interview/AnswerMatch.vue'
import * as reviewPlansApi from '@/api/reviewPlans'

vi.mock('@/api/reviewPlans', () => ({ bulkAddReviewPlans: vi.fn() }))

function router() {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div />' } },
      { path: '/analyses/:id', name: 'analysis-detail', component: { template: '<div />' } },
      { path: '/:rest(.*)*', component: { template: '<div />' } },
    ],
  })
}

const EVIDENCE = { fileId: 1201, path: 'src/todo/TodoService.java', startLine: 4, endLine: 5 }

function doneAnswer(overrides = {}) {
  return {
    id: 901,
    status: 'DONE',
    source: 'TEXT',
    feedback: { followUp: '5번째 줄 예외는요?', followUpEvidence: EVIDENCE },
    claims: [
      { text: '제목이 비면 예외', verdict: 'SUPPORTED', evidence: EVIDENCE, reason: '있어요' },
      { text: '캐시를 쓴다', verdict: 'NOT_FOUND', evidence: null, reason: '못 찾았어요' },
      { text: '트랜잭션을 건다', verdict: 'CONTRADICTED', evidence: null, reason: '없어요' },
    ],
    rubric: {
      evidence: 2.5,
      why: 3,
      tradeoff: 2,
      delivery: null,
      total: 50,
      whyTip: '왜를 보태요',
      tradeoffTip: null,
    },
    ...overrides,
  }
}

const QUESTION = { id: 301, concepts: [{ id: 12, name: '계층' }], flowUnitId: 7 }

async function mountMatch(props) {
  const r = router()
  r.push('/')
  await r.isReady()
  return mount(AnswerMatch, {
    props: { answer: doneAnswer(), question: QUESTION, analysisId: 42, ...props },
    global: { plugins: [r] },
  })
}

describe('AnswerMatch (FR-1e)', () => {
  beforeEach(() => vi.clearAllMocks())

  it('AC54 주장마다 근거 있음 파일:줄 링크 / 코드에서 못 찾음 / 코드와 다를 수 있음과 이유를 보인다', async () => {
    const wrapper = await mountMatch()
    const claims = wrapper.findAll('[data-claim]')
    expect(claims).toHaveLength(3)
    expect(claims[0].attributes('data-verdict')).toBe('SUPPORTED')
    expect(claims[0].find('[data-role="verdict"]').text()).toBe('근거 있음')
    const link = claims[0].find('a[data-evidence]')
    expect(link.attributes('href')).toContain('/analyses/42')
    expect(link.attributes('href')).toContain('file=1201')
    expect(link.attributes('href')).toContain('lines=4-5')
    // ui-verifier: 짧은 라벨만 보이고 전체 경로는 title로 (전에는 둘 다 이어 붙어 나왔다)
    expect(link.text()).not.toContain('/')
    expect(link.attributes('title')).toContain('/')
    expect(claims[1].find('[data-role="verdict"]').text()).toBe('코드에서 못 찾음')
    expect(claims[1].find('a[data-evidence]').exists()).toBe(false)
    expect(claims[2].find('[data-role="verdict"]').text()).toBe('코드와 다를 수 있음')
    expect(claims[2].text()).toContain('없어요')
  })

  it('AC54 분석 id가 없으면 근거를 파일:줄 글자로 보인다', async () => {
    const wrapper = await mountMatch({ analysisId: null })
    expect(wrapper.find('[data-role="evidence-text"]').text()).toBe(
      'src/todo/TodoService.java:L4-L5',
    )
  })

  it('AC56 항목 막대와 합계, 전달력은 음성 답일 때만 보인다', async () => {
    const wrapper = await mountMatch()
    expect(wrapper.find('[data-role="total"]').text()).toContain('50')
    const keys = wrapper.findAll('[data-rubric]').map((li) => li.attributes('data-rubric'))
    expect(keys).toEqual(['evidence', 'why', 'tradeoff'])
    expect(wrapper.find('[data-rubric="evidence"]').text()).toContain('2.5/5')
    expect(wrapper.find('[data-rubric="why"] [role="meter"]').attributes('aria-valuenow')).toBe('3')
    expect(wrapper.find('[data-rubric="why"] [data-role="rubric-tip"]').text()).toBe('왜를 보태요')

    const voice = await mountMatch({
      answer: doneAnswer({
        source: 'VOICE',
        rubric: { ...doneAnswer().rubric, delivery: 4 },
      }),
    })
    expect(voice.find('[data-rubric="delivery"]').text()).toContain('4/5')
  })

  it('AC57 꼬리 질문이 코드에서 나왔으면 그 근거 줄을 보인다', async () => {
    const wrapper = await mountMatch()
    const section = wrapper.find('[data-section="follow-up-evidence"]')
    expect(section.exists()).toBe(true)
    expect(section.find('a[data-evidence]').attributes('href')).toContain('lines=4-5')

    const plain = await mountMatch({
      answer: doneAnswer({ feedback: { followUp: '질문', followUpEvidence: null } }),
    })
    expect(plain.find('[data-section="follow-up-evidence"]').exists()).toBe(false)
  })

  it('AC64 합계 40점 미만이면 이 흐름 다시 배우기와 복습에 넣기를 보이고 넣으면 버튼이 바뀐다', async () => {
    const ok = await mountMatch()
    expect(ok.find('[data-section="stuck"]').exists()).toBe(false)

    reviewPlansApi.bulkAddReviewPlans.mockResolvedValue({})
    const wrapper = await mountMatch({
      answer: doneAnswer({ rubric: { ...doneAnswer().rubric, total: 39 } }),
    })
    const relearn = wrapper.find('[data-action="relearn"]')
    expect(relearn.attributes('href')).toBe('/analyses/42/learn/7')
    await wrapper.find('[data-action="add-review"]').trigger('click')
    await flushPromises()
    expect(reviewPlansApi.bulkAddReviewPlans).toHaveBeenCalledWith([12])
    expect(wrapper.find('[data-action="add-review"]').text()).toBe('복습에 넣었어요')
  })

  it('AC64 복습에 넣기가 실패하면 알리고, 읽기 전용이면 버튼이 없다', async () => {
    reviewPlansApi.bulkAddReviewPlans.mockRejectedValue(new Error('x'))
    const stuck = { rubric: { ...doneAnswer().rubric, total: 10 } }
    const wrapper = await mountMatch({ answer: doneAnswer(stuck) })
    await wrapper.find('[data-action="add-review"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-error="add-review"]').exists()).toBe(true)

    const readonly = await mountMatch({ answer: doneAnswer(stuck), readonly: true })
    expect(readonly.find('[data-section="stuck"]').exists()).toBe(false)
  })

  it('대조 결과가 없으면(옛 답·대조 실패) 아무것도 그리지 않는다', async () => {
    const wrapper = await mountMatch({ answer: doneAnswer({ claims: null, rubric: null }) })
    expect(wrapper.find('[data-section="answer-match"]').exists()).toBe(false)
  })
})
