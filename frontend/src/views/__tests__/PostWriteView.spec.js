import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import PostWriteView from '@/views/community/PostWriteView.vue'
import * as postsApi from '@/api/posts'
import * as analysesApi from '@/api/analyses'
import * as conceptsApi from '@/api/concepts'
import { useAuthStore } from '@/stores/auth'
import { apiError, deferred, mountAt } from './viewTestUtils'

vi.mock('@/api/posts')
vi.mock('@/api/analyses')
vi.mock('@/api/concepts')

const login = () =>
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 7, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })

function detail(partial) {
  return {
    id: 42,
    boardType: 'REVIEW',
    title: '원래 제목',
    content: '원래 본문',
    authorId: 7,
    authorNickname: '코딩초보',
    viewCount: 3,
    commentCount: 0,
    analysis: null,
    concept: {
      id: 12,
      viewable: true,
      name: 'JWT',
      category: 'security',
      difficulty: 'JUNIOR',
      summary: '요약',
    },
    createdAt: '2026-11-20T14:02:11+09:00',
    updatedAt: '2026-11-20T14:02:11+09:00',
    ...partial,
  }
}

// 테스트가 끝나면 화면을 내린다 (남은 화면의 beforeunload·라우터 가드가 다음 테스트에 섞이지 않게)
const mountedWrappers = []
afterEach(() => {
  mountedWrappers.splice(0).forEach((w) => w.unmount())
})

async function mountWrite(path = '/community/write') {
  const mounted = await mountAt(PostWriteView, path, { beforeNavigate: login })
  mountedWrappers.push(mounted.wrapper)
  await flushPromises()
  return mounted
}

async function fillForm(wrapper, { title = '제목', content = '본문' } = {}) {
  await wrapper.find('input[name="title"]').setValue(title)
  await wrapper.find('textarea[name="content"]').setValue(content)
}

// 떠나기 확인 (WP-12a AC16·AC17: window.confirm 대신 useLeaveGuard + ConfirmDialog)
const leaveDialog = () => document.querySelector('[role="dialog"]')
const dialogButton = (label) =>
  [...leaveDialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)

const submitButton = (wrapper) => wrapper.find('button[type="submit"]')
const submitForm = async (wrapper) => {
  await wrapper.find('form').trigger('submit')
  await flushPromises()
}

describe('PostWriteView (UC-9 AC11·AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('UC-9 AC11 제목·본문이 비면 버튼 아래에 빠진 것을 적고 버튼이 그 줄을 가리킨다', async () => {
    const { wrapper } = await mountWrite()
    const line = () => wrapper.find('[data-message="submit-missing"]')

    expect(line().text()).toBe('제목·본문을 써야 등록할 수 있어요.')
    expect(submitButton(wrapper).attributes('aria-describedby')).toBe(line().attributes('id'))
    await wrapper.find('input[name="title"]').setValue('제목')
    expect(line().text()).toBe('본문을 써야 등록할 수 있어요.')
    await fillForm(wrapper)
    expect(line().exists()).toBe(false)
  })

  it('UC-9 AC14 수정할 글을 불러오지 못하면 "다시 시도"로 다시 불러 폼을 띄운다', async () => {
    postsApi.fetchPost.mockRejectedValueOnce(apiError(500, { message: '서버 오류입니다.' }))
    postsApi.fetchPost.mockResolvedValue(detail())
    const { wrapper } = await mountWrite('/community/42/edit')
    expect(wrapper.find('form').exists()).toBe(false)

    await wrapper.find('[data-action="retry-load"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('input[name="title"]').element.value).toBe('원래 제목')
  })
})

