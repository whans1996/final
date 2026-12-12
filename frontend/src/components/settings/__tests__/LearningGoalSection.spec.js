import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import LearningGoalSection from '@/components/settings/LearningGoalSection.vue'
import * as usersApi from '@/api/users'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/users')

function mountSection(props = { dailyGoal: 3, targetDate: null }) {
  return mount(LearningGoalSection, { props })
}

const input = (wrapper, name) => wrapper.find(`input[name="${name}"]`)
const submit = async (wrapper) => {
  await wrapper.find('form[data-form="learning-goal"]').trigger('submit')
  await flushPromises()
}

describe('LearningGoalSection (WP-7 AC25)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC25 지금 목표량과 면접일을 칸에 채운다', () => {
    const wrapper = mountSection({ dailyGoal: 5, targetDate: '2026-12-15' })

    expect(wrapper.find('h2').text()).toBe('학습 목표')
    expect(input(wrapper, 'dailyGoal').element.value).toBe('5')
    expect(input(wrapper, 'targetDate').element.value).toBe('2026-12-15')
  })

  it('AC25 목표량과 면접일을 저장하면 PATCH에 두 값을 보내고 saved를 알린다', async () => {
    const me = { dailyGoal: 5, targetDate: '2026-12-15' }
    usersApi.updateMe.mockResolvedValue(me)
    const wrapper = mountSection()

    await input(wrapper, 'dailyGoal').setValue('5')
    await input(wrapper, 'targetDate').setValue('2026-12-15')
    await submit(wrapper)

    expect(usersApi.updateMe).toHaveBeenCalledWith({ dailyGoal: 5, targetDate: '2026-12-15' })
    expect(wrapper.emitted('saved')).toEqual([[me]])
    expect(wrapper.find('[data-message="learning-goal-saved"]').exists()).toBe(true)
  })

  it('AC25 면접일을 비우면 빈 문자열로 보내 지운다', async () => {
    usersApi.updateMe.mockResolvedValue({ dailyGoal: 3, targetDate: null })
    const wrapper = mountSection({ dailyGoal: 3, targetDate: '2026-12-15' })

    await wrapper.find('[data-action="clear-target-date"]').trigger('click')
    await submit(wrapper)

    expect(usersApi.updateMe).toHaveBeenCalledWith({ dailyGoal: 3, targetDate: '' })
  })

  it('AC25 면접일을 바꾸지 않았으면 targetDate를 보내지 않는다 (지난 면접일이어도 목표량 저장이 된다)', async () => {
    usersApi.updateMe.mockResolvedValue({ dailyGoal: 7, targetDate: '2026-12-01' })
    const wrapper = mountSection({ dailyGoal: 3, targetDate: '2026-12-01' })

    await input(wrapper, 'dailyGoal').setValue('7')
    await submit(wrapper)

    expect(usersApi.updateMe).toHaveBeenCalledWith({ dailyGoal: 7 })
  })

  it('AC25 목표량이 1~20 밖이면 보내지 않고 칸 아래에 알린다', async () => {
    const wrapper = mountSection()

    await input(wrapper, 'dailyGoal').setValue('21')
    await submit(wrapper)

    expect(usersApi.updateMe).not.toHaveBeenCalled()
    expect(wrapper.find('[data-field="dailyGoal"] [data-error]').text()).toContain('1~20')
  })

  it('AC25 서버가 면접일을 거절하면 details를 칸 아래에 보인다', async () => {
    usersApi.updateMe.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '요청 값이 올바르지 않습니다.',
        details: { targetDate: '면접일은 오늘이나 그 뒤 날짜로 입력하세요.' },
      }),
    )
    const wrapper = mountSection()

    await input(wrapper, 'targetDate').setValue('2020-01-01')
    await submit(wrapper)

    expect(wrapper.find('[data-field="targetDate"] [data-error]').text()).toBe(
      '면접일은 오늘이나 그 뒤 날짜로 입력하세요.',
    )
  })
})
