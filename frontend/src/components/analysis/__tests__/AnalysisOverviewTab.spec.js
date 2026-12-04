import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'
import { routes } from '@/router'
import AnalysisOverviewTab from '@/components/analysis/AnalysisOverviewTab.vue'
import * as levelApi from '@/api/analysisExplanations'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { explanationsResponse, levelsResponse, showLevel } from './levelFixtures'

vi.mock('@/api/analysisExplanations')

const overview = {
  summary: '할 일을 등록하고 완료 표시하는 Todo 웹 서비스입니다.',
  techStack: ['Spring Boot', 'MyBatis', 'Vue 3'],
  layers: [
    { layer: 'vue', role: '목록·입력 화면을 그립니다.' },
    { layer: 'controller', role: 'HTTP 요청을 받습니다.' },
    { layer: 'mapper', role: 'SQL로 todos 테이블을 읽고 씁니다.' },
  ],
  readingOrder: [
    { fileId: 101, path: 'src/TodoController.java', reason: '어떤 API가 있는지 먼저 봅니다.' },
    { fileId: 102, path: 'src/TodoService.java', reason: '처리 흐름을 봅니다.' },
  ],
  apis: [
    { method: 'GET', path: '/api/todos', fileId: 101 },
    { method: 'POST', path: '/api/todos', fileId: 101 },
  ],
}

async function mountTab(props) {
  setActivePinia(createPinia())
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push('/analyses/42')
  await router.isReady()
  const wrapper = mount(AnalysisOverviewTab, { props, global: { plugins: [router] } })
  return { wrapper, router }
}

describe('AnalysisOverviewTab (F-06 AC13)', () => {
  it('AC13 요약과 기술 스택 칩을 보여 준다', async () => {
    const { wrapper } = await mountTab({ overview })

    expect(wrapper.find('[data-section="summary"]').text()).toContain('Todo 웹 서비스')
    const chips = wrapper.findAll('[data-section="tech-stack"] li').map((li) => li.text())
    expect(chips).toEqual(['Spring Boot', 'MyBatis', 'Vue 3'])
  })

  it('AC13 레이어별 역할을 한국어 라벨로, 선별 우선순위 순서로 보여 준다', async () => {
    const { wrapper } = await mountTab({ overview })

    const rows = wrapper.findAll('[data-section="layers"] li').map((li) => li.text())
    expect(rows).toHaveLength(3)
    expect(rows[0]).toContain('컨트롤러')
    expect(rows[0]).toContain('HTTP 요청을 받습니다.')
    expect(rows[1]).toContain('매퍼(DB)')
    expect(rows[2]).toContain('화면(Vue)')
  })

  it('AC13 읽는 순서를 누르면 파일 탭에서 그 파일을 선택한다', async () => {
    const { wrapper, router } = await mountTab({ overview })

    const links = wrapper.findAll('[data-section="reading-order"] a')
    expect(links).toHaveLength(2)
    expect(links[0].text()).toContain('src/TodoController.java')
    expect(wrapper.find('[data-section="reading-order"]').text()).toContain(
      '어떤 API가 있는지 먼저 봅니다.',
    )

    await links[1].trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '102' })
  })

  it('AC13 API 표에 메서드 배지·경로·파일 링크를 보여 준다', async () => {
    const { wrapper } = await mountTab({ overview })

    const rows = wrapper.findAll('[data-section="apis"] tbody tr')
    expect(rows).toHaveLength(2)
    expect(rows[0].find('[data-method]').text()).toBe('GET')
    expect(rows[0].text()).toContain('/api/todos')
    expect(rows[1].find('[data-method]').text()).toBe('POST')
    expect(rows[0].find('a').attributes('href')).toBe('/analyses/42?tab=files&file=101')
  })

  it('F-26b AC13 선별 밖 파일의 API는 링크 대신 "설명 대상 아님"을 보여 준다', async () => {
    const { wrapper } = await mountTab({
      overview: {
        ...overview,
        apis: [
          { method: 'GET', path: '/api/todos', fileId: 101, fileSelected: true },
          { method: 'POST', path: '/api/admin/notices', fileId: 233, fileSelected: false },
          { method: 'DELETE', path: '/api/todos/{id}', fileId: 101 },
        ],
      },
    })

    const rows = wrapper.findAll('[data-section="apis"] tbody tr')
    expect(rows[0].find('a').attributes('href')).toBe('/analyses/42?tab=files&file=101')
    expect(rows[1].find('a').exists()).toBe(false)
    expect(rows[1].text()).toContain('설명 대상 아님')
    // fileSelected가 없는 옛 개요는 선별 파일로 본다
    expect(rows[2].find('a').attributes('href')).toBe('/analyses/42?tab=files&file=101')
    expect(rows[2].text()).not.toContain('설명 대상 아님')
  })

  it('AC13 API가 비면 "탐지된 API가 없습니다"를 보여 준다', async () => {
    const { wrapper } = await mountTab({ overview: { ...overview, apis: [] } })

    expect(wrapper.find('[data-section="apis"] table').exists()).toBe(false)
    expect(wrapper.find('[data-section="apis"]').text()).toContain('탐지된 API가 없습니다')
  })

  it('AC13 개요가 없으면 안내 문구를 보여 준다', async () => {
    const { wrapper } = await mountTab({ overview: null })

    expect(wrapper.text()).toContain('개요가 아직 없습니다')
  })
})

describe('AnalysisOverviewTab 수준 전환 (WP-6 AC13)', () => {
  afterEach(() => {
    useAnalysisExplanationsStore().leave()
  })

  async function mountLeveled({ levels, explanations }) {
    setActivePinia(createPinia())
    await showLevel(levelApi, useAnalysisExplanationsStore(), { levels, explanations })
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push('/analyses/42?level=SENIOR')
    await router.isReady()
    const wrapper = mount(AnalysisOverviewTab, {
      props: { overview, analysisId: 42 },
      global: { plugins: [router] },
    })
    await flushPromises()
    return wrapper
  }

  it('AC13 만든 수준이면 요약·레이어 역할을 그 수준 글로, 기술 스택·API는 원래 값으로 보이고 파일 링크는 level을 남긴다', async () => {
    const wrapper = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 3 }] } }),
      explanations: explanationsResponse('SENIOR', {
        overview: {
          summary: { text: '숙련 개요 요약' },
          layers: [{ layer: 'service', role: '트랜잭션 경계' }],
          readingOrder: [{ fileId: 102, path: 'src/TodoService.java', reason: '규칙부터' }],
        },
      }),
    })
    expect(wrapper.find('[data-section="summary"]').text()).toContain('숙련 개요 요약')
    expect(wrapper.find('[data-section="layers"]').text()).toContain('트랜잭션 경계')
    expect(wrapper.find('[data-section="tech-stack"]').text()).toContain('Spring Boot')
    const link = wrapper.find('[data-section="reading-order"] a')
    expect(link.attributes('href')).toBe('/analyses/42?level=SENIOR&tab=files&file=102')
  })

  it('AC13 만드는 중이고 개요가 아직 없으면 원래 요약을 흐리게 둔다', async () => {
    const wrapper = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['RUNNING', { totalUnits: 4 }] } }),
      explanations: explanationsResponse('SENIOR', { status: 'RUNNING', overview: null }),
    })
    const summary = wrapper.find('[data-section="summary"]')
    expect(summary.text()).toContain('Todo 웹 서비스')
    expect(summary.classes()).toContain('opacity-60')
    expect(wrapper.find('[data-state="level-pending"]').exists()).toBe(true)
  })
})
