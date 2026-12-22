import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import SampleListView from '@/views/SampleListView.vue'
import * as samplesApi from '@/api/samples'
import { useAuthStore } from '@/stores/auth'
import { routes } from '@/router'
import { apiError, mountAt } from './viewTestUtils'
import {
  REDUCED,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

// WP-4 AC16·AC17 샘플 체험 목록

vi.mock('@/api/samples')

const sample = (id, partial) => ({
  analysisId: id,
  title: `샘플${id}`,
  projectName: `sample-${id}`,
  level: 'BEGINNER',
  fileCount: 5,
  conceptCount: 3,
  quizQuestionCount: 4,
  ...partial,
})

async function mountList({ login = false } = {}) {
  const mounted = await mountAt(SampleListView, '/samples', {
    beforeNavigate: login
      ? () =>
          useAuthStore().setSession({
            accessToken: 'a',
            user: { id: 1, nickname: 'n', level: 'JUNIOR', role: 'USER' },
          })
      : undefined,
  })
  await flushPromises()
  return mounted
}

describe('SampleListView', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  // UX-8 AC44: 비회원 윗메뉴 맨 앞(home 묶음)에만 있고 회원은 내 프로젝트 묶음 탭 줄의 "샘플"로 온다
  it('AC16 AC44 /samples는 로그인 없이 열리고 비회원 메뉴 맨 앞(home)에 보인다', () => {
    const route = routes.find((r) => r.name === 'samples')
    expect(route.meta.requiresAuth).toBeFalsy()
    expect(route.meta.title).toBe('샘플 체험')
    expect(route.meta.nav).toMatchObject({ show: 'all', guestGroup: 'home' })
    expect(route.meta).toMatchObject({ navSection: 'projects', sectionTabs: 'projects' })
  })

  it('AC16 샘플을 행으로 보이고 누르면 /analyses/{id}?sample=1로 간다, 비회원 끝 버튼은 가입', async () => {
    samplesApi.fetchSamples.mockResolvedValue([sample(3), sample(1, { level: 'SENIOR' })])
    const { wrapper } = await mountList()

    const rows = wrapper.findAll('[data-sample-id]')
    expect(rows.map((r) => r.attributes('data-sample-id'))).toEqual(['3', '1'])
    expect(rows[0].attributes('href')).toBe('/analyses/3?sample=1')
    expect(rows[0].text()).toContain('샘플3')
    expect(rows[0].text()).toContain('파일 5 · 개념 3 · 퀴즈 4')
    expect(wrapper.find('[data-action="sample-cta"]').attributes('href')).toBe('/signup')
  })

  it('AC16 샘플이 없으면 "준비된 샘플이 없어요"', async () => {
    samplesApi.fetchSamples.mockResolvedValue([])
    const { wrapper } = await mountList()
    expect(wrapper.find('[data-empty]').text()).toBe('준비된 샘플이 없어요')
  })

  it('UX-1 UX-16 샘플이 없으면 위의 예시 분석 절(#sample)로 가는 버튼을 보인다', async () => {
    samplesApi.fetchSamples.mockResolvedValue([])
    const { wrapper } = await mountList()
    expect(wrapper.find('[data-action="landing-sample"]').attributes('href')).toBe(
      '/samples#sample',
    )
  })

  it('UX-16 샘플 투어와 샘플 분석 결과 절이 목록 위에 있고, ?motion=off면 펴짐 값이 1이다', async () => {
    samplesApi.fetchSamples.mockResolvedValue([])
    const { wrapper } = await mountList()
    expect(wrapper.find('#sample #landing-sample-title').text()).toBe(
      '샘플 길을 한 줄씩 따라가 보세요',
    )
    expect(wrapper.find('#landing-sample-detail-title').exists()).toBe(true)
    expect(wrapper.find('#sample [data-unfold]').element.style.getPropertyValue('--p')).not.toBe('')
  })

  it('AC16 실패하면 메시지와 다시 시도', async () => {
    samplesApi.fetchSamples.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버 오류가 발생했습니다.' }),
    )
    const { wrapper } = await mountList()
    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류가 발생했습니다.')
    samplesApi.fetchSamples.mockResolvedValue([sample(1)])
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('[data-sample-id]')).toHaveLength(1)
  })

  it('AC17 회원이면 끝 버튼이 "내 코드로 분석하기"', async () => {
    samplesApi.fetchSamples.mockResolvedValue([sample(1)])
    const { wrapper } = await mountList({ login: true })
    const cta = wrapper.find('[data-action="sample-cta"]')
    expect(cta.text()).toBe('내 코드로 분석하기')
    expect(cta.attributes('href')).toBe('/analyses/new')
  })
})

describe('SampleListView 물음길 (NU-1e AC-E6)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    samplesApi.fetchSamples.mockResolvedValue([sample(3), sample(1)])
  })

  afterEach(restoreBrowserMocks)

  const dotLayer = (card) => card.get('[data-role="request-dot"]').attributes('data-layer-at')

  it('NU1e AC-E6 샘플 카드마다 미니 코드 지도(aria-hidden)가 있고, 포인터를 올리거나 포커스하면 요청 점이 맨 아래 층으로 간다', async () => {
    const { wrapper } = await mountList()

    const cards = wrapper.findAll('[data-sample-id]')
    expect(cards).toHaveLength(2)
    for (const card of cards) {
      const map = card.get('[data-role="sample-map"] [data-role="map"]')
      expect(map.element.closest('[aria-hidden="true"]')).not.toBeNull()
    }
    // 처음은 맨 위 층
    expect(dotLayer(cards[0])).toBe('필터·설정')

    await cards[0].trigger('pointerenter')
    expect(dotLayer(cards[0])).toBe('저장소·DB')
    expect(dotLayer(cards[1])).toBe('필터·설정')
    expect(cards[0].get('[data-role="request-dot"]').attributes('style')).toContain('transition')
    await cards[0].trigger('pointerleave')
    expect(dotLayer(cards[0])).toBe('필터·설정')

    await cards[1].trigger('focus')
    expect(dotLayer(cards[1])).toBe('저장소·DB')
    await cards[1].trigger('blur')
    expect(dotLayer(cards[1])).toBe('필터·설정')
  })

  it('NU1e AC-E6 동작 줄이기면 요청 점이 전환 없이 바로 그 층에 있다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountList()

    const card = wrapper.get('[data-sample-id="3"]')
    await card.trigger('pointerenter')
    expect(dotLayer(card)).toBe('저장소·DB')
    expect(card.get('[data-role="request-dot"]').attributes('style')).not.toContain('transition')
  })

  it('NU1e AC-E6 카드 모양이 바뀌어도 [data-sample-id] 링크와 data-action=sample-cta를 그대로 둔다', async () => {
    const { wrapper } = await mountList({ login: true })

    expect(wrapper.get('[data-sample-id="3"]').attributes('href')).toBe('/analyses/3?sample=1')
    expect(wrapper.get('[data-action="sample-cta"]').attributes('href')).toBe('/analyses/new')
  })
})
