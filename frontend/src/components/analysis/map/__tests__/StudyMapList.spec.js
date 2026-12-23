// UX-17 지도 목록 보기: 층마다 여덟 개만 먼저, 파일마다 하는 일과 부르는 곳 세 개까지
import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import StudyMapList from '../StudyMapList.vue'

const node = (id, extra = {}) => ({
  fileId: id,
  name: `File${id}.java`,
  path: `a/File${id}.java`,
  layer: 'service',
  ...extra,
})

describe('StudyMapList (UX-17)', () => {
  it('설명 있는 파일부터 여덟 개를 보이고, 나머지는 눌러서 편다', async () => {
    const nodes = Array.from({ length: 11 }, (_, i) => node(i + 1))
    nodes[10] = node(11, { role: '저장을 맡은 곳' })
    const edges = [1, 2, 3, 4, 5].map((to) => ({ from: 11, to, type: 'IMPORT' }))
    const w = mount(StudyMapList, { props: { structure: { nodes, edges } } })
    expect(w.findAll('[data-list-file]')).toHaveLength(8)
    expect(w.find('[data-list-file]').attributes('data-list-file')).toBe('11')
    expect(w.get('[data-list-role]').text()).toBe('저장을 맡은 곳')
    expect(w.get('[data-list-link]').text()).toBe(
      '부르는 곳: File1.java, File2.java, File3.java 외 2개',
    )
    await w.get('[data-list-more="service"]').trigger('click')
    expect(w.findAll('[data-list-file]')).toHaveLength(11)
    await w.get('[data-list-file="11"]').trigger('click')
    expect(w.emitted('open')[0][0].fileId).toBe(11)
  })
})
