import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import QCodeMap3D from '../QCodeMap3D.vue'
import { REDUCED, mockMatchMedia, restoreBrowserMocks } from './motionEnv'

const layers = [
  { name: '필터·설정', files: ['JwtTokenFilter.java', 'SecurityConfig.java'] },
  { name: '컨트롤러', files: ['ArticleController.java'] },
  { name: '서비스', files: ['ArticleService.java'] },
  { name: '저장소·DB', files: ['ArticleMapper.xml'] },
]

const dot = (wrapper) => wrapper.get('[data-role="request-dot"]')
const planeZ = (wrapper, name) =>
  wrapper
    .get(`[data-layer="${name}"]`)
    .attributes('style')
    .match(/translateZ\((-?\d+)px\)/)[1]

afterEach(restoreBrowserMocks)

describe('QCodeMap3D (NU-1b AC-B6)', () => {
  it('NU1b AC-B6 층 판이 CSS 3D(rotateX(60deg) rotateZ(-38deg))로 쌓이고, 판 전체는 aria-hidden이다', () => {
    const wrapper = mount(QCodeMap3D, { props: { layers } })
    expect(wrapper.attributes('aria-hidden')).toBe('true')
    expect(wrapper.get('[data-role="map"]').attributes('style')).toContain(
      'rotateX(60deg) rotateZ(-38deg)',
    )

    const planes = wrapper.findAll('[data-layer]')
    expect(planes.map((p) => p.attributes('data-layer'))).toEqual(layers.map((l) => l.name))
    // 첫 층이 맨 위
    const zs = layers.map((l) => Number(planeZ(wrapper, l.name)))
    expect(zs).toEqual([...zs].sort((a, b) => b - a))
    expect(new Set(zs).size).toBe(layers.length)

    expect(wrapper.findAll('[data-file]').map((t) => t.attributes('data-file'))).toEqual(
      layers.flatMap((l) => l.files),
    )
  })

  it('NU1b AC-B6 current 타일이 떠오르고 요청 점이 그 층으로 0.5초에 옮겨 간다', async () => {
    const wrapper = mount(QCodeMap3D, {
      props: { layers, current: { layer: '서비스', file: 'ArticleService.java' } },
    })
    const tile = wrapper.get('[data-file="ArticleService.java"]')
    expect(tile.attributes('data-current')).toBe('true')
    expect(tile.attributes('style')).toMatch(/translateZ\(\d+px\)/)
    expect(wrapper.findAll('[data-current="true"]')).toHaveLength(1)

    expect(dot(wrapper).attributes('data-layer-at')).toBe('서비스')
    expect(dot(wrapper).attributes('style')).toContain(`translateZ(${planeZ(wrapper, '서비스')}px)`)
    expect(dot(wrapper).attributes('style')).toMatch(/transition: transform 0\.5s/)

    // 층 번호로도 고른다
    await wrapper.setProps({ current: { layer: 1, file: 'ArticleController.java' } })
    expect(dot(wrapper).attributes('data-layer-at')).toBe('컨트롤러')
    expect(wrapper.get('[data-file="ArticleController.java"]').attributes('data-current')).toBe(
      'true',
    )
  })

  it('NU1b AC-B6 current 파일은 maxFiles를 넘어도 보이고, 이름이 같은 파일이 있어도 하나만 떠오른다', () => {
    const many = [
      { name: '서비스', files: ['a.js', 'index.js', 'b.js', 'index.js', 'c.js', 'target.js'] },
    ]
    const wrapper = mount(QCodeMap3D, {
      props: { layers: many, current: { layer: 0, file: 'target.js' }, maxFiles: 4 },
    })
    const files = wrapper.findAll('[data-file]').map((t) => t.attributes('data-file'))
    expect(files).toHaveLength(4)
    expect(files[3]).toBe('target.js')

    const dup = mount(QCodeMap3D, {
      props: { layers: many, current: { layer: 0, file: 'index.js' } },
    })
    expect(dup.findAll('[data-current="true"]')).toHaveLength(1)
  })

  it('NU1b AC-B6 current가 없으면 요청 점이 없다', () => {
    const wrapper = mount(QCodeMap3D, { props: { layers } })
    expect(wrapper.find('[data-role="request-dot"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-current="true"]')).toHaveLength(0)
  })

  it('NU1b AC-B6 AC-G3 동작 줄이기면 점이 바로 그 층에 있고 타일은 색만 바뀐다', () => {
    mockMatchMedia(REDUCED)
    const wrapper = mount(QCodeMap3D, {
      props: { layers, current: { layer: '서비스', file: 'ArticleService.java' } },
    })
    expect(dot(wrapper).attributes('style')).toContain(`translateZ(${planeZ(wrapper, '서비스')}px)`)
    expect(dot(wrapper).attributes('style')).not.toContain('transition: transform')

    const tile = wrapper.get('[data-file="ArticleService.java"]')
    expect(tile.attributes('data-current')).toBe('true')
    expect(tile.attributes('style') ?? '').not.toContain('translateZ')
    expect(tile.classes()).toContain('bg-evidence')
  })
})
