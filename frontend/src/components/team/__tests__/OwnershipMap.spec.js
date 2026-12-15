import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import OwnershipMap from '@/components/team/OwnershipMap.vue'

const U = { userId: 3, nickname: '동환' }
const V = { userId: 5, nickname: '준섭' }

function folder(partial) {
  return {
    path: 'backend/team',
    owners: [U, V],
    understoodCount: 2,
    understoodBy: [U],
    missing: false,
    ...partial,
  }
}

const mountMap = (folders, memberCount = 3) =>
  mount(OwnershipMap, { props: { folders, memberCount } })

describe('OwnershipMap 담당 지도 (WP-10 AC12)', () => {
  it('AC12 폴더마다 담당자 칩과 "이해한 팀원 N명", 보이는 이름만 적는다', () => {
    const wrapper = mountMap([folder()])
    const row = wrapper.find('[data-folder="backend/team"]')

    expect(row.find('[data-role="folder-path"]').text()).toBe('backend/team/')
    expect(row.findAll('[data-role="owner"]').map((o) => o.text())).toEqual(['동환', '준섭'])
    expect(row.find('[data-role="understood"]').text()).toContain('이해한 팀원 2명')
    expect(row.find('[data-role="understood"]').text()).toContain('동환')
    expect(row.find('[data-role="understood"]').text()).not.toContain('준섭')
    expect(row.find('[data-role="bus-warning"]').exists()).toBe(false)
  })

  it('AC12 1명이면 "이 폴더는 1명만 설명할 수 있어요", 0명이면 경고', () => {
    const wrapper = mountMap([
      folder({ path: 'a', understoodCount: 1, understoodBy: [] }),
      folder({ path: 'b', understoodCount: 0, understoodBy: [] }),
    ])

    expect(wrapper.find('[data-folder="a"] [data-role="bus-warning"]').text()).toBe(
      '이 폴더는 1명만 설명할 수 있어요',
    )
    expect(wrapper.find('[data-folder="b"] [data-role="bus-warning"]').text()).toBe(
      '아직 설명할 수 있는 팀원이 없어요',
    )
  })

  it('이슈454 이해한 수를 숨겼으면(null) 숫자 대신 이유를 쓰고 경고하지 않는다', () => {
    const wrapper = mountMap([folder({ understoodCount: null })])
    const row = wrapper.find('[data-folder="backend/team"]')

    expect(row.find('[data-role="understood"]').text()).toContain('인원이 적어 숨겼어요')
    expect(row.find('[data-role="understood"]').text()).not.toContain('null')
    expect(row.find('[data-role="understood"]').text()).toContain('동환')
    expect(row.find('[data-role="bus-warning"]').exists()).toBe(false)
  })

  it('AC12 missing이면 "지금 분석에 없는 폴더예요" 배지, 담당자가 없으면 "담당 없음"', () => {
    const wrapper = mountMap([folder({ missing: true, owners: [] })])

    expect(wrapper.find('[data-role="missing-folder"]').text()).toBe('지금 분석에 없는 폴더예요')
    expect(wrapper.find('[data-role="no-owner"]').exists()).toBe(true)
  })

  it('AC12 멤버가 1명이면 지도 대신 초대 안내, 폴더가 없으면 담당 폴더 안내', () => {
    expect(mountMap([folder()], 1).find('[data-role="map-solo"]').text()).toBe(
      '팀원을 초대하면 담당 지도가 생겨요',
    )
    expect(mountMap([folder()], 1).find('[data-folder]').exists()).toBe(false)
    expect(mountMap([], 3).find('[data-role="map-empty"]').exists()).toBe(true)
  })

  it('AC26 나 말고 담당자가 있는 폴더에 "이 폴더 담당자에게 질문하기"가 있고 누르면 ask를 보낸다', async () => {
    const wrapper = mount(OwnershipMap, {
      props: {
        folders: [
          folder(),
          folder({ path: 'mine', owners: [U] }),
          folder({ path: 'none', owners: [] }),
        ],
        memberCount: 3,
        meId: 3,
      },
    })

    expect(wrapper.find('[data-folder="mine"] [data-action="ask-owner"]').exists()).toBe(false)
    expect(wrapper.find('[data-folder="none"] [data-action="ask-owner"]').exists()).toBe(false)
    const ask = wrapper.find('[data-folder="backend/team"] [data-action="ask-owner"]')
    expect(ask.text()).toBe('이 폴더 담당자에게 질문하기')
    await ask.trigger('click')

    expect(wrapper.emitted('ask')).toEqual([[{ toUserId: 5, path: 'backend/team' }]])
  })
})

describe('OwnershipMap 3D 담당 지도 (NU-1g AC-T4)', () => {
  const ME = { userId: 1, nickname: 'sprout' }
  const folders = [
    folder({ path: 'controller', owners: [V] }),
    folder({ path: 'security', owners: [ME] }),
  ]

  it('NU1g AC-T4 층 판 지도(aria-hidden)와 평면 목록이 함께 있고, 처음에는 내 폴더가 떠 있다', () => {
    const wrapper = mount(OwnershipMap, { props: { folders, memberCount: 3, meId: 1 } })

    const map = wrapper.get('[data-role="map-3d"]')
    expect(map.get('[aria-hidden="true"]').exists()).toBe(true)
    expect(map.find('[data-layer="컨트롤러·보안"]').exists()).toBe(true)
    expect(map.get('[data-current="true"]').text()).toBe('security/ · sprout')
    expect(wrapper.findAll('[data-folder]')).toHaveLength(2)
    expect(
      wrapper
        .get('[data-folder="security"] [data-action="lift-folder"]')
        .attributes('aria-pressed'),
    ).toBe('true')
  })

  it('NU1g AC-T4 폴더를 누르면 그 폴더 타일이 지도에서 떠오른다 (표시만, 이벤트 없음)', async () => {
    const wrapper = mount(OwnershipMap, { props: { folders, memberCount: 3, meId: 1 } })

    await wrapper.get('[data-folder="controller"] [data-action="lift-folder"]').trigger('click')

    expect(wrapper.get('[data-role="map-3d"] [data-current="true"]').text()).toBe(
      'controller/ · 준섭',
    )
    expect(
      wrapper
        .get('[data-folder="controller"] [data-action="lift-folder"]')
        .attributes('aria-pressed'),
    ).toBe('true')
    expect(
      wrapper
        .get('[data-folder="security"] [data-action="lift-folder"]')
        .attributes('aria-pressed'),
    ).toBe('false')
    expect(wrapper.emitted('ask')).toBeUndefined()
  })

  it('NU1g AC-T4 멤버가 1명이거나 폴더가 없으면 지도도 없다', () => {
    expect(mountMap(folders, 1).find('[data-role="map-3d"]').exists()).toBe(false)
    expect(mountMap([], 3).find('[data-role="map-3d"]').exists()).toBe(false)
  })
})
