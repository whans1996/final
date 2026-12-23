import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import SignupView from '@/views/SignupView.vue'
import * as authApi from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import { routes } from '@/router'
import { restoreBrowserMocks } from '@/components/motion/__tests__/motionEnv'
import { apiError, fill, mountAt, submit } from './viewTestUtils'

vi.mock('@/api/auth')

const VALID = { email: 'user@example.com', password: 'vibe1234', nickname: '코딩초보' }
const SESSION = {
  accessToken: 'access-1',
  expiresIn: 1800,
  user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
}

const TERMS_VERSION = '2026-12-07'
const CONSENT = { agreeTerms: true, ageOver14: true, termsVersion: TERMS_VERSION }

/** WP-3 AC8: 이용 안내 동의·만 14세 확인을 켠다. */
async function consent(wrapper) {
  await wrapper.find('input[name="agreeTerms"]').setValue(true)
  await wrapper.find('input[name="ageOver14"]').setValue(true)
}

/** 지금 묻는 칸 */
const stepNow = (wrapper) =>
  wrapper
    .findAll('[data-step]')
    .filter((s) => s.element.style.display !== 'none')
    .map((s) => s.attributes('data-step'))

/** UX-18: 이메일 → 비밀번호 → 닉네임을 "다음"으로 지나 마지막(동의) 칸까지 간다 */
async function toLast(wrapper) {
  for (let i = 0; i < 3; i++) await submit(wrapper)
  expect(stepNow(wrapper)).toContain('consent')
}

