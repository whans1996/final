import { afterEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'
import BuddyFace from '@/components/way/BuddyFace.vue'
import WayBar from '@/components/way/WayBar.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import WayRoad from '@/components/way/WayRoad.vue'
import WaySign from '@/components/way/WaySign.vue'
import { faceOf } from '@/components/way/face'
import { POSES, Rig } from '@/components/way/rig'
import { fitDash, measure, roadLayout } from '@/components/way/road'

const reduceMotion = () =>
  vi.stubGlobal('matchMedia', () => ({
    matches: true,
    addEventListener() {},
    removeEventListener() {},
  }))
const body = (wrapper) => wrapper.get('[data-d]').attributes('d')
const straight = `M${POSES.ex.p[0]} ${POSES.ex.p[1]}`

afterEach(() => vi.unstubAllGlobals())

describe('물음표 캐릭터 (UX-18)', () => {
  it('UX18 AC3 done({ stay: true })면 물음표가 느낌표로 펴져 남는다', async () => {
    reduceMotion()
    const wrapper = mount(WayBuddy)
    expect(body(wrapper).startsWith(straight)).toBe(false)

    await wrapper.vm.done({ stay: true })

    expect(body(wrapper).startsWith(straight)).toBe(true)
  })

  it('UX18 AC3 틀린 동작이 끊기면 고개를 숙인 채로 걷지 않는다', async () => {
    // jsdom의 그림 틀 시각은 performance.now와 기준이 달라 직접 돌린다
    vi.stubGlobal('requestAnimationFrame', (f) => setTimeout(() => f(performance.now()), 5))
    const rig = new Rig(document.createElementNS('http://www.w3.org/2000/svg', 'g'), {
      still: true,
    })
    rig.s.pose = structuredClone(POSES.droop)
    await rig.halt()
    await new Promise((r) => setTimeout(r, 200))

    expect(rig.s.pose.p[0]).toBeCloseTo(POSES.q.p[0])
    expect(rig.s.pose.f).toEqual(POSES.q.f)
    rig.destroy()
  })

  it('UX18 AC4 동작 줄이기면 걷지 않고 바로 끝 자리로 옮긴다', async () => {
    reduceMotion()
    const frame = vi.spyOn(window, 'requestAnimationFrame')
    const move = vi.fn()
    const wrapper = mount(WayBuddy)

    await wrapper.vm.walk(move, 1000, 300)

    expect(move.mock.calls).toEqual([[1]])
    expect(frame).not.toHaveBeenCalled()
    frame.mockRestore()
  })

  it('UX18 AC4 장식이라 화면 낭독기는 읽지 않는다', () => {
    expect(mount(WayBuddy).attributes('aria-hidden')).toBe('true')
    expect(mount(WaySign).attributes('aria-hidden')).toBe('true')
    expect(mount(BuddyFace, { props: { name: '코드' } }).attributes('aria-hidden')).toBe('true')
  })

  it('얼굴은 같은 이름이면 늘 같고, label을 주면 이름을 읽는다', () => {
    expect(faceOf('길동')).toEqual(faceOf('길동'))
    const face = mount(BuddyFace, { props: { name: '길동', label: '길동' } })
    expect(face.attributes()).toMatchObject({ role: 'img', 'aria-label': '길동' })
  })
})

describe('진행 길 WayBar (UX-18)', () => {
  it('UX18 AC14 값만큼 길이 차고 진행 막대로 읽힌다', async () => {
    reduceMotion()
    const wrapper = mount(WayBar, {
      props: { value: 1, max: 4, label: '로그인 흐름', valueText: '4개 가운데 1개' },
    })
    expect(wrapper.attributes()).toMatchObject({
      role: 'progressbar',
      'aria-label': '로그인 흐름',
      'aria-valuenow': '1',
      'aria-valuemax': '4',
      'aria-valuetext': '4개 가운데 1개',
    })
    expect(wrapper.get('span').attributes('style')).toContain('width: 25%')

    await wrapper.setProps({ value: 3 })
    await nextTick()
    expect(wrapper.get('span').attributes('style')).toContain('width: 75%')
  })
})

describe('걷는 중에 값이 또 바뀔 때 (UX-18)', () => {
  // 걷기를 손으로 진행시키는 캐릭터
  const walks = []
  const halt = vi.fn()
  const Buddy = {
    template: '<i />',
    setup(_, { expose }) {
      expose({ halt, walk: (move) => new Promise((end) => walks.push({ move, end })) })
    },
  }
  const width = (w) => w.get('span').attributes('style')

  it('UX18 AC3 앞 걷기는 더 자리를 옮기지 않아 캐릭터가 튀지 않는다', async () => {
    const wrapper = mount(WayBar, {
      props: { value: 0, max: 4 },
      global: { stubs: { WayBuddy: Buddy } },
    })
    await wrapper.setProps({ value: 1 })
    walks[0].move(0.4)
    await nextTick()
    await wrapper.setProps({ value: 2 })
    walks[0].end()
    await nextTick()
    await nextTick()
    expect(width(wrapper)).toContain('width: 10%')
    walks[1].move(1)
    walks[0].move(0.5)
    await nextTick()
    expect(width(wrapper)).toContain('width: 50%')

    await wrapper.setProps({ value: 1 })
    expect(halt).toHaveBeenCalled()
    walks[1].move(0.9)
    await nextTick()
    expect(width(wrapper)).toContain('width: 25%')
  })
})

describe('정류장이 있는 큰 길 WayRoad (UX-18)', () => {
  const stops = [
    { label: '한눈에' },
    { label: '지도', to: '/map' },
    { label: '배우기', state: '다음에 할 일' },
  ]
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:all(.*)*', component: { template: '<p />' } }],
  })
  const road = (props = {}) =>
    mount(WayRoad, { props: { stops, at: 1, ...props }, global: { plugins: [router] } })

  it('UX18 AC8 정류장은 읽히는 목록이고 지금 자리·지나온 곳을 글로 알린다', () => {
    reduceMotion()
    const items = road().findAll('[data-role=road-stop]')

    expect(items.map((i) => i.text())).toEqual([
      '한눈에지나온 곳',
      '지도남은 곳',
      '배우기다음에 할 일',
    ])
    expect(items.map((i) => i.attributes('aria-current'))).toEqual([undefined, 'step', undefined])
    expect(items[1].get('a').attributes('href')).toBe('/map')
  })

  it('UX18 AC2 가로등과 별은 어두운 화면에서만 보이는 묶음(way-night)에 있다', () => {
    reduceMotion()
    expect(road().findAll('g.way-night')).toHaveLength(1)
  })
})

