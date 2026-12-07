import { afterEach, describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import CoverLetterResult from '@/components/coverletter/CoverLetterResult.vue'
import { SAMPLE_TEXT, doneCheck, sentence } from './fixtures'

const mounted = []
afterEach(() => {
  mounted.splice(0).forEach((w) => w.unmount())
})

async function mountResult(check = doneCheck()) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div />' } },
      { path: '/analyses/:id', name: 'analysis-detail', component: { template: '<div />' } },
      { path: '/concepts/:id', name: 'concept-detail', component: { template: '<div />' } },
    ],
  })
  await router.push('/')
  await router.isReady()
  const wrapper = mount(CoverLetterResult, {
    props: { check },
    global: { plugins: [router] },
    attachTo: document.body,
  })
  mounted.push(wrapper)
  await flushPromises()
  return wrapper
}

function key(name) {
  window.dispatchEvent(new KeyboardEvent('keydown', { key: name, bubbles: true }))
}

const panel = (wrapper) => wrapper.find('[data-section="evidence-panel"]')

describe('CoverLetterResult (WP-9 AC25)', () => {
  it('AC25 위에 라벨별 개수 요약을 보인다', async () => {
    const wrapper = await mountResult()
    const line = wrapper.find('[data-section="label-summary"]').text()
    expect(line).toContain('■')
    expect(line).toContain('확인됨 1')
    expect(line).toContain('일부 1')
    expect(line).toContain('못 찾음 0')
    expect(line).toContain('코드로 확인 불가 1')
  })

  it('AC25 원문이 없으면 문장마다 라벨 기호와 claim, "원문 저장 안 함"을 보인다', async () => {
    const wrapper = await mountResult()
    const rows = wrapper.findAll('[data-sentence]')
    expect(rows).toHaveLength(3)
    expect(rows[0].find('[data-kind="partial"]').text()).toContain('일부')
    expect(rows[0].text()).toContain('게시판 댓글 기능 담당')
    expect(rows[0].find('[data-message="no-original"]').text()).toBe('원문 저장 안 함')
    expect(rows[2].find('[data-kind="none"]').text()).toContain('코드로 확인 불가')
  })

  it('AC25 원문이 있으면 text를 보이고 "원문 저장 안 함"은 없다', async () => {
    const wrapper = await mountResult(
      doneCheck({
        originalSaved: true,
        originalText: SAMPLE_TEXT,
        sentences: [sentence({ text: '저는 게시판 프로젝트에서 댓글 기능을 맡았습니다.' })],
      }),
    )
    const row = wrapper.find('[data-sentence="1"]')
    expect(row.text()).toContain('저는 게시판 프로젝트에서 댓글 기능을 맡았습니다.')
    expect(row.find('[data-message="no-original"]').exists()).toBe(false)
  })

  it('AC25 처음에는 1번 문장을 고르고, 근거 패널에 근거 칩·관련 카드·이 문장 질문을 보인다', async () => {
    const wrapper = await mountResult()
    expect(wrapper.find('[data-sentence="1"]').attributes('aria-current')).toBe('true')
    const chips = panel(wrapper).findAll('[data-evidence]')
    expect(chips).toHaveLength(1)
    expect(chips[0].text()).toContain('CommentService.java')
    expect(chips[0].attributes('href')).toBe('/analyses/42?tab=files&file=11&lines=20-41')
    expect(panel(wrapper).find('[data-concept="7"]').text()).toBe('트랜잭션')
    const questions = panel(wrapper).findAll('[data-sentence-question]')
    expect(questions).toHaveLength(2)
    expect(questions[0].text()).toContain('댓글 트랜잭션 범위는 어디까지인가요?')
  })

  it('AC25 문장을 누르면 그 문장으로 바뀌고, 경고가 있으면 점선 밑줄과 경고 문구를 보인다', async () => {
    const wrapper = await mountResult()
    await wrapper.find('[data-sentence="2"] [data-action="select"]').trigger('click')

    expect(wrapper.find('[data-sentence="2"]').attributes('aria-current')).toBe('true')
    expect(wrapper.find('[data-sentence="2"] [data-warned]').classes()).toContain(
      'decoration-dashed',
    )
    expect(panel(wrapper).find('[data-warning]').text()).toBe(
      '팀원 담당 폴더의 코드예요: backend/board/BoardMapper.xml',
    )
    expect(panel(wrapper).text()).toContain('BoardMapper.xml에서 검색 조건이 모두 비었을 때')
  })

  it('AC25 ↓·↑로 문장을 고른다 (끝에서 멈춘다)', async () => {
    const wrapper = await mountResult()
    key('ArrowDown')
    await flushPromises()
    expect(wrapper.find('[data-sentence="2"]').attributes('aria-current')).toBe('true')
    key('ArrowDown')
    key('ArrowDown')
    await flushPromises()
    expect(wrapper.find('[data-sentence="3"]').attributes('aria-current')).toBe('true')
    expect(panel(wrapper).find('[data-message="no-evidence"]').exists()).toBe(true)
    key('ArrowUp')
    await flushPromises()
    expect(wrapper.find('[data-sentence="2"]').attributes('aria-current')).toBe('true')
  })
})

describe('CoverLetterResult 아래 (WP-9 AC26)', () => {
  it('AC26 "예상 면접 질문"은 문장 번호 링크와 함께 나오고, 누르면 그 문장을 고른다', async () => {
    const wrapper = await mountResult()
    const section = wrapper.find('[data-section="questions"]')
    expect(section.text()).toContain('예상 면접 질문')
    const items = section.findAll('[data-question]')
    expect(items).toHaveLength(3)
    expect(items[0].text()).toContain('2번 문장')
    expect(items[0].text()).toContain('동적 SQL의 where 태그 동작')
    await items[0].find('[data-action="goto-sentence"]').trigger('click')
    expect(wrapper.find('[data-sentence="2"]').attributes('aria-current')).toBe('true')
  })

  it('AC26 "자소서에 없는 강점"은 근거 칩·카드와 함께 나온다', async () => {
    const wrapper = await mountResult()
    const section = wrapper.find('[data-section="strengths"]')
    expect(section.text()).toContain('자소서에 없는 강점')
    expect(section.text()).toContain('댓글 삭제 권한 검사')
    expect(section.find('[data-evidence]').text()).toContain('CommentService.java')
    expect(section.find('[data-concept="3"]').text()).toBe('인가')
  })

  it('AC26 빠진 강점이 0개면 그 구역에 안내를 보인다', async () => {
    const wrapper = await mountResult(doneCheck({ missingStrengths: [] }))
    expect(wrapper.find('[data-section="strengths"]').text()).toContain(
      '코드에서 자소서에 없는 강점을 찾지 못했어요',
    )
  })
})
