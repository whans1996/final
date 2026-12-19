import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import SignupView from '@/views/SignupView.vue'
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

const VALID = { email: 'user@example.com', password: 'vibe1234', nickname: '코딩초보' }
const SESSION = {
  accessToken: 'access-1',
  expiresIn: 1800,
  user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
}

async function chooseLevel(wrapper, level) {
  await wrapper.find(`input[name="level"][value="${level}"]`).setValue(true)
}

const TERMS_VERSION = '2026-12-07'
const CONSENT = { agreeTerms: true, ageOver14: true, termsVersion: TERMS_VERSION }

/** WP-3 AC8: 이용 안내 동의·만 14세 확인을 켠다. */
async function consent(wrapper) {
  await wrapper.find('input[name="agreeTerms"]').setValue(true)
  await wrapper.find('input[name="ageOver14"]').setValue(true)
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

  it('AC7 수준 3가지를 고를 수 있다', async () => {
    const { wrapper } = await mountAt(SignupView, '/signup')
    const values = wrapper.findAll('input[name="level"]').map((r) => r.element.value)
    expect(values).toEqual(['BEGINNER', 'JUNIOR', 'SENIOR'])
  })

  it('UC-9 AC11 동의가 빠지면 버튼 아래에 빠진 것을 한 줄로 적고 버튼이 그 줄을 가리킨다', async () => {
    const { wrapper } = await mountAt(SignupView, '/signup')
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

  it('AC7 클라이언트 검증에 실패하면 요청하지 않고 필드 아래에 사유를 보여 준다', async () => {
    const { wrapper } = await mountAt(SignupView, '/signup')

    await fill(wrapper, { email: 'not-an-email', password: 'short', nickname: '!' })
    await consent(wrapper)
    await submit(wrapper)

    expect(authApi.signup).not.toHaveBeenCalled()
    expect(wrapper.find('[data-field="email"] [data-error]').text()).toBe(
      '올바른 이메일 형식이 아니에요.',
    )
    expect(wrapper.find('[data-field="password"] [data-error]').text()).toBe(
      '비밀번호는 8~64자의 영문·숫자·특수문자이며 영문과 숫자를 모두 포함해야 해요.',
    )
    expect(wrapper.find('[data-field="nickname"] [data-error]').text()).toBe(
      '닉네임은 2~20자의 한글·영문·숫자·_만 사용할 수 있어요.',
    )
    expect(wrapper.find('[data-error="level"]').text()).toBe('학습 수준을 선택하세요.')
  })

  it('AC7 성공하면 같은 자격 증명으로 로그인하고 redirect 주소로 이동한다', async () => {
    authApi.signup.mockResolvedValue({ id: 1 })
    authApi.login.mockResolvedValue(SESSION)
    const { wrapper, router } = await mountAt(SignupView, '/signup?redirect=/analyses/new')

    await fill(wrapper, VALID)
    await chooseLevel(wrapper, 'JUNIOR')
    await consent(wrapper)
    await submit(wrapper)

    expect(authApi.signup).toHaveBeenCalledWith({
      ...VALID,
      level: 'JUNIOR',
      inviteCode: undefined,
      ...CONSENT,
    })
    expect(authApi.login).toHaveBeenCalledWith({ email: VALID.email, password: VALID.password })
    expect(useAuthStore().isLoggedIn).toBe(true)
    await vi.waitFor(() => expect(router.currentRoute.value.fullPath).toBe('/analyses/new'))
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
    await chooseLevel(wrapper, 'BEGINNER')
    await consent(wrapper)
    await submit(wrapper)

    expect(wrapper.find('[data-field="email"] [data-error]').text()).toBe(
      '이미 사용 중인 이메일이에요.',
    )
    expect(authApi.login).not.toHaveBeenCalled()
    expect(router.currentRoute.value.path).toBe('/signup')
  })

  it('AC7 details가 없는 에러는 폼 위에 메시지로 보여 준다', async () => {
    authApi.signup.mockRejectedValue(new Error('Network Error'))
    const { wrapper } = await mountAt(SignupView, '/signup')

    await fill(wrapper, VALID)
    await chooseLevel(wrapper, 'SENIOR')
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
    await chooseLevel(wrapper, 'JUNIOR')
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

    await fill(wrapper, { ...VALID, inviteCode: ' k7qm-x4rt-9pwa ' })
    await chooseLevel(wrapper, 'BEGINNER')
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
    await chooseLevel(wrapper, 'BEGINNER')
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

  it('AC8 설정을 못 받으면 코드 칸을 보이고, 버전 없이 보내 서버가 알린 고지 변경을 보인다', async () => {
    authApi.signup.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '요청 값이 올바르지 않아요.',
        details: { termsVersion: '고지가 바뀌었습니다. 새로고침 후 다시 확인해 주세요.' },
      }),
    )
    const { wrapper } = await mountWith(new Error('Network Error'))

    expect(wrapper.find('input[name="inviteCode"]').exists()).toBe(true)
    await fill(wrapper, { ...VALID, inviteCode: 'K7QM-X4RT-9PWA' })
    await chooseLevel(wrapper, 'BEGINNER')
    await consent(wrapper)
    await submit(wrapper)

    expect(authApi.signup).toHaveBeenCalledWith(expect.objectContaining({ termsVersion: null }))
    expect(wrapper.find('[data-error="termsVersion"]').text()).toBe(
      '고지가 바뀌었습니다. 새로고침 후 다시 확인해 주세요.',
    )
  })
})

