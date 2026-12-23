import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import MySettingsView from '@/views/MySettingsView.vue'
import * as usersApi from '@/api/users'
import { useAuthStore } from '@/stores/auth'
import { authGuard, routes } from '@/router'
import { apiError, mountAt } from './viewTestUtils'
import * as jobsApi from '@/api/jobs'
import * as careerApi from '@/api/career'
import { jobs } from '@/components/job/__tests__/fixtures'
import {
  REDUCED,
  mockIntersectionObserver,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/users')
vi.mock('@/api/jobs')
vi.mock('@/api/career')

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

async function mountSettings(path = '/me/settings') {
  usersApi.fetchMe.mockResolvedValue(ME)
  usersApi.fetchNotificationSettings.mockResolvedValue({ settings: [] })
  mounted = await mountAt(MySettingsView, path, {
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
    expect(wrapper.find('[data-message="profile-saved"]').text()).toBe('저장했어요.')
    expect(useAuthStore().user).toMatchObject({ nickname: '주니어개발자', level: 'JUNIOR' })
  })

  it('AC10 클라이언트 검증에 실패하면 요청하지 않고 필드 아래에 사유를 보여 준다', async () => {
    const { wrapper } = await mountSettings()

    await wrapper.find('input[name="nickname"]').setValue('!')
    await wrapper.find('textarea[name="bio"]').setValue('가'.repeat(301))
    await saveProfile(wrapper)

    expect(usersApi.updateMe).not.toHaveBeenCalled()
    expect(wrapper.find('[data-field="nickname"] [data-error]').text()).toBe(
      '닉네임은 2~20자의 한글·영문·숫자·_만 사용할 수 있어요.',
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
        message: '이미 사용 중인 정보가 있어요.',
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
    ).toContain('내 분석(업로드한 코드와 결과)은 모두 삭제돼요')
  })

  it('AC10 탈퇴 안내에 팀장인 팀이 어떻게 되는지 알린다 (#205, WP-3 AC14 위임으로 바뀜)', async () => {
    const { wrapper } = await mountSettings()

    expect(
      wrapper.find('form[data-form="withdraw"] [data-role="withdraw-notice"]').text(),
    ).toContain('팀장인 팀은 가장 먼저 가입한 팀원에게 넘어가고, 혼자인 팀은 삭제돼요.')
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
        message: '비밀번호가 올바르지 않아요.',
        details: { password: '비밀번호가 올바르지 않아요.' },
      }),
    )

    await withdrawWith(wrapper, 'wrong1234')

    expect(wrapper.find('[data-field="withdraw-password"] [data-error]').text()).toBe(
      '비밀번호가 올바르지 않아요.',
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
      '움직임 줄이기', // FR-1d AC43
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
      '팀장인 팀은 가장 먼저 가입한 팀원에게 넘어가고, 혼자인 팀은 삭제돼요',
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

describe('MySettingsView 희망 직무·채용 공고 (UX-7 AC81·AC82, WP-8 AC21 대체)', () => {
  const GOAL = {
    set: true,
    jobRole: 'DATA',
    jobRoleName: '데이터',
    ncsJob: 'DB',
    company: '왜이코드',
    postingText: 'SQL 경험',
    interviewDate: null,
    updatedAt: '2026-12-20T10:00:00',
  }

  beforeEach(() => {
    vi.resetAllMocks()
    jobsApi.fetchJobs.mockResolvedValue(jobs())
    careerApi.fetchCareerGoal.mockResolvedValue(GOAL)
  })

  const section = (wrapper) => wrapper.find('form[data-form="desired-job"]')

  it('UX-7 AC81 채용 직무명 5개를 라디오 행으로 보이고 지금 직무를 고른 상태로 시작한다', async () => {
    const { wrapper } = await mountSettings()

    const options = section(wrapper).findAll('[data-job-option]')
    expect(options.map((o) => o.find('strong').text())).toEqual([
      '백엔드',
      '프론트엔드',
      '풀스택',
      '데이터',
      '아직 모름',
    ])
    expect(section(wrapper).find('[data-job-option="DATA"] input').element.checked).toBe(true)
    expect(section(wrapper).find('input[name="company"]').element.value).toBe('왜이코드')
    expect(section(wrapper).find('textarea[name="postingText"]').element.value).toBe('SQL 경험')
    expect(section(wrapper).text()).not.toContain('APP_SW')
  })

  it('UX-7 AC82 공고 칸은 5,000자 상한과 글자 수를 보인다', async () => {
    const { wrapper } = await mountSettings()
    const area = section(wrapper).find('textarea[name="postingText"]')

    expect(area.attributes('maxlength')).toBe('5000')
    await area.setValue('가'.repeat(1234))
    expect(section(wrapper).find('[data-role="posting-count"]').text()).toBe('1,234 / 5,000자')
  })

  it('UX-7 AC81 AC82 저장 버튼 하나로 바뀐 직무·회사·공고를 PUT으로 보낸다 (빈 칸은 null)', async () => {
    const { wrapper } = await mountSettings()
    usersApi.updateMe.mockImplementation(async (body) => ({ ...ME, ...body }))
    careerApi.saveCareerGoal.mockResolvedValue({ ...GOAL, jobRole: 'BACKEND', company: null })

    expect(wrapper.find('[data-action="save-desired-job"]').exists()).toBe(false)
    await section(wrapper).find('[data-job-option="BACKEND"] input').setValue(true)
    await section(wrapper).find('input[name="company"]').setValue('  ')
    await wrapper.get('[data-action="save-settings"]').trigger('click')
    await flushPromises()

    expect(careerApi.saveCareerGoal).toHaveBeenCalledWith({
      jobRole: 'BACKEND',
      company: null,
      postingText: 'SQL 경험',
    })
    // 정보 수정은 그대로 닉네임·소개·수준만 보낸다 (희망 직무는 PATCH로 보내지 않는다)
    expect(usersApi.updateMe.mock.calls.map(([body]) => Object.keys(body).sort())).toEqual([
      ['bio', 'level', 'nickname'],
    ])
    expect(wrapper.find('[data-message="profile-saved"]').text()).toBe('저장했어요.')
  })

  it('UX-7 AC81 바꾸지 않았으면 직무 절은 저장하지 않는다', async () => {
    const { wrapper } = await mountSettings()
    usersApi.updateMe.mockImplementation(async (body) => ({ ...ME, ...body }))

    await wrapper.get('[data-action="save-settings"]').trigger('click')
    await flushPromises()

    expect(careerApi.saveCareerGoal).not.toHaveBeenCalled()
  })

  it('UX-7 AC81 직무를 고르지 않고 공고만 넣으면 직무를 고르라고 하고 저장하지 않는다', async () => {
    careerApi.fetchCareerGoal.mockResolvedValue({
      ...GOAL,
      set: false,
      jobRole: null,
      company: null,
      postingText: null,
    })
    const { wrapper } = await mountSettings()
    usersApi.updateMe.mockImplementation(async (body) => ({ ...ME, ...body }))

    await section(wrapper).find('textarea[name="postingText"]').setValue('Spring')
    await wrapper.get('[data-action="save-settings"]').trigger('click')
    await flushPromises()

    expect(careerApi.saveCareerGoal).not.toHaveBeenCalled()
    expect(section(wrapper).find('[data-error="jobRole"]').text()).toBe('희망 직무를 골라 주세요.')
    expect(wrapper.find('[data-message="profile-saved"]').exists()).toBe(false)
  })

  it('UX-7 AC82 저장이 실패하면 서버 message와 필드 사유를 보이고 "저장했어요"를 보이지 않는다', async () => {
    const { wrapper } = await mountSettings()
    usersApi.updateMe.mockImplementation(async (body) => ({ ...ME, ...body }))
    careerApi.saveCareerGoal.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: { company: '목표 회사는 100자 이하로 입력하세요.' },
      }),
    )

    await section(wrapper).find('input[name="company"]').setValue('다른 회사')
    await wrapper.get('[data-action="save-settings"]').trigger('click')
    await flushPromises()

    expect(section(wrapper).find('[role="alert"]').text()).toBe('입력값이 올바르지 않아요.')
    expect(section(wrapper).find('[data-field="company"]').text()).toContain('100자 이하')
    expect(wrapper.find('[data-message="profile-saved"]').exists()).toBe(false)
  })

  it('UX-7 AC82 "공고 지우기"는 DELETE로 회사·공고를 바로 지운다', async () => {
    const { wrapper } = await mountSettings()
    careerApi.clearCareerPosting.mockResolvedValue({ ...GOAL, company: null, postingText: null })
    // 점검11 지우기 전에 확인하고, 저장 전 직무 선택은 되돌리지 않는다
    const ask = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValue(true)
    const other = section(wrapper)
      .findAll('input[type="radio"]')
      .find((r) => !r.element.checked)
    await other.setValue(true)

    await section(wrapper).find('[data-action="clear-posting"]').trigger('click')
    await flushPromises()
    expect(ask).toHaveBeenCalledTimes(1)
    expect(careerApi.clearCareerPosting).not.toHaveBeenCalled()
    await section(wrapper).find('[data-action="clear-posting"]').trigger('click')
    await flushPromises()
    expect(other.element.checked).toBe(true)

    expect(careerApi.clearCareerPosting).toHaveBeenCalledTimes(1)
    expect(section(wrapper).find('textarea[name="postingText"]').element.value).toBe('')
    expect(section(wrapper).find('[data-message="desired-job-saved"]').text()).toBe(
      '공고를 지웠어요.',
    )
    expect(section(wrapper).find('[data-action="clear-posting"]').exists()).toBe(false)
  })

  it('UX-7 AC82 목표를 불러오지 못하면 이 절에만 에러와 다시 시도를 보인다', async () => {
    careerApi.fetchCareerGoal.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    const { wrapper } = await mountSettings()

    expect(section(wrapper).find('[role="alert"]').text()).toContain('서버 오류')
    expect(wrapper.find('form[data-form="profile"]').exists()).toBe(true)

    await section(wrapper).find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(section(wrapper).findAll('input[type="radio"]')).toHaveLength(5)
  })
})

