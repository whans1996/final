import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import ProjectInterviewView from '@/views/interview/ProjectInterviewView.vue'
import * as projectsApi from '@/api/projects'
import * as interviewsApi from '@/api/interviews'
import * as pitchesApi from '@/api/pitches'
import * as coverLettersApi from '@/api/coverLetters'
import * as careerApi from '@/api/career'
import { addDays, todayInSeoul } from '@/utils/seoulDate'
import BaseTabs from '@/components/common/BaseTabs.vue'
import PitchTab from '@/components/interview/PitchTab.vue'
import PortfolioExportButton from '@/components/interview/PortfolioExportButton.vue'
import { useAuthStore } from '@/stores/auth'
import { apiError, mountAt, untilAborted } from '@/views/__tests__/viewTestUtils'
import { projectDetail } from '@/views/project/__tests__/fixtures'
import { doneInterview, interview } from '@/components/interview/__tests__/fixtures'
import { donePitch, pitch } from '@/components/interview/__tests__/pitchFixtures'

vi.mock('@/api/projects')
vi.mock('@/api/interviews')
vi.mock('@/api/analyses')
vi.mock('@/api/pitches')
vi.mock('@/api/career')
vi.mock('@/api/coverLetters', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchCoverLetters: vi.fn(),
  fetchCoverLetter: vi.fn(),
  requestCoverLetter: vi.fn(),
}))

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
}

async function mountView(path = '/projects/12/interview') {
  const mounted = await mountAt(ProjectInterviewView, path, { beforeNavigate: login })
  await flushPromises()
  return mounted
}

const analysis = (id, versionId, level, status, createdAt) => ({
  id,
  versionId,
  level,
  status,
  quizStatus: null,
  title: 'todo-app',
  createdAt,
})

/** 버전 3(DONE JUNIOR, DONE SENIOR — SENIOR가 나중), 버전 2(DONE BEGINNER), 버전 3의 FAILED (AC17). */
const threeVersions = () =>
  projectDetail({
    versions: [
      { id: 33, number: 3, commitSha: null, commitMessage: null, committedAt: null, createdAt: '' },
      { id: 32, number: 2, commitSha: null, commitMessage: null, committedAt: null, createdAt: '' },
    ],
    analyses: [
      analysis(201, 33, 'JUNIOR', 'DONE', '2026-12-01T10:00:00+09:00'),
      analysis(202, 33, 'SENIOR', 'DONE', '2026-12-01T11:00:00+09:00'),
      analysis(203, 33, 'BEGINNER', 'FAILED', '2026-12-01T12:00:00+09:00'),
      analysis(190, 32, 'BEGINNER', 'DONE', '2026-11-30T10:00:00+09:00'),
    ],
  })

