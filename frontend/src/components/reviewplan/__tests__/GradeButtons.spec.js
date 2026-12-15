import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import GradeButtons from '@/components/reviewplan/GradeButtons.vue'

const dates = { AGAIN: '2026-12-08', HARD: '2026-12-14', GOOD: '2026-12-21', EASY: '2027-01-06' }

let wrapper
afterEach(() => wrapper?.unmount())

function press(key, code) {
  document.body.dispatchEvent(new KeyboardEvent('keydown', { key, code, bubbles: true }))
}

describe('GradeButtons (WP-7 AC10·AC11)', () => {
  it('WP-7 AC10 네 버튼이 다음 복습 날짜를 함께 보이고 누르면 grade를 내보낸다', async () => {
    wrapper = mount(GradeButtons, { props: { dates } })

    const buttons = wrapper.findAll('button')
    expect(buttons.map((b) => b.text())).toEqual([
      '다시12월 8일',
      '어려움12월 14일',
      '알았음12월 21일',
      '쉬움1월 6일',
    ])
    await wrapper.find('[data-grade="GOOD"]').trigger('click')
    expect(wrapper.emitted('grade')).toEqual([['GOOD']])
  })

  it('WP-7 AC10 hotkeys면 1~4 키로 누른다', async () => {
    wrapper = mount(GradeButtons, { props: { dates, hotkeys: true }, attachTo: document.body })

    press('1', 'Digit1')
    press('4', 'Digit4')
    expect(wrapper.emitted('grade')).toEqual([['AGAIN'], ['EASY']])
  })

  it('WP-7 AC10 키를 누르고 있어 생기는 자동 반복은 평가로 받지 않는다 (Codex 리뷰)', async () => {
    wrapper = mount(GradeButtons, { props: { dates, hotkeys: true }, attachTo: document.body })

    document.body.dispatchEvent(
      new KeyboardEvent('keydown', { key: '3', code: 'Digit3', repeat: true, bubbles: true }),
    )
    expect(wrapper.emitted('grade')).toBeUndefined()
  })

  it('WP-7 AC10 hotkeys가 아니면 숫자 키를 받지 않고, disabled면 누르지 않는다', async () => {
    wrapper = mount(GradeButtons, { props: { dates, disabled: true } })

    press('3', 'Digit3')
    await wrapper.find('[data-grade="GOOD"]').trigger('click')
    expect(wrapper.emitted('grade')).toBeUndefined()
  })

  it('NU1f AC-F2 버튼·링크에 포커스가 있으면 1~4 키를 받지 않는다', async () => {
    wrapper = mount(GradeButtons, { props: { dates, hotkeys: true }, attachTo: document.body })

    const good = wrapper.get('[data-grade="GOOD"]').element
    good.dispatchEvent(new KeyboardEvent('keydown', { key: '1', code: 'Digit1', bubbles: true }))
    expect(wrapper.emitted('grade')).toBeUndefined()

    press('2', 'Digit2')
    expect(wrapper.emitted('grade')).toEqual([['HARD']])
  })

  it('NU1f AC-F2 탭(role=tab)·summary 같은 누르는 요소(useHotkeys ACTIVATABLE)에 포커스가 있어도 1~4 키를 받지 않는다', () => {
    wrapper = mount(GradeButtons, { props: { dates, hotkeys: true }, attachTo: document.body })
    const others = [
      '<div role="tab" tabindex="0">탭</div>',
      '<details><summary>더 보기</summary></details>',
    ]
    for (const html of others) {
      const host = document.createElement('div')
      host.innerHTML = html
      document.body.append(host)
      const target = host.querySelector('[role="tab"], summary')
      target.dispatchEvent(
        new KeyboardEvent('keydown', { key: '1', code: 'Digit1', bubbles: true }),
      )
      host.remove()
    }
    expect(wrapper.emitted('grade')).toBeUndefined()
  })
})
