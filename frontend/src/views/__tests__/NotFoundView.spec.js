import { describe, expect, it } from 'vitest'
import NotFoundView from '@/views/NotFoundView.vue'
import { useAuthStore } from '@/stores/auth'
import { mountAt } from './viewTestUtils'

describe('NotFoundView (UX-18 시안 lost)', () => {
  it('UX18 AC4 길 잃은 캐릭터(장식) + 제목 + 한 줄 + 처음으로 가는 링크 하나를 보인다', async () => {
    const { wrapper } = await mountAt(NotFoundView, '/no-such-page')

    expect(wrapper.get('[data-way="buddy"]').attributes('aria-hidden')).toBe('true')
    expect(wrapper.find('h1').text()).toBe('길을 잃었어요')
    expect(wrapper.text()).toContain('주소가 바뀌었거나 없어진 화면이에요.')
    expect(wrapper.findAll('a')).toHaveLength(1)
    expect(wrapper.get('a[href="/"]').text()).toBe('처음으로')
  })

  it('UX18 AC4 회원에게는 "내 길로 돌아가기"라고 쓴다', async () => {
    const { wrapper } = await mountAt(NotFoundView, '/no-such-page', {
      beforeNavigate: () =>
        useAuthStore().setSession({
          accessToken: 'a',
          user: { id: 1, nickname: 'n', level: 'JUNIOR', role: 'USER' },
        }),
    })
    expect(wrapper.get('a[href="/"]').text()).toBe('내 길로 돌아가기')
  })
})
