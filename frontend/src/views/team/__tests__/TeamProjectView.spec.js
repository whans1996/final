import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import TeamProjectView from '@/views/team/TeamProjectView.vue'
import * as teamsApi from '@/api/teams'
import * as analysesApi from '@/api/analyses'
import { apiError, deferred, mountAt } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/teams', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchTeamProject: vi.fn(),
  updateMyOwnership: vi.fn(),
  joinTeamProject: vi.fn(),
  leaveTeamProject: vi.fn(),
  fetchTeamHeatmap: vi.fn(),
  fetchMyRadar: vi.fn(),
  updateShareDetail: vi.fn(),
  fetchTeamAuthors: vi.fn(),
  syncTeamAuthors: vi.fn(),
  saveTeamAuthors: vi.fn(),
  updateMyGithubLogin: vi.fn(),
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
    me: { userId: 3, analysisId: 42, participating: true },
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
      detail({
        members: [{ ...ME, userId: 99 }, OTHER],
        me: { userId: 5, analysisId: null, participating: true },
      }),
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

  it('이슈454 합계를 숨겼으면 레이어 막대·풀이 없음 안내 대신 이유 한 줄을 보이고 멤버별 표는 그대로다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(
      detail({ modules: [], ncsUnits: [], totalsHidden: true }),
    )
    const { wrapper } = await mountView()
    await flushPromises()

    expect(find(wrapper, '[data-role="totals-hidden"]').text()).toContain(
      '인원이 적어 팀 합계를 숨겼어요',
    )
    expect(find(wrapper, '[data-role="no-solves"]').exists()).toBe(false)
    expect(find(wrapper, '[data-section="ncs-units"]').exists()).toBe(false)
    expect(find(wrapper, '[data-role="members-table"]').exists()).toBe(true)
  })

  it('AC13 아무도 풀지 않았으면 표 대신 안내를 보여 준다', async () => {
    const unsolved = { ...ME, lastAttempt: null, modules: [], mine: null, notMine: null }
    teamsApi.fetchTeamProject.mockResolvedValue(
      detail({ modules: [], solvedMemberCount: 0, members: [unsolved, OTHER] }),
    )
    const { wrapper } = await mountView()
    await flushPromises()

    expect(find(wrapper, '[data-role="no-solves"]').text()).toBe(
      '아직 퀴즈를 푼 팀원이 없어요. 각자 분석하고 퀴즈를 풀면 레이어별 이해도가 보여요.',
    )
    expect(find(wrapper, '[data-role="members-table"]').exists()).toBe(false)
  })

  it('AC13 TEAM_016·TEAM_404·그 밖의 실패를 구분해 보여 준다', async () => {
    teamsApi.fetchTeamProject.mockRejectedValueOnce(
      apiError(404, { code: 'TEAM_016', message: '팀 프로젝트를 찾을 수 없어요.' }),
    )
    const first = await mountView()
    await flushPromises()
    expect(first.wrapper.find('[data-message="not-found"]').text()).toContain(
      '팀 프로젝트를 찾을 수 없어요.',
    )

    teamsApi.fetchTeamProject.mockRejectedValueOnce(
      apiError(404, { code: 'TEAM_404', message: '팀을 찾을 수 없어요.' }),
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

  it('WP-10 AC14 기준 분석에 없는 내 담당 폴더 칩에 배지를 보인다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(
      detail({
        members: [
          {
            ...ME,
            ownedPaths: ['frontend/src/views', 'backend/old'],
            missingPaths: ['backend/old'],
          },
          OTHER,
        ],
      }),
    )
    const { wrapper } = await mountView()
    await flushPromises()

    const chips = wrapper.findAll('[data-role="owned-paths"] [data-owned-path]')
    expect(chips.map((c) => c.attributes('data-owned-path'))).toEqual([
      'frontend/src/views',
      'backend/old',
    ])
    expect(chips[0].find('[data-role="missing-path"]').exists()).toBe(false)
    expect(chips[1].find('[data-role="missing-path"]').text()).toBe('지금 분석에 없는 폴더예요')
  })

  it('WP-10 AC14 저장이 400이면 details.paths 문구를 고르기 아래에 보인다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(detail())
    analysesApi.fetchAnalysisFiles.mockResolvedValue([
      { id: 1, path: 'frontend/src/views/Login.vue', layer: 'vue' },
    ])
    teamsApi.updateMyOwnership.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: { paths: '기준 분석에 없는 폴더예요: backend/old' },
      }),
    )
    const { wrapper } = await mountView()
    await flushPromises()

    await find(wrapper, '[data-action="pick-ownership"]').trigger('click')
    await flushPromises()
    await find(wrapper, '[data-action="save-ownership"]').trigger('click')
    await flushPromises()

    expect(find(wrapper, '[data-error="save-ownership"]').text()).toBe(
      '기준 분석에 없는 폴더예요: backend/old',
    )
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

