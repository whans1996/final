import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import NcsUnitPicker from '@/components/concept/NcsUnitPicker.vue'
import * as ncsApi from '@/api/ncsUnits'

vi.mock('@/api/ncsUnits')

function unit(code, name, subClass, conceptCount = 3) {
  return { code, name, level: 5, subClass, conceptCount }
}

const UNITS = [
  unit('2001020211_23v6', '서버프로그램 구현', '응용SW엔지니어링', 38),
  unit('2001020225_23v6', '화면 구현', '응용SW엔지니어링', 12),
  unit('2001020413_19v4', 'SQL활용', 'DB엔지니어링', 9),
  unit('2001020611_25v6', 'SW개발 보안 구축', '보안엔지니어링', 0),
]

async function mountPicker(modelValue = '') {
  const wrapper = mount(NcsUnitPicker, { props: { modelValue } })
  await flushPromises()
  return wrapper
}

const tabs = (wrapper) => wrapper.findAll('[data-role="ncs-subclass"]')
const chips = (wrapper) => wrapper.findAll('[data-role="ncs-unit"]')

describe('NcsUnitPicker (K-2a AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    ncsApi.fetchNcsUnits.mockResolvedValue(UNITS)
  })

  it('AC13 "능력단위로 찾기" 아래 세분류 탭을 spec 순서로 보이고, 첫 탭의 능력단위 칩을 카드 수와 함께 보인다', async () => {
    const wrapper = await mountPicker()

    expect(wrapper.text()).toContain('직무로 찾기')
    expect(tabs(wrapper).map((t) => t.text())).toEqual([
      '응용SW엔지니어링',
      'DB엔지니어링',
      '보안엔지니어링',
    ])
    expect(tabs(wrapper)[0].attributes('aria-pressed')).toBe('true')
    expect(chips(wrapper).map((c) => c.text())).toEqual(['서버프로그램 구현 38', '화면 구현 12'])
  })

  it('AC13 세분류 탭을 고르면 그 세분류의 능력단위 칩만 보인다', async () => {
    const wrapper = await mountPicker()

    await tabs(wrapper)[1].trigger('click')

    expect(tabs(wrapper)[1].attributes('aria-pressed')).toBe('true')
    expect(chips(wrapper).map((c) => c.text())).toEqual(['SQL활용 9'])
  })

  it('AC13 칩을 누르면 그 코드를, 고른 칩을 다시 누르면 빈 값을 update:modelValue로 올린다', async () => {
    const wrapper = await mountPicker()

    await chips(wrapper)[1].trigger('click')
    expect(wrapper.emitted('update:modelValue').at(-1)).toEqual(['2001020225_23v6'])

    await wrapper.setProps({ modelValue: '2001020225_23v6' })
    expect(chips(wrapper)[1].attributes('aria-pressed')).toBe('true')
    await chips(wrapper)[1].trigger('click')
    expect(wrapper.emitted('update:modelValue').at(-1)).toEqual([''])
  })

  it('AC13 고른 능력단위가 있으면 그 세분류 탭을 열어 둔다 (새로 고침·뒤로 가기)', async () => {
    const wrapper = await mountPicker('2001020413_19v4')

    expect(tabs(wrapper)[1].attributes('aria-pressed')).toBe('true')
    expect(chips(wrapper)[0].attributes('aria-pressed')).toBe('true')
  })

  it('능력단위를 불러오지 못하면 한 줄 안내만 보인다', async () => {
    ncsApi.fetchNcsUnits.mockRejectedValue(new Error('network'))

    const wrapper = await mountPicker()

    expect(wrapper.text()).toContain('능력단위를 불러오지 못했어요')
    expect(chips(wrapper)).toHaveLength(0)
  })

  it('UC-6 AC6·AC7 코드 밖 단위는 "코드 밖"을, 같은 이름 단위는 수준을 붙인다', async () => {
    ncsApi.fetchNcsUnits.mockResolvedValue([
      { ...unit('2001020105_15v3', 'SW아키텍처 설계', 'SW아키텍처', 0), level: 6 },
      { ...unit('2001020112_19v5', 'SW아키텍처 설계', 'SW아키텍처', 2), level: 7 },
      { ...unit('2001020102_19v5', 'SW아키텍처 비전 수립', 'SW아키텍처', 0), codeCovered: false },
    ])
    const wrapper = await mountPicker()

    // 브라우저처럼 연속 공백은 하나로 본다. 카드 0장 단위는 UC-9 C4 접기 안에 있어도 같은 표시를 쓴다
    expect(chips(wrapper).map((c) => c.text().replace(/\s+/g, ' '))).toEqual([
      'SW아키텍처 설계 · 7수준 2',
      'SW아키텍처 설계 · 6수준 0',
      'SW아키텍처 비전 수립 코드 밖 0',
    ])
    expect(chips(wrapper)[2].attributes('title')).toBe(
      'NCS 수준 5 · 코드로 다루지 않는 단위 · 연결된 카드 없음',
    )
    expect(chips(wrapper)[1].find('[data-role="non-code"]').exists()).toBe(false)
  })
})

