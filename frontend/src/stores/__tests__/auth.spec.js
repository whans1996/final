import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import {
  REFRESH_429_DELAY_MS,
  REFRESH_RETRY_DELAY_MS,
  RESTORE_RETRY_DELAYS_MS,
  useAuthStore,
  SESSION_DOUBT_MS,
} from '@/stores/auth'
import * as authApi from '@/api/auth'

vi.mock('@/api/auth')

const SESSION = {
  accessToken: 'access-1',
  expiresIn: 1800,
  user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
}

describe('useAuthStore', () => {
  beforeEach(() => {
    localStorage.clear()
    setActivePinia(createPinia())
  })

  it('처음에는 비로그인이고 수준은 BEGINNER', () => {
    const auth = useAuthStore()
    expect(auth.isLoggedIn).toBe(false)
    expect(auth.isAdmin).toBe(false)
    expect(auth.level).toBe('BEGINNER')
  })

  it('세션을 저장하면 로그인 상태와 사용자 수준·역할을 알려 준다', () => {
    const auth = useAuthStore()
    auth.setSession({
      accessToken: 'token',
      user: { id: 1, nickname: 'vibecoder', level: 'JUNIOR', role: 'ADMIN' },
    })
    expect(auth.isLoggedIn).toBe(true)
    expect(auth.level).toBe('JUNIOR')
    expect(auth.isAdmin).toBe(true)
  })

  it('clear하면 비로그인 상태로 돌아간다', () => {
    const auth = useAuthStore()
    auth.setSession({ accessToken: 'token', user: { id: 1, role: 'USER', level: 'SENIOR' } })
    auth.clear()
    expect(auth.isLoggedIn).toBe(false)
    expect(auth.user).toBeNull()
  })

  it('F-03 AC10 updateUser는 로그인 상태를 유지한 채 닉네임·수준만 바꾼다', () => {
    const auth = useAuthStore()
    auth.setSession(SESSION)

    auth.updateUser({ nickname: '주니어개발자', level: 'SENIOR' })

    expect(auth.isLoggedIn).toBe(true)
    expect(auth.accessToken).toBe('access-1')
    expect(auth.user).toEqual({ id: 1, nickname: '주니어개발자', level: 'SENIOR', role: 'USER' })
    expect(auth.level).toBe('SENIOR')
  })

  it('F-03 AC10 비로그인이면 updateUser는 아무것도 하지 않는다', () => {
    const auth = useAuthStore()
    auth.updateUser({ nickname: '주니어개발자' })
    expect(auth.user).toBeNull()
  })
})

