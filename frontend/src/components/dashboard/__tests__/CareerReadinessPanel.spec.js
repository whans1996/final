import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import CareerReadinessPanel from '@/components/dashboard/CareerReadinessPanel.vue'
import * as careerApi from '@/api/career'

vi.mock('@/api/career')

function readiness(partial = {}) {
  return {
    set: true,
    jobRole: 'BACKEND',
    jobRoleName: '백엔드',
    company: '왜이코드',
    interviewDate: null,
    posting: {
      hasPosting: true,
      total: 3,
      ready: 2,
      proven: 1,
      keywords: [
        { keyword: 'Spring', conceptId: 11, name: 'IoC 컨테이너와 빈', status: 'PROVEN' },
        { keyword: 'JPA', conceptId: 12, name: '엔티티 매핑', status: 'STUDIED' },
        { keyword: 'Docker', conceptId: 13, name: 'Dockerfile', status: 'TODO' },
      ],
    },
    tracks: [
      {
        key: 'spring-backend',
        name: 'Spring 백엔드 입문',
        total: 3,
        proven: 1,
        studied: 1,
        cards: [
          { conceptId: 21, name: '의존성 주입 (DI)', status: 'PROVEN' },
          { conceptId: 22, name: 'IoC 컨테이너와 빈', status: 'STUDIED' },
          { conceptId: 23, name: 'AOP', status: 'TODO' },
        ],
      },
    ],
    ...partial,
  }
}

async function mountPanel() {
  const wrapper = mount(CareerReadinessPanel, {
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return wrapper
}

describe('CareerReadinessPanel (UX-7 AC83·AC86)', () => {
  beforeEach(() => vi.resetAllMocks())

  it('UX-7 AC86 "공고 키워드 n개 중 m개"와 키워드마다 카드 링크·상태 글자를 보인다', async () => {
    careerApi.fetchCareerReadiness.mockResolvedValue(readiness())
    const wrapper = await mountPanel()

    expect(wrapper.get('h2').text()).toBe('목표 직무 준비도')
    expect(wrapper.get('[data-field="career-role"]').text()).toBe('백엔드 · 왜이코드')
    expect(wrapper.get('[data-field="posting-count"]').text()).toBe('공고 키워드 3개 중 2개')
    const rows = wrapper.findAll('[data-keyword]')
    expect(rows.map((r) => r.attributes('data-keyword'))).toEqual(['Spring', 'JPA', 'Docker'])
    expect(rows[0].text()).toContain('내 코드에 있음')
    expect(rows[1].text()).toContain('공부함')
    expect(rows[2].text()).toContain('아직')
    expect(rows[0].findComponent(RouterLinkStub).props('to')).toBe('/concepts/11')
  })

  it('TR-1 AC4 카드가 없는 공고 기술은 "아직 다루지 않는 기술"로 따로 보이고 준비도 수에 넣지 않는다', async () => {
    const data = readiness()
    data.posting.uncovered = ['Kafka', 'Kubernetes']
    careerApi.fetchCareerReadiness.mockResolvedValue(data)
    const wrapper = await mountPanel()

    const uncovered = wrapper.get('[data-testid="posting-uncovered"]')
    expect(uncovered.text()).toContain('아직 다루지 않는 기술')
    expect(uncovered.text()).toContain('Kafka')
    expect(uncovered.text()).toContain('Kubernetes')
    expect(wrapper.get('[data-field="posting-count"]').text()).toBe('공고 키워드 3개 중 2개')
    expect(
      wrapper.findAll('[data-keyword]').map((r) => r.attributes('data-keyword')),
    ).not.toContain('Kafka')
  })

  it('TR-1 AC4 카드가 없는 기술이 없거나 필드가 없으면 그 줄을 보이지 않는다', async () => {
    careerApi.fetchCareerReadiness.mockResolvedValue(readiness())
    const wrapper = await mountPanel()

    expect(wrapper.find('[data-testid="posting-uncovered"]').exists()).toBe(false)
  })

  it('UX-7 AC86 직무 트랙마다 증명됨·공부함·아직 수를 보이고 펼치면 카드별 상태를 보인다', async () => {
    careerApi.fetchCareerReadiness.mockResolvedValue(readiness())
    const wrapper = await mountPanel()

    const track = wrapper.get('[data-track="spring-backend"]')
    expect(track.get('[data-field="track-count"]').text()).toBe(
      '내 코드에 있음 1 · 공부함 1 · 아직 1 / 3장',
    )
    await track.get('button').trigger('click')
    await flushPromises()
    const cards = track.findAll('[data-card]')
    expect(cards.map((c) => c.attributes('data-status'))).toEqual(['PROVEN', 'STUDIED', 'TODO'])
    expect(cards[0].text()).toContain('내 코드에 있음')
  })

  it('UX-7 AC83 공고가 없으면 공고 넣기 안내, 목표가 없으면 희망 직무 정하기 링크', async () => {
    careerApi.fetchCareerReadiness.mockResolvedValue(
      readiness({ posting: { hasPosting: false, total: 0, ready: 0, proven: 0, keywords: [] } }),
    )
    let wrapper = await mountPanel()
    expect(wrapper.find('[data-role="posting-empty"]').exists()).toBe(true)
    expect(wrapper.find('[data-field="posting-count"]').exists()).toBe(false)

    careerApi.fetchCareerReadiness.mockResolvedValue({ ...readiness(), set: false, tracks: [] })
    wrapper = await mountPanel()
    expect(wrapper.find('[data-role="career-empty"]').exists()).toBe(true)
    expect(wrapper.getComponent('[data-action="set-career-goal"]').props('to')).toBe(
      '/me/settings#settings-job',
    )
  })

  it('UX-7 AC86 불러오지 못하면 에러와 다시 시도를 보인다', async () => {
    careerApi.fetchCareerReadiness.mockRejectedValueOnce({
      response: { status: 500, data: { code: 'COMMON_500', message: '서버 오류' } },
    })
    careerApi.fetchCareerReadiness.mockResolvedValueOnce(readiness())
    const wrapper = await mountPanel()

    expect(wrapper.get('[role="alert"]').text()).toContain('서버 오류')
    await wrapper.get('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-field="posting-count"]').exists()).toBe(true)
  })
})
