import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import LayerMap from '@/components/analysis/map/LayerMap.vue'
import { sampleMap } from './fixtures'

function mountMap(props = {}) {
  return mount(LayerMap, { props: { layers: sampleMap().layers, ...props } })
}

describe('LayerMap (AX-1)', () => {
  it('AC18 처음에는 층 상자와 한 줄 요약만 보이고 모듈·파일은 닫혀 있다', () => {
    const wrapper = mountMap()
    const layers = wrapper.findAll('[data-layer]')
    expect(layers.map((l) => l.attributes('data-layer'))).toEqual(['API', 'SERVICE'])
    expect(layers[0].text()).toContain('API 입구')
    expect(layers[0].text()).toContain('할 일 요청을 받는 컨트롤러가 있습니다.')
    expect(wrapper.find('[data-module]').exists()).toBe(false)
    expect(wrapper.find('[data-file]').exists()).toBe(false)
    expect(wrapper.find('[data-action="toggle-layer"]').attributes('aria-expanded')).toBe('false')
  })

  it('AC18 층을 누르면 모듈이, 모듈을 누르면 파일이 펼쳐진다', async () => {
    const wrapper = mountMap()
    await wrapper.find('[data-layer="API"] [data-action="toggle-layer"]').trigger('click')
    expect(wrapper.find('[data-module="be/web"]').text()).toContain('할 일 API')
    expect(wrapper.find('[data-file]').exists()).toBe(false)

    await wrapper.find('[data-module="be/web"] [data-action="toggle-module"]').trigger('click')
    expect(wrapper.findAll('[data-file]').map((f) => f.attributes('data-file'))).toEqual([
      '101',
      '102',
    ])
    // 다시 누르면 닫힌다
    await wrapper.find('[data-layer="API"] [data-action="toggle-layer"]').trigger('click')
    expect(wrapper.find('[data-module]').exists()).toBe(false)
  })

  it('AC18 모듈 이름이 없으면(요약 실패) 폴더 이름으로 보인다 (PR 리뷰)', async () => {
    const map = sampleMap()
    map.layers[0].modules[0].name = null
    const wrapper = mount(LayerMap, { props: { layers: map.layers } })
    await wrapper.find('[data-layer="API"] [data-action="toggle-layer"]').trigger('click')
    expect(wrapper.find('[data-module="be/web"] .font-medium').text()).toBe('web')
  })

  it('AU-1 AC26 모듈 내부 키(be/web@API)는 화면에 보이지 않고 표시 이름만 보인다', async () => {
    const map = sampleMap()
    map.layers[0].modules[0].name = null
    map.layers[0].modules[0].key = 'be/web@API'
    const wrapper = mount(LayerMap, { props: { layers: map.layers } })
    await wrapper.find('[data-layer="API"] [data-action="toggle-layer"]').trigger('click')
    expect(wrapper.find('[data-module="be/web@API"] .font-medium').text()).toBe('web')
    expect(wrapper.text()).not.toContain('@API')
  })

  it('AC18 펼치기는 버튼이라 키보드(Enter·Space)로도 된다', () => {
    const wrapper = mountMap()
    for (const b of wrapper.findAll('[data-action="toggle-layer"]')) {
      expect(b.element.tagName).toBe('BUTTON')
      expect(b.attributes('type')).toBe('button')
    }
  })

  it('AC20 선별 밖 간단 해설·추정 파일에 배지가 붙고, 누르면 select-file을 낸다', async () => {
    const wrapper = mountMap()
    await wrapper.find('[data-action="toggle-layer"]').trigger('click')
    await wrapper.find('[data-action="toggle-module"]').trigger('click')
    const digestOnly = wrapper.find('[data-file="102"]')
    expect(digestOnly.text()).toContain('간단 해설')
    expect(digestOnly.text()).toContain('추정')
    expect(wrapper.find('[data-file="101"]').text()).not.toContain('간단 해설')

    await digestOnly.find('[data-action="select-file"]').trigger('click')
    expect(wrapper.emitted('select-file')[0][0].fileId).toBe(102)
  })

  it('AC18 정적 간선은 둘 다 펼친 파일 사이에만 적는다', async () => {
    const wrapper = mountMap({
      edges: [
        { from: 101, to: 102 },
        { from: 101, to: 201 },
      ],
    })
    await wrapper.find('[data-action="toggle-layer"]').trigger('click')
    await wrapper.find('[data-action="toggle-module"]').trigger('click')
    // 서비스 층은 닫혀 있어 TodoService는 적지 않는다
    expect(wrapper.find('[data-file="101"] [data-message="linked"]').text()).toBe(
      '이어진 파일: UserController.java',
    )
  })

  it('AC18 요약이 없는 층·모듈은 이름만, 추정 모듈은 점선 테두리', async () => {
    const wrapper = mountMap()
    expect(wrapper.find('[data-layer="SERVICE"]').text()).not.toContain('추정')
    await wrapper.find('[data-action="toggle-layer"]').trigger('click')
    expect(wrapper.find('[data-module="be/web"]').classes()).toContain('border-dashed')
  })

  function changedMap() {
    const map = sampleMap()
    map.layers[0].modules[0].changed = 'MODIFIED'
    map.layers[0].modules[0].files[1].change = 'ADDED'
    map.layers[1].modules[0].files[0].change = null
    return map
  }

  it('AC32 바뀐 파일·모듈·층에 표시가 붙고 changedOnly면 그것만 그린다', async () => {
    const wrapper = mount(LayerMap, { props: { layers: changedMap().layers } })
    expect(wrapper.find('[data-layer="API"] [data-badge="layer-changed"]').text()).toBe(
      '바뀐 파일 1',
    )
    await wrapper.find('[data-layer="API"] [data-action="toggle-layer"]').trigger('click')
    expect(wrapper.find('[data-badge="module-changed"]').text()).toBe('바뀜')
    await wrapper.find('[data-action="toggle-module"]').trigger('click')
    expect(wrapper.findAll('[data-badge="file-change"]').map((b) => b.text())).toEqual(['새 파일'])

    await wrapper.setProps({ changedOnly: true })
    expect(wrapper.findAll('[data-layer]').map((l) => l.attributes('data-layer'))).toEqual(['API'])
    expect(wrapper.findAll('[data-file]').map((f) => f.attributes('data-file'))).toEqual(['102'])
  })

  it('AC33 지워진 파일은 기준 모듈 아래에, 지도에 없는 모듈의 것은 맨 아래에 보인다', async () => {
    const wrapper = mount(LayerMap, {
      props: {
        layers: changedMap().layers,
        deletedFiles: [
          { path: 'be/web/LegacyController.java', moduleKey: 'be/web' },
          { path: 'be/old/Gone.java', moduleKey: 'be/old' },
        ],
      },
    })
    expect(wrapper.find('[data-section="deleted-modules"]').text()).toContain('be/old/Gone.java')
    await wrapper.find('[data-layer="API"] [data-action="toggle-layer"]').trigger('click')
    await wrapper.find('[data-action="toggle-module"]').trigger('click')
    expect(wrapper.find('[data-section="deleted-files"]').text()).toContain('LegacyController.java')
  })

  it('AC33 바뀐 파일만 보기에서도 지워진 파일만 있는 모듈은 남아 삭제가 보인다 (Codex 리뷰)', async () => {
    const wrapper = mount(LayerMap, {
      props: {
        layers: changedMap().layers,
        changedOnly: true,
        deletedFiles: [{ path: 'be/service/OldService.java', moduleKey: 'be/service' }],
      },
    })
    expect(wrapper.findAll('[data-layer]').map((l) => l.attributes('data-layer'))).toEqual([
      'API',
      'SERVICE',
    ])
    await wrapper.find('[data-layer="SERVICE"] [data-action="toggle-layer"]').trigger('click')
    await wrapper.find('[data-module="be/service"] [data-action="toggle-module"]').trigger('click')
    expect(wrapper.find('[data-section="deleted-files"]').text()).toContain('OldService.java')
    expect(wrapper.find('[data-module="be/service"] [data-file]').exists()).toBe(false)
  })

  it('AC27 데이터 층을 펼치면 마이그레이션을 버전 순서로 보이고 누르면 연다', async () => {
    const mig = (fileId, name) => ({
      fileId,
      path: `be/db/${name}`,
      name,
      layer: 'migration',
      kind: 'MIGRATION',
      selected: false,
      role: null,
      summarySource: 'DIGEST',
      tags: [],
      grounded: true,
      change: null,
    })
    const layers = [
      {
        group: 'DATA',
        label: '데이터',
        summary: null,
        grounded: true,
        fileCount: 3,
        modules: [
          {
            key: 'be/db',
            name: 'db',
            summary: null,
            grounded: true,
            fileCount: 3,
            changed: null,
            files: [mig(3, 'V10__tags.sql'), mig(1, 'V2__todos.sql'), mig(2, 'V1_1__users.sql')],
          },
        ],
      },
    ]
    const wrapper = mount(LayerMap, { props: { layers } })
    expect(wrapper.find('[data-section="migrations"]').exists()).toBe(false)
    await wrapper.find('[data-action="toggle-layer"]').trigger('click')
    const items = wrapper.findAll('[data-action="select-migration"]')
    expect(items.map((i) => i.text())).toEqual([
      'V1_1__users.sql',
      'V2__todos.sql',
      'V10__tags.sql',
    ])
    await items[2].trigger('click')
    expect(wrapper.emitted('select-file')[0][0].fileId).toBe(3)
  })
})