describe('SignupView (F-01 AC7)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    // F-01 테스트는 초대 코드를 끈 설정으로 본다 (WP-3 AC5 local 기본)
    authApi.fetchSignupOptions.mockResolvedValue({
      inviteRequired: false,
      termsVersion: TERMS_VERSION,
    })
  })

  it('FR-1b AC20 가입 폼에는 수준 고르기가 없다 (기본은 입문, 3질문 ③이 정한다)', async () => {
    const { wrapper } = await mountAt(SignupView, '/signup')
    expect(wrapper.find('input[name="level"]').exists()).toBe(false)
    expect(wrapper.find('[data-field="level"]').exists()).toBe(false)
  })

  it('UC-9 AC11 동의가 빠지면 버튼 아래에 빠진 것을 한 줄로 적고 버튼이 그 줄을 가리킨다', async () => {
    const { wrapper } = await mountAt(SignupView, '/signup')
    await fill(wrapper, VALID)
    await toLast(wrapper)
    const line = () => wrapper.find('[data-message="submit-missing"]')
    const button = () => wrapper.find('button[type="submit"]')

    expect(line().text()).toBe('약관 동의·만 14세 이상 확인에 체크해야 가입할 수 있어요.')
    expect(button().attributes('aria-describedby')).toBe(line().attributes('id'))
    await wrapper.find('input[name="agreeTerms"]').setValue(true)
    expect(line().text()).toBe('만 14세 이상 확인에 체크해야 가입할 수 있어요.')
    await wrapper.find('input[name="ageOver14"]').setValue(true)
    expect(line().exists()).toBe(false)
    expect(button().attributes('aria-describedby')).toBeUndefined()
  })

  it('UX-17 AC39 가입한 뒤 뒤로 가면 가입 화면이 아니라 그 앞 화면이다', async () => {
    authApi.signup.mockResolvedValue({ id: 1 })
    authApi.login.mockResolvedValue(SESSION)
    const { wrapper, router } = await mountAt(SignupView, '/terms')
    await router.push('/signup')
    await fill(wrapper, VALID)
    await toLast(wrapper)
    await consent(wrapper)
    await submit(wrapper)
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/welcome'), {
      timeout: 8000,
    })

    router.back()
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/terms'))
  })

  it('AC7 UX18 AC19 칸마다 "다음"을 누를 때 그 칸만 검사하고, 틀리면 사유를 보이며 머문다', async () => {
    const { wrapper } = await mountAt(SignupView, '/signup')
    const next = async (name, bad, message, good) => {
      expect(stepNow(wrapper)).toEqual([name])
      await fill(wrapper, { [name]: bad })
      await submit(wrapper)
      expect(stepNow(wrapper)).toEqual([name])
      expect(wrapper.find(`[data-field="${name}"] [data-error]`).text()).toBe(message)
      await fill(wrapper, { [name]: good })
      await submit(wrapper)
      expect(wrapper.find(`[data-field="${name}"] [data-error]`).exists()).toBe(false)
    }

    await next('email', 'not-an-email', '올바른 이메일 형식이 아니에요.', VALID.email)
    await next(
      'password',
      'short',
      '비밀번호는 8~64자의 영문·숫자·특수문자이며 영문과 숫자를 모두 포함해야 해요.',
      VALID.password,
    )
    await next(
      'nickname',
      '!',
      '닉네임은 2~20자의 한글·영문·숫자·_만 사용할 수 있어요.',
      VALID.nickname,
    )
    expect(stepNow(wrapper)).toEqual(['consent'])
    expect(authApi.signup).not.toHaveBeenCalled()
    expect(wrapper.find('[data-error="level"]').exists()).toBe(false)
  })

  it('UX18 AC19 한 번에 한 칸만 묻고, 이전으로 돌아가도 적은 값이 남으며 버튼은 마지막에만 "가입하기"다', async () => {
    const { wrapper } = await mountAt(SignupView, '/signup')
    const button = () => wrapper.get('button[type="submit"]')
    expect(stepNow(wrapper)).toEqual(['email'])
    expect(button().text()).toBe('다음')
    expect(wrapper.find('[data-action="signup-back"]').exists()).toBe(false)

    await fill(wrapper, VALID)
    await submit(wrapper)
    expect(stepNow(wrapper)).toEqual(['password'])
    await wrapper.get('[data-action="signup-back"]').trigger('click')
    expect(stepNow(wrapper)).toEqual(['email'])
    expect(wrapper.get('input[name="email"]').element.value).toBe(VALID.email)

    await toLast(wrapper)
    expect(button().text()).toBe('가입하기')
    expect(wrapper.get('[data-role="signup-say"]').text()).toContain(VALID.nickname)
  })

  it('UX18 AC19 마지막 칸에서 동의하지 않았으면 제출해도 가입하지 않는다', async () => {
    const { wrapper } = await mountAt(SignupView, '/signup')
    await fill(wrapper, VALID)
    await toLast(wrapper)
    await submit(wrapper)
    expect(authApi.signup).not.toHaveBeenCalled()
  })

  it('AC7 FR-1b AC18 성공하면 같은 자격 증명으로 로그인하고 3질문으로 가며 redirect를 넘긴다', async () => {
    authApi.signup.mockResolvedValue({ id: 1 })
    authApi.login.mockResolvedValue(SESSION)
    const { wrapper, router } = await mountAt(SignupView, '/signup?redirect=/analyses/new')

    await fill(wrapper, VALID)
    await toLast(wrapper)
    await consent(wrapper)
    await submit(wrapper)

    expect(authApi.signup).toHaveBeenCalledWith({
      ...VALID,
      level: 'BEGINNER',
      inviteCode: undefined,
      ...CONSENT,
    })
    expect(authApi.login).toHaveBeenCalledWith({ email: VALID.email, password: VALID.password })
    expect(useAuthStore().isLoggedIn).toBe(true)
    await vi.waitFor(() =>
      expect(router.currentRoute.value.fullPath).toBe('/welcome?redirect=/analyses/new'),
    )
  })

  it('AC7 서버의 USER_409 details를 해당 필드 아래에 보여 준다', async () => {
    authApi.signup.mockRejectedValue(
      apiError(409, {
        code: 'USER_409',
        message: '이미 사용 중인 정보가 있어요.',
        details: { email: '이미 사용 중인 이메일이에요.' },
      }),
    )
    const { wrapper, router } = await mountAt(SignupView, '/signup')

    await fill(wrapper, VALID)
    await toLast(wrapper)
    await consent(wrapper)
    await submit(wrapper)

    expect(wrapper.find('[data-field="email"] [data-error]').text()).toBe(
      '이미 사용 중인 이메일이에요.',
    )
    // UX-18: 잘못이 있는 칸으로 돌아간다
    expect(stepNow(wrapper)).toEqual(['email'])
    expect(authApi.login).not.toHaveBeenCalled()
    expect(router.currentRoute.value.path).toBe('/signup')
  })

  it('AC7 details가 없는 에러는 폼 위에 메시지로 보여 준다', async () => {
    authApi.signup.mockRejectedValue(new Error('Network Error'))
    const { wrapper } = await mountAt(SignupView, '/signup')

    await fill(wrapper, VALID)
    await toLast(wrapper)
    await consent(wrapper)
    await submit(wrapper)

    expect(wrapper.find('[role="alert"]').text()).toBe(
      '서버에 연결할 수 없어요. 잠시 후 다시 시도해 주세요.',
    )
  })

  it('AC7 가입 후 자동 로그인만 실패하면 로그인 화면으로 보내 가입 완료를 알린다', async () => {
    authApi.signup.mockResolvedValue({ id: 1 })
    authApi.login.mockRejectedValue(new Error('Network Error'))
    const { wrapper, router } = await mountAt(SignupView, '/signup?redirect=/analyses/new')

    await fill(wrapper, VALID)
    await toLast(wrapper)
    await consent(wrapper)
    await submit(wrapper)

    await vi.waitFor(() =>
      expect(router.currentRoute.value.fullPath).toBe('/login?redirect=/analyses/new&joined=1'),
    )
    expect(useAuthStore().isLoggedIn).toBe(false)
  })

  it('WP-13b AC1 비밀번호 칸 옆 보기 버튼으로 입력을 글자로 보였다 가린다 (U17)', async () => {
    const { wrapper } = await mountAt(SignupView, '/signup')
    const field = wrapper.find('[data-field="password"]')
    const toggle = () => field.find('button[data-action="toggle-password"]')

    expect(field.find('input[name="password"]').attributes('type')).toBe('password')
    expect(field.find('input[name="password"]').attributes('autocomplete')).toBe('new-password')
    await toggle().trigger('click')
    expect(field.find('input[name="password"]').attributes('type')).toBe('text')
    expect(toggle().attributes('aria-pressed')).toBe('true')
    expect(toggle().attributes('aria-label')).toBe('비밀번호 숨기기')
    // FormField 힌트가 입력에 연결된다
    const describedBy = field.find('input[name="password"]').attributes('aria-describedby')
    expect(field.find(`#${describedBy}`).text()).toContain('8~64자')
  })

  it('AC7 로그인 화면 링크가 있다', async () => {
    const { wrapper } = await mountAt(SignupView, '/signup')
    expect(wrapper.find('a[href="/login"]').exists()).toBe(true)
  })
})

