import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import NotificationsView from '@/views/NotificationsView.vue'
import * as api from '@/api/notifications'
import { screenKey } from '@/composables/useOpenLink'
import { useAuthStore } from '@/stores/auth'
import { useNotificationsStore } from '@/stores/notifications'
import { authGuard, routes } from '@/router'
import { mountAt } from './viewTestUtils'
import {
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/notifications', () => ({
  NOTIFICATION_PAGE_SIZE: 20,
  fetchNotifications: vi.fn(),
  fetchUnreadCount: vi.fn(),
  markNotificationRead: vi.fn(),
  markAllNotificationsRead: vi.fn(),
}))

function notification(id, overrides = {}) {
  return {
    id,
    type: 'COMMENT',
    message: `알림 ${id}`,
    link: `/community/${id}`,
    actor: { id: 7, nickname: 'java러버' },
    read: false,
    createdAt: '2026-11-29T14:00:00+09:00',
    ...overrides,
  }
}

const page = (items, total = items.length) => ({ items, page: 1, size: 20, total })

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '나', level: 'JUNIOR', role: 'USER' },
  })
}

let mounted
async function mountView(path = '/notifications') {
  mounted = await mountAt(NotificationsView, path, { beforeNavigate: login })
  await flushPromises()
  return mounted
}

const rows = (wrapper) => wrapper.findAll('[data-testid="notification-item"]')

describe('NotificationsView (WP-13b AC16)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  afterEach(() => {
    mounted?.wrapper.unmount()
  })

  it('AC16 비회원은 인증 가드가 로그인 화면으로 보내고, 메뉴에는 없다', () => {
    const route = routes.find((r) => r.path === '/notifications')
    expect(route.meta.requiresAuth).toBe(true)
    expect(route.meta.title).toBe('알림')
    expect(route.meta.nav).toBeUndefined()
    expect(
      authGuard({ meta: route.meta, fullPath: '/notifications' }, { isLoggedIn: false }),
    ).toEqual({ name: 'login', query: { redirect: '/notifications' } })
  })

  it('AC16 전체 탭에서 알림 행을 20개씩 보이고 "더 보기"로 다음 쪽을 붙인다', async () => {
    const first = Array.from({ length: 20 }, (_, i) => notification(i + 1))
    api.fetchNotifications
      .mockResolvedValueOnce(page(first, 21))
      .mockResolvedValueOnce(page([notification(21)], 21))
    const { wrapper } = await mountView()

    expect(api.fetchNotifications).toHaveBeenCalledWith({ page: 1, size: 20, unread: false })
    expect(wrapper.findAll('[role="tab"]').map((t) => t.text())).toEqual(['전체', '안 읽음'])
    expect(rows(wrapper)).toHaveLength(20)

    await wrapper.find('[data-action="more-notifications"]').trigger('click')
    await flushPromises()

    expect(api.fetchNotifications).toHaveBeenLastCalledWith({ page: 2, size: 20, unread: false })
    expect(rows(wrapper)).toHaveLength(21)
    expect(wrapper.find('[data-action="more-notifications"]').exists()).toBe(false)
  })

  it('AC16 ?filter=unread면 안 읽음 탭으로 열고, 탭을 바꾸면 쿼리를 바꿔 다시 부른다', async () => {
    api.fetchNotifications.mockResolvedValue(page([notification(1)]))
    const { wrapper, router } = await mountView('/notifications?filter=unread')

    expect(api.fetchNotifications).toHaveBeenCalledWith({ page: 1, size: 20, unread: true })
    expect(wrapper.find('[role="tab"][data-state="active"]').text()).toBe('안 읽음')

    await wrapper.findAll('[role="tab"]')[0].trigger('mousedown', { button: 0 })
    await flushPromises()

    expect(router.currentRoute.value.query.filter).toBeUndefined()
    expect(api.fetchNotifications).toHaveBeenLastCalledWith({ page: 1, size: 20, unread: false })
  })

  it('AC16 행을 누르면 읽음으로 바꾸고 링크로 간다', async () => {
    api.fetchNotifications.mockResolvedValue(page([notification(5)]))
    api.markNotificationRead.mockResolvedValue()
    const { wrapper, router } = await mountView()

    await rows(wrapper)[0].trigger('click')
    await flushPromises()

    expect(api.markNotificationRead).toHaveBeenCalledWith(5)
    await vi.waitFor(() => expect(router.currentRoute.value.fullPath).toBe('/community/5'))
  })

  it('AC16 "모두 읽음" 뒤 종 배지가 0이 되고 행이 읽음으로 바뀐다', async () => {
    api.fetchNotifications.mockResolvedValue(page([notification(1), notification(2)]))
    api.markAllNotificationsRead.mockResolvedValue()
    const { wrapper } = await mountView()
    useNotificationsStore().unreadCount = 2

    await wrapper.find('[data-action="mark-all-read"]').trigger('click')
    await flushPromises()

    expect(api.markAllNotificationsRead).toHaveBeenCalledTimes(1)
    expect(useNotificationsStore().unreadCount).toBe(0)
    expect(rows(wrapper).map((r) => r.attributes('data-read'))).toEqual(['true', 'true'])
  })

  it('AC16 안 읽음 탭에서 "모두 읽음" 뒤에는 목록을 다시 받아 읽은 알림이 남지 않는다 (Codex 리뷰)', async () => {
    api.fetchNotifications
      .mockResolvedValueOnce(page([notification(1), notification(2)]))
      .mockResolvedValueOnce(page([]))
    api.markAllNotificationsRead.mockResolvedValue()
    const { wrapper } = await mountView('/notifications?filter=unread')

    await wrapper.find('[data-action="mark-all-read"]').trigger('click')
    await flushPromises()

    expect(api.fetchNotifications).toHaveBeenLastCalledWith({ page: 1, size: 20, unread: true })
    expect(rows(wrapper)).toHaveLength(0)
    expect(wrapper.find('[data-empty]').text()).toBe('안 읽은 알림이 없어요')
  })

  it('AC16 비었으면 탭에 맞는 빈 문구를 보인다', async () => {
    api.fetchNotifications.mockResolvedValue(page([]))
    const all = await mountView()
    expect(all.wrapper.find('[data-empty]').text()).toBe('아직 알림이 없어요')
    all.wrapper.unmount()

    const unread = await mountView('/notifications?filter=unread')
    expect(unread.wrapper.find('[data-empty]').text()).toBe('안 읽은 알림이 없어요')
  })
})

