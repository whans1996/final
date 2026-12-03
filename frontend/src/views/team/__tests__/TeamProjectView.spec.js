import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import TeamProjectView from '@/views/team/TeamProjectView.vue'
import * as teamsApi from '@/api/teams'
import * as analysesApi from '@/api/analyses'
import { apiError, deferred, mountAt } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/teams', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchTeamProject: vi.fn(),
  updateMyOwnership: vi.fn(),
}))
vi.mock('@/api/analyses', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchAnalysisFiles: vi.fn(),
}))

const ME = {
  userId: 3,
  nickname: '새싹개발자',
  role: 'OWNER',
  analysis: {
    analysisId: 42,
    level: 'BEGINNER',
    versionNumber: 2,
    createdAt: '2026-12-03T11:00:00+09:00',
  },
  hasQuiz: true,
  ownedPaths: ['frontend/src/views'],
  lastAttempt: { attemptId: 91, score: 3, total: 4, createdAt: '2026-12-03T12:00:00+09:00' },
  modules: [
    { layer: 'controller', correct: 1, total: 2 },
    { layer: 'vue', correct: 1, total: 1 },
  ],
  mine: { correct: 1, total: 1 },
  notMine: { correct: 1, total: 2 },
}
const OTHER = {
  userId: 5,
  nickname: '프론트담당',
  role: 'MEMBER',
  analysis: null,
  hasQuiz: false,
  ownedPaths: [],
  lastAttempt: null,
  modules: [],
  mine: null,
  notMine: null,
}

function detail(partial) {
  return {
    id: 7,
    name: 'study-mate',
    sourceUrl: 'https://github.com/demo/study-mate',
    createdAt: '2026-12-03T10:00:00+09:00',
    memberCount: 2,
    analyzedMemberCount: 1,
    solvedMemberCount: 1,
    modules: [
      { layer: 'controller', correct: 1, total: 3, correctRate: 33 },
      { layer: 'vue', correct: 1, total: 1, correctRate: 100 },
      { layer: 'other', correct: 1, total: 1, correctRate: 100 },
    ],
    members: [ME, OTHER],
    me: { userId: 3, analysisId: 42 },
    ...partial,
  }
}

const mountView = () => mountAt(TeamProjectView, '/teams/12/projects/7')
const find = (wrapper, selector) => wrapper.find(selector)

