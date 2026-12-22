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
    ).toEqual(['ok', 'fail', 'plain'])
    expect(rows[1].text()).toContain('✗')
    // 막힌 원인 칸만 "(막힘)", 결과 칸(ROLLBACK)은 상태 없이 읽힌다
    expect(rows[1].text()).toContain('재고 UPDATE (막힘)')
    expect(rows[1].text()).not.toContain('ROLLBACK (둘 다 취소) (')
    expect(rows[1].text()).toContain('하나라도 실패하면 함께 취소(ROLLBACK)')
  })

  it('AC50 칸은 한 번씩 차례로 나타난다 (둘째 줄은 첫째 줄 뒤에, 반복 없음)', () => {
    const wrapper = mount(ConceptPicto, { props: { name: 'SecurityFilterChain' } })
    expect(wrapper.get('[data-role="concept-picto"]').attributes('data-motion')).toBe('on')

    const pills = wrapper.findAll('[data-picto-cell] > span:last-child')
    const styles = pills.map((s) => s.attributes('style'))
    // 처음 그려질 때 투명·작게(@starting-style)에서 칸마다 0.18초씩 늦게 한 번 옮겨 온다
    pills.forEach((p) =>
      expect(p.classes()).toEqual(expect.arrayContaining(['starting:opacity-0'])),
    )
    expect(styles[0]).toContain('opacity var(--vn-dur-ui) var(--vn-ease) 0ms')
    expect(styles[1]).toContain('opacity var(--vn-dur-ui) var(--vn-ease) 180ms')
    // 첫째 줄 5칸 뒤 둘째 줄 첫 칸
    expect(styles[5]).toContain('opacity var(--vn-dur-ui) var(--vn-ease) 900ms')
    styles.forEach((s) => expect(s).not.toContain('infinite'))
  })

  it('AC50·AC43 모션 끄기면 움직임 없는 정지 그림이다 (칸은 모두 처음부터 보인다)', () => {
    setMotionPreference('off')
    const wrapper = mount(ConceptPicto, { props: { name: 'SecurityFilterChain' } })

    expect(wrapper.get('[data-role="concept-picto"]').attributes('data-motion')).toBe('off')
    const cells = wrapper.findAll('[data-picto-cell] > span:last-child')
    expect(cells.length).toBeGreaterThan(0)
    cells.forEach((c) => {
      expect(c.attributes('style')).toBeUndefined()
      expect(c.classes()).not.toContain('starting:opacity-0')
    })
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
