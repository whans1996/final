import { afterEach, describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import { nextTick } from 'vue'
import ModuleUnderstandingBars from '../ModuleUnderstandingBars.vue'
import NcsUnderstandingBars from '../NcsUnderstandingBars.vue'
import {
  REDUCED,
  mockIntersectionObserver,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

const modules = [
  { layer: 'controller', total: 4, correctRate: 78 },
  { layer: 'mapper', total: 3, correctRate: 52 },
]
const mountBars = (props) =>
  mount(ModuleUnderstandingBars, {
    props: { modules, ...props },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })

afterEach(restoreBrowserMocks)

describe('이해도 막대 빛 (NU-1g AC-T5)', () => {
  it('NU1g AC-T5 glow면 들어올 때 막대가 0에서 값까지 자라고 빛이 한 번 지나간다', async () => {
    mockMatchMedia()
    const observers = mockIntersectionObserver()
    const wrapper = mountBars({ glow: true })
    await nextTick()
    const bars = () => wrapper.findAll('[data-role="bar"]')
    expect(bars()[0].attributes('style')).toContain('width: 0%')
    expect(wrapper.get('[data-role="bar-glint"]').classes()).toContain('-translate-x-[110%]')

    observers[0].emit(true)
    await nextTick()
    expect(bars()[0].attributes('style')).toContain('width: 78%')
    expect(bars()[1].attributes('style')).toContain('width: 52%')
    expect(bars()[1].attributes('style')).toContain('transition-delay: 0.27s')
    const glint = wrapper.findAll('[data-role="bar-glint"]')[0]
    expect(glint.attributes('aria-hidden')).toBe('true')
    expect(glint.classes()).toContain('translate-x-[110%]')
  })

  it('NU1g AC-G5 glow가 없으면(팀 분석) 조용히 값만큼 찬 막대이고 빛이 없다', () => {
    mockMatchMedia()
    mockIntersectionObserver()
    const wrapper = mountBars()
    expect(wrapper.get('[data-role="bar"]').attributes('style')).toContain('width: 78%')
    expect(wrapper.find('[data-role="bar-glint"]').exists()).toBe(false)
  })

  it('NU1g AC-G3 동작 줄이기면 들어오기 전에도 끝 상태다 (능력단위 막대도 같다)', () => {
    mockMatchMedia(REDUCED)
    mockIntersectionObserver()
    expect(mountBars({ glow: true }).get('[data-role="bar"]').attributes('style')).toContain(
      'width: 78%',
    )
    const ncs = mount(NcsUnderstandingBars, {
      props: {
        units: [
          { code: 'U1', name: '서버 프로그램 구현', subClass: '응용SW', total: 5, correctRate: 70 },
        ],
        glow: true,
      },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    expect(ncs.get('[data-role="bar"]').attributes('style')).toContain('width: 70%')
  })
})
