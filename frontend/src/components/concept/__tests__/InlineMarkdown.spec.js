import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import InlineMarkdown from '@/components/concept/InlineMarkdown'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import PostAttachment from '@/components/community/PostAttachment.vue'

const SUMMARY = '`@Transactional`은 **선언적** 트랜잭션이고 `<script>` 같은 글자도 글자로 보인다.'

function mountWith(component, props) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:pathMatch(.*)*', component: { template: '<div />' } }],
  })
  return mount(component, { props, global: { plugins: [router] } })
}

// ST-1 (12-14 B 흐름 점검): 카드 요약 절반쯤의 백틱이 화면에 그대로 보였다
describe('InlineMarkdown (ST-1 카드 요약 백틱)', () => {
  it('ST-1 백틱은 code, **는 strong으로 그리고 백틱 글자는 남기지 않는다', () => {
    const wrapper = mount({
      components: { InlineMarkdown },
      template: '<p><InlineMarkdown :source="s" /></p>',
      data: () => ({ s: SUMMARY }),
    })

    const codes = wrapper.findAll('code')
    expect(codes.map((c) => c.text())).toEqual(['@Transactional', '<script>'])
    expect(wrapper.find('strong').text()).toBe('선언적')
    expect(wrapper.text()).not.toContain('`')
    // HTML로 해석하지 않는다 (v-html 없음)
    expect(wrapper.find('script').exists()).toBe(false)
  })

  it('ST-1 빈 값·null이면 아무것도 그리지 않는다', () => {
    const wrapper = mount({
      components: { InlineMarkdown },
      template: '<p><InlineMarkdown :source="null" /></p>',
    })
    expect(wrapper.text()).toBe('')
  })

  it('ST-1 카드 요약(ConceptCard)과 글 첨부 카드(PostAttachment)가 백틱을 코드로 보인다', () => {
    const concept = {
      id: 1,
      name: '트랜잭션',
      category: 'spring',
      difficulty: 'JUNIOR',
      summary: SUMMARY,
    }
    const card = mountWith(ConceptCard, { concept: { ...concept, avgRating: 0, wishCount: 0 } })
    expect(card.find('[data-field="summary"] code').text()).toBe('@Transactional')

    const attachment = mountWith(PostAttachment, { concept: { ...concept, viewable: true } })
    expect(attachment.find('code').text()).toBe('@Transactional')
    expect(attachment.text()).not.toContain('`')
  })
})
