import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PostComments from '@/components/community/PostComments.vue'
import * as postsApi from '@/api/posts'
import { useAuthStore } from '@/stores/auth'
import { deferred } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/posts')

function comment(id, partial) {
  return {
    id,
    content: `댓글 ${id}`,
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

function loginAs(id) {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id, nickname: '회원', level: 'JUNIOR', role: 'USER' },
  })
}

async function mountComments({ userId } = {}) {
  setActivePinia(createPinia())
  if (userId) loginAs(userId)
  const wrapper = mount(PostComments, {
    props: { postId: 42 },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return wrapper
}

const ids = (wrapper) =>
  wrapper.findAll('[data-comment-id]').map((li) => Number(li.attributes('data-comment-id')))

describe('PostComments (F-18 AC11~AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('AC11 "댓글 N"과 댓글을 서버 순서(오래된순) 그대로 보여 준다', async () => {
    postsApi.fetchComments.mockResolvedValue({
      items: [comment(1), comment(2), comment(3)],
      total: 3,
    })

    const wrapper = await mountComments()

    expect(postsApi.fetchComments).toHaveBeenCalledWith(42)
    expect(wrapper.find('h2').text()).toBe('댓글 3')
    expect(ids(wrapper)).toEqual([1, 2, 3])
    expect(wrapper.find('[data-role="comments-truncated"]').exists()).toBe(false)
  })

  it('AC11 0건이면 "첫 댓글을 남겨 주세요"를 보여 준다', async () => {
    postsApi.fetchComments.mockResolvedValue({ items: [], total: 0 })

    const wrapper = await mountComments()

    expect(wrapper.find('h2').text()).toBe('댓글 0')
    expect(wrapper.find('[data-role="comments-empty"]').text()).toBe('첫 댓글을 남겨 주세요')
  })

  it('AC11 불러오기에 실패하면 댓글 절 안에 서버 message를 보여 준다', async () => {
    postsApi.fetchComments.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류가 발생했습니다.' }),
    )

    const wrapper = await mountComments()

    expect(wrapper.find('[data-role="comments-error"]').text()).toBe('서버 오류가 발생했습니다.')
    expect(wrapper.find('[data-comment-id]').exists()).toBe(false)
  })

  it('AC11 #208 total이 items 수보다 크면 목록 위에 "이전 댓글 n개는 보이지 않아요"를 붙인다', async () => {
    postsApi.fetchComments.mockResolvedValue({ items: [comment(13), comment(14)], total: 14 })

    const wrapper = await mountComments()

    expect(wrapper.find('h2').text()).toBe('댓글 14')
    const notice = wrapper.find('[data-role="comments-truncated"]')
    expect(notice.text()).toBe('이전 댓글 12개는 보이지 않아요')
    // 숨은 것은 오래된 댓글이라 목록 앞에 둔다
    const list = wrapper.find('[data-role="comment-list"]')
    expect(
      notice.element.compareDocumentPosition(list.element) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy()
  })

  it('AC12 비로그인은 입력창 대신 "로그인하고 댓글 남기기" 링크를 본다', async () => {
    postsApi.fetchComments.mockResolvedValue({ items: [comment(1)], total: 1 })

    const wrapper = await mountComments()

    expect(wrapper.find('textarea').exists()).toBe(false)
    const login = wrapper
      .findAllComponents(RouterLinkStub)
      .find((link) => link.attributes('data-action') === 'login-to-comment')
    expect(login.text()).toBe('로그인하고 댓글 남기기')
    expect(login.props('to')).toEqual({ path: '/login', query: { redirect: '/community/42' } })
    expect(wrapper.find('[data-action="edit-comment"]').exists()).toBe(false)
  })

  it('AC12 회원이 "등록"하면 createComment 후 입력창을 비우고 목록만 다시 불러온다', async () => {
    postsApi.fetchComments
      .mockResolvedValueOnce({ items: [], total: 0 })
      .mockResolvedValueOnce({ items: [comment(5, { content: '답' })], total: 1 })
    let resolveCreate
    postsApi.createComment.mockReturnValue(new Promise((resolve) => (resolveCreate = resolve)))
    const wrapper = await mountComments({ userId: 9 })

    expect(wrapper.find('[data-action="login-to-comment"]').exists()).toBe(false)
    await wrapper.find('textarea').setValue('답')
    await wrapper.find('form').trigger('submit')
    expect(wrapper.find('[data-action="submit"]').attributes('disabled')).toBeDefined()

    resolveCreate(comment(5, { content: '답' }))
    await flushPromises()

    expect(postsApi.createComment).toHaveBeenCalledWith(42, { content: '답' })
    expect(postsApi.fetchComments).toHaveBeenCalledTimes(2)
    expect(wrapper.find('textarea').element.value).toBe('')
    expect(wrapper.find('h2').text()).toBe('댓글 1')
    expect(ids(wrapper)).toEqual([5])
  })

  it('AC12 #210 목록을 받을 때마다 댓글 수를 count로 알리고, 실패하면 알리지 않는다', async () => {
    postsApi.fetchComments
      .mockResolvedValueOnce({ items: [], total: 0 })
      .mockResolvedValueOnce({ items: [comment(5)], total: 1 })
      .mockRejectedValueOnce(apiError(500, { message: '서버 오류입니다.' }))
    postsApi.createComment.mockResolvedValue(comment(5))
    const wrapper = await mountComments({ userId: 9 })
    expect(wrapper.emitted('count')).toEqual([[0]])

    await wrapper.find('textarea').setValue('답')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.emitted('count')).toEqual([[0], [1]])

    await wrapper.find('textarea').setValue('또')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.emitted('count')).toEqual([[0], [1]])
  })

  it('AC12 작성이 400이면 details.content를, 그 밖의 실패는 서버 message를 보여 주고 입력은 남긴다', async () => {
    postsApi.fetchComments.mockResolvedValue({ items: [], total: 0 })
    postsApi.createComment
      .mockRejectedValueOnce(
        apiError(400, {
          code: 'COMMON_400',
          message: '입력값이 올바르지 않아요.',
          details: { content: '댓글 내용을 입력해 주세요.' },
        }),
      )
      .mockRejectedValueOnce(
        apiError(404, { code: 'POST_404', message: '게시글을 찾을 수 없어요.' }),
      )
    const wrapper = await mountComments({ userId: 9 })
    await wrapper.find('textarea').setValue('답')

    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-role="field-error"]').text()).toBe('댓글 내용을 입력해 주세요.')

    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-role="field-error"]').exists()).toBe(false)
    expect(wrapper.find('[data-role="comment-form-error"]').text()).toBe('게시글을 찾을 수 없어요.')
    expect(wrapper.find('textarea').element.value).toBe('답')
    expect(postsApi.fetchComments).toHaveBeenCalledTimes(1)
  })

  it('AC13 내 댓글에만 수정·삭제가 보이고, 한 번에 한 댓글만 수정 중이다', async () => {
    postsApi.fetchComments.mockResolvedValue({
      items: [comment(1, { authorId: 7 }), comment(2), comment(3, { authorId: 7 })],
      total: 3,
    })
    const wrapper = await mountComments({ userId: 7 })

    const editButtons = () => wrapper.findAll('[data-action="edit-comment"]')
    expect(editButtons()).toHaveLength(2)
    expect(wrapper.find('[data-comment-id="2"] [data-action="delete-comment"]').exists()).toBe(
      false,
    )

    await wrapper.find('[data-comment-id="1"] [data-action="edit-comment"]').trigger('click')
    expect(wrapper.find('[data-comment-id="1"] textarea').exists()).toBe(true)

    await wrapper.find('[data-comment-id="3"] [data-action="edit-comment"]').trigger('click')
    expect(wrapper.find('[data-comment-id="1"] textarea').exists()).toBe(false)
    expect(wrapper.find('[data-comment-id="3"] textarea').exists()).toBe(true)

    await wrapper.find('[data-comment-id="3"] [data-action="cancel"]').trigger('click')
    expect(wrapper.find('[data-comment-id="3"] textarea').exists()).toBe(false)
  })

  it('AC13 수정을 저장하면 수정 상태를 끝내고 목록을 다시 불러온다', async () => {
    postsApi.fetchComments
      .mockResolvedValueOnce({ items: [comment(1, { authorId: 7 })], total: 1 })
      .mockResolvedValueOnce({
        items: [comment(1, { authorId: 7, content: '고침', edited: true })],
        total: 1,
      })
    postsApi.updateComment.mockResolvedValue(comment(1, { authorId: 7, content: '고침' }))
    const wrapper = await mountComments({ userId: 7 })

    await wrapper.find('[data-action="edit-comment"]').trigger('click')
    await wrapper.find('[data-comment-id="1"] textarea').setValue('고침')
    await wrapper.find('[data-comment-id="1"] form').trigger('submit')
    await flushPromises()

    expect(postsApi.updateComment).toHaveBeenCalledWith(42, 1, { content: '고침' })
    expect(postsApi.fetchComments).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-comment-id="1"] textarea').exists()).toBe(false)
    expect(wrapper.find('[data-role="comment-content"]').text()).toBe('고침')
    expect(wrapper.find('[data-role="edited"]').exists()).toBe(true)
  })

  it('AC13 삭제하면 목록을 다시 불러와 "댓글 N"이 줄어든다', async () => {
    postsApi.fetchComments
      .mockResolvedValueOnce({ items: [comment(1, { authorId: 7 }), comment(2)], total: 2 })
      .mockResolvedValueOnce({ items: [comment(2)], total: 1 })
    postsApi.deleteComment.mockResolvedValue(undefined)
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    const wrapper = await mountComments({ userId: 7 })

    await wrapper.find('[data-comment-id="1"] [data-action="delete-comment"]').trigger('click')
    await flushPromises()

    expect(postsApi.deleteComment).toHaveBeenCalledWith(42, 1)
    expect(wrapper.find('h2').text()).toBe('댓글 1')
    expect(ids(wrapper)).toEqual([2])
  })
})

