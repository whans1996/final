import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import AnalysisManagePanel from '@/components/analysis/AnalysisManagePanel.vue'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')

function detail(partial) {
  return {
    id: 42,
    title: 'todo-app',
    memo: '메모',
    mine: true,
    status: 'DONE',
    isPublic: false,
    ...partial,
  }
}

function mountPanel(partial) {
  return mount(AnalysisManagePanel, { props: { detail: detail(partial) } })
}

describe('AnalysisManagePanel (F-19 AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    analysesApi.fetchShareLinks.mockResolvedValue([])
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('AC13 수정 폼은 현재 값으로 시작하고 글자 수 카운터를 보여 준다', async () => {
    const wrapper = mountPanel()
    await wrapper.find('[data-action="edit"]').trigger('click')

    expect(wrapper.find('[data-field="title"]').element.value).toBe('todo-app')
    expect(wrapper.find('[data-field="memo"]').element.value).toBe('메모')
    expect(wrapper.find('[data-counter="title"]').text()).toBe('8/100')
    await wrapper.find('[data-field="memo"]').setValue('가나다')
    expect(wrapper.find('[data-counter="memo"]').text()).toBe('3/1000')
  })

  it('AC13 저장하면 updateAnalysis를 부르고 저장 중에는 버튼을 막으며, 성공하면 updated를 보낸다', async () => {
    let resolve
    analysesApi.updateAnalysis.mockReturnValue(new Promise((r) => (resolve = r)))
    const wrapper = mountPanel()
    await wrapper.find('[data-action="edit"]').trigger('click')
    await wrapper.find('[data-field="title"]').setValue('새 제목')
    await wrapper.find('[data-form="edit"]').trigger('submit')

    expect(analysesApi.updateAnalysis).toHaveBeenCalledWith(42, { title: '새 제목', memo: '메모' })
    expect(wrapper.find('[data-action="save"]').attributes('disabled')).toBeDefined()

    resolve(detail({ title: '새 제목' }))
    await flushPromises()

    expect(wrapper.emitted('updated')[0][0].title).toBe('새 제목')
    expect(wrapper.find('[data-form="edit"]').exists()).toBe(false)
  })

  it('AC13 저장이 실패하면 서버 message를 보여 준다', async () => {
    const message = '제목은 100자 이하로 입력하세요.'
    analysesApi.updateAnalysis.mockRejectedValue(apiError(400, { code: 'COMMON_400', message }))
    const wrapper = mountPanel()
    await wrapper.find('[data-action="edit"]').trigger('click')
    await wrapper.find('[data-form="edit"]').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-error="save"]').text()).toBe(message)
    expect(wrapper.emitted('updated')).toBeUndefined()
  })

  it('AC13 공개 토글은 DONE일 때만 켜지고 안내 문구를 보여 준다', () => {
    expect(mountPanel().find('[data-action="visibility"]').attributes('disabled')).toBeUndefined()
    expect(mountPanel().find('[data-message="visibility-hint"]').text()).toBe(
      '공개하면 팔로워 피드와 게시글 첨부에서 보이고, 로그인하지 않은 사람도 주소로 이 분석의 설명과 고른 파일의 코드를 읽을 수 있어요.',
    )
    expect(
      mountPanel({ status: 'FAILED' }).find('[data-action="visibility"]').attributes('disabled'),
    ).toBeDefined()
  })

  // 공개로 켜는 것은 WP-1 AC8, 끄는 것은 WP-1 AC15 확인 창을 거친다 (아래 describe)
  it('AC13 삭제는 DONE·FAILED에서만 보인다', () => {
    expect(mountPanel().find('[data-action="delete"]').exists()).toBe(true)
    expect(mountPanel({ status: 'FAILED' }).find('[data-action="delete"]').exists()).toBe(true)
    expect(mountPanel({ status: 'EXPLAINING' }).find('[data-action="delete"]').exists()).toBe(false)
  })

  it('AC13 삭제 확인을 취소하면 부르지 않고, 확인하면 deleted를 보낸다', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValue(true)
    analysesApi.deleteAnalysis.mockResolvedValue(undefined)
    const wrapper = mountPanel()

    await wrapper.find('[data-action="delete"]').trigger('click')
    expect(confirm).toHaveBeenCalledWith('이 분석을 삭제할까요? 퀴즈 풀이 기록은 남습니다.')
    expect(analysesApi.deleteAnalysis).not.toHaveBeenCalled()

    await wrapper.find('[data-action="delete"]').trigger('click')
    await flushPromises()
    expect(analysesApi.deleteAnalysis).toHaveBeenCalledWith(42)
    expect(wrapper.emitted('deleted')).toHaveLength(1)
  })

  it('AC13 진행 중이라 삭제가 409면 서버 문구를 보여 준다', async () => {
    const message = '진행 중인 분석은 삭제할 수 없습니다. 분석이 끝난 뒤 다시 시도해 주세요.'
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    analysesApi.deleteAnalysis.mockRejectedValue(apiError(409, { code: 'ANALYSIS_005', message }))
    const wrapper = mountPanel({ status: 'FAILED' })

    await wrapper.find('[data-action="delete"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="delete"]').text()).toBe(message)
    expect(wrapper.emitted('deleted')).toBeUndefined()
  })
})

