import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import InterviewFeedback from '@/components/interview/InterviewFeedback.vue'
import { feedback } from './fixtures'

async function mountFeedback(
  f = feedback(),
  keyPoints = ['컨트롤러가 받는다', '서비스가 처리한다'],
) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/concepts/:id', name: 'concept-detail', component: { template: '<div />' } }],
  })
  await router.push('/concepts/1')
  await router.isReady()
  return mount(InterviewFeedback, {
    props: { feedback: f, keyPoints },
    global: { plugins: [router] },
  })
}

describe('InterviewFeedback (I-1b AC13)', () => {
  it.each([
    ['GOOD', '잘 답했어요'],
    ['PARTIAL', '일부 빠졌어요'],
    ['WEAK', '핵심이 빠졌어요'],
  ])('AC13 등급 %s 배지는 "%s"다', async (grade, label) => {
    const wrapper = await mountFeedback(feedback({ grade }))
    expect(wrapper.find(`[data-grade="${grade}"]`).text()).toBe(label)
  })

  it('AC13 핵심 포인트마다 짚음 ✓·빠짐 ✗을 보인다', async () => {
    const wrapper = await mountFeedback()
    const points = wrapper.findAll('[data-point]')
    expect(points.map((p) => p.attributes('data-covered'))).toEqual(['true', 'false'])
    expect(points[0].text()).toBe('✓컨트롤러가 받는다')
    expect(points[1].text()).toBe('✗서비스가 처리한다')
  })

  it('AC13 개념 오류는 내 답 인용 → 바로잡기와 카드 칩이고, 카드가 없으면 칩이 없다', async () => {
    const wrapper = await mountFeedback(
      feedback({
        conceptErrors: [
          { quote: '틀린 말', correction: '바른 말', concept: { id: 27, name: '@Transactional' } },
          { quote: '또 틀림', correction: '또 바름', concept: null },
        ],
      }),
    )
    const errors = wrapper.findAll('[data-concept-error]')
    expect(errors[0].text()).toContain('내 답: ‘틀린 말’')
    expect(errors[0].text()).toContain('→ 바른 말')
    expect(errors[0].find('[data-concept="27"]').attributes('href')).toBe('/concepts/27')
    expect(errors[1].find('[data-concept]').exists()).toBe(false)
  })

  it('AC13 보완 방향과 복습 줄을 L-1c 문구로 보이고, 개념 오류·복습이 없으면 그 영역이 없다', async () => {
    const wrapper = await mountFeedback()
    expect(wrapper.find('[data-section="advice"]').text()).toContain(
      'TodoService.create의 @Transactional을 들어 설명해 보세요.',
    )
    const review = wrapper.findAll('[data-review]')
    expect(review[0].text()).toBe('계층형 아키텍처 · 12월 3일 복습에 넣었어요')
    expect(review[1].text()).toBe('카드 · 연결된 카드가 없어 복습에 넣지 않았어요')

    const empty = await mountFeedback(feedback({ conceptErrors: [], review: [] }))
    expect(empty.find('[data-section="errors"]').exists()).toBe(false)
    expect(empty.find('[data-section="review"]').exists()).toBe(false)
  })
})

describe('InterviewFeedback 인용·꼬리 포인트 (이슈 460)', () => {
  it('인용이 없는 개념 오류는 "내 답"을 보이지 않고 바로잡기만 보인다', async () => {
    const wrapper = await mountFeedback(
      feedback({
        conceptErrors: [{ quote: null, correction: '바로잡기만', concept: null }],
      }),
    )
    const error = wrapper.find('[data-concept-error]')
    expect(error.find('[data-quote]').exists()).toBe(false)
    expect(error.text()).toContain('바로잡기만')
  })

  it('포인트가 없으면(포인트 없는 꼬리 질문) 안내 한 줄을 보인다', async () => {
    const wrapper = await mountFeedback(feedback({ coveredPoints: [], missedPoints: [] }), [])
    expect(wrapper.find('[data-message="no-points"]').exists()).toBe(true)
    expect(wrapper.findAll('[data-point]')).toHaveLength(0)
  })
})