describe('TeamProjectView 내 분석 연결·공개 수준 (WP-1 AC14)', () => {
  let wrapper

  beforeEach(() => {
    vi.resetAllMocks()
  })

  afterEach(() => {
    wrapper?.unmount()
    document.body.innerHTML = ''
  })

  const notConnected = () =>
    detail({
      analyzedMemberCount: 0,
      members: [{ ...OTHER, userId: 3, nickname: '새싹개발자', role: 'OWNER' }, { ...OTHER }],
      me: { userId: 3, analysisId: null, participating: false },
    })
  const dialog = () => document.querySelector('[role="dialog"]')
  const dialogButton = (label) =>
    [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)

  async function mountAttached() {
    const mounted = await mountAt(TeamProjectView, '/teams/12/projects/7')
    wrapper = mounted.wrapper
    // 확인 창(Reka Dialog)이 body로 그려지므로 붙여서 띄운다
    document.body.appendChild(wrapper.element)
    await flushPromises()
    return wrapper
  }

  async function settle() {
    await flushPromises()
    await nextTick()
  }

  it('AC14 연결하지 않았으면 스위치가 꺼져 있고 "분석하지 않았어요" 대신 연결 안내를 보인다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(notConnected())
    await mountAttached()

    const toggle = find(wrapper, '[data-action="participation"]')
    expect(toggle.element.checked).toBe(false)
    expect(find(wrapper, '[data-role="not-connected"]').exists()).toBe(true)
    expect(find(wrapper, '[data-role="not-analyzed"]').exists()).toBe(false)
    expect(find(wrapper, '[data-action="analyze"]').exists()).toBe(true)
  })

  it('WP-4 AC26 "내 분석 연결" 근처에 저장소 주소로 분석한 것만 연결된다고 알린다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(notConnected())
    await mountAttached()

    expect(find(wrapper, '[data-section="participation"] [data-role="url-only"]').text()).toBe(
      '저장소 주소로 분석한 것만 연결돼요',
    )
  })

  it('AC14 켜면 바로 연결하지 않고 확인 문구를 보인 뒤 "연결하기"를 눌러야 PUT하고 다시 불러온다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValueOnce(notConnected()).mockResolvedValue(detail())
    teamsApi.joinTeamProject.mockResolvedValue({ participating: true })
    await mountAttached()

    await find(wrapper, '[data-action="participation"]').setValue(true)
    await settle()

    expect(teamsApi.joinTeamProject).not.toHaveBeenCalled()
    expect(find(wrapper, '[data-action="participation"]').element.checked).toBe(false)
    expect(dialog().textContent).toContain(
      '이 저장소의 내 최신 분석(비공개 포함)의 수준·버전·퀴즈 결과가 내 공개 범위대로 팀에 보여요',
    )

    dialogButton('연결하기').click()
    await settle()

    expect(teamsApi.joinTeamProject).toHaveBeenCalledWith(12, 7)
    expect(teamsApi.fetchTeamProject).toHaveBeenCalledTimes(2)
    expect(dialog()).toBeNull()
    expect(find(wrapper, '[data-action="participation"]').element.checked).toBe(true)
    expect(find(wrapper, '[data-action="my-analysis"]').exists()).toBe(true)
  })

  it('AC14 확인 창에서 취소하면 연결하지 않는다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(notConnected())
    await mountAttached()

    await find(wrapper, '[data-action="participation"]').setValue(true)
    await settle()
    dialogButton('취소').click()
    await settle()

    expect(teamsApi.joinTeamProject).not.toHaveBeenCalled()
    expect(find(wrapper, '[data-action="participation"]').element.checked).toBe(false)
  })

  it('AC14 연결을 끄면 확인 없이 DELETE하고 다시 불러온다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValueOnce(detail()).mockResolvedValue(notConnected())
    teamsApi.leaveTeamProject.mockResolvedValue(undefined)
    await mountAttached()

    await find(wrapper, '[data-action="participation"]').setValue(false)
    await settle()

    expect(teamsApi.leaveTeamProject).toHaveBeenCalledWith(12, 7)
    expect(dialog()).toBeNull()
    expect(find(wrapper, '[data-role="not-connected"]').exists()).toBe(true)
  })

  it('AC14 연결이 실패하면 창을 닫고 스위치를 끈 채 서버 메시지를 보인다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(notConnected())
    teamsApi.joinTeamProject.mockRejectedValue(
      apiError(404, { code: 'TEAM_016', message: '팀 프로젝트를 찾을 수 없어요.' }),
    )
    await mountAttached()

    await find(wrapper, '[data-action="participation"]').setValue(true)
    await settle()
    dialogButton('연결하기').click()
    await settle()

    expect(dialog()).toBeNull()
    expect(find(wrapper, '[data-action="participation"]').element.checked).toBe(false)
    expect(find(wrapper, '[data-error="participation"]').text()).toBe(
      '팀 프로젝트를 찾을 수 없어요.',
    )
  })

  it('AC14 다른 멤버 행이 SUMMARY·HIDDEN이면 점수 칸에 "합계만 공개"·"비공개", 본인 행은 그대로다', async () => {
    const hiddenRow = { ...OTHER, userId: 6, nickname: '숨김님', shareLevel: 'HIDDEN' }
    teamsApi.fetchTeamProject.mockResolvedValue(
      detail({
        members: [{ ...ME, shareLevel: 'SUMMARY' }, { ...OTHER, shareLevel: 'SUMMARY' }, hiddenRow],
      }),
    )
    await mountAttached()

    const rows = wrapper.findAll('[data-member-row]')
    expect(rows[0].find('[data-cell="restricted"]').exists()).toBe(false)
    expect(rows[0].find('[data-cell="mine"]').text()).toBe('1/1')
    expect(rows[1].find('[data-cell="restricted"]').text()).toBe('합계만 공개')
    expect(rows[1].find('[data-cell="analysis"]').text()).not.toBe('분석 전')
    expect(rows[1].find('[data-cell="owned"]').exists()).toBe(true)
    expect(rows[2].find('[data-cell="restricted"]').text()).toBe('비공개')
  })

  it('AC13 HIDDEN인 본인만 풀어 팀 합계가 비어도 본인 행과 본인 레이어 열은 보인다 (PR #374 Codex)', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(
      detail({
        solvedMemberCount: 0,
        modules: [],
        members: [{ ...ME, shareLevel: 'HIDDEN' }, OTHER],
      }),
    )
    await mountAttached()

    expect(find(wrapper, '[data-role="no-solves"]').text()).toBe(
      '팀 합계에 들어간 풀이가 아직 없어요. 내 공개 범위가 "숨김"이면 내 풀이는 나에게만 보여요.',
    )
    expect(find(wrapper, '[data-role="members-table"]').exists()).toBe(true)
    const rows = wrapper.findAll('[data-member-row]')
    const cells = rows[0].findAll('[data-cell="layer"]')
    expect(cells).toHaveLength(2)
    expect(cells.map((c) => c.text())).toEqual(['1/2', '1/1'])
  })
})