describe('SignupView 물음길 모양 (NU-1h AC-H2)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    authApi.fetchSignupOptions.mockResolvedValue({ inviteRequired: true, termsVersion: '1' })
  })
  afterEach(restoreBrowserMocks)

  const states = (wrapper) =>
    wrapper.findAll('[data-step]').map((s) => s.attributes('data-step-state'))
  const fills = (wrapper) =>
    wrapper.findAll('[data-role="step-fill"]').map((f) => f.classes('scale-y-100'))

  it('NU1h AC-H2 셸 없는 2단(bare)이고 칸이 초대 코드→이메일→비밀번호→닉네임→수준→동의 길 위에 놓인다', async () => {
    expect(routes.find((r) => r.name === 'signup').meta.layout).toBe('bare')
    const { wrapper } = await mountAt(SignupView, '/signup')
    await flushPromises()

    expect(wrapper.find('main#main').exists()).toBe(true)
    expect(wrapper.find('a[href="#main"]').exists()).toBe(true)
    expect(wrapper.findAll('[data-step]').map((s) => s.attributes('data-step'))).toEqual([
      'inviteCode',
      'email',
      'password',
      'nickname',
      'level',
      'consent',
    ])
    // 마지막 칸 아래에는 잇는 선이 없다. 점·선은 장식
    expect(wrapper.findAll('[data-role="step-fill"]')).toHaveLength(5)
    wrapper
      .findAll('[data-role="step-dot"]')
      .forEach((dot) => expect(dot.attributes('aria-hidden')).toBe('true'))
    expect(wrapper.findAll('[data-role="signup-flow"] li')).toHaveLength(4)
    // 그대로 둔 선택자
    expect(wrapper.find('[data-role="terms-link"]').exists()).toBe(true)
    expect(wrapper.find('#signup-submit-missing[data-message="submit-missing"]').exists()).toBe(
      true,
    )
  })

  it('NU1h AC-H2 연출: 칸에 포커스하면 그 칸까지 길이 따라 내려간다 (지나온 칸은 채움, 지금 칸은 current)', async () => {
    mockMatchMedia({})
    const { wrapper } = await mountAt(SignupView, '/signup')
    await flushPromises()

    expect(states(wrapper)).toEqual(['current', 'todo', 'todo', 'todo', 'todo', 'todo'])
    expect(fills(wrapper)).toEqual([false, false, false, false, false])

    await wrapper.find('input[name="password"]').trigger('focusin')
    expect(states(wrapper)).toEqual(['done', 'done', 'current', 'todo', 'todo', 'todo'])
    expect(fills(wrapper)).toEqual([true, true, false, false, false])
    expect(wrapper.find('[data-role="step-fill"]').classes()).toContain('transition-transform')

    await wrapper.find('input[name="agreeTerms"]').trigger('focusin')
    expect(states(wrapper)).toEqual(['done', 'done', 'done', 'done', 'done', 'current'])
  })

  it('NU1h AC-H2 동작 줄이기면 길이 움직이지 않고 끝 상태로 바로 바뀐다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountAt(SignupView, '/signup')
    await flushPromises()

    await wrapper.find('input[name="nickname"]').trigger('focusin')
    expect(fills(wrapper)).toEqual([true, true, true, false, false])
    wrapper
      .findAll('[data-role="step-fill"]')
      .forEach((f) => expect(f.classes()).not.toContain('transition-transform'))
  })
})