describe('ProjectInterviewView (I-1b AC17)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    pitchesApi.fetchPitch.mockResolvedValue(pitch())
  })

  it('AC17 DONE 분석 중 버전이 가장 크고 나중에 요청한 분석을 기본으로 골라 그 면접 준비를 보인다', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    const { wrapper } = await mountView()

    expect(projectsApi.fetchProject).toHaveBeenCalledWith(12, { signal: expect.any(AbortSignal) })
    expect(wrapper.find('h1').text()).toBe('todo-app 면접 준비')
    const select = wrapper.find('[data-select="analysis"]')
    expect(select.findAll('option').map((o) => [o.attributes('value'), o.text()])).toEqual([
      ['202', 'v3 · 숙련'],
      ['201', 'v3 · 주니어'],
      ['190', 'v2 · 입문'],
    ])
    expect(select.element.value).toBe('202')
    expect(interviewsApi.fetchInterview).toHaveBeenCalledWith(202, {
      signal: expect.any(AbortSignal),
    })
    expect(wrapper.find('[data-action="analysis"]').attributes('href')).toBe('/analyses/202')
    expect(wrapper.find('[data-action="project"]').attributes('href')).toBe('/projects/12')
  })

  it('UX-7 AC25 탭 위에 ①소개 → ②질문 → ③자소서 순서 안내가 있고 탭에 번호가 붙으며, 내보내기는 탭 아래에 있다', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    const { wrapper } = await mountView()

    expect(wrapper.get('[data-role="interview-steps"]').text()).toContain('① 1분 소개')
    const tabs = wrapper.findAll('[role="tab"]').map((t) => t.text())
    expect(tabs).toEqual(['① 소개·기술 선택', '② 면접 질문', '③ 자소서'])
    const bottom = wrapper.get('[data-role="export-bottom"]')
    const tablist = wrapper.get('[role="tablist"]')
    expect(
      tablist.element.compareDocumentPosition(bottom.element) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy()
  })

  it('AC17 분석을 바꾸면 주소 analysisId가 바뀌고 그 분석의 면접 준비를 연다', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    const { wrapper, router } = await mountView()

    await wrapper.find('[data-select="analysis"]').setValue('190')
    await flushPromises()

    expect(router.currentRoute.value.query.analysisId).toBe('190')
    expect(interviewsApi.fetchInterview).toHaveBeenLastCalledWith(190, {
      signal: expect.any(AbortSignal),
    })
    // 근거 칩은 지도 방 파일 보기의 그 줄로 간다 (#604)
    expect(wrapper.find('[data-evidence]').attributes('href')).toBe(
      '/analyses/190/map?tab=files&file=101&lines=12-30',
    )
  })

  it('AC17 주소의 analysisId가 이 프로젝트의 DONE 분석이면 유지하고 아니면 기본값이다', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    const { wrapper } = await mountView('/projects/12/interview?analysisId=201')
    expect(wrapper.find('[data-select="analysis"]').element.value).toBe('201')

    const { wrapper: failed } = await mountView('/projects/12/interview?analysisId=203')
    expect(failed.find('[data-select="analysis"]').element.value).toBe('202')

    const { wrapper: others } = await mountView('/projects/12/interview?analysisId=999')
    expect(others.find('[data-select="analysis"]').element.value).toBe('202')
  })

  it('AC17 DONE 분석이 없으면 안내와 프로젝트 링크를 보인다', async () => {
    projectsApi.fetchProject.mockResolvedValue(
      projectDetail({
        analyses: [analysis(301, 31, 'JUNIOR', 'EXPLAINING', '2026-12-01T10:00:00+09:00')],
      }),
    )
    const { wrapper } = await mountView()

    expect(wrapper.find('[data-message="no-done"]').text()).toContain('아직 완료된 분석이 없어요')
    expect(interviewsApi.fetchInterview).not.toHaveBeenCalled()
  })

  it('AC17 없는 프로젝트면 "프로젝트를 찾을 수 없어요"', async () => {
    projectsApi.fetchProject.mockRejectedValue(
      apiError(404, { code: 'PROJECT_404', message: '프로젝트를 찾을 수 없어요.' }),
    )
    const { wrapper } = await mountView()

    expect(wrapper.find('[data-message="not-found"]').text()).toBe('프로젝트를 찾을 수 없어요.')
  })

  it('AC17 다른 프로젝트로 옮기면 이전 조회를 취소하고 늦은 응답을 버린다', async () => {
    projectsApi.fetchProject
      .mockImplementationOnce(untilAborted)
      .mockResolvedValue(projectDetail({ id: 13, name: 'shop' }))
    const { wrapper, router } = await mountView()

    await router.push('/projects/13/interview')
    await flushPromises()

    expect(projectsApi.fetchProject.mock.calls[0][1].signal.aborted).toBe(true)
    expect(wrapper.find('h1').text()).toBe('shop 면접 준비')
  })
})

/** 버전 3(DONE JUNIOR 201), 버전 2(DONE JUNIOR 190, DONE SENIOR 191) (I-2 AC17). */
const twoJuniorVersions = () =>
  projectDetail({
    versions: [
      { id: 33, number: 3, commitSha: null, commitMessage: null, committedAt: null, createdAt: '' },
      { id: 32, number: 2, commitSha: null, commitMessage: null, committedAt: null, createdAt: '' },
    ],
    analyses: [
      analysis(201, 33, 'JUNIOR', 'DONE', '2026-12-02T10:00:00+09:00'),
      analysis(190, 32, 'JUNIOR', 'DONE', '2026-11-30T10:00:00+09:00'),
      analysis(191, 32, 'SENIOR', 'DONE', '2026-11-30T11:00:00+09:00'),
    ],
  })

/** 분석 id마다 면접 질문 상태를 돌려준다. */
function interviewsBy(statusById) {
  interviewsApi.fetchInterview.mockImplementation(async (id) =>
    statusById[id] === 'DONE'
      ? doneInterview({ analysisId: id })
      : interview({ analysisId: id, status: statusById[id] ?? 'NONE' }),
  )
}