describe('SignupView (WP-3 AC8 초대 코드·동의)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  async function mountWith(options) {
    if (options instanceof Error) authApi.fetchSignupOptions.mockRejectedValue(options)
    else authApi.fetchSignupOptions.mockResolvedValue(options)
    return mountAt(SignupView, '/signup')
  }

  it('AC8 초대 코드가 필요하면 코드 칸을 보이고 동의 둘 다 켜야 가입 버튼이 눌린다', async () => {
    const { wrapper } = await mountWith({ inviteRequired: true, termsVersion: TERMS_VERSION })
    const button = () => wrapper.find('button[type="submit"]')
    await fill(wrapper, VALID)
    await toLast(wrapper)

    expect(wrapper.find('input[name="inviteCode"]').exists()).toBe(true)
    // AU-1 AC64: 초대 코드 칸 설명은 랜딩 안내와 같은 말
    expect(wrapper.get('[data-field="inviteCode"]').text()).toContain(
      '지금은 초대 코드로 가입해요. 코드는 팀장·강사에게 받아요.',
    )
    expect(button().attributes('disabled')).toBeDefined()
    await wrapper.find('input[name="agreeTerms"]').setValue(true)
    expect(button().attributes('disabled')).toBeDefined()
    await wrapper.find('input[name="ageOver14"]').setValue(true)
    expect(button().attributes('disabled')).toBeUndefined()

    const link = wrapper.find('[data-role="terms-link"]')
    expect(link.attributes('href')).toBe('/terms')
    expect(link.attributes('target')).toBe('_blank')
  })

  it('AC8 코드와 동의·고지 버전을 보내고 USER_004는 초대 코드 칸 아래에 보인다', async () => {
    authApi.signup.mockRejectedValue(
      apiError(400, {
        code: 'USER_004',
        message: '초대 코드가 올바르지 않거나 만료되었습니다.',
        details: { inviteCode: '초대 코드가 올바르지 않거나 만료되었습니다.' },
      }),
    )
    const { wrapper } = await mountWith({ inviteRequired: true, termsVersion: TERMS_VERSION })

    await fill(wrapper, VALID)
    await toLast(wrapper)
    await fill(wrapper, { inviteCode: ' k7qm-x4rt-9pwa ' })
    await consent(wrapper)
    await submit(wrapper)

    expect(authApi.signup).toHaveBeenCalledWith({
      ...VALID,
      level: 'BEGINNER',
      inviteCode: 'k7qm-x4rt-9pwa',
      ...CONSENT,
    })
    expect(wrapper.find('[data-field="inviteCode"] [data-error]').text()).toBe(
      '초대 코드가 올바르지 않거나 만료되었습니다.',
    )
    expect(authApi.login).not.toHaveBeenCalled()
  })

  it('AC8 코드가 필요한데 비어 있으면 요청하지 않는다', async () => {
    const { wrapper } = await mountWith({ inviteRequired: true, termsVersion: TERMS_VERSION })

    await fill(wrapper, VALID)
    await toLast(wrapper)
    await consent(wrapper)
    await submit(wrapper)

    expect(authApi.signup).not.toHaveBeenCalled()
    expect(wrapper.find('[data-field="inviteCode"] [data-error]').text()).toBe(
      '초대 코드를 입력하세요.',
    )
  })

  it('AC8 초대 코드가 필요 없으면 코드 칸을 숨긴다', async () => {
    const { wrapper } = await mountWith({ inviteRequired: false, termsVersion: TERMS_VERSION })
    expect(wrapper.find('input[name="inviteCode"]').exists()).toBe(false)
  })

  it('점검2 설정을 못 받으면 코드 칸 없이 다시 시도를 보이고, 다시 받으면 고지 버전과 함께 가입한다', async () => {
    const { wrapper } = await mountWith(new Error('Network Error'))
    await flushPromises()
    expect(wrapper.find('input[name="inviteCode"]').exists()).toBe(false)
    expect(wrapper.get('[data-error="signup-options"]').text()).toContain('불러오지 못했어요')

    authApi.fetchSignupOptions.mockResolvedValue({
      inviteRequired: false,
      termsVersion: TERMS_VERSION,
    })
    await wrapper.get('[data-action="retry-options"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-error="signup-options"]').exists()).toBe(false)

    authApi.signup.mockResolvedValue({ id: 1 })
    authApi.login.mockResolvedValue(SESSION)
    await fill(wrapper, VALID)
    await toLast(wrapper)
    await consent(wrapper)
    await submit(wrapper)
    expect(authApi.signup).toHaveBeenCalledWith(expect.objectContaining(CONSENT))
  })

  it('점검2 다시 시도를 누르지 않아도 제출할 때 설정을 다시 받고, 또 실패하면 버전 없이 보내지 않는다', async () => {
    const { wrapper } = await mountWith(new Error('Network Error'))
    await fill(wrapper, VALID)
    await toLast(wrapper)
    await consent(wrapper)
    await submit(wrapper)
    expect(authApi.fetchSignupOptions).toHaveBeenCalledTimes(2)
    expect(authApi.signup).not.toHaveBeenCalled()
    expect(wrapper.find('[data-error="signup-options"]').exists()).toBe(true)

    authApi.fetchSignupOptions.mockResolvedValue({
      inviteRequired: false,
      termsVersion: TERMS_VERSION,
    })
    authApi.signup.mockResolvedValue({ id: 1 })
    authApi.login.mockResolvedValue(SESSION)
    await submit(wrapper)
    expect(authApi.signup).toHaveBeenCalledWith(expect.objectContaining(CONSENT))
  })

  it('점검2 코드가 필요 없다고 했어도 서버가 초대 코드 오류를 주면 그때 코드 칸을 보인다', async () => {
    authApi.signup.mockRejectedValue(
      apiError(400, {
        code: 'USER_004',
        message: '초대 코드가 올바르지 않거나 만료되었습니다.',
        details: { inviteCode: '초대 코드가 올바르지 않거나 만료되었습니다.' },
      }),
    )
    const { wrapper } = await mountWith({ inviteRequired: false, termsVersion: TERMS_VERSION })
    await fill(wrapper, VALID)
    await toLast(wrapper)
    await consent(wrapper)
    await submit(wrapper)
    expect(wrapper.get('[data-field="inviteCode"] [data-error]').text()).toContain('초대 코드')
  })
})

