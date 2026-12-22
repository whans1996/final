// FR-1d AC50 서랍 카드에 개념 그림이 붙는다 (이슈 #591). 카드 탭 자체는 AnalysisDetailView.rooms.spec.js(FR-1a AC7)가 본다
import { describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import DrawerConceptCard from '../DrawerConceptCard.vue'
import * as conceptsApi from '@/api/concepts'
import * as analysesApi from '@/api/analyses'

vi.mock('@/api/concepts')
vi.mock('@/api/analyses')

async function mountCard(name) {
  conceptsApi.fetchConcept.mockResolvedValue({
    id: 12,
    name,
    summary: '요약',
    levels: [],
    appearances: [],
  })
  analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [] })
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:pathMatch(.*)*', component: { template: '<div />' } }],
  })
  await router.push('/analyses/7')
  const wrapper = mount(DrawerConceptCard, {
    props: { conceptId: 12, analysisId: 7 },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

describe('DrawerConceptCard 개념 그림 (FR-1d AC50)', () => {
  it('AC50 그림이 있는 시드 카드는 요약 아래에 그림을 보인다', async () => {
    const wrapper = await mountCard('의존성 주입 (DI)')
    const card = wrapper.get('[data-section="drawer-card"]')
    expect(card.get('[data-field="drawer-card-name"]').text()).toBe('의존성 주입 (DI)')
    expect(card.find('[data-role="concept-picto"]').exists()).toBe(true)
  })

  it('AC50 그림이 없는 카드는 그림 자리 없이 그대로다', async () => {
    const wrapper = await mountCard('빈 스코프')
    expect(wrapper.find('[data-role="concept-picto"]').exists()).toBe(false)
  })
})
