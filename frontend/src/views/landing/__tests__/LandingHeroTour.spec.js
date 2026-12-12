import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import sample from '../sample.json'

const reduced = { value: false }
vi.mock('@/composables/useReducedMotion', () => ({ useReducedMotion: () => reduced }))

const { default: LandingHeroTour, STEP_MS, codeWindow } = await import('../LandingHeroTour.vue')

const concepts = sample.concepts.items.slice(0, 3)
const fileName = (path) => path.split('/').at(-1)

let wrapper
function mountTour(props = {}) {
  wrapper = mount(LandingHeroTour, { props, attachTo: document.body })
  return wrapper
}

const root = (w) => w.get('[data-tour-step]')
const step = (w) => root(w).attributes('data-tour-step')
const state = (w) => root(w).attributes('data-tour-state')
const toggle = (w) => w.get('[data-action="tour-toggle"]')
const stations = (w) => w.findAll('[data-station]')

async function advance(ms) {
  vi.advanceTimersByTime(ms)
  await nextTick()
}

function setHidden(hidden) {
  Object.defineProperty(document, 'visibilityState', {
    configurable: true,
    get: () => (hidden ? 'hidden' : 'visible'),
  })
  document.dispatchEvent(new Event('visibilitychange'))
}

let fetchSpy
beforeEach(() => {
  vi.useFakeTimers()
  reduced.value = false
  fetchSpy = vi.spyOn(globalThis, 'fetch').mockImplementation(() => {
    throw new Error('투어는 서버를 부르지 않는다')
  })
})
afterEach(() => {
  wrapper?.unmount()
  wrapper = null
  setHidden(false)
  fetchSpy.mockRestore()
  vi.useRealTimers()
  document.body.innerHTML = ''
})

describe('LandingHeroTour 패널 (WP-12b AC2)', () => {
  it('AC2 단계는 concepts.items 순서의 개념 3개이고 선로 정거장 이름이 개념 이름이다', () => {
    const w = mountTour()

    expect(stations(w)).toHaveLength(3)
    stations(w).forEach((s, i) => expect(s.text()).toContain(concepts[i].concept.name))
    expect(step(w)).toBe('1')
  })

  it('AC2 미니 코드 지도: 샘플 파일 3개를 고정폭 이름 노드로, 세 파일 사이 선(7→12)만 잇는다', () => {
    const w = mountTour()

    const nodes = w.findAll('[data-map-node]')
    expect(nodes.map((n) => n.attributes('data-map-node'))).toEqual(
      sample.files.map((f) => String(f.id)),
    )
    nodes.forEach((n, i) => {
      expect(n.text()).toContain(fileName(sample.files[i].path))
      expect(n.classes()).toContain('font-mono')
    })
    const edges = w.findAll('[data-map-edge]')
    expect(edges.map((e) => e.attributes('data-map-edge'))).toEqual(['7-12'])
    expect(edges[0].classes()).toContain('h-px')
  })

  it('AC2 지금 단계 개념의 파일 노드만 잉크 바탕·흰 글자이고 나머지는 흐린 선이다', () => {
    const w = mountTour()

    const current = w.get(`[data-map-node="${concepts[0].fileId}"]`)
    expect(current.classes()).toEqual(expect.arrayContaining(['bg-text', 'text-on-solid']))
    expect(current.attributes('data-current')).toBe('true')
    for (const other of w.findAll('[data-map-node]').filter((n) => n !== current)) {
      if (other.attributes('data-map-node') === String(concepts[0].fileId)) continue
      expect(other.classes()).toEqual(expect.arrayContaining(['border-border', 'text-text-muted']))
      expect(other.classes()).not.toContain('bg-text')
    }
  })

  it('AC2 지금 파일 경로 한 줄과 코드 창(최대 8줄, 줄 번호, 근거 줄 hl-sweep)이 있다', () => {
    const w = mountTour()

    expect(w.get('[data-role="tour-path"]').text()).toContain(concepts[0].filePath)
    const lines = w.findAll('[data-line]')
    expect(lines.length).toBeGreaterThan(0)
    expect(lines.length).toBeLessThanOrEqual(8)
    // L25-L30 → 25~30이 형광펜, 앞뒤 줄은 형광펜이 아니다
    const marked = lines.filter((l) => l.classes().includes('hl-sweep'))
    expect(marked.map((l) => Number(l.attributes('data-line')))).toEqual([25, 26, 27, 28, 29, 30])
    expect(lines.some((l) => !l.classes().includes('hl-sweep'))).toBe(true)
    expect(lines[0].get('[data-line-no]').text()).toBe(lines[0].attributes('data-line'))
    expect(w.get('[data-line="25"]').text()).toContain('@SpringBootApplication')
  })

  it('AC4 재생·일시정지 버튼은 좁은 화면에서도 줄어들거나 꺾이지 않는다', () => {
    expect(toggle(mountTour()).classes()).toEqual(
      expect.arrayContaining(['shrink-0', 'whitespace-nowrap']),
    )
  })

  it('AC2 설명 한 줄은 개념 이름 + contextNote다', () => {
    const w = mountTour()

    const note = w.get('[data-role="tour-note"]')
    expect(note.text()).toContain(concepts[0].concept.name)
    expect(note.text()).toContain(concepts[0].contextNote)
  })

  it('AC2 서버를 부르지 않는다', async () => {
    const w = mountTour()
    await advance(STEP_MS * 4)

    expect(fetchSpy).not.toHaveBeenCalled()
    expect(w.exists()).toBe(true)
  })

  it('AC2 codeWindow: 근거 줄 앞뒤를 포함해 최대 8줄이고 파일 끝 빈 줄은 세지 않는다', () => {
    const lines = Array.from({ length: 26 }, (_, i) => `l${i + 1}`)
    const long = Array.from({ length: 40 }, (_, i) => `l${i + 1}`)
    expect(codeWindow(long, { start: 25, end: 30 })).toEqual({ start: 24, end: 31 })
    expect(codeWindow(lines, { start: 24, end: 24 })).toEqual({ start: 19, end: 26 })
    expect(codeWindow(lines, { start: 2, end: 2 })).toEqual({ start: 1, end: 8 })
    expect(codeWindow(lines, { start: 3, end: 20 })).toEqual({ start: 3, end: 10 })
  })
})

