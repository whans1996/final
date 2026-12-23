import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import LoginView from '@/views/LoginView.vue'
import * as authApi from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import { routes } from '@/router'
import { restoreBrowserMocks } from '@/components/motion/__tests__/motionEnv'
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

  it('UX-17 AC39 로그인한 뒤 뒤로 가면 로그인 화면이 아니라 그 앞 화면이다', async () => {
    authApi.login.mockResolvedValue(SESSION)
    const { wrapper, router } = await mountAt(LoginView, '/terms')
    await router.push('/login?redirect=/licenses')
    await fill(wrapper, { email: 'user@example.com', password: 'vibe1234' })
    await submit(wrapper)
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/licenses'), {
      timeout: 8000,
    })

    router.back()
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/terms'))
  })

  it('AC8 redirect가 없으면 대시보드로 이동한다 (F-16 AC9)', async () => {
    authApi.login.mockResolvedValue(SESSION)
    const { wrapper, router } = await mountAt(LoginView, '/login')

    await fill(wrapper, { email: 'user@example.com', password: 'vibe1234' })
    await submit(wrapper)

    // 대시보드를 처음 불러오는 이동이라 PC가 바쁘면 기본 1초를 넘는다
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/dashboard'), {
      timeout: 10000,
    })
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

describe('LoginView 모양 (NU-1h AC-H2, UX-17 시안 Login)', () => {
  afterEach(restoreBrowserMocks)
  it('NU1h AC-H2 셸 없는 한 단(bare)이고 화면이 본문으로 건너뛰기와 main#main을 단다', async () => {
    expect(routes.find((r) => r.name === 'login').meta.layout).toBe('bare')
    const { wrapper } = await mountAt(LoginView, '/login')

    expect(wrapper.find('a[href="#main"]').text()).toBe('본문으로 건너뛰기')
    expect(wrapper.find('main#main').exists()).toBe(true)
    // UX-18 시안 login: 캐릭터는 장식이고 제목·칸만 읽힌다
    expect(wrapper.get('[data-way="buddy"]').attributes('aria-hidden')).toBe('true')
    expect(wrapper.get('h1').text()).toBe('이어서걸어 볼까요?')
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
})
