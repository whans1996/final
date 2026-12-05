import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import LandingHero from '../LandingHero.vue'

const stubs = { RouterLink: { props: ['to'], template: '<a :href="to"><slot /></a>' } }
const mountHero = (props) => mount(LandingHero, { props, global: { stubs } })

describe('LandingHero 형광펜 (U-1d AC2·AC7)', () => {
  it('AC2 제목의 "내가 설명할 수 있게"를 형광펜으로 감싸고 제목 글은 그대로다', () => {
    const w = mountHero({ motion: true })

    expect(w.get('h1').text()).toBe('AI가 쓴 코드, 이제 내가 설명할 수 있게')
    const mark = w.get('h1 [data-highlight]')
    expect(mark.text()).toBe('내가 설명할 수 있게')
    expect(mark.classes()).toEqual(
      expect.arrayContaining([
        'from-highlight',
        'to-highlight',
        'bg-no-repeat',
        'box-decoration-clone',
      ]),
    )
  })

  it('AC2 연출 켜짐이면 칠해지지 않은 상태(bg-size 0%)로 시작한다', () => {
    const mark = mountHero({ motion: true }).get('[data-highlight]')

    expect(mark.classes()).toContain('bg-size-[0%_100%]')
    expect(mark.classes()).not.toContain('bg-size-[100%_100%]')
  })

  it('AC7 연출 꺼짐이면(기본값) 처음부터 칠해져 있다', () => {
    const mark = mountHero({}).get('[data-highlight]')

    expect(mark.classes()).toContain('bg-size-[100%_100%]')
    expect(mark.classes()).not.toContain('bg-size-[0%_100%]')
  })

  it('UV1 AC6 연출 켜짐이면 칠하기 전에는 상속 글자색이고(다크 바탕에 묻히지 않게), 꺼짐이면 text-on-highlight다', () => {
    expect(mountHero({ motion: true }).get('[data-highlight]').classes()).not.toContain(
      'text-on-highlight',
    )
    expect(mountHero({}).get('[data-highlight]').classes()).toContain('text-on-highlight')
  })
})
