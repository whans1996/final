import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import TeamAuthorsPanel from '@/components/team/TeamAuthorsPanel.vue'
import * as teamsApi from '@/api/teams'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/teams', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchTeamAuthors: vi.fn(),
  syncTeamAuthors: vi.fn(),
  saveTeamAuthors: vi.fn(),
  updateMyGithubLogin: vi.fn(),
}))

const AUTH = 'backend/src/main/java/com/demo/auth/AuthController.java'
const AUTH_MODULE = 'backend/src/main/java/com/demo/auth'
const MEMBERS = [
  { userId: 3, nickname: '새싹' },
  { userId: 5, nickname: '민준' },
]

function authors(partial) {
  return {
    canSync: true,
    syncedAt: null,
    me: { participating: true, githubLogin: null },
    files: [
      {
        path: AUTH,
        module: AUTH_MODULE,
        confirmed: false,
        authors: [
          { userId: 5, nickname: '민준', githubLogin: 'mj', commits: 4 },
          { userId: null, nickname: null, githubLogin: 'stranger', commits: 1 },
        ],
      },
    ],
    modules: [
      {
        module: AUTH_MODULE,
        authorCount: 1,
        explainerCount: 1,
        onlyAuthorsKnow: true,
        busFactorOne: true,
        gap: true,
        suggestedFlowUnit: { analysisId: 42, flowUnitId: 9, title: '로그인' },
        askUserIds: [5],
      },
    ],
    ...partial,
  }
}