describe('SignupView 물음길 모양 (NU-1h AC-H2)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    authApi.fetchSignupOptions.mockResolvedValue({ inviteRequired: true, termsVersion: '1' })
  })
  afterEach(restoreBrowserMocks)

  it('NU1h AC-H2 셸 없는 한 단(bare)이고 칸이 이메일→비밀번호→닉네임→초대 코드→동의 순서로 놓인다', async () => {
    expect(routes.find((r) => r.name === 'signup').meta.layout).toBe('bare')
    const { wrapper } = await mountAt(SignupView, '/signup')
    await flushPromises()

    expect(wrapper.find('main#main').exists()).toBe(true)
    expect(wrapper.find('a[href="#main"]').exists()).toBe(true)
    expect(wrapper.findAll('[data-step]').map((s) => s.attributes('data-step'))).toEqual([
      'email',
      'password',
      'nickname',
      'inviteCode',
      'consent',
    ])
    expect(wrapper.get('h1').text()).toBe('회원가입')
    // 그대로 둔 선택자
    expect(wrapper.find('[data-role="terms-link"]').exists()).toBe(true)
    await fill(wrapper, VALID)
    await toLast(wrapper)
    expect(wrapper.find('#signup-submit-missing[data-message="submit-missing"]').exists()).toBe(
      true,
    )
  })
})
