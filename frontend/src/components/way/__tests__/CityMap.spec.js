// 동네 지도 (UX-18 AC9~AC11·AC13): 구역·건물·깃발, 구역 확대, 다음·이전 걷기, 읽을 수 있는 이름, 캐릭터 안내
import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { ref } from 'vue'
import CityMap from '../CityMap.vue'

vi.mock('@/composables/useReducedMotion', () => ({ useReducedMotion: () => ref(true) }))

const files = (...ids) =>
  ids.map((id) => ({ fileId: id, name: `File${id}.java`, path: `a/File${id}.java` }))
const MAP = {
  layers: [
    { group: 'SCREEN', modules: [{ key: 'views@SCREEN', name: 'views', files: files(1, 2) }] },
    { group: 'API', modules: [{ key: 'auth@API', name: 'auth', files: files(3) }] },
    { group: 'SERVICE', modules: [{ key: 'svc@SERVICE', name: 'svc', files: files(4) }] },
    { group: 'CONFIG', modules: [{ key: 'conf@CONFIG', name: 'conf', files: files(9) }] },
  ],
}
const step = (order, fileId, more = {}) => ({
  order,
  fileId,
  path: `a/File${fileId}.java`,
  startLine: 3,
  endLine: 5,
  sentence: `${order}번째 일을 해요`,
  why: null,
  ...more,
})
const STEPS = [step(1, 1), step(2, 3, { why: '입구에서 검사해요' }), step(3, 4)]
let wrapper
function mountCity(props = {}) {
  wrapper = mount(CityMap, {
    props: { map: MAP, steps: STEPS, title: '로그인', ...props },
    global: { stubs: { RouterLink: { props: ['to'], template: '<a><slot /></a>' } } },
    attachTo: document.body,
  })
  return wrapper
}
afterEach(() => wrapper?.unmount())
const at = (w) => w.get('[data-section="city-here"]').attributes('data-stop')
const click = async (w, action) => {
  await w.get(`[data-action="${action}"]`).trigger('click')
  await flushPromises()
}

describe('CityMap (UX-18)', () => {
  it('UX18 AC9 묶음마다 건물 단추가 하나씩 있고, 흐름이 지나는 건물과 다 읽은 건물이 이름에도 드러난다', () => {
    const w = mountCity({ readIds: new Set([3]) })
    const buildings = w.findAll('[data-building]')
    expect(buildings.map((b) => b.attributes('data-building')).sort()).toEqual([
      'auth@API',
      'conf@CONFIG',
      'svc@SERVICE',
      'views@SCREEN',
    ])
    for (const b of buildings) {
      expect(b.element.tagName).toBe('BUTTON')
      expect(b.attributes('aria-label') ?? b.text()).toMatch(/파일/)
    }
    const auth = w.get('[data-building="auth@API"]')
    expect(auth.attributes('data-read')).toBe('true')
    expect(auth.attributes('data-on-route')).toBe('true')
    expect(auth.attributes('aria-label')).toContain('읽')
    expect(w.get('[data-building="conf@CONFIG"]').attributes('data-on-route')).toBe('false')
    expect(w.get('[data-building="views@SCREEN"]').attributes('data-read')).toBe('false')
  })

  it('UX18 AC9 건물이나 구역을 누르면 그 구역의 파일이 하나씩 나오고, 파일을 누르면 알린다', async () => {
    const w = mountCity()
    await w.get('[data-building="views@SCREEN"]').trigger('click')
    expect(w.findAll('[data-city-file]').map((f) => f.attributes('data-city-file'))).toEqual([
      '1',
      '2',
    ])
    await w.get('[data-city-file="2"]').trigger('click')
    expect(w.emitted('select-file')[0][0]).toBe(2)
    await w.get('[data-zone="API"]').trigger('click')
    expect(w.findAll('[data-city-file]')).toHaveLength(1)
  })

  it('UX18 AC10 다음·이전으로 흐름의 건물을 차례로 걷고, 그 단계의 줄로 파일을 연다', async () => {
    const w = mountCity({ learnTo: '/learn' })
    expect(at(w)).toBe('1')
    expect(w.find('[data-action="city-prev"]').exists()).toBe(false)
    await click(w, 'city-next')
    expect(at(w)).toBe('2')
    expect(w.get('[data-section="city-here"]').text()).toContain('2번째 일을 해요')
    await click(w, 'city-why')
    expect(w.get('[data-field="city-why"]').text()).toBe('입구에서 검사해요')
    await click(w, 'city-read')
    expect(w.emitted('select-file')[0]).toEqual([3, '3-5'])
    expect(w.find('[data-action="city-learn"]').exists()).toBe(false)
    await click(w, 'city-next')
    expect(at(w)).toBe('3')
    expect(w.find('[data-field="city-why"]').exists()).toBe(false)
    expect(w.find('[data-action="city-learn"]').exists()).toBe(true)
    await click(w, 'city-prev')
    expect(at(w)).toBe('2')
    await click(w, 'city-next')
    await click(w, 'city-next')
    expect(at(w)).toBe('1')
  })

  it('UX18 AC10 지도에 없는 파일의 단계는 건너뛰었다고 알린다. 흐름을 바꾸면 처음 건물에 선다', async () => {
    const w = mountCity({ steps: [step(1, 1), step(2, 77), step(3, 4)] })
    expect(w.get('[data-message="city-missing"]').text()).toContain('File77.java')
    await click(w, 'city-next')
    await w.setProps({ steps: STEPS })
    expect(at(w)).toBe('1')
  })

  it('UX18 AC11 길의 차례를 글 목록으로도 읽을 수 있다', () => {
    const w = mountCity()
    const list = w.get('ol[aria-label="로그인 길의 차례"]')
    expect(list.findAll('li').map((l) => l.text().replace(/\s+/g, ' '))).toEqual([
      '화면 views: File1.java',
      '입구 auth: File3.java',
      '처리 svc: File4.java',
    ])
  })

  it('UX18 AC13 캐릭터 안내는 차례로 넘어가고, 건너뛰기·Esc·걷기로 언제든 닫힌다', async () => {
    const w = mountCity({ touring: true })
    const titles = []
    for (let i = 0; i < 4; i++) {
      titles.push(w.get('[data-section="city-tour"] h3').text())
      await click(w, 'city-tour-next')
    }
    expect(new Set(titles).size).toBe(4)
    expect(w.emitted('tour-end')).toHaveLength(1)
    await click(w, 'city-tour-skip')
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }))
    await click(w, 'city-next')
    expect(w.emitted('tour-end')).toHaveLength(4)
  })
})
