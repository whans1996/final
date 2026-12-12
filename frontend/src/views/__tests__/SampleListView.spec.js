import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import SampleListView from '@/views/SampleListView.vue'
import * as samplesApi from '@/api/samples'
import { useAuthStore } from '@/stores/auth'
import { routes } from '@/router'
import { apiError, mountAt } from './viewTestUtils'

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

  it('AC16 /samples는 로그인 없이 열리고 메뉴(내 코드)에 모두에게 보인다', () => {
    const route = routes.find((r) => r.name === 'samples')
    expect(route.meta.requiresAuth).toBeFalsy()
    expect(route.meta.title).toBe('샘플 체험')
    expect(route.meta.nav).toMatchObject({ show: 'all', group: 'code' })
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
