import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import TeamProjectList from '@/components/team/TeamProjectList.vue'
import * as teamsApi from '@/api/teams'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/teams', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchTeamProjects: vi.fn(),
  createTeamProject: vi.fn(),
  deleteTeamProject: vi.fn(),
}))

const project = (id, partial) => ({
  id,
  name: `repo-${id}`,
  sourceUrl: `https://github.com/demo/repo-${id}`,
  createdBy: { userId: 3, nickname: '백엔드담당' },
  createdAt: '2026-12-03T10:00:00+09:00',
  memberCount: 4,
  analyzedMemberCount: 2,
  ...partial,
})

async function mountList(props = {}) {
  const wrapper = mount(TeamProjectList, {
    props: { teamId: 12, isOwner: true, ...props },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return wrapper
}

const find = (wrapper, selector) => wrapper.find(selector)

describe('TeamProjectList SC-23 (T-1a AC12)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('AC12 항목마다 이름·주소·분석한 인원과 SC-29로 가는 열기가 있다', async () => {
    teamsApi.fetchTeamProjects.mockResolvedValue([project(7)])
    const wrapper = await mountList({ isOwner: false })

    expect(teamsApi.fetchTeamProjects).toHaveBeenCalledWith(12, expect.anything())
    expect(find(wrapper, '[data-role="project-count"]').text()).toBe('팀 프로젝트 1/3')
    const item = find(wrapper, '[data-project="7"]')
    expect(item.text()).toContain('repo-7')
    expect(item.text()).toContain('https://github.com/demo/repo-7')
    expect(item.find('[data-role="analyzed"]').text()).toBe('2/4명 분석')
    const open = item.findComponent(RouterLinkStub)
    expect(open.props('to')).toEqual({
      name: 'team-project',
      params: { id: 12, projectId: 7 },
    })
    // 팀원에게는 등록·삭제가 없다
    expect(find(wrapper, '[data-form="create-project"]').exists()).toBe(false)
    expect(find(wrapper, '[data-action="delete-project"]').exists()).toBe(false)
  })

  it('AC12 0개면 팀장과 팀원에게 다른 안내를 보여 준다', async () => {
    teamsApi.fetchTeamProjects.mockResolvedValue([])
    const owner = await mountList()
    expect(find(owner, '[data-role="empty"]').text()).toBe(
      '팀이 함께 만드는 저장소를 등록해 보세요.',
    )
    expect(find(owner, '[data-form="create-project"]').exists()).toBe(true)

    const member = await mountList({ isOwner: false })
    expect(find(member, '[data-role="empty"]').text()).toBe(
      '팀장이 저장소를 등록하면 여기에 보입니다.',
    )
  })

  it('AC12 팀장이 주소를 등록하면 목록을 다시 불러오고 입력을 비운다', async () => {
    teamsApi.fetchTeamProjects.mockResolvedValueOnce([]).mockResolvedValueOnce([project(7)])
    teamsApi.createTeamProject.mockResolvedValue({ id: 7 })
    const wrapper = await mountList()

    await find(wrapper, '#team-project-url').setValue('  https://github.com/demo/repo-7  ')
    await find(wrapper, '[data-form="create-project"]').trigger('submit')
    await flushPromises()

    expect(teamsApi.createTeamProject).toHaveBeenCalledWith(12, 'https://github.com/demo/repo-7')
    expect(find(wrapper, '[data-project="7"]').exists()).toBe(true)
    expect(find(wrapper, '#team-project-url').element.value).toBe('')
  })

  it('AC12 주소 오류·중복·상한은 입력 아래에 서버 문구로 보여 주고 입력을 유지한다', async () => {
    teamsApi.fetchTeamProjects.mockResolvedValue([])
    teamsApi.createTeamProject
      .mockRejectedValueOnce(
        apiError(400, {
          code: 'COMMON_400',
          message: '입력값이 올바르지 않습니다.',
          details: { sourceUrl: '저장소 주소만 입력하세요.' },
        }),
      )
      .mockRejectedValueOnce(
        apiError(409, { code: 'TEAM_014', message: '이미 팀에 등록한 저장소입니다.' }),
      )
    const wrapper = await mountList()
    const input = find(wrapper, '#team-project-url')

    await input.setValue('https://github.com/demo/repo/tree/main')
    await find(wrapper, '[data-form="create-project"]').trigger('submit')
    await flushPromises()
    expect(find(wrapper, '[data-error="create-project"]').text()).toBe('저장소 주소만 입력하세요.')
    expect(input.element.value).toBe('https://github.com/demo/repo/tree/main')

    await find(wrapper, '[data-form="create-project"]').trigger('submit')
    await flushPromises()
    expect(find(wrapper, '[data-error="create-project"]').text()).toBe(
      '이미 팀에 등록한 저장소입니다.',
    )
  })

  it('AC12 3개면 등록 버튼이 비활성이다', async () => {
    teamsApi.fetchTeamProjects.mockResolvedValue([project(1), project(2), project(3)])
    const wrapper = await mountList()

    await find(wrapper, '#team-project-url').setValue('https://github.com/demo/x')
    expect(find(wrapper, '[data-action="create-project"]').attributes('disabled')).toBeDefined()
  })

  it('AC12 삭제는 확인을 받아야 요청하고, 성공하면 목록을 다시 불러온다', async () => {
    teamsApi.fetchTeamProjects.mockResolvedValueOnce([project(7)]).mockResolvedValueOnce([])
    teamsApi.deleteTeamProject.mockResolvedValue(undefined)
    const confirm = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValueOnce(true)
    const wrapper = await mountList()

    await find(wrapper, '[data-action="delete-project"]').trigger('click')
    expect(teamsApi.deleteTeamProject).not.toHaveBeenCalled()
    expect(confirm).toHaveBeenCalledWith(
      '이 팀 프로젝트와 팀원의 담당 폴더를 삭제할까요? 각자의 분석과 풀이 기록은 남습니다.',
    )

    await find(wrapper, '[data-action="delete-project"]').trigger('click')
    await flushPromises()
    expect(teamsApi.deleteTeamProject).toHaveBeenCalledWith(12, 7)
    expect(find(wrapper, '[data-role="empty"]').exists()).toBe(true)
  })

  it('AC12 목록 조회가 실패하면 그 영역에만 서버 문구와 다시 시도를 보여 준다', async () => {
    teamsApi.fetchTeamProjects
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValueOnce([project(7)])
    const wrapper = await mountList()

    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류입니다.')
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(find(wrapper, '[data-project="7"]').exists()).toBe(true)
  })
})
