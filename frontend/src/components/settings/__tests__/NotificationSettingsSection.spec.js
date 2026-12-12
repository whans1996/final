import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import NotificationSettingsSection from '@/components/settings/NotificationSettingsSection.vue'
import * as usersApi from '@/api/users'
import { apiError, deferred } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/users')

const SETTINGS = {
  settings: [
    { type: 'COMMENT', enabled: true },
    { type: 'REPLY', enabled: true },
    { type: 'FOLLOW', enabled: false },
    { type: 'CHALLENGE_COMPLETE', enabled: true },
    { type: 'SOMETHING_NEW', enabled: true },
  ],
}

const A_TYPES = [
  ['ANALYSIS_DONE', '분석 완료'],
  ['ANALYSIS_FAILED', '분석 실패'],
  ['REVIEW_DUE', '오늘 복습할 카드'],
  ['WEEKLY_SUMMARY', '주간 학습 요약'],
  ['TEAM_ANALYSIS_SHARED', '팀 분석 공유'],
  ['TEAM_CHALLENGE_CREATED', '새 팀 목표'],
  ['TEAM_MEMBER_JOINED', '새 팀원'],
  ['TEAM_MEMBER_REMOVED', '팀에서 내보냄'],
  ['TEAM_OWNER_CHANGED', '팀장 넘김'],
]

async function mountSection() {
  const wrapper = mount(NotificationSettingsSection)
  await flushPromises()
  return wrapper
}

const toggle = (wrapper, type) => wrapper.find(`[data-setting="${type}"] input[role="switch"]`)

