import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import StudyMap from '@/components/analysis/map/StudyMap.vue'

const structure = {
  nodes: [
    {
      fileId: 1,
      path: 'backend/src/main/java/com/studymate/auth/AuthController.java',
      name: 'AuthController.java',
      layer: 'controller',
      selected: true,
    },
  ],
  edges: [],
}

describe('StudyMap (AU-1 AC19·AC20)', () => {
  it('UX-2 노드의 이름·폴더 글자는 상자 밖으로 넘치지 않고 잘린다 (전체 경로는 title)', () => {
    const w = mount(StudyMap, { props: { structure } })
    const node = w.get('[data-study-node="1"]')

    expect(node.classes()).toContain('overflow-hidden')
    expect(node.attributes('title')).toBe(structure.nodes[0].path)
    expect(node.get('[data-field="node-name"]').classes()).toContain('truncate')
    expect(node.get('[data-field="node-dir"]').classes()).toContain('truncate')
  })
})

describe('StudyMap 가로 넘침 안내 (UX-2)', () => {
  function stubWidths(scroll, client) {
    Object.defineProperty(HTMLElement.prototype, 'scrollWidth', {
      configurable: true,
      get: () => scroll,
    })
    Object.defineProperty(HTMLElement.prototype, 'clientWidth', {
      configurable: true,
      get: () => client,
    })
    return () => {
      // HTMLElement.prototype에 덮은 값을 지우면 Element.prototype의 원래 값이 다시 보인다
      delete HTMLElement.prototype.scrollWidth
      delete HTMLElement.prototype.clientWidth
    }
  }

  it('UX-2 지도가 상자보다 넓으면 옆으로 밀어 보라는 안내를 보인다', async () => {
    const restore = stubWidths(1344, 1100)
    const w = mount(StudyMap, { props: { structure } })
    await w.vm.$nextTick()
    expect(w.find('[data-role="study-scroll-hint"]').exists()).toBe(true)
    restore()
  })

  it('UX-2 상자 안에 다 들어가면 안내가 없다', async () => {
    const restore = stubWidths(600, 1100)
    const w = mount(StudyMap, { props: { structure } })
    await w.vm.$nextTick()
    expect(w.find('[data-role="study-scroll-hint"]').exists()).toBe(false)
    restore()
  })
})
