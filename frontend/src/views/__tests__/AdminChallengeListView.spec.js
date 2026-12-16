import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import AdminChallengeListView from '@/views/admin/challenge/AdminChallengeListView.vue'
import * as adminApi from '@/api/adminChallenges'
import { routes } from '@/router'
import { adminNavItems } from '@/utils/navItems'
import { apiError, mountAt } from './viewTestUtils'
import {
  REDUCED,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/adminChallenges')

function challenge(partial) {
  return {
    id: 7,
    title: '12월 퀴즈 챌린지',
    imageUrl: '/uploads/challenges/3f2b9c1e-8a4d-4f7e-9b1a-2c5d6e7f8a90.png',
    startDate: '2026-12-01',
    endDate: '2026-12-31',
    goalType: 'QUIZ_COUNT',
    goalValue: 10,
    status: 'UPCOMING',
    participantCount: 0,
    ...partial,
  }
}

function page(items, { page = 1, total = items.length } = {}) {
  return { items, page, size: 20, total }
}

const mountedWrappers = []
async function mountList(path = '/admin/challenges') {
  const mounted = await mountAt(AdminChallengeListView, path)
  mountedWrappers.push(mounted.wrapper)
  await flushPromises()
  return mounted
}

// 삭제 확인은 ConfirmDialog(Reka 포털)라 body에서 찾는다 (WP-12a AC24)
const dialog = () => document.querySelector('[role="dialog"]')
const dialogButton = (label) =>
  [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)
async function askDelete(wrapper) {
  await wrapper.find('[data-action="delete"]').trigger('click')
  await flushPromises()
}
async function clickInDialog(label) {
  dialogButton(label).click()
  await flushPromises()
}

const lastCall = () => adminApi.fetchAdminChallenges.mock.calls.at(-1)[0]
const tabs = (wrapper) => wrapper.findAll('[data-status-tab]')

describe('AdminChallengeListView (F-24 AC11·AC12)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    adminApi.fetchAdminChallenges.mockResolvedValue(page([challenge()]))
  })

  afterEach(() => {
    vi.restoreAllMocks()
    mountedWrappers.splice(0).forEach((w) => w.unmount())
  })

  it('AC11 관리자 사이드 메뉴에 개념 카드 다음으로 "챌린지"가 있다', () => {
    const admin = routes.find((r) => r.path === '/admin')
    const labels = adminNavItems(admin).map((item) => item.label)

    // 뒤에 다른 관리 화면(WP-6 설명 신고·수준 지표 등)이 붙어도 개념 카드 바로 다음이 챌린지다
    expect(labels.slice(labels.indexOf('개념 카드'), labels.indexOf('개념 카드') + 2)).toEqual([
      '개념 카드',
      '챌린지',
    ])
    expect(labels).toContain('설명 신고·수준 지표')
    expect(adminNavItems(admin).find((item) => item.label === '챌린지').to).toEqual({
      name: 'admin-challenges',
    })
  })

  it('AC11 쿼리가 없으면 전체 탭으로 조회하고 상태 탭 4개를 보여 준다', async () => {
    const { wrapper } = await mountList()

    expect(lastCall()).toEqual({ status: '', page: 1, size: 20 })
    expect(tabs(wrapper).map((t) => t.text())).toEqual(['전체', '예정', '진행 중', '종료'])
    expect(tabs(wrapper)[0].attributes('aria-selected')).toBe('true')
  })

  it('AC11 탭을 누르면 쿼리에 상태를 넣고 1페이지부터 다시 조회한다', async () => {
    const { wrapper, router } = await mountList('/admin/challenges?page=2')

    await tabs(wrapper)[2].trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({ status: 'ONGOING' })
    expect(lastCall()).toEqual({ status: 'ONGOING', page: 1, size: 20 })
    expect(tabs(wrapper)[2].attributes('aria-selected')).toBe('true')
  })

  it('AC11 표에 썸네일·제목·기간·목표·상태·참여자 수와 수정·삭제 버튼을 보여 준다', async () => {
    adminApi.fetchAdminChallenges.mockResolvedValue(
      page([
        challenge(),
        challenge({
          id: 3,
          title: '복습 챌린지',
          imageUrl: null,
          startDate: '2026-11-20',
          endDate: '2027-01-10',
          goalType: 'REVIEW_COUNT',
          goalValue: 1000,
          status: 'ONGOING',
          participantCount: 2,
        }),
      ]),
    )

    const { wrapper } = await mountList()

    const headers = wrapper.findAll('thead th').map((th) => th.text())
    expect(headers).toEqual(['이미지', '제목', '기간', '목표', '상태', '참여자', '작업'])
    const rows = wrapper.findAll('tbody tr')
    expect(rows).toHaveLength(2)
    const first = rows[0].findAll('td').map((td) => td.text())
    expect(first.slice(1, 6)).toEqual([
      '12월 퀴즈 챌린지',
      '2026.12.01 ~ 12.31',
      '퀴즈 10회',
      '예정',
      '0',
    ])
    expect(rows[0].find('img').attributes('src')).toBe(challenge().imageUrl)
    expect(rows[0].find('[data-action="edit"]').attributes('href')).toBe('/admin/challenges/7/edit')
    expect(rows[0].find('[data-action="delete"]').exists()).toBe(true)

    const second = rows[1].findAll('td').map((td) => td.text())
    expect(second.slice(2, 6)).toEqual([
      '2026.11.20 ~ 2027.01.10',
      '개념 복습 1,000회',
      '진행 중',
      '2',
    ])
    // 이미지가 없으면 목표 유형별 기본 그림
    expect(rows[1].find('img').exists()).toBe(false)
    expect(rows[1].find('[data-thumb="REVIEW_COUNT"]').exists()).toBe(true)
  })

  it('AC11 목록이 비면 안내와 등록 버튼을 보여 준다', async () => {
    adminApi.fetchAdminChallenges.mockResolvedValue(page([]))

    const { wrapper } = await mountList()

    expect(wrapper.text()).toContain('등록된 챌린지가 없어요')
    expect(wrapper.find('.empty [data-action="new"]').attributes('href')).toBe(
      '/admin/challenges/new',
    )
    expect(wrapper.find('table').exists()).toBe(false)
  })

  it('AC11 20개를 넘으면 PageNav로 다음 페이지를 쿼리에 넣어 조회한다', async () => {
    adminApi.fetchAdminChallenges.mockResolvedValue(page([challenge()], { total: 45 }))
    const { wrapper, router } = await mountList()

    await wrapper.find('[data-action="next"]').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query).toEqual({ page: '2' })
    expect(lastCall()).toEqual({ status: '', page: 2, size: 20 })
  })

  it('AC11 불러오는 중과 에러를 보여 주고 다시 시도할 수 있다', async () => {
    let reject
    adminApi.fetchAdminChallenges.mockReturnValue(new Promise((_, r) => (reject = r)))
    const { wrapper } = await mountAt(AdminChallengeListView, '/admin/challenges')

    expect(wrapper.text()).toContain('불러오는 중')

    reject(apiError(500, { code: 'COMMON_500', message: '서버에서 오류가 발생했습니다.' }))
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toContain('서버에서 오류가 발생했습니다.')

    adminApi.fetchAdminChallenges.mockResolvedValue(page([challenge()]))
    await wrapper.find('[data-action="retry"]').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('tbody tr')).toHaveLength(1)
  })

  it('V-4 AC5 화면을 떠났다가 같은 목록으로 돌아오면 떠난 화면의 늦은 응답으로 주소를 바꾸지 않는다', async () => {
    let resolve
    adminApi.fetchAdminChallenges.mockReturnValue(new Promise((r) => (resolve = r)))
    const { wrapper, router } = await mountList('/admin/challenges?page=99')

    await router.push('/admin/concepts')
    wrapper.unmount()
    await router.push('/admin/challenges?page=9')
    resolve(page([], { page: 99, total: 41 }))
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/admin/challenges?page=9')
  })

  it('AC12 삭제를 누르면 화면 안 대화상자에 참여자 수를 알리고, 확인하면 지운 뒤 목록을 다시 부른다', async () => {
    const confirmSpy = vi.spyOn(window, 'confirm')
    adminApi.fetchAdminChallenges.mockResolvedValue(
      page([challenge({ id: 3, participantCount: 2, status: 'ONGOING' })]),
    )
    adminApi.deleteAdminChallenge.mockResolvedValue()
    const { wrapper } = await mountList()
    const callsBefore = adminApi.fetchAdminChallenges.mock.calls.length

    await askDelete(wrapper)

    expect(dialog()).not.toBeNull()
    expect(dialog().textContent).toContain('챌린지를 삭제할까요?')
    expect(dialog().textContent).toContain('참여자 2명의 참여 기록도 함께 지워져요')
    expect(confirmSpy).not.toHaveBeenCalled()
    expect(adminApi.deleteAdminChallenge).not.toHaveBeenCalled()

    await clickInDialog('삭제')

    expect(adminApi.deleteAdminChallenge).toHaveBeenCalledWith(3)
    expect(adminApi.fetchAdminChallenges.mock.calls.length).toBe(callsBefore + 1)
    expect(dialog()).toBeNull()
    expect(wrapper.find('[role="status"]').text()).toContain('삭제했어요')
  })

  it('AC12 참여자가 0명이면 참여 기록 대신 챌린지만 지워진다고 알린다', async () => {
    adminApi.fetchAdminChallenges.mockResolvedValue(
      page([challenge({ id: 4, participantCount: 0, status: 'UPCOMING' })]),
    )
    const { wrapper } = await mountList()

    await askDelete(wrapper)

    expect(dialog().textContent).toContain('참여자가 없어 이 챌린지만 지워져요')
    expect(dialog().textContent).not.toContain('참여 기록도 함께 지워져요')
  })

  it('AC12 대화상자의 경고 문구를 aria-describedby로 연결해 스크린리더가 읽게 한다', async () => {
    for (const participantCount of [2, 0]) {
      adminApi.fetchAdminChallenges.mockResolvedValue(
        page([challenge({ id: 5, participantCount, status: 'UPCOMING' })]),
      )
      const { wrapper } = await mountList()

      await askDelete(wrapper)

      const describedBy = dialog().getAttribute('aria-describedby')
      expect(describedBy).toBeTruthy()
      const description = document.getElementById(describedBy)
      expect(dialog().contains(description)).toBe(true)
      expect(description.textContent).toContain('되돌릴 수 없어요')
      mountedWrappers.splice(mountedWrappers.indexOf(wrapper), 1)
      wrapper.unmount()
    }
  })

  it('AC12 대화상자에서 취소하면 지우지 않는다', async () => {
    const { wrapper } = await mountList()

    await askDelete(wrapper)
    await clickInDialog('취소')

    expect(dialog()).toBeNull()
    expect(adminApi.deleteAdminChallenge).not.toHaveBeenCalled()
  })

  it('AC12 삭제에 실패하면 목록 위에 메시지를 띄운다', async () => {
    adminApi.deleteAdminChallenge.mockRejectedValue(
      apiError(404, { code: 'CHALLENGE_404', message: '챌린지를 찾을 수 없어요.' }),
    )
    const { wrapper } = await mountList()

    await askDelete(wrapper)
    await clickInDialog('삭제')

    expect(wrapper.find('[data-testid="action-error"]').text()).toContain(
      '챌린지를 찾을 수 없어요.',
    )
    expect(dialog()).toBeNull()
    expect(wrapper.findAll('tbody tr')).toHaveLength(1)
  })

  it('WP-12a AC24 삭제 확인창은 ConfirmDialog라 처음 포커스가 "취소"이고 Esc로 닫혀 지우지 않는다', async () => {
    const { wrapper } = await mountList()
    await askDelete(wrapper)
    expect(document.activeElement).toBe(dialogButton('취소'))
    document.activeElement.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }),
    )
    await flushPromises()
    expect(dialog()).toBeNull()
    expect(adminApi.deleteAdminChallenge).not.toHaveBeenCalled()
  })
})

