import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import AdminCommunityReportsView from '@/views/admin/AdminCommunityReportsView.vue'
import * as reportsApi from '@/api/adminCommunityReports'
import * as postsApi from '@/api/posts'
import { useAuthStore } from '@/stores/auth'
import { routes } from '@/router'
import { mountAt } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/adminCommunityReports')
vi.mock('@/api/posts')

const ROWS = [
  {
    targetType: 'COMMENT',
    targetId: 140,
    postId: 12,
    excerpt: '광고 링크 ...',
    authorId: 44,
    authorNickname: '홍보봇',
    reportCount: 3,
    reasons: { SPAM: 2, ABUSE: 1 },
    lastReportedAt: '2026-12-08T10:00:00+09:00',
  },
  {
    targetType: 'POST',
    targetId: 12,
    postId: 12,
    excerpt: '수상한 글',
    authorId: 45,
    authorNickname: '수상한사람',
    reportCount: 1,
    reasons: { OTHER: 1 },
    lastReportedAt: '2026-12-08T09:00:00+09:00',
  },
]

function asAdmin() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 99, nickname: '운영자', level: 'SENIOR', role: 'ADMIN' },
  })
}

let mounted
async function mountView() {
  mounted = await mountAt(AdminCommunityReportsView, '/admin/community-reports', {
    beforeNavigate: asAdmin,
    attachTo: document.body,
  })
  await flushPromises()
  return mounted
}

const dialog = () => document.querySelector('[role="dialog"]')
const dialogButton = (label) =>
  [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)
const rows = (wrapper) => wrapper.findAll('[data-report-target]')

describe('AdminCommunityReportsView (WP-13b AC26)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    reportsApi.fetchCommunityReports.mockResolvedValue({ items: ROWS, page: 1, size: 20, total: 2 })
  })

  afterEach(() => {
    mounted?.wrapper.unmount()
    document.body.innerHTML = ''
  })

  it('AC26 관리자 메뉴 "글 신고"이고 대상 종류·발췌·작성자·신고 수·사유 칩·새 탭 링크를 보인다', async () => {
    const admin = routes.find((r) => r.path === '/admin')
    const child = admin.children.find((c) => c.path === 'community-reports')
    expect(child.meta.adminNav.label).toBe('글 신고')

    const { wrapper } = await mountView()

    expect(reportsApi.fetchCommunityReports).toHaveBeenCalledWith({ page: 1, size: 20 })
    const first = rows(wrapper)[0]
    expect(first.text()).toContain('댓글')
    expect(first.text()).toContain('광고 링크 ...')
    expect(first.text()).toContain('홍보봇')
    expect(first.text()).toContain('신고 3')
    expect(first.findAll('[data-reason]').map((c) => c.text())).toEqual([
      '광고·도배 2',
      '욕설·비방 1',
    ])
    const link = first.find('a[data-role="report-target-link"]')
    expect(link.attributes('href')).toBe('/community/12#comment-140')
    expect(link.attributes('target')).toBe('_blank')
    expect(rows(wrapper)[1].find('a[data-role="report-target-link"]').attributes('href')).toBe(
      '/community/12',
    )
  })

  it('AC26 "무시"는 확인 뒤 신고를 지우고 행을 뺀다', async () => {
    reportsApi.dismissCommunityReport.mockResolvedValue()
    const { wrapper } = await mountView()
    reportsApi.fetchCommunityReports.mockResolvedValue({
      items: [ROWS[0]],
      page: 1,
      size: 20,
      total: 1,
    })

    await rows(wrapper)[1].find('[data-action="dismiss-report"]').trigger('click')
    await flushPromises()
    dialogButton('무시').click()
    await flushPromises()

    expect(reportsApi.dismissCommunityReport).toHaveBeenCalledWith('POST', 12)
    expect(rows(wrapper)).toHaveLength(1)
  })

  it('AC26 #408 처리하면 현재 쪽을 서버에서 다시 받아 다음 쪽 행이 당겨 온다', async () => {
    const many = Array.from({ length: 20 }, (_, i) => ({ ...ROWS[1], targetId: 200 + i }))
    const pulled = { ...ROWS[1], targetId: 300 }
    reportsApi.fetchCommunityReports
      .mockResolvedValueOnce({ items: many, page: 1, size: 20, total: 21 })
      .mockResolvedValueOnce({
        items: [...many.slice(1), pulled],
        page: 1,
        size: 20,
        total: 20,
      })
    reportsApi.dismissCommunityReport.mockResolvedValue()
    const { wrapper } = await mountView()

    await rows(wrapper)[0].find('[data-action="dismiss-report"]').trigger('click')
    await flushPromises()
    dialogButton('무시').click()
    await flushPromises()

    expect(reportsApi.fetchCommunityReports).toHaveBeenLastCalledWith({ page: 1, size: 20 })
    expect(rows(wrapper)).toHaveLength(20)
    expect(wrapper.find('[data-report-target="POST-300"]').exists()).toBe(true)
    expect(wrapper.find('[data-report-target="POST-200"]').exists()).toBe(false)
  })

  it('AC26 "삭제"는 확인 뒤 대상(댓글이면 댓글 삭제 API)을 지우고 행을 뺀다', async () => {
    postsApi.deleteComment.mockResolvedValue()
    const { wrapper } = await mountView()
    reportsApi.fetchCommunityReports.mockResolvedValue({
      items: [ROWS[1]],
      page: 1,
      size: 20,
      total: 1,
    })

    await rows(wrapper)[0].find('[data-action="delete-report-target"]').trigger('click')
    await flushPromises()
    dialogButton('삭제').click()
    await flushPromises()

    expect(postsApi.deleteComment).toHaveBeenCalledWith(12, 140)
    expect(rows(wrapper)).toHaveLength(1)
  })

  it('AC26 비었으면 "처리할 신고가 없어요"', async () => {
    reportsApi.fetchCommunityReports.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    const { wrapper } = await mountView()

    expect(wrapper.find('[data-empty]').text()).toBe('처리할 신고가 없어요')
  })

  it('AC26 2쪽의 마지막 행을 처리하면 남은 마지막 쪽으로 옮겨 다시 부른다 (PR 리뷰)', async () => {
    const many = Array.from({ length: 20 }, (_, i) => ({ ...ROWS[1], targetId: 200 + i }))
    reportsApi.fetchCommunityReports
      .mockResolvedValueOnce({ items: many, page: 1, size: 20, total: 21 })
      .mockResolvedValueOnce({ items: [ROWS[0]], page: 2, size: 20, total: 21 })
      .mockResolvedValueOnce({ items: [], page: 2, size: 20, total: 20 })
      .mockResolvedValueOnce({ items: many, page: 1, size: 20, total: 20 })
    reportsApi.dismissCommunityReport.mockResolvedValue()
    const { wrapper } = await mountView()

    await wrapper.find('nav[aria-label="페이지 이동"] [data-action="next"]').trigger('click')
    await flushPromises()
    expect(rows(wrapper)).toHaveLength(1)

    await rows(wrapper)[0].find('[data-action="dismiss-report"]').trigger('click')
    await flushPromises()
    dialogButton('무시').click()
    await flushPromises()

    expect(reportsApi.fetchCommunityReports).toHaveBeenLastCalledWith({ page: 1, size: 20 })
    expect(rows(wrapper)).toHaveLength(20)
    expect(wrapper.find('[data-empty]').exists()).toBe(false)
  })
})
