import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import ConceptNoteSection from '@/components/concept/ConceptNoteSection.vue'
import * as conceptsApi from '@/api/concepts'

vi.mock('@/api/concepts')

function apiError(status, data) {
  return Object.assign(new Error('request failed'), { response: { status, data } })
}

async function mountSection() {
  setActivePinia(createPinia())
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/concepts/:id', component: { template: '<div />' } },
      { path: '/other', component: { template: '<div />' } },
    ],
  })
  await router.push('/concepts/57')
  await router.isReady()
  const wrapper = mount(ConceptNoteSection, {
    props: { conceptId: 57 },
    global: { plugins: [router] },
    attachTo: document.body,
  })
  await flushPromises()
  return { wrapper, router }
}

describe('ConceptNoteSection (WP-13a AC9)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    document.body.innerHTML = ''
  })

  it('AC9 메모가 없으면 "메모 쓰기" 버튼만 있다', async () => {
    conceptsApi.fetchConceptNote.mockResolvedValue({ content: null, updatedAt: null })
    const { wrapper } = await mountSection()

    expect(conceptsApi.fetchConceptNote).toHaveBeenCalledWith(57)
    expect(wrapper.find('[data-action="write-note"]').text()).toBe('메모 쓰기')
    expect(wrapper.find('[data-field="note-content"]').exists()).toBe(false)
  })

  it('AC9 메모가 있으면 줄바꿈을 살린 글(HTML로 해석하지 않음)과 수정·삭제 버튼', async () => {
    conceptsApi.fetchConceptNote.mockResolvedValue({
      content: '첫 줄\n<b>굵게</b>',
      updatedAt: '2026-12-07T14:03:00',
    })
    const { wrapper } = await mountSection()

    const content = wrapper.find('[data-field="note-content"]')
    expect(content.classes()).toContain('whitespace-pre-wrap')
    expect(content.element.textContent.trim()).toBe('첫 줄\n<b>굵게</b>')
    expect(content.find('b').exists()).toBe(false)
    expect(wrapper.find('[data-action="edit-note"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="delete-note"]').exists()).toBe(true)
  })

  it('AC9 편집 중에는 글자 수가 보이고 저장하면 보기로 돌아간다', async () => {
    conceptsApi.fetchConceptNote.mockResolvedValue({ content: null, updatedAt: null })
    conceptsApi.saveConceptNote.mockResolvedValue({
      content: '새 메모',
      updatedAt: '2026-12-07T14:03:00',
    })
    const { wrapper } = await mountSection()

    await wrapper.find('[data-action="write-note"]').trigger('click')
    expect(wrapper.find('[data-field="note-count"]').text()).toBe('0 / 2000')
    await wrapper.find('textarea').setValue('새 메모')
    expect(wrapper.find('[data-field="note-count"]').text()).toBe('4 / 2000')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(conceptsApi.saveConceptNote).toHaveBeenCalledWith(57, '새 메모')
    expect(wrapper.find('textarea').exists()).toBe(false)
    expect(wrapper.find('[data-field="note-content"]').text()).toBe('새 메모')
  })

  it('AC9 2,000자를 넘거나 비면 저장할 수 없다', async () => {
    conceptsApi.fetchConceptNote.mockResolvedValue({ content: null, updatedAt: null })
    const { wrapper } = await mountSection()

    await wrapper.find('[data-action="write-note"]').trigger('click')
    expect(wrapper.find('[data-action="save-note"]').attributes('disabled')).toBeDefined()
    await wrapper.find('textarea').setValue('가'.repeat(2001))
    expect(wrapper.find('[data-field="note-count"]').text()).toBe('2001 / 2000')
    expect(wrapper.find('[data-action="save-note"]').attributes('disabled')).toBeDefined()
  })

  it('AC9 저장에 실패하면 입력을 지우지 않고 오류 문구를 보인다', async () => {
    conceptsApi.fetchConceptNote.mockResolvedValue({ content: null, updatedAt: null })
    conceptsApi.saveConceptNote.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '요청 값이 올바르지 않습니다.',
        details: { content: '메모는 2,000자 이하로 입력하세요.' },
      }),
    )
    const { wrapper } = await mountSection()

    await wrapper.find('[data-action="write-note"]').trigger('click')
    await wrapper.find('textarea').setValue('남길 글')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('textarea').element.value).toBe('남길 글')
    expect(wrapper.find('[data-message="note-error"]').text()).toBe(
      '메모는 2,000자 이하로 입력하세요.',
    )
  })

  it('AC9 삭제는 danger 확인창으로 묻고 확인하면 지운다', async () => {
    conceptsApi.fetchConceptNote.mockResolvedValue({ content: '지울 메모', updatedAt: 'x' })
    conceptsApi.deleteConceptNote.mockResolvedValue()
    const { wrapper } = await mountSection()

    await wrapper.find('[data-action="delete-note"]').trigger('click')
    await flushPromises()
    expect(conceptsApi.deleteConceptNote).not.toHaveBeenCalled()
    const dialog = document.querySelector('[role="alertdialog"], [role="dialog"]')
    expect(dialog.textContent).toContain('메모를 지울까요?')
    const confirm = [...dialog.querySelectorAll('button')].find(
      (b) => b.textContent.trim() === '삭제',
    )
    confirm.click()
    await flushPromises()

    expect(conceptsApi.deleteConceptNote).toHaveBeenCalledWith(57)
    expect(wrapper.find('[data-action="write-note"]').exists()).toBe(true)
  })

  it('AC9 처음 조회가 실패하면 서버 문구와 "다시 시도"로 다시 부른다 (PR 리뷰)', async () => {
    conceptsApi.fetchConceptNote
      .mockRejectedValueOnce(
        apiError(500, { code: 'COMMON_500', message: '잠시 후 다시 시도하세요.' }),
      )
      .mockResolvedValueOnce({ content: '다시 온 메모', updatedAt: 'x' })
    const { wrapper } = await mountSection()

    expect(wrapper.find('[role="alert"]').text()).toBe('잠시 후 다시 시도하세요.')
    await wrapper.find('[data-action="retry-note"]').trigger('click')
    await flushPromises()

    expect(conceptsApi.fetchConceptNote).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.find('[data-field="note-content"]').text()).toBe('다시 온 메모')
  })

  it('AC9 삭제 실패 문구는 다시 고쳐 저장하면 사라진다 (PR 리뷰)', async () => {
    conceptsApi.fetchConceptNote.mockResolvedValue({ content: '지울 메모', updatedAt: 'x' })
    conceptsApi.deleteConceptNote.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '삭제하지 못했어요.' }),
    )
    conceptsApi.saveConceptNote.mockResolvedValue({ content: '고친 메모', updatedAt: 'y' })
    const { wrapper } = await mountSection()

    await wrapper.find('[data-action="delete-note"]').trigger('click')
    await flushPromises()
    const dialog = document.querySelector('[role="alertdialog"], [role="dialog"]')
    ;[...dialog.querySelectorAll('button')].find((b) => b.textContent.trim() === '삭제').click()
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toBe('삭제하지 못했어요.')
    expect(wrapper.find('[data-field="note-content"]').text()).toBe('지울 메모')
    expect(wrapper.find('[data-action="retry-note"]').exists()).toBe(false)

    await wrapper.find('[data-action="edit-note"]').trigger('click')
    await wrapper.find('textarea').setValue('고친 메모')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.find('[data-field="note-content"]').text()).toBe('고친 메모')
  })

  it('AC9 고친 내용을 저장하지 않고 다른 화면으로 가면 떠나기 경고가 뜬다', async () => {
    conceptsApi.fetchConceptNote.mockResolvedValue({ content: null, updatedAt: null })
    const { wrapper, router } = await mountSection()

    await wrapper.find('[data-action="write-note"]').trigger('click')
    await wrapper.find('textarea').setValue('쓰던 메모')
    router.push('/other')
    await flushPromises()

    expect(document.body.textContent).toContain('작성 중인 내용이 사라져요')
    expect(router.currentRoute.value.path).toBe('/concepts/57')
  })
})

