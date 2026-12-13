import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ConfirmHost from '@/components/common/ConfirmHost.vue'
import { askConfirm, splitConfirmText } from '@/composables/useConfirmDialog'

// UC-9 U3: window.confirm 대신 앱 공통 ConfirmDialog

describe('askConfirm', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    document.body.innerHTML = ''
  })

  it('UC-9 AC3 첫 문장은 제목, 나머지는 본문이다', () => {
    expect(splitConfirmText('이 글을 삭제할까요?\n댓글 3개도 함께 삭제됩니다.')).toEqual({
      title: '이 글을 삭제할까요?',
      message: '댓글 3개도 함께 삭제됩니다.',
    })
    expect(splitConfirmText('이 댓글을 삭제할까요?')).toEqual({
      title: '이 댓글을 삭제할까요?',
      message: '',
    })
  })

  it('UC-9 AC3 호스트가 있으면 ConfirmDialog로 묻고 누른 버튼으로 답한다', async () => {
    const confirmSpy = vi.spyOn(window, 'confirm')
    const host = mount(ConfirmHost, { attachTo: document.body })

    const yes = askConfirm('이 댓글을 삭제할까요?')
    await flushPromises()
    const dialog = document.querySelector('[role="dialog"]')
    expect(dialog.textContent).toContain('이 댓글을 삭제할까요?')
    expect(dialog.querySelector('[data-action="confirm"]').textContent).toContain('삭제')
    dialog.querySelector('[data-action="confirm"]').click()
    expect(await yes).toBe(true)

    const no = askConfirm('이 팀 목표를 삭제할까요?')
    await flushPromises()
    document.querySelector('[role="dialog"] [data-action="cancel"]').click()
    expect(await no).toBe(false)
    expect(confirmSpy).not.toHaveBeenCalled()
    host.unmount()
  })

  it('UC-9 AC3 호스트가 없으면(부품 단독) window.confirm으로 묻는다', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    expect(await askConfirm('지울까요?')).toBe(true)
    expect(window.confirm).toHaveBeenCalledWith('지울까요?')
  })
})
