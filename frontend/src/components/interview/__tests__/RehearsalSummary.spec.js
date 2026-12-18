import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import RehearsalSummary from '@/components/interview/RehearsalSummary.vue'

const rows = () => [
  {
    id: 301,
    number: 1,
    question: '구조 질문',
    state: 'GOOD',
    covered: 2,
    missed: 0,
    elapsedSeconds: 95,
  },
  {
    id: 302,
    number: 2,
    question: '흐름 질문',
    state: 'PARTIAL',
    covered: 1,
    missed: 1,
    elapsedSeconds: 40,
  },
  {
    id: 303,
    number: 3,
    question: '한계 질문',
    state: 'NONE',
    covered: null,
    missed: null,
    elapsedSeconds: null,
  },
  {
    id: 304,
    number: 4,
    question: '담당 질문',
    state: 'SAVED',
    covered: null,
    missed: null,
    elapsedSeconds: 30,
  },
]

describe('RehearsalSummary (NU-3 AC33)', () => {
  let wrapper

  afterEach(() => {
    wrapper?.unmount()
    wrapper = null
  })

  function mountSummary(props = {}) {
    wrapper = mount(RehearsalSummary, {
      props: { rows: rows(), totalSeconds: 165, ...props },
      attachTo: document.body,
    })
    return wrapper
  }

  it('AC33 AU-1 AC45 질문마다 등급(모양+글자)·짚은 것·빠진 것·3요소·걸린 시간을 표로 보이고 총 걸린 시간을 보인다', () => {
    mountSummary()
    expect(wrapper.find('table').exists()).toBe(true)
    expect(wrapper.findAll('thead th').map((th) => th.text())).toEqual([
      '질문',
      '결과',
      '짚은 것',
      '빠진 것',
      '3요소',
      '걸린 시간',
      '다시',
    ])
    const cells = wrapper.findAll('tbody tr').map((tr) => tr.findAll('td').map((td) => td.text()))
    expect(cells[0].slice(0, 5)).toEqual(['잘 답함', '2', '0', '–', '1분 35초'])
    expect(cells[1].slice(0, 5)).toEqual(['일부', '1', '1', '–', '40초'])
    expect(cells[2].slice(0, 5)).toEqual(['–답 없음', '–', '–', '–', '–'])
    expect(cells[3].slice(0, 5)).toEqual(['–답만 저장', '–', '–', '–', '30초'])
    expect(wrapper.findAll('tbody th').map((th) => th.text())).toEqual([
      'Q1. 구조 질문',
      'Q2. 흐름 질문',
      'Q3. 한계 질문',
      'Q4. 담당 질문',
    ])
    expect(wrapper.get('[data-role="total-elapsed"]').text()).toBe('총 걸린 시간 2분 45초')
    // 등급 모양은 글자와 함께 둔다 (색만으로 구분하지 않음)
    // AU-1 AC51: 모양은 StateIcon(체크 원, aria-hidden)
    expect(wrapper.get('[data-state="GOOD"] [data-state-icon]').attributes()).toMatchObject({
      'data-state-icon': 'done',
      'aria-hidden': 'true',
    })
  })

  it('AC33 빠진 것이 있거나 답하지 않은 질문만 "다시 답하기"가 있고 누르면 그 질문 순번을 알린다', async () => {
    mountSummary()
    const retry = wrapper.findAll('[data-action="retry-question"]')
    expect(retry.map((b) => b.attributes('data-index'))).toEqual(['1', '2', '3'])
    expect(retry[0].attributes('aria-label')).toBe('Q2 다시 답하기')
    await retry[0].trigger('click')
    expect(wrapper.emitted('retry')).toEqual([[1]])
  })

  it('AC33 한도로 저장만 한 답이 있으면 안내를 보이고, 끝내기를 누르면 close를 알린다', async () => {
    mountSummary({ limited: true })
    expect(wrapper.get('[data-message="feedback-limit"]').text()).toBe(
      '피드백은 한도가 풀리면 받을 수 있어요',
    )
    await wrapper.get('[data-action="close-rehearsal"]').trigger('click')
    expect(wrapper.emitted('close')).toHaveLength(1)
  })

  it('AC33 돌아보기를 열면 제목으로 포커스를 옮긴다', () => {
    mountSummary()
    expect(document.activeElement).toBe(wrapper.get('h3').element)
  })
})