describe('LandingHeroTour 자동 재생 (WP-12b AC3)', () => {
  it('AC3 단계당 약 3초(움직임 + 2.5초 쉼)마다 다음 단계로, 마지막 뒤에는 처음으로 돌아간다', async () => {
    const w = mountTour()
    expect(STEP_MS).toBeGreaterThanOrEqual(2500 + 500)
    expect(STEP_MS).toBeLessThanOrEqual(3200)
    expect(state(w)).toBe('playing')

    await advance(STEP_MS - 1)
    expect(step(w)).toBe('1')
    await advance(1)
    expect(step(w)).toBe('2')
    expect(w.get('[data-role="tour-note"]').text()).toContain(concepts[1].concept.name)
    expect(w.get(`[data-map-node="${concepts[1].fileId}"]`).attributes('data-current')).toBe('true')
    await advance(STEP_MS)
    expect(step(w)).toBe('3')
    await advance(STEP_MS)
    expect(step(w)).toBe('1')
  })
})

describe('LandingHeroTour 멈춤 (WP-12b AC4)', () => {
  it('AC4 "일시정지"를 누르면 멈추고 "재생"이 되며, 다시 누르면 이어 간다', async () => {
    const w = mountTour()

    expect(toggle(w).text()).toBe('일시정지')
    await toggle(w).trigger('click')
    expect(state(w)).toBe('paused')
    expect(toggle(w).text()).toBe('재생')
    await advance(STEP_MS * 3)
    expect(step(w)).toBe('1')

    await toggle(w).trigger('click')
    expect(state(w)).toBe('playing')
    expect(toggle(w).text()).toBe('일시정지')
    await advance(STEP_MS)
    expect(step(w)).toBe('2')
  })

  it('AC4 마우스를 올리면 잠시 멈추고 벗어나면 이어 간다', async () => {
    const w = mountTour()

    await root(w).trigger('mouseenter')
    expect(state(w)).toBe('paused')
    await advance(STEP_MS * 2)
    expect(step(w)).toBe('1')

    await root(w).trigger('mouseleave')
    expect(state(w)).toBe('playing')
    await advance(STEP_MS)
    expect(step(w)).toBe('2')
  })

  it('AC4 패널 안으로 포커스가 오면 잠시 멈추고, 패널 밖으로 나가면 이어 간다 (안에서 옮기면 그대로)', async () => {
    const w = mountTour()
    const outside = document.createElement('button')
    document.body.appendChild(outside)

    toggle(w).element.focus()
    await nextTick()
    expect(state(w)).toBe('paused')

    stations(w)[0].element.focus()
    await nextTick()
    expect(state(w)).toBe('paused')

    outside.focus()
    await nextTick()
    expect(state(w)).toBe('playing')
  })

  it('AC4 버튼으로 멈춘 상태면 마우스가 벗어나도 멈춘 채다', async () => {
    const w = mountTour()

    await root(w).trigger('mouseenter')
    await toggle(w).trigger('click')
    await root(w).trigger('mouseleave')

    expect(state(w)).toBe('paused')
    await advance(STEP_MS * 2)
    expect(step(w)).toBe('1')
  })

  it('AC4 "재생"을 누르면 마우스·포커스가 패널 안에 있어도 바로 이어 간다', async () => {
    const w = mountTour()

    await root(w).trigger('mouseenter')
    toggle(w).element.focus()
    await toggle(w).trigger('click')
    expect(state(w)).toBe('paused')

    await toggle(w).trigger('click')
    expect(state(w)).toBe('playing')
    await advance(STEP_MS)
    expect(step(w)).toBe('2')
  })

  it('AC4 정거장을 누르면 그 단계로 가고 멈춘다', async () => {
    const w = mountTour()

    await stations(w)[2].trigger('click')
    expect(step(w)).toBe('3')
    expect(state(w)).toBe('paused')
    expect(toggle(w).text()).toBe('재생')
    await root(w).trigger('mouseleave')
    await advance(STEP_MS * 2)
    expect(step(w)).toBe('3')
  })

  it('AC4 정거장에서 →를 누르면 다음 단계로 가고 멈춘다', async () => {
    const w = mountTour()

    await stations(w)[0].trigger('keydown', { key: 'ArrowRight' })
    expect(step(w)).toBe('2')
    expect(state(w)).toBe('paused')
  })

  it('AC4 탭이 숨겨지면 멈추고 다시 보이면 이어 간다', async () => {
    const w = mountTour()

    setHidden(true)
    await nextTick()
    expect(state(w)).toBe('paused')
    await advance(STEP_MS * 2)
    expect(step(w)).toBe('1')

    setHidden(false)
    await nextTick()
    expect(state(w)).toBe('playing')
    await advance(STEP_MS)
    expect(step(w)).toBe('2')
  })

  it('AC4 화면을 떠나면 타이머와 visibilitychange 구독이 남지 않는다', async () => {
    const remove = vi.spyOn(document, 'removeEventListener')
    const w = mountTour()

    w.unmount()
    wrapper = null

    expect(vi.getTimerCount()).toBe(0)
    expect(remove).toHaveBeenCalledWith('visibilitychange', expect.any(Function))
    remove.mockRestore()
  })
})

