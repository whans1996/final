import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import InterviewHomeView from '@/views/interview/InterviewHomeView.vue'
import * as projectsApi from '@/api/projects'
import { useAuthStore } from '@/stores/auth'
import { routes } from '@/router'
import { navGroups } from '@/utils/navItems'
import { apiError, mountAt } from '@/views/__tests__/viewTestUtils'
import { projectSummary } from '@/views/project/__tests__/fixtures'

vi.mock('@/api/projects')

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
}

async function mountHome() {
  const mounted = await mountAt(InterviewHomeView, '/interview', { beforeNavigate: login })
  await flushPromises()
  return mounted
}

describe('InterviewHomeView (I-1b AC16)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC16 옆 메뉴 "내 코드" 그룹(WP-12b AC8)에 "면접 준비"가 있고 /interview로 간다', () => {
    const route = routes.find((r) => r.name === 'interview-home')
    expect(route.path).toBe('/interview')
    expect(route.meta.requiresAuth).toBe(true)
    const code = navGroups(routes, { isLoggedIn: true, isAdmin: false }).find(
      (g) => g.key === 'code',
    )
    expect(code.items.map((i) => i.label)).toContain('면접 준비')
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

  it('NU1g AC-T1 카드마다 장식 코드 층 4장이 있고, 포인터·포커스 때 벌어지는 클래스와 맨 위 판 강조가 있다', async () => {
    projectsApi.fetchProjects.mockResolvedValue({
      items: [projectSummary()],
      page: 1,
      size: 20,
      total: 1,
    })
    const { wrapper } = await mountHome()

    const card = wrapper.get('[data-project-id="12"]')
    expect(card.classes()).toContain('group')
    const stack = card.get('[data-role="code-stack"]')
    expect(stack.attributes('aria-hidden')).toBe('true')
    expect(stack.classes()).toEqual(
      expect.arrayContaining(['group-hover:[--lift:30px]', 'group-focus-visible:[--lift:30px]']),
    )
    const plates = stack.findAll('[data-role="code-plate"]')
    expect(plates).toHaveLength(4)
    expect(plates[3].classes()).toContain('group-focus-visible:bg-evidence')
    expect(plates[0].classes()).toContain('motion-reduce:transition-none')
  })
})
