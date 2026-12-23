import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import FileSelfExplain from '@/components/analysis/FileSelfExplain.vue'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')

// 팀이 직접 쓴 설명 글 (eval 데이터 금지)
const TEXT = 'TodoController는 /api/todos 요청을 받아 서비스에 넘기고 목록을 JSON으로 돌려준다.'

function done(partial = {}) {
  return {
    id: 9,
    fileId: 101,
    status: 'DONE',
    text: TEXT,
    citedLines: [{ startLine: 2, endLine: 3 }],
    result: {
      items: [
        {
          verdict: 'CORRECT',
          quote: '요청을 받아',
          comment: '맞게 짚었어요.',
          startLine: 2,
          endLine: 3,
        },
        {
          verdict: 'WRONG',
          quote: '목록을 JSON으로',
          comment: '목록이 아니라 한 건이에요.',
          startLine: 4,
          endLine: 4,
        },
        {
          verdict: 'MISSING',
          quote: null,
          comment: '검증이 빠졌어요.',
          startLine: null,
          endLine: null,
        },
      ],
      feedback: '검증 흐름도 써 보세요.',
    },
    errorCode: null,
    requestedAt: '2026-12-17T10:00:00+09:00',
    ...partial,
  }
}

async function mountBox(props = {}) {
  const wrapper = mount(FileSelfExplain, {
    props: { analysisId: 42, fileId: 101, lineCount: 10, highlight: null, ...props },
    global: { plugins: [createPinia()] },
  })
  await flushPromises()
  return wrapper
}

// 쓰던 글이 sessionStorage에 남으므로 테스트끼리 섞이지 않게 비운다
afterEach(() => sessionStorage.clear())

