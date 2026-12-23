// WP-1 AC6: 비회원이 공개 분석 상세를 연다 (docs/specs/WP-1-visibility-security.md)
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import * as analysesApi from '@/api/analyses'
import { useAuthStore } from '@/stores/auth'
import { authGuard, routes } from '@/router'
import { createMemoryHistory, createRouter } from 'vue-router'
import { apiError, mountAt, RouterViewHost } from './viewTestUtils'
import { saveShareToken } from '@/api/shareToken'
import * as jobsApi from '@/api/jobs'
import { EMPTY_FOCUS, jobs } from '@/components/job/__tests__/fixtures'

vi.mock('@/api/analyses')
vi.mock('@/api/jobs')
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

function detail(partial) {
  return {
    id: 42,
    title: 'todo-app',
    memo: null,
    mine: false,
    owner: { id: 7, nickname: 'vibecoder' },
    project: null,
    version: null,
    projectName: 'todo-app',
    sourceType: 'ZIP',
    sourceUrl: null,
    level: 'JUNIOR',
    status: 'DONE',
    progress: 100,
    isPublic: true,
    maxFlows: 6,
    errorCode: null,
    errorMessage: null,
    createdAt: '2026-11-24T14:20:00+09:00',
    fileCount: 2,
    explainedFileCount: 1,
    indexedFileCount: 7,
    droppedFileCount: 0,
    liteMode: false,
    quizStatus: 'READY',
    quizRegenerationsLeft: 0,
    overview: {
      summary: '할 일을 등록하는 Todo 서비스입니다.',
      techStack: ['Spring Boot'],
      layers: [{ layer: 'controller', role: 'HTTP 요청을 받습니다.' }],
      readingOrder: [{ fileId: 101, path: 'src/TodoController.java', reason: '먼저 봐요.' }],
      apis: [{ method: 'GET', path: '/api/todos', fileId: 101 }],
    },
    ...partial,
  }
}

const files = [
  {
    id: 101,
    path: 'src/TodoController.java',
    layer: 'controller',
    role: '요청을 받습니다.',
    summary: null,
    selected: true,
    explainStatus: null,
  },
]

const flow = {
  id: 7,
  method: 'GET',
  path: '/api/todos',
  status: 'DONE',
  errorCode: null,
  errorMessage: null,
  summary: '목록을 조회해요.',
  steps: [
    {
      no: 1,
      layer: 'repository',
      fileId: 999,
      path: 'src/TodoRepository.java',
      symbol: 'TodoRepository.findAll',
      title: '조회',
      description: '설명',
    },
  ],
  createdAt: '2026-12-09T10:00:00+09:00',
}

async function mountGuest(path = '/analyses/42') {
  const mounted = await mountAt(RouterViewHost, path)
  await flushPromises()
  return mounted
}

async function mountOther(path = '/analyses/42') {
  const mounted = await mountAt(RouterViewHost, path, {
    beforeNavigate: () =>
      useAuthStore().setSession({
        accessToken: 'access-1',
        user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
      }),
  })
  await flushPromises()
  return mounted
}

