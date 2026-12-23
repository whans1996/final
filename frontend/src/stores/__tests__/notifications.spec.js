import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useNotificationsStore } from '@/stores/notifications'
import { useAuthStore } from '@/stores/auth'
import * as notificationsApi from '@/api/notifications'

vi.mock('@/api/notifications')

function deferred() {
  let resolve
  const promise = new Promise((r) => (resolve = r))
  return { promise, resolve }
}

describe('useNotificationsStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.resetAllMocks()
    useAuthStore().setSession({ accessToken: 't', user: { id: 1, role: 'USER', level: 'JUNIOR' } })
  })

  it('AC16 읽음 처리 전에 시작한 조회 응답은 배지를 되돌리지 않는다', async () => {
    const store = useNotificationsStore()
    store.unreadCount = 1
    const pending = deferred()
    notificationsApi.fetchUnreadCount.mockReturnValue(pending.promise)
    notificationsApi.markNotificationRead.mockResolvedValue()

    const refreshing = store.refreshCount()
    await store.markRead(5)
    expect(store.unreadCount).toBe(0)

    pending.resolve({ count: 1 })
    await refreshing
    expect(store.unreadCount).toBe(0)
  })

  it('AC16 모두 읽음 전에 시작한 조회 응답은 배지를 되돌리지 않는다', async () => {
    const store = useNotificationsStore()
    store.unreadCount = 3
    const pending = deferred()
    notificationsApi.fetchUnreadCount.mockReturnValue(pending.promise)
    notificationsApi.markAllNotificationsRead.mockResolvedValue()

    const refreshing = store.refreshCount()
    await store.markAllRead()
    pending.resolve({ count: 3 })
    await refreshing
    expect(store.unreadCount).toBe(0)
  })

  it('AC14 겹친 조회는 나중에 시작한 응답만 반영한다', async () => {
    const store = useNotificationsStore()
    const first = deferred()
    const second = deferred()
    notificationsApi.fetchUnreadCount
      .mockReturnValueOnce(first.promise)
      .mockReturnValueOnce(second.promise)

    const a = store.refreshCount()
    const b = store.refreshCount()
    second.resolve({ count: 2 })
    await b
    first.resolve({ count: 7 })
    await a
    expect(store.unreadCount).toBe(2)
  })

  it('AC14 읽음 처리 뒤에 시작한 조회는 반영한다', async () => {
    const store = useNotificationsStore()
    store.unreadCount = 2
    notificationsApi.markNotificationRead.mockResolvedValue()
    await store.markRead(5)
    notificationsApi.fetchUnreadCount.mockResolvedValue({ count: 4 })
    await store.refreshCount()
    expect(store.unreadCount).toBe(4)
  })
})