// NU-1h 시안 Q-Settings-Admin "설정": 왼쪽 목차 + 설정 카드. 연출은 하나 — 목차 길 위를 미끄러지는 점(지금 절)
describe('MySettingsView 목차 (NU-1h AC-H3)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    jobsApi.fetchJobs.mockResolvedValue(jobs())
  })

  afterEach(restoreBrowserMocks)

  const toc = (wrapper) => wrapper.find('nav[aria-label="설정 목차"]')
  const dot = (wrapper) => wrapper.find('[data-role="toc-dot"]')

  it('NU1h AC-H3 목차와 절 이동 위치는 회원 셸 고정 헤더(56px) 아래에 온다 (Codex)', async () => {
    const { wrapper } = await mountSettings()

    expect(toc(wrapper).classes()).toContain('top-20')
    expect(toc(wrapper).classes()).not.toContain('top-6')
    for (const a of toc(wrapper).findAll('a')) {
      const id = a.attributes('href').slice(1)
      expect(wrapper.find(`[id="${id}"]`).classes()).toContain('scroll-mt-20')
    }
  })

  it('NU1h AC-H3 목차는 절 8개로 가는 링크이고 각 절 카드에 그 id가 있다 (보드 선택자 그대로)', async () => {
    const { wrapper } = await mountSettings()

    const links = toc(wrapper).findAll('a')
    expect(links.map((a) => a.text())).toEqual([
      '정보 수정',
      '희망 직무',
      '학습 목표',
      '비밀번호 변경',
      '로그인 기기',
      '알림',
      '움직임 줄이기',
      '회원 탈퇴',
    ])
    for (const a of links) {
      expect(document.getElementById(a.attributes('href').slice(1))).not.toBeNull()
    }
    expect(document.getElementById('notifications').dataset.section).toBe('notifications')
    for (const form of ['profile', 'desired-job', 'learning-goal', 'password', 'withdraw']) {
      expect(wrapper.find(`form[data-form="${form}"]`).exists()).toBe(true)
    }
    // AU-1 AC62: 정보 수정·희망 직무·학습 목표는 저장 버튼 하나(save-settings)
    for (const action of ['save-settings', 'logout-all', 'withdraw']) {
      expect(wrapper.find(`[data-action="${action}"]`).exists()).toBe(true)
    }
    // 처음에는 첫 절이 지금 절이고 점은 움직이지 않고 맨 위에 있다
    expect(links[0].attributes('aria-current')).toBe('true')
    expect(dot(wrapper).attributes('aria-hidden')).toBe('true')
    expect(dot(wrapper).attributes('style')).toContain('translateY(0px)')
  })

  it('NU1h AC-H3 목차를 누르면 그 절로 스크롤하고 점이 그 줄로 한 번 미끄러진다', async () => {
    mockMatchMedia({})
    const scrollIntoView = vi.fn()
    Element.prototype.scrollIntoView = scrollIntoView
    const { wrapper } = await mountSettings()

    await toc(wrapper).find('[data-toc="settings-password"]').trigger('click')

    expect(scrollIntoView).toHaveBeenCalledWith({ behavior: 'smooth', block: 'start' })
    expect(scrollIntoView.mock.contexts[0]).toBe(document.getElementById('settings-password'))
    expect(toc(wrapper).find('[data-toc="settings-password"]').attributes('aria-current')).toBe(
      'true',
    )
    const style = dot(wrapper).attributes('style')
    expect(style).toContain('translateY(156px)')
    expect(style).toContain('transform 0.45s')
    expect(style).not.toContain('infinite')
    delete Element.prototype.scrollIntoView
  })

  it('NU1h AC-H3 스크롤해 지금 절이 바뀌면 점이 따라간다', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    const { wrapper } = await mountSettings()
    const spy = observers.at(-1)

    spy.callback([{ target: document.getElementById('notifications'), isIntersecting: true }], spy)
    await nextTick()

    expect(toc(wrapper).find('[data-toc="notifications"]').attributes('aria-current')).toBe('true')
    expect(dot(wrapper).attributes('style')).toContain('translateY(260px)')
  })

  it('NU1h AC-H3 목차를 눌러 스크롤이 끝날 때까지는 IO가 앞 절을 골라도 점이 되돌아가지 않는다 (reviewer)', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    const hadScrollEnd = 'onscrollend' in window
    if (!hadScrollEnd) window.onscrollend = null
    try {
      const { wrapper } = await mountSettings()
      const spy = observers.at(-1)
      const current = (id) => toc(wrapper).find(`[data-toc="${id}"]`).attributes('aria-current')

      await toc(wrapper).find('[data-toc="settings-withdraw"]').trigger('click')
      spy.callback(
        [{ target: document.getElementById('settings-sessions'), isIntersecting: true }],
        spy,
      )
      await nextTick()
      expect(current('settings-withdraw')).toBe('true')

      // 스크롤이 끝나면 다시 스크롤을 따라간다
      window.dispatchEvent(new Event('scrollend'))
      spy.callback(
        [{ target: document.getElementById('settings-sessions'), isIntersecting: true }],
        spy,
      )
      await nextTick()
      expect(current('settings-sessions')).toBe('true')
    } finally {
      if (!hadScrollEnd) delete window.onscrollend
    }
  })

  it('NU1h AC-H3 scrollend가 없으면 짧은 시간 동안만 IO 갱신을 무시한다 (reviewer)', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    const hadScrollEnd = 'onscrollend' in window
    const saved = window.onscrollend
    if (hadScrollEnd) delete window.onscrollend
    const { wrapper } = await mountSettings()
    const spy = observers.at(-1)
    const current = (id) => toc(wrapper).find(`[data-toc="${id}"]`).attributes('aria-current')
    vi.useFakeTimers()
    try {
      await toc(wrapper).find('[data-toc="notifications"]').trigger('click')
      spy.callback([{ target: document.getElementById('settings-job'), isIntersecting: true }], spy)
      await nextTick()
      expect(current('notifications')).toBe('true')

      vi.advanceTimersByTime(1000)
      spy.callback([{ target: document.getElementById('settings-job'), isIntersecting: true }], spy)
      await nextTick()
      expect(current('settings-job')).toBe('true')
    } finally {
      vi.useRealTimers()
      if (hadScrollEnd) window.onscrollend = saved
    }
  })

  it('NU1h AC-H3 문서 바닥에 닿으면 마지막 절(회원 탈퇴)을 고른다 (reviewer)', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    const { wrapper } = await mountSettings()
    const spy = observers.at(-1)
    const doc = document.documentElement
    Object.defineProperty(doc, 'scrollHeight', { configurable: true, value: 2000 })
    const scrollY = window.scrollY
    window.scrollY = 1200
    const innerHeight = window.innerHeight
    window.innerHeight = 800
    try {
      spy.callback(
        [
          { target: document.getElementById('settings-sessions'), isIntersecting: true },
          { target: document.getElementById('notifications'), isIntersecting: true },
        ],
        spy,
      )
      await nextTick()
      expect(toc(wrapper).find('[data-toc="settings-withdraw"]').attributes('aria-current')).toBe(
        'true',
      )
      expect(dot(wrapper).attributes('style')).toContain('translateY(364px)')
    } finally {
      delete doc.scrollHeight
      window.scrollY = scrollY
      window.innerHeight = innerHeight
    }
  })

  it('NU1h AC-H3 설정 카드는 다크에서도 같은 값인 dark:bg-surface-raised 없이 bg-surface 하나만 쓴다 (reviewer)', async () => {
    const { wrapper } = await mountSettings()

    const ids = toc(wrapper)
      .findAll('a')
      .map((a) => a.attributes('href').slice(1))
    for (const id of ids) {
      const card = document.getElementById(id)
      expect({ id, raised: card.className.includes('dark:bg-surface-raised') }).toEqual({
        id,
        raised: false,
      })
      expect({ id, surface: card.classList.contains('bg-surface') }).toEqual({ id, surface: true })
    }
  })

  it('NU1h AC-H3 동작 줄이기면 점이 미끄러지지 않고 바로 옮겨 간다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountSettings()

    await toc(wrapper).find('[data-toc="settings-withdraw"]').trigger('click')

    const style = dot(wrapper).attributes('style')
    expect(style).toContain('translateY(364px)')
    expect(style).toContain('transition: none')
  })
})

describe('MySettingsView 절로 바로 가는 링크 (UX-17 AC39)', () => {
  let scrolled
  const original = Element.prototype.scrollIntoView
  beforeEach(() => {
    vi.resetAllMocks()
    scrolled = []
    Element.prototype.scrollIntoView = function () {
      scrolled.push(this.id)
    }
  })
  afterEach(() => {
    Element.prototype.scrollIntoView = original
  })

  it('UX-17 AC39 #notifications로 열면 내 정보를 불러온 뒤 알림 절로 가고, 주소의 절이 바뀌면 그 절로 간다', async () => {
    const { router } = await mountSettings('/me/settings#notifications')
    expect(scrolled).toEqual(['notifications'])

    await router.push('/me/settings#settings-job')
    await flushPromises()
    expect(scrolled).toEqual(['notifications', 'settings-job'])
  })

  it('UX-17 AC39 절이 없거나 모르는 절이면 움직이지 않는다', async () => {
    await mountSettings('/me/settings#nowhere')
    expect(scrolled).toEqual([])
  })
})