describe('PostWriteView (F-17 AC17·AC18)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('UX-17 AC39 글을 올린 뒤 뒤로 가면 빈 글쓰기 폼이 아니라 그 앞 화면이다', async () => {
    postsApi.createPost.mockResolvedValue({ id: 42 })
    const { wrapper, router } = await mountWrite('/terms')
    await router.push('/community/write')
    await fillForm(wrapper)
    await submitForm(wrapper)
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/community/42'), {
      timeout: 5000,
    })

    router.back()
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/terms'))
  })

  it('AC17 게시판(기본 Q&A)·제목·본문을 입력해 등록하면 createPost 후 그 글로 간다', async () => {
    postsApi.createPost.mockResolvedValue({ id: 42 })
    const { wrapper, router } = await mountWrite()

    expect(wrapper.find('input[name="boardType"][value="QNA"]').element.checked).toBe(true)
    await wrapper.find('input[name="boardType"][value="FREE"]').setValue(true)
    await fillForm(wrapper, { title: '스터디 하실 분', content: '같이 해요' })
    await submitForm(wrapper)

    expect(postsApi.createPost).toHaveBeenCalledWith({
      boardType: 'FREE',
      title: '스터디 하실 분',
      content: '같이 해요',
      analysisId: null,
      conceptId: null,
    })
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/community/42'), {
      timeout: 5000,
    })
    expect(leaveDialog()).toBeNull()
  })

  it('AC17 제목·본문이 공백뿐이면 등록이 비활성이고 길이 제한과 본문 글자 수를 보여 준다', async () => {
    const { wrapper } = await mountWrite()

    expect(wrapper.find('input[name="title"]').attributes('maxlength')).toBe('100')
    expect(wrapper.find('textarea[name="content"]').attributes('maxlength')).toBe('5000')
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    await fillForm(wrapper, { title: '   ', content: '본문' })
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    await fillForm(wrapper, { title: '제목', content: ' \n ' })
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    await fillForm(wrapper, { title: '제목', content: '본문입니다' })
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
    expect(wrapper.find('[data-role="content-count"]').text()).toBe('5/5000')
  })

  it('UX-17 AC39 등록을 기다리는 사이 떠났으면 새 글로 끌어오지 않는다', async () => {
    let answer
    postsApi.createPost.mockReturnValue(new Promise((r) => (answer = r)))
    const { wrapper, router } = await mountWrite()
    await fillForm(wrapper)
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    wrapper.unmount()
    mountedWrappers.length = 0
    await router.push('/concepts')
    answer({ id: 42 })
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/concepts')
  })

  it('AC17 고른 첨부를 보내고 저장 중에는 버튼이 비활성이다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue({
      items: [
        { id: 15, title: '쇼핑몰 과제', projectName: 'shop', status: 'DONE', isPublic: true },
      ],
      page: 1,
      size: 100,
      total: 1,
    })
    let resolve
    postsApi.createPost.mockReturnValue(new Promise((r) => (resolve = r)))
    const { wrapper, router } = await mountWrite()

    await wrapper.find('input[name="attachmentMode"][value="analysis"]').setValue(true)
    await flushPromises()
    await wrapper.find('select[name="analysisId"]').setValue('15')
    await fillForm(wrapper)
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    expect(postsApi.createPost.mock.calls[0][0]).toMatchObject({ analysisId: 15, conceptId: null })
    resolve({ id: 43 })
    await flushPromises()
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/community/43'), {
      timeout: 5000,
    })
  })

  it('AC17 400이면 details를 필드 아래에, 첨부 오류는 첨부 아래에, 그 밖은 서버 message를 보여 준다', async () => {
    const { wrapper } = await mountWrite()
    await fillForm(wrapper)

    postsApi.createPost.mockRejectedValueOnce(
      apiError(400, {
        code: 'COMMON_400',
        message: '요청 값이 올바르지 않아요.',
        details: {
          title: '제목은 100자 이하로 입력해 주세요.',
          conceptId: '하나만 첨부할 수 있어요.',
        },
      }),
    )
    await submitForm(wrapper)
    expect(wrapper.find('[data-field="title"] [data-error]').text()).toBe(
      '제목은 100자 이하로 입력해 주세요.',
    )
    expect(wrapper.find('[data-error="attachment"]').text()).toBe('하나만 첨부할 수 있어요.')

    postsApi.createPost.mockRejectedValueOnce(
      apiError(400, { code: 'POST_002', message: '첨부할 수 없는 개념 카드예요.' }),
    )
    await submitForm(wrapper)
    expect(wrapper.find('[data-field="title"] [data-error]').exists()).toBe(false)
    expect(wrapper.find('[data-error="attachment"]').text()).toBe('첨부할 수 없는 개념 카드예요.')

    postsApi.createPost.mockRejectedValueOnce(apiError(500, { message: '서버 오류입니다.' }))
    await submitForm(wrapper)
    expect(wrapper.find('[role="alert"]').text()).toBe('서버 오류입니다.')
  })

  it('AC17 WP-12a AC16 입력이 있는 채로 떠나려 하면 확인창을 띄우고 머물기면 그대로, 떠나기면 이동한다', async () => {
    const empty = await mountWrite()
    await empty.router.push('/community')
    expect(leaveDialog()).toBeNull()
    expect(empty.router.currentRoute.value.path).toBe('/community')

    const { wrapper, router } = await mountWrite()
    await fillForm(wrapper, { title: '쓰던 글', content: '' })
    let nav = router.push('/community')
    await flushPromises()
    expect(leaveDialog().textContent).toContain('작성 중인 내용이 사라져요')
    dialogButton('머물기').click()
    await nav
    expect(router.currentRoute.value.path).toBe('/community/write')
    expect(wrapper.find('input[name="title"]').element.value).toBe('쓰던 글')

    nav = router.push('/community')
    await flushPromises()
    dialogButton('떠나기').click()
    await nav
    expect(router.currentRoute.value.path).toBe('/community')
  })

  it('WP-12a AC17 입력이 있으면 새로고침·탭 닫기에 브라우저 기본 경고를 띄우고, 등록 성공 뒤에는 묻지 않는다', async () => {
    postsApi.createPost.mockResolvedValue({ id: 99 })
    postsApi.fetchPost.mockResolvedValue(detail({ id: 99 }))
    const unload = () => {
      const event = new Event('beforeunload', { cancelable: true })
      window.dispatchEvent(event)
      return event
    }
    const { wrapper, router } = await mountWrite()
    expect(unload().defaultPrevented).toBe(false)
    await fillForm(wrapper)
    expect(unload().defaultPrevented).toBe(true)
    await submitForm(wrapper)
    expect(router.currentRoute.value.path).toBe('/community/99')
    expect(leaveDialog()).toBeNull()
    expect(unload().defaultPrevented).toBe(false)
  })

  it('WP-12b AC20 ?board=FREE로 들어오면 게시판이 "자유"로 골라져 있고, 손대지 않았으면 떠날 때 묻지 않는다', async () => {
    const { wrapper, router } = await mountWrite('/community/write?board=FREE')

    expect(wrapper.find('input[name="boardType"][value="FREE"]').element.checked).toBe(true)
    await router.push('/community')
    expect(leaveDialog()).toBeNull()
    expect(router.currentRoute.value.path).toBe('/community')
  })

  it.each(['NOTICE', 'free', ''])(
    'WP-12b AC20 ?board=%s처럼 허용 값이 아니면 기본 게시판(Q&A)이다',
    async (board) => {
      const { wrapper } = await mountWrite(`/community/write?board=${board}`)
      expect(wrapper.find('input[name="boardType"][value="QNA"]').element.checked).toBe(true)
    },
  )

  it('AC18 ?conceptId=·?analysisId=로 들어오면 첨부를 미리 채운다', async () => {
    conceptsApi.fetchConcept.mockResolvedValue({ id: 12, name: 'JWT', category: 'security' })
    postsApi.createPost.mockResolvedValue({ id: 50 })
    const { wrapper } = await mountWrite('/community/write?conceptId=12')

    expect(conceptsApi.fetchConcept).toHaveBeenCalledWith(12)
    expect(wrapper.find('[data-role="attachment-chip"]').text()).toContain('JWT')
    await fillForm(wrapper)
    await submitForm(wrapper)
    expect(postsApi.createPost.mock.calls[0][0]).toMatchObject({ analysisId: null, conceptId: 12 })

    analysesApi.fetchAnalysis.mockResolvedValue({
      id: 15,
      title: '쇼핑몰 과제',
      projectName: 'shop',
      status: 'DONE',
      isPublic: true,
      mine: true,
    })
    const withAnalysis = await mountWrite('/community/write?analysisId=15')
    expect(analysesApi.fetchAnalysis).toHaveBeenCalledWith(15)
    expect(withAnalysis.wrapper.find('[data-role="attachment-chip"]').text()).toContain(
      '쇼핑몰 과제',
    )
  })

  it('AC18 #207 ?analysisId=가 남의 분석이면 공개여도 첨부하지 않고 안내한다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue({
      id: 15,
      title: '남의 과제',
      projectName: 'shop',
      status: 'DONE',
      isPublic: true,
      mine: false,
    })
    postsApi.createPost.mockResolvedValue({ id: 50 })
    const { wrapper } = await mountWrite('/community/write?analysisId=15')

    expect(wrapper.text()).toContain('첨부할 수 없는 항목이라 빼고 열었어요')
    expect(wrapper.find('[data-role="attachment-chip"]').exists()).toBe(false)
    await fillForm(wrapper)
    await submitForm(wrapper)
    expect(postsApi.createPost.mock.calls[0][0]).toMatchObject({ analysisId: null })
  })

  it('AC18 #206 ?analysisId=가 내 비공개 분석이면 첨부하지 않고 안내한다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue({
      id: 15,
      title: '비밀 과제',
      projectName: 'shop',
      status: 'DONE',
      isPublic: false,
      mine: true,
    })
    const { wrapper } = await mountWrite('/community/write?analysisId=15')

    expect(wrapper.text()).toContain('첨부할 수 없는 항목이라 빼고 열었어요')
    expect(wrapper.find('[data-role="attachment-chip"]').exists()).toBe(false)
  })

  it('AC17·AC18 미리 채울 첨부를 불러오는 동안은 폼을 열지 않아 입력이 기준 상태에 묻히지 않는다', async () => {
    let resolve
    conceptsApi.fetchConcept.mockReturnValue(new Promise((r) => (resolve = r)))
    const { wrapper } = await mountWrite('/community/write?conceptId=12')

    expect(wrapper.text()).toContain('불러오는 중')
    expect(wrapper.find('form').exists()).toBe(false)

    resolve({ id: 12, name: 'JWT', category: 'security' })
    await flushPromises()
    expect(wrapper.find('[data-role="attachment-chip"]').text()).toContain('JWT')
    await fillForm(wrapper)
    expect(submitButton(wrapper).element.disabled).toBe(false)
  })

  it('AC18 미리 채울 첨부를 불러오지 못하면 첨부 없이 열고 안내한다', async () => {
    conceptsApi.fetchConcept.mockRejectedValue(apiError(404, { code: 'CONCEPT_404' }))
    const { wrapper, router } = await mountWrite('/community/write?conceptId=99')

    expect(wrapper.text()).toContain('첨부할 수 없는 항목이라 빼고 열었어요')
    expect(wrapper.find('[data-role="attachment-chip"]').exists()).toBe(false)

    analysesApi.fetchAnalysis.mockResolvedValue({ id: 16, title: '진행 중', status: 'EXPLAINING' })
    const running = await mountWrite('/community/write?analysisId=16')
    expect(running.wrapper.text()).toContain('첨부할 수 없는 항목이라 빼고 열었어요')

    // 미리 채우기만 한 상태는 입력으로 보지 않는다
    await router.push('/community')
    expect(leaveDialog()).toBeNull()
  })

  it('AC18 자기 글의 edit은 글 값으로 폼을 채우고 "저장"하면 updatePost 후 그 글로 간다', async () => {
    postsApi.fetchPost.mockResolvedValue(detail())
    postsApi.updatePost.mockResolvedValue(detail({ title: '바뀐 제목' }))
    const { wrapper, router } = await mountWrite('/community/42/edit')

    // 수정용 조회는 조회수를 올리지 않는다 (#209)
    expect(postsApi.fetchPost).toHaveBeenCalledWith(42, { countView: false })
    expect(wrapper.find('input[name="boardType"][value="REVIEW"]').element.checked).toBe(true)
    expect(wrapper.find('input[name="title"]').element.value).toBe('원래 제목')
    expect(wrapper.find('textarea[name="content"]').element.value).toBe('원래 본문')
    expect(wrapper.find('[data-role="attachment-chip"]').text()).toContain('JWT')
    expect(submitButton(wrapper).text()).toBe('저장')

    await wrapper.find('input[name="title"]').setValue('바뀐 제목')
    await submitForm(wrapper)

    expect(postsApi.updatePost).toHaveBeenCalledWith(42, {
      boardType: 'REVIEW',
      title: '바뀐 제목',
      content: '원래 본문',
      analysisId: null,
      conceptId: 12,
    })
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/community/42'), {
      timeout: 5000,
    })
    expect(leaveDialog()).toBeNull()
  })

  it('AC18 자기 글의 edit에서 볼 수 없게 된 첨부(숨긴 카드·삭제한 분석)는 빼고 열고 안내한다', async () => {
    postsApi.fetchPost.mockResolvedValue(
      detail({
        concept: {
          id: 12,
          viewable: false,
          name: null,
          category: null,
          difficulty: null,
          summary: null,
        },
      }),
    )
    postsApi.updatePost.mockResolvedValue(detail({ concept: null }))
    const { wrapper } = await mountWrite('/community/42/edit')

    expect(wrapper.text()).toContain('첨부할 수 없는 항목이라 빼고 열었어요')
    expect(wrapper.find('[data-role="attachment-chip"]').exists()).toBe(false)
    await submitForm(wrapper)
    expect(postsApi.updatePost).toHaveBeenCalledWith(42, {
      boardType: 'REVIEW',
      title: '원래 제목',
      content: '원래 본문',
      analysisId: null,
      conceptId: null,
    })

    postsApi.fetchPost.mockResolvedValue(
      detail({
        concept: null,
        analysis: { id: 15, viewable: false, title: null, projectName: null },
      }),
    )
    const deleted = await mountWrite('/community/42/edit')
    expect(deleted.wrapper.text()).toContain('첨부할 수 없는 항목이라 빼고 열었어요')
    expect(deleted.wrapper.find('[data-role="attachment-chip"]').exists()).toBe(false)
  })

  it('AC18 남의 글의 edit은 안내를 보여 주고 그 글로 보낸다', async () => {
    postsApi.fetchPost.mockResolvedValue(detail({ authorId: 8 }))
    const { wrapper, router } = await mountWrite('/community/42/edit')

    expect(wrapper.text()).toContain('본인이 쓴 글만 수정할 수 있어요.')
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/community/42'), {
      timeout: 5000,
    })
    expect(postsApi.updatePost).not.toHaveBeenCalled()
  })
})

