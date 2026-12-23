import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import TechChoiceList from '@/components/interview/TechChoiceList.vue'
import { techChoice } from './pitchFixtures'

async function mountList(choices) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div />' } },
      { path: '/analyses/:id', name: 'analysis-detail', component: { template: '<div />' } },
      { path: '/concepts/:id', name: 'concept-detail', component: { template: '<div />' } },
    ],
  })
  await router.push('/')
  await router.isReady()
  return mount(TechChoiceList, {
    props: { choices, analysisId: 42 },
    global: { plugins: [router] },
  })
}

describe('TechChoiceList (I-2 AC15)', () => {
  it('AC15 이름·역할·대안·포기한 것과 근거·카드 칩을 보이고 링크가 파일 탭과 카드로 간다', async () => {
    const wrapper = await mountList([techChoice()])
    const item = wrapper.find('[data-choice="1"]')

    expect(item.find('h4').text()).toBe('MyBatis')
    expect(item.find('[data-field="role"]').text()).toBe('TodoMapper가 조회 SQL을 XML로 씁니다.')
    expect(item.findAll('[data-alternative]').map((a) => a.text())).toEqual([
      'JPA(Hibernate)',
      'Spring JDBC',
    ])
    expect(item.find('[data-field="tradeoff"]').text()).toBe('SQL을 직접 관리해야 해요.')
    const evidence = item.find('[data-evidence]')
    // UX-17: 줄 모양에 맞춰 파일이름:줄로 짧게, 전체 경로는 title
    expect(evidence.text()).toMatch(/^[^/]+:12–30$/)
    expect(evidence.attributes('title')).toMatch(/\/.+:12–30$/)
    expect(evidence.attributes('href')).toBe('/analyses/42/map?tab=files&file=1201&lines=12-30')
    // NU-1g AC-T2: ■ 코드로 확인 표시는 면접 질문 카드에만 붙는다 (EvidenceLinks mark)
    expect(evidence.find('[data-kind]').exists()).toBe(false)
    expect(item.find('[data-concept="31"]').attributes('href')).toBe('/concepts/31')
  })

  it('AC15 대안·관련 카드가 없으면 그 줄을 보이지 않는다', async () => {
    const wrapper = await mountList([techChoice({ alternatives: [], concepts: [] })])

    expect(wrapper.find('[data-alternative]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('대안')
    expect(wrapper.text()).not.toContain('관련 카드')
  })
})