describe('길의 좌표 (road.js)', () => {
  it('넓으면 가로, 600px보다 좁으면 세로로 서고 정류장은 화면 안에 있다', () => {
    for (const width of [320, 390, 599, 600, 1040]) {
      const g = roadLayout({ count: 5, width })
      expect(g.vertical).toBe(width < 600)
      for (const [x, y] of g.stops) {
        expect(x).toBeGreaterThan(20)
        expect(x).toBeLessThan(width - 20)
        expect(y).toBeLessThan(g.height)
      }
    }
  })

  it('stopLength 자리의 점은 그 정류장이다', () => {
    const g = roadLayout({ count: 4, width: 900 })
    g.stops.forEach(([x, y], i) => {
      const [px, py] = g.at(g.stopLength[i])
      expect(Math.hypot(px - x, py - y)).toBeLessThan(1)
    })
  })

  it('점선은 길이에 딱 맞게 나눠 양 끝이 잘리지 않는다', () => {
    const { array, offset } = fitDash(500)
    const [dash, gap] = array.split(' ').map(Number)
    const n = Math.round((500 + 2 * offset + gap) / (dash + gap))
    expect(Math.abs(n * dash + (n - 1) * gap - (500 + 2 * offset))).toBeLessThan(2)
    const line = [
      [0, 0],
      [10, 0],
      [20, 0],
      [30, 0],
    ]
    expect(Math.round(measure([line]).total)).toBe(30)
  })
})
