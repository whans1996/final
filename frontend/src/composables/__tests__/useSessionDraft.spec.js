import { afterEach, describe, expect, it } from 'vitest'
import { effectScope, nextTick } from 'vue'
import { useSessionDraft } from '@/composables/useSessionDraft'

// 강사 리뷰 6: 쓰던 글 보존을 한 곳에서 한다
let scope
function draftOf(key) {
  scope = effectScope()
  return scope.run(() => useSessionDraft(key))
}

afterEach(() => {
  scope?.stop()
  sessionStorage.clear()
})

describe('useSessionDraft (강사 리뷰 6)', () => {
  it('글을 저장하고 다시 열면 돌려주며, 비우면 지운다', () => {
    const first = draftOf(() => 'd.1')
    first.text.value = '쓰던 글'
    scope.stop()
    expect(draftOf(() => 'd.1').text.value).toBe('쓰던 글')

    const again = draftOf(() => 'd.1')
    again.text.value = '  '
    expect(sessionStorage.getItem('d.1')).toBeNull()
  })

  it('대상이 바뀌면 reload로 그 대상의 글을 읽고, 앞 대상의 글은 그대로 남는다', async () => {
    let id = 1
    sessionStorage.setItem('d.2', '둘째 글')
    const { text, reload } = draftOf(() => `d.${id}`)
    text.value = '첫째 글'
    id = 2
    reload()
    await nextTick()
    expect(text.value).toBe('둘째 글')
    expect(sessionStorage.getItem('d.1')).toBe('첫째 글')
    expect(sessionStorage.getItem('d.2')).toBe('둘째 글')
  })

  it('discard는 화면이 사라진 뒤에도 그 글을 지우고, 다른 대상을 보고 있으면 지금 글은 두고 지운다', () => {
    let id = 1
    const { text, discard, reload } = draftOf(() => `d.${id}`)
    text.value = '보낸 글'
    id = 2
    reload()
    text.value = '둘째 글'
    discard('d.1')
    expect(sessionStorage.getItem('d.1')).toBeNull()
    expect(text.value).toBe('둘째 글')

    scope.stop()
    discard('d.2')
    expect(sessionStorage.getItem('d.2')).toBeNull()
  })
})
