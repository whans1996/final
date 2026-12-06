import { afterEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { readonly, ref } from 'vue'

const reduced = ref(false)
vi.mock('@/composables/useReducedMotion', () => ({ useReducedMotion: () => readonly(reduced) }))

const { default: StepRail } = await import('@/components/common/StepRail.vue')

const steps = [
  { key: 'controller', label: '컨트롤러' },
  { key: 'service', label: '서비스' },
  { key: 'mapper', label: '매퍼' },
  { key: 'db', label: 'DB' },
]

let wrapper
function mountRail(modelValue = 'mapper') {
  wrapper = mount(StepRail, {
    attachTo: document.body,
    props: {
      steps,
      label: '요청 흐름',
      modelValue,
      'onUpdate:modelValue': (v) => wrapper.setProps({ modelValue: v }),
    },
  })
  return wrapper
}

const stations = () => wrapper.findAll('[data-station]')
const shapes = () => wrapper.findAll('[data-shape]').map((s) => s.attributes('data-shape'))

afterEach(() => {
  wrapper?.unmount()
  reduced.value = false
})

// WP-12a AC3: 선로 단계 표시
describe('StepRail (WP-12a AC3)', () => {
  it('AC3 지나온 정거장은 작은 ■, 지금은 큰 ■, 남은 곳은 □로 그리고 선 하나로 잇는다', () => {
    mountRail('mapper')
    expect(shapes()).toEqual(['past', 'past', 'current', 'future'])
    const marks = wrapper.findAll('[data-shape]')
    expect(marks[0].classes()).toEqual(expect.arrayContaining(['size-2', 'bg-text']))
    expect(marks[2].classes()).toEqual(expect.arrayContaining(['size-3.5', 'bg-text']))
    expect(marks[3].classes()).toEqual(expect.arrayContaining(['size-3', 'border', 'border-text']))
    expect(marks[3].classes()).not.toContain('bg-text')
    // 정거장 사이 선 3개: 지나온 2개는 칠함, 남은 1개는 흐린 선
    const segments = wrapper.findAll('[data-segment]')
    expect(segments.map((s) => s.attributes('data-filled'))).toEqual(['true', 'true', 'false'])
  })

  it('AC3 지금 정거장은 aria-current="step"이고 접근 이름이 순서·이름·상태를 읽는다', () => {
    mountRail('mapper')
    expect(stations().map((s) => s.attributes('aria-label'))).toEqual([
      '단계 1/4 컨트롤러(지나옴)',
      '단계 2/4 서비스(지나옴)',
      '단계 3/4 매퍼(지금)',
      '단계 4/4 DB(남음)',
    ])
    expect(stations()[2].attributes('aria-current')).toBe('step')
    expect(stations()[1].attributes('aria-current')).toBeUndefined()
    expect(wrapper.find('ol').attributes('aria-label')).toBe('요청 흐름')
    // 색이 아니라 모양: 형광펜·상태 색 클래스를 쓰지 않는다
    expect(wrapper.html()).not.toMatch(/bg-highlight|text-(?:success|warning|info|danger)/)
  })
})

// WP-12a AC4: 누르기·←→·움직임 1
describe('StepRail 이동 (WP-12a AC4)', () => {
  it('AC4 정거장을 누르면 그 단계를 내보낸다', async () => {
    mountRail('service')
    await stations()[3].trigger('click')
    expect(wrapper.emitted('update:modelValue')).toEqual([['db']])
    expect(shapes()).toEqual(['past', 'past', 'past', 'current'])
  })

  it('AC4 ←·→로 옆 단계로 옮기고 첫·끝에서 멈춘다, 포커스도 따라간다', async () => {
    mountRail('controller')
    stations()[0].element.focus()
    await stations()[0].trigger('keydown', { key: 'ArrowLeft' })
    expect(wrapper.emitted('update:modelValue')).toBeUndefined()
    await stations()[0].trigger('keydown', { key: 'ArrowRight' })
    expect(wrapper.emitted('update:modelValue')).toEqual([['service']])
    expect(document.activeElement).toBe(stations()[1].element)
    // 지금 정거장만 Tab으로 들어간다 (roving tabindex)
    expect(stations().map((s) => s.attributes('tabindex'))).toEqual(['-1', '0', '-1', '-1'])

    wrapper.unmount()
    mountRail('db')
    await stations()[3].trigger('keydown', { key: 'ArrowRight' })
    expect(wrapper.emitted('update:modelValue')).toBeUndefined()
  })

  it('AC4 움직임 1: 지나온 선은 칠하기, 지금 정거장은 커지기 클래스를 쓴다', () => {
    mountRail('mapper')
    const segments = wrapper.findAll('[data-segment-fill]')
    expect(segments[0].classes()).toContain('motion-rail-fill')
    expect(wrapper.findAll('[data-shape]')[2].classes()).toContain('motion-rail-pop')
    expect(wrapper.findAll('[data-shape]')[1].classes()).not.toContain('motion-rail-pop')
  })

  it('AC4 동작 줄이기면 움직임 클래스 없이 최종 상태로 바로 그린다', () => {
    reduced.value = true
    mountRail('mapper')
    expect(wrapper.html()).not.toMatch(/motion-rail-/)
    expect(shapes()).toEqual(['past', 'past', 'current', 'future'])
  })
})

describe('StepRail 긴 이름 (WP-12b AC2 화면 점검)', () => {
  it('AC2 정거장 버튼은 칸 폭을 넘지 않고(max-w-full) 긴 이름은 말줄임한다', () => {
    const w = mountRail()

    for (const station of w.findAll('[data-station]')) {
      expect(station.classes()).toEqual(expect.arrayContaining(['min-w-0', 'max-w-full']))
      // 버튼의 마지막 자식이 이름이다 (앞은 정거장 모양)
      expect([...station.element.lastElementChild.classList]).toEqual(
        expect.arrayContaining(['max-w-full', 'truncate']),
      )
    }
  })
})
