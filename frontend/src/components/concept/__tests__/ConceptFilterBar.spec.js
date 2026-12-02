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