describe('NotificationsView 모두 읽음 빛 쓸기 (NU-1h AC-H1)', () => {
  let animate
  beforeEach(() => {
    vi.resetAllMocks()
    animate = vi.fn()
    Element.prototype.animate = animate
  })
  afterEach(() => {
    mounted?.wrapper.unmount()
    delete Element.prototype.animate
    restoreBrowserMocks()
  })

  it('NU1h AC-H1 UX18 AC18 큰 제목·모두 읽음·탭, 사람이 보낸 행은 그 사람 얼굴과 "안 읽음" 글자', async () => {
    api.fetchNotifications.mockResolvedValue(
      page([notification(1), notification(2, { read: true })]),
    )
    const { wrapper } = await mountView()
    expect(wrapper.find('h1').text()).toBe('알림')
    expect(wrapper.find('[data-action="mark-all-read"]').text()).toBe('모두 읽음')
    expect(rows(wrapper).map((r) => r.attributes('data-read'))).toEqual(['false', 'true'])
    expect(rows(wrapper)[0].find('[data-testid="unread-dot"]').text()).toBe('안 읽음')
    expect(rows(wrapper)[0].find('[data-way="face"]').exists()).toBe(true)
  })

  it('NU1h AC-H1 "모두 읽음"을 누르면 방금 읽힌 행에만 빛이 한 번 지나간다', async () => {
    mockMatchMedia({})
    api.fetchNotifications.mockResolvedValue(
      page([notification(1), notification(2, { read: true })]),
    )
    api.markAllNotificationsRead.mockResolvedValue()
    const { wrapper } = await mountView()
    expect(animate).not.toHaveBeenCalled()

    await wrapper.find('[data-action="mark-all-read"]').trigger('click')
    await flushPromises()

    expect(animate).toHaveBeenCalledTimes(1)
    expect(animate.mock.instances[0]).toBe(rows(wrapper)[0].find('[data-role="sweep"]').element)
    expect(rows(wrapper).map((r) => r.attributes('data-swept'))).toEqual(['true', undefined])
  })

  it('NU1h AC-H1 동작 줄이기면 쓸지 않고 읽음 모양으로 바로 바뀐다', async () => {
    mockMatchMedia(REDUCED)
    api.fetchNotifications.mockResolvedValue(page([notification(1)]))
    api.markAllNotificationsRead.mockResolvedValue()
    const { wrapper } = await mountView()
    await wrapper.find('[data-action="mark-all-read"]').trigger('click')
    await flushPromises()
    expect(animate).not.toHaveBeenCalled()
    expect(rows(wrapper)[0].attributes('data-read')).toBe('true')
  })
})

describe('NotificationsView 같은 화면 알림 (UX-17 AC39)', () => {
  beforeEach(() => vi.resetAllMocks())
  afterEach(() => mounted?.wrapper.unmount())

  it('UX-17 AC39 링크가 지금 화면이면 화면을 새로 그린다', async () => {
    api.fetchNotifications.mockResolvedValue(
      page([notification(1, { read: true, link: '/notifications' })]),
    )
    const { wrapper } = await mountView()
    const before = screenKey.value
    await rows(wrapper)[0].trigger('click')
    await flushPromises()
    expect(screenKey.value).toBe(before + 1)
  })
})
