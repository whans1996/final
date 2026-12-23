import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import CodeQaAnswerText from '@/components/analysis/CodeQaAnswerText.vue'
import CodeBlock from '@/components/common/CodeBlock.vue'

const sources = [
  { fileId: 1, path: 'src/A.java', startLine: 3, endLine: 9 },
  { fileId: 2, path: 'src/B.java', startLine: 5, endLine: 5 },
]
const render = (text) => mount(CodeQaAnswerText, { props: { text, sources } })
const marks = (wrapper) => wrapper.findAll('[data-action="open-inline-citation"]')

describe('CodeQaAnswerText (UX-17 AC36)', () => {
  it('UX-17 AC36 빈 줄로 문단을 나누고 백틱은 코드 글씨로 보인다', () => {
    const wrapper = render('`save()`가 저장합니다.\n\n힌트: 예외를 보세요.')
    expect(wrapper.findAll('p').map((p) => p.text())).toEqual([
      'save()가 저장합니다.',
      '힌트: 예외를 보세요.',
    ])
    expect(wrapper.get('code').text()).toBe('save()')
  })

  it('UX-17 AC36 울타리 코드는 밤 색 코드 창으로 그린다', () => {
    const block = render('이렇게 씁니다.\n```\nint a = 1;\n```').getComponent(CodeBlock)
    expect(block.props('code')).toBe('int a = 1;')
    expect(block.classes()).toContain('bg-night')
  })

  it('UX-17 AC36 [n]은 n번째 출처를 여는 버튼이고 이름으로 파일·줄을 알린다', async () => {
    const wrapper = render('여기서 엽니다 [1]. 다음은 저기 [2].')
    expect(marks(wrapper).map((b) => b.attributes('aria-label'))).toEqual([
      '근거 src/A.java:L3-L9 열기',
      '근거 src/B.java:L5 열기',
    ])
    await marks(wrapper)[1].trigger('click')
    expect(wrapper.emitted('open-code')).toEqual([[sources[1]]])
  })

  it('UX-17 AC36 붙어 있는 [1][2]는 모두 링크이고, 이차원 배열 인덱스는 글자 그대로다', () => {
    const wrapper = render('저장합니다 [1][2]. board[1][2]는 배열이에요.')
    expect(marks(wrapper).map((b) => b.text())).toEqual(['[1]', '[2]'])
    expect(wrapper.text()).toBe('저장합니다 [1][2]. board[1][2]는 배열이에요.')
  })

  it('UX-17 AC36 코드 인덱스·백틱 안·짝이 없는 번호는 글자 그대로 둔다', () => {
    const text = 'items[1]과 `list[1]`, 없는 번호 [7]'
    const wrapper = render(text)
    expect(marks(wrapper)).toHaveLength(0)
    expect(wrapper.text()).toBe(text.replaceAll('`', ''))
  })
})
