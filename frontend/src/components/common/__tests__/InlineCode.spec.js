import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import InlineCode from '../InlineCode.vue'

describe('InlineCode (UX-17 AC25)', () => {
  it('AC25 `이름`은 백틱을 떼고 코드 글씨로 보인다', () => {
    const w = mount(InlineCode, { props: { text: '`login()`이 부른다' } })
    expect(w.text()).toBe('login()이 부른다')
    expect(w.get('code').text()).toBe('login()')
  })
  it('AC25 빈칸 문항의 보기(raw)는 백틱도 코드라 그대로 둔다', () => {
    const text = '`Bearer ${token}`'
    expect(mount(InlineCode, { props: { text, raw: true } }).text()).toBe(text)
  })
})
