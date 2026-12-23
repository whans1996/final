import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ExplanationParagraph from '@/components/analysis/ExplanationParagraph.vue'
import * as api from '@/api/analysisExplanations'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { explanationsResponse, fileExplanation, levelsResponse } from './levelFixtures'
import { codeSymbols } from '@/utils/symbolLines'

vi.mock('@/api/analysisExplanations')

const P = (text, extra = {}) => ({
  text,
  edited: false,
  aiText: null,
  memo: null,
  myReport: null,
  ...extra,
})

/** 원래 수준 JUNIOR 설명에 파일 12의 요약 문단을 넣고 그 수준을 보게 한다. */
async function mountParagraph(
  paragraph,
  { mine = false, loggedIn = true, active = true, props = {} } = {},
) {
  setActivePinia(createPinia())
  api.fetchLevels.mockResolvedValue(levelsResponse())
  api.fetchExplanations.mockResolvedValue(
    explanationsResponse('JUNIOR', {
      status: 'ORIGINAL',
      files: [fileExplanation(12, 'JUNIOR', { summary: paragraph })],
    }),
  )
  const store = useAnalysisExplanationsStore()
  await store.open(42, { mine, loggedIn })
  store.setCurrent('JUNIOR')
  await flushPromises()
  const wrapper = mount(ExplanationParagraph, {
    props: {
      analysisId: 42,
      targetType: 'FILE',
      targetId: 12,
      field: 'summary',
      fallback: '상세의 원래 글',
      active,
      ...props,
    },
    attachTo: document.body,
  })
  return { wrapper, store }
}

const text = (wrapper) => wrapper.find('[data-text="paragraph"]').text()

