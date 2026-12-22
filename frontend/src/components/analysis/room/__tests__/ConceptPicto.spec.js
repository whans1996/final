// FR-1d AC50 개념 카드 그림 (이슈 #591, docs/specs/FR-1-ui.md 12절 ConceptPicto)
import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import ConceptPicto from '../ConceptPicto.vue'
import { setMotionPreference } from '@/composables/useReducedMotion'

afterEach(() => {
  setMotionPreference(null)
  localStorage.clear()
})

describe('ConceptPicto (FR-1d AC50)', () => {
  it('AC50 그림이 있는 시드 카드는 줄마다 칸을 순서대로 보이고 칸 상태(✓·✗)와 한 문장을 함께 쓴다', () => {
    const wrapper = mount(ConceptPicto, {
      props: { name: '트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)' },
    })

    const rows = wrapper.findAll('[data-picto-row]')
    expect(rows).toHaveLength(2)
    expect(
      rows[0].findAll('[data-picto-cell]').map((c) => c.attributes('data-picto-cell')),
    ).toEqual(['ok', 'ok', 'ok'])
    expect(
      rows[1].findAll('[data-picto-cell]').map((c) => c.attributes('data-picto-cell')),
    ).toEqual(['ok', 'fail', 'fail'])
    expect(rows[1].text()).toContain('✗')
    expect(rows[1].text()).toContain('(실패)')
    expect(rows[1].text()).toContain('하나라도 실패하면 함께 취소(ROLLBACK)')
  })

  it('AC50 칸은 한 번씩 차례로 나타난다 (둘째 줄은 첫째 줄 뒤에, 반복 없음)', () => {
    const wrapper = mount(ConceptPicto, { props: { name: 'SecurityFilterChain' } })
    expect(wrapper.get('[data-role="concept-picto"]').attributes('data-motion')).toBe('on')

    const styles = wrapper
      .findAll('[data-picto-cell] > span:last-child')
      .map((s) => s.attributes('style'))
    expect(styles[0]).toContain('vn-rail-pop')
    expect(styles[0]).toContain('0ms both')
    expect(styles[1]).toContain('180ms both')
    // 첫째 줄 5칸 뒤 둘째 줄 첫 칸
    expect(styles[5]).toContain('900ms both')
    styles.forEach((s) => expect(s).not.toContain('infinite'))
  })

  it('AC50·AC43 모션 끄기면 움직임 없는 정지 그림이다 (칸은 모두 처음부터 보인다)', () => {
    setMotionPreference('off')
    const wrapper = mount(ConceptPicto, { props: { name: 'SecurityFilterChain' } })

    expect(wrapper.get('[data-role="concept-picto"]').attributes('data-motion')).toBe('off')
    const cells = wrapper.findAll('[data-picto-cell] > span:last-child')
    expect(cells.length).toBeGreaterThan(0)
    cells.forEach((c) => expect(c.attributes('style')).toBeUndefined())
  })

  it('AC50 그림이 없는 카드·이름이 없을 때는 아무것도 그리지 않는다', () => {
    expect(
      mount(ConceptPicto, { props: { name: '빈 스코프' } })
        .find('[data-role="concept-picto"]')
        .exists(),
    ).toBe(false)
    expect(mount(ConceptPicto).find('[data-role="concept-picto"]').exists()).toBe(false)
    // Object 원형의 이름(toString 등)을 그림으로 착각하지 않는다
    expect(
      mount(ConceptPicto, { props: { name: 'toString' } })
        .find('[data-role="concept-picto"]')
        .exists(),
    ).toBe(false)
  })
})
