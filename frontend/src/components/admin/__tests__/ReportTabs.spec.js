import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import AdminLayout from '@/layouts/AdminLayout.vue'
import ReportTabs from '@/components/admin/ReportTabs.vue'
import { routes } from '@/router'

// 신고 3종 뷰 대신 탭 머리만 그리는 자리 (API를 부르지 않게). 라우트 이름·경로·adminNav는 실제 정의 그대로 쓴다
const ReportStub = { components: { ReportTabs }, template: '<ReportTabs />' }
const REPORT_ROUTES = ['admin-explanation-reports', 'admin-quiz-reports', 'admin-community-reports']

async function mountReports(path) {
  const admin = routes.find((r) => r.path === '/admin')
  const children = admin.children
    .filter((c) => REPORT_ROUTES.includes(c.name))
    .map((c) => ({ ...c, component: ReportStub }))
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/admin', component: AdminLayout, children }],
  })
  await router.push(path)
  await router.isReady()
  const wrapper = mount({ template: '<RouterView />' }, { global: { plugins: [router] } })
  await flushPromises()
  return { wrapper, router }
}

const tabs = (wrapper) => wrapper.findAll('nav[aria-label="신고 종류"] a')
const menu = (wrapper) => wrapper.findAll('nav[aria-label="관리 메뉴"] a')
const current = (links) =>
  links.filter((a) => a.attributes('aria-current') === 'page').map((a) => a.text())

describe('ReportTabs (NU-1h AC-H3)', () => {
  it('NU1h AC-H3 탭 3개는 라우트 3개로 가는 링크이고 지금 라우트에 aria-current="page"다', async () => {
    const { wrapper } = await mountReports('/admin/quiz-reports')

    expect(tabs(wrapper).map((a) => [a.text(), a.attributes('href')])).toEqual([
      ['설명 신고·수준 지표', '/admin/explanation-reports'],
      ['퀴즈 신고', '/admin/quiz-reports'],
      ['글 신고', '/admin/community-reports'],
    ])
    expect(current(tabs(wrapper))).toEqual(['퀴즈 신고'])
    expect(wrapper.find('h1').text()).toBe('신고 처리')
    // 지금 탭에만 파란 길 밑줄(장식)이 있다
    expect(wrapper.findAll('[data-role="report-tab-path"]')).toHaveLength(1)
    expect(wrapper.find('[data-role="report-tab-path"]').attributes('aria-hidden')).toBe('true')
  })

  it('NU1h AC-H3 탭을 누르면 주소가 바뀌고, 관리 탭은 계속 "신고 처리"가 지금 위치다 (UX-4)', async () => {
    const { wrapper, router } = await mountReports('/admin/explanation-reports')
    expect(current(tabs(wrapper))).toEqual(['설명 신고·수준 지표'])
    expect(current(menu(wrapper))).toEqual(['신고 처리'])

    await tabs(wrapper)[2].trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.name).toBe('admin-community-reports')
    expect(current(tabs(wrapper))).toEqual(['글 신고'])
    expect(current(menu(wrapper))).toEqual(['신고 처리'])
  })

  it('UX-4 관리 탭 "신고 처리"를 누르면 첫 신고 종류(설명 신고)로 간다', async () => {
    const { wrapper, router } = await mountReports('/admin/community-reports')

    await menu(wrapper)
      .find((a) => a.text() === '신고 처리')
      .trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.name).toBe('admin-explanation-reports')
    expect(current(tabs(wrapper))).toEqual(['설명 신고·수준 지표'])
  })
})
