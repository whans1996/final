import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import ProjectListView from '@/views/project/ProjectListView.vue'
import * as projectsApi from '@/api/projects'
import * as analysesApi from '@/api/analyses'
import { useAuthStore } from '@/stores/auth'
import { authGuard, routes } from '@/router'
import { apiError, deferred, mountAt } from '@/views/__tests__/viewTestUtils'
import { projectSummary } from './fixtures'

vi.mock('@/api/projects')
vi.mock('@/api/analyses')

function analysisItem(id, projectId, partial) {
  return {
    id,
    projectId,
    projectName: 'todo-app',
    title: 'todo-app',
    level: 'JUNIOR',
    status: 'DONE',
    progress: 100,
    versionNumber: 2,
    sourceType: 'URL',
    createdAt: '2026-11-28T17:30:00+09:00',
    ...partial,
  }
}

function analysisPage(items) {
  return { items, page: 1, size: 100, total: items.length }
}

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
}

function page(items, partial) {
  return { items, page: 1, size: 20, total: items.length, ...partial }
}

async function mountList() {
  const mounted = await mountAt(ProjectListView, '/projects', { beforeNavigate: login })
  await flushPromises()
  return mounted
}

describe('ProjectListView (P-1a AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    analysesApi.fetchAnalyses.mockResolvedValue(analysisPage([]))
  })

  it('AC14 로그인하지 않았으면 인증 가드가 로그인 화면으로 보낸다', () => {
    const route = routes.find((r) => r.path === '/projects')
    const to = { meta: route.meta, fullPath: '/projects' }

    expect(authGuard(to, { isLoggedIn: false })).toEqual({
      name: 'login',
      query: { redirect: '/projects' },
    })
  })

  // NU-3 AC7·AC8: 옆 메뉴는 "내 프로젝트" 하나이고 프로젝트는 그 묶음 탭 줄의 "프로젝트"다
  it('AC14 "프로젝트"는 내 프로젝트 묶음 화면이다 (meta.nav는 명령창용)', () => {
    const route = routes.find((r) => r.path === '/projects')

    expect(route.meta.nav).toMatchObject({ label: '저장소별 버전', show: 'user' })
    expect(route.meta.nav.group).toBeUndefined()
    expect(route.meta).toMatchObject({ navSection: 'projects', sectionTabs: 'projects' })
  })

  it('AC14 프로젝트 카드에 이름·저장소 표시·버전 수·최신 버전·수준 배지가 있고 상세로 간다', async () => {
    projectsApi.fetchProjects.mockResolvedValue(
      page([
        projectSummary(),
        projectSummary({
          id: 13,
          name: 'shop.zip',
          sourceType: 'ZIP',
          sourceUrl: null,
          versionCount: 1,
          latestVersion: {
            id: 40,
            number: 1,
            commitSha: null,
            commitMessage: null,
            committedAt: null,
            createdAt: '2026-11-27T09:00:00+09:00',
          },
          levels: ['SENIOR'],
        }),
      ]),
    )

    const { wrapper } = await mountList()

    expect(projectsApi.fetchProjects).toHaveBeenCalledWith({ page: 1, size: 20 }, expect.anything())
    const cards = wrapper.findAll('[data-project-id]')
    expect(cards).toHaveLength(2)

    const repo = wrapper.find('[data-project-id="12"]')
    expect(repo.attributes('href')).toBe('/projects/12')
    expect(repo.text()).toContain('todo-app')
    expect(repo.find('[data-source]').text()).toBe('저장소')
    expect(repo.text()).toContain('버전 2개')
    expect(repo.find('[data-section="latest-version"]').text()).toContain('v2')
    // AU-1 AC62: 커밋 메시지 대신 짧은 해시·날짜, 메시지는 툴팁
    const latest = repo.get('[data-section="latest-version"]')
    expect(latest.text()).not.toContain('feat: JWT 로그인')
    expect(latest.get('[data-role="version-sha"]').attributes('title')).toBe('feat: JWT 로그인')
    expect(latest.find('[data-role="version-date"]').exists()).toBe(true)
    expect(repo.findAll('[data-level]').map((b) => b.text())).toEqual(['입문', '주니어'])

    const zip = wrapper.find('[data-project-id="13"]')
    expect(zip.find('[data-source]').text()).toBe('ZIP')
    expect(zip.find('[data-section="latest-version"]').text()).toContain('v1')
    expect(zip.findAll('[data-level]').map((b) => b.text())).toEqual(['숙련'])
  })

  it('AC14 최신 버전이 아직 없으면(첫 분석 진행 중) 버전 줄 대신 안내를 보여 준다', async () => {
    projectsApi.fetchProjects.mockResolvedValue(
      page([projectSummary({ versionCount: 0, latestVersion: null, levels: ['JUNIOR'] })]),
    )

    const { wrapper } = await mountList()

    expect(wrapper.find('[data-section="latest-version"]').text()).toContain('버전 정하는 중')
  })

  it('AC14 불러오는 동안 로딩을 보여 준다', async () => {
    const pending = deferred()
    projectsApi.fetchProjects.mockReturnValue(pending.promise)

    const { wrapper } = await mountList()

    expect(wrapper.text()).toContain('불러오는 중')
    pending.resolve(page([]))
    await flushPromises()
    expect(wrapper.text()).not.toContain('불러오는 중')
  })

  it('AC14 빈 목록이면 안내 문구와 분석 요청 링크를 보여 준다', async () => {
    projectsApi.fetchProjects.mockResolvedValue(page([]))

    const { wrapper } = await mountList()

    expect(wrapper.text()).toContain('아직 분석한 프로젝트가 없어요')
    expect(wrapper.find('a[data-action="first-request"]').attributes('href')).toBe('/analyses/new')
  })

  it('AC14 에러면 메시지와 다시 시도를 보여 주고, 다시 시도하면 다시 부른다', async () => {
    projectsApi.fetchProjects
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValueOnce(page([projectSummary()]))

    const { wrapper } = await mountList()

    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류입니다.')
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(projectsApi.fetchProjects).toHaveBeenCalledTimes(2)
    expect(wrapper.findAll('[data-project-id]')).toHaveLength(1)
  })

  it('AC14 다음 쪽으로 넘기면 그 쪽을 부른다', async () => {
    projectsApi.fetchProjects
      .mockResolvedValueOnce(page([projectSummary()], { total: 21 }))
      .mockResolvedValueOnce(page([projectSummary({ id: 99 })], { page: 2, total: 21 }))

    const { wrapper } = await mountList()
    await wrapper.find('button[data-action="next"]').trigger('click')
    await flushPromises()

    expect(projectsApi.fetchProjects).toHaveBeenLastCalledWith(
      { page: 2, size: 20 },
      expect.anything(),
    )
    expect(wrapper.find('[data-project-id="99"]').exists()).toBe(true)
  })

  it('UX-7 AC64 프로젝트마다 최근 분석의 진행 막대를 보이고 이전 분석은 접어 둔다', async () => {
    projectsApi.fetchProjects.mockResolvedValue(
      page([projectSummary(), projectSummary({ id: 13, name: 'shop', sourceType: 'ZIP' })]),
    )
    analysesApi.fetchAnalyses.mockResolvedValue(
      analysisPage([
        analysisItem(130, 13, { status: 'EXPLAINING', progress: 42, versionNumber: 1 }),
        analysisItem(128, 12, { versionNumber: 2 }),
        analysisItem(120, 12, { versionNumber: 1, level: 'BEGINNER' }),
        analysisItem(119, 12, { versionNumber: 1, status: 'FAILED', progress: 30 }),
      ]),
    )

    const { wrapper } = await mountList()

    expect(analysesApi.fetchAnalyses).toHaveBeenCalledWith(
      { page: 1, size: 100 },
      expect.anything(),
    )
    const repo = wrapper.get('[data-project-card="12"]')
    const bar = repo.get('[role="progressbar"]')
    expect(bar.attributes('aria-valuenow')).toBe('100')
    expect(repo.get('[data-role="progress-text"]').text()).toBe('분석 완료 · 100%')
    const older = repo.get('details[data-role="older-analyses"]')
    expect(older.element.open).toBe(false)
    expect(older.get('summary').text()).toContain('이전 분석 2개')
    expect(older.findAll('[data-older-analysis]').map((li) => li.text())).toEqual([
      'v1 · 입문 · 분석 완료',
      'v1 · 주니어 · 분석 실패',
    ])
    expect(older.get('a').attributes('href')).toBe('/analyses/120')

    const zip = wrapper.get('[data-project-card="13"]')
    expect(zip.get('[role="progressbar"]').attributes('aria-valuenow')).toBe('42')
    expect(zip.get('[data-role="progress-text"]').text()).toBe('설명 생성 중 · 42%')
    expect(zip.find('[data-role="older-analyses"]').exists()).toBe(false)
    // 실패가 아니면 사유를 묻지 않는다
    expect(analysesApi.fetchAnalysisStatus).not.toHaveBeenCalled()
  })

  it('UX-7 AC64 진행 중인 최근 분석은 상태를 다시 물어 막대를 고치고, 끝나면 묻지 않는다 (PR #561 Codex)', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    try {
      projectsApi.fetchProjects.mockResolvedValue(page([projectSummary()]))
      analysesApi.fetchAnalyses.mockResolvedValue(
        analysisPage([analysisItem(140, 12, { status: 'EXPLAINING', progress: 40 })]),
      )
      analysesApi.fetchAnalysisStatus
        .mockResolvedValueOnce({ analysisId: 140, status: 'EXPLAINING', progress: 70 })
        .mockResolvedValueOnce({
          analysisId: 140,
          status: 'FAILED',
          progress: 70,
          errorMessage: '설명을 만들지 못했어요.',
        })

      const { wrapper } = await mountList()
      const card = () => wrapper.get('[data-project-card="12"]')
      expect(card().get('[role="progressbar"]').attributes('aria-valuenow')).toBe('40')
      expect(analysesApi.fetchAnalysisStatus).not.toHaveBeenCalled()

      await vi.advanceTimersByTimeAsync(3000)
      await flushPromises()
      expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledWith(140)
      expect(card().get('[role="progressbar"]').attributes('aria-valuenow')).toBe('70')

      await vi.advanceTimersByTimeAsync(3000)
      await flushPromises()
      expect(card().get('[data-role="progress-text"]').text()).toContain('70%')
      expect(card().get('[data-role="failure"]').text()).toContain('설명을 만들지 못했어요.')

      await vi.advanceTimersByTimeAsync(9000)
      await flushPromises()
      expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(2)
    } finally {
      vi.useRealTimers()
    }
  })

  it('UX-7 AC64 최근 분석이 실패면 사유와 다시 시도를 보이고, 누르면 다시 접수해 목록을 새로 부른다', async () => {
    projectsApi.fetchProjects.mockResolvedValue(page([projectSummary()]))
    analysesApi.fetchAnalyses.mockResolvedValue(
      analysisPage([analysisItem(140, 12, { status: 'FAILED', progress: 35 })]),
    )
    analysesApi.fetchAnalysisStatus.mockResolvedValue({
      analysisId: 140,
      status: 'FAILED',
      errorMessage: '저장소를 받지 못했어요.',
    })
    analysesApi.rerunAnalysis.mockResolvedValue({ analysisId: 141, status: 'QUEUED' })

    const { wrapper } = await mountList()

    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledWith(140)
    const card = wrapper.get('[data-project-card="12"]')
    expect(card.get('[data-role="failure-reason"]').text()).toBe('저장소를 받지 못했어요.')
    expect(card.get('[data-role="progress-text"]').text()).toBe('분석 실패 · 35%')

    await card.get('[data-action="retry-analysis"]').trigger('click')
    await flushPromises()
    expect(analysesApi.rerunAnalysis).toHaveBeenCalledWith(140)
    expect(projectsApi.fetchProjects).toHaveBeenCalledTimes(2)
  })

  it('UX-7 AC64 다시 시도가 실패하면 그 카드에 오류를 보인다', async () => {
    projectsApi.fetchProjects.mockResolvedValue(page([projectSummary()]))
    analysesApi.fetchAnalyses.mockResolvedValue(
      analysisPage([analysisItem(140, 12, { status: 'FAILED', progress: 35 })]),
    )
    analysesApi.fetchAnalysisStatus.mockRejectedValue(apiError(500, { message: 'x' }))
    analysesApi.rerunAnalysis.mockRejectedValue(
      apiError(429, { code: 'ANALYSIS_429', message: '오늘 분석 횟수를 다 썼어요.' }),
    )

    const { wrapper } = await mountList()
    const card = wrapper.get('[data-project-card="12"]')
    // 사유를 못 받으면 기본 문구
    expect(card.get('[data-role="failure-reason"]').text()).toBe('분석이 중간에 멈췄어요.')

    await card.get('[data-action="retry-analysis"]').trigger('click')
    await flushPromises()
    expect(card.get('[data-role="retry-error"]').text()).toBe('오늘 분석 횟수를 다 썼어요.')
    expect(projectsApi.fetchProjects).toHaveBeenCalledTimes(1)
  })

  it('UX-7 AC64 ZIP 프로젝트가 실패하면 다시 시도 대신 ZIP 다시 올리기 링크다', async () => {
    projectsApi.fetchProjects.mockResolvedValue(
      page([projectSummary({ sourceType: 'ZIP', sourceUrl: null })]),
    )
    analysesApi.fetchAnalyses.mockResolvedValue(
      analysisPage([analysisItem(140, 12, { status: 'FAILED', progress: 10 })]),
    )
    analysesApi.fetchAnalysisStatus.mockResolvedValue({ errorMessage: '압축을 풀지 못했어요.' })

    const { wrapper } = await mountList()
    const card = wrapper.get('[data-project-card="12"]')
    expect(card.find('[data-action="retry-analysis"]').exists()).toBe(false)
    expect(card.get('[data-action="request-again"]').attributes('href')).toBe(
      '/analyses/new?source=ZIP',
    )
  })

  it('UX-7 AC64 내 분석 목록을 못 불러오면 상태 줄만 숨기고 카드는 그대로다', async () => {
    projectsApi.fetchProjects.mockResolvedValue(page([projectSummary()]))
    analysesApi.fetchAnalyses.mockRejectedValue(apiError(500, { message: '오류' }))

    const { wrapper } = await mountList()
    expect(wrapper.findAll('[data-project-id]')).toHaveLength(1)
    expect(wrapper.find('[data-role="analysis-status"]').exists()).toBe(false)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
  })
})
