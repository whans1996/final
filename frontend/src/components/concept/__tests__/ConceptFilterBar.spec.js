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

  it('AC24 units를 주면 검색어 다음에 능력단위 칸이 생기고, 카드 0장 단위는 고른 것만 남긴다', async () => {
    const wrapper = mount(ConceptFilterBar, {
      props: { filters: { ...FILTERS, ncsUnit: 'B' }, units: UNITS },
    })

    const labels = wrapper.findAll('label').map((l) => l.element.firstChild.textContent.trim())
    expect(labels.slice(0, 2)).toEqual(['검색어', '능력단위'])
    const values = wrapper.findAll('select[name="ncsUnit"] option').map((o) => o.element.value)
    expect(values).toEqual(['', 'A', 'B', 'C'])

    await wrapper.get('select[name="ncsUnit"]').setValue('C')
    expect(wrapper.emitted('change').at(-1)[0]).toMatchObject({ ncsUnit: 'C' })
  })
})
