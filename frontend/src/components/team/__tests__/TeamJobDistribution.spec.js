import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import TeamJobDistribution from '@/components/team/TeamJobDistribution.vue'

function jobs(partial = {}) {
  const rows = [
    { code: 'APP_SW', name: '응용SW 개발자', memberCount: 1, conceptCount: 12 },
    { code: 'DB', name: 'DB 엔지니어', memberCount: 2, conceptCount: 6 },
    { code: 'UI_UX', name: '프론트엔드 개발자', memberCount: 0, conceptCount: 3 },
    { code: 'SECURITY', name: '보안 엔지니어', memberCount: 0, conceptCount: 0 },
    { code: 'ARCHITECTURE', name: 'SW 아키텍트', memberCount: 0, conceptCount: 0 },
    { code: 'TEST', name: 'QA 엔지니어', memberCount: 1, conceptCount: 0 },
  ]
  return rows.map((r) => ({ ...r, ...partial[r.code] }))
}

describe('TeamJobDistribution 직무 분포 (WP-8 AC25)', () => {
  it('AC25 직무마다 이름·"희망 n명"·"코드 개념 m개" 막대를 받은 순서대로 그린다', () => {
    const wrapper = mount(TeamJobDistribution, { props: { jobs: jobs() } })

    expect(wrapper.find('h2').text()).toBe('직무 분포')
    const rows = wrapper.findAll('[data-job]')
    expect(rows.map((r) => r.attributes('data-job'))).toEqual([
      'APP_SW',
      'DB',
      'UI_UX',
      'SECURITY',
      'ARCHITECTURE',
      'TEST',
    ])
    expect(rows[1].text()).toContain('DB 엔지니어')
    expect(rows[1].text()).toContain('희망 2명')
    expect(rows[1].text()).toContain('코드 개념 6개')
    // 막대 길이는 가장 많은 직무 기준
    expect(rows[0].find('[data-role="bar"]').attributes('style')).toContain('width: 100%')
    expect(rows[1].find('[data-role="bar"]').attributes('style')).toContain('width: 50%')
  })

  it('AC25 코드 개념이 있는데 희망자가 없는 직무에만 "희망자 없음" 칩을 붙인다', () => {
    const wrapper = mount(TeamJobDistribution, { props: { jobs: jobs() } })

    const flagged = wrapper
      .findAll('[data-role="no-members"]')
      .map((chip) => chip.element.closest('[data-job]').getAttribute('data-job'))
    expect(flagged).toEqual(['UI_UX'])
    expect(wrapper.find('[data-role="no-members"]').text()).toBe('희망자 없음')
  })

  it('AC25 코드 개념이 모두 0이면 절을 그리지 않는다', () => {
    const zero = Object.fromEntries(
      ['APP_SW', 'DB', 'UI_UX'].map((code) => [code, { conceptCount: 0 }]),
    )
    const wrapper = mount(TeamJobDistribution, { props: { jobs: jobs(zero) } })

    expect(wrapper.find('[data-section="job-distribution"]').exists()).toBe(false)
  })

  it('AC25 jobs가 없거나 비어 있으면 그리지 않는다', () => {
    expect(mount(TeamJobDistribution, { props: { jobs: [] } }).html()).not.toContain('직무 분포')
    expect(mount(TeamJobDistribution).html()).not.toContain('직무 분포')
  })
})
