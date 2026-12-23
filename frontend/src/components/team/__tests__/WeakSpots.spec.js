import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import WeakSpots from '@/components/team/WeakSpots.vue'

const ME = { userId: 3, nickname: '동환' }
const A = { userId: 5, nickname: '준섭' }
const B = { userId: 7, nickname: '새내기' }

function folder(partial) {
  return {
    path: 'backend/team',
    owners: [A],
    understoodCount: 0,
    understoodBy: [],
    missing: false,
    ...partial,
  }
}

const mountSpots = (folders, meId = ME.userId) => mount(WeakSpots, { props: { folders, meId } })

describe('WeakSpots 팀 약한 곳 (NU-3 AC18)', () => {
  it('AC18 설명할 수 있는 팀원이 0명인 담당 폴더만, 담당자가 많을수록 위에 보인다', () => {
    const wrapper = mountSpots([
      folder({ path: 'a', owners: [A] }),
      folder({ path: 'ok', owners: [A, B], understoodCount: 1, understoodBy: [A] }),
      folder({ path: 'b', owners: [A, B] }),
      folder({ path: 'none', owners: [] }),
    ])

    const section = wrapper.get('section[data-section="weak-spots"]')
    expect(section.get('h2').text()).toBe('약한 곳')
    const rows = section.findAll('[data-weak-spot]')
    expect(rows.map((r) => r.attributes('data-weak-spot'))).toEqual(['b', 'a', 'none'])
    expect(rows[0].text()).toContain('b/')
    expect(rows[0].text()).toContain('준섭')
    expect(rows[0].text()).toContain('새내기')
    // 상태는 색만이 아니라 모양(□)과 글자로
    expect(rows[0].get('[data-role="weak-state"]').text()).toBe('설명할 수 있는 팀원 0명')
    expect(rows[0].find('[data-state-icon="todo"]').exists()).toBe(true)
    expect(rows[2].text()).toContain('담당 없음')
  })

  it('AC18 행의 "담당자에게 질문하기"는 나를 뺀 첫 담당자로 ask를 보낸다 (담당 지도와 같은 대상)', async () => {
    const wrapper = mountSpots([
      folder({ path: 'mine-only', owners: [ME] }),
      folder({ path: 'shared', owners: [ME, A] }),
    ])

    expect(wrapper.find('[data-weak-spot="mine-only"] [data-action="ask-owner"]').exists()).toBe(
      false,
    )
    const ask = wrapper.get('[data-weak-spot="shared"] [data-action="ask-owner"]')
    expect(ask.text()).toBe('담당자에게 질문하기')
    await ask.trigger('click')
    expect(wrapper.emitted('ask')).toEqual([[{ toUserId: 5, path: 'shared' }]])
  })

  it('AC18 약한 곳이 없으면 한 줄 안내', () => {
    const wrapper = mountSpots([folder({ understoodCount: 2, understoodBy: [A] })])

    expect(wrapper.findAll('[data-weak-spot]')).toHaveLength(0)
    expect(wrapper.get('[data-role="no-weak-spots"]').text()).toBe(
      '모든 담당 폴더를 누군가 설명할 수 있어요',
    )
  })

  it('이슈454 수를 숨긴(null) 폴더는 약한 곳으로 세지 않고, 숨긴 폴더가 있으면 "모두 설명" 대신 이유를 적는다', () => {
    const wrapper = mountSpots([
      folder({ path: 'hidden', understoodCount: null }),
      folder({ path: 'fine', understoodCount: 1 }),
    ])

    expect(wrapper.findAll('[data-weak-spot]')).toHaveLength(0)
    expect(wrapper.find('[data-role="no-weak-spots"]').exists()).toBe(false)
    expect(wrapper.get('[data-role="weak-hidden"]').text()).toContain('1곳')
  })
})