describe('TeamProjectView 직무 분포 (WP-8 AC25)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  const JOBS = [
    { code: 'APP_SW', name: '응용SW 개발자', memberCount: 0, conceptCount: 9 },
    { code: 'DB', name: 'DB 엔지니어', memberCount: 1, conceptCount: 4 },
    { code: 'SECURITY', name: '보안 엔지니어', memberCount: 0, conceptCount: 0 },
    { code: 'UI_UX', name: '프론트엔드 개발자', memberCount: 0, conceptCount: 0 },
    { code: 'ARCHITECTURE', name: 'SW 아키텍트', memberCount: 0, conceptCount: 0 },
    { code: 'TEST', name: 'QA 엔지니어', memberCount: 0, conceptCount: 0 },
  ]

  it('AC25 jobs로 "직무 분포" 절을 그리고 멤버 행에 희망 직무 배지(값이 있을 때만)를 붙인다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(
      detail({
        jobs: JOBS,
        members: [
          { ...ME, desiredJob: 'DB' },
          { ...OTHER, desiredJob: null },
        ],
      }),
    )
    const { wrapper } = await mountView()
    await flushPromises()

    const section = find(wrapper, '[data-section="job-distribution"]')
    expect(section.text()).toContain('직무 분포')
    expect(section.findAll('[data-job]')).toHaveLength(6)
    expect(section.find('[data-job="APP_SW"] [data-role="no-members"]').exists()).toBe(true)
    const rows = wrapper.findAll('[data-member-row]')
    expect(rows[0].find('[data-role="desired-job"]').text()).toBe('DB 엔지니어')
    expect(rows[1].find('[data-role="desired-job"]').exists()).toBe(false)
  })

  it('AC25 코드 개념이 모두 0이거나 jobs가 없으면 절을 그리지 않는다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(
      detail({ jobs: JOBS.map((j) => ({ ...j, conceptCount: 0 })) }),
    )
    const { wrapper } = await mountView()
    await flushPromises()
    expect(find(wrapper, '[data-section="job-distribution"]').exists()).toBe(false)

    teamsApi.fetchTeamProject.mockResolvedValue(detail())
    const second = await mountView()
    await flushPromises()
    expect(find(second.wrapper, '[data-section="job-distribution"]').exists()).toBe(false)
  })
})

