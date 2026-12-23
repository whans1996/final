import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { readingSeconds, saveBlob } from '@/utils/pitchFormat'

describe('pitchFormat (I-2 AC15·AC16)', () => {
  it('AC15 읽는 시간은 공백을 포함한 글자 수를 5로 나눠 올린다', () => {
    expect(readingSeconds('가나다 라마바')).toBe(2)
    expect(readingSeconds('')).toBe(0)
    expect(readingSeconds(null)).toBe(0)
  })

  describe('saveBlob', () => {
    const original = { create: URL.createObjectURL, revoke: URL.revokeObjectURL }

    beforeEach(() => {
      vi.useFakeTimers({ toFake: ['setTimeout'] })
      URL.createObjectURL = vi.fn(() => 'blob:portfolio-1')
      URL.revokeObjectURL = vi.fn()
    })

    afterEach(() => {
      vi.useRealTimers()
      URL.createObjectURL = original.create
      URL.revokeObjectURL = original.revoke
    })

    it('AC16 파일 이름으로 내려받게 하고, 클릭이 끝난 뒤에 blob 주소를 푼다', () => {
      const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})

      saveBlob(new Blob(['# todo']), 'todo-app-v3.md')

      expect(click).toHaveBeenCalledTimes(1)
      expect(click.mock.contexts[0].download).toBe('todo-app-v3.md')
      expect(click.mock.contexts[0].href).toBe('blob:portfolio-1')
      expect(document.querySelector('a[download]')).toBeNull()
      expect(URL.revokeObjectURL).not.toHaveBeenCalled()
      vi.runAllTimers()
      expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:portfolio-1')
      click.mockRestore()
    })
  })
})