describe('useAuthStore 로그인 흐름 (F-02 AC8)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.resetAllMocks()
    localStorage.clear()
  })

  it('AC8 login하면 Access 토큰과 회원 정보를 메모리에 둔다', async () => {
    authApi.login.mockResolvedValue(SESSION)
    const auth = useAuthStore()

    await auth.login({ email: 'user@example.com', password: 'vibe1234' })

    expect(authApi.login).toHaveBeenCalledWith({ email: 'user@example.com', password: 'vibe1234' })
    expect(auth.isLoggedIn).toBe(true)
    expect(auth.accessToken).toBe('access-1')
    expect(auth.user.nickname).toBe('코딩초보')
    expect(auth.level).toBe('JUNIOR')
  })

  it('AC8 login이 실패하면 비로그인 상태로 남고 에러를 그대로 던진다', async () => {
    const error = Object.assign(new Error('401'), { response: { data: { code: 'AUTH_001' } } })
    authApi.login.mockRejectedValue(error)
    const auth = useAuthStore()

    await expect(auth.login({ email: 'a@b.c', password: 'x' })).rejects.toBe(error)
    expect(auth.isLoggedIn).toBe(false)
  })

  it('AC8 logout하면 서버 세션을 폐기하고 상태를 비운다 (서버 호출이 실패해도 비운다)', async () => {
    const auth = useAuthStore()
    auth.setSession(SESSION)
    authApi.logout.mockRejectedValue(new Error('network'))

    await auth.logout()

    expect(authApi.logout).toHaveBeenCalledTimes(1)
    expect(auth.isLoggedIn).toBe(false)
  })

  it('AC8 restore는 refresh로 세션을 복원한다', async () => {
    authApi.refresh.mockResolvedValue(SESSION)
    const auth = useAuthStore()

    await auth.restore()

    expect(auth.isLoggedIn).toBe(true)
    expect(auth.user.id).toBe(1)
  })

  it('UX-17 로그인이 없다고 확인된 브라우저는 다시 열 때 재발급을 묻지 않고, 로그인하면 다시 묻는다', async () => {
    const none = Object.assign(new Error('401'), {
      isAxiosError: true,
      response: { status: 401, data: { code: 'AUTH_002' } },
    })
    authApi.refresh.mockReset().mockRejectedValue(none)
    const auth = useAuthStore()
    await auth.restore()
    await auth.restore()
    expect(authApi.refresh).toHaveBeenCalledTimes(1)

    // 로그인하던 브라우저는 다른 탭이 먼저 재발급했을 수 있다: 탭을 여럿 한꺼번에 열어도 1분 안에는 "없음"으로 적지 않는다
    const now = vi.spyOn(Date, 'now').mockReturnValue(1_000_000)
    auth.setSession({ accessToken: 'a', user: { id: 1 } })
    auth.clear()
    await auth.restore()
    await auth.restore()
    await auth.restore()
    expect(authApi.refresh).toHaveBeenCalledTimes(4)

    now.mockReturnValue(1_000_000 + SESSION_DOUBT_MS)
    await auth.restore()
    await auth.restore()
    expect(authApi.refresh).toHaveBeenCalledTimes(5)
    now.mockRestore()
  })

  it('AC8 restore는 refresh가 실패해도 에러 없이 비로그인으로 시작한다', async () => {
    authApi.refresh.mockRejectedValue(new Error('AUTH_002'))
    const auth = useAuthStore()

    await expect(auth.restore()).resolves.toBeUndefined()
    expect(auth.isLoggedIn).toBe(false)
  })

  it('AC9 refresh를 동시에 여러 번 불러도 서버 호출은 한 번이고 같은 새 토큰을 돌려준다', async () => {
    authApi.refresh.mockResolvedValue(SESSION)
    const auth = useAuthStore()

    const tokens = await Promise.all([auth.refresh(), auth.refresh()])

    expect(authApi.refresh).toHaveBeenCalledTimes(1)
    expect(tokens).toEqual(['access-1', 'access-1'])
  })
  it('AC8 재발급 중에 로그아웃하면 재발급이 끝난 뒤 서버 로그아웃을 불러 새 토큰까지 폐기하고, 세션을 되살리지 않는다', async () => {
    vi.mocked(authApi.refresh).mockReset()
    vi.mocked(authApi.logout).mockReset()
    let resolveRefresh
    authApi.refresh.mockReturnValue(new Promise((resolve) => (resolveRefresh = resolve)))
    authApi.logout.mockResolvedValue()
    const auth = useAuthStore()
    auth.setSession(SESSION)

    const pendingRefresh = auth.refresh().catch((error) => error)
    const loggingOut = auth.logout()
    await Promise.resolve()
    expect(authApi.logout).not.toHaveBeenCalled()

    resolveRefresh({ ...SESSION, accessToken: 'access-2' })
    await loggingOut

    expect(authApi.logout).toHaveBeenCalledTimes(1)
    expect(auth.isLoggedIn).toBe(false)
    expect(await pendingRefresh).toBeInstanceOf(Error)
  })

  it('F-03 AC10 clear 뒤에 도착한 재발급 응답은 세션을 되살리지 않는다 (탈퇴, Codex 리뷰)', async () => {
    vi.mocked(authApi.refresh).mockReset()
    let resolveRefresh
    authApi.refresh.mockReturnValue(new Promise((resolve) => (resolveRefresh = resolve)))
    const auth = useAuthStore()
    auth.setSession(SESSION)

    // 탈퇴 직전에 시작된 재발급이 탈퇴 성공(clear) 뒤에 응답한다
    const pendingRefresh = auth.refresh().catch((error) => error)
    auth.clear()
    resolveRefresh({ ...SESSION, accessToken: 'access-2' })

    expect(await pendingRefresh).toBeInstanceOf(Error)
    expect(auth.isLoggedIn).toBe(false)
    expect(auth.user).toBeNull()
  })

  it('F-03 AC10 clear 뒤에 새로 시작한 재발급은 정상으로 세션을 받는다', async () => {
    vi.mocked(authApi.refresh).mockReset()
    authApi.refresh.mockResolvedValue(SESSION)
    const auth = useAuthStore()
    auth.clear()

    await expect(auth.refresh()).resolves.toBe('access-1')
    expect(auth.isLoggedIn).toBe(true)
  })

  it('AC8 로그아웃 중에는 새 재발급을 시작하지 않는다', async () => {
    vi.mocked(authApi.refresh).mockReset()
    vi.mocked(authApi.logout).mockReset()
    let resolveLogout
    authApi.logout.mockReturnValue(new Promise((resolve) => (resolveLogout = resolve)))
    const auth = useAuthStore()
    auth.setSession(SESSION)

    const loggingOut = auth.logout()
    await expect(auth.refresh()).rejects.toThrow('로그아웃 중이에요.')
    resolveLogout()
    await loggingOut

    expect(authApi.refresh).not.toHaveBeenCalled()
    expect(auth.isLoggedIn).toBe(false)
  })

  // ── WP-3 AC24: 여러 탭이 같은 쿠키로 재발급할 때 ──

  describe('WP-3 AC24 AUTH_002 재시도', () => {
    const auth002 = () =>
      Object.assign(new Error('401'), {
        response: { status: 401, data: { code: 'AUTH_002', message: '로그인이 만료되었습니다.' } },
      })

    beforeEach(() => {
      localStorage.clear()
      vi.mocked(authApi.refresh).mockReset()
      vi.useFakeTimers()
    })

    afterEach(() => {
      vi.useRealTimers()
    })

    it('AC24 로그인한 탭의 재발급이 AUTH_002면 500ms 뒤 한 번 더 시도하고 성공하면 세션을 넣는다', async () => {
      authApi.refresh.mockRejectedValueOnce(auth002()).mockResolvedValueOnce(SESSION)
      const auth = useAuthStore()
      auth.setSession({ ...SESSION, accessToken: 'expired-access' })

      const pending = auth.refresh()
      await vi.advanceTimersByTimeAsync(499)
      expect(authApi.refresh).toHaveBeenCalledTimes(1)
      await vi.advanceTimersByTimeAsync(1)

      await expect(pending).resolves.toBe('access-1')
      expect(authApi.refresh).toHaveBeenCalledTimes(2)
      expect(auth.isLoggedIn).toBe(true)
    })

    it('AC24 다시 시도도 실패하면 로그아웃 처리하고 더 시도하지 않는다', async () => {
      authApi.refresh.mockRejectedValue(auth002())
      const auth = useAuthStore()
      auth.setSession(SESSION)

      const pending = auth.refresh().catch((error) => error)
      await vi.advanceTimersByTimeAsync(REFRESH_RETRY_DELAY_MS)
      const error = await pending

      expect(error.response.data.code).toBe('AUTH_002')
      expect(authApi.refresh).toHaveBeenCalledTimes(2)
      expect(auth.isLoggedIn).toBe(false)
    })

    it('AC24 세션이 없던 탭(앱 시작 restore·비회원)은 다시 시도하지 않는다', async () => {
      authApi.refresh.mockRejectedValue(auth002())
      const auth = useAuthStore()

      await auth.restore()
      await vi.advanceTimersByTimeAsync(1000)

      expect(authApi.refresh).toHaveBeenCalledTimes(1)
      expect(auth.isLoggedIn).toBe(false)
    })

    it('AC24 기다리는 동안 세션이 비면(탈퇴 등) 다시 시도하지 않는다', async () => {
      authApi.refresh.mockRejectedValue(auth002())
      const auth = useAuthStore()
      auth.setSession(SESSION)

      const pending = auth.refresh().catch((error) => error)
      await vi.advanceTimersByTimeAsync(100)
      auth.clear()
      await vi.advanceTimersByTimeAsync(REFRESH_RETRY_DELAY_MS)
      await pending

      expect(authApi.refresh).toHaveBeenCalledTimes(1)
      expect(auth.isLoggedIn).toBe(false)
    })

    const tooMany = (retryAfter) =>
      Object.assign(new Error('429'), {
        response: {
          status: 429,
          headers: retryAfter ? { 'retry-after': retryAfter } : {},
          data: { code: 'COMMON_429', message: '요청이 너무 많습니다.' },
        },
      })

    it('UC-1 AC9 재발급이 429면 2초 뒤 한 번 더 시도하고 성공하면 세션을 넣는다', async () => {
      authApi.refresh.mockRejectedValueOnce(tooMany()).mockResolvedValueOnce(SESSION)
      const auth = useAuthStore()
      auth.setSession({ ...SESSION, accessToken: 'expired-access' })

      const pending = auth.refresh()
      await vi.advanceTimersByTimeAsync(REFRESH_429_DELAY_MS - 1)
      expect(authApi.refresh).toHaveBeenCalledTimes(1)
      await vi.advanceTimersByTimeAsync(1)

      await expect(pending).resolves.toBe('access-1')
      expect(auth.isLoggedIn).toBe(true)
    })

    it('UC-1 AC9 다시 시도도 429면 세션을 지우지 않고 오류만 낸다 (Retry-After를 따른다)', async () => {
      authApi.refresh.mockRejectedValue(tooMany('3'))
      const auth = useAuthStore()
      auth.setSession(SESSION)

      const pending = auth.refresh().catch((error) => error)
      await vi.advanceTimersByTimeAsync(2999)
      expect(authApi.refresh).toHaveBeenCalledTimes(1)
      await vi.advanceTimersByTimeAsync(1)
      const error = await pending

      expect(error.response.status).toBe(429)
      expect(authApi.refresh).toHaveBeenCalledTimes(2)
      expect(auth.isLoggedIn).toBe(true)
    })

    it('UC-1 AC9 앱 시작 restore도 429면 한 번 더 시도한다', async () => {
      authApi.refresh.mockRejectedValueOnce(tooMany()).mockResolvedValueOnce(SESSION)
      const auth = useAuthStore()

      const pending = auth.restore()
      await vi.advanceTimersByTimeAsync(REFRESH_429_DELAY_MS)
      await pending

      expect(authApi.refresh).toHaveBeenCalledTimes(2)
      expect(auth.isLoggedIn).toBe(true)
    })

    it('UC-1 AC9 429 뒤 Retry-After 동안은 재발급을 서버에 보내지 않는다', async () => {
      authApi.refresh.mockRejectedValue(tooMany('2'))
      const auth = useAuthStore()
      auth.setSession(SESSION)

      const first = auth.refresh().catch((error) => error)
      await vi.advanceTimersByTimeAsync(2000)
      await first
      expect(authApi.refresh).toHaveBeenCalledTimes(2)

      const blocked = await auth.refresh().catch((error) => error)
      expect(blocked.response.status).toBe(429)
      expect(authApi.refresh).toHaveBeenCalledTimes(2)

      await vi.advanceTimersByTimeAsync(2000)
      authApi.refresh.mockResolvedValueOnce(SESSION)
      await expect(auth.refresh()).resolves.toBe('access-1')
      expect(authApi.refresh).toHaveBeenCalledTimes(3)
    })

    it('UC-1 AC9 앱 시작 restore가 두 번 429면 기다린 뒤 뒤에서 한 번 더 복원한다', async () => {
      authApi.refresh
        .mockRejectedValueOnce(tooMany())
        .mockRejectedValueOnce(tooMany())
        .mockResolvedValueOnce(SESSION)
      const auth = useAuthStore()
      const restored = vi.fn()
      auth.onRestored(restored)

      const pending = auth.restore()
      await vi.advanceTimersByTimeAsync(REFRESH_429_DELAY_MS)
      await pending
      expect(auth.isLoggedIn).toBe(false)
      expect(restored).not.toHaveBeenCalled()

      await vi.advanceTimersByTimeAsync(REFRESH_429_DELAY_MS)
      expect(authApi.refresh).toHaveBeenCalledTimes(3)
      expect(auth.isLoggedIn).toBe(true)
      expect(restored).toHaveBeenCalledTimes(1)
    })

    it('UC-1 AC9 Retry-After가 길면(60초) 붙잡지 않고 바로 실패하고, 그 시간 전에는 다시 보내지 않으며 restore는 그 뒤에 복원한다 (Codex #495)', async () => {
      authApi.refresh.mockRejectedValueOnce(tooMany('60')).mockResolvedValueOnce(SESSION)
      const auth = useAuthStore()

      await auth.restore()
      expect(authApi.refresh).toHaveBeenCalledTimes(1)
      expect(auth.isLoggedIn).toBe(false)

      await vi.advanceTimersByTimeAsync(59_999)
      expect(await auth.refresh().catch((error) => error.response.status)).toBe(429)
      expect(authApi.refresh).toHaveBeenCalledTimes(1)

      await vi.advanceTimersByTimeAsync(1)
      expect(authApi.refresh).toHaveBeenCalledTimes(2)
      expect(auth.isLoggedIn).toBe(true)
    })

    it('AC24 다른 에러·네트워크 오류는 다시 시도하지 않는다', async () => {
      authApi.refresh.mockRejectedValueOnce(
        Object.assign(new Error('500'), {
          response: { status: 500, data: { code: 'COMMON_500' } },
        }),
      )
      const auth = useAuthStore()
      await expect(auth.refresh()).rejects.toThrow('500')

      authApi.refresh.mockRejectedValueOnce(new Error('Network Error'))
      await expect(auth.refresh()).rejects.toThrow('Network Error')

      await vi.advanceTimersByTimeAsync(1000)
      expect(authApi.refresh).toHaveBeenCalledTimes(2)
    })

    // 강사 리뷰 8: 5xx·연결 끊김은 로그인이 끝났다는 답이 아니다
    const axiosFailure = (status) =>
      Object.assign(new Error(status ? `status ${status}` : 'Network Error'), {
        isAxiosError: true,
        ...(status ? { response: { status, headers: {}, data: '' } } : {}),
      })

    it.each([[502], [500], [undefined]])(
      '리뷰8 재발급이 %s(으)로 실패하면 세션을 지우지 않고 오류만 낸다',
      async (status) => {
        const failure = axiosFailure(status)
        authApi.refresh.mockRejectedValue(failure)
        const auth = useAuthStore()
        auth.setSession(SESSION)

        await expect(auth.refresh()).rejects.toBe(failure)

        expect(authApi.refresh).toHaveBeenCalledTimes(1)
        expect(auth.isLoggedIn).toBe(true)
      },
    )

    it('리뷰8 앱 시작 복원이 502로 실패하면 뒤에서 다시 시도해 복원하고 알린다', async () => {
      authApi.refresh
        .mockRejectedValueOnce(axiosFailure(502))
        .mockRejectedValueOnce(axiosFailure())
        .mockResolvedValueOnce(SESSION)
      const auth = useAuthStore()
      const restored = vi.fn()
      auth.onRestored(restored)

      await auth.restore()
      expect(auth.isLoggedIn).toBe(false)
      await vi.advanceTimersByTimeAsync(RESTORE_RETRY_DELAYS_MS[0])
      expect(authApi.refresh).toHaveBeenCalledTimes(2)
      expect(restored).not.toHaveBeenCalled()
      await vi.advanceTimersByTimeAsync(RESTORE_RETRY_DELAYS_MS[1])

      expect(authApi.refresh).toHaveBeenCalledTimes(3)
      expect(auth.isLoggedIn).toBe(true)
      expect(restored).toHaveBeenCalledTimes(1)
    })

    it('리뷰8 복원을 다시 시도하다 AUTH_002를 받으면 그만두고, 계속 502면 정한 횟수까지만 시도한다', async () => {
      authApi.refresh.mockRejectedValueOnce(axiosFailure(502)).mockRejectedValue(auth002())
      await useAuthStore().restore()
      await vi.advanceTimersByTimeAsync(300_000)
      expect(authApi.refresh).toHaveBeenCalledTimes(2)

      authApi.refresh.mockReset()
      authApi.refresh.mockRejectedValue(axiosFailure(502))
      setActivePinia(createPinia())
      await useAuthStore().restore()
      await vi.advanceTimersByTimeAsync(300_000)
      expect(authApi.refresh).toHaveBeenCalledTimes(1 + RESTORE_RETRY_DELAYS_MS.length)
    })

    it('리뷰8 복원을 기다리는 사이 직접 로그인했으면 다시 시도하지 않는다', async () => {
      authApi.refresh.mockRejectedValue(axiosFailure(502))
      const auth = useAuthStore()
      await auth.restore()
      auth.setSession(SESSION)
      await vi.advanceTimersByTimeAsync(300_000)
      expect(authApi.refresh).toHaveBeenCalledTimes(1)
      expect(auth.isLoggedIn).toBe(true)
    })
  })
})
