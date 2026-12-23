import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import PostBody from '@/components/community/PostBody.vue'

const tokenize = vi.fn()
vi.mock('@/composables/useShiki', () => ({ useShiki: () => ({ tokenize }) }))

const mountBody = async (content) => {
  const wrapper = mount(PostBody, { props: { content } })
  await flushPromises()
  return wrapper
}

describe('PostBody (WP-13b AC13)', () => {
  beforeEach(() => {
    tokenize.mockReset()
    vi.spyOn(console, 'warn').mockImplementation(() => {})
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('AC13 울타리 밖은 줄바꿈을 살린 평문, 안은 언어 이름이 붙은 코드 상자다', async () => {
    tokenize.mockResolvedValue([[{ content: 'class A {}', htmlStyle: { '--shiki-light': 'x' } }]])
    const wrapper = await mountBody('질문\n둘째 줄\n```java\nclass A {}\n```\n끝')

    const texts = wrapper.findAll('[data-block="text"]')
    expect(texts.map((t) => t.text())).toEqual(['질문\n둘째 줄', '끝'])
    expect(texts[0].classes()).toContain('whitespace-pre-wrap')
    // pre-wrap이라 앞뒤 공백도 보이므로 글자 그대로여야 한다
    expect(texts[0].element.textContent).toBe('질문\n둘째 줄')
    const code = wrapper.find('[data-block="code"]')
    expect(code.find('[data-role="code-lang"]').text()).toBe('java')
    expect(code.find('pre').classes()).toContain('overflow-x-auto')
    expect(code.find('[data-action="copy-code"]').exists()).toBe(true)
    expect(tokenize).toHaveBeenCalledWith('class A {}', 'java')
    expect(code.findAll('[data-token]')).toHaveLength(1)
  })

  it('AC13 <script>가 든 코드와 글도 HTML로 해석하지 않고 글자 그대로 보인다', async () => {
    tokenize.mockResolvedValue(null)
    const wrapper = await mountBody('<b>굵게</b>\n```html\n<script>alert(1)</script>\n```')

    expect(wrapper.find('b').exists()).toBe(false)
    expect(wrapper.find('script').exists()).toBe(false)
    expect(wrapper.find('[data-block="text"]').text()).toBe('<b>굵게</b>')
    expect(wrapper.find('[data-block="code"] code').text()).toBe('<script>alert(1)</script>')
    // html은 아는 언어가 아니라 Shiki를 부르지 않는다
    expect(tokenize).not.toHaveBeenCalled()
  })

  it('AC13 Shiki를 못 불러오면 색 없이 코드를 그대로 보인다', async () => {
    tokenize.mockRejectedValue(new Error('chunk load failed'))
    const wrapper = await mountBody('```js\nconst a = 1\n```')

    expect(tokenize).toHaveBeenCalledWith('const a = 1', 'javascript')
    expect(wrapper.find('[data-block="code"] code').text()).toBe('const a = 1')
    expect(wrapper.findAll('[data-token]')).toHaveLength(0)
  })

  it('AC13 언어가 없으면 이름 대신 "코드"를 보이고 색 없이 그린다', async () => {
    const wrapper = await mountBody('```\nls -al\n```')

    expect(wrapper.find('[data-role="code-lang"]').text()).toBe('코드')
    expect(tokenize).not.toHaveBeenCalled()
  })
})
