import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import LearningPathSection from '@/components/analysis/LearningPathSection.vue'
import * as analysesApi from '@/api/analyses'

vi.mock('@/api/analyses')

function step(id, partial = {}) {
  return {
    order: id,
    stage: 1,
    origin: 'PREREQ',
    concept: {
      id,
      name: `개념 ${id}`,
      category: 'spring',
      difficulty: 'BEGINNER',
      summary: '요약',
    },
    fileId: null,
    filePath: null,
    lineHint: null,
    startLine: null,
    endLine: null,
    prerequisiteIds: [],
    status: 'TODO',
    ...partial,
  }
}

async function mountSection() {
  const wrapper = mount(LearningPathSection, {
    props: { analysisId: 42 },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return wrapper
}

describe('LearningPathSection (UC-8 L2)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC6 단계·출처·상태를 글자로 보이고 다음 단계에만 주황 바탕과 "이 개념부터 보기"', async () => {
    analysesApi.fetchLearningPath.mockResolvedValue({
      steps: [
        step(31, { status: 'LEARNED' }),
        step(35, {
          order: 2,
          stage: 2,
          origin: 'CODE',
          fileId: 812,
          filePath: 'src/main/java/a/ArticleService.java',
          lineHint: 'L12-L30',
          startLine: 12,
          endLine: 30,
          prerequisiteIds: [31],
        }),
        step(40, { order: 3, status: 'READ' }),
      ],
      nextConceptId: 35,
      total: 3,
      learned: 1,
    })

    const wrapper = await mountSection()

    expect(analysesApi.fetchLearningPath).toHaveBeenCalledWith(42)
    expect(wrapper.get('[data-role="path-progress"]').text()).toBe('3단계 중 1개 학습함')
    const rows = wrapper.findAll('[data-path-step]')
    expect(rows).toHaveLength(3)
    expect(rows.map((r) => r.get('[data-role="path-status"]').text())).toEqual([
      '✓ 학습함',
      '아직',
      '읽음',
    ])
    expect(rows[0].get('[data-role="path-origin"]').text()).toBe('선수 개념')
    expect(rows[1].get('[data-role="path-origin"]').text()).toBe('내 코드')
    // AU-1 AC35: 번호는 경로 순서 하나뿐이고 "n단계" 깊이 표시는 없다
    expect(rows[1].text()).not.toContain('단계')

    expect(wrapper.findAll('[data-next]')).toHaveLength(1)
    expect(rows[1].attributes('aria-current')).toBe('step')
    expect(rows[1].get('[data-role="path-concept"]').classes()).toContain('bg-way-soft')
    expect(rows[0].get('[data-role="path-concept"]').classes()).not.toContain('bg-way-soft')
    const start = wrapper.findAll('[data-action="path-start"]')
    expect(start).toHaveLength(1)
    expect(start[0].findComponent(RouterLinkStub).props('to')).toBe('/concepts/35')

    await rows[1].get('[data-action="path-open-file"]').trigger('click')
    expect(wrapper.emitted('select-file')[0]).toEqual([812, '12-30'])
  })

  it('UX-7 AC15 "n개 학습함"은 단계 표시와 같은 기준으로 센다 (BE learned가 달라도)', async () => {
    analysesApi.fetchLearningPath.mockResolvedValue({
      steps: [step(1, { status: 'TODO' }), step(2, { order: 2, status: 'TODO' })],
      nextConceptId: 1,
      total: 2,
      learned: 1,
    })
    const wrapper = await mountSection()
    expect(wrapper.get('[data-role="path-progress"]').text()).toBe('2단계 중 0개 학습함')
  })

  it('AC6 → UX-7 AC14 6단계 이상이면 앞 5단계만 보이고 나머지를 연다', async () => {
    const steps = Array.from({ length: 11 }, (_, i) => step(i + 1, { order: i + 1 }))
    analysesApi.fetchLearningPath.mockResolvedValue({
      steps,
      nextConceptId: 1,
      total: 11,
      learned: 0,
    })

    const wrapper = await mountSection()

    expect(wrapper.findAll('[data-path-step]')).toHaveLength(5)
    const more = wrapper.get('[data-action="path-more"]')
    expect(more.text()).toBe('나머지 6단계 보기')
    await more.trigger('click')
    expect(wrapper.findAll('[data-path-step]')).toHaveLength(11)
    expect(wrapper.find('[data-action="path-more"]').exists()).toBe(false)
  })

  it('AC6 모두 학습함이면 형광펜이 없고, 빈 경로·읽기 실패면 구획을 그리지 않는다', async () => {
    analysesApi.fetchLearningPath.mockResolvedValue({
      steps: [step(1, { status: 'LEARNED' })],
      nextConceptId: null,
      total: 1,
      learned: 1,
    })
    let wrapper = await mountSection()
    expect(wrapper.find('[data-next]').exists()).toBe(false)
    expect(wrapper.find('[data-action="path-start"]').exists()).toBe(false)

    analysesApi.fetchLearningPath.mockResolvedValue({
      steps: [],
      nextConceptId: null,
      total: 0,
      learned: 0,
    })
    wrapper = await mountSection()
    expect(wrapper.find('[data-section="learning-path"]').exists()).toBe(false)

    analysesApi.fetchLearningPath.mockRejectedValue(new Error('boom'))
    wrapper = await mountSection()
    expect(wrapper.find('[data-section="learning-path"]').exists()).toBe(false)
  })
})
