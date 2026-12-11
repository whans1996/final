import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import TeamStatusView from '@/views/team/TeamStatusView.vue'
import * as teamsApi from '@/api/teams'
import { apiError, mountAt } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/teams', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchTeamStatus: vi.fn(),
  fetchPeerQuestions: vi.fn(),
  sendPeerQuestion: vi.fn(),
  fetchMemberStatus: vi.fn(),
}))

const ME = {
  userId: 3,
  nickname: '동환',
  role: 'OWNER',
  shareLevel: 'DETAIL',
  me: true,
  ownedPaths: [],
  lastStudyDate: '2026-12-07',
  quizCount: 3,
  reviewCount: 1,
  interviewAnswerCount: 2,
  mine: null,
  notMine: null,
}
const SUMMARY_ONLY = {
  ...ME,
  userId: 7,
  nickname: '합계만님',
  role: 'MEMBER',
  shareLevel: 'SUMMARY',
  me: false,
  lastStudyDate: null,
  quizCount: null,
  reviewCount: null,
  interviewAnswerCount: null,
}
const HIDDEN = { ...SUMMARY_ONLY, userId: 9, nickname: '숨김님', shareLevel: 'HIDDEN' }
const NEW_MEMBER = {
  ...ME,
  userId: 5,
  nickname: '새내기',
  role: 'MEMBER',
  me: false,
  lastStudyDate: null,
}

function status(partial) {
  return {
    days: 7,
    from: '2026-12-02',
    to: '2026-12-08',
    summary: {
      memberCount: 4,
      countedMemberCount: 3,
      analysisCount: 1,
      quizCount: 9,
      reviewCount: 3,
      reviewDue: 5,
      reviewDone: 3,
      reviewDoneRate: 60,
      ongoingChallengeCount: 2,
      achievedChallengeCount: 1,
    },
    projects: [{ id: 12, name: 'vibenote' }],
    projectId: null,
    members: [ME, NEW_MEMBER, SUMMARY_ONLY, HIDDEN],
    map: null,
    ...partial,
  }
}

const MAP = {
  folders: [
    {
      path: 'backend/team',
      owners: [{ userId: 3, nickname: '동환' }],
      understoodCount: 1,
      understoodBy: [{ userId: 3, nickname: '동환' }],
      missing: false,
    },
  ],
}

async function mountView(path = '/teams/12/status') {
  const mounted = await mountAt(TeamStatusView, path)
  await flushPromises()
  return mounted
}