describe('ProjectInterviewView 질문 자동 만들기 (UX-7 AC66)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    pitchesApi.fetchPitch.mockResolvedValue(pitch())
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
  })

  it('AC66 처음 열 때 질문이 없으면 한 번 만들고, 탭을 다시 띄워 만드는 중부터 보인다', async () => {
    interviewsApi.fetchInterview
      .mockResolvedValueOnce(interview({ analysisId: 202, status: 'NONE' }))
      .mockResolvedValue(interview({ analysisId: 202, status: 'PENDING' }))
    interviewsApi.requestInterview.mockResolvedValue(
      interview({ analysisId: 202, status: 'PENDING' }),
    )
    const { wrapper } = await mountView()

    expect(interviewsApi.requestInterview).toHaveBeenCalledTimes(1)
    expect(interviewsApi.requestInterview).toHaveBeenCalledWith(202)
    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-state="pending"]').exists()).toBe(true)
    expect(wrapper.find('[data-error="auto-create"]').exists()).toBe(false)
  })

  it('AC66 같은 수준의 이전 버전 분석이 있으면 자동으로 만들지 않는다 (이전 질문 안내와 버튼 중 고르게)', async () => {
    projectsApi.fetchProject.mockResolvedValue(
      projectDetail({
        versions: [
          {
            id: 33,
            number: 3,
            commitSha: null,
            commitMessage: null,
            committedAt: null,
            createdAt: '',
          },
          {
            id: 32,
            number: 2,
            commitSha: null,
            commitMessage: null,
            committedAt: null,
            createdAt: '',
          },
        ],
        analyses: [
          analysis(204, 33, 'BEGINNER', 'DONE', '2026-12-01T12:00:00+09:00'),
          analysis(190, 32, 'BEGINNER', 'DONE', '2026-11-30T10:00:00+09:00'),
        ],
      }),
    )
    interviewsApi.fetchInterview.mockImplementation(async (id) =>
      id === 204 ? interview({ analysisId: 204, status: 'NONE' }) : doneInterview(),
    )
    const { wrapper } = await mountView()

    expect(interviewsApi.requestInterview).not.toHaveBeenCalled()
    expect(wrapper.find('[data-state="none"] [data-action="create"]').exists()).toBe(true)
  })

  it('AC66 질문이 이미 있으면 만들지 않는다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    await mountView()

    expect(interviewsApi.requestInterview).not.toHaveBeenCalled()
  })

  it('AC66 자동 만들기가 실패하면 오류를 보이고 질문 만들기 버튼을 그대로 두며 다시 부르지 않는다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(interview({ analysisId: 202, status: 'NONE' }))
    interviewsApi.requestInterview.mockRejectedValue(
      apiError(429, { code: 'INTERVIEW_429', message: '오늘 만들 수 있는 횟수를 다 썼어요.' }),
    )
    const { wrapper } = await mountView()

    expect(interviewsApi.requestInterview).toHaveBeenCalledTimes(1)
    expect(wrapper.get('[data-error="auto-create"]').text()).toBe(
      '오늘 만들 수 있는 횟수를 다 썼어요.',
    )
    expect(wrapper.find('[data-state="none"] [data-action="create"]').exists()).toBe(true)
  })

  it('AC66 분석을 바꿔 다시 질문이 없어도 화면에 한 번만 자동으로 만든다', async () => {
    interviewsApi.fetchInterview.mockImplementation(async (id) =>
      interview({ analysisId: id, status: 'NONE' }),
    )
    interviewsApi.requestInterview.mockRejectedValue(apiError(500, { message: '오류' }))
    const { wrapper } = await mountView()

    await wrapper.find('[data-select="analysis"]').setValue('190')
    // 주소 바꾸기 → 조회 → 자동 만들기가 이어서 돌아 부하가 크면 flushPromises 한 번으로 모자랐다 (pre-push에서 흔들림)
    await vi.waitFor(() =>
      expect(interviewsApi.fetchInterview).toHaveBeenLastCalledWith(190, expect.anything()),
    )
    await flushPromises()
    expect(interviewsApi.requestInterview).toHaveBeenCalledTimes(1)
  })
})

