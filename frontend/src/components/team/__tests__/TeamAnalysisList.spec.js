import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import TeamAnalysisList from '@/components/team/TeamAnalysisList.vue'
import * as teamsApi from '@/api/teams'
import { useAuthStore } from '@/stores/auth'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/teams', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchTeamAnalyses: vi.fn(),
  unshareTeamAnalysis: vi.fn(),
  updateTeamAnalysisOpen: vi.fn(),
}))
vi.mock('@/api/analyses', () => ({ fetchAnalyses: vi.fn() }))

const item = (analysisId, partial = {}) => ({
  analysisId,
  title: `분석 ${analysisId}`,
  projectName: 'p',
  level: 'JUNIOR',
  sharedBy: { userId: 3, nickname: '나' },
  sharedAt: '2026-12-07T10:00:00+09:00',
  questionCount: 1,
  solvedMemberCount: 0,
  myLastAttempt: null,
  canUnshare: true,
  contentOpen: false,
  ...partial,
})

async function mountList(items, meId = 3) {
  setActivePinia(createPinia())
  useAuthStore().setSession({
    accessToken: 'a',
    user: { id: meId, nickname: 'x', level: 'JUNIOR', role: 'USER' },
  })
  teamsApi.fetchTeamAnalyses.mockResolvedValue(items)
  const wrapper = mount(TeamAnalysisList, {
    props: { teamId: 12, memberCount: 3 },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return wrapper
}

const row = (wrapper, id) => wrapper.find(`[data-team-analysis="${id}"]`)

describe('TeamAnalysisList 내용 공개 (WP-10 AC20)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC20 contentOpen이면 분석 보기 링크(SC-07)가 있고 아니면 없다', async () => {
    const wrapper = await mountList([
      item(1, { contentOpen: true, sharedBy: { userId: 9, nickname: '남' } }),
      item(2),
    ])

    const link = row(wrapper, 1).find('[data-action="view-analysis"]')
    expect(link.exists()).toBe(true)
    expect(link.text()).toBe('분석 보기')
    expect(link.findComponent(RouterLinkStub).props('to')).toBe('/analyses/1')
    expect(row(wrapper, 2).find('[data-action="view-analysis"]').exists()).toBe(false)
  })

  it('AC20 공유한 사람에게만 내용 공개 스위치가 보인다', async () => {
    const wrapper = await mountList([
      item(1, { contentOpen: true }),
      item(2, { sharedBy: { userId: 9, nickname: '남' } }),
    ])

    const toggle = row(wrapper, 1).find('[data-action="toggle-content-open"]')
    expect(toggle.attributes('role')).toBe('switch')
    expect(toggle.attributes('aria-checked')).toBe('true')
    expect(row(wrapper, 2).find('[data-action="toggle-content-open"]').exists()).toBe(false)
  })

  it('AC20 스위치를 누르면 updateTeamAnalysisOpen 후 목록을 다시 불러온다', async () => {
    const wrapper = await mountList([item(2)])
    teamsApi.updateTeamAnalysisOpen.mockResolvedValue({ analysisId: 2, openContent: true })
    teamsApi.fetchTeamAnalyses.mockResolvedValue([item(2, { contentOpen: true })])

    await row(wrapper, 2).find('[data-action="toggle-content-open"]').trigger('click')
    await flushPromises()

    expect(teamsApi.updateTeamAnalysisOpen).toHaveBeenCalledWith(12, 2, true)
    expect(teamsApi.fetchTeamAnalyses).toHaveBeenCalledTimes(2)
    expect(
      row(wrapper, 2).find('[data-action="toggle-content-open"]').attributes('aria-checked'),
    ).toBe('true')
    expect(row(wrapper, 2).find('[data-action="view-analysis"]').exists()).toBe(true)
  })

  it('AC20 바꾸기에 실패하면 서버 메시지를 보이고 상태는 그대로다', async () => {
    const wrapper = await mountList([item(2)])
    teamsApi.updateTeamAnalysisOpen.mockRejectedValue(
      apiError(403, { code: 'TEAM_018', message: '공유한 사람만 내용 공개를 바꿀 수 있습니다.' }),
    )

    await row(wrapper, 2).find('[data-action="toggle-content-open"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="content-open"]').text()).toBe(
      '공유한 사람만 내용 공개를 바꿀 수 있습니다.',
    )
    expect(
      row(wrapper, 2).find('[data-action="toggle-content-open"]').attributes('aria-checked'),
    ).toBe('false')
  })
})
