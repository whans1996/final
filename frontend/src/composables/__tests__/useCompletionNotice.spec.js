import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { useCompletionNotice } from '@/composables/useCompletionNotice'

// WP-4 AC11 끝나면 알림

describe('useCompletionNotice', () => {
  let shown
  let visibility

  function stubNotification(permission, answer = permission) {
    class FakeNotification {
      static permission = permission
      static requestPermission = vi.fn(async () => answer)
      constructor(title, options) {
        shown.push({ title, body: options?.body, notification: this })
      }
      close = vi.fn()
    }
    vi.stubGlobal('Notification', FakeNotification)
    return FakeNotification
  }

  beforeEach(() => {
    shown = []
    visibility = 'hidden'
    vi.spyOn(document, 'visibilityState', 'get').mockImplementation(() => visibility)
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it('AC11 enable 전에는 권한을 묻지 않고 알리지 않는다', () => {
    const N = stubNotification('default', 'granted')
    const notice = useCompletionNotice()
    expect(notice.notify('끝', '제목')).toBe(false)
    expect(N.requestPermission).not.toHaveBeenCalled()
    expect(shown).toHaveLength(0)
  })

  it('AC11 enable로 granted가 되면 숨긴 탭에서만 알리고, 누르면 창으로 돌아온다', async () => {
    stubNotification('default', 'granted')
    const focus = vi.spyOn(window, 'focus').mockImplementation(() => {})
    const notice = useCompletionNotice()
    expect(await notice.enable()).toBe(true)

    visibility = 'visible'
    expect(notice.notify('끝', '제목')).toBe(false)
    visibility = 'hidden'
    expect(notice.notify('분석이 끝났어요', 'todo-app')).toBe(true)
    expect(shown[0]).toMatchObject({ title: '분석이 끝났어요', body: 'todo-app' })
    shown[0].notification.onclick()
    expect(focus).toHaveBeenCalled()
    expect(shown[0].notification.close).toHaveBeenCalled()
  })

  it('AC11 거절(denied)하면 켜지지 않고, 미지원 브라우저는 unsupported다', async () => {
    stubNotification('default', 'denied')
    const notice = useCompletionNotice()
    expect(await notice.enable()).toBe(false)
    expect(notice.permission.value).toBe('denied')

    vi.unstubAllGlobals()
    vi.stubGlobal('Notification', undefined)
    expect(useCompletionNotice().permission.value).toBe('unsupported')
  })

  it('AC11 생성자를 막은 브라우저(Android Chrome)는 던지지 않고 false, 이후 unsupported로 끈다 (리뷰 반영)', async () => {
    const N = stubNotification('default', 'granted')
    const notice = useCompletionNotice()
    await notice.enable()
    vi.stubGlobal(
      'Notification',
      Object.assign(
        function () {
          throw new TypeError('Illegal constructor')
        },
        { permission: 'granted', requestPermission: N.requestPermission },
      ),
    )
    expect(() => notice.notify('분석이 끝났어요', 'todo-app')).not.toThrow()
    expect(notice.notify('분석이 끝났어요', 'todo-app')).toBe(false)
    expect(notice.permission.value).toBe('unsupported')
    expect(notice.enabled.value).toBe(false)
  })
})