describe('TeamProjectView SC-29 (T-1a AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC13 내 분석·퀴즈 링크, 레이어 막대·가장 약한 레이어, 내 분석에서 보기, 멤버별 표를 보여 준다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(detail())
    const { wrapper } = await mountView()
    await flushPromises()

    expect(teamsApi.fetchTeamProject).toHaveBeenCalledWith(12, 7, expect.anything())
    expect(find(wrapper, 'h1').text()).toBe('study-mate')
    expect(find(wrapper, '[data-action="back-to-team"]').attributes('href')).toBe('/teams/12')
    const my = find(wrapper, '[data-action="my-analysis"]')
    expect(my.attributes('href')).toBe('/analyses/42')
    expect(my.text().replace(/\s+/g, ' ')).toBe('내 분석 · 입문 · v2')
    expect(find(wrapper, '[data-action="solve-quiz"]').attributes('href')).toBe('/analyses/42/quiz')
    expect(find(wrapper, '[data-action="reanalyze"]').attributes('href')).toBe(
      '/analyses/new?sourceUrl=https://github.com/demo/study-mate',
    )
    expect(find(wrapper, '[data-role="owned-paths"]').text()).toContain('frontend/src/views/')

    const modules = wrapper.findAll('[data-module]')
    expect(modules.map((m) => m.attributes('data-module'))).toEqual(['controller', 'vue', 'other'])
    expect(modules[0].text()).toContain('3문항')
    expect(modules[0].find('[data-role="weakest"]').text()).toBe('가장 약한 레이어')
    expect(modules[0].find('[data-action="open-my-layer"]').attributes('href')).toBe(
      '/analyses/42?tab=files&layer=controller',
    )
    // 기타는 파일 묶음이 아니라 링크가 없다
    expect(modules[2].find('[data-action="open-my-layer"]').exists()).toBe(false)

    const rows = wrapper.findAll('[data-member-row]')
    expect(rows).toHaveLength(2)
    expect(rows[0].find('[data-cell="mine"]').text()).toBe('1/1')
    expect(rows[0].find('[data-cell="not-mine"]').text()).toBe('1/2')
    expect(rows[0].findAll('[data-cell="layer"]').map((c) => c.text())).toEqual(['1/2', '1/1', '–'])
    expect(rows[1].find('[data-cell="analysis"]').text()).toBe('분석 전')
    expect(rows[1].find('[data-cell="mine"]').text()).toBe('–')
  })

  it('AC13 내 기준 분석이 없으면 내 수준으로 분석 링크와 담당 폴더 안내만 보이고 레이어 링크가 없다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(
      detail({ members: [{ ...ME, userId: 99 }, OTHER], me: { userId: 5, analysisId: null } }),
    )
    const { wrapper } = await mountView()
    await flushPromises()

    expect(find(wrapper, '[data-role="not-analyzed"]').text()).toBe(
      '아직 이 저장소를 분석하지 않았어요.',
    )
    expect(find(wrapper, '[data-action="analyze"]').attributes('href')).toBe(
      '/analyses/new?sourceUrl=https://github.com/demo/study-mate',
    )
    expect(find(wrapper, '[data-role="ownership-hint"]').text()).toBe(
      '분석을 마친 뒤 담당 폴더를 고를 수 있어요.',
    )
    expect(find(wrapper, '[data-action="pick-ownership"]').exists()).toBe(false)
    expect(find(wrapper, '[data-action="open-my-layer"]').exists()).toBe(false)
  })

  it('AC13 아무도 풀지 않았으면 표 대신 안내를 보여 준다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(detail({ modules: [], solvedMemberCount: 0 }))
    const { wrapper } = await mountView()
    await flushPromises()

    expect(find(wrapper, '[data-role="no-solves"]').text()).toBe(
      '아직 퀴즈를 푼 팀원이 없습니다. 각자 분석하고 퀴즈를 풀면 레이어별 이해도가 보입니다.',
    )
    expect(find(wrapper, '[data-role="members-table"]').exists()).toBe(false)
  })

  it('AC13 TEAM_016·TEAM_404·그 밖의 실패를 구분해 보여 준다', async () => {
    teamsApi.fetchTeamProject.mockRejectedValueOnce(
      apiError(404, { code: 'TEAM_016', message: '팀 프로젝트를 찾을 수 없습니다.' }),
    )
    const first = await mountView()
    await flushPromises()
    expect(first.wrapper.find('[data-message="not-found"]').text()).toContain(
      '팀 프로젝트를 찾을 수 없습니다.',
    )

    teamsApi.fetchTeamProject.mockRejectedValueOnce(
      apiError(404, { code: 'TEAM_404', message: '팀을 찾을 수 없습니다.' }),
    )
    const second = await mountView()
    await flushPromises()
    expect(second.wrapper.find('[data-action="back-to-teams"]').attributes('href')).toBe('/teams')

    teamsApi.fetchTeamProject
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValueOnce(detail())
    const third = await mountView()
    await flushPromises()
    expect(third.wrapper.find('[role="alert"]').text()).toContain('서버 오류입니다.')
    await third.wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(third.wrapper.find('h1').text()).toBe('study-mate')
  })

  it('AC19 다른 팀 프로젝트로 옮기면 늦게 온 이전 응답이 화면을 덮지 않는다', async () => {
    const late = deferred()
    teamsApi.fetchTeamProject
      .mockImplementationOnce(() => late.promise)
      .mockResolvedValueOnce(detail({ id: 8, name: 'second' }))
    const { wrapper, router } = await mountView()

    await router.push('/teams/12/projects/8')
    await flushPromises()
    late.resolve(detail())
    await flushPromises()

    expect(find(wrapper, 'h1').text()).toBe('second')
  })
})