describe('TeamProjectView 가장 약한 층 1줄 (NU-3 AC21)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  const CONTROLLER_OWNER = {
    ...OTHER,
    shareLevel: 'DETAIL',
    ownedPaths: ['backend/src/main/java/com/demo/controller'],
  }

  it('AC21 맨 위에 설명할 수 있는 팀원이 가장 적은 층 한 줄과 "담당자에게 묻기"·"내 분석에서 이 층 보기"', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(detail({ members: [ME, CONTROLLER_OWNER] }))
    const { wrapper } = await mountView()
    await flushPromises()

    const weakest = find(wrapper, '[data-section="weakest-layer"]')
    // 컨트롤러: 동환 1/2(50%)·프론트담당 풀이 없음 → 0명, 화면(Vue): 1/1 → 1명. 기타는 세지 않는다
    expect(weakest.get('[data-role="weakest-line"]').text()).toBe(
      'API 입구 층을 설명할 수 있는 팀원이 0/2명',
    )
    const html = wrapper.html()
    expect(html.indexOf('data-section="weakest-layer"')).toBeLessThan(
      html.indexOf('data-section="my-status"'),
    )

    const ask = new URL(
      weakest.get('[data-action="ask-layer-owner"]').attributes('href'),
      'http://x',
    )
    expect(ask.pathname).toBe('/teams/12/status')
    expect(Object.fromEntries(ask.searchParams)).toEqual({
      tab: 'questions',
      project: '7',
      ask: '5',
      path: 'backend/src/main/java/com/demo/controller',
    })
    expect(weakest.get('[data-action="ask-layer-owner"]').text()).toBe('담당자에게 묻기')
    const mine = weakest.get('[data-action="open-weakest-layer"]')
    expect(mine.text()).toBe('내 분석에서 이 층 보기')
    expect(mine.attributes('href')).toBe('/analyses/42?tab=files&layer=controller')
  })

  it('AC21 그 층 담당자가 없으면 질문 탭만 열고, 내 분석이 없으면 "내 분석에서 이 층 보기"가 없다', async () => {
    teamsApi.fetchTeamProject.mockResolvedValue(
      detail({ me: { userId: 3, analysisId: null, participating: true } }),
    )
    const { wrapper } = await mountView()
    await flushPromises()

    const weakest = find(wrapper, '[data-section="weakest-layer"]')
    const ask = new URL(
      weakest.get('[data-action="ask-layer-owner"]').attributes('href'),
      'http://x',
    )
    expect(Object.fromEntries(ask.searchParams)).toEqual({ tab: 'questions', project: '7' })
    expect(weakest.find('[data-action="open-weakest-layer"]').exists()).toBe(false)
  })

  it('AC21 아무도 풀지 않았으면 약한 층 줄이 없다', async () => {
    const unsolved = { ...ME, lastAttempt: null, modules: [], mine: null, notMine: null }
    teamsApi.fetchTeamProject.mockResolvedValue(
      detail({ modules: [], solvedMemberCount: 0, members: [unsolved, OTHER] }),
    )
    const { wrapper } = await mountView()
    await flushPromises()

    expect(find(wrapper, '[data-section="weakest-layer"]').exists()).toBe(false)
  })

  it('AC21 레이어별·멤버별 표와 능력단위별 이해도는 접힌 "전체 표 보기" 안에 있다', async () => {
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
        ],
      }),
    )
    const { wrapper } = await mountView()
    await flushPromises()

    const all = find(wrapper, '[data-section="all-tables"]')
    expect(all.element.tagName).toBe('DETAILS')
    expect(all.attributes('open')).toBeUndefined()
    expect(all.get('summary').text()).toContain('전체 표 보기')
    expect(all.find('[data-section="layers"]').exists()).toBe(true)
    expect(all.find('[data-role="members-table"]').exists()).toBe(true)
    expect(all.find('[data-section="ncs-units"]').exists()).toBe(true)
  })
})

