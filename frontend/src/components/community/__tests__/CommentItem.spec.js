import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import CommentItem from '@/components/community/CommentItem.vue'
import * as postsApi from '@/api/posts'
import { nextTick } from 'vue'
import {
  mockIntersectionObserver,
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/posts')

function comment(partial) {
  return {
    id: 101,
    content: '첫 줄\n<b>둘째</b> 줄',
    authorId: 9,
    authorNickname: '스프링러버',
    edited: false,
    createdAt: '2026-11-20T14:10:05+09:00',
    updatedAt: '2026-11-20T14:10:05+09:00',
    ...partial,
  }
}

const apiError = (status, data) =>
  Object.assign(new Error(`status ${status}`), { response: { status, data } })

const mountItem = (props) =>
  mount(CommentItem, {
    props: { comment: comment(), postId: 42, mine: false, editing: false, ...props },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })

describe('CommentItem (F-18 AC11·AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('AC11 닉네임 링크, 작성일, 내용을 글자 그대로 보여 준다', () => {
    const wrapper = mountItem()

    const author = wrapper.findComponent(RouterLinkStub)
    expect(author.props('to')).toBe('/users/9')
    expect(author.text()).toBe('스프링러버')
    expect(wrapper.find('[data-role="comment-date"]').text()).toBe('2026.11.20 14:10')
    expect(wrapper.find('[data-role="edited"]').exists()).toBe(false)
    const content = wrapper.find('[data-role="comment-content"]')
    expect(content.text()).toBe('첫 줄\n<b>둘째</b> 줄')
    expect(content.find('b').exists()).toBe(false)
  })

  it('AC11 탈퇴한 작성자는 링크 없는 "탈퇴한 사용자"이고, 수정한 댓글은 "(수정됨)"을 붙인다', () => {
    const wrapper = mountItem({
      comment: comment({ authorId: null, authorNickname: '탈퇴한 사용자', edited: true }),
    })

    expect(wrapper.findComponent(RouterLinkStub).exists()).toBe(false)
    expect(wrapper.find('[data-role="comment-author"]').text()).toBe('탈퇴한 사용자')
    expect(wrapper.find('[data-role="edited"]').text()).toBe('(수정됨)')
  })

  it('AC13 내 댓글에만 "수정"·"삭제"가 보인다', () => {
    expect(mountItem().find('[data-action="edit-comment"]').exists()).toBe(false)
    expect(mountItem().find('[data-action="delete-comment"]').exists()).toBe(false)

    const mine = mountItem({ mine: true })
    expect(mine.find('[data-action="edit-comment"]').text()).toBe('수정')
    expect(mine.find('[data-action="delete-comment"]').text()).toBe('삭제')
  })

  it('AC13 "수정"을 누르면 edit을 보내고, 수정 중이면 값이 채워진 입력창으로 바뀐다', async () => {
    const wrapper = mountItem({ mine: true })
    await wrapper.find('[data-action="edit-comment"]').trigger('click')
    expect(wrapper.emitted('edit')).toHaveLength(1)

    await wrapper.setProps({ editing: true })
    expect(wrapper.find('textarea').element.value).toBe('첫 줄\n<b>둘째</b> 줄')
    expect(wrapper.find('[data-action="submit"]').text()).toBe('저장')
    expect(wrapper.find('[data-role="counter"]').text()).toBe('15/500')
    expect(wrapper.find('[data-role="comment-content"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="edit-comment"]').exists()).toBe(false)
  })

  it('AC13 "저장"은 공백뿐이면 비활성이고, 누르면 updateComment 후 changed를 보낸다', async () => {
    postsApi.updateComment.mockResolvedValue(comment({ content: '고친 내용', edited: true }))
    const wrapper = mountItem({ mine: true, editing: true })

    await wrapper.find('textarea').setValue('   ')
    expect(wrapper.find('[data-action="submit"]').attributes('disabled')).toBeDefined()

    await wrapper.find('textarea').setValue('고친 내용')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(postsApi.updateComment).toHaveBeenCalledWith(42, 101, { content: '고친 내용' })
    expect(wrapper.emitted('changed')).toHaveLength(1)
  })

  it('AC13 "취소"는 요청 없이 cancel을 보내고, 다시 열면 원래 내용으로 채운다', async () => {
    const wrapper = mountItem({ mine: true, editing: true })
    await wrapper.find('textarea').setValue('고치다 만 내용')

    await wrapper.find('[data-action="cancel"]').trigger('click')
    expect(wrapper.emitted('cancel')).toHaveLength(1)
    expect(postsApi.updateComment).not.toHaveBeenCalled()

    await wrapper.setProps({ editing: false })
    expect(wrapper.find('[data-role="comment-content"]').text()).toBe('첫 줄\n<b>둘째</b> 줄')
    await wrapper.setProps({ editing: true })
    expect(wrapper.find('textarea').element.value).toBe('첫 줄\n<b>둘째</b> 줄')
  })

  it('AC13 수정이 400이면 입력창 아래 details.content, 403이면 댓글 아래 서버 message를 보여 준다', async () => {
    postsApi.updateComment.mockRejectedValueOnce(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: { content: '댓글은 500자 이하로 입력해 주세요.' },
      }),
    )
    postsApi.updateComment.mockRejectedValueOnce(
      apiError(403, { code: 'POST_004', message: '본인이 쓴 댓글만 수정·삭제할 수 있어요.' }),
    )
    const wrapper = mountItem({ mine: true, editing: true })

    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-role="field-error"]').text()).toBe(
      '댓글은 500자 이하로 입력해 주세요.',
    )

    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-role="field-error"]').exists()).toBe(false)
    expect(wrapper.find('[data-role="comment-error"]').text()).toBe(
      '본인이 쓴 댓글만 수정·삭제할 수 있어요.',
    )
    expect(wrapper.find('textarea').exists()).toBe(true)
    expect(wrapper.emitted('changed')).toBeUndefined()
  })

  it('AC13 "삭제"는 확인하면 deleteComment 후 changed를 보내고, 취소하면 요청하지 않는다', async () => {
    postsApi.deleteComment.mockResolvedValue(undefined)
    const confirm = vi.spyOn(window, 'confirm')
    const wrapper = mountItem({ mine: true })

    confirm.mockReturnValue(false)
    await wrapper.find('[data-action="delete-comment"]').trigger('click')
    expect(postsApi.deleteComment).not.toHaveBeenCalled()

    confirm.mockReturnValue(true)
    await wrapper.find('[data-action="delete-comment"]').trigger('click')
    await flushPromises()
    expect(postsApi.deleteComment).toHaveBeenCalledWith(42, 101)
    expect(wrapper.emitted('changed')).toHaveLength(1)
  })

  it('AC13 삭제가 404(POST_003)면 서버 message를 보여 주고 changed를 보내 목록을 다시 받는다', async () => {
    postsApi.deleteComment.mockRejectedValue(
      apiError(404, { code: 'POST_003', message: '댓글을 찾을 수 없어요.' }),
    )
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    const wrapper = mountItem({ mine: true })

    await wrapper.find('[data-action="delete-comment"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-role="comment-error"]').text()).toBe('댓글을 찾을 수 없어요.')
    // 이미 지워진 댓글이면 목록을 다시 받아 화면에서도 빠지게 한다
    expect(wrapper.emitted('changed')).toHaveLength(1)
  })

  it('AC13 삭제가 403이면 댓글 아래에 서버 message만 보여 주고 목록은 그대로다', async () => {
    postsApi.deleteComment.mockRejectedValue(
      apiError(403, { code: 'POST_004', message: '본인이 쓴 댓글만 수정·삭제할 수 있어요.' }),
    )
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    const wrapper = mountItem({ mine: true })

    await wrapper.find('[data-action="delete-comment"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-role="comment-error"]').text()).toBe(
      '본인이 쓴 댓글만 수정·삭제할 수 있어요.',
    )
    expect(wrapper.emitted('changed')).toBeUndefined()
  })

  it('WP-13b AC12 회원에게만 "답글" 버튼이 있고 누르면 reply를 보낸다', async () => {
    expect(mountItem().find('[data-action="reply-comment"]').exists()).toBe(false)

    const wrapper = mountItem({ replyable: true })
    await wrapper.find('[data-action="reply-comment"]').trigger('click')

    expect(wrapper.emitted('reply')).toHaveLength(1)
  })

  it('ST-1 머리 줄 글자 버튼은 640px 미만에서 44px 이상 누를 자리가 있다 (UC-9 U8)', () => {
    const touch = ['min-h-11', 'min-w-11', 'sm:min-h-0', 'sm:min-w-0']
    const others = mountItem({ replyable: true, reportable: true, admin: true })
    const own = mountItem({ mine: true })
    const buttons = [
      ...['reply-comment', 'report-comment', 'admin-delete-comment'].map((a) =>
        others.find(`[data-action="${a}"]`),
      ),
      ...['edit-comment', 'delete-comment'].map((a) => own.find(`[data-action="${a}"]`)),
    ]

    for (const button of buttons) expect(button.classes()).toEqual(expect.arrayContaining(touch))
  })

  it('WP-13b AC12 답글은 들여쓰고 "@닉네임"을 앞에 붙이며 #comment-{id}로 찾을 수 있다', () => {
    const wrapper = mountItem({
      comment: comment({ id: 140, parentId: 101, replyToNickname: '코딩새싹', content: '저도요' }),
      replyable: true,
    })

    const li = wrapper.find('li')
    expect(li.attributes('id')).toBe('comment-140')
    expect(li.attributes('data-reply')).toBe('true')
    expect(li.classes()).toContain('ps-6')
    expect(wrapper.find('[data-role="reply-to"]').text()).toBe('@코딩새싹')
    expect(wrapper.find('[data-role="comment-content"]').text()).toContain('저도요')
  })

  it('WP-13b AC12 자리표시 댓글은 "삭제된 댓글이에요"만 보이고 버튼이 없다', () => {
    const wrapper = mountItem({
      comment: comment({ content: '', authorId: null, authorNickname: null, deleted: true }),
      mine: false,
      replyable: true,
    })

    expect(wrapper.text()).toBe('삭제된 댓글이에요')
    expect(wrapper.findAll('button')).toHaveLength(0)
    expect(wrapper.find('[data-role="comment-author"]').exists()).toBe(false)
  })
})

