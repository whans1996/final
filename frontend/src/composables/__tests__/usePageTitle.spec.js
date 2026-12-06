import { afterEach, describe, expect, it } from 'vitest'
import { effectScope, nextTick, ref } from 'vue'
import { usePageTitle } from '@/composables/usePageTitle'

describe('usePageTitle (WP-12b AC14)', () => {
  afterEach(() => {
    document.title = ''
  })

  it('AC14 데이터 제목이 생기면 "{제목} · 바이브노트"로 바꾸고, 바뀌면 따라간다', async () => {
    const name = ref('')
    document.title = '개념 카드 · 바이브노트'
    const scope = effectScope()
    scope.run(() => usePageTitle(() => name.value))

    await nextTick()
    expect(document.title).toBe('개념 카드 · 바이브노트') // 아직 데이터가 없으면 route 제목 그대로

    name.value = 'DI (의존성 주입)'
    await nextTick()
    expect(document.title).toBe('DI (의존성 주입) · 바이브노트')

    name.value = 'AOP'
    await nextTick()
    expect(document.title).toBe('AOP · 바이브노트')
    scope.stop()
  })

  it('AC14 화면을 떠난 뒤에는 바꾸지 않는다', async () => {
    const name = ref('A')
    const scope = effectScope()
    scope.run(() => usePageTitle(() => name.value))
    await nextTick()
    scope.stop()

    document.title = '다른 화면 · 바이브노트'
    name.value = 'B'
    await nextTick()
    expect(document.title).toBe('다른 화면 · 바이브노트')
  })
})