describe('FileSelfExplain (AX-1 AC35·AC36)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers()
  })
  afterEach(() => vi.useRealTimers())

  it('UX-2 줄 번호 칸은 옆 sm 버튼과 같은 높이(모바일 44px·640 이상 32px)·입력 선이다', async () => {
    analysesApi.fetchFileSelfExplanations.mockResolvedValue({ items: [] })
    const wrapper = await mountBox()

    for (const field of ['cite-start', 'cite-end']) {
      const classes = wrapper.get(`[data-field="${field}"]`).classes()
      expect(classes).toEqual(expect.arrayContaining(['min-h-11', 'sm:h-8', 'sm:min-h-0']))
      expect(classes).toContain('border-border-input')
    }
  })

  it('AC35 30자 미만이면 보내지 못하고, 근거 칩을 넣어 보내면 글·칩을 함께 보낸다', async () => {
    analysesApi.fetchFileSelfExplanations
      .mockResolvedValueOnce({ items: [] })
      .mockResolvedValue({ items: [done({ status: 'PENDING', result: null })] })
    analysesApi.requestFileSelfExplanation.mockResolvedValue({ id: 9, status: 'PENDING' })
    const wrapper = await mountBox({ highlight: { start: 2, end: 3 } })

    await wrapper.find('[data-field="self-explain-text"]').setValue('짧은 글')
    expect(wrapper.find('[data-action="send-self-explain"]').attributes('disabled')).toBeDefined()

    await wrapper.find('[data-field="self-explain-text"]').setValue(TEXT)
    await wrapper.find('[data-action="cite-highlight"]').trigger('click')
    await wrapper.find('[data-field="cite-start"]').setValue(5)
    await wrapper.find('[data-action="cite-lines"]').trigger('click')
    expect(wrapper.findAll('[data-chip="cited"]').map((c) => c.text())).toEqual([
      expect.stringContaining('2–3줄'),
      expect.stringContaining('5줄'),
    ])
    await wrapper.find('[data-form="self-explain"]').trigger('submit')
    await flushPromises()

    expect(analysesApi.requestFileSelfExplanation).toHaveBeenCalledWith(42, 101, {
      text: TEXT,
      citedLines: [
        { startLine: 2, endLine: 3 },
        { startLine: 5, endLine: 5 },
      ],
    })
    expect(wrapper.find('[data-state="pending"]').exists()).toBe(true)
  })

  it('AC35 파일 밖 줄이나 6개째 칩은 넣지 않고 안내한다', async () => {
    analysesApi.fetchFileSelfExplanations.mockResolvedValue({ items: [] })
    const wrapper = await mountBox()

    await wrapper.find('[data-field="cite-start"]').setValue(11)
    await wrapper.find('[data-action="cite-lines"]').trigger('click')
    expect(wrapper.find('[data-error="chip"]').text()).toContain('1~10줄')
    for (let i = 1; i <= 6; i++) {
      await wrapper.find('[data-field="cite-start"]').setValue(i)
      await wrapper.find('[data-action="cite-lines"]').trigger('click')
    }
    expect(wrapper.findAll('[data-chip="cited"]')).toHaveLength(5)
    expect(wrapper.find('[data-error="chip"]').text()).toContain('5개까지')
  })

  it('AC36 첨삭이 끝나면 빨간 펜·근거 줄·짚은 것 줄을 보이고 done을 낸다', async () => {
    analysesApi.fetchFileSelfExplanations
      .mockResolvedValueOnce({ items: [] })
      .mockResolvedValueOnce({ items: [done({ status: 'PENDING', result: null })] })
      .mockResolvedValueOnce({ items: [done()] })
    analysesApi.requestFileSelfExplanation.mockResolvedValue({ id: 9, status: 'PENDING' })
    const wrapper = await mountBox()

    await wrapper.find('[data-field="self-explain-text"]').setValue(TEXT)
    await wrapper.find('[data-form="self-explain"]').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-state="pending"]').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()

    expect(wrapper.find('[data-field="tally"]').text()).toBe('짚은 것 1 · 빠진 것 1 · 틀린 말 1')
    expect(wrapper.find('[data-mark="CORRECT"]').text()).toContain('요청을 받아')
    expect(wrapper.find('[data-mark="WRONG"]').text()).toContain('목록을 JSON으로')
    expect(wrapper.findAll('[data-evidence]')).toHaveLength(2)
    expect(wrapper.find('[data-field="feedback"]').text()).toBe('검증 흐름도 써 보세요.')
    expect(wrapper.emitted('done')).toHaveLength(1)

    await wrapper.find('[data-evidence="self-1"]').trigger('click')
    expect(wrapper.emitted('cite')[0]).toEqual([{ start: 4, end: 4 }])
  })

  it('AC36 처음 열 때 이미 DONE이면 결과만 보이고 done을 내지 않는다', async () => {
    analysesApi.fetchFileSelfExplanations.mockResolvedValue({ items: [done()] })
    const wrapper = await mountBox()

    expect(wrapper.find('[data-section="self-explain-result"]').exists()).toBe(true)
    expect(wrapper.emitted('done')).toBeUndefined()
  })

  const field = (wrapper) => wrapper.get('[data-field="self-explain-text"]')

  it('리뷰6 쓰던 글은 칸이 사라졌다 다시 생겨도 남고, 파일마다 따로 둔다', async () => {
    analysesApi.fetchFileSelfExplanations.mockResolvedValue({ items: [] })
    const first = await mountBox()
    await field(first).setValue('쓰던 설명')
    first.unmount()

    const wrapper = await mountBox()
    expect(field(wrapper).element.value).toBe('쓰던 설명')
    await wrapper.setProps({ fileId: 102 })
    expect(field(wrapper).element.value).toBe('')
    await field(wrapper).setValue('다른 파일 설명')
    await wrapper.setProps({ fileId: 101 })
    expect(field(wrapper).element.value).toBe('쓰던 설명')
  })

  it('리뷰6 보내면 초안을 지우고, 첨삭이 FAILED로 끝나면 보낸 글을 칸에 되돌린다', async () => {
    analysesApi.fetchFileSelfExplanations
      .mockResolvedValueOnce({ items: [] })
      .mockResolvedValueOnce({ items: [done({ status: 'PENDING', result: null })] })
      .mockResolvedValue({ items: [done({ status: 'FAILED', result: null })] })
    analysesApi.requestFileSelfExplanation.mockResolvedValue({ id: 9, status: 'PENDING' })
    const wrapper = await mountBox()
    await field(wrapper).setValue(TEXT)
    await wrapper.find('[data-form="self-explain"]').trigger('submit')
    await flushPromises()
    expect(field(wrapper).element.value).toBe('')
    expect(sessionStorage).toHaveLength(0)

    await vi.advanceTimersByTimeAsync(2000)
    expect(wrapper.find('[data-state="failed"]').exists()).toBe(true)
    expect(field(wrapper).element.value).toBe(TEXT)
  })

  it('리뷰6 보내는 사이 다른 파일로 옮기면 보낸 파일의 초안만 지우고 새 파일의 글과 상태는 그대로다', async () => {
    analysesApi.fetchFileSelfExplanations.mockResolvedValue({ items: [] })
    let accept
    analysesApi.requestFileSelfExplanation.mockReturnValue(new Promise((r) => (accept = r)))
    const wrapper = await mountBox()
    await field(wrapper).setValue(TEXT)
    await wrapper.find('[data-form="self-explain"]').trigger('submit')
    await wrapper.setProps({ fileId: 102 })
    await field(wrapper).setValue('둘째 파일 글')
    accept({ id: 9, status: 'PENDING' })
    await flushPromises()

    expect(field(wrapper).element.value).toBe('둘째 파일 글')
    expect(wrapper.find('[data-state="pending"]').exists()).toBe(false)
    await wrapper.setProps({ fileId: 101 })
    expect(field(wrapper).element.value).toBe('')
  })

  it('리뷰14 첨삭 중 조회가 실패해도 이어서 확인하고, 5번 이어서 실패하면 멈춰 다시 확인을 보인다', async () => {
    const waiting = { items: [done({ status: 'PENDING', result: null })] }
    analysesApi.fetchFileSelfExplanations
      .mockResolvedValueOnce(waiting)
      .mockRejectedValueOnce(new Error('network'))
      .mockResolvedValueOnce(waiting)
      .mockRejectedValue(new Error('network'))
    const wrapper = await mountBox()
    await vi.advanceTimersByTimeAsync(4000)
    expect(analysesApi.fetchFileSelfExplanations).toHaveBeenCalledTimes(3)
    expect(wrapper.find('[data-error="poll"]').exists()).toBe(false)

    await vi.advanceTimersByTimeAsync(30_000)
    expect(analysesApi.fetchFileSelfExplanations).toHaveBeenCalledTimes(8)
    expect(wrapper.find('[data-error="poll"]').exists()).toBe(true)
    analysesApi.fetchFileSelfExplanations.mockResolvedValue({ items: [done()] })
    await wrapper.get('[data-action="retry-poll"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-section="self-explain-result"]').exists()).toBe(true)
    expect(wrapper.find('[data-error="poll"]').exists()).toBe(false)
  })

  it('AC39 한도를 넘으면 서버 안내를 보인다', async () => {
    analysesApi.fetchFileSelfExplanations.mockResolvedValue({ items: [] })
    analysesApi.requestFileSelfExplanation.mockRejectedValue(
      apiError(429, {
        code: 'CONCEPT_004',
        message: '오늘 설명 피드백 횟수(20회)를 모두 썼습니다.',
      }),
    )
    const wrapper = await mountBox()

    await wrapper.find('[data-field="self-explain-text"]').setValue(TEXT)
    await wrapper.find('[data-form="self-explain"]').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-error="self-explain"]').text()).toContain('20회')
  })
})

describe('FileSelfExplain 줄 범위 라벨 (AU-1 AC32)', () => {
  it('AC32 줄 범위 칸에 "시작 줄"·"끝 줄" 라벨이 보이고 근거 버튼에 툴팁이 있다', async () => {
    const wrapper = await mountBox()
    const start = wrapper.get('[data-field="cite-start"]').element.closest('label')
    const end = wrapper.get('[data-field="cite-end"]').element.closest('label')
    expect(start.textContent).toContain('시작 줄')
    expect(end.textContent).toContain('끝 줄')
    expect(wrapper.get('[data-action="cite-lines"]').attributes('title')).toContain('근거')
  })
})
