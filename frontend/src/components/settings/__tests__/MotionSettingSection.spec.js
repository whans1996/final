// FR-1d AC43 설정 화면 "움직임 줄이기" 스위치
import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import MotionSettingSection from '../MotionSettingSection.vue'
import { motionPreference, setMotionPreference } from '@/composables/useReducedMotion'

afterEach(() => {
  setMotionPreference(null)
  localStorage.clear()
})

describe('MotionSettingSection (FR-1d AC43)', () => {
  it('AC43 켜면 vn.motion=off로 저장하고 <html>에 vn-motion-off가 붙고, 끄면 되돌린다', async () => {
    const wrapper = mount(MotionSettingSection)
    const box = wrapper.get('input[type="checkbox"][data-setting="motion-off"]')
    expect(box.element.checked).toBe(false)

    await box.setValue(true)
    expect(motionPreference()).toBe('off')
    expect(localStorage.getItem('vn.motion')).toBe('off')
    expect(document.documentElement.classList.contains('vn-motion-off')).toBe(true)

    await box.setValue(false)
    expect(motionPreference()).toBeNull()
    expect(localStorage.getItem('vn.motion')).toBeNull()
    expect(document.documentElement.classList.contains('vn-motion-off')).toBe(false)
  })

  it('AC43 이미 꺼 둔 설정이면 체크된 채로 시작한다', () => {
    setMotionPreference('off')
    const wrapper = mount(MotionSettingSection)
    expect(wrapper.get('[data-setting="motion-off"]').element.checked).toBe(true)
  })
})
