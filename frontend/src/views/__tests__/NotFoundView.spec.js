import { afterEach, describe, expect, it, vi } from 'vitest'
import { nextTick } from 'vue'
import NotFoundView from '@/views/NotFoundView.vue'
import {
  REDUCED,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'
import { mountAt } from './viewTestUtils'

const nextFrame = () => new Promise((resolve) => requestAnimationFrame(resolve))

afterEach(restoreBrowserMocks)

describe('NotFoundView 물음길 모양 (NU-1h AC-H2)', () => {
  it('NU1h AC-H2 끊긴 길 그림(장식) + 제목 + 한 줄 + "홈으로" 링크를 보인다', async () => {
    const { wrapper } = await mountAt(NotFoundView, '/no-such-page')

    expect(wrapper.find('[data-role="broken-path"]').attributes('aria-hidden')).toBe('true')
    expect(wrapper.find('h1').text()).toBe('페이지를 찾을 수 없어요')
    expect(wrapper.text()).toContain('주소가 바뀌었거나 지워진 페이지예요.')
    const home = wrapper.find('a[href="/"]')
    expect(home.text()).toBe('홈으로')
  })

  it('NU1h AC-H2 연출: 들어오면 길을 한 번 그리고, 끊긴 자리가 나타난 뒤 빛 점이 한 번 되돌아간다', async () => {
    mockMatchMedia({})
    const { wrapper } = await mountAt(NotFoundView, '/no-such-page')

    expect(wrapper.find('[data-role="path-line"]').attributes('style')).toContain('vn-draw 1600ms')
    expect(wrapper.find('[data-role="path-break"]').classes()).toContain('opacity-0')
    expect(wrapper.find('[data-role="path-back"]').exists()).toBe(false)

    await nextFrame()
    await nextTick()
    expect(wrapper.find('[data-role="path-break"]').classes()).toContain('opacity-100')
    expect(wrapper.find('[data-role="path-gap"]').text()).toBe('여기서 끊겼어요')
    const back = wrapper.find('[data-role="path-back"]').attributes('style')
    expect(back).toContain('vn-glow-once')
    expect(back).not.toContain('infinite')
  })

  it('NU1h AC-H2 동작 줄이기면 끊긴 길이 끝 상태로 바로 보이고 빛 점이 없다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountAt(NotFoundView, '/no-such-page')

    const line = wrapper.find('[data-role="path-line"]').attributes('style')
    expect(line).toContain('stroke-dashoffset: 0')
    expect(line).not.toContain('vn-draw')
    expect(wrapper.find('[data-role="path-break"]').classes()).toContain('opacity-100')
    expect(wrapper.find('[data-role="path-gap"]').classes()).toContain('opacity-100')
    await nextFrame()
    await nextTick()
    expect(wrapper.find('[data-role="path-back"]').exists()).toBe(false)
  })

  it('NU1h AC-H2 다음 프레임 전에 떠나면 예약한 프레임을 지운다 (reviewer)', async () => {
    mockMatchMedia({})
    const raf = vi.spyOn(window, 'requestAnimationFrame').mockReturnValue(77)
    const cancel = vi.spyOn(window, 'cancelAnimationFrame').mockImplementation(() => {})
    try {
      const { wrapper } = await mountAt(NotFoundView, '/no-such-page')
      expect(raf).toHaveBeenCalled()
      wrapper.unmount()
      expect(cancel).toHaveBeenCalledWith(77)
    } finally {
      raf.mockRestore()
      cancel.mockRestore()
    }
  })
})
