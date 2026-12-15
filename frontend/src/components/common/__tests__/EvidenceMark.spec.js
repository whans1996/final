import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import EvidenceMark from '@/components/common/EvidenceMark.vue'

// WP-12a AC7: ■□ 근거 표시
describe('EvidenceMark (WP-12a AC7)', () => {
  it('NU1g AC-T3 일부 확인은 반쯤 찬 ◧ 기호다 (이전 ◩, 자소서 장면 5 선택자 data-kind는 그대로)', () => {
    const wrapper = mount(EvidenceMark, { props: { kind: 'partial', label: '일부' } })
    expect(wrapper.get('[data-mark]').text()).toBe('◧')
    expect(wrapper.attributes('data-kind')).toBe('partial')
  })

  it.each([
    ['code', '■', '코드로 확인'],
    ['partial', '◧', '일부'],
    ['ai', '□', 'AI 해석'],
    ['guess', '?', '추정'],
    ['none', '–', '코드로 확인 불가'],
  ])(
    'AC7 kind %s는 기호 %s와 글자 "%s"가 늘 함께 나오고 기호는 aria-hidden이다',
    (kind, mark, text) => {
      const wrapper = mount(EvidenceMark, { props: { kind } })
      const symbol = wrapper.find('[data-mark]')
      expect(symbol.text()).toBe(mark)
      expect(symbol.attributes('aria-hidden')).toBe('true')
      expect(wrapper.find('[data-label]').text()).toBe(text)
      expect(wrapper.attributes('data-kind')).toBe(kind)
    },
  )

  it('AC7 label로 글자만 바꾼다 (자소서: 확인됨·일부·못 찾음)', () => {
    const wrapper = mount(EvidenceMark, { props: { kind: 'code', label: '확인됨' } })
    expect(wrapper.find('[data-mark]').text()).toBe('■')
    expect(wrapper.find('[data-label]').text()).toBe('확인됨')
  })

  it('AC7 색을 쓰지 않는다 (잉크·흐린 글자만)', () => {
    for (const kind of ['code', 'partial', 'ai', 'guess', 'none']) {
      const classes = mount(EvidenceMark, { props: { kind } })
        .findAll('*')
        .flatMap((el) => el.classes())
      const colors = classes.filter(
        (c) => /^(?:text|bg|border)-/.test(c) && !/^text-(?:text|text-muted|xs|sm|base)$/.test(c),
      )
      expect(colors).toEqual([])
    }
  })
})
