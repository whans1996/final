// 함께하는 사람 행 (NU-1h AC-H1, 시안 Q-Social 사람). 팔로우를 누르면 체크를 한 번 그린다
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import PersonRow from '@/components/people/PersonRow.vue'
import * as followsApi from '@/api/follows'
import {
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/follows')

const person = (partial) => ({
  id: 31,
  nickname: 'devmin',
  level: 'JUNIOR',
  bio: null,
  followerCount: 3,
  following: false,
  reason: 'POPULAR',
  ...partial,
})

const mountRow = (partial) =>
  mount(PersonRow, {
    props: { person: person(partial) },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })

const button = (wrapper) => wrapper.find('[data-action="toggle-follow"]')
const check = (wrapper) => wrapper.find('[data-role="follow-check"] path')

describe('PersonRow (NU-1h AC-H1)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    followsApi.follow.mockResolvedValue({ following: true, followerCount: 4 })
  })
  afterEach(restoreBrowserMocks)

  it('NU1h AC-H1 머리 글자·닉네임·수준 칩·이유·팔로우 버튼을 보드 선택자로 보인다', () => {
    const wrapper = mountRow()
    expect(wrapper.find('[data-person-id="31"]').exists()).toBe(true)
    expect(wrapper.find('span[aria-hidden="true"]').text()).toBe('D')
    expect(wrapper.find('[data-role="reason"]').text()).toBe('팔로워가 많은 회원')
    expect(button(wrapper).attributes('aria-pressed')).toBe('false')
    expect(check(wrapper).exists()).toBe(false)
  })

  it('NU1h AC-H1 처음부터 팔로잉이면 체크가 그려진 채로 있고 움직이지 않는다', () => {
    mockMatchMedia({})
    const wrapper = mountRow({ following: true })
    expect(check(wrapper).attributes('style')).toContain('stroke-dashoffset: 0')
    expect(check(wrapper).attributes('style')).not.toContain('animation')
  })

  it('NU1h AC-H1 팔로우를 누르면 체크를 한 번 그린다', async () => {
    mockMatchMedia({})
    const wrapper = mountRow()
    await button(wrapper).trigger('click')
    await flushPromises()
    expect(button(wrapper).attributes('aria-pressed')).toBe('true')
    expect(check(wrapper).attributes('style')).toContain('vn-draw 450ms')
  })

  it('NU1h AC-H1 동작 줄이기면 누른 뒤 체크가 바로 다 보인다', async () => {
    mockMatchMedia(REDUCED)
    const wrapper = mountRow()
    await button(wrapper).trigger('click')
    await flushPromises()
    expect(check(wrapper).attributes('style')).toContain('stroke-dashoffset: 0')
    expect(check(wrapper).attributes('style')).not.toContain('animation')
  })
})