describe('PostComments 늦은 응답 (V-4 AC6·AC7)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC6·AC7 이전 글의 늦은 실패와 사라진 뒤 온 응답은 상태를 바꾸지 않고 count를 올리지 않는다', async () => {
    const first = deferred()
    const second = deferred()
    postsApi.fetchComments.mockReturnValueOnce(first.promise).mockReturnValueOnce(second.promise)
    const wrapper = await mountComments()

    await wrapper.setProps({ postId: 43 })
    first.reject(apiError(500, { code: 'COMMON_500', message: '옛 댓글 실패' }))
    await flushPromises()
    const vm = wrapper.vm
    expect(vm.loadError).toBe('')
    expect(vm.loading).toBe(true)

    wrapper.unmount()
    second.resolve({ items: [comment(1)], total: 1 })
    await flushPromises()
    expect(vm.items).toEqual([])
    expect(wrapper.emitted('count')).toBeUndefined()
  })
})

describe('PostComments 답글 (WP-13b AC12)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  afterEach(() => {
    vi.restoreAllMocks()
    window.location.hash = ''
  })

  const THREAD = {
    items: [
      comment(1, { parentId: null }),
      comment(2, {
        parentId: 1,
        replyToNickname: '스프링러버',
        authorId: 7,
        authorNickname: '코딩새싹',
      }),
      comment(3, { parentId: null }),
    ],
    total: 3,
  }

  it('AC12 답글을 누르면 그 묶음 끝에 "@닉네임에게 답글" 입력창이 열리고 등록하면 parentId로 보낸다', async () => {
    postsApi.fetchComments.mockResolvedValue(THREAD)
    postsApi.createComment.mockResolvedValue(comment(4))
    const wrapper = await mountComments({ userId: 5 })

    await wrapper.find('[data-comment-id="2"] [data-action="reply-comment"]').trigger('click')

    const form = wrapper.find('[data-role="reply-form"]')
    expect(form.exists()).toBe(true)
    // 묶음(1, 2) 끝 = 2 바로 뒤, 3 앞
    const order = wrapper
      .findAll('[data-comment-id], [data-role="reply-form"]')
      .map((el) => el.attributes('data-comment-id') ?? 'form')
    expect(order).toEqual(['1', '2', 'form', '3'])
    expect(form.find('textarea').attributes('placeholder')).toBe('@코딩새싹에게 답글')

    await form.find('textarea').setValue('고마워요')
    await form.find('form').trigger('submit')
    await flushPromises()

    expect(postsApi.createComment).toHaveBeenCalledWith(42, { content: '고마워요', parentId: 2 })
    expect(postsApi.fetchComments).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-role="reply-form"]').exists()).toBe(false)
  })

  it('AC12 답글 입력창은 취소로 닫고, 비회원에게는 답글 버튼이 없다', async () => {
    postsApi.fetchComments.mockResolvedValue(THREAD)
    const member = await mountComments({ userId: 5 })
    await member.find('[data-comment-id="1"] [data-action="reply-comment"]').trigger('click')
    await member.find('[data-role="reply-form"] [data-action="cancel"]').trigger('click')
    expect(member.find('[data-role="reply-form"]').exists()).toBe(false)

    const guest = await mountComments()
    expect(guest.find('[data-action="reply-comment"]').exists()).toBe(false)
  })

  it('AC12 자리표시는 "이전 댓글 n개" 계산에서 뺀다 (total은 자리표시 제외 수)', async () => {
    // 살아 있는 댓글 3개 중 2개(답글)만 받았고 자리표시 1개가 함께 왔다 → 안 보이는 것은 1개
    postsApi.fetchComments.mockResolvedValue({
      items: [
        comment(1, { deleted: true, content: '', authorId: null, authorNickname: null }),
        comment(2, { parentId: 1 }),
        comment(3, { parentId: 1 }),
      ],
      total: 3,
    })
    const wrapper = await mountComments()

    expect(wrapper.find('h2').text()).toBe('댓글 3')
    expect(wrapper.find('[data-role="comments-truncated"]').text()).toBe(
      '이전 댓글 1개는 보이지 않아요',
    )
  })

  it('AC12 #comment-{id}로 들어오면 그 댓글로 스크롤하고 잠깐 강조한다', async () => {
    const scrollIntoView = vi.fn()
    Element.prototype.scrollIntoView = scrollIntoView
    postsApi.fetchComments.mockResolvedValue(THREAD)

    setActivePinia(createPinia())
    const wrapper = mount(PostComments, {
      props: { postId: 42, hash: '#comment-2' },
      global: { stubs: { RouterLink: RouterLinkStub } },
      attachTo: document.body,
    })
    await flushPromises()

    expect(scrollIntoView).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-comment-id="2"]').attributes('data-highlighted')).toBe('true')
    wrapper.unmount()
    delete Element.prototype.scrollIntoView
  })

  it('AC12 #408 같은 글에서 #comment-{id}로 바뀌면 댓글을 다시 받아 새 답글로 스크롤하고 강조한다', async () => {
    const scrollIntoView = vi.fn()
    Element.prototype.scrollIntoView = scrollIntoView
    const withNewReply = {
      items: [...THREAD.items.slice(0, 2), comment(4, { parentId: 1 }), THREAD.items[2]],
      total: 4,
    }
    postsApi.fetchComments.mockResolvedValueOnce(THREAD).mockResolvedValueOnce(withNewReply)

    setActivePinia(createPinia())
    const wrapper = mount(PostComments, {
      props: { postId: 42, hash: '' },
      global: { stubs: { RouterLink: RouterLinkStub } },
      attachTo: document.body,
    })
    await flushPromises()
    expect(scrollIntoView).not.toHaveBeenCalled()

    await wrapper.setProps({ hash: '#comment-4' })
    await flushPromises()

    expect(postsApi.fetchComments).toHaveBeenCalledTimes(2)
    expect(ids(wrapper)).toEqual([1, 2, 4, 3])
    expect(scrollIntoView).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-comment-id="4"]').attributes('data-highlighted')).toBe('true')
    wrapper.unmount()
    delete Element.prototype.scrollIntoView
  })

  it('AC12 #408 다른 글의 #comment-{id}로 옮기면 그 글의 목록에서 스크롤하고 강조한다', async () => {
    const scrollIntoView = vi.fn()
    Element.prototype.scrollIntoView = scrollIntoView
    postsApi.fetchComments.mockImplementation(async (postId) =>
      postId === 42 ? THREAD : { items: [comment(9, { parentId: null })], total: 1 },
    )

    setActivePinia(createPinia())
    const wrapper = mount(PostComments, {
      props: { postId: 42, hash: '#comment-2' },
      global: { stubs: { RouterLink: RouterLinkStub } },
      attachTo: document.body,
    })
    await flushPromises()
    expect(scrollIntoView).toHaveBeenCalledTimes(1)

    // 상세 화면은 글이 바뀌면 이 절을 새로 마운트하지만, 컴포넌트를 유지한 채 해시·글이 차례로 바뀌어도 맞게 동작한다 (방어)
    await wrapper.setProps({ hash: '#comment-9' })
    await flushPromises()
    await wrapper.setProps({ postId: 43 })
    await flushPromises()

    expect(scrollIntoView).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-comment-id="9"]').attributes('data-highlighted')).toBe('true')
    wrapper.unmount()
    delete Element.prototype.scrollIntoView
  })

  it('AC12 #408 답글 저장 중 다른 댓글의 답글 창을 열면 이전 저장 응답이 새 창과 초안을 닫지 않는다', async () => {
    postsApi.fetchComments.mockResolvedValue(THREAD)
    const saving = deferred()
    postsApi.createComment.mockReturnValueOnce(saving.promise)
    const wrapper = await mountComments({ userId: 5 })

    await wrapper.find('[data-comment-id="1"] [data-action="reply-comment"]').trigger('click')
    await wrapper.find('[data-role="reply-form"] textarea').setValue('첫 답글')
    await wrapper.find('[data-role="reply-form"] form').trigger('submit')

    await wrapper.find('[data-comment-id="3"] [data-action="reply-comment"]').trigger('click')
    await wrapper.find('[data-role="reply-form"] textarea').setValue('두 번째 초안')

    saving.resolve(comment(4))
    await flushPromises()

    const form = wrapper.find('[data-role="reply-form"]')
    expect(form.exists()).toBe(true)
    expect(form.find('textarea').attributes('placeholder')).toBe('@스프링러버에게 답글')
    expect(form.find('textarea').element.value).toBe('두 번째 초안')
    // 새 창은 저장 중으로 묶이지 않는다
    expect(form.find('button[type="submit"]').attributes('disabled')).toBeUndefined()
    const order = wrapper
      .findAll('[data-comment-id], [data-role="reply-form"]')
      .map((el) => el.attributes('data-comment-id') ?? 'form')
    expect(order).toEqual(['1', '2', '3', 'form'])
  })

  it('AC12 #408 답글 저장 중 다른 답글 창으로 옮긴 뒤 이전 답글이 실패하면 댓글 절 오류로 알린다', async () => {
    postsApi.fetchComments.mockResolvedValue(THREAD)
    const saving = deferred()
    postsApi.createComment.mockReturnValueOnce(saving.promise)
    const wrapper = await mountComments({ userId: 5 })

    await wrapper.find('[data-comment-id="1"] [data-action="reply-comment"]').trigger('click')
    await wrapper.find('[data-role="reply-form"] textarea').setValue('첫 답글')
    await wrapper.find('[data-role="reply-form"] form').trigger('submit')
    await wrapper.find('[data-comment-id="3"] [data-action="reply-comment"]').trigger('click')

    saving.reject(apiError(500, { code: 'COMMON_500', message: '서버 오류' }))
    await flushPromises()

    expect(wrapper.find('[data-role="comment-form-error"]').text()).toContain(
      '이전 답글을 등록하지 못했어요',
    )
    expect(wrapper.find('[data-role="reply-error"]').exists()).toBe(false)
    expect(wrapper.find('[data-role="reply-form"]').exists()).toBe(true)
  })
})

