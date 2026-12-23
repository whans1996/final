import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import FactLine from '@/components/common/FactLine.vue'

// WP-12a AC6: 사실 한 줄
describe('FactLine (WP-12a AC6)', () => {
  const items = [
    { label: '파일', value: 4 },
    { label: 'SQL', value: '1회' },
    { label: '응답', value: '201 Created' },
    { label: '단계', value: '3/6' },
  ]

  it('AC6 <dl> 한 줄에 이름·값을 고정폭 글꼴로 나열하고 좁은 화면에서는 줄을 바꾼다', () => {
    const wrapper = mount(FactLine, { props: { items } })
    const dl = wrapper.find('dl')
    expect(dl.exists()).toBe(true)
    expect(dl.classes()).toEqual(expect.arrayContaining(['flex', 'flex-wrap', 'font-mono']))
    expect(wrapper.findAll('dt').map((d) => d.text())).toEqual(['파일', 'SQL', '응답', '단계'])
    expect(wrapper.findAll('dd').map((d) => d.text())).toEqual(['4', '1회', '201 Created', '3/6'])
  })

  it('AC6 숫자 타일·상자·아이콘이 없다', () => {
    const wrapper = mount(FactLine, { props: { items } })
    expect(wrapper.find('svg').exists()).toBe(false)
    const classes = wrapper.findAll('*').flatMap((el) => el.classes())
    expect(
      classes.filter((c) => /^(?:border|rounded|shadow|bg-|text-(?:lg|xl|hero))/.test(c)),
    ).toEqual([])
  })

  it('ST-1 항목의 attrs는 그 항목 줄에 붙는다 (테스트·점검용 data-*)', () => {
    const wrapper = mount(FactLine, {
      props: { items: [{ label: '파일', value: 4, attrs: { 'data-stat': 'files' } }, items[1]] },
    })
    expect(wrapper.find('[data-stat="files"]').text()).toBe('파일4')
    expect(wrapper.findAll('dl > div')[1].attributes('data-stat')).toBeUndefined()
  })
})
