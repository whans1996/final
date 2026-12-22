// FR-1h AC97 (#596) 지도 방 팀 작성 × 이해 겹치기 부품
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import TeamMapOverlay from '@/components/team/TeamMapOverlay.vue'
import * as teamsApi from '@/api/teams'
import { apiError, deferred } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/teams', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchTeamAuthors: vi.fn(),
}))

const AUTH = 'backend/src/main/java/com/demo/auth'
const TODO = 'backend/src/main/java/com/demo/todo'

function authors(modules) {
  return {
    canSync: true,
    syncedAt: null,
    me: { participating: true, githubLogin: null },
    files: [],
    modules,
  }
}

function module(partial) {
  return {
    module: AUTH,
    authorCount: 1,
    explainerCount: 1,
    onlyAuthorsKnow: true,
    busFactorOne: true,
    gap: true,
    suggestedFlowUnit: null,
    askUserIds: [],
    ...partial,
  }
}

async function mountOverlay(path = '/analyses/42/map?tab=structure&flow=3&team=12&teamProject=7') {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:p(.*)*', component: { template: '<div />' } }],
  })
  await router.push(path)
  const wrapper = mount(TeamMapOverlay, {
    props: { teamId: 12, projectId: 7 },
    global: { plugins: [router] },
  })
  return wrapper
}

describe('TeamMapOverlay FR-1h AC97', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC97 모듈마다 만든 사람 수·설명할 수 있는 사람 수와 격차 표시를 글자로 보인다', async () => {
    const pending = deferred()
    teamsApi.fetchTeamAuthors.mockReturnValue(pending.promise)
    const wrapper = await mountOverlay()
    expect(wrapper.find('[data-state="loading"]').text()).toBe('불러오는 중')
    pending.resolve(
      authors([
        module(),
        module({
          module: TODO,
          authorCount: 2,
          explainerCount: 3,
          onlyAuthorsKnow: false,
          busFactorOne: false,
          gap: false,
        }),
      ]),
    )
    await flushPromises()

    expect(teamsApi.fetchTeamAuthors).toHaveBeenCalledWith(12, 7, expect.anything())
    const auth = wrapper.find(`[data-module="${AUTH}"]`)
    expect(auth.find('[data-role="counts"]').text()).toContain('만든 사람 1명')
    expect(auth.find('[data-role="counts"]').text()).toContain('설명할 수 있는 사람 1명')
    expect(auth.find('[data-role="only-authors"]').exists()).toBe(true)
    expect(auth.find('[data-role="bus-factor"]').exists()).toBe(true)
    const todo = wrapper.find(`[data-module="${TODO}"]`)
    expect(todo.find('[data-role="counts"]').text()).toContain('설명할 수 있는 사람 3명')
    expect(todo.find('[data-role="only-authors"]').exists()).toBe(false)
    expect(todo.find('[data-role="bus-factor"]').exists()).toBe(false)
  })

  it('AC97 숨긴 값(null)은 숫자·표시 대신 이유를 적고, 아무도 설명 못 하면 그렇게 적는다', async () => {
    teamsApi.fetchTeamAuthors.mockResolvedValue(
      authors([
        module({ explainerCount: null, onlyAuthorsKnow: null, busFactorOne: null, gap: false }),
        module({ module: TODO, explainerCount: 0, onlyAuthorsKnow: false, busFactorOne: false }),
      ]),
    )
    const wrapper = await mountOverlay()
    await flushPromises()

    const hidden = wrapper.find(`[data-module="${AUTH}"]`)
    expect(hidden.find('[data-role="counts"]').text()).toContain('인원이 적어 숨김')
    expect(hidden.find('[data-role="only-authors"]').exists()).toBe(false)
    expect(wrapper.find(`[data-module="${TODO}"] [data-role="nobody"]`).exists()).toBe(true)
  })

  it('AC97 모듈이 없으면 안내를, 실패하면 서버 메시지와 다시 시도를 보인다', async () => {
    teamsApi.fetchTeamAuthors.mockResolvedValueOnce(authors([]))
    const empty = await mountOverlay()
    await flushPromises()
    expect(empty.find('[data-state="empty"]').text()).toContain('만든 사람을 불러오면')

    teamsApi.fetchTeamAuthors.mockRejectedValueOnce(
      apiError(404, { code: 'TEAM_404', message: '팀을 찾을 수 없어요.' }),
    )
    const failed = await mountOverlay()
    await flushPromises()
    expect(failed.find('[data-state="error"]').text()).toContain('팀을 찾을 수 없어요.')

    teamsApi.fetchTeamAuthors.mockResolvedValueOnce(authors([module()]))
    await failed.find('[data-action="retry-team-overlay"]').trigger('click')
    await flushPromises()
    expect(failed.find(`[data-module="${AUTH}"]`).exists()).toBe(true)
  })

  it('AC97 팀 프로젝트로 가는 링크가 있고, 겹치기를 끄면 지도 방의 다른 쿼리는 남긴다', async () => {
    teamsApi.fetchTeamAuthors.mockResolvedValue(authors([module()]))
    const wrapper = await mountOverlay()
    await flushPromises()

    expect(wrapper.find('[data-action="open-team-project"]').attributes('href')).toBe(
      '/teams/12/projects/7',
    )
    expect(wrapper.find('[data-action="close-team-overlay"]').attributes('href')).toBe(
      '/analyses/42/map?tab=structure&flow=3',
    )
  })

  it('AC97 다른 팀 프로젝트로 바뀌면 늦게 온 이전 응답을 버린다', async () => {
    const first = deferred()
    teamsApi.fetchTeamAuthors
      .mockReturnValueOnce(first.promise)
      .mockResolvedValueOnce(authors([module({ module: TODO })]))
    const wrapper = await mountOverlay()
    await wrapper.setProps({ projectId: 8 })
    await flushPromises()
    first.resolve(authors([module()]))
    await flushPromises()

    expect(teamsApi.fetchTeamAuthors).toHaveBeenLastCalledWith(12, 8, expect.anything())
    expect(wrapper.find(`[data-module="${TODO}"]`).exists()).toBe(true)
    expect(wrapper.find(`[data-module="${AUTH}"]`).exists()).toBe(false)
  })
})
