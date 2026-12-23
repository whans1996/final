import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import ConceptFilterBar from '@/components/concept/ConceptFilterBar.vue'

const FILTERS = { keyword: '', category: '', difficulty: '', sort: 'POPULAR' }

const sortOptions = (wrapper) =>
  wrapper.findAll('select[name="sort"] option').map((o) => [o.element.value, o.text()])

describe('ConceptFilterBar (K-2a AC14)', () => {
  it('AC14 levelFirst면 정렬 맨 앞에 "내 수준 먼저"를 둔다', () => {
    const wrapper = mount(ConceptFilterBar, {
      props: { filters: { ...FILTERS, sort: 'LEVEL_FIRST' }, levelFirst: true },
    })

    expect(sortOptions(wrapper)).toEqual([
      ['LEVEL_FIRST', '내 수준 먼저'],
      ['POPULAR', '인기순'],
      ['LATEST', '최신순'],
    ])
    expect(wrapper.find('select[name="sort"]').element.value).toBe('LEVEL_FIRST')
  })

  it('AC14 levelFirst가 아니면(비로그인) "내 수준 먼저"가 없다', () => {
    const wrapper = mount(ConceptFilterBar, { props: { filters: FILTERS } })

    expect(sortOptions(wrapper)).toEqual([
      ['POPULAR', '인기순'],
      ['LATEST', '최신순'],
    ])
  })
})

describe('ConceptFilterBar 검색어 공백 (UX-17 AC37)', () => {
  it('UX-17 AC37 쓰는 도중 주소가 바뀌어도 낱말 사이 공백이 지워지지 않고, 다른 검색어로 바뀌면 따라간다', async () => {
    const wrapper = mount(ConceptFilterBar, { props: { filters: FILTERS } })
    const input = wrapper.get('input[name="keyword"]')
    await input.setValue('spring ')

    await wrapper.setProps({ filters: { ...FILTERS, keyword: 'spring' } })
    expect(input.element.value).toBe('spring ')

    await wrapper.setProps({ filters: { ...FILTERS, keyword: 'jwt' } })
    expect(input.element.value).toBe('jwt')
  })
})

describe('ConceptFilterBar 능력단위 칸 (NU-3 AC24)', () => {
  const UNITS = [
    {
      code: 'A',
      name: '서버프로그램 구현',
      level: 5,
      subClass: '응용SW엔지니어링',
      conceptCount: 38,
    },
    { code: 'B', name: '빈 단위', level: 5, subClass: '응용SW엔지니어링', conceptCount: 0 },
    { code: 'C', name: 'SQL활용', level: 4, subClass: 'DB엔지니어링', conceptCount: 9 },
  ]

  it('AC24 units가 없으면 능력단위 칸이 없다', () => {
    const wrapper = mount(ConceptFilterBar, { props: { filters: FILTERS } })

    expect(wrapper.find('select[name="ncsUnit"]').exists()).toBe(false)
  })

  it('AC24 units를 주면 찾기 칸 다음에 능력단위 칸이 생기고, 카드 0장 단위는 고른 것만 남긴다', async () => {
    const wrapper = mount(ConceptFilterBar, {
      props: { filters: { ...FILTERS, ncsUnit: 'B' }, units: UNITS },
    })

    const labels = wrapper.findAll('label').map((l) => l.element.firstChild.textContent.trim())
    expect(labels.slice(0, 2)).toEqual(['능력단위', '카테고리'])
    const values = wrapper.findAll('select[name="ncsUnit"] option').map((o) => o.element.value)
    expect(values).toEqual(['', 'A', 'B', 'C'])

    await wrapper.get('select[name="ncsUnit"]').setValue('C')
    expect(wrapper.emitted('change').at(-1)[0]).toMatchObject({ ncsUnit: 'C' })
  })
})

// UX-5: 640 미만에서 거르기 칸이 첫 화면을 다 차지하지 않게 "거르기·정렬" 버튼으로 접는다 (640 이상은 늘 펼침)
describe('ConceptFilterBar 좁은 화면 접기 (UX-5)', () => {
  const base = { keyword: '', category: '', difficulty: '', sort: 'POPULAR' }

  it('UX-5 처음에는 카테고리·난이도·정렬이 640 미만에서만 숨고, 버튼을 누르면 펼친다', async () => {
    const w = mount(ConceptFilterBar, { props: { filters: base } })
    const more = () => w.findAll('[data-filter-more]')
    const toggle = w.get('[data-action="toggle-filters"]')

    expect(more().length).toBe(3)
    for (const el of more()) expect(el.classes()).toContain('max-sm:hidden')
    expect(toggle.classes()).toContain('sm:hidden')
    expect(toggle.attributes('aria-expanded')).toBe('false')
    expect(w.find('input[name="keyword"]').exists()).toBe(true)
    // 버튼이 가리키는 칸이 모두 있다 (펼치는 칸 전부)
    const ids = toggle.attributes('aria-controls').split(' ')
    expect(ids).toHaveLength(3)
    for (const id of ids) expect(w.find(`#${id}`).attributes('data-filter-more')).toBeDefined()

    await toggle.trigger('click')
    expect(toggle.attributes('aria-expanded')).toBe('true')
    for (const el of more()) expect(el.classes()).not.toContain('max-sm:hidden')
  })

  it('UX-5 거르기를 적용 중이면 접힌 버튼에 적용 수를 보인다 (정렬은 세지 않는다)', () => {
    const w = mount(ConceptFilterBar, {
      props: { filters: { ...base, category: 'SPRING', difficulty: 'JUNIOR', sort: 'LATEST' } },
    })
    expect(w.get('[data-action="toggle-filters"]').text()).toContain('(2개 적용)')
  })
})