describe('ProjectInterviewView 소개·내보내기·갱신 안내 (I-2 AC14·AC16·AC17)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    pitchesApi.fetchPitch.mockResolvedValue(pitch())
  })

  it('AC14 기본 탭은 면접 질문이고, 소개 탭을 고르면 ?tab=pitch가 남고 분석을 바꿔도 유지된다', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    const { wrapper, router } = await mountView()

    expect(wrapper.find('[data-section="interview"]').exists()).toBe(true)
    expect(wrapper.find('[data-section="pitch"]').exists()).toBe(false)

    wrapper.findComponent(BaseTabs).vm.$emit('update:modelValue', 'pitch')
    await flushPromises()
    expect(router.currentRoute.value.query.tab).toBe('pitch')
    expect(wrapper.find('[data-section="pitch"]').exists()).toBe(true)

    await wrapper.find('[data-select="analysis"]').setValue('201')
    await flushPromises()
    expect(router.currentRoute.value.query).toMatchObject({ tab: 'pitch', analysisId: '201' })
    expect(pitchesApi.fetchPitch).toHaveBeenCalledWith(201, { signal: expect.any(AbortSignal) })
    expect(wrapper.find('[data-section="pitch"]').exists()).toBe(true)

    wrapper.findComponent(BaseTabs).vm.$emit('update:modelValue', 'interview')
    await flushPromises()
    expect(router.currentRoute.value.query.tab).toBeUndefined()
  })

  it('AC14 주소의 tab이 다른 값이면 기본 탭이다', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    const { wrapper } = await mountView('/projects/12/interview?tab=etc')

    expect(wrapper.find('[data-section="interview"]').exists()).toBe(true)
  })

  it('AC16 선택한 분석의 소개 자료가 DONE일 때만 내보내기를 누를 수 있다', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    pitchesApi.fetchPitch.mockImplementation(async (id) =>
      id === 201 ? donePitch({ analysisId: 201 }) : pitch({ analysisId: id }),
    )
    const { wrapper } = await mountView()

    expect(wrapper.find('[data-action="export"]').attributes('disabled')).toBeDefined()
    await wrapper.find('[data-select="analysis"]').setValue('201')
    await flushPromises()
    expect(wrapper.find('[data-action="export"]').attributes('disabled')).toBeUndefined()
  })

  it('NU-3 AC36 Markdown 복사의 저장소 링크 기본값을 위해 프로젝트의 sourceType·sourceUrl을 내보내기 버튼에 넘기고, 비공개 분석이면 isPublic false', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    const { wrapper } = await mountView()

    const button = wrapper.getComponent(PortfolioExportButton)
    expect(button.props('sourceType')).toBe(threeVersions().sourceType)
    expect(button.props('sourceUrl')).toBe(threeVersions().sourceUrl)
    expect(button.props('isPublic')).toBe(false)
  })

  it('NU-3 AC36 고른 기준 분석이 공개면 내보내기 버튼에 isPublic을 넘긴다 (저장소 링크 넣기 기본 켜짐)', async () => {
    const project = threeVersions()
    project.analyses = project.analyses.map((a) => ({ ...a, isPublic: a.id === 202 }))
    projectsApi.fetchProject.mockResolvedValue(project)
    const { wrapper } = await mountView()
    expect(wrapper.getComponent(PortfolioExportButton).props('isPublic')).toBe(true)

    projectsApi.fetchProject.mockResolvedValue(project)
    const other = await mountView('/projects/12/interview?analysisId=201')
    expect(other.wrapper.getComponent(PortfolioExportButton).props('isPublic')).toBe(false)
  })

  it('AC16 처음 조회한 상태가 탭이 알린 상태보다 늦게 와도 탭의 상태를 따른다', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    const calls = []
    pitchesApi.fetchPitch.mockImplementation(
      (id) => new Promise((resolve) => calls.push({ id, resolve })),
    )
    const { wrapper } = await mountView('/projects/12/interview?tab=pitch')
    const tab = wrapper.findComponent(PitchTab)
    // 화면(분석 선택 watch)이 먼저, 탭이 다음에 조회한다. 탭 조회는 끝까지 응답하지 않는다
    expect(calls).toHaveLength(2)
    const [viewCall] = calls

    // 탭이 먼저 PENDING을 알린 뒤(만들기를 누름), 화면의 첫 조회가 이전 상태 DONE으로 늦게 온다
    tab.vm.$emit('status', 'PENDING')
    viewCall.resolve(donePitch({ analysisId: viewCall.id }))
    await flushPromises()

    expect(wrapper.find('[data-action="export"]').attributes('disabled')).toBeDefined()
  })

  it('AC17 최신 버전 분석에 면접 질문이 없고 같은 수준 이전 버전에 있으면 안내와 이전 질문 링크를 보인다', async () => {
    projectsApi.fetchProject.mockResolvedValue(twoJuniorVersions())
    interviewsBy({ 201: 'NONE', 190: 'DONE', 191: 'DONE' })
    const { wrapper, router } = await mountView()

    const notice = wrapper.find('[data-notice="interview-update"]')
    expect(notice.text()).toContain('v3 분석에는 아직 면접 질문이 없어요.')
    expect(interviewsApi.fetchInterview).toHaveBeenCalledWith(190, {
      signal: expect.any(AbortSignal),
    })
    expect(interviewsApi.fetchInterview).not.toHaveBeenCalledWith(191, expect.anything())
    const link = notice.find('[data-action="previous-questions"]')
    expect(link.text()).toBe('v2 질문 보기')

    await link.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query.analysisId).toBe('190')
    expect(wrapper.find('[data-notice="interview-update"]').exists()).toBe(false)
  })

  it('AC17 이전 버전 질문이 DONE이 아니거나 선택한 분석에 질문이 있거나 같은 수준 이전 버전이 없으면 안내가 없다', async () => {
    projectsApi.fetchProject.mockResolvedValue(twoJuniorVersions())
    interviewsBy({ 201: 'NONE', 190: 'FAILED' })
    let { wrapper } = await mountView()
    expect(wrapper.find('[data-notice="interview-update"]').exists()).toBe(false)
    wrapper.unmount()

    interviewsBy({ 201: 'PENDING', 190: 'DONE' })
    ;({ wrapper } = await mountView())
    expect(wrapper.find('[data-notice="interview-update"]').exists()).toBe(false)
    wrapper.unmount()

    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    interviewsBy({ 202: 'NONE', 201: 'DONE', 190: 'DONE' })
    ;({ wrapper } = await mountView())
    expect(wrapper.find('[data-notice="interview-update"]').exists()).toBe(false)
  })
})