describe('CommentItem 관리자 삭제·신고 (WP-13b AC22·AC23)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  afterEach(() => {
    document.body.innerHTML = ''
  })

  const mountAttached = (props) =>
    mount(CommentItem, {
      props: { comment: comment(), postId: 42, mine: false, editing: false, ...props },
      global: { stubs: { RouterLink: RouterLinkStub } },
      attachTo: document.body,
    })
  const dialog = () => document.querySelector('[role="dialog"]')
  const dialogButton = (label) =>
    [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)

  it('AC22 관리자는 남의 댓글을 확인창으로 물은 뒤 지우고 changed를 보낸다', async () => {
    postsApi.deleteComment.mockResolvedValue()
    const wrapper = mountAttached({ admin: true, reportable: true })

    expect(wrapper.find('[data-action="edit-comment"]').exists()).toBe(false)
    await wrapper.find('[data-action="admin-delete-comment"]').trigger('click')
    await flushPromises()
    dialogButton('삭제').click()
    await flushPromises()

    expect(postsApi.deleteComment).toHaveBeenCalledWith(42, 101)
    expect(wrapper.emitted('changed')).toHaveLength(1)
    wrapper.unmount()
  })

  it('AC23 남의 댓글은 신고할 수 있고 실패하면 확인창 안에 알린다', async () => {
    postsApi.reportComment
      .mockRejectedValueOnce(
        apiError(400, { code: 'POST_005', message: '본인 글·댓글은 신고할 수 없어요.' }),
      )
      .mockResolvedValueOnce()
    const wrapper = mountAttached({ reportable: true })

    await wrapper.find('[data-action="report-comment"]').trigger('click')
    await flushPromises()
    dialogButton('신고하기').click()
    await flushPromises()
    expect(dialog().querySelector('[role="alert"]').textContent).toContain('사유를 골라 주세요')
    expect(postsApi.reportComment).not.toHaveBeenCalled()

    dialog().querySelector('input[value="SPAM"]').click()
    await flushPromises()
    dialogButton('신고하기').click()
    await flushPromises()
    expect(dialog().querySelector('[role="alert"]').textContent).toContain('본인 글·댓글은')

    dialogButton('신고하기').click()
    await flushPromises()
    expect(postsApi.reportComment).toHaveBeenLastCalledWith(42, 101, 'SPAM')
    expect(dialog()).toBeNull()
    expect(wrapper.find('[data-message="reported"]').text()).toBe('신고했어요')
    wrapper.unmount()
  })

  it('AC23 내 댓글·자리표시에는 신고·관리자 삭제가 없다', () => {
    expect(
      mountItem({ mine: true, reportable: false, admin: true })
        .find('[data-action="report-comment"]')
        .exists(),
    ).toBe(false)
    const placeholder = mountItem({
      comment: comment({ deleted: true, content: '', authorId: null, authorNickname: null }),
      admin: true,
      reportable: true,
    })
    expect(placeholder.findAll('button')).toHaveLength(0)
  })
})

