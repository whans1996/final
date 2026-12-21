import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import LandingHero from '../LandingHero.vue'
import * as authApi from '@/api/auth'

vi.mock('@/api/auth')
beforeEach(() => {
  vi.mocked(authApi.fetchSignupOptions).mockResolvedValue({ inviteRequired: true })
})

// 무대 자체는 LandingHeroStage.spec.js가 본다. 여기서는 자리·순서만 본다 (NU-1d: 투어는 히어로 아래 절로 옮겼다)
const stubs = {
  RouterLink: { props: ['to'], template: '<a :href="to"><slot /></a>' },
  LandingHeroStage: { template: '<div data-role="stage-stub" />' },
}
const mountHero = (props) => mount(LandingHero, { props, global: { stubs } })

describe('LandingHero 두 칸 배치 (WP-12b AC1)', () => {
  it('AC1 NU1d 1024px 이상은 글·무대 두 칸, 그 아래는 글 → 무대 순서 한 칸이다', () => {
    const w = mountHero()

    const grid = w.get('[data-role="hero-grid"]')
    expect(grid.classes()).toContain('grid')
    expect(grid.classes().some((c) => c.startsWith('lg:grid-cols-'))).toBe(true)
    expect(grid.classes().some((c) => /^(?:sm|md):grid-cols-/.test(c))).toBe(false)
    const children = grid.element.children
    expect(children).toHaveLength(2)
    expect(children[0].matches('[data-role="hero-copy"]')).toBe(true)
    expect(children[1].matches('[data-role="stage-stub"]')).toBe(true)
    expect(w.find('[data-role="tour-stub"]').exists()).toBe(false)
  })

  it('AC1 왼쪽 글에 h1·보조 문구·"무료로 시작하기"·"샘플 분석 보기"가 그대로 있다', () => {
    const w = mountHero()

    const copy = w.get('[data-role="hero-copy"]')
    expect(copy.get('h1').text()).toBe('AI가 만든 내 프로젝트, 면접에서 설명할 수 있게')
    expect(copy.text()).toContain('핵심 흐름을 따라 읽고 → 확인하고 → 내 말로 설명')
    expect(copy.get('[data-action="hero-signup"]').text()).toBe('무료로 시작하기')
    expect(copy.get('[data-action="show-sample"]').text()).toBe('샘플 분석 보기')
  })

  it('AC1 "샘플 분석 보기"를 누르면 show-sample을 낸다', async () => {
    const w = mountHero()

    await w.get('[data-action="show-sample"]').trigger('click')

    expect(w.emitted('show-sample')).toHaveLength(1)
  })

  it('AC1 알약 배지와 아이콘 줄이 없다', () => {
    const w = mountHero()

    const copy = w.get('[data-role="hero-copy"]')
    // 둥근 것은 눈썹 줄의 "?" 동그라미 하나뿐이다 (NU-1d 시안 Q-Landing). UX-9부터 버튼은 알약이라 버튼·링크는 뺀다
    const round = copy
      .findAll('.rounded-full')
      .filter((e) => !['A', 'BUTTON'].includes(e.element.tagName))
    expect(round).toHaveLength(1)
    expect(round[0].text()).toBe('?')
    expect(round[0].element.closest('[data-role="hero-eye"]')).not.toBeNull()
    expect(copy.find('ul').exists()).toBe(false)
    // 아이콘은 "샘플 분석 보기" 버튼의 화살표 하나뿐이다
    expect(copy.findAll('svg')).toHaveLength(1)
  })

  it('AC22 학습 흐름 점 목록 한 줄("AI로 만든 프로젝트를 내 지식으로 · …")이 없다 (흐름은 LandingSteps 한 번만)', () => {
    const copy = mountHero().get('[data-role="hero-copy"]')

    expect(copy.find('[data-role="hero-points"]').exists()).toBe(false)
    expect(copy.text()).not.toContain('AI로 만든 프로젝트를 내 지식으로')
    expect(copy.text()).not.toContain(' · ')
  })

  it('AC1 h1 형광펜 구절은 처음부터 칠해진 상태다 (형광펜 위 글자색)', () => {
    const mark = mountHero().get('h1 [data-highlight]')

    expect(mark.text()).toBe('면접에서 설명할 수 있게')
    expect(mark.classes()).toEqual(
      expect.arrayContaining([
        'from-highlight',
        'to-highlight',
        'bg-no-repeat',
        'box-decoration-clone',
        // NU-2 AC8 (J3): 띠는 폭 전체를 처음부터 칠하되 높이는 글자 아래쪽 1.04em만 (윗줄을 가리지 않게)
        'bg-size-[100%_1.04em]',
        'bg-position-[0_58%]',
        'text-on-highlight',
      ]),
    )
    expect(mark.classes()).not.toContain('bg-size-[0%_100%]')
  })

  it('NU-2 AC8 1024 이상에서 제목은 "AI가 만든 내 프로젝트, / 면접에서 설명할 / 수 있게" 세 줄로 나뉜다', () => {
    const h1 = mountHero().get('h1')
    const breaks = h1.findAll('br')
    expect(breaks).toHaveLength(2)
    for (const br of breaks) expect(br.classes()).toEqual(['hidden', 'lg:block'])
    const lines = h1.element.innerHTML
      .replace(/<!--[\s\S]*?-->/g, '')
      .split(/<br[^>]*>/)
      .map((part) =>
        part
          .replace(/<[^>]+>/g, '')
          .replace(/\s+/g, ' ')
          .trim(),
      )
    expect(lines).toEqual(['AI가 만든 내 프로젝트,', '면접에서 설명할', '수 있게'])
    // 읽는 글은 한 문장 그대로다
    expect(h1.text().replace(/\s+/g, ' ')).toBe('AI가 만든 내 프로젝트, 면접에서 설명할 수 있게')
    expect(h1.classes()).toContain('leading-[1.2]')
  })

  it('NU1d AC-D1 눈썹 줄 "왜 이 코드?"가 있다', () => {
    const copy = mountHero().get('[data-role="hero-copy"]')

    expect(copy.get('[data-role="hero-eye"]').text()).toContain('“왜 이 코드?”에 근거로 답해요')
  })

  it('AC22 히어로에 "이미 계정이 있다면 로그인" 안내가 없다 (로그인은 윗막대에만)', () => {
    const w = mountHero()

    expect(w.find('a[href="/login"]').exists()).toBe(false)
    expect(w.text()).not.toContain('이미 계정이 있다면')
  })
})

describe('LandingHero 초대제 안내 (AU-1 AC64)', () => {
  it('AU1 AC64 초대 코드가 필요하면 "무료로 시작하기" 아래에 초대제 안내 한 줄이 있다', async () => {
    const w = mountHero()
    await flushPromises()
    expect(w.get('[data-role="invite-note"]').text()).toBe(
      '지금은 초대 코드로 가입해요. 코드는 팀장·강사에게 받아요.',
    )
  })

  it('AU1 AC64 초대 코드가 필요 없거나 불러오지 못하면 안내를 숨긴다', async () => {
    vi.mocked(authApi.fetchSignupOptions).mockResolvedValue({ inviteRequired: false })
    const open = mountHero()
    await flushPromises()
    expect(open.find('[data-role="invite-note"]').exists()).toBe(false)

    vi.mocked(authApi.fetchSignupOptions).mockRejectedValue(new Error('network'))
    const failed = mountHero()
    await flushPromises()
    expect(failed.find('[data-role="invite-note"]').exists()).toBe(false)
  })
})
