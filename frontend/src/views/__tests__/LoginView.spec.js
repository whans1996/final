import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { nextTick } from 'vue'
import LoginView from '@/views/LoginView.vue'
import * as authApi from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import { routes } from '@/router'
import {
  REDUCED,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'
import { apiError, fill, mountAt, submit } from './viewTestUtils'

vi.mock('@/api/auth')

const SESSION = {
  accessToken: 'access-1',
  expiresIn: 1800,
  user: { id: 1, nickname: '코딩초보', level: 'BEGINNER', role: 'USER' },
}

describe('LoginView (F-02 AC8)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC8 로그인하면 store에 세션이 들어가고 redirect 주소로 이동한다', async () => {
    authApi.login.mockResolvedValue(SESSION)
    const { wrapper, router } = await mountAt(LoginView, '/login?redirect=/review?tab=plans')

    await fill(wrapper, { email: 'user@example.com', password: 'vibe1234' })
    await submit(wrapper)

    expect(authApi.login).toHaveBeenCalledWith({ email: 'user@example.com', password: 'vibe1234' })
    expect(useAuthStore().isLoggedIn).toBe(true)
    // NU-3: 복습 한 화면(ReviewHubView)은 세 화면을 품어 조각 로드가 길다
    await vi.waitFor(() => expect(router.currentRoute.value.fullPath).toBe('/review?tab=plans'), {
      timeout: 8000,
    })
  })

  it('AC8 redirect가 없으면 대시보드로 이동한다 (F-16 AC9)', async () => {
    authApi.login.mockResolvedValue(SESSION)
    const { wrapper, router } = await mountAt(LoginView, '/login')

    await fill(wrapper, { email: 'user@example.com', password: 'vibe1234' })
    await submit(wrapper)

    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/dashboard'))
  })

  it('AC8 AUTH_001이면 폼 위에 메시지를 보여 주고 입력을 유지한다', async () => {
    authApi.login.mockRejectedValue(
      apiError(401, { code: 'AUTH_001', message: '이메일 또는 비밀번호가 올바르지 않아요.' }),
    )
    const { wrapper, router } = await mountAt(LoginView, '/login')

    await fill(wrapper, { email: 'user@example.com', password: 'wrong1234' })
    await submit(wrapper)

    expect(wrapper.find('[role="alert"]').text()).toBe('이메일 또는 비밀번호가 올바르지 않아요.')
    expect(wrapper.find('input[name="email"]').element.value).toBe('user@example.com')
    expect(router.currentRoute.value.path).toBe('/login')
  })

  it('AC8 비어 있으면 요청하지 않고 필드 아래에 안내한다', async () => {
    const { wrapper } = await mountAt(LoginView, '/login')

    await submit(wrapper)

    expect(authApi.login).not.toHaveBeenCalled()
    expect(wrapper.find('[data-field="email"] [data-error]').text()).toBe('이메일을 입력하세요.')
    expect(wrapper.find('[data-field="password"] [data-error]').text()).toBe(
      '비밀번호를 입력하세요.',
    )
  })

  it('AC8 가입 직후(joined)로 오면 가입 완료 안내를 보여 준다', async () => {
    const { wrapper } = await mountAt(LoginView, '/login?joined=1')
    expect(wrapper.find('[role="status"]').text()).toBe('가입됐어요. 로그인해 주세요.')
  })

  it('FR-1b AC18 가입 직후(joined)로 와서 로그인하면 3질문으로 가고 가던 곳(redirect)을 넘긴다', async () => {
    authApi.login.mockResolvedValue(SESSION)
    const { wrapper, router } = await mountAt(
      LoginView,
      '/login?joined=1&redirect=/try?stage=explain',
    )

    await fill(wrapper, { email: 'user@example.com', password: 'vibe1234' })
    await submit(wrapper)

    await vi.waitFor(() => expect(router.currentRoute.value.name).toBe('welcome'), {
      timeout: 8000,
    })
    expect(router.currentRoute.value.query.redirect).toBe('/try?stage=explain')
  })

  it('AC8 회원가입 화면 링크가 있다', async () => {
    const { wrapper } = await mountAt(LoginView, '/login')
    expect(wrapper.find('a[href="/signup"]').exists()).toBe(true)
  })
})