describe('LandingHeroTour 움직임 끄기 (WP-12b AC5)', () => {
  it('AC5 동작 줄이기면 근거 줄은 움직임 없이 칠해지고 자동 재생은 단계만 넘긴다', async () => {
    reduced.value = true
    const w = mountTour()

    const marked = w.findAll('[data-line]').filter((l) => l.classes().includes('bg-highlight-line'))
    expect(marked).toHaveLength(6)
    expect(w.find('.hl-sweep').exists()).toBe(false)
    expect(state(w)).toBe('playing')
    await advance(STEP_MS)
    expect(step(w)).toBe('2')
  })

  it('AC5 still(?motion=off)이면 자동 재생 없이 1단계에서 멈춘 채, 형광펜이 칠해져 나온다', async () => {
    const w = mountTour({ still: true })

    expect(state(w)).toBe('paused')
    expect(step(w)).toBe('1')
    expect(toggle(w).text()).toBe('재생')
    expect(w.find('.hl-sweep').exists()).toBe(false)
    expect(
      w.findAll('[data-line]').filter((l) => l.classes().includes('bg-highlight-line')),
    ).toHaveLength(6)
    await advance(STEP_MS * 3)
    expect(step(w)).toBe('1')
  })

  it('AC5 설명 교체 전환은 동작 줄이기면 꺼진다', () => {
    reduced.value = true
    const w = mountTour()

    expect(w.get('[data-role="tour-note"]').attributes('data-motion')).toBe('off')
  })
})
