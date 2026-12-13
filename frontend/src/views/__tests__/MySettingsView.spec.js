import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import MySettingsView from '@/views/MySettingsView.vue'
import * as usersApi from '@/api/users'
import { useAuthStore } from '@/stores/auth'
import { authGuard, routes } from '@/router'
import { apiError, mountAt } from './viewTestUtils'
import * as jobsApi from '@/api/jobs'
import { jobs } from '@/components/job/__tests__/fixtures'

vi.mock('@/api/users')
vi.mock('@/api/jobs')

const ME = {
  id: 1,
  email: 'user@example.com',
  nickname: '코딩초보',
  bio: '스프링 공부 중',
  level: 'BEGINNER',
  role: 'USER',
  createdAt: '2026-11-18T10:30:00+09:00',
}

const SERVER_ERROR = '서버에서 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.'

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'BEGINNER', role: 'USER' },
  })
}

let mounted

async function mountSettings() {
  usersApi.fetchMe.mockResolvedValue(ME)
  usersApi.fetchNotificationSettings.mockResolvedValue({ settings: [] })
  mounted = await mountAt(MySettingsView, '/me/settings', {
    beforeNavigate: login,
    attachTo: document.body,
  })
  await flushPromises()
  return mounted
}

afterEach(() => {
  mounted?.wrapper.unmount()
  mounted = null
  document.body.innerHTML = ''
})

const dialog = () => document.querySelector('[role="dialog"]')

/** WP-13b AC6: 탈퇴 폼을 내면 위험 확인창이 뜨고, "탈퇴하기"를 눌러야 요청한다. */
async function withdrawWith(wrapper, password = 'vibe1234') {
  await wrapper.find('input[name="withdraw-password"]').setValue(password)
  await wrapper.find('input[name="withdraw-confirm"]').setValue(true)
  await wrapper.find('form[data-form="withdraw"]').trigger('submit')
  await flushPromises()
  await nextTick()
  const confirm = [...dialog().querySelectorAll('button')].find(
    (b) => b.textContent.trim() === '탈퇴하기',
  )
  confirm.click()
  await flushPromises()
  await nextTick()
}

async function saveProfile(wrapper) {
  await wrapper.find('form[data-form="profile"]').trigger('submit')
  await flushPromises()
}

