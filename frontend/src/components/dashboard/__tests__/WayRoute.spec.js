import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import WayRoute from '../WayRoute.vue'

const journey = {
  read: { done: true },
  organize: { done: false },
  solve: { done: false },
  speak: { done: false },
}

describe('WayRoute (UX-9 홈 정거장 노선)', () => {
  it('UX-9 분석 + 학습 길 4단계를 정거장 5개로 보이고 지금 정거장에 "지금 여기" 핀을 단다', () => {
    const w = mount(WayRoute, { props: { journey, title: 'studymate' } })

    const stations = w.findAll('[data-station]')
    expect(stations.map((s) => s.attributes('data-state'))).toEqual([
      'done',
      'done',
      'now',
      'todo',
      'todo',
    ])
    expect(stations[2].attributes('aria-current')).toBe('step')
    expect(stations[2].find('[data-role="here"]').exists()).toBe(true)
    expect(w.text()).toContain('studymate의 길')
    expect(w.get('h2').text()).toBe('면접까지 3 정거장 남았어요')
  })

  it('UX-9 상태는 색만이 아니라 글자(끝남·지금·남음)로도 말한다', () => {
    const w = mount(WayRoute, { props: { journey } })
    expect(w.findAll('[data-station]').map((s) => s.text())).toEqual([
      '01끝남분석',
      '02끝남읽기',
      '지금 여기예요!03지금정리하기',
      '04남음풀어 보기',
      '05남음말해 보기',
    ])
  })

  it('UX-9 진행을 모르면(journey 없음) 그리지 않는다', () => {
    expect(mount(WayRoute).find('[data-role="way-route"]').exists()).toBe(false)
  })
})
