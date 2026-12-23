import { describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { curlTo, curlUp } from '../curl'
import QWay from '../QWay.vue'

const ends = (d) => {
  const list = d
    .slice(1)
    .split('L')
    .map((p) => p.split(' ').map(Number))
  return [list[0], list.at(-1), list]
}

describe('물음표 곡선 (UX-17 AC4)', () => {
  it('펴면(0) 앞 역에서 다음 역까지 곧은 길 하나가 된다', () => {
    const [hook, stem] = curlTo(0, 200, 50, 120, 0.4)
    expect(ends(hook)[0]).toEqual([80, 50])
    expect(ends(stem)[1]).toEqual([200, 50])
    for (const [, y] of [...ends(hook)[2], ...ends(stem)[2]]) expect(y).toBe(50)
  })

  it('말면(1) 다음 역 앞에 물음표로 서고, 고리와 밑동은 언제나 이어져 있다', () => {
    for (const c of [1, 0.7, 0.3, 0]) {
      const [hook, stem] = curlTo(c, 200, 50, 120, 0.4)
      expect(ends(hook)[1]).toEqual(ends(stem)[0])
      expect(ends(stem)[1]).toEqual([200, 50])
    }
    const top = Math.min(...ends(curlTo(1, 200, 50, 120, 0.4)[0])[2].map(([, y]) => y))
    expect(top).toBeLessThan(50 - 35)
  })

  it('첫 화면 물음표는 펴면 밑동에서 곧게 선다', () => {
    const list = ends(curlUp(0, 10, 100, 1))[2]
    for (const [x] of list) expect(x).toBeCloseTo(10, 0)
  })
})

describe('QWay (UX-17 AC4·AC6·AC11)', () => {
  const stops = [
    { label: '로그인', state: 'done' },
    { label: '회원가입', state: 'now' },
    { label: '삭제', state: 'todo' },
  ]

  it('상태를 색 말고 글로도 알린다: 순서 목록 + 지금 역 aria-current', () => {
    const wrapper = mount(QWay, { props: { stops, label: '설명할 수 있는 흐름' } })
    expect(wrapper.get('ol').attributes('aria-label')).toBe('설명할 수 있는 흐름')
    expect(wrapper.findAll('li').map((li) => li.text())).toEqual([
      '로그인 (끝냄)',
      '회원가입 (지금)',
      '삭제 (아직)',
    ])
    expect(wrapper.get('[aria-current=step]').text()).toContain('회원가입')
    expect(wrapper.get('svg').attributes('aria-hidden')).toBe('true')
  })

  it('AC11 동작 줄이기면 움직이지 않고 바로 펴진 길이다', async () => {
    vi.stubGlobal('matchMedia', () => ({
      matches: true,
      addEventListener() {},
      removeEventListener() {},
    }))
    const wrapper = mount(QWay, { props: { stops } })
    await wrapper.setProps({ stops: stops.map((s) => ({ ...s, state: 'done' })) })
    const y = new Set(
      wrapper
        .findAll('path.stroke-way')
        .flatMap((p) => ends(p.attributes('d'))[2].map(([, v]) => v)),
    )
    expect(y.size).toBe(1)
    vi.unstubAllGlobals()
  })
})