describe('TeamProjectView FR-1h 히트맵·레이더·자세히 공유', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    teamsApi.fetchTeamProject.mockResolvedValue(detail())
    teamsApi.fetchTeamHeatmap.mockResolvedValue({
      areas: ['FE', 'BE', 'NETWORK', 'CS', 'DB'],
      cells: [
        { module: 'backend/src/main/java/com/demo/auth', area: 'BE', understood: 3, total: 4 },
      ],
      contributorCount: 3,
      hidden: false,
    })
    teamsApi.fetchTeamAuthors.mockResolvedValue({
      canSync: true,
      syncedAt: null,
      me: { participating: true, githubLogin: null },
      files: [],
      modules: [],
    })
  })

  it('AC88 팀 화면 기본으로 히트맵을 보인다 (이름 없음)', async () => {
    const { wrapper } = await mountView()
    await flushPromises()

    expect(teamsApi.fetchTeamHeatmap).toHaveBeenCalledWith(12, 7, expect.anything())
    const section = find(wrapper, '[data-section="heatmap"]')
    expect(section.exists()).toBe(true)
    expect(section.find('[data-cell="backend/src/main/java/com/demo/auth|BE"]').text()).toContain(
      '75%',
    )
    expect(section.text()).not.toContain('새싹개발자')
  })

  it('AC90 내 레이더 버튼을 누르면 본인 레이더를 불러와 보인다', async () => {
    teamsApi.fetchMyRadar.mockResolvedValue({
      jobRole: 'BACKEND',
      jobRoleLabel: '백엔드',
      participating: true,
      axes: [{ area: 'BE', label: '백엔드', mine: 50, required: 80, understood: 1, total: 2 }],
    })
    const { wrapper } = await mountView()
    await flushPromises()

    await find(wrapper, '[data-action="toggle-radar"]').trigger('click')
    await flushPromises()
    expect(teamsApi.fetchMyRadar).toHaveBeenCalledWith(12, 7, expect.anything())
    expect(find(wrapper, '[data-axis="BE"]').text()).toContain('50%')
    expect(find(wrapper, '[data-role="radar-below"]').text()).toContain('백엔드')
  })

  it('AC91 자세히 공유 스위치는 기본 꺼짐이고 켜면 저장 뒤 다시 불러온다', async () => {
    teamsApi.updateShareDetail.mockResolvedValue({ enabled: true, shareLevel: 'DETAIL' })
    const { wrapper } = await mountView()
    await flushPromises()

    const toggle = find(wrapper, '[data-action="share-detail"]')
    expect(toggle.element.checked).toBe(false)
    toggle.element.checked = true
    await toggle.trigger('change')
    await flushPromises()
    expect(teamsApi.updateShareDetail).toHaveBeenCalledWith(12, true)
    expect(teamsApi.fetchTeamProject).toHaveBeenCalledTimes(2)
    expect(teamsApi.fetchTeamHeatmap).toHaveBeenCalledTimes(2)
  })

  it('AC91 자세히 공유를 바꾸면 열려 있는 내 레이더와 작성 × 이해 지도도 다시 받는다 (리뷰 P2)', async () => {
    teamsApi.updateShareDetail.mockResolvedValue({ enabled: true, shareLevel: 'DETAIL' })
    teamsApi.fetchMyRadar.mockResolvedValue({
      jobRole: 'BACKEND',
      jobRoleLabel: '백엔드',
      participating: true,
      axes: [{ area: 'BE', label: '백엔드', mine: 50, required: 80, understood: 1, total: 2 }],
    })
    const { wrapper } = await mountView()
    await flushPromises()
    await find(wrapper, '[data-action="toggle-radar"]').trigger('click')
    await flushPromises()
    expect(teamsApi.fetchMyRadar).toHaveBeenCalledTimes(1)
    expect(teamsApi.fetchTeamAuthors).toHaveBeenCalledTimes(1)

    const toggle = find(wrapper, '[data-action="share-detail"]')
    toggle.element.checked = true
    await toggle.trigger('change')
    await flushPromises()

    expect(teamsApi.fetchMyRadar).toHaveBeenCalledTimes(2)
    expect(teamsApi.fetchTeamAuthors).toHaveBeenCalledTimes(2)
  })

  it('AC90 내 레이더를 닫았다 열면 앞서 받은 값 대신 새로 받는다 (리뷰 P3)', async () => {
    teamsApi.fetchMyRadar.mockResolvedValue({
      jobRole: null,
      jobRoleLabel: null,
      participating: true,
      axes: [],
    })
    const { wrapper } = await mountView()
    await flushPromises()
    const button = find(wrapper, '[data-action="toggle-radar"]')
    await button.trigger('click')
    await flushPromises()
    await button.trigger('click')
    expect(find(wrapper, '[data-section="my-radar"]').exists()).toBe(false)
    await button.trigger('click')
    await flushPromises()

    expect(teamsApi.fetchMyRadar).toHaveBeenCalledTimes(2)
  })
})