describe('NcsUnitPicker (UC-9 C4)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('UC-9 AC17 카드 0장 단위는 흐리게 "카드가 아직 없는 단위 n개" 접기 안에 두고, 골라 둔 단위는 앞에 남긴다', async () => {
    ncsApi.fetchNcsUnits.mockResolvedValue([
      unit('A', '서버프로그램 구현', '응용SW엔지니어링', 38),
      unit('B', '빈 단위 1', '응용SW엔지니어링', 0),
      unit('C', '빈 단위 2', '응용SW엔지니어링', 0),
    ])
    const wrapper = await mountPicker()
    const folded = wrapper.find('[data-role="ncs-uncovered"]')
    expect(folded.find('summary').text()).toBe('카드가 아직 없는 단위 2개')
    expect(folded.findAll('[data-empty="true"]').map((b) => b.text())).toEqual([
      '빈 단위 1 0',
      '빈 단위 2 0',
    ])
    // UX-17: 누를 수 있는 단추라 흐리게 하지 않고(대비 4.5) 옅은 글자색과 보통 굵기로 구별한다
    expect(folded.find('[data-empty="true"]').classes()).toContain('text-text-muted')
    expect(folded.find('[data-empty="true"]').classes()).not.toContain('opacity-60')

    const selected = await mountPicker('B')
    expect(selected.find('[data-role="ncs-uncovered"] summary').text()).toBe(
      '카드가 아직 없는 단위 1개',
    )
    expect(selected.find('[data-role="ncs-unit"][aria-pressed="true"]').text()).toContain(
      '빈 단위 1',
    )
  })
})

describe('NcsUnitPicker 접힘 (NU-3 AC24)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    ncsApi.fetchNcsUnits.mockResolvedValue(UNITS)
  })

  it('AC24 collapsible이면 <details>로 접혀 시작하고 요약 줄이 제목이며, 펼치면 탭·칩이 그대로다', async () => {
    const wrapper = mount(NcsUnitPicker, { props: { modelValue: '', collapsible: true } })
    await flushPromises()

    const details = wrapper.get('details[data-role="ncs-picker"]')
    expect(details.attributes('open')).toBeUndefined()
    expect(details.get('summary').text()).toContain('직무로 찾기')
    expect(wrapper.find('h2').exists()).toBe(false)
    expect(tabs(wrapper)).toHaveLength(3)
    expect(chips(wrapper).map((c) => c.text())).toEqual(['서버프로그램 구현 38', '화면 구현 12'])

    details.element.open = true
    await details.trigger('toggle')
    expect(details.get('summary').text()).toContain('▾')
  })

  it('AC24 고른 단위가 있으면 펼친 채 시작하고 요약 줄에 그 단위 이름을 보인다', async () => {
    const wrapper = mount(NcsUnitPicker, {
      props: { modelValue: '2001020413_19v4', collapsible: true },
    })
    await flushPromises()

    const details = wrapper.get('details[data-role="ncs-picker"]')
    expect(details.attributes('open')).toBeDefined()
    expect(details.get('[data-role="ncs-selected"]').text()).toContain('SQL활용')
  })

  it('AC24 받은 목록을 loaded로 한 번 올린다', async () => {
    const wrapper = await mountPicker()

    expect(wrapper.emitted('loaded')).toEqual([[UNITS]])
    // 접지 않는 기본 모양(복습 계획 "능력단위 고르기")은 그대로 제목 있는 절이다
    expect(wrapper.find('details[data-role="ncs-picker"]').exists()).toBe(false)
    expect(wrapper.get('h2').text()).toBe('직무로 찾기')
  })
})