describe('ConceptNoteSection 저장 중 입력 잠금 (WP-13b AC20, #401)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    document.body.innerHTML = ''
  })

  it('AC20 저장 요청 중에는 입력창이 readonly이고 더 입력해도 반영되지 않으며 버튼은 "저장 중"이다', async () => {
    conceptsApi.fetchConceptNote.mockResolvedValue({ content: null, updatedAt: null })
    let resolve
    conceptsApi.saveConceptNote.mockReturnValue(new Promise((r) => (resolve = r)))
    const { wrapper } = await mountSection()

    await wrapper.find('[data-action="write-note"]').trigger('click')
    await wrapper.find('textarea').setValue('새 메모')
    await wrapper.find('form').trigger('submit')

    const textarea = wrapper.find('textarea')
    expect(textarea.attributes('readonly')).toBeDefined()
    const save = wrapper.find('[data-action="save-note"]')
    expect(save.text()).toContain('저장 중')
    expect(save.attributes('disabled')).toBeDefined()

    await textarea.setValue('새 메모 그리고 더')
    expect(textarea.element.value).toBe('새 메모')
    expect(wrapper.find('[data-field="note-count"]').text()).toBe('4 / 2000')

    resolve({ content: '새 메모', updatedAt: '2026-12-07T14:03:00' })
    await flushPromises()
    expect(wrapper.find('[data-field="note-content"]').text()).toBe('새 메모')
  })
})
