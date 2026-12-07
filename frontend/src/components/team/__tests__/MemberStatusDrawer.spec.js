import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { enableAutoUnmount, flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import MemberStatusDrawer from '@/components/team/MemberStatusDrawer.vue'
import * as teamsApi from '@/api/teams'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/teams', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchMemberStatus: vi.fn(),
}))

enableAutoUnmount(afterEach)

const MEMBER = { userId: 5, nickname: '준섭' }
const STATUS = {
  weeks: [
    { from: '2026-11-16', to: '2026-11-22', correct: 1, total: 2 },
    { from: '2026-11-23', to: '2026-11-29', correct: 0, total: 0 },
    { from: '2026-11-30', to: '2026-12-06', correct: 2, total: 5 },
    { from: '2026-12-07', to: '2026-12-13', correct: 3, total: 3 },
  ],
  weakConcepts: [
    { conceptId: 101, name: '트랜잭션 격리 수준', wrong: 3 },
    { conceptId: 7, name: 'N+1', wrong: 1 },
  ],
}

function mountDrawer(member = MEMBER) {
  return mount(MemberStatusDrawer, {
    props: { teamId: 12, member },
    attachTo: document.body,
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
}

const drawer = () => document.body.querySelector('[data-role="member-drawer"]')

describe('MemberStatusDrawer 팀원 상세 서랍 (WP-10 AC28)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC28 멤버를 받으면 열려 주별 정답률 막대 4개와 약한 개념 링크를 보인다', async () => {
    teamsApi.fetchMemberStatus.mockResolvedValue(STATUS)
    const wrapper = mountDrawer()
    await flushPromises()

    expect(teamsApi.fetchMemberStatus).toHaveBeenCalledWith(12, 5, expect.anything())
    expect(drawer().querySelector('h2').textContent).toContain('준섭')
    const weeks = [...drawer().querySelectorAll('[data-week]')]
    expect(weeks.map((w) => w.getAttribute('data-week'))).toEqual([
      '2026-11-16',
      '2026-11-23',
      '2026-11-30',
      '2026-12-07',
    ])
    expect(weeks[0].textContent).toContain('1/2')
    expect(weeks[0].textContent).toContain('50%')
    expect(weeks[1].textContent).toContain('풀이 없음')
    expect(weeks[3].querySelector('[data-role="bar"]').style.width).toBe('100%')
    const links = wrapper.findAllComponents(RouterLinkStub)
    expect(links.map((l) => l.props('to'))).toEqual(['/concepts/101', '/concepts/7'])
    expect(drawer().textContent).toContain('트랜잭션 격리 수준')
    expect(drawer().textContent).toContain('오답 3')
  })

  it('AC28 약한 개념이 없으면 안내, 닫기를 누르면 close를 보낸다', async () => {
    teamsApi.fetchMemberStatus.mockResolvedValue({ ...STATUS, weakConcepts: [] })
    const wrapper = mountDrawer()
    await flushPromises()

    expect(drawer().textContent).toContain('최근 4주에 틀린 개념이 없어요')
    drawer().querySelector('[data-action="close-drawer"]').click()
    await flushPromises()
    expect(wrapper.emitted('close')).toBeTruthy()
  })

  it('AC28 불러오기에 실패하면 서버 메시지와 다시 시도', async () => {
    teamsApi.fetchMemberStatus.mockRejectedValueOnce(
      apiError(403, { code: 'TEAM_023', message: '이 팀원은 자세한 현황을 공개하지 않았어요.' }),
    )
    teamsApi.fetchMemberStatus.mockResolvedValueOnce(STATUS)
    mountDrawer()
    await flushPromises()

    const alert = drawer().querySelector('[role="alert"]')
    expect(alert.textContent).toContain('이 팀원은 자세한 현황을 공개하지 않았어요.')
    alert.querySelector('button').click()
    await flushPromises()
    expect(drawer().querySelectorAll('[data-week]')).toHaveLength(4)
  })

  it('AC28 member가 null이면 닫혀 있고 부르지 않는다', async () => {
    mountDrawer(null)
    await flushPromises()

    expect(drawer()).toBeNull()
    expect(teamsApi.fetchMemberStatus).not.toHaveBeenCalled()
  })
})