// NU-1h 시안 Q-Settings-Admin "챌린지": 연출은 하나 — 삭제 확인 때 그 제목에 빨간 펜 줄(RedPen strike).
// 확인창은 Esc로 닫히고 닫으면 누른 "삭제" 버튼으로 포커스가 돌아간다. 문구는 deleteMessage 그대로
describe('AdminChallengeListView 삭제 확인 (NU-1h AC-H3)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    adminApi.fetchAdminChallenges.mockResolvedValue(
      page([challenge(), challenge({ id: 8, title: '복습 챌린지', participantCount: 3 })]),
    )
  })

  afterEach(() => {
    mountedWrappers.splice(0).forEach((w) => w.unmount())
    document.body.innerHTML = ''
    restoreBrowserMocks()
  })

  async function mountAttached() {
    const mounted = await mountAt(AdminChallengeListView, '/admin/challenges', {
      attachTo: document.body,
    })
    mountedWrappers.push(mounted.wrapper)
    await flushPromises()
    return mounted
  }

  const pen = (row) => row.find('[data-role="delete-pen"]')
  // 줄 긋기(strike)는 선을 다 그려 두고 겉 상자를 왼→오로 잘라 펼친다 (RedPen vn-wipe, NU-1f). 안 그었으면 clip-path로 숨김
  const wipe = (row) => row.find('[data-role="delete-pen"] [data-role="pen-wipe"]')
  const wipeStyle = (row) => wipe(row).attributes('style') ?? ''

  it('NU1h AC-H3 삭제를 누르면 그 챌린지 제목에만 빨간 펜 줄을 한 번 긋고, 취소하면 줄이 사라진다', async () => {
    mockMatchMedia({})
    const { wrapper } = await mountAttached()
    const rows = () => wrapper.findAll('tbody tr')

    expect(pen(rows()[1]).attributes('data-variant')).toBe('strike')
    expect(wipeStyle(rows()[1])).toContain('clip-path')

    await rows()[1].find('[data-action="delete"]').trigger('click')
    await flushPromises()

    expect(wipeStyle(rows()[1])).toContain('vn-wipe')
    expect(wipeStyle(rows()[0])).not.toContain('vn-wipe')
    expect(wipeStyle(rows()[0])).toContain('clip-path')
    expect(dialog().textContent).toContain(
      '참여자 3명의 참여 기록도 함께 지워져요. 되돌릴 수 없어요.',
    )
    // 제목 글자는 그대로 읽힌다
    expect(rows()[1].findAll('td')[1].text()).toBe('복습 챌린지')

    await clickInDialog('취소')
    expect(wipeStyle(rows()[1])).not.toContain('vn-wipe')
    expect(wipeStyle(rows()[1])).toContain('clip-path')
  })

  it('NU1h AC-H3 동작 줄이기면 제목 줄이 다 그은 끝 상태로 바로 보인다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountAttached()
    const row = () => wrapper.findAll('tbody tr')[0]

    await row().find('[data-action="delete"]').trigger('click')
    await flushPromises()

    expect(wipe(row()).exists()).toBe(true)
    const style = wipeStyle(row())
    expect(style).not.toContain('vn-wipe')
    expect(style).not.toContain('clip-path')
  })

  it('NU1h AC-H3 확인창은 Esc로 닫히고 누른 "삭제" 버튼으로 포커스가 돌아간다', async () => {
    const { wrapper } = await mountAttached()
    const button = wrapper.findAll('tbody tr')[1].find('[data-action="delete"]')

    button.element.focus()
    await button.trigger('click')
    await flushPromises()
    expect(document.activeElement).toBe(dialogButton('취소'))

    document.activeElement.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }),
    )
    await flushPromises()

    expect(dialog()).toBeNull()
    expect(adminApi.deleteAdminChallenge).not.toHaveBeenCalled()
    expect(document.activeElement).toBe(button.element)
  })
})
