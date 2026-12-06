import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PasswordChangeSection from '@/components/settings/PasswordChangeSection.vue'
import * as authApi from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/auth')

const NEW_SESSION = {
  accessToken: 'access-2',
  expiresIn: 1800,
  user: { id: 1, nickname: '코딩초보', level: 'BEGINNER', role: 'USER' },
}

function mountSection() {
  const pinia = createPinia()
  setActivePinia(pinia)
  useAuthStore().setSession({ accessToken: 'access-1', user: NEW_SESSION.user })
  return mount(PasswordChangeSection, { global: { plugins: [pinia] } })
}

async function fillAndSubmit(wrapper, { current = 'vibe1234', next = 'newpass99', confirm } = {}) {
  await wrapper.find('input[name="currentPassword"]').setValue(current)
  await wrapper.find('input[name="newPassword"]').setValue(next)
  await wrapper.find('input[name="newPasswordConfirm"]').setValue(confirm ?? next)
  await wrapper.find('form[data-form="password"]').trigger('submit')
  await flushPromises()
}

const fieldError = (wrapper, field) => wrapper.find(`[data-field="${field}"] [data-error]`)
const value = (wrapper, name) => wrapper.find(`input[name="${name}"]`).element.value

describe('PasswordChangeSection (WP-13b AC2·AC3)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC2 세 칸 모두 보기 버튼이 있고 절 제목은 h2다', () => {
    const wrapper = mountSection()

    expect(wrapper.find('h2').text()).toBe('비밀번호 변경')
    for (const name of ['currentPassword', 'newPassword', 'newPasswordConfirm']) {
      const input = wrapper.find(`input[name="${name}"]`)
      expect(input.attributes('type')).toBe('password')
      expect(
        input.element.parentElement.querySelector('[data-action="toggle-password"]'),
      ).not.toBeNull()
    }
    expect(wrapper.find('input[name="currentPassword"]').attributes('autocomplete')).toBe(
      'current-password',
    )
    expect(wrapper.find('input[name="newPassword"]').attributes('autocomplete')).toBe(
      'new-password',
    )
  })

  it('AC2 확인 칸이 다르거나 새 비밀번호가 규칙에 맞지 않으면 요청하지 않고 칸 아래에 사유를 보인다', async () => {
    const wrapper = mountSection()

    await fillAndSubmit(wrapper, { next: 'newpass99', confirm: 'newpass98' })
    expect(authApi.changePassword).not.toHaveBeenCalled()
    expect(fieldError(wrapper, 'newPasswordConfirm').text()).toBe('새 비밀번호가 서로 달라요.')

    await fillAndSubmit(wrapper, { next: 'short' })
    expect(authApi.changePassword).not.toHaveBeenCalled()
    expect(fieldError(wrapper, 'newPassword').text()).toBe(
      '비밀번호는 8~64자의 영문·숫자·특수문자이며 영문과 숫자를 모두 포함해야 합니다.',
    )

    await fillAndSubmit(wrapper, { current: '' })
    expect(authApi.changePassword).not.toHaveBeenCalled()
    expect(fieldError(wrapper, 'currentPassword').text()).toBe('현재 비밀번호를 입력하세요.')
  })

  it('AC2 성공하면 새 세션을 store에 넣고 칸을 비우고 다른 기기 로그아웃을 알린다', async () => {
    authApi.changePassword.mockResolvedValue(NEW_SESSION)
    const wrapper = mountSection()

    await fillAndSubmit(wrapper)

    expect(authApi.changePassword).toHaveBeenCalledWith({
      currentPassword: 'vibe1234',
      newPassword: 'newpass99',
    })
    expect(useAuthStore().accessToken).toBe('access-2')
    for (const name of ['currentPassword', 'newPassword', 'newPasswordConfirm']) {
      expect(value(wrapper, name)).toBe('')
    }
    const status = wrapper.find('[data-message="password-changed"]')
    expect(status.attributes('aria-live')).toBe('polite')
    expect(status.text()).toBe('비밀번호를 바꿨어요. 다른 기기는 로그아웃됐어요')
  })

  it('AC3 USER_001은 현재 비밀번호 칸 아래에 보이고 현재 비밀번호만 비운다', async () => {
    authApi.changePassword.mockRejectedValue(
      apiError(400, {
        code: 'USER_001',
        message: '비밀번호가 올바르지 않습니다.',
        details: { currentPassword: '현재 비밀번호가 올바르지 않습니다.' },
      }),
    )
    const wrapper = mountSection()

    await fillAndSubmit(wrapper)

    expect(fieldError(wrapper, 'currentPassword').text()).toBe('현재 비밀번호가 올바르지 않습니다.')
    expect(value(wrapper, 'currentPassword')).toBe('')
    expect(value(wrapper, 'newPassword')).toBe('newpass99')
    expect(value(wrapper, 'newPasswordConfirm')).toBe('newpass99')
    expect(useAuthStore().accessToken).toBe('access-1')
    expect(wrapper.find('[data-message="password-changed"]').text()).toBe('')
  })

  it('AC3 COMMON_400은 새 비밀번호 칸 아래에 보인다 (현재와 같음 포함)', async () => {
    authApi.changePassword.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않습니다.',
        details: { newPassword: '새 비밀번호가 현재 비밀번호와 같습니다.' },
      }),
    )
    const wrapper = mountSection()

    await fillAndSubmit(wrapper)

    expect(fieldError(wrapper, 'newPassword').text()).toBe(
      '새 비밀번호가 현재 비밀번호와 같습니다.',
    )
    expect(value(wrapper, 'newPassword')).toBe('newpass99')
  })

  it.each([
    [403, 'USER_005', '시연 계정은 비밀번호를 바꿀 수 없어요'],
    [429, 'COMMON_429', '잠시 뒤 다시 시도해 주세요 (10분에 5번까지)'],
    [500, 'COMMON_500', '서버 오류'],
  ])('AC3 %s %s는 절 위에 알린다', async (status, code, text) => {
    authApi.changePassword.mockRejectedValue(apiError(status, { code, message: '서버 오류' }))
    const wrapper = mountSection()

    await fillAndSubmit(wrapper)

    expect(wrapper.find('form[data-form="password"] [role="alert"]').text()).toBe(text)
    expect(value(wrapper, 'newPassword')).toBe('newpass99')
  })
})