describe('MySettingsView (F-03 AC10)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC10 로그인하지 않았으면 인증 가드가 로그인 화면으로 보낸다', () => {
    // 테스트 라우터에는 가드가 붙지 않으므로 라우트 meta와 authGuard를 직접 확인한다
    const route = routes.find((r) => r.path === '/me/settings')
    const to = { meta: route.meta, fullPath: '/me/settings' }

    expect(authGuard(to, { isLoggedIn: false })).toEqual({
      name: 'login',
      query: { redirect: '/me/settings' },
    })
    expect(authGuard(to, { isLoggedIn: true })).toBe(true)
  })

  it('AC10 내 정보로 폼을 채운다', async () => {
    const { wrapper } = await mountSettings()

    expect(wrapper.find('input[name="email"]').element.value).toBe('user@example.com')
    expect(wrapper.find('input[name="email"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('input[name="nickname"]').element.value).toBe('코딩초보')
    expect(wrapper.find('textarea[name="bio"]').element.value).toBe('스프링 공부 중')
    expect(wrapper.find('input[name="level"][value="BEGINNER"]').element.checked).toBe(true)
  })

  it('AC10 저장하면 수정 API를 부르고 성공 문구를 보여 주며 store의 닉네임·수준을 갱신한다', async () => {
    const { wrapper } = await mountSettings()
    usersApi.updateMe.mockResolvedValue({
      ...ME,
      nickname: '주니어개발자',
      bio: null,
      level: 'JUNIOR',
    })

    await wrapper.find('input[name="nickname"]').setValue('주니어개발자')
    await wrapper.find('textarea[name="bio"]').setValue('')
    await wrapper.find('input[name="level"][value="JUNIOR"]').setValue(true)
    await saveProfile(wrapper)

    expect(usersApi.updateMe).toHaveBeenCalledWith({
      nickname: '주니어개발자',
      bio: '',
      level: 'JUNIOR',
    })
    expect(wrapper.find('[data-message="profile-saved"]').text()).toBe('저장했습니다.')
    expect(useAuthStore().user).toMatchObject({ nickname: '주니어개발자', level: 'JUNIOR' })
  })

  it('AC10 클라이언트 검증에 실패하면 요청하지 않고 필드 아래에 사유를 보여 준다', async () => {
    const { wrapper } = await mountSettings()

    await wrapper.find('input[name="nickname"]').setValue('!')
    await wrapper.find('textarea[name="bio"]').setValue('가'.repeat(301))
    await saveProfile(wrapper)

    expect(usersApi.updateMe).not.toHaveBeenCalled()
    expect(wrapper.find('[data-field="nickname"] [data-error]').text()).toBe(
      '닉네임은 2~20자의 한글·영문·숫자·_만 사용할 수 있습니다.',
    )
    expect(wrapper.find('[data-field="bio"] [data-error]').text()).toBe(
      '소개는 300자 이하로 입력하세요.',
    )
  })

  it('AC10 서버의 USER_409 details를 닉네임 아래에 보여 주고 store는 그대로 둔다', async () => {
    const { wrapper } = await mountSettings()
    usersApi.updateMe.mockRejectedValue(
      apiError(409, {
        code: 'USER_409',
        message: '이미 사용 중인 정보가 있습니다.',
        details: { nickname: '이미 사용 중인 닉네임입니다.' },
      }),
    )

    await wrapper.find('input[name="nickname"]').setValue('Coder')
    await saveProfile(wrapper)

    expect(wrapper.find('[data-field="nickname"] [data-error]').text()).toBe(
      '이미 사용 중인 닉네임입니다.',
    )
    expect(useAuthStore().user.nickname).toBe('코딩초보')
  })

  it('AC10 탈퇴 버튼은 비밀번호와 확인 체크가 모두 있어야 활성화된다', async () => {
    const { wrapper } = await mountSettings()
    const button = () => wrapper.find('button[data-action="withdraw"]')

    expect(button().attributes('disabled')).toBeDefined()
    await wrapper.find('input[name="withdraw-password"]').setValue('vibe1234')
    expect(button().attributes('disabled')).toBeDefined()
    await wrapper.find('input[name="withdraw-confirm"]').setValue(true)
    expect(button().attributes('disabled')).toBeUndefined()
  })

  it('AC10 탈퇴 안내에 내 분석이 삭제된다는 것을 알린다 (#91)', async () => {
    const { wrapper } = await mountSettings()

    expect(
      wrapper.find('form[data-form="withdraw"] [data-role="withdraw-notice"]').text(),
    ).toContain('내 분석(업로드한 코드와 결과)은 모두 삭제됩니다')
  })

  it('AC10 탈퇴 안내에 팀장인 팀이 어떻게 되는지 알린다 (#205, WP-3 AC14 위임으로 바뀜)', async () => {
    const { wrapper } = await mountSettings()

    expect(
      wrapper.find('form[data-form="withdraw"] [data-role="withdraw-notice"]').text(),
    ).toContain('팀장인 팀은 가장 먼저 가입한 팀원에게 넘어가고, 혼자인 팀은 삭제됩니다.')
  })

  it('AC10 탈퇴에 성공하면 logout 호출 없이 세션만 비우고 홈으로 이동한다', async () => {
    const { wrapper, router } = await mountSettings()
    usersApi.withdraw.mockResolvedValue()
    // 서버가 이미 쿠키·토큰을 폐기했으므로 /auth/logout을 다시 부르지 않는다 (spec 5절)
    const logout = vi.spyOn(useAuthStore(), 'logout')

    await withdrawWith(wrapper)

    expect(usersApi.withdraw).toHaveBeenCalledWith('vibe1234')
    expect(logout).not.toHaveBeenCalled()
    expect(useAuthStore().isLoggedIn).toBe(false)
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/'))
  })

  it('UC-9 AC14 내 정보를 불러오지 못하면 "다시 시도"로 다시 불러 폼을 띄운다', async () => {
    usersApi.fetchMe.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: SERVER_ERROR }),
    )
    usersApi.fetchMe.mockResolvedValue(ME)
    usersApi.fetchNotificationSettings.mockResolvedValue({ settings: [] })
    mounted = await mountAt(MySettingsView, '/me/settings', { beforeNavigate: login })
    const { wrapper } = mounted
    await flushPromises()
    expect(wrapper.find('form').exists()).toBe(false)

    await wrapper.find('[data-action="retry-load"]').trigger('click')
    await flushPromises()
    expect(usersApi.fetchMe).toHaveBeenCalledTimes(2)
    expect(wrapper.find('form[data-form="profile"]').exists()).toBe(true)
  })

  it('AC10 내 정보를 불러오지 못하면 서버 메시지를 보여 주고 폼을 띄우지 않는다', async () => {
    usersApi.fetchMe.mockRejectedValue(apiError(500, { code: 'COMMON_500', message: SERVER_ERROR }))
    mounted = await mountAt(MySettingsView, '/me/settings', { beforeNavigate: login })
    const { wrapper } = mounted
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe(SERVER_ERROR)
    expect(wrapper.find('form').exists()).toBe(false)
  })

  it('AC10 저장·탈퇴에서 details가 없는 에러는 각 폼 위에 서버 메시지로 보여 준다', async () => {
    const { wrapper } = await mountSettings()
    usersApi.updateMe.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: SERVER_ERROR }),
    )
    usersApi.withdraw.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: SERVER_ERROR }),
    )

    await saveProfile(wrapper)
    await withdrawWith(wrapper)

    expect(wrapper.find('form[data-form="profile"] [role="alert"]').text()).toBe(SERVER_ERROR)
    expect(wrapper.find('form[data-form="withdraw"] [role="alert"]').text()).toBe(SERVER_ERROR)
    expect(useAuthStore().isLoggedIn).toBe(true)
  })

  it('AC10 비밀번호가 틀리면(USER_001) 비밀번호 아래에 보여 주고 로그인을 유지한다', async () => {
    const { wrapper, router } = await mountSettings()
    usersApi.withdraw.mockRejectedValue(
      apiError(400, {
        code: 'USER_001',
        message: '비밀번호가 올바르지 않습니다.',
        details: { password: '비밀번호가 올바르지 않습니다.' },
      }),
    )

    await withdrawWith(wrapper, 'wrong1234')

    expect(wrapper.find('[data-field="withdraw-password"] [data-error]').text()).toBe(
      '비밀번호가 올바르지 않습니다.',
    )
    expect(useAuthStore().isLoggedIn).toBe(true)
    expect(router.currentRoute.value.path).toBe('/me/settings')
  })
})

