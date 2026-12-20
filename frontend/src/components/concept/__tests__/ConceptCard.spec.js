import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import { useAuthStore } from '@/stores/auth'

const concept = {
  id: 12,
  name: 'JWT 인증',
  category: 'security',
  difficulty: 'JUNIOR',
  summary: '서버가 서명한 토큰으로 요청한 사람을 확인하는 방식이다.',
  avgRating: 4,
  wishCount: 12,
}

function mountCard(props) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:pathMatch(.*)*', component: { template: '<div />' } }],
  })
  return mount(ConceptCard, { props, global: { plugins: [router] } })
}

// F-00b AC10: 카드 목록(F-09)·찜(F-12)·추천(F-16)이 함께 쓰는 카드 요약
describe('ConceptCard (F-00b AC10)', () => {
  it('UX-7 AC16 입문 회원에게는 입문 요약을, 주니어 회원·입문 요약 없음이면 기본 요약을 보인다', () => {
    setActivePinia(createPinia())
    const auth = useAuthStore()
    auth.user = { id: 1, nickname: 'n', level: 'BEGINNER', role: 'USER' }
    const easy = { ...concept, summaryBeginner: '로그인한 사람에게 주는 출입증이에요.' }
    expect(mountCard({ concept: easy }).find('[data-field="summary"]').text()).toBe(
      '로그인한 사람에게 주는 출입증이에요.',
    )
    expect(mountCard({ concept }).find('[data-field="summary"]').text()).toBe(concept.summary)
    auth.user = { id: 1, nickname: 'n', level: 'JUNIOR', role: 'USER' }
    expect(mountCard({ concept: easy }).find('[data-field="summary"]').text()).toBe(concept.summary)
    setActivePinia(undefined)
  })

  it('AC10 이름, 카테고리, 난이도 라벨, 요약, 평점(소수 1자리), 찜 수를 보인다', () => {
    const wrapper = mountCard({ concept })

    expect(wrapper.find('[data-field="name"]').text()).toBe('JWT 인증')
    expect(wrapper.find('[data-field="category"]').text()).toBe('Security') // K-1 AC12: 원문 대신 라벨
    expect(wrapper.find('[data-field="difficulty"]').text()).toBe('주니어')
    expect(wrapper.find('[data-field="summary"]').text()).toBe(concept.summary)
    expect(wrapper.find('[data-field="rating"]').text()).toContain('4.0')
    expect(wrapper.find('[data-field="wish"]').text()).toContain('12')
  })

  it('UX-7 AC17 hideEmptyRating이면 평가가 없을 때 "아직 평가 없음"을 빼고, 평가가 있으면 그대로다', () => {
    const none = mountCard({ concept: { ...concept, avgRating: 0 }, hideEmptyRating: true })
    expect(none.find('[data-field="rating"]').exists()).toBe(false)
    const rated = mountCard({ concept, hideEmptyRating: true })
    expect(rated.find('[data-field="rating"]').text()).toContain('4.0')
  })

  it('AC10 카드 전체가 /concepts/{id} 링크다', () => {
    const wrapper = mountCard({ concept })

    expect(wrapper.element.tagName).toBe('A')
    expect(wrapper.attributes('href')).toBe('/concepts/12')
  })

  it('AC10 다른 난이도도 LEVELS 라벨로 보인다', () => {
    expect(
      mountCard({ concept: { ...concept, difficulty: 'BEGINNER' } })
        .find('[data-field="difficulty"]')
        .text(),
    ).toBe('입문')
    expect(
      mountCard({ concept: { ...concept, difficulty: 'SENIOR' } })
        .find('[data-field="difficulty"]')
        .text(),
    ).toBe('숙련')
  })
})

describe('ConceptCard (UC-9 U18)', () => {
  it('UC-9 AC15 평가가 없으면 "아직 평가 없음", 찜 0이면 ♥를 숨긴다', () => {
    const wrapper = mountCard({ concept: { ...concept, avgRating: null, wishCount: 0 } })
    expect(wrapper.find('[data-field="rating"]').text()).toBe('아직 평가 없음')
    expect(wrapper.find('[data-field="wish"]').exists()).toBe(false)

    const zero = mountCard({ concept: { ...concept, avgRating: 0, wishCount: 1 } })
    expect(zero.find('[data-field="rating"]').text()).toBe('아직 평가 없음')
    expect(zero.find('[data-field="wish"]').text()).toBe('♥ 1')
  })
})

// NU-1f AC-F1 (시안 Q-Learn .q-cc): 카드 왼쪽 길 막대가 평소 1/5 높이이고, 포인터를 올리거나 키보드 포커스가 오면 끝까지 자란다
describe('ConceptCard (NU-1f AC-F1)', () => {
  it('NU1f AC-F1 카드 왼쪽 길 막대가 포인터·포커스 때 끝까지 자란다 (CSS 전환, 동작 줄이기면 전환 없음)', () => {
    const wrapper = mountCard({ concept })

    // 카드 링크가 group이라 hover·focus-visible을 막대가 따라간다
    expect(wrapper.classes()).toContain('group')
    const bar = wrapper.get('[data-role="path-bar"]')
    expect(bar.attributes('aria-hidden')).toBe('true')
    const classes = bar.classes()
    expect(classes).toEqual(expect.arrayContaining(['absolute', 'left-0', 'top-0', 'bg-primary']))
    expect(classes).toContain('h-1/5')
    expect(classes).toContain('group-hover:h-full')
    expect(classes).toContain('group-focus-visible:h-full')
    expect(classes).toContain('transition-[height]')
    expect(classes).toContain('motion-reduce:transition-none')
    // 금지 목록: 들어 올림(hover:-translate·hover:scale)은 쓰지 않는다
    expect(wrapper.html()).not.toMatch(/hover:-translate|hover:scale|group-hover:translate/)
  })

  it('NU1f AC-F1 위 줄에 분류·난이도·학습 상태가 있고, 아래 줄에 평점과 장식 "카드 보기 →"가 있다', () => {
    const wrapper = mountCard({ concept: { ...concept, learningStatus: 'LEARNED' } })

    const top = wrapper.get('[data-role="card-top"]')
    expect(top.find('[data-field="category"]').exists()).toBe(true)
    expect(top.find('[data-field="difficulty"]').exists()).toBe(true)
    expect(top.find('[data-field="learning-status"]').exists()).toBe(true)
    const go = wrapper.get('[data-role="card-go"]')
    expect(go.text()).toContain('카드 보기')
    // 카드 전체가 링크라 "카드 보기"는 읽지 않는다 (이름이 링크 이름)
    expect(go.attributes('aria-hidden')).toBe('true')
    expect(go.classes()).toContain('motion-reduce:transition-none')
  })
})