describe('NotificationSettingsSection (WP-13b AC5)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC5 종류마다 한국어 라벨과 스위치를 보이고 모르는 종류는 "기타 알림"이다', async () => {
    usersApi.fetchNotificationSettings.mockResolvedValue(SETTINGS)
    const wrapper = await mountSection()

    expect(wrapper.find('h2').text()).toBe('알림')
    expect(wrapper.attributes('id')).toBe('notifications')
    const labels = wrapper.findAll('[data-setting]').map((row) => row.find('label').text())
    expect(labels).toEqual([
      '내 글에 댓글',
      '내 댓글에 답글',
      '새 팔로워',
      '챌린지 달성',
      '기타 알림',
    ])
    expect(toggle(wrapper, 'COMMENT').attributes('aria-checked')).toBe('true')
    expect(toggle(wrapper, 'FOLLOW').attributes('aria-checked')).toBe('false')
    expect(toggle(wrapper, 'FOLLOW').element.checked).toBe(false)
  })

  it('NT-2 AC17 A 알림 9종은 "기타 알림" 대신 이름으로 보인다', async () => {
    usersApi.fetchNotificationSettings.mockResolvedValue({
      settings: A_TYPES.map(([type]) => ({ type, enabled: true })),
    })
    const wrapper = await mountSection()

    const labels = wrapper.findAll('[data-setting]').map((row) => row.find('label').text())
    expect(labels).toEqual(A_TYPES.map(([, label]) => label))
  })

  it('AC5 스위치를 바꾸면 바로 반영하고 요청하며, 응답의 전체 목록으로 다시 그린다', async () => {
    usersApi.fetchNotificationSettings.mockResolvedValue(SETTINGS)
    const pending = deferred()
    usersApi.updateNotificationSetting.mockReturnValue(pending.promise)
    const wrapper = await mountSection()

    await toggle(wrapper, 'COMMENT').setValue(false)

    expect(usersApi.updateNotificationSetting).toHaveBeenCalledWith('COMMENT', false)
    expect(toggle(wrapper, 'COMMENT').attributes('aria-checked')).toBe('false')
    // 요청 중인 스위치는 다시 누를 수 없다
    expect(toggle(wrapper, 'COMMENT').attributes('disabled')).toBeDefined()
    expect(toggle(wrapper, 'FOLLOW').attributes('disabled')).toBeUndefined()

    pending.resolve({
      settings: SETTINGS.settings.map((s) =>
        s.type === 'COMMENT' ? { ...s, enabled: false } : { ...s, enabled: true },
      ),
    })
    await flushPromises()

    expect(toggle(wrapper, 'COMMENT').attributes('disabled')).toBeUndefined()
    expect(toggle(wrapper, 'COMMENT').attributes('aria-checked')).toBe('false')
    expect(toggle(wrapper, 'FOLLOW').attributes('aria-checked')).toBe('true')
  })

  it('AC5 #408 다른 종류를 연달아 바꾸면 먼저 온 응답이 아직 요청 중인 종류의 스위치를 덮지 않는다', async () => {
    usersApi.fetchNotificationSettings.mockResolvedValue(SETTINGS)
    const first = deferred()
    const second = deferred()
    usersApi.updateNotificationSetting
      .mockReturnValueOnce(first.promise)
      .mockReturnValueOnce(second.promise)
    const wrapper = await mountSection()

    await toggle(wrapper, 'COMMENT').setValue(false)
    await toggle(wrapper, 'FOLLOW').setValue(true)

    // 첫 응답은 FOLLOW 요청이 반영되기 전의 서버 상태
    first.resolve({
      settings: SETTINGS.settings.map((s) => (s.type === 'COMMENT' ? { ...s, enabled: false } : s)),
    })
    await flushPromises()

    expect(toggle(wrapper, 'COMMENT').attributes('aria-checked')).toBe('false')
    expect(toggle(wrapper, 'FOLLOW').attributes('aria-checked')).toBe('true')
    expect(toggle(wrapper, 'FOLLOW').element.checked).toBe(true)

    second.resolve({
      settings: SETTINGS.settings.map((s) =>
        s.type === 'COMMENT'
          ? { ...s, enabled: false }
          : s.type === 'FOLLOW'
            ? { ...s, enabled: true }
            : s,
      ),
    })
    await flushPromises()

    expect(toggle(wrapper, 'COMMENT').attributes('aria-checked')).toBe('false')
    expect(toggle(wrapper, 'FOLLOW').attributes('aria-checked')).toBe('true')
  })

  it('AC5 #408 나중에 보낸 요청의 응답이 먼저 와도 늦게 온 앞 응답이 그 종류를 옛 값으로 덮지 않는다', async () => {
    usersApi.fetchNotificationSettings.mockResolvedValue(SETTINGS)
    const first = deferred()
    const second = deferred()
    usersApi.updateNotificationSetting
      .mockReturnValueOnce(first.promise)
      .mockReturnValueOnce(second.promise)
    const wrapper = await mountSection()

    await toggle(wrapper, 'COMMENT').setValue(false)
    await toggle(wrapper, 'FOLLOW').setValue(true)

    // 서버는 COMMENT → FOLLOW 순으로 처리했지만 FOLLOW 응답이 먼저 도착한다
    second.resolve({
      settings: SETTINGS.settings.map((s) =>
        s.type === 'COMMENT'
          ? { ...s, enabled: false }
          : s.type === 'FOLLOW'
            ? { ...s, enabled: true }
            : s,
      ),
    })
    await flushPromises()
    first.resolve({
      settings: SETTINGS.settings.map((s) => (s.type === 'COMMENT' ? { ...s, enabled: false } : s)),
    })
    await flushPromises()

    expect(toggle(wrapper, 'COMMENT').attributes('aria-checked')).toBe('false')
    expect(toggle(wrapper, 'FOLLOW').attributes('aria-checked')).toBe('true')
    expect(toggle(wrapper, 'FOLLOW').element.checked).toBe(true)
  })

  it('AC5 바꾸기에 실패하면 스위치를 되돌리고 절 안에 오류를 보인다', async () => {
    usersApi.fetchNotificationSettings.mockResolvedValue(SETTINGS)
    usersApi.updateNotificationSetting.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    const wrapper = await mountSection()

    await toggle(wrapper, 'FOLLOW').setValue(true)
    await flushPromises()

    expect(toggle(wrapper, 'FOLLOW').attributes('aria-checked')).toBe('false')
    expect(toggle(wrapper, 'FOLLOW').element.checked).toBe(false)
    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류')
  })

  it('AC5 설정을 못 불러오면 오류와 다시 시도만 보이고, 다시 시도하면 목록을 그린다', async () => {
    usersApi.fetchNotificationSettings
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류' }))
      .mockResolvedValueOnce(SETTINGS)
    const wrapper = await mountSection()

    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류')
    expect(wrapper.findAll('input[role="switch"]')).toHaveLength(0)

    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()

    expect(wrapper.findAll('input[role="switch"]')).toHaveLength(5)
  })
})
