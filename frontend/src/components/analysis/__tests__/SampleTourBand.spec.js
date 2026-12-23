import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import SampleTourBand from '@/components/analysis/SampleTourBand.vue'

// WP-4 AC16·AC17 샘플 둘러보기 띠

function mountBand(props) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/samples', name: 'samples', component: { template: '<div />' } },
      { path: '/signup', name: 'signup', component: { template: '<div />' } },
      { path: '/analyses/new', name: 'analysis-new', component: { template: '<div />' } },
      { path: '/:p(.*)*', component: { template: '<div />' } },
    ],
  })
  return mount(SampleTourBand, { props, global: { plugins: [router] } })
}

describe('SampleTourBand', () => {
  it('AC16 1 설명 → 2 개념 카드 → 3 퀴즈를 보이고, 단계를 누르면 그 탭을 알린다', async () => {
    const wrapper = mountBand({ tab: 'structure', guest: true })
    const stations = wrapper.findAll('[data-station]')
    expect(stations.map((s) => s.text())).toEqual(['1 설명', '2 개념 카드', '3 퀴즈'])

    await stations[2].trigger('click')
    expect(wrapper.emitted('select')).toEqual([['quiz']])
    expect(wrapper.find('[data-action="sample-cta"]').text()).toBe('가입하고 내 코드로 분석하기')
    expect(wrapper.find('[data-action="sample-cta"]').attributes('href')).toBe(
      '/signup?redirect=/analyses/new',
    )
    expect(wrapper.find('[data-action="other-samples"]').attributes('href')).toBe('/samples')
  })

  it('AC17 회원이면 끝 버튼이 분석 요청이고, 띠에 없는 탭이면 1단계로 보인다', () => {
    const wrapper = mountBand({ tab: 'files', guest: false })
    expect(wrapper.find('[data-action="sample-cta"]').text()).toBe('내 코드로 분석하기')
    expect(wrapper.find('[data-action="sample-cta"]').attributes('href')).toBe('/analyses/new')
    expect(wrapper.find('[aria-current="step"]').text()).toContain('1 설명')
  })
})