describe('LoginView 물음길 모양 (NU-1h AC-H2)', () => {
  afterEach(restoreBrowserMocks)
  const nextFrame = () => new Promise((resolve) => requestAnimationFrame(resolve))

  it('NU1h AC-H2 다음 프레임 전에 떠나면 예약한 프레임을 지운다 (reviewer)', async () => {
    mockMatchMedia({})
    const raf = vi.spyOn(window, 'requestAnimationFrame').mockReturnValue(77)
    const cancel = vi.spyOn(window, 'cancelAnimationFrame').mockImplementation(() => {})
    try {
      const { wrapper } = await mountAt(LoginView, '/login')
      expect(raf).toHaveBeenCalled()
      wrapper.unmount()
      expect(cancel).toHaveBeenCalledWith(77)
    } finally {
      raf.mockRestore()
      cancel.mockRestore()
    }
  })

  it('NU1h AC-H2 셸 없는 2단(bare)이고 화면이 본문으로 건너뛰기와 main#main을 단다', async () => {
    expect(routes.find((r) => r.name === 'login').meta.layout).toBe('bare')
    const { wrapper } = await mountAt(LoginView, '/login')

    expect(wrapper.find('a[href="#main"]').text()).toBe('본문으로 건너뛰기')
    expect(wrapper.find('main#main').exists()).toBe(true)
    expect(wrapper.find('[data-role="auth-art"]').exists()).toBe(true)
    expect(wrapper.find('[data-role="login-art"]').attributes('aria-hidden')).toBe('true')
    const footer = wrapper.find('[data-role="auth-footer"]')
    expect(footer.findAll('a').map((a) => a.attributes('href'))).toEqual([
      '/terms',
      '/licenses',
      '/help',
    ])
  })

  it('NU1h AC-H2 시연 선택자: 라벨 "이메일"·"비밀번호", 버튼 이름 정확히 "로그인", 비밀번호 보기 버튼 없음', async () => {
    const { wrapper } = await mountAt(LoginView, '/login')

    const labels = wrapper.findAll('label').map((l) => l.text())
    expect(labels).toEqual(['이메일', '비밀번호'])
    labels.forEach((_, i) => {
      const label = wrapper.findAll('label')[i]
      expect(wrapper.find(`#${label.attributes('for')}`).element.tagName).toBe('INPUT')
    })
    const buttons = wrapper.findAll('button')
    expect(buttons.map((b) => b.text())).toEqual(['로그인'])
    expect(wrapper.find('[data-action="toggle-password"]').exists()).toBe(false)
    expect(wrapper.find('[aria-label="비밀번호 보기"]').exists()).toBe(false)
    expect(wrapper.find('[data-field="email"]').exists()).toBe(true)
    expect(wrapper.find('[data-field="password"]').exists()).toBe(true)
  })

  it('NU1h AC-H2 연출: 들어오면 "?" 길을 한 번 그리고 세 단계가 나타난 뒤 빛 점이 한 번 지나간다', async () => {
    mockMatchMedia({})
    const { wrapper } = await mountAt(LoginView, '/login')

    const line = wrapper.find('[data-role="login-art"] [data-role="path-line"]')
    expect(line.attributes('style')).toContain('vn-draw 1600ms')
    const nodes = wrapper.findAll('[data-role="art-node"]')
    expect(nodes.map((n) => n.text())).toEqual(['수준별 설명', '개념 카드', '퀴즈·복습'])
    expect(nodes.every((n) => n.classes('opacity-0'))).toBe(true)
    expect(wrapper.find('[data-role="art-flow"]').exists()).toBe(false)

    await nextFrame()
    await nextTick()
    expect(nodes.every((n) => n.classes('opacity-100'))).toBe(true)
    const flow = wrapper.find('[data-role="art-flow"]').attributes('style')
    expect(flow).toContain('vn-glow-once')
    expect(flow).not.toContain('infinite')
  })

  it('NU1h AC-H2 동작 줄이기면 길·단계가 끝 상태로 바로 보이고 빛 점이 없다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountAt(LoginView, '/login')

    const line = wrapper.find('[data-role="login-art"] [data-role="path-line"]')
    expect(line.attributes('style')).toContain('stroke-dashoffset: 0')
    expect(line.attributes('style')).not.toContain('vn-draw')
    const nodes = wrapper.findAll('[data-role="art-node"]')
    expect(nodes.every((n) => n.classes('opacity-100'))).toBe(true)
    expect(nodes.some((n) => n.classes('transition-opacity'))).toBe(false)
    await nextFrame()
    await nextTick()
    expect(wrapper.find('[data-role="art-flow"]').exists()).toBe(false)
  })
})