describe('MySettingsView 절 구성·탈퇴 확인창 (WP-13b AC6)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC6 프로필 → 비밀번호 변경 → 로그인 기기 → 알림 → 탈퇴 순 절이고 제목은 h2다', async () => {
    const { wrapper } = await mountSettings()

    expect(wrapper.findAll('h2').map((h) => h.text())).toEqual([
      '정보 수정',
      '희망 직무',
      '학습 목표', // WP-7 AC25
      '비밀번호 변경',
      '로그인 기기',
      '알림',
      '회원 탈퇴',
    ])
  })

  it('AC6 탈퇴는 위험 확인창으로 묻고 팀장 위임 안내가 있으며, 취소하면 요청하지 않는다', async () => {
    const { wrapper } = await mountSettings()

    await wrapper.find('input[name="withdraw-password"]').setValue('vibe1234')
    await wrapper.find('input[name="withdraw-confirm"]').setValue(true)
    await wrapper.find('form[data-form="withdraw"]').trigger('submit')
    await flushPromises()
    await nextTick()

    expect(usersApi.withdraw).not.toHaveBeenCalled()
    expect(dialog().textContent).toContain(
      '팀장인 팀은 가장 먼저 가입한 팀원에게 넘어가고, 혼자인 팀은 삭제됩니다',
    )
    expect(document.activeElement.textContent.trim()).toBe('취소')

    const cancel = [...dialog().querySelectorAll('button')].find(
      (b) => b.textContent.trim() === '취소',
    )
    cancel.click()
    await flushPromises()
    await nextTick()

    expect(dialog()).toBeNull()
    expect(usersApi.withdraw).not.toHaveBeenCalled()
  })
})