describe('ExplanationParagraph (WP-6 I3 AC24 · C5 AC20)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('UX-17 AC25 백틱은 떼고 코드 글씨로, 목록의 "- "는 글머리표로 보인다', async () => {
    const { wrapper } = await mountParagraph(
      P('요청을 받아요.\n- `SignupRequest`와 `save()`를 써요'),
    )
    expect(text(wrapper)).toBe('요청을 받아요.\n• SignupRequest와 save()를 써요')
    const codes = wrapper.findAll('[data-text="paragraph"] code').map((c) => c.text())
    expect(codes).toEqual(['SignupRequest', 'save()'])
  })

  it('AC24 고친 문단은 누구에게나 작성자 수정과 원본 보기가 있고 원본 보기는 AI 원문으로 바꾼다', async () => {
    const { wrapper } = await mountParagraph(P('고친 글', { edited: true, aiText: 'AI 원문' }), {
      loggedIn: false,
    })

    expect(text(wrapper)).toBe('고친 글')
    expect(wrapper.find('[data-mark="edited"]').text()).toBe('작성자 수정')
    expect(wrapper.find('[data-action="edit-paragraph"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="revert-paragraph"]').exists()).toBe(false)

    await wrapper.find('[data-action="toggle-original"]').trigger('click')
    expect(text(wrapper)).toBe('AI 원문')
    await wrapper.find('[data-action="toggle-original"]').trigger('click')
    expect(text(wrapper)).toBe('고친 글')
  })

  it('UX-7 AC13 고치지 않은 문단의 고치기·틀렸어요 줄은 마우스를 올리거나 포커스할 때만 보이고, 고친 문단은 늘 보인다', async () => {
    const { wrapper } = await mountParagraph(P('AI 원문'), { mine: true })
    const actions = wrapper.get('[data-role="paragraph-actions"]')
    expect(actions.classes()).toContain('group-hover/para:opacity-100')
    expect(actions.classes()).toContain('group-focus-within/para:opacity-100')

    const edited = await mountParagraph(P('고친 글', { edited: true, aiText: 'AI' }), {
      mine: true,
    })
    expect(edited.wrapper.get('[data-role="paragraph-actions"]').classes()).not.toContain(
      'group-hover/para:opacity-100',
    )
  })

  it('AC24 주인은 그 자리에서 고치고 메모를 적어 저장한다', async () => {
    const { wrapper } = await mountParagraph(P('AI 원문'), { mine: true })
    api.saveExplanationNote.mockResolvedValue(
      P('내가 고친 글', { edited: true, aiText: 'AI 원문', memo: '면접용' }),
    )

    await wrapper.find('[data-action="edit-paragraph"]').trigger('click')
    expect(document.activeElement).toBe(wrapper.find('[data-input="paragraph-text"]').element)
    await wrapper.find('[data-input="paragraph-text"]').setValue('내가 고친 글')
    await wrapper.find('[data-input="paragraph-memo"]').setValue('면접용')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(api.saveExplanationNote).toHaveBeenCalledWith(42, {
      level: 'JUNIOR',
      targetType: 'FILE',
      targetId: 12,
      field: 'summary',
      text: '내가 고친 글',
      memo: '면접용',
    })
    expect(text(wrapper)).toBe('내가 고친 글')
    expect(wrapper.find('[data-mark="edited"]').exists()).toBe(true)
    expect(wrapper.find('[data-section="paragraph-memo"]').text()).toContain('면접용')
    expect(wrapper.find('[data-action="revert-paragraph"]').exists()).toBe(true)
    wrapper.unmount()
  })

  it('AC24 Esc를 누르면 편집을 취소하고 저장하지 않는다', async () => {
    const { wrapper } = await mountParagraph(P('AI 원문'), { mine: true })

    await wrapper.find('[data-action="edit-paragraph"]').trigger('click')
    await wrapper.find('[data-input="paragraph-text"]').setValue('바꾸다 맒')
    await wrapper.find('form').trigger('keydown', { key: 'Escape' })

    expect(wrapper.find('form').exists()).toBe(false)
    expect(text(wrapper)).toBe('AI 원문')
    expect(api.saveExplanationNote).not.toHaveBeenCalled()
    wrapper.unmount()
  })

  it('AC24 AI 원문 그대로 저장하면 고친 글로 남기지 않고, 빈 글은 저장할 수 없다', async () => {
    const { wrapper } = await mountParagraph(P('AI 원문'), { mine: true })
    api.saveExplanationNote.mockResolvedValue(P('AI 원문', { memo: '메모만' }))

    await wrapper.find('[data-action="edit-paragraph"]').trigger('click')
    await wrapper.find('[data-input="paragraph-text"]').setValue('  ')
    expect(wrapper.find('[data-action="save-paragraph"]').attributes('disabled')).toBeDefined()
    await wrapper.find('[data-input="paragraph-text"]').setValue('AI 원문')
    await wrapper.find('[data-input="paragraph-memo"]').setValue('메모만')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(api.saveExplanationNote).toHaveBeenCalledWith(
      42,
      expect.objectContaining({ text: null, memo: '메모만' }),
    )
    wrapper.unmount()
  })

  it('AC24 되돌리기는 고친 글만 지우고 메모는 남긴다', async () => {
    const { wrapper } = await mountParagraph(
      P('고친 글', { edited: true, aiText: 'AI 원문', memo: '메모' }),
      { mine: true },
    )
    api.saveExplanationNote.mockResolvedValue(P('AI 원문', { memo: '메모' }))

    await wrapper.find('[data-action="revert-paragraph"]').trigger('click')
    await flushPromises()

    expect(api.saveExplanationNote).toHaveBeenCalledWith(
      42,
      expect.objectContaining({ text: null, memo: '메모' }),
    )
    expect(text(wrapper)).toBe('AI 원문')
    expect(wrapper.find('[data-mark="edited"]').exists()).toBe(false)
  })

  it('AC24 저장이 실패하면 편집을 열어 둔 채 오류를 보인다', async () => {
    const { wrapper } = await mountParagraph(P('AI 원문'), { mine: true })
    api.saveExplanationNote.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_018', message: '설명 문단을 찾을 수 없어요.' }),
    )

    await wrapper.find('[data-action="edit-paragraph"]').trigger('click')
    await wrapper.find('[data-input="paragraph-text"]').setValue('고침')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('form').exists()).toBe(true)
    expect(wrapper.find('[data-error="paragraph"]').text()).toBe('설명 문단을 찾을 수 없어요.')
    wrapper.unmount()
  })

  it('AC20 로그인 회원은 틀렸어요에서 이유를 고르면 바로 닫히고 고맙다는 알림, 다음에는 신고함 · 이유 바꾸기', async () => {
    const { wrapper } = await mountParagraph(P('AI 원문'))
    api.reportExplanation.mockResolvedValue({ reason: 'LEVEL_MISMATCH' })

    const button = wrapper.find('[data-action="report-paragraph"]')
    expect(button.text()).toBe('틀렸어요')
    await button.trigger('click')
    const reasons = wrapper.findAll('[data-section="report-reasons"] button').map((b) => b.text())
    expect(reasons).toEqual(['코드와 달라요', '이해가 안 돼요', '수준이 안 맞아요'])
    await wrapper.find('[data-reason="LEVEL_MISMATCH"]').trigger('click')
    await flushPromises()

    expect(api.reportExplanation).toHaveBeenCalledWith(42, {
      level: 'JUNIOR',
      targetType: 'FILE',
      targetId: 12,
      field: 'summary',
      reason: 'LEVEL_MISMATCH',
    })
    expect(wrapper.find('[data-section="report-reasons"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="report-thanks"]').text()).toBe('알려 주셔서 고마워요')
    expect(wrapper.find('[data-action="report-paragraph"]').text()).toBe('신고함 · 이유 바꾸기')
  })

  it('AC20 이미 신고한 문단은 신고함 · 이유 바꾸기로 보이고 고른 이유가 눌려 있다', async () => {
    const { wrapper } = await mountParagraph(P('AI 원문', { myReport: 'CODE_MISMATCH' }))

    expect(wrapper.find('[data-action="report-paragraph"]').text()).toBe('신고함 · 이유 바꾸기')
    await wrapper.find('[data-action="report-paragraph"]').trigger('click')
    expect(wrapper.find('[data-reason="CODE_MISMATCH"]').attributes('aria-pressed')).toBe('true')
  })

  it('AC20 비회원에게는 틀렸어요·고치기가 없다', async () => {
    const { wrapper } = await mountParagraph(P('AI 원문'), { loggedIn: false })

    expect(wrapper.find('[data-action="report-paragraph"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="edit-paragraph"]').exists()).toBe(false)
  })

  it('AC24 그 수준 문단이 없거나 active가 아니면 원래 글만 보이고 버튼이 없다', async () => {
    const { wrapper } = await mountParagraph(P('AI 원문'), { mine: true, active: false })

    expect(text(wrapper)).toBe('상세의 원래 글')
    expect(wrapper.find('[data-action="edit-paragraph"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="report-paragraph"]').exists()).toBe(false)
  })

  it('UX-7 AC78 문단 속 사전 용어는 처음 한 번만 점선 밑줄 용어 버튼이 되고 글은 그대로 읽힌다', async () => {
    const { wrapper } = await mountParagraph(P('컨트롤러가 API 요청을 받아요. API는 한 번만'))

    const terms = wrapper.findAll('[data-text="paragraph"] [data-glossary]')
    expect(terms.map((t) => t.attributes('data-glossary'))).toEqual(['컨트롤러', 'API'])
    expect(text(wrapper)).toBe('컨트롤러가 API 요청을 받아요. API는 한 번만')
  })

  it('UX-7 AC57 코드에 있는 메서드 이름은 버튼이 되고 누르면 그 줄 번호를 알린다', async () => {
    const symbols = codeSymbols(
      'class A {\n  List<Todo> findAll() {\n    return repo.findAll();\n  }\n}\n',
    )
    const { wrapper } = await mountParagraph(
      P('findAll()이 API로 목록을 돌려줘요. findAll은 한 번만'),
      {
        props: { symbols },
      },
    )

    const buttons = wrapper.findAll('[data-action="goto-symbol"]')
    expect(buttons).toHaveLength(1)
    expect(buttons[0].attributes('data-symbol')).toBe('findAll')
    expect(buttons[0].text()).toBe('findAll()')
    // 용어와 함께 쓴다
    expect(wrapper.find('[data-glossary="API"]').exists()).toBe(true)
    expect(text(wrapper)).toBe('findAll()이 API로 목록을 돌려줘요. findAll은 한 번만')

    await buttons[0].trigger('click')
    expect(wrapper.emitted('goto-line')).toEqual([[2]])
  })

  it('UX-7 AC57 코드가 없으면 메서드 이름 버튼이 없다', async () => {
    const { wrapper } = await mountParagraph(P('findAll()이 목록을 돌려줘요'))

    expect(wrapper.find('[data-action="goto-symbol"]').exists()).toBe(false)
  })
})