describe('TeamProjectView 담당 폴더 (T-1a AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC14 폴더 트리를 고르고 저장하면 PUT 뒤 화면을 다시 불러온다', async () => {
    teamsApi.fetchTeamProject
      .mockResolvedValueOnce(detail({ members: [{ ...ME, ownedPaths: [] }, OTHER] }))
      .mockResolvedValueOnce(detail())
    analysesApi.fetchAnalysisFiles.mockResolvedValue([
      { id: 1, path: 'frontend/src/views/Login.vue', layer: 'vue' },
      { id: 2, path: 'backend/src/AuthController.java', layer: 'controller' },
    ])
    teamsApi.updateMyOwnership.mockResolvedValue({ paths: ['frontend'] })
    const { wrapper } = await mountView()
    await flushPromises()

    expect(find(wrapper, '[data-role="no-owned-paths"]').exists()).toBe(true)
    await find(wrapper, '[data-action="pick-ownership"]').trigger('click')
    await flushPromises()
    expect(analysesApi.fetchAnalysisFiles).toHaveBeenCalledWith(42)

    await find(wrapper, '[data-folder="frontend"] input').setValue(true)
    // 상위 폴더를 고르면 아래 폴더는 비활성이다
    const child = find(wrapper, '[data-folder="frontend/src/views"]')
    expect(child.find('input').attributes('disabled')).toBeDefined()
    expect(child.find('[data-role="covered"]').text()).toBe('상위 폴더에 포함')

    await find(wrapper, '[data-action="save-ownership"]').trigger('click')
    await flushPromises()

    expect(teamsApi.updateMyOwnership).toHaveBeenCalledWith(12, 7, ['frontend'])
    expect(teamsApi.fetchTeamProject).toHaveBeenCalledTimes(2)
    expect(find(wrapper, '[data-role="ownership-picker"]').exists()).toBe(false)
  })

  it('K-2b AC11 능력단위별 이해도 막대, 첫 항목에 가장 약한 능력단위 칩, 카드 보기 링크', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(
      detail({
        ncsUnits: [
          {
            code: '2001020212_23v6',
            name: '인터페이스 구현',
            subClass: '응용SW엔지니어링',
            correct: 1,
            total: 3,
            correctRate: 33,
          },
          {
            code: '2001020225_23v6',
            name: '화면 구현',
            subClass: '응용SW엔지니어링',
            correct: 1,
            total: 1,
            correctRate: 100,
          },
        ],
      }),
    )
    const { wrapper } = await mountView()
    await flushPromises()

    const section = find(wrapper, '[data-section="ncs-units"]')
    expect(section.find('h2').text()).toBe('능력단위별 이해도')
    const rows = section.findAll('[data-ncs-unit]')
    expect(rows).toHaveLength(2)
    expect(rows[0].text()).toContain('인터페이스 구현')
    expect(rows[0].text()).toContain('3문항')
    expect(rows[0].find('[data-role="weakest"]').text()).toBe('가장 약한 능력단위')
    expect(rows[1].find('[data-role="weakest"]').exists()).toBe(false)
    expect(rows[0].find('[data-role="bar"]').attributes('style')).toContain('width: 33%')
    expect(rows[1].find('[data-action="open-ncs-cards"]').attributes('href')).toBe(
      '/concepts?ncsUnit=2001020225_23v6',
    )
  })

  it('K-2b AC11 ncsUnits가 비어 있으면 능력단위 절을 그리지 않는다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(detail({ ncsUnits: [] }))
    const { wrapper } = await mountView()
    await flushPromises()

    expect(find(wrapper, '[data-section="layers"]').exists()).toBe(true)
    expect(find(wrapper, '[data-section="ncs-units"]').exists()).toBe(false)
  })
})
