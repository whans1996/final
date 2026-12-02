import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import NcsPlanAdder from '@/components/reviewplan/NcsPlanAdder.vue'
import * as reviewPlansApi from '@/api/reviewPlans'
import * as ncsApi from '@/api/ncsUnits'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/reviewPlans')
vi.mock('@/api/ncsUnits')

const UNIT = '2001020225_23v6'

async function mountAdder() {
  const wrapper = mount(NcsPlanAdder, { props: { today: '2026-12-02' } })
  await flushPromises()
  return wrapper
}

async function pickAndSubmit(wrapper) {
  await wrapper.get('[data-role="ncs-unit"]').trigger('click')
  await wrapper.get('[data-action="add-ncs-plans"]').trigger('click')
  await flushPromises()
}

function deferred() {
  let resolve
  const promise = new Promise((r) => (resolve = r))
  return { promise, resolve }
}

describe('NcsPlanAdder (K-2b AC12)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    ncsApi.fetchNcsUnits.mockResolvedValue([
      { code: UNIT, name: '화면 구현', level: 3, subClass: '응용SW엔지니어링', conceptCount: 12 },
    ])
  })

  it('AC12 능력단위를 고르기 전에는 버튼이 비활성이고 날짜는 내일, 범위는 오늘~1년이다', async () => {
    const wrapper = await mountAdder()

    expect(wrapper.text()).toContain('능력단위 고르기')
    expect(wrapper.get('[data-action="add-ncs-plans"]').attributes('disabled')).toBeDefined()
    const date = wrapper.get('[data-role="ncs-plan-date"]')
    expect(date.element.value).toBe('2026-12-03')
    expect(date.attributes('min')).toBe('2026-12-02')
    expect(date.attributes('max')).toBe('2027-12-02')
  })

  it('AC12 담으면 담은 수·건너뜀·남은 카드를 보이고 added를 알린다. 누르는 동안 비활성이다', async () => {
    const pending = deferred()
    reviewPlansApi.addNcsUnitPlans.mockReturnValue(pending.promise)
    const wrapper = await mountAdder()

    await wrapper.get('[data-role="ncs-unit"]').trigger('click')
    await wrapper.get('[data-role="ncs-plan-date"]').setValue('2026-12-05')
    await wrapper.get('[data-action="add-ncs-plans"]').trigger('click')
    expect(wrapper.get('[data-action="add-ncs-plans"]').attributes('disabled')).toBeDefined()

    pending.resolve({
      added: [{ id: 1 }, { id: 2 }, { id: 3 }],
      skippedLearned: 2,
      skippedPlanned: 1,
      remaining: 4,
    })
    await flushPromises()

    expect(reviewPlansApi.addNcsUnitPlans).toHaveBeenCalledWith(UNIT, { planDate: '2026-12-05' })
    expect(wrapper.get('[data-message="ncs-added"]').text()).toBe('3장을 담았어요.')
    expect(wrapper.get('[data-message="ncs-skipped"]').text()).toBe(
      '학습함 2장·이미 계획 1장은 건너뛰었어요.',
    )
    expect(wrapper.get('[data-message="ncs-remaining"]').text()).toBe(
      '남은 카드 4장 · 다시 누르면 이어서 담아요.',
    )
    expect(wrapper.emitted('added')).toHaveLength(1)
  })

  it('AC12 담을 카드가 없으면 안내만 보이고 added를 알리지 않는다', async () => {
    reviewPlansApi.addNcsUnitPlans.mockResolvedValue({
      added: [],
      skippedLearned: 0,
      skippedPlanned: 0,
      remaining: 0,
    })
    const wrapper = await mountAdder()
    await pickAndSubmit(wrapper)

    expect(wrapper.get('[data-message="ncs-added"]').text()).toBe('새로 담을 카드가 없어요.')
    expect(wrapper.find('[data-message="ncs-skipped"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="ncs-remaining"]').exists()).toBe(false)
    expect(wrapper.emitted('added')).toBeUndefined()
  })

  it('AC12 날짜를 비우면 담기가 비활성이고, 오늘이 바뀌어 범위 밖이 된 날짜는 새 내일로 돌아간다', async () => {
    const wrapper = await mountAdder()
    await wrapper.get('[data-role="ncs-unit"]').trigger('click')
    await wrapper.get('[data-role="ncs-plan-date"]').setValue('')
    expect(wrapper.get('[data-action="add-ncs-plans"]').attributes('disabled')).toBeDefined()

    await wrapper.get('[data-role="ncs-plan-date"]').setValue('2026-12-03')
    await wrapper.setProps({ today: '2026-12-04' })
    expect(wrapper.get('[data-role="ncs-plan-date"]').element.value).toBe('2026-12-05')
    // 범위 안이면 고른 날짜를 그대로 둔다
    await wrapper.get('[data-role="ncs-plan-date"]').setValue('2026-12-20')
    await wrapper.setProps({ today: '2026-12-05' })
    expect(wrapper.get('[data-role="ncs-plan-date"]').element.value).toBe('2026-12-20')
  })

  it('AC12 실패하면 서버 메시지를 보인다', async () => {
    reviewPlansApi.addNcsUnitPlans.mockRejectedValue(
      apiError(400, { code: 'COMMON_400', message: '오늘부터 1년 안의 날짜를 골라 주세요.' }),
    )
    const wrapper = await mountAdder()
    await pickAndSubmit(wrapper)

    expect(wrapper.get('[data-message="ncs-error"]').text()).toBe(
      '오늘부터 1년 안의 날짜를 골라 주세요.',
    )
  })
})
