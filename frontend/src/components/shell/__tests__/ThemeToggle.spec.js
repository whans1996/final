import { beforeEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import ThemeToggle from '@/components/shell/ThemeToggle.vue'
import { nextTheme, shownTheme } from '@/components/shell/themeCycle'
import { FOLLOW_SYSTEM, THEME_KEY, useTheme } from '@/composables/useTheme'

describe('ThemeToggle (F-29b AC10)', () => {
  beforeEach(() => {
    useTheme().setTheme('light')
  })

  it('AM-1 AC11 누르면 라이트 → 다크 → OS 설정 → 라이트로 바뀌고 aria-label이 지금 값을 알린다', async () => {
    const wrapper = mount(ThemeToggle)
    const button = wrapper.find('button')

    expect(button.attributes('aria-label')).toBe('테마: 라이트')
    await button.trigger('click')
    expect(button.attributes('aria-label')).toBe('테마: 다크')
    expect(localStorage.getItem(THEME_KEY)).toBe('dark')
    expect(document.documentElement.classList.contains('dark')).toBe(true)
    await button.trigger('click')
    expect(button.attributes('aria-label')).toBe('테마: OS 설정')
    expect(localStorage.getItem(THEME_KEY)).toBe('system')
    await button.trigger('click')
    expect(button.attributes('aria-label')).toBe('테마: 라이트')
    expect(document.documentElement.classList.contains('dark')).toBe(false)
  })

  it('AM-1 AC11 저장된 값이 system이면 OS 설정으로 보이고, 누르면 라이트가 된다', async () => {
    useTheme().setTheme('system')
    const wrapper = mount(ThemeToggle)

    expect(wrapper.find('button').attributes('aria-label')).toBe('테마: OS 설정')
    await wrapper.find('button').trigger('click')
    expect(useTheme().theme.value).toBe('light')
  })

  it('AC10 FOLLOW_SYSTEM이 켜져 있으면 3단계, 꺼져 있으면 2단계로 돈다', () => {
    expect(FOLLOW_SYSTEM).toBe(true)
    expect(nextTheme('light', true)).toBe('dark')
    expect(nextTheme('dark', true)).toBe('system')
    expect(nextTheme('system', true)).toBe('light')
    expect(shownTheme('system', true)).toBe('system')
    expect(nextTheme('system', false)).toBe('dark')
    expect(nextTheme('dark', false)).toBe('light')
  })
})

// NU-1c AC-C4: 모양만 물음길 아이콘 버튼(1.5px 선·surface·잉크)으로 바꾸고 동작·저장 키는 그대로다
describe('ThemeToggle (NU-1c AC-C4)', () => {
  beforeEach(() => {
    useTheme().setTheme('light')
  })

  it('NU1c AC-C4 1.5px 선·surface 바탕·잉크 아이콘 버튼이고 터치 목표는 44px이다', () => {
    const button = mount(ThemeToggle).find('button')

    expect(button.classes()).toEqual(
      expect.arrayContaining([
        'size-11',
        'border-[1.5px]',
        'border-border-input',
        'bg-surface',
        'text-text',
      ]),
    )
  })

  it('NU1c AC-C4 누르면 지금처럼 vibenote.theme에 저장한다 (저장 키 그대로)', async () => {
    const button = mount(ThemeToggle).find('button')
    await button.trigger('click')

    expect(THEME_KEY).toBe('vibenote.theme')
    expect(localStorage.getItem('vibenote.theme')).toBe('dark')
  })
})