describe('AnalysisManagePanel 공개 확인 창 (WP-1 AC8)', () => {
  const preview = {
    files: [
      {
        fileId: 101,
        path: 'src/main/java/com/example/todo/TodoController.java',
        layer: 'controller',
        redactedCount: 0,
      },
      {
        fileId: 102,
        path: 'src/main/resources/application.yml',
        layer: 'config',
        redactedCount: 2,
      },
    ],
    hiddenFileCount: 5,
    redactedCount: 2,
  }

  let wrapper
  const dialog = () => document.querySelector('[role="dialog"]')
  const dialogButton = (label) =>
    [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)

  async function openConfirm(partial) {
    wrapper = mount(AnalysisManagePanel, {
      props: { detail: detail(partial) },
      attachTo: document.body,
    })
    await wrapper.find('[data-action="visibility"]').setValue(true)
    await flushPromises()
    await nextTick()
  }

  async function click(button) {
    button.click()
    await flushPromises()
    await nextTick()
  }

  beforeEach(() => {
    vi.resetAllMocks()
    analysesApi.fetchShareLinks.mockResolvedValue([])
  })

  afterEach(() => {
    wrapper?.unmount()
    document.body.innerHTML = ''
  })

  it('AC8 공개 스위치를 켜면 바로 PATCH하지 않고 확인 창에 미리보기(파일·가린 값·선별 밖 수)를 보여 준다', async () => {
    analysesApi.fetchVisibilityPreview.mockResolvedValue(preview)
    await openConfirm()

    expect(analysesApi.updateVisibility).not.toHaveBeenCalled()
    expect(analysesApi.fetchVisibilityPreview).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-action="visibility"]').element.checked).toBe(false)
    expect(dialog()).not.toBeNull()
    const items = dialog().querySelectorAll('[data-preview-file]')
    expect(items).toHaveLength(2)
    expect(items[0].textContent).toContain('src/main/java/com/example/todo/TodoController.java')
    expect(items[1].textContent).toContain('가린 값 2개')
    expect(dialog().querySelector('[data-preview="redacted"]').textContent).toContain('2개')
    expect(dialog().querySelector('[data-preview="hidden"]').textContent).toContain(
      '설명하지 않은 5개 파일은 남에게 보이지 않아요',
    )
  })

  it('AC8 "공개하기"를 눌러야 PATCH하고, 성공하면 창을 닫고 스위치를 켜며 updated를 보낸다', async () => {
    analysesApi.fetchVisibilityPreview.mockResolvedValue(preview)
    analysesApi.updateVisibility.mockResolvedValue({ id: 42, isPublic: true })
    await openConfirm()

    await click(dialogButton('공개하기'))

    expect(analysesApi.updateVisibility).toHaveBeenCalledWith(42, true)
    expect(wrapper.emitted('updated')[0][0]).toEqual({ isPublic: true })
    expect(wrapper.find('[data-action="visibility"]').element.checked).toBe(true)
    expect(dialog()).toBeNull()
  })

  it('AC8 취소하면 PATCH하지 않고 스위치가 꺼진 그대로다', async () => {
    analysesApi.fetchVisibilityPreview.mockResolvedValue(preview)
    await openConfirm()

    await click(dialogButton('취소'))

    expect(analysesApi.updateVisibility).not.toHaveBeenCalled()
    expect(wrapper.find('[data-action="visibility"]').element.checked).toBe(false)
    expect(dialog()).toBeNull()
  })

  it('AC8 미리보기를 못 받으면 창에 오류를 보이고 확인 버튼은 공개하지 않고 다시 불러온다', async () => {
    const message = '완료된 분석만 공개할 수 있습니다.'
    analysesApi.fetchVisibilityPreview
      .mockRejectedValueOnce(apiError(409, { code: 'ANALYSIS_006', message }))
      .mockResolvedValue(preview)
    await openConfirm()

    expect(dialog().querySelector('[data-error="preview"]').textContent).toContain(message)
    expect(dialogButton('공개하기')).toBeUndefined()

    await click(dialogButton('다시 불러오기'))

    expect(analysesApi.updateVisibility).not.toHaveBeenCalled()
    expect(analysesApi.fetchVisibilityPreview).toHaveBeenCalledTimes(2)
    expect(dialog().querySelectorAll('[data-preview-file]')).toHaveLength(2)
    expect(dialogButton('공개하기')).toBeDefined()
  })

  it('AC8 공개 PATCH가 실패하면 창을 닫고 스위치를 끈 채 서버 message를 보여 준다', async () => {
    const message = '완료된 분석만 공개할 수 있습니다.'
    analysesApi.fetchVisibilityPreview.mockResolvedValue(preview)
    analysesApi.updateVisibility.mockRejectedValue(apiError(409, { code: 'ANALYSIS_006', message }))
    await openConfirm()

    await click(dialogButton('공개하기'))

    expect(dialog()).toBeNull()
    expect(wrapper.find('[data-action="visibility"]').element.checked).toBe(false)
    expect(wrapper.find('[data-error="visibility"]').text()).toBe(message)
  })
})