async function mountPanel(extraProps = {}) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:p(.*)*', component: { template: '<div />' } }],
  })
  await router.push('/teams/12/projects/7')
  const wrapper = mount(TeamAuthorsPanel, {
    props: { teamId: 12, projectId: 7, members: MEMBERS, ...extraProps },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

describe('TeamAuthorsPanel FR-1h', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    teamsApi.fetchTeamAuthors.mockResolvedValue(authors())
  })

  it('AC92 GitHub 초안의 만든 사람을 보이고 짝 없는 아이디는 그대로 적는다', async () => {
    const wrapper = await mountPanel()
    expect(teamsApi.fetchTeamAuthors).toHaveBeenCalledWith(12, 7, expect.anything())
    const file = wrapper.find(`[data-file="${AUTH}"]`)
    expect(file.find('[data-role="draft"]').exists()).toBe(true)
    expect(file.find('[data-role="file-authors"]').text()).toContain('민준')
    expect(file.find('[data-role="file-authors"]').text()).toContain('@stranger (팀원과 짝 없음)')
  })

  it('AC92·AC94 불러오기를 누르면 GitHub 초안을 다시 받고 실패하면 직접 지정 안내를 보인다', async () => {
    teamsApi.syncTeamAuthors.mockResolvedValueOnce(
      authors({ syncedAt: '2026-12-21T21:00:00+09:00' }),
    )
    const wrapper = await mountPanel()
    await wrapper.find('[data-action="sync-authors"]').trigger('click')
    await flushPromises()
    expect(teamsApi.syncTeamAuthors).toHaveBeenCalledWith(12, 7)
    expect(wrapper.find('[data-role="synced-at"]').exists()).toBe(true)

    teamsApi.syncTeamAuthors.mockRejectedValueOnce(
      apiError(503, {
        code: 'TEAM_027',
        message:
          'GitHub에서 만든 사람을 불러오지 못했어요. 잠시 뒤 다시 하거나 직접 지정해 주세요.',
      }),
    )
    await wrapper.find('[data-action="sync-authors"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-error="sync"]').text()).toContain('직접 지정')
  })

  it('AC93 GitHub 저장소가 아니면 불러오기 대신 직접 지정 안내', async () => {
    teamsApi.fetchTeamAuthors.mockResolvedValue(authors({ canSync: false }))
    const wrapper = await mountPanel()
    expect(wrapper.find('[data-action="sync-authors"]').exists()).toBe(false)
    expect(wrapper.find('[data-role="manual-only"]').exists()).toBe(true)
  })

  it('AC93 확인·수정에서 팀원을 고르고 저장하면 그 파일을 확정으로 보낸다', async () => {
    teamsApi.saveTeamAuthors.mockResolvedValue(
      authors({
        files: [
          {
            path: AUTH,
            module: AUTH_MODULE,
            confirmed: true,
            authors: [
              { userId: 5, nickname: '민준', githubLogin: 'mj', commits: 4 },
              { userId: 3, nickname: '새싹', githubLogin: null, commits: 0 },
            ],
          },
        ],
      }),
    )
    const wrapper = await mountPanel()
    await wrapper.find('[data-action="edit-authors"]').trigger('click')
    const pick = wrapper.find(`[data-pick="${AUTH}|3"]`)
    expect(wrapper.find(`[data-pick="${AUTH}|5"]`).element.checked).toBe(true)
    pick.element.checked = true
    await pick.trigger('change')
    await wrapper.find('[data-action="save-authors"]').trigger('click')
    await flushPromises()

    expect(teamsApi.saveTeamAuthors).toHaveBeenCalledWith(12, 7, [{ path: AUTH, userIds: [5, 3] }])
    expect(wrapper.find('[data-role="confirmed"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="save-authors"]').exists()).toBe(false)
  })

  it('AC95·AC96 격차 모듈에 표시와 흐름 단원 배정·만든 사람에게 질문 링크를 보인다', async () => {
    const wrapper = await mountPanel()
    const card = wrapper.find(`[data-gap="${AUTH_MODULE}"]`)
    expect(card.text()).toContain('만든 사람 1명 · 설명할 수 있는 사람 1명')
    expect(card.find('[data-role="only-authors"]').text()).toBe('만든 사람만 아는 모듈')
    expect(card.find('[data-role="bus-factor"]').text()).toBe('발표 버스 팩터 1')
    expect(card.find('[data-action="assign-flow-unit"]').attributes('href')).toBe(
      '/analyses/42/learn/9',
    )
    const ask = card.find('[data-action="ask-author"]').attributes('href')
    expect(ask).toContain('/teams/12/status?')
    expect(ask).toContain('tab=questions')
    expect(ask).toContain('ask=5')
    expect(ask).toContain('project=7')
  })

  it('AC95 만든 사람만 아는지가 숨겨지면(null) 표시하지 않고 버스 팩터만 보인다', async () => {
    teamsApi.fetchTeamAuthors.mockResolvedValue(
      authors({ modules: [{ ...authors().modules[0], onlyAuthorsKnow: null }] }),
    )
    const wrapper = await mountPanel()
    const card = wrapper.find(`[data-gap="${AUTH_MODULE}"]`)
    expect(card.find('[data-role="only-authors"]').exists()).toBe(false)
    expect(card.find('[data-role="bus-factor"]').exists()).toBe(true)
  })

  it('AC95 설명할 수 있는 사람 수가 모두 숨겨지면 격차 카드 대신 이유 한 줄', async () => {
    teamsApi.fetchTeamAuthors.mockResolvedValue(
      authors({
        modules: [
          {
            ...authors().modules[0],
            explainerCount: null,
            onlyAuthorsKnow: false,
            busFactorOne: false,
            gap: false,
            suggestedFlowUnit: null,
          },
        ],
      }),
    )
    const wrapper = await mountPanel()
    expect(wrapper.find('[data-gap]').exists()).toBe(false)
    expect(wrapper.find('[data-role="explainers-hidden"]').text()).toContain('숨겼어요')
  })

  it('AC98 참여자는 GitHub 아이디를 저장하고 형식 오류는 필드 아래에 보인다', async () => {
    teamsApi.updateMyGithubLogin.mockResolvedValueOnce({ githubLogin: 'saessak' })
    const wrapper = await mountPanel()
    await wrapper.find('[data-input="github-login"]').setValue('saessak')
    await wrapper.find('[data-action="save-github-login"]').trigger('click')
    await flushPromises()
    expect(teamsApi.updateMyGithubLogin).toHaveBeenCalledWith(12, 7, 'saessak')
    expect(wrapper.find('[data-role="login-saved"]').exists()).toBe(true)

    teamsApi.updateMyGithubLogin.mockRejectedValueOnce(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값을 확인해 주세요.',
        details: { githubLogin: 'GitHub 아이디는 영문·숫자·하이픈 1~39자예요.' },
      }),
    )
    await wrapper.find('[data-input="github-login"]').setValue('-bad')
    await wrapper.find('[data-action="save-github-login"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('#team-github-login-error').text()).toContain('1~39자')
  })

  it('AC93 손대지 않은 확정 파일은 다시 보내지 않고 고친 파일만 보낸다 (리뷰 P2)', async () => {
    const TODO = 'backend/src/main/java/com/demo/todo/TodoService.java'
    const confirmed = (path, userId, nickname) => ({
      path,
      module: AUTH_MODULE,
      confirmed: true,
      authors: [{ userId, nickname, githubLogin: null, commits: 0 }],
    })
    teamsApi.fetchTeamAuthors.mockResolvedValue(
      authors({ files: [confirmed(AUTH, 5, '민준'), confirmed(TODO, 3, '새싹')] }),
    )
    teamsApi.saveTeamAuthors.mockResolvedValue(authors())
    const wrapper = await mountPanel()
    await wrapper.find('[data-action="edit-authors"]').trigger('click')
    const pick = wrapper.find(`[data-pick="${AUTH}|3"]`)
    pick.element.checked = true
    await pick.trigger('change')
    await wrapper.find('[data-action="save-authors"]').trigger('click')
    await flushPromises()

    expect(teamsApi.saveTeamAuthors).toHaveBeenCalledWith(12, 7, [{ path: AUTH, userIds: [5, 3] }])
  })

  it('AC95 격차가 없는 모듈도 만든 사람·설명할 수 있는 사람 수를 보인다 (PR #607 Codex)', async () => {
    teamsApi.fetchTeamAuthors.mockResolvedValue(
      authors({
        modules: [
          {
            module: 'src/main/java/com/demo/auth',
            authorCount: 2,
            explainerCount: 3,
            onlyAuthorsKnow: false,
            busFactorOne: false,
            gap: false,
            suggestedFlowUnit: null,
            askUserIds: [],
          },
          {
            module: 'src/main/java/com/demo/user',
            authorCount: 1,
            explainerCount: null,
            onlyAuthorsKnow: null,
            busFactorOne: null,
            gap: false,
            suggestedFlowUnit: null,
            askUserIds: [],
          },
        ],
      }),
    )
    const wrapper = await mountPanel()

    expect(wrapper.find('[data-section="gap-cards"]').exists()).toBe(false)
    const rows = wrapper.findAll('[data-module-count]')
    expect(rows).toHaveLength(2)
    expect(rows[0].text()).toContain('만든 사람 2명 · 설명할 수 있는 사람 3명')
    expect(rows[1].text()).toContain('(인원이 적어 숨김)')
  })

  it('AC93 초안에서 사람을 모두 해제하고 저장하면 빈 목록으로 보내 지운다 (PR #607 Codex)', async () => {
    teamsApi.fetchTeamAuthors.mockResolvedValue(
      authors({
        files: [
          {
            path: AUTH,
            module: AUTH_MODULE,
            confirmed: false,
            authors: [{ userId: 5, nickname: '민준', githubLogin: 'mj', commits: 4 }],
          },
        ],
      }),
    )
    teamsApi.saveTeamAuthors.mockResolvedValue(authors())
    const wrapper = await mountPanel()
    await wrapper.find('[data-action="edit-authors"]').trigger('click')
    const pick = wrapper.find(`[data-pick="${AUTH}|5"]`)
    pick.element.checked = false
    await pick.trigger('change')
    await wrapper.find('[data-action="save-authors"]').trigger('click')
    await flushPromises()

    expect(teamsApi.saveTeamAuthors).toHaveBeenCalledWith(12, 7, [{ path: AUTH, userIds: [] }])
  })

  it('AC93 보낼 파일이 30개를 넘으면 30개씩 나눠 저장한다 (PR #607 Codex)', async () => {
    const files = Array.from({ length: 31 }, (_, i) => ({
      path: `src/f${i}.java`,
      module: 'src',
      confirmed: false,
      authors: [{ userId: 5, nickname: '민준', githubLogin: 'mj', commits: 1 }],
    }))
    teamsApi.fetchTeamAuthors.mockResolvedValue(authors({ files }))
    teamsApi.saveTeamAuthors.mockResolvedValue(authors())
    const wrapper = await mountPanel()
    await wrapper.find('[data-action="edit-authors"]').trigger('click')
    await wrapper.find('[data-action="save-authors"]').trigger('click')
    await flushPromises()

    expect(teamsApi.saveTeamAuthors).toHaveBeenCalledTimes(2)
    expect(teamsApi.saveTeamAuthors.mock.calls[0][2]).toHaveLength(30)
    expect(teamsApi.saveTeamAuthors.mock.calls[1][2]).toEqual([
      { path: 'src/f30.java', userIds: [5] },
    ])
    expect(wrapper.find('[data-action="save-authors"]').exists()).toBe(false)
  })

  it('AC93 아무것도 고치지 않고 저장하면 요청 없이 편집을 닫는다', async () => {
    teamsApi.fetchTeamAuthors.mockResolvedValue(
      authors({
        files: [
          {
            path: AUTH,
            module: AUTH_MODULE,
            confirmed: true,
            authors: [{ userId: 5, nickname: '민준', githubLogin: null, commits: 0 }],
          },
        ],
      }),
    )
    const wrapper = await mountPanel()
    await wrapper.find('[data-action="edit-authors"]').trigger('click')
    await wrapper.find('[data-action="save-authors"]').trigger('click')
    await flushPromises()

    expect(teamsApi.saveTeamAuthors).not.toHaveBeenCalled()
    expect(wrapper.find('[data-action="save-authors"]').exists()).toBe(false)
  })

  it('AC95 화면이 갱신 신호를 올리면 보던 내용을 둔 채 다시 불러온다 (리뷰 P2)', async () => {
    const wrapper = await mountPanel()
    teamsApi.fetchTeamAuthors.mockResolvedValue(authors({ syncedAt: '2026-12-22T09:00:00+09:00' }))
    await wrapper.setProps({ refreshKey: 1 })
    expect(wrapper.find(`[data-file="${AUTH}"]`).exists()).toBe(true)
    await flushPromises()

    expect(teamsApi.fetchTeamAuthors).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-role="synced-at"]').exists()).toBe(true)
  })

  it('AC98 입력 중인 GitHub 아이디는 다시 불러와도 덮어쓰지 않는다 (리뷰 P3)', async () => {
    const wrapper = await mountPanel()
    await wrapper.find('[data-input="github-login"]').setValue('typing')
    await wrapper.setProps({ refreshKey: 1 })
    await flushPromises()

    expect(wrapper.find('[data-input="github-login"]').element.value).toBe('typing')
  })

  it('AC94 불러오기가 도중에 실패해도 저장된 만큼은 다시 불러와 보인다', async () => {
    const wrapper = await mountPanel()
    teamsApi.syncTeamAuthors.mockRejectedValueOnce(
      apiError(503, { code: 'TEAM_027', message: 'GitHub에서 만든 사람을 불러오지 못했어요.' }),
    )
    teamsApi.fetchTeamAuthors.mockResolvedValue(authors({ syncedAt: '2026-12-22T09:00:00+09:00' }))
    await wrapper.find('[data-action="sync-authors"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="sync"]').text()).toContain('불러오지 못했어요')
    expect(teamsApi.fetchTeamAuthors).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-role="synced-at"]').exists()).toBe(true)
  })

  it('AC97 내 분석이 있으면 지도 방에 겹쳐 보는 링크를 보이고, 없으면 보이지 않는다', async () => {
    const withMine = await mountPanel({ myAnalysisId: 42 })
    expect(withMine.find('[data-action="open-map-overlay"]').attributes('href')).toBe(
      '/analyses/42/map?tab=structure&team=12&teamProject=7',
    )

    const without = await mountPanel()
    expect(without.find('[data-action="open-map-overlay"]').exists()).toBe(false)
  })

  it('AC98 참여하지 않았으면 아이디 입력 대신 안내', async () => {
    teamsApi.fetchTeamAuthors.mockResolvedValue(
      authors({ me: { participating: false, githubLogin: null } }),
    )
    const wrapper = await mountPanel()
    expect(wrapper.find('[data-input="github-login"]').exists()).toBe(false)
    expect(wrapper.find('[data-role="login-needs-participation"]').exists()).toBe(true)
  })
})