describe('ProjectInterviewView 자소서 탭 (WP-9 AC22·AC23)', () => {
  const dialog = () => document.querySelector('[role="dialog"]')
  const dialogButton = (label) =>
    [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)
  const mountedWrappers = []

  beforeEach(() => {
    vi.resetAllMocks()
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    pitchesApi.fetchPitch.mockResolvedValue(pitch())
    coverLettersApi.fetchCoverLetters.mockResolvedValue([])
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
  })

  afterEach(() => {
    mountedWrappers.splice(0).forEach((w) => w.unmount())
  })

  async function mountCoverLetter() {
    const mounted = await mountView('/projects/12/interview?tab=cover-letter')
    mountedWrappers.push(mounted.wrapper)
    return mounted
  }

  it('AC22 ?tab=cover-letter면 자소서 탭을 열고 선택한 분석의 확인 기록을 부른다', async () => {
    const { wrapper } = await mountCoverLetter()

    expect(wrapper.find('[data-section="cover-letter"]').exists()).toBe(true)
    expect(wrapper.find('[data-section="interview"]').exists()).toBe(false)
    expect(coverLettersApi.fetchCoverLetters).toHaveBeenCalledWith(202, {
      signal: expect.any(AbortSignal),
    })
  })

  it('AC22 자소서 탭을 고르면 ?tab=cover-letter가 남는다', async () => {
    const { wrapper, router } = await mountView()
    mountedWrappers.push(wrapper)
    wrapper.findComponent(BaseTabs).vm.$emit('update:modelValue', 'cover-letter')
    await flushPromises()

    expect(router.currentRoute.value.query.tab).toBe('cover-letter')
    expect(wrapper.find('[data-section="cover-letter"]').exists()).toBe(true)
  })

  it('AC23 자소서를 쓰던 중 다른 탭을 고르면 묻고, 머물기면 그대로·떠나기면 바꾼다', async () => {
    const { wrapper, router } = await mountCoverLetter()
    await wrapper.find('textarea[data-input="text"]').setValue('쓰던 자소서')

    wrapper.findComponent(BaseTabs).vm.$emit('update:modelValue', 'interview')
    await flushPromises()
    expect(dialog().textContent).toContain('저장하지 않은 자소서가 사라져요')
    dialogButton('머물기').click()
    await flushPromises()
    expect(router.currentRoute.value.query.tab).toBe('cover-letter')
    expect(wrapper.find('textarea[data-input="text"]').element.value).toBe('쓰던 자소서')

    wrapper.findComponent(BaseTabs).vm.$emit('update:modelValue', 'interview')
    await flushPromises()
    dialogButton('떠나기').click()
    await flushPromises()
    expect(router.currentRoute.value.query.tab).toBeUndefined()
    expect(wrapper.find('[data-section="interview"]').exists()).toBe(true)
  })

  it('AC23 자소서를 쓰던 중 분석을 바꾸면 묻고, 머물기면 고르기 값도 그대로다', async () => {
    const { wrapper, router } = await mountCoverLetter()
    await wrapper.find('textarea[data-input="text"]').setValue('쓰던 자소서')

    await wrapper.find('[data-select="analysis"]').setValue('190')
    await flushPromises()
    expect(dialog().textContent).toContain('저장하지 않은 자소서가 사라져요')
    dialogButton('머물기').click()
    await flushPromises()
    expect(router.currentRoute.value.query.analysisId).toBeUndefined()
    expect(wrapper.find('[data-select="analysis"]').element.value).toBe('202')

    await wrapper.find('[data-select="analysis"]').setValue('190')
    await flushPromises()
    dialogButton('떠나기').click()
    await flushPromises()
    expect(router.currentRoute.value.query.analysisId).toBe('190')
    expect(coverLettersApi.fetchCoverLetters).toHaveBeenLastCalledWith(190, {
      signal: expect.any(AbortSignal),
    })
  })

  it('AC23 빈 칸이면 묻지 않고 탭을 바꾼다', async () => {
    const { wrapper, router } = await mountCoverLetter()
    wrapper.findComponent(BaseTabs).vm.$emit('update:modelValue', 'pitch')
    await flushPromises()

    expect(dialog()).toBeNull()
    expect(router.currentRoute.value.query.tab).toBe('pitch')
  })
})