describe('MySettingsView 희망 직무 (WP-8 AC21)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    jobsApi.fetchJobs.mockResolvedValue(jobs())
  })

  const section = (wrapper) => wrapper.find('form[data-form="desired-job"]')

  it('AC21 6개 직무 + "정하지 않음"을 라디오 행으로 보이고 지금 희망 직무를 고른 상태로 시작한다', async () => {
    usersApi.fetchMe.mockResolvedValue({ ...ME, desiredJob: 'DB' })
    const { wrapper } = await mountAt(MySettingsView, '/me/settings', { beforeNavigate: login })
    await flushPromises()

    const radios = section(wrapper).findAll('input[type="radio"]')
    expect(radios).toHaveLength(7)
    expect(section(wrapper).find('[data-job-option="DB"] input').element.checked).toBe(true)
    expect(section(wrapper).find('[data-job-option="DB"]').text()).toContain(
      'DB엔지니어링 한 줄 설명',
    )
  })

  it('AC21 고르고 저장하면 desiredJob만 PATCH로 보내고, "정하지 않음"은 ""로 지운다', async () => {
    const { wrapper } = await mountSettings()
    usersApi.updateMe.mockResolvedValueOnce({ ...ME, desiredJob: 'UI_UX' })

    await section(wrapper).find('[data-job-option="UI_UX"] input').setValue(true)
    await section(wrapper).trigger('submit')
    await flushPromises()

    expect(usersApi.updateMe).toHaveBeenCalledWith({ desiredJob: 'UI_UX' })
    expect(section(wrapper).find('[data-message="desired-job-saved"]').exists()).toBe(true)

    usersApi.updateMe.mockResolvedValueOnce({ ...ME, desiredJob: null })
    await section(wrapper).find('[data-job-option=""] input').setValue(true)
    await section(wrapper).trigger('submit')
    await flushPromises()

    expect(usersApi.updateMe).toHaveBeenLastCalledWith({ desiredJob: '' })
  })

  it('AC21 저장이 실패하면 서버 message를 보여 준다', async () => {
    const { wrapper } = await mountSettings()
    usersApi.updateMe.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않습니다.',
        details: {
          desiredJob: '희망 직무는 APP_SW·DB·SECURITY·UI_UX·ARCHITECTURE·TEST 중 하나예요.',
        },
      }),
    )

    await section(wrapper).find('[data-job-option="DB"] input').setValue(true)
    await section(wrapper).trigger('submit')
    await flushPromises()

    expect(section(wrapper).find('[role="alert"]').text()).toBe('입력값이 올바르지 않습니다.')
  })

  it('AC21 정보 수정 저장은 그대로 닉네임·소개·수준만 보낸다', async () => {
    const { wrapper } = await mountSettings()
    usersApi.updateMe.mockResolvedValue({ ...ME, desiredJob: null })

    await section(wrapper).find('[data-job-option="DB"] input').setValue(true)
    await saveProfile(wrapper)

    expect(usersApi.updateMe).toHaveBeenCalledWith({
      nickname: ME.nickname,
      bio: ME.bio,
      level: ME.level,
    })
  })

  it('AC21 직무 목록을 불러오지 못하면 이 절에만 에러와 다시 시도를 보인다', async () => {
    jobsApi.fetchJobs.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    const { wrapper } = await mountSettings()

    expect(section(wrapper).find('[role="alert"]').text()).toContain('서버 오류')
    expect(wrapper.find('form[data-form="profile"]').exists()).toBe(true)

    await section(wrapper).find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(section(wrapper).findAll('input[type="radio"]')).toHaveLength(7)
  })
})