describe('PostComments 답글 초안·다시 시도 (화면 점검 10·12)', () => {
  beforeEach(() => vi.resetAllMocks())
  const thread = {
    items: [comment(1), comment(3), comment(5, { authorId: 5, authorNickname: '나' })],
    total: 3,
  }
  const openReply = (wrapper, id) =>
    wrapper.get(`[data-comment-id="${id}"] [data-action="reply-comment"]`).trigger('click')
  const box = (wrapper) => wrapper.get('[data-role="reply-form"] textarea')

  it('점검10 다른 댓글의 답글로 옮겼다 돌아와도 쓰던 답글이 남고, 취소하면 지운다', async () => {
    postsApi.fetchComments.mockResolvedValue(thread)
    const wrapper = await mountComments({ userId: 5 })
    await openReply(wrapper, 1)
    await box(wrapper).setValue('첫 답글')
    await openReply(wrapper, 3)
    expect(box(wrapper).element.value).toBe('')
    await box(wrapper).setValue('둘째 답글')
    await openReply(wrapper, 1)
    expect(box(wrapper).element.value).toBe('첫 답글')

    await wrapper.get('[data-role="reply-form"] [data-action="cancel"]').trigger('click')
    await openReply(wrapper, 1)
    expect(box(wrapper).element.value).toBe('')
    await openReply(wrapper, 3)
    expect(box(wrapper).element.value).toBe('둘째 답글')
  })

  it('점검10 등록한 답글의 글은 다시 열어도 남지 않는다', async () => {
    postsApi.fetchComments.mockResolvedValue(thread)
    postsApi.createComment.mockResolvedValue(comment(9))
    const wrapper = await mountComments({ userId: 5 })
    await openReply(wrapper, 1)
    await box(wrapper).setValue('보낼 답글')
    await wrapper.get('[data-role="reply-form"] form').trigger('submit')
    await flushPromises()
    await openReply(wrapper, 1)
    expect(box(wrapper).element.value).toBe('')
  })

  it('점검12 댓글을 못 불러오면 다시 시도로 다시 받는다', async () => {
    postsApi.fetchComments.mockRejectedValueOnce(apiError(500, { message: '서버 오류입니다.' }))
    postsApi.fetchComments.mockResolvedValue(thread)
    const wrapper = await mountComments()
    await wrapper.get('[data-action="retry-comments"]').trigger('click')
    await flushPromises()
    expect(ids(wrapper)).toEqual([1, 3, 5])
    expect(wrapper.find('[data-role="comments-error"]').exists()).toBe(false)
  })
})
