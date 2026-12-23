import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import AiUsagePanel from '@/components/usage/AiUsagePanel.vue'
import * as aiUsageApi from '@/api/aiUsage'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { usage } from './fixtures'

vi.mock('@/api/aiUsage')

async function mountPanel() {
  const wrapper = mount(AiUsagePanel)
  await flushPromises()
  return wrapper
}

describe('AiUsagePanel (F-28a AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  it('AC13 종류마다 이름·쓴 횟수/한도·남은 횟수·막대와 다시 채워지는 시각을 보인다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 2, feedback: 0 }))
    const wrapper = await mountPanel()

    expect(wrapper.find('h2').text()).toBe('오늘 AI 사용량')
    const analysis = wrapper.find('[data-usage="ANALYSIS"]')
    expect(analysis.text()).toContain('분석')
    expect(analysis.text()).toContain('3/5회')
    expect(analysis.text()).toContain('2회 남음')
    const bar = analysis.find('[role="progressbar"]')
    expect(bar.attributes('aria-valuenow')).toBe('3')
    expect(bar.attributes('aria-valuemax')).toBe('5')
    expect(bar.find('div').attributes('style')).toContain('width: 60%')

    const feedback = wrapper.find('[data-usage="INTERVIEW_FEEDBACK"]')
    expect(feedback.text()).toContain('면접 답 피드백')
    expect(feedback.text()).toContain('0회 남음')
    expect(feedback.find('[role="progressbar"] div').attributes('style')).toContain('width: 100%')
    expect(wrapper.find('[data-message="resets"]').text()).toBe('자정(한국 시간)에 다시 채워져요')
  })

  it('F-28b AC14 파일 설명 행을 응답 순서대로 세 번째에 보인다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ file: 13 }))
    const wrapper = await mountPanel()

    const rows = wrapper.findAll('[data-usage]')
    expect(rows.map((r) => r.attributes('data-usage'))).toEqual([
      'ANALYSIS',
      'INTERVIEW_FEEDBACK',
      'FILE_EXPLANATION',
      'COVER_LETTER', // WP-9 AC8
    ])
    expect(rows[2].text()).toContain('파일 설명')
    expect(rows[2].text()).toContain('7/20회')
    expect(rows[2].text()).toContain('13회 남음')
  })

  it('AC13 한도보다 많이 썼어도 막대의 현재 값은 한도를 넘지 않고 읽을 문구를 준다 (리뷰 반영)', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue({
      ...usage(),
      items: [{ kind: 'INTERVIEW_FEEDBACK', limit: 10, used: 12, remaining: 0 }],
    })
    const wrapper = await mountPanel()
    const bar = wrapper.find('[data-usage="INTERVIEW_FEEDBACK"] [role="progressbar"]')
    expect(bar.attributes('aria-valuenow')).toBe('10')
    expect(bar.attributes('aria-valuetext')).toBe('12/10회, 0회 남음')
  })

  it('AC13 불러오지 못하면 에러와 다시 시도를 보이고 누르면 다시 부른다', async () => {
    aiUsageApi.fetchAiUsage.mockRejectedValueOnce(apiError(500, { message: '서버 오류' }))
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage())
    const wrapper = await mountPanel()

    expect(wrapper.text()).toContain('불러오지 못했어요')
    const retry = wrapper.findAll('button').find((b) => b.text().includes('다시 시도'))
    await retry.trigger('click')
    await flushPromises()
    expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-usage="ANALYSIS"]').exists()).toBe(true)
  })

  it('AC13 불러오는 중이면 로딩을 보인다', async () => {
    aiUsageApi.fetchAiUsage.mockReturnValue(new Promise(() => {}))
    const wrapper = await mountPanel()
    expect(wrapper.find('[data-usage]').exists()).toBe(false)
    expect(wrapper.find('[aria-busy="true"], [role="status"]').exists()).toBe(true)
  })

  it('WP-4 AC3 추천 이유(RECOMMENDATION) 사용량을 이름과 함께 보인다', async () => {
    const data = usage()
    data.items.push({ kind: 'RECOMMENDATION', limit: 20, used: 3, remaining: 17 })
    aiUsageApi.fetchAiUsage.mockResolvedValue(data)
    const wrapper = await mountPanel()

    const item = wrapper.find('[data-usage="RECOMMENDATION"]')
    expect(item.text()).toContain('추천 카드')
    expect(item.text()).toContain('3/20회')
  })

  it('AU-1 AC59 쓴 기능만 화면 이름으로 보이고, 하나도 안 썼으면 한 줄 안내다', async () => {
    const data = usage({ analysis: 5, feedback: 10, file: 20, coverLetter: 4 })
    aiUsageApi.fetchAiUsage.mockResolvedValue(data)
    const wrapper = await mountPanel()
    expect(wrapper.findAll('[data-usage]').map((i) => i.attributes('data-usage'))).toEqual([
      'COVER_LETTER',
    ])
    expect(wrapper.get('[data-usage="COVER_LETTER"]').text()).toContain('자소서')

    aiUsageApi.fetchAiUsage.mockResolvedValue(
      usage({ analysis: 5, feedback: 10, file: 20, coverLetter: 5 }),
    )
    setActivePinia(createPinia())
    const empty = await mountPanel()
    expect(empty.findAll('[data-usage]')).toHaveLength(0)
    expect(empty.get('[data-message="no-usage"]').text()).toBe(
      '오늘은 아직 AI 기능을 쓰지 않았어요',
    )
  })

  it('AU-1 AC59 한도 없는 계정(exempt)에는 사용량 판을 그리지 않는다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue({ ...usage(), exempt: true })
    const wrapper = await mountPanel()
    expect(wrapper.find('[data-section="ai-usage"]').exists()).toBe(false)
  })
})