describe('AnalysisDetailView 비회원 공개 분석 (WP-1 AC6)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockImplementation(async (_, fileId) => {
      const found = files.find((f) => f.id === fileId)
      if (!found) throw apiError(404, { code: 'ANALYSIS_001', message: '파일을 찾을 수 없어요.' })
      return { ...found, content: 'class A {}' }
    })
    analysesApi.fetchAnalysisFlows.mockResolvedValue([flow])
  })

  afterEach(() => {
    vi.useRealTimers()
    sessionStorage.clear()
  })

  it('AC6 분석 상세 주소는 비회원도 로그인 화면으로 보내지 않고, 퀴즈 풀이는 그대로 로그인이 필요하다', () => {
    const router = createRouter({ history: createMemoryHistory(), routes })
    const loggedOut = { isLoggedIn: false, isAdmin: false }

    expect(authGuard(router.resolve('/analyses/42'), loggedOut)).toBe(true)
    expect(authGuard(router.resolve('/analyses/42/quiz'), loggedOut)).toEqual({
      name: 'login',
      query: { redirect: '/analyses/42/quiz' },
    })
    expect(authGuard(router.resolve('/analyses'), loggedOut)).toEqual({
      name: 'login',
      query: { redirect: '/analyses' },
    })
  })

  it('AC6 비회원이면 주인 전용 상태 API를 부르지 않고 상세만 1회 불러와 공개 분석을 보여 준다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    // AX-1 AC41: 개요는 코드 지도 탭 "프로젝트 한눈에" 카드 (?glance=1이면 펼친 채)
    const { wrapper } = await mountGuest('/analyses/42?glance=1')
    await vi.advanceTimersByTimeAsync(6000)
    await flushPromises()

    expect(analysesApi.fetchAnalysisStatus).not.toHaveBeenCalled()
    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(1)
    expect(wrapper.find('h1').text()).toBe('todo-app')
    expect(wrapper.find('[data-section="owner"]').text()).toContain('vibecoder님의 분석')
    expect(wrapper.text()).toContain('할 일을 등록하는 Todo 서비스입니다.')
  })

  it('AC6 관리 패널·내 분석 링크·질문·퀴즈·면접 탭이 없고 상단에 가입 안내가 있다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper, router } = await mountGuest('/analyses/42?tab=quiz')

    expect(wrapper.find('[data-action="visibility"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="delete"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="back-to-mine"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="ask-community"]').exists()).toBe(false)
    // FR-1a: ?tab=quiz는 배우기 방 퀴즈 보기로 가지만 비회원에게는 퀴즈 보기가 없어 개념을 보인다
    expect(router.currentRoute.value.path).toBe('/analyses/42/learn')
    const tabs = wrapper.findAll('[data-tabs="learn"] [role="tab"]').map((t) => t.text())
    expect(tabs).not.toContain('퀴즈')
    expect(wrapper.find('[data-tabs="learn"] [aria-selected="true"]').text()).toBe('개념')
    // WP-11 AC30·FR-1a AC11: 비회원은 묻지 못한다 (서랍은 카드만)
    expect(wrapper.find('[data-action="open-drawer"]').text()).toBe('개념 카드')

    const banner = wrapper.find('[data-section="guest-banner"]')
    expect(banner.exists()).toBe(true)
    const signup = banner.find('a[data-action="guest-signup"]')
    expect(signup.text()).toBe('가입하고 내 코드로 분석하기')
    // UX-17 AC39: 가입하면 약속한 분석 요청으로 간다
    expect(signup.attributes('href')).toBe('/signup?redirect=/analyses/new')
    expect(banner.text()).toContain('지금 보는 것은 공개된 분석이에요.')
  })

  it('AC18·AC19 로그인한 남이 비밀 링크로 연 비공개 분석은 /status 없이 상세를 1회 불러와 보여 준다', async () => {
    saveShareToken(42, 'a'.repeat(43))
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ isPublic: false }))
    analysesApi.fetchAnalysisStatus.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요.' }),
    )

    const { wrapper } = await mountOther()
    await vi.advanceTimersByTimeAsync(6000)
    await flushPromises()

    expect(analysesApi.fetchAnalysisStatus).not.toHaveBeenCalled()
    expect(analysesApi.fetchAnalysis).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-message="not-found"]').exists()).toBe(false)
    expect(wrapper.find('h1').text()).toBe('todo-app')
    expect(wrapper.find('[data-section="guest-banner"]').exists()).toBe(false)
  })

  it('AC18 로그인한 남이 링크로 연 분석을 불러오지 못하면 다시 시도 버튼이 있다', async () => {
    saveShareToken(42, 'a'.repeat(43))
    analysesApi.fetchAnalysis.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '잠시 후 다시 시도해 주세요.' }),
    )

    const { wrapper } = await mountOther()

    expect(wrapper.find('[role="alert"]').text()).toBe('잠시 후 다시 시도해 주세요.')
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ isPublic: false }))
    await wrapper.find('[data-action="retry-guest"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('h1').text()).toBe('todo-app')
  })

  it('AC19 비밀 링크로 연 비공개 분석이면 안내 띠가 "공개된 분석"이라고 하지 않는다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ isPublic: false }))

    const { wrapper } = await mountGuest()

    const banner = wrapper.find('[data-section="guest-banner"]')
    expect(banner.exists()).toBe(true)
    expect(banner.text()).not.toContain('공개된 분석')
    expect(banner.text()).toContain('링크를 받은 사람만 보는 분석이에요.')
  })

  it('AC6 실행 흐름 탭은 흐름 생성 없이 카드만, 파일 탭은 설명 요청·선별 밖 목록 없이 보인다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper, router } = await mountGuest('/analyses/42?tab=flows')
    expect(wrapper.find('input[data-api]').exists()).toBe(false)
    expect(wrapper.text()).toContain('목록을 조회해요.')

    await router.push('/analyses/42?tab=files&file=101')
    await flushPromises()
    expect(wrapper.find('[data-state="no-summary"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="request-explanation"]').exists()).toBe(false)
    expect(analysesApi.fetchAnalysisFiles).not.toHaveBeenCalledWith(42, { selected: false })
    expect(wrapper.text()).not.toContain('고르지 않은 파일')
  })

  it('AC6 흐름 단계의 파일이 선별 밖이라 ANALYSIS_001이면 "공개 범위 밖 파일이에요"를 보여 준다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper } = await mountGuest('/analyses/42?tab=flows')
    await wrapper.find('[data-action="open-file"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledWith(42, 999)
    expect(wrapper.find('[data-message="file-outside"]').text()).toBe('공개 범위 밖 파일이에요')
  })

  it('AC6 로그인한 남이 선별 밖 파일을 열어도 "공개 범위 밖 파일이에요"이고, 가입 안내는 없다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue({
      analysisId: 42,
      status: 'DONE',
      progress: 100,
    })
    analysesApi.fetchAnalysis.mockResolvedValue(detail())

    const { wrapper } = await mountOther('/analyses/42?tab=files&file=999')

    expect(wrapper.find('[data-message="file-outside"]').text()).toBe('공개 범위 밖 파일이에요')
    expect(wrapper.find('[data-section="guest-banner"]').exists()).toBe(false)
  })

  it('AC6 404면 "볼 수 없는 분석이에요"와 로그인 버튼(돌아올 주소 포함)을 보여 준다', async () => {
    analysesApi.fetchAnalysis.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요.' }),
    )

    const { wrapper } = await mountGuest()

    expect(wrapper.find('h1').text()).toBe('공개 분석')
    expect(wrapper.find('[data-message="not-found"]').text()).toContain('볼 수 없는 분석이에요')
    const login = wrapper.find('a[data-action="guest-login"]')
    expect(login.exists()).toBe(true)
    expect(login.attributes('href')).toBe('/login?redirect=/analyses/42')
    expect(wrapper.find('[data-action="back-to-mine"]').exists()).toBe(false)
  })

  it('AC6 그 밖의 오류면 서버 메시지와 다시 시도를 보이고, 누르면 다시 불러온다', async () => {
    analysesApi.fetchAnalysis
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValue(detail())

    const { wrapper } = await mountGuest()
    expect(wrapper.find('[role="alert"]').text()).toBe('서버 오류입니다.')

    await wrapper.find('[data-action="retry-guest"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('h1').text()).toBe('todo-app')
  })
})

describe('AnalysisDetailView 비회원 직무로 보기 (WP-8 AC24)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    jobsApi.fetchJobs.mockResolvedValue(jobs())
    jobsApi.fetchJobFocus.mockResolvedValue(EMPTY_FOCUS)
  })

  it('AC24 비회원이면 개요(프로젝트 한눈에) 자리에 "직무로 보기" 선택(6개)만 있고 배지·한 줄은 없다', async () => {
    // FR-1a: 직무 고르기는 지도 방 파일 연결 아래
    const { wrapper } = await mountGuest('/analyses/42/map?tab=structure')

    expect(jobsApi.fetchJobFocus).toHaveBeenCalledWith(42, undefined, expect.anything())
    const select = wrapper.find('select[data-role="job-select"]')
    expect(select.findAll('option').filter((o) => o.attributes('value'))).toHaveLength(6)
    expect(wrapper.find('[data-role="job-focus-line"]').exists()).toBe(false)
    expect(wrapper.find('[data-job-badge]').exists()).toBe(false)
  })
})