describe('PostWriteView 떠난 뒤 온 글 응답 (V-4 AC8)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('AC8 남의 글 수정 주소에서 응답 전에 떠나면 늦은 응답이 상세 화면으로 replace하지 않는다', async () => {
    const call = deferred()
    postsApi.fetchPost.mockReturnValueOnce(call.promise)
    const { wrapper, router } = await mountWrite('/community/42/edit')

    await router.push('/concepts')
    // RouterView가 화면을 내리는 것을 흉내 낸다. 앱을 내리면 라우터가 현재 위치를 처음으로 돌리므로 replace 호출로 본다
    const replace = vi.spyOn(router, 'replace')
    wrapper.unmount()
    call.resolve(detail({ authorId: 8 }))
    await flushPromises()

    expect(replace).not.toHaveBeenCalled()
  })
})

describe('PostWriteView 코드 블록·미리보기 (WP-13b AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  const contentBox = (wrapper) => wrapper.find('textarea[name="content"]')

  it('AC14 "코드 블록 넣기"는 커서 자리에 울타리를 넣고 커서를 안에 둔다', async () => {
    const { wrapper } = await mountWrite()
    await contentBox(wrapper).setValue('질문입니다')
    contentBox(wrapper).element.setSelectionRange(5, 5)

    await wrapper.find('[data-action="insert-code-block"]').trigger('click')

    expect(contentBox(wrapper).element.value).toBe('질문입니다\n```\n\n```')
    expect(contentBox(wrapper).element.selectionStart).toBe(10)
    expect(contentBox(wrapper).element.selectionEnd).toBe(10)
  })

  it('AC14 고른 글이 있으면 그 글을 울타리로 감싼다', async () => {
    const { wrapper } = await mountWrite()
    await contentBox(wrapper).setValue('int x;')
    contentBox(wrapper).element.setSelectionRange(0, 6)

    await wrapper.find('[data-action="insert-code-block"]').trigger('click')

    expect(contentBox(wrapper).element.value).toBe('```\nint x;\n```')
  })

  it('AC14 "미리보기" 탭은 글 상세와 같은 렌더러로 본문을 보여 준다', async () => {
    const { wrapper } = await mountWrite()
    await contentBox(wrapper).setValue('앞 글\n```sql\nSELECT 1;\n```')

    const tabs = wrapper.findAll('[role="tab"]')
    expect(tabs.map((t) => t.text())).toEqual(['쓰기', '미리보기'])
    await tabs[1].trigger('mousedown', { button: 0 })
    await flushPromises()

    const preview = wrapper.find('[data-role="content-preview"]')
    expect(preview.find('[data-block="text"]').text()).toBe('앞 글')
    expect(preview.find('[data-block="code"] [data-role="code-lang"]').text()).toBe('sql')
    expect(preview.find('[data-block="code"] code').text()).toBe('SELECT 1;')
  })
})

describe('PostWriteView 시안 모양 (NU-1h AC-H1)', () => {
  beforeEach(() => vi.resetAllMocks())

  it('NU1h AC-H1 뒤로 링크·카드 폼·게시판 고르기 칸 3개(고른 칸 파란 테)·코드 블록 넣기, 연출 없이 조용하다', async () => {
    const { wrapper } = await mountWrite()
    expect(wrapper.find('[data-action="back-to-community"]').attributes('href')).toBe('/community')
    const options = wrapper
      .findAll('fieldset label')
      .filter((l) => l.find('[name="boardType"]').exists())
    expect(options).toHaveLength(3)
    expect(options[0].classes()).toContain('has-checked:border-primary')
    expect(wrapper.find('[data-action="insert-code-block"]').text()).toBe('코드 블록 넣기')
    expect(wrapper.findAll('[style*="animation:"]')).toHaveLength(0)
  })
})