describe('AnalysisManagePanel 비공개 확인 창 (WP-1 AC15)', () => {
  let wrapper
  const dialog = () => document.querySelector('[role="dialog"]')
  const dialogButton = (label) =>
    [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)

  async function openUnpublish() {
    wrapper = mount(AnalysisManagePanel, {
      props: { detail: detail({ isPublic: true }) },
      attachTo: document.body,
    })
    await flushPromises()
    await wrapper.find('[data-action="visibility"]').setValue(false)
    await flushPromises()
    await nextTick()
  }

  async function click(button) {
    button.click()
    await flushPromises()
    await nextTick()
  }

  beforeEach(() => {
    vi.resetAllMocks()
    analysesApi.fetchShareLinks.mockResolvedValue([])
  })

  afterEach(() => {
    wrapper?.unmount()
    document.body.innerHTML = ''
  })

  it('AC15 비공개로 끄면 바로 PATCH하지 않고 확인 창을 연다. 취소하면 스위치가 켜진 그대로다', async () => {
    await openUnpublish()

    expect(analysesApi.updateVisibility).not.toHaveBeenCalled()
    expect(wrapper.find('[data-action="visibility"]').element.checked).toBe(true)
    expect(dialog().textContent).toContain('남과 비회원이 더는 못 봐요. 비밀 링크는 그대로 열려요.')

    await click(dialogButton('취소'))

    expect(analysesApi.updateVisibility).not.toHaveBeenCalled()
    expect(wrapper.find('[data-action="visibility"]').element.checked).toBe(true)
    expect(dialog()).toBeNull()
  })

  it('AC15 "비공개로 바꾸기"를 누르면 PATCH하고 updated를 보낸다 (목록이 돌아올 때 다시 불러 배지가 바뀐다)', async () => {
    analysesApi.updateVisibility.mockResolvedValue({ id: 42, isPublic: false })
    await openUnpublish()

    await click(dialogButton('비공개로 바꾸기'))

    expect(analysesApi.updateVisibility).toHaveBeenCalledWith(42, false)
    expect(wrapper.emitted('updated')[0][0]).toEqual({ isPublic: false })
    expect(wrapper.find('[data-action="visibility"]').element.checked).toBe(false)
    expect(dialog()).toBeNull()
  })

  it('AC15 비공개 변경이 실패하면 켜진 채 서버 message를 보여 준다', async () => {
    const message = '분석을 찾을 수 없습니다.'
    analysesApi.updateVisibility.mockRejectedValue(apiError(404, { code: 'ANALYSIS_404', message }))
    await openUnpublish()

    await click(dialogButton('비공개로 바꾸기'))

    expect(wrapper.find('[data-action="visibility"]').element.checked).toBe(true)
    expect(wrapper.find('[data-error="visibility"]').text()).toBe(message)
  })
})

describe('AnalysisManagePanel 공유 범위 (WP-1 AC20)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  const current = (wrapper) => wrapper.find('[data-scope][aria-current="step"]')

  it('AC20 공개면 "공개", 비공개이고 활성 링크가 있으면 "링크 있는 사람(활성 n개)", 없으면 "비공개"', async () => {
    analysesApi.fetchShareLinks.mockResolvedValue([])
    const pub = mountPanel({ isPublic: true })
    await flushPromises()
    expect(current(pub).attributes('data-scope')).toBe('PUBLIC')

    const priv = mountPanel()
    await flushPromises()
    expect(current(priv).attributes('data-scope')).toBe('PRIVATE')

    analysesApi.fetchShareLinks.mockResolvedValue([
      {
        id: 2,
        createdAt: '2026-12-05T14:00:00+09:00',
        expiresAt: '2026-12-12T14:00:00+09:00',
        status: 'ACTIVE',
      },
      {
        id: 1,
        createdAt: '2026-12-04T14:00:00+09:00',
        expiresAt: '2026-12-05T14:00:00+09:00',
        status: 'EXPIRED',
      },
    ])
    const link = mountPanel()
    await flushPromises()
    expect(current(link).attributes('data-scope')).toBe('LINK')
    expect(current(link).text()).toBe('링크 있는 사람 (활성 1개)')
  })

  it('AC20 DONE이 아니면 공유 범위·비밀 링크를 보이지 않는다', async () => {
    const wrapper = mountPanel({ status: 'EXPLAINING' })
    await flushPromises()
    expect(wrapper.find('[data-section="share-scope"]').exists()).toBe(false)
    expect(analysesApi.fetchShareLinks).not.toHaveBeenCalled()
  })
})