describe('CommentItem 알림 댓글 형광펜 (NU-1h AC-H1)', () => {
  afterEach(restoreBrowserMocks)

  it('NU1h AC-H1 UX18 AC18 캐릭터 얼굴 + 본문, 강조가 아니면 형광펜이 없다', () => {
    const wrapper = mountItem()
    expect(wrapper.find('li > [data-way="face"]').attributes('aria-hidden')).toBe('true')
    expect(wrapper.find('[data-role="comment-mark"]').exists()).toBe(false)
    expect(wrapper.find('li').attributes('data-highlighted')).toBeUndefined()
  })

  it('NU1h AC-H1 알림에서 연 댓글(highlighted)은 화면에 들어오면 본문에 형광펜을 한 번 칠하고, 강조가 풀려도 남는다', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    const wrapper = mountItem({ highlighted: true })
    expect(wrapper.find('li').attributes('data-highlighted')).toBe('true')
    const mark = () => wrapper.find('[data-role="comment-mark"]')
    expect(mark().classes()).not.toContain('hl-sweep')
    await nextTick()
    observers.forEach((io) => io.emit(true))
    await nextTick()
    expect(mark().classes()).toEqual(expect.arrayContaining(['hl-sweep', 'text-on-highlight']))
    expect(mark().text()).toBe('첫 줄\n<b>둘째</b> 줄')

    await wrapper.setProps({ highlighted: false })
    expect(wrapper.find('li').attributes('data-highlighted')).toBeUndefined()
    expect(mark().classes()).toContain('hl-sweep')
  })

  it('NU1h AC-H1 동작 줄이기면 형광펜이 칠해진 채로 보인다', () => {
    mockMatchMedia(REDUCED)
    mockIntersectionObserver()
    const wrapper = mountItem({ highlighted: true })
    const mark = wrapper.find('[data-role="comment-mark"]')
    expect(mark.classes()).toContain('hl-sweep')
    expect(mark.attributes('style')).toContain('animation: none')
  })
})