describe('TeamStatusView SC-41 팀 현황 (WP-10)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC10 기간 토글(기본 7일), 팀 요약 카드, 멤버 행을 보이고 순위·정렬 버튼이 없다', async () => {
    teamsApi.fetchTeamStatus.mockResolvedValue(status({ projects: [] }))
    const { wrapper } = await mountView()

    expect(teamsApi.fetchTeamStatus).toHaveBeenCalledWith(
      12,
      expect.objectContaining({ days: 7, projectId: null }),
    )
    const toggles = wrapper.findAll('[data-days]')
    expect(toggles.map((t) => t.attributes('data-days'))).toEqual(['7', '30'])
    expect(wrapper.find('[data-days="7"]').attributes('aria-pressed')).toBe('true')
    const facts = Object.fromEntries(
      wrapper
        .findAll('[data-role="team-summary"] dl > div')
        .map((d) => [d.find('dt').text(), d.find('dd').text()]),
    )
    expect(facts).toEqual({
      분석: '1개',
      '퀴즈 풀이': '9개',
      '복습 완료': '3/5 (60%)',
      '진행 중 목표 달성': '1/2',
    })
    expect(wrapper.find('[data-role="team-summary"]').text()).toContain('숨김 멤버 제외')
    expect(
      wrapper.findAll('[data-member-row]').map((r) => r.attributes('data-member-row')),
    ).toEqual(['3', '5', '7', '9'])
    expect(wrapper.text()).not.toMatch(/순위|등수|1위/)
    expect(wrapper.find('[data-action="sort"]').exists()).toBe(false)
  })

  it('AC10 30일을 누르면 ?days=30으로 바꾸고 30일로 다시 불러온다', async () => {
    teamsApi.fetchTeamStatus.mockResolvedValue(status({ projects: [] }))
    const { wrapper, router } = await mountView()

    await wrapper.find('[data-days="30"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query.days).toBe('30')
    expect(teamsApi.fetchTeamStatus).toHaveBeenLastCalledWith(
      12,
      expect.objectContaining({ days: 30 }),
    )
    expect(wrapper.find('[data-days="30"]').attributes('aria-pressed')).toBe('true')
  })

  it('AC10 학습 기록이 0이면 빈 문구를 보인다', async () => {
    const empty = { ...status().summary, analysisCount: 0, quizCount: 0, reviewCount: 0 }
    teamsApi.fetchTeamStatus.mockResolvedValue(status({ summary: empty, projects: [] }))
    const { wrapper } = await mountView()

    expect(wrapper.find('[data-role="no-activity"]').text()).toBe('이번 기간에 학습 기록이 없어요')
  })

  it('이슈454 합계를 숨겼으면 목표만 보이고 이유 한 줄, 빈 활동 문구는 보이지 않는다', async () => {
    const hidden = {
      ...status().summary,
      analysisCount: null,
      quizCount: null,
      reviewCount: null,
      reviewDue: null,
      reviewDone: null,
      reviewDoneRate: null,
      totalsHidden: true,
    }
    teamsApi.fetchTeamStatus.mockResolvedValue(status({ summary: hidden, projects: [] }))
    const { wrapper } = await mountView()

    const summary = wrapper.find('[data-role="team-summary"]')
    expect(summary.text()).toContain('진행 중 목표 달성')
    expect(summary.text()).not.toContain('퀴즈 풀이')
    expect(summary.text()).not.toContain('null')
    expect(summary.find('[data-role="totals-hidden"]').text()).toContain(
      '인원이 적어 팀 합계를 숨겼어요',
    )
    expect(wrapper.find('[data-role="no-activity"]').exists()).toBe(false)
  })

  it('AC11 비공개 행은 개인 수치 대신 공개 범위 문구, 마지막 학습일이 없으면 "아직 없음", 본인 행에 "나"', async () => {
    teamsApi.fetchTeamStatus.mockResolvedValue(status({ projects: [] }))
    const { wrapper } = await mountView()

    const row = (id) => wrapper.find(`[data-member-row="${id}"]`)
    expect(row(3).find('[data-role="me"]').text()).toBe('나')
    expect(row(3).find('[data-role="last-study"]').text()).toContain('2026-12-07')
    expect(row(3).find('[data-role="counts"]').text()).toContain('퀴즈 3')
    expect(row(5).find('[data-role="me"]').exists()).toBe(false)
    expect(row(5).find('[data-role="last-study"]').text()).toContain('아직 없음')
    expect(row(7).find('[data-role="restricted"]').text()).toBe('합계만 공개')
    expect(row(7).find('[data-role="counts"]').exists()).toBe(false)
    expect(row(9).find('[data-role="restricted"]').text()).toBe('비공개')
  })

  it('AC12 프로젝트가 1개면 자동으로 골라 ?project=로 지도를 불러온다', async () => {
    teamsApi.fetchTeamStatus
      .mockResolvedValueOnce(status())
      .mockResolvedValueOnce(status({ projectId: 12, map: MAP }))
    const { wrapper, router } = await mountView()

    expect(router.currentRoute.value.query.project).toBe('12')
    expect(teamsApi.fetchTeamStatus).toHaveBeenLastCalledWith(
      12,
      expect.objectContaining({ projectId: 12 }),
    )
    expect(wrapper.find('[data-folder="backend/team"]').exists()).toBe(true)
  })

  it('AC12 프로젝트가 없으면 등록 안내와 팀 상세 링크', async () => {
    teamsApi.fetchTeamStatus.mockResolvedValue(status({ projects: [] }))
    const { wrapper } = await mountView()

    expect(wrapper.find('[data-role="no-project"]').text()).toContain(
      '팀 프로젝트를 등록하면 담당 지도가 생겨요',
    )
    expect(wrapper.find('[data-role="no-project"] a').attributes('href')).toBe('/teams/12')
  })

  it('AC12 프로젝트가 여럿이면 고르는 목록을 보이고, 고르면 ?project=로 바꾼다', async () => {
    const projects = [
      { id: 12, name: 'vibenote' },
      { id: 13, name: 'study-mate' },
    ]
    teamsApi.fetchTeamStatus.mockResolvedValue(status({ projects }))
    const { wrapper, router } = await mountView('/teams/12/status?days=30')

    expect(teamsApi.fetchTeamStatus).toHaveBeenCalledWith(
      12,
      expect.objectContaining({ days: 30, projectId: null }),
    )
    await wrapper.find('select[name="project"]').setValue('13')
    await flushPromises()

    expect(router.currentRoute.value.query).toMatchObject({ days: '30', project: '13' })
    expect(teamsApi.fetchTeamStatus).toHaveBeenLastCalledWith(
      12,
      expect.objectContaining({ days: 30, projectId: 13 }),
    )
  })

  it('AC12 멤버가 1명이면 지도 대신 초대 안내', async () => {
    teamsApi.fetchTeamStatus.mockResolvedValue(
      status({
        summary: { ...status().summary, memberCount: 1 },
        members: [ME],
        projectId: 12,
        map: MAP,
      }),
    )
    const { wrapper } = await mountView('/teams/12/status?project=12')

    expect(wrapper.find('[data-role="map-solo"]').text()).toBe('팀원을 초대하면 담당 지도가 생겨요')
  })

  it('404 TEAM_404면 팀 목록으로, 그 밖의 실패는 메시지와 다시 시도', async () => {
    teamsApi.fetchTeamStatus.mockRejectedValueOnce(
      apiError(404, { code: 'TEAM_404', message: '팀을 찾을 수 없습니다.' }),
    )
    const notFound = await mountView()
    await vi.waitFor(() => expect(notFound.router.currentRoute.value.fullPath).toBe('/teams'))

    teamsApi.fetchTeamStatus
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValueOnce(status({ projects: [] }))
    const { wrapper } = await mountView()
    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류입니다.')
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-role="team-summary"]').exists()).toBe(true)
  })

  describe('AC26 질문 탭', () => {
    it('AC26 ?tab=questions면 질문 탭을 열어 받은 질문을 불러오고, 현황 탭을 누르면 ?tab을 지운다', async () => {
      teamsApi.fetchTeamStatus.mockResolvedValue(status({ projects: [] }))
      teamsApi.fetchPeerQuestions.mockResolvedValue([])
      const { wrapper, router } = await mountView('/teams/12/status?tab=questions')

      expect(wrapper.find('[data-tab="questions"]').attributes('data-state')).toBe('active')
      expect(teamsApi.fetchPeerQuestions).toHaveBeenCalledWith(12, 'received', expect.anything())

      await wrapper.find('[data-tab="status"]').trigger('mousedown', { button: 0 })
      await flushPromises()
      expect(router.currentRoute.value.query.tab).toBeUndefined()
      expect(wrapper.find('[data-role="team-summary"]').exists()).toBe(true)
    })

    it('이슈422 답 알림 링크(?tab=questions&box=sent)로 오면 보낸 함을 연다', async () => {
      teamsApi.fetchTeamStatus.mockResolvedValue(status({ projects: [] }))
      teamsApi.fetchPeerQuestions.mockResolvedValue([])
      await mountView('/teams/12/status?tab=questions&box=sent')

      expect(teamsApi.fetchPeerQuestions).toHaveBeenCalledWith(12, 'sent', expect.anything())
      expect(teamsApi.fetchPeerQuestions).not.toHaveBeenCalledWith(
        12,
        'received',
        expect.anything(),
      )
    })

    it('AC26 담당 지도에서 질문하기를 누르면 질문 탭에 받는 사람·프로젝트·폴더가 채워진 쓰기 창이 열린다', async () => {
      teamsApi.fetchTeamStatus.mockResolvedValue(
        status({
          projectId: 12,
          map: {
            folders: [
              {
                path: 'frontend/src',
                owners: [{ userId: 5, nickname: '새내기' }],
                understoodCount: 0,
                understoodBy: [],
                missing: false,
              },
            ],
          },
        }),
      )
      teamsApi.fetchPeerQuestions.mockResolvedValue([])
      teamsApi.sendPeerQuestion.mockResolvedValue({ id: 1, createdAt: 'x' })
      const { wrapper, router } = await mountView('/teams/12/status?project=12')

      await wrapper.find('[data-folder="frontend/src"] [data-action="ask-owner"]').trigger('click')
      await flushPromises()

      expect(router.currentRoute.value.query.tab).toBe('questions')
      const form = wrapper.find('[data-role="question-form"]')
      expect(form.find('select[name="toUserId"]').element.value).toBe('5')
      // 받는 사람 후보는 나를 뺀 팀원
      expect(
        form.findAll('select[name="toUserId"] option[value]:not([value=""])').map((o) => o.text()),
      ).toEqual(['새내기', '합계만님', '숨김님'])
      await form.find('textarea[name="question"]').setValue('왜?')
      await form.find('form').trigger('submit')
      await flushPromises()
      expect(teamsApi.sendPeerQuestion).toHaveBeenCalledWith(12, {
        toUserId: 5,
        question: '왜?',
        projectId: 12,
        path: 'frontend/src',
      })
    })
  })

  it('AC28 보이는 멤버 행에만 "자세히"가 있고, 누르면 그 멤버 서랍이 열린다', async () => {
    teamsApi.fetchTeamStatus.mockResolvedValue(status({ projects: [] }))
    teamsApi.fetchMemberStatus.mockResolvedValue({ weeks: [], weakConcepts: [] })
    const { wrapper } = await mountView()

    expect(wrapper.find('[data-member-row="3"] [data-action="open-member"]').exists()).toBe(true)
    expect(wrapper.find('[data-member-row="5"] [data-action="open-member"]').exists()).toBe(true)
    expect(wrapper.find('[data-member-row="7"] [data-action="open-member"]').exists()).toBe(false)
    expect(wrapper.find('[data-member-row="9"] [data-action="open-member"]').exists()).toBe(false)

    await wrapper.find('[data-member-row="5"] [data-action="open-member"]').trigger('click')
    await flushPromises()

    expect(teamsApi.fetchMemberStatus).toHaveBeenCalledWith(12, 5, expect.anything())
    expect(document.body.querySelector('[data-role="member-drawer"] h2').textContent).toContain(
      '새내기',
    )
  })
})
