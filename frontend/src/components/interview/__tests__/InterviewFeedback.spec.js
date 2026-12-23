import { afterEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import InterviewFeedback from '@/components/interview/InterviewFeedback.vue'
import { feedback } from './fixtures'
import {
  REDUCED,
  mockIntersectionObserver,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

async function mountFeedback(
  f = feedback(),
  keyPoints = ['컨트롤러가 받는다', '서비스가 처리한다'],
  extraProps = {},
) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/concepts/:id', name: 'concept-detail', component: { template: '<div />' } }],
  })
  await router.push('/concepts/1')
  await router.isReady()
  return mount(InterviewFeedback, {
    props: { feedback: f, keyPoints, ...extraProps },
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

  // NU-1g AC-T2: 표시를 ✓·✗에서 물음길 채점 기호 ○·／로 바꿨다 (spec NU-1 AC-T2)
  it('AC13 핵심 포인트마다 짚음 ○·빠짐 ／을 보인다', async () => {
    const wrapper = await mountFeedback()
    const points = wrapper.findAll('[data-point]')
    expect(points.map((p) => p.attributes('data-covered'))).toEqual(['true', 'false'])
    expect(points[0].text()).toBe('○컨트롤러가 받는다')
    expect(points[1].text()).toBe('／서비스가 처리한다')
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

describe('InterviewFeedback 빨간 펜 채점 (NU-1g AC-T2)', () => {
  afterEach(() => {
    vi.useRealTimers()
    restoreBrowserMocks()
  })

  const withError = () =>
    feedback({
      grade: 'PARTIAL',
      conceptErrors: [
        { quote: '컨트롤러가 저장한다', correction: '서비스가 저장한다', concept: null },
      ],
    })
  // RedPen 획 상태 (NU-1f #528): 동그라미는 선 그리기(pen-stroke dash, vn-draw), 밑줄·긋기는 겉 상자 와이프(pen-wipe clip, vn-wipe)
  // 'hidden' 아직 안 그림 · 'drawing' 그리는 중(애니메이션) · 'done' 끝 상태(움직임 없이 다 그림)
  function pen(el) {
    const wipe = el.find('[data-role="pen-wipe"]')
    if (wipe.exists()) {
      const style = wipe.attributes('style') ?? ''
      if (style.includes('vn-wipe')) return 'drawing'
      return style.includes('clip-path') ? 'hidden' : 'done'
    }
    const style = el.get('[data-role="pen-stroke"]').attributes('style') ?? ''
    if (style.includes('vn-draw')) return 'drawing'
    return style.includes('stroke-dashoffset: 1') ? 'hidden' : 'done'
  }

  it('NU1g AC-T2 등급 밑줄 → 빠진 점 동그라미 → 틀린 말 긋기를 차례로 한 번 그린다', async () => {
    vi.useFakeTimers()
    mockMatchMedia()
    const wrapper = await mountFeedback(withError())
    const grade = wrapper.get('[data-variant="underline"]')
    const miss = wrapper.get('[data-point="2"] [data-variant="circle"]')
    const quote = wrapper.get('[data-quote] [data-variant="strike"]')
    expect(pen(grade)).toBe('hidden')

    await vi.advanceTimersByTimeAsync(60)
    expect(pen(grade)).toBe('drawing')
    expect(pen(miss)).toBe('hidden')
    await vi.advanceTimersByTimeAsync(300)
    expect(pen(miss)).toBe('drawing')
    expect(pen(quote)).toBe('hidden')
    await vi.advanceTimersByTimeAsync(300)
    expect(pen(quote)).toBe('drawing')
    expect(quote.text()).toContain('컨트롤러가 저장한다')
    // 짚은 점은 ○ 글자만(동그라미 획 없음), 빠진 점 표시는 aria-label로도 읽힌다
    expect(wrapper.find('[data-point="1"] [data-variant]').exists()).toBe(false)
    expect(wrapper.get('[data-point="2"] [data-role="point-mark"]').attributes('aria-label')).toBe(
      '빠짐',
    )
    expect(wrapper.get('[data-role="point-count"]').text()).toBe('짚은 것 1 · 빠진 것 1')
  })

  it('NU1g AC-T2 "채점 다시 보기"를 누르면 처음부터 다시 그린다', async () => {
    vi.useFakeTimers()
    mockMatchMedia()
    const wrapper = await mountFeedback(withError())
    await vi.advanceTimersByTimeAsync(1000)

    await wrapper.get('[data-action="replay-grading"]').trigger('click')
    expect(pen(wrapper.get('[data-variant="underline"]'))).toBe('hidden')
    await vi.advanceTimersByTimeAsync(1000)
    expect(pen(wrapper.get('[data-quote] [data-variant="strike"]'))).toBe('drawing')
  })

  it('NU1g AC-T2 채점은 피드백이 화면에 들어올 때 시작한다', async () => {
    vi.useFakeTimers()
    mockMatchMedia()
    const observers = mockIntersectionObserver()
    const wrapper = await mountFeedback(withError())
    await vi.advanceTimersByTimeAsync(1000)
    expect(pen(wrapper.get('[data-variant="underline"]'))).toBe('hidden')

    observers[0].emit(true)
    await vi.advanceTimersByTimeAsync(60)
    expect(pen(wrapper.get('[data-variant="underline"]'))).toBe('drawing')
  })

  it('NU1g AC-T2 접혀 있던 피드백(summaryFirst)은 펼칠 때 채점을 다시 그린다', async () => {
    vi.useFakeTimers()
    mockMatchMedia()
    const wrapper = await mountFeedback(withError(), undefined, { summaryFirst: true })
    await vi.advanceTimersByTimeAsync(1000)
    expect(wrapper.find('[data-quote]').exists()).toBe(false)

    await wrapper.get('[data-action="toggle-feedback"]').trigger('click')
    const quote = () => wrapper.get('[data-quote] [data-variant="strike"]')
    expect(pen(quote())).toBe('hidden')
    await vi.advanceTimersByTimeAsync(1000)
    expect(pen(quote())).toBe('drawing')
  })

  it('NU1g AC-T2 긴 인용은 여러 줄이라 글자 취소선으로 긋는다', async () => {
    vi.useFakeTimers()
    mockMatchMedia()
    const long = '컨트롤러가 트랜잭션을 열고 저장소까지 직접 불러서 저장한다'
    const wrapper = await mountFeedback(
      feedback({
        grade: 'PARTIAL',
        conceptErrors: [{ quote: long, correction: '서비스가 저장한다', concept: null }],
      }),
    )
    const strike = () => wrapper.get('[data-quote] [data-role="quote-strike"]')
    expect(wrapper.find('[data-quote] [data-variant="strike"]').exists()).toBe(false)
    expect(strike().classes()).not.toContain('line-through')
    await vi.advanceTimersByTimeAsync(1000)
    expect(strike().classes()).toContain('line-through')
    expect(strike().text()).toContain(long)
  })

  it('NU1g AC-G3 동작 줄이기면 다 그린 끝 상태이고 다시 보기 버튼이 없다', async () => {
    mockMatchMedia(REDUCED)
    const wrapper = await mountFeedback(withError())
    const marks = wrapper.findAll('[data-variant]')
    expect(marks.map((m) => m.attributes('data-variant')).sort()).toEqual([
      'circle',
      'strike',
      'underline',
    ])
    for (const mark of marks) expect(pen(mark)).toBe('done')
    expect(wrapper.find('[data-action="replay-grading"]').exists()).toBe(false)
  })
})

describe('InterviewFeedback 3요소 (AU-1 AC44)', () => {
  it('AU-1 AC44 3요소를 들어감·빠짐으로 보이고, 결론이 먼저가 아니면 안내하며 빠진 요소에만 보충 예시를 준다', async () => {
    const wrapper = await mountFeedback(
      feedback({
        elements: { evidence: true, alternative: false, result: false },
        conclusionFirst: false,
        elementTips: { evidence: null, alternative: '대안을 말해 보세요.', result: null },
      }),
    )
    const items = wrapper.findAll('[data-section="elements"] [data-element]')
    expect(items.map((i) => [i.attributes('data-element'), i.attributes('data-met')])).toEqual([
      ['evidence', 'true'],
      ['alternative', 'false'],
      ['result', 'false'],
    ])
    expect(items[0].text()).toContain('들어감')
    expect(items[1].text()).toContain('빠짐')
    expect(items[1].get('[data-role="element-tip"]').text()).toBe('예: 대안을 말해 보세요.')
    expect(items[2].find('[data-role="element-tip"]').exists()).toBe(false)
    expect(wrapper.get('[data-message="conclusion-first"]').text()).toContain('결론 먼저')
  })

  it('AU-1 AC44 3요소가 없는 옛 피드백은 3요소 영역이 없다', async () => {
    const wrapper = await mountFeedback(feedback())
    expect(wrapper.find('[data-section="elements"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="conclusion-first"]').exists()).toBe(false)
  })
})
