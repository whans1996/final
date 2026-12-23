import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import InterviewHomeView from '@/views/interview/InterviewHomeView.vue'
import * as projectsApi from '@/api/projects'
import * as usersApi from '@/api/users'
import * as interviewsApi from '@/api/interviews'
import * as pitchesApi from '@/api/pitches'
import { useAuthStore } from '@/stores/auth'
import { routes } from '@/router'
import { navGroups } from '@/utils/navItems'
import {
  answer,
  doneInterview,
  feedback,
  question,
} from '@/components/interview/__tests__/fixtures'
import { apiError, mountAt } from '@/views/__tests__/viewTestUtils'
import { projectSummary } from '@/views/project/__tests__/fixtures'

vi.mock('@/api/projects')
vi.mock('@/api/users')
vi.mock('@/api/interviews')
vi.mock('@/api/pitches')

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
}

async function mountHome(path = '/interview') {
  const mounted = await mountAt(InterviewHomeView, path, { beforeNavigate: login })
  await flushPromises()
  return mounted
}

describe('InterviewHomeView (I-1b AC16)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    usersApi.fetchInterviewReadiness.mockResolvedValue({ projects: [] })
  })

  it('AC16·UX-8 AC41 옆 메뉴 "면접 준비" 묶음에 "면접 질문"(/interview)과 "포트폴리오·자소서"가 있다', () => {
    const route = routes.find((r) => r.name === 'interview-home')
    expect(route.path).toBe('/interview')
    expect(route.meta.requiresAuth).toBe(true)
    const group = navGroups(routes, { isLoggedIn: true, isAdmin: false }).find(
      (g) => g.key === 'interview',
    )
    expect(group.label).toBe('면접 준비')
    expect(group.items.map((i) => [i.label, i.to])).toEqual([
      ['면접 질문', '/interview'],
      ['포트폴리오·자소서', '/interview?tab=cover-letter'],
    ])
  })

  it('UX-8 AC41 ?tab=cover-letter로 열면 프로젝트 링크가 그 프로젝트의 자소서 탭으로 간다 (pitch·cover-letter만 넘긴다)', async () => {
    projectsApi.fetchProjects.mockResolvedValue({
      items: [projectSummary()],
      page: 1,
      size: 20,
      total: 1,
    })
    const { wrapper } = await mountHome('/interview?tab=cover-letter')
    const card = wrapper.get('[data-project-id="12"]')
    expect(card.attributes('href')).toBe('/projects/12/interview?tab=cover-letter')
    expect(card.text()).toContain('포트폴리오·자소서 보기')

    const other = await mountHome('/interview?tab=nope')
    expect(other.wrapper.get('[data-project-id="12"]').attributes('href')).toBe(
      '/projects/12/interview',
    )
  })

  it('AC16 내 프로젝트 카드를 보이고 누르면 그 프로젝트의 면접 준비로 간다', async () => {
    projectsApi.fetchProjects.mockResolvedValue({
      items: [projectSummary()],
      page: 1,
      size: 20,
      total: 1,
    })
    const { wrapper } = await mountHome()

    expect(projectsApi.fetchProjects).toHaveBeenCalledWith(
      { page: 1, size: 20 },
      { signal: expect.any(AbortSignal) },
    )
    const card = wrapper.find('[data-project-id="12"]')
    expect(card.text()).toContain('todo-app')
    expect(card.text()).toContain('v2')
    expect(card.findAll('[data-level]').map((b) => b.text())).toEqual(['입문', '주니어'])
    expect(card.attributes('href')).toBe('/projects/12/interview')
  })

  it('UX-8 AC45 안내는 한 줄 + 점 3개다', async () => {
    projectsApi.fetchProjects.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    const { wrapper } = await mountHome()

    expect(wrapper.get('[data-lead]').text()).toContain('면접 예상 질문')
    expect(wrapper.findAll('[data-points] li')).toHaveLength(3)
  })

  it('AC16 프로젝트가 없으면 안내와 분석 요청 링크를 보인다', async () => {
    projectsApi.fetchProjects.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    const { wrapper } = await mountHome()

    expect(wrapper.text()).toContain('아직 분석한 프로젝트가 없어요')
    expect(wrapper.find('[data-action="first-request"]').attributes('href')).toBe('/analyses/new')
  })

  it('AC16 조회에 실패하면 문구와 다시 시도를 보인다', async () => {
    projectsApi.fetchProjects
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류' }))
      .mockResolvedValue({ items: [projectSummary()], page: 1, size: 20, total: 1 })
    const { wrapper } = await mountHome()

    expect(wrapper.text()).toContain('서버 오류')
    await wrapper.find('button').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-project-id="12"]').exists()).toBe(true)
  })

  it('AC12 카드는 장식 그림 대신 준비도 한 줄(질문 · 답 · 잘 답함)을 보이고, 준비도 목록(최근 10개) 밖 프로젝트는 줄을 숨긴다(질문이 있는지 모르므로)', async () => {
    projectsApi.fetchProjects.mockResolvedValue({
      items: [projectSummary(), projectSummary({ id: 13, name: 'blog' })],
      page: 1,
      size: 20,
      total: 2,
    })
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [
        {
          projectId: 12,
          projectName: 'todo-app',
          analysisId: 31,
          analysisStatus: 'DONE',
          questionCount: 12,
          answeredCount: 3,
          goodCount: 1,
        },
      ],
    })
    const { wrapper } = await mountHome()

    expect(usersApi.fetchInterviewReadiness).toHaveBeenCalledWith(
      { limit: 10 },
      { signal: expect.any(AbortSignal) },
    )
    const card = wrapper.get('a[data-project-id="12"]')
    expect(card.find('[data-role="code-stack"]').exists()).toBe(false)
    expect(card.get('[data-role="readiness"]').text()).toBe('질문 12 · 답 3 · 잘 답함 1')
    expect(card.attributes('href')).toBe('/projects/12/interview')
    expect(wrapper.get('a[data-project-id="13"]').find('[data-role="readiness"]').exists()).toBe(
      false,
    )
  })

  it('AC12 질문이 0개인 프로젝트도 아직 만들지 않았다고 알리고, 준비도 조회가 실패해도 카드는 그대로 보인다', async () => {
    projectsApi.fetchProjects.mockResolvedValue({
      items: [projectSummary()],
      page: 1,
      size: 20,
      total: 1,
    })
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [
        {
          projectId: 12,
          projectName: 'todo-app',
          analysisId: 31,
          analysisStatus: 'DONE',
          questionCount: 0,
          answeredCount: 0,
          goodCount: 0,
        },
      ],
    })
    const { wrapper } = await mountHome()
    expect(wrapper.get('[data-role="readiness"]').text()).toBe('면접 질문을 아직 만들지 않았어요')

    usersApi.fetchInterviewReadiness.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    const { wrapper: failed } = await mountHome()
    expect(failed.find('a[data-project-id="12"]').exists()).toBe(true)
    expect(failed.find('[data-role="readiness"]').exists()).toBe(false)
  })

  describe('UX-17 최근 프로젝트 펼침', () => {
    const readiness = (over = {}) => ({
      projectId: 12,
      projectName: 'todo-app',
      analysisId: 31,
      analysisStatus: 'DONE',
      questionCount: 5,
      answeredCount: 1,
      goodCount: 1,
      ...over,
    })
    const five = [1, 2, 3, 4, 5].map((n) =>
      question({
        id: 300 + n,
        no: n,
        category: 'STRUCTURE',
        question: `질문 ${n}`,
        answers:
          n === 1
            ? [answer({ id: 900, questionId: 301, feedback: feedback({ grade: 'GOOD' }) })]
            : [],
      }),
    )

    beforeEach(() => {
      projectsApi.fetchProjects.mockResolvedValue({
        items: [projectSummary()],
        page: 1,
        size: 20,
        total: 1,
      })
      usersApi.fetchInterviewReadiness.mockResolvedValue({ projects: [readiness()] })
      interviewsApi.fetchInterview.mockResolvedValue(doneInterview({ questions: five }))
      pitchesApi.fetchPitch.mockResolvedValue({
        status: 'DONE',
        content: { shortScript: '할 일을 관리하는 앱입니다.', longScript: '', techChoices: [] },
      })
    })

    it('아직 답하지 않은 질문부터 4개를 보이고 답하기는 그 질문으로, 리허설·소개·자소서는 그 분석으로 간다', async () => {
      const { wrapper } = await mountHome()
      const featured = wrapper.get('[data-section="featured"]')

      expect(wrapper.get('h1').text()).toBe('todo-app 면접 준비')
      expect(
        featured
          .findAll('[data-featured-question]')
          .map((q) => q.attributes('data-featured-question')),
      ).toEqual(['302', '303', '304', '305'])
      expect(featured.get('[data-action="answer-question"]').attributes('href')).toBe(
        '/projects/12/interview?analysisId=31&question=302',
      )
      expect(featured.get('[data-action="all-questions"]').text()).toBe('질문 5개 모두 보기')
      expect(featured.get('[data-action="open-pitch"]').text()).toContain(
        '“할 일을 관리하는 앱입니다.”',
      )
      expect(featured.get('[data-action="start-rehearsal"]').attributes('href')).toBe(
        '/projects/12/interview?analysisId=31&rehearsal=1',
      )
      // 프로젝트 고르기는 그대로 남는다
      expect(wrapper.get('[data-project-id="12"]').attributes('href')).toBe(
        '/projects/12/interview',
      )
    })

    it('질문 조회가 실패하거나 질문이 없거나 ?tab=으로 오면 펼치지 않고 프로젝트 고르기만 보인다', async () => {
      interviewsApi.fetchInterview.mockRejectedValue(apiError(500, { code: 'X', message: '오류' }))
      const failed = await mountHome()
      expect(failed.wrapper.find('[data-section="featured"]').exists()).toBe(false)
      expect(failed.wrapper.get('h1').text()).toBe('면접 준비')
      expect(failed.wrapper.find('[data-project-id="12"]').exists()).toBe(true)

      interviewsApi.fetchInterview.mockClear()
      await mountHome('/interview?tab=cover-letter')
      expect(interviewsApi.fetchInterview).not.toHaveBeenCalled()
      usersApi.fetchInterviewReadiness.mockResolvedValue({
        projects: [readiness({ questionCount: 0 })],
      })
      await mountHome()
      expect(interviewsApi.fetchInterview).not.toHaveBeenCalled()
    })
  })
})

describe('InterviewHomeView 같은 화면에서 메뉴 이동 (UX-17 AC39)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('UX-17 AC39 "포트폴리오·자소서"로 들어왔다가 "면접 질문"을 누르면 내 코드 질문이 펼쳐진다', async () => {
    projectsApi.fetchProjects.mockResolvedValue({
      items: [projectSummary()],
      page: 1,
      size: 20,
      total: 1,
    })
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [
        {
          projectId: 12,
          projectName: 'todo-app',
          analysisId: 42,
          analysisStatus: 'DONE',
          questionCount: 1,
          answeredCount: 0,
          goodCount: 0,
        },
      ],
    })
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    pitchesApi.fetchPitch.mockResolvedValue(null)
    const { wrapper, router } = await mountHome('/interview?tab=cover-letter')
    expect(interviewsApi.fetchInterview).not.toHaveBeenCalled()

    await router.push('/interview')
    await flushPromises()
    expect(interviewsApi.fetchInterview).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-section="featured"]').exists()).toBe(true)

    // 다시 오가도 한 번만 부른다
    await router.push('/interview?tab=cover-letter')
    await router.push('/interview')
    await flushPromises()
    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(1)
  })
})