describe('ProjectInterviewView 면접 D-day·공고 키워드 (UX-7 AC87)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    pitchesApi.fetchPitch.mockResolvedValue(pitch())
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
  })

  const readiness = (partial = {}) => ({
    set: true,
    jobRole: 'BACKEND',
    jobRoleName: '백엔드',
    company: null,
    interviewDate: null,
    posting: { hasPosting: true, total: 0, ready: 0, proven: 0, keywords: [] },
    tracks: [],
    ...partial,
  })

  it('UX-7 AC87 면접일이 오늘 이후면 머리에 "면접 D-n"을 보인다', async () => {
    careerApi.fetchCareerReadiness.mockResolvedValue(
      readiness({ interviewDate: addDays(todayInSeoul(), 3) }),
    )
    const { wrapper } = await mountView()

    expect(wrapper.get('[data-field="interview-dday"]').text()).toBe('면접 D-3')
  })

  it('UX-7 AC87 면접일이 없거나 지났거나 준비도를 못 불러오면 D-day를 보이지 않는다', async () => {
    careerApi.fetchCareerReadiness.mockResolvedValue(
      readiness({ interviewDate: addDays(todayInSeoul(), -1) }),
    )
    let mounted = await mountView()
    expect(mounted.wrapper.find('[data-role="career-interview"]').exists()).toBe(false)

    careerApi.fetchCareerReadiness.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    mounted = await mountView()
    expect(mounted.wrapper.find('[data-role="career-interview"]').exists()).toBe(false)
    expect(mounted.wrapper.find('h1').text()).toBe('todo-app 면접 준비')
  })

  it('UX-7 AC87 공고 키워드와 맞는 질문(관련 카드·질문 글)을 강조한다', async () => {
    careerApi.fetchCareerReadiness.mockResolvedValue(
      readiness({
        posting: {
          hasPosting: true,
          total: 2,
          ready: 0,
          proven: 0,
          keywords: [
            { keyword: '계층형 구조', conceptId: 12, name: '계층형 아키텍처', status: 'TODO' },
            { keyword: '한계', conceptId: 99, name: '다른 카드', status: 'TODO' },
          ],
        },
      }),
    )
    const { wrapper } = await mountView()

    expect(wrapper.get('[data-field="posting-keywords"]').text()).toContain('공고 키워드 2개')
    const matched = wrapper.findAll('[data-posting-match="true"]')
    expect(matched).toHaveLength(3)
    const limit = wrapper.get('article[data-question="3"]')
    expect(limit.get('[data-role="posting-keyword"]').text()).toBe('공고 키워드 · 한계')
    expect(wrapper.get('article[data-question="1"] [data-role="posting-keyword"]').text()).toBe(
      '공고 키워드 · 계층형 구조',
    )
  })
})
