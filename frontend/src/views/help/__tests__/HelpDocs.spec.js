import { afterEach, describe, expect, it } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import HelpView from '@/views/help/HelpView.vue'
import HelpStartView from '@/views/help/HelpStartView.vue'
import HelpMapView from '@/views/help/HelpMapView.vue'
import HelpGlossaryView from '@/views/help/HelpGlossaryView.vue'
import { routes } from '@/router'
import { GLOSSARY } from '@/utils/glossary'
import { LAYER_LABELS } from '@/utils/layers'
import { FLOW_STAGES } from '@/components/analysis/flow/flowStages'
import { mountAt } from '@/views/__tests__/viewTestUtils'

const wrappers = []
afterEach(() => wrappers.splice(0).forEach((w) => w.unmount()))

async function mountDoc(component, path) {
  const mounted = await mountAt(component, path)
  wrappers.push(mounted.wrapper)
  await flushPromises()
  return mounted
}

const DOCS = [
  { path: '/help/start', title: '처음 시작하기', key: 'start' },
  { path: '/help/map', title: '코드 지도 읽는 법', key: 'map' },
  { path: '/help/glossary', title: '용어 사전', key: 'glossary' },
]

describe('도움말 문서 세 편 (UX-7 AC79)', () => {
  it('UX-7 AC79 세 문서는 공개 route이고 탭 제목이 문서 이름이다', () => {
    for (const doc of DOCS) {
      const route = routes.find((r) => r.path === doc.path)
      expect(route?.path).toBe(doc.path)
      expect(route.meta.title).toBe(doc.title)
      expect(route.meta.requiresAuth).toBeFalsy()
      expect(route.meta.guestOnly).toBeFalsy()
    }
  })

  it('UX-7 AC79 도움말 첫 화면이 세 문서로 잇는다', async () => {
    const { wrapper } = await mountDoc(HelpView, '/help')

    const links = wrapper.findAll('[data-role="help-docs"] a')
    // UX-17: 제목 옆 알약 탭 (자주 묻는 질문이 지금 자리)
    expect(links.map((a) => a.attributes('href'))).toEqual([...DOCS.map((d) => d.path), '/help'])
    expect(links.map((a) => a.text())).toEqual([...DOCS.map((d) => d.title), '자주 묻는 질문'])
    expect(links.at(-1).attributes('aria-current')).toBe('page')
  })

  it('FR-1b 처음 시작하기에 랜딩·첫 홈과 같은 기능 지도가 있고 비회원은 "따라 읽기"가 샘플 흐름 체험으로 간다', async () => {
    const { wrapper } = await mountDoc(HelpStartView, '/help/start')

    const map = wrapper.get('[data-role="way-feature-map"]')
    const stops = map.findAll('[data-role="road-stop"] a')
    expect(stops).toHaveLength(5)
    expect(stops[1].text()).toBe('따라 읽기')
    expect(stops[1].attributes('href')).toBe('/try')
  })

  it('UX-7 AC79 처음 시작하기: 왜이코드 소개, 학습 길 4단계, 분석 요청, 지금 할 일 위치를 알린다', async () => {
    const { wrapper } = await mountDoc(HelpStartView, '/help/start')

    expect(wrapper.find('h1').text()).toBe('처음 시작하기')
    expect(wrapper.text()).toContain('왜이코드는 무엇인가요?')
    const steps = wrapper.findAll('[data-role="journey-steps"] li b').map((b) => b.text())
    // UX-17: 흐름 화면 탭과 같은 이름이어야 도움말을 보고 찾아갈 수 있다
    expect(steps).toEqual(['읽기', '확인', '내 말로', '면접'])
    expect(steps).toEqual(FLOW_STAGES.map((s) => s.label))
    expect(wrapper.find('[data-action="go-request"]').attributes('href')).toBe('/analyses/new')
    const now = wrapper.find('[data-role="where-now"]').text()
    expect(now).toContain('지금 할 일')
    expect(now).toContain('이어서 하기')
    expect(now).toContain('다음 할 일')
    // UX-17: 다음 할 일은 화면 위쪽 주황 버튼이다 (지난 화면의 막대 이름은 남기지 않는다)
    expect(now).toContain('위쪽의 주황 버튼')
    expect(wrapper.text()).not.toContain('여정 막대')
  })

  it('UX-7 AC79 코드 지도 읽는 법: 층 이름은 지도와 같은 LAYER_LABELS를 쓴다', async () => {
    const { wrapper } = await mountDoc(HelpMapView, '/help/map')

    expect(wrapper.find('h1').text()).toBe('코드 지도 읽는 법')
    const names = wrapper.findAll('[data-layer] b').map((b) => b.text())
    expect(names).toEqual([
      '화면',
      '화면 도우미',
      'API 입구',
      '업무 처리',
      '데이터 접근',
      '데이터 모양',
      '설정·보안',
    ])
    expect(names).toEqual(
      ['vue', 'js', 'controller', 'service', 'mapper', 'domain', 'config'].map(
        (k) => LAYER_LABELS[k],
      ),
    )
  })

  it('UX-7 AC79 코드 지도 읽는 법: 선 색(파랑 HTTP·초록 매퍼 DB·회색 import)과 선 누르기·지도 따라 읽기·목록 보기를 설명한다', async () => {
    const { wrapper } = await mountDoc(HelpMapView, '/help/map')

    expect(wrapper.find('[data-line="http"]').text()).toMatch(/파란 선.*HTTP/)
    expect(wrapper.find('[data-line="db"]').text()).toMatch(/초록 선.*매퍼.*DB/)
    expect(wrapper.find('[data-line="import"]').text()).toMatch(/회색 선.*불러 써요.*import/)
    expect(wrapper.find('[data-tip="why"]').text()).toContain('왜 연결됐나')
    expect(wrapper.find('[data-tip="tour"]').text()).toContain('지도 따라 읽기')
    expect(wrapper.find('[data-tip="list"]').text()).toContain('목록 보기')
  })

  it('UX-7 AC79 용어 사전: GLOSSARY 항목을 모두 용어·한 줄 뜻·개념 카드 링크(/concepts?keyword=)로 보인다', async () => {
    const { wrapper } = await mountDoc(HelpGlossaryView, '/help/glossary')

    expect(wrapper.find('h1').text()).toBe('용어 사전')
    const rows = wrapper.findAll('[data-term]')
    expect(rows).toHaveLength(GLOSSARY.length)
    GLOSSARY.forEach((entry, i) => {
      const row = rows[i]
      expect(row.find('dt').text()).toBe(entry.term)
      expect(row.find('dd').text()).toContain(entry.short)
      const url = new URL(row.find('[data-action="glossary-card"]').attributes('href'), 'http://x')
      expect(url.pathname).toBe('/concepts')
      expect(url.searchParams.get('keyword')).toBe(entry.keyword)
    })
  })

  it('UX18 AC12 코드 지도 읽는 법: 지도 방 "보는 법"과 같은 그림을 보이고, 분석이 없으니 안내 단추는 없다', async () => {
    const { wrapper } = await mountDoc(HelpMapView, '/help/map')

    const guide = wrapper.get('[data-section="city-guide"]')
    expect(guide.text()).toContain('주황색 건물')
    expect(guide.text()).not.toContain('안내 보기')
    expect(wrapper.findAll('[data-tab] b').map((b) => b.text())).toEqual([
      '지도',
      '파일 연결',
      '파일',
      '실행 흐름',
      '보는 법',
    ])
  })

  it('UX18 AC4 용어 사전: 낱말을 찾으면 용어·뜻에 든 것만 남고, 없으면 개념 카드 검색으로 잇는다', async () => {
    const { wrapper } = await mountDoc(HelpGlossaryView, '/help/glossary')
    const search = wrapper.get('[data-field="glossary-search"]')

    await search.setValue('jwt')
    expect(wrapper.findAll('[data-term]').map((r) => r.attributes('data-term'))).toContain('JWT')
    expect(wrapper.findAll('[data-term]').length).toBeLessThan(GLOSSARY.length)
    await search.setValue('없는낱말')
    expect(wrapper.findAll('[data-term]')).toHaveLength(0)
    const href = wrapper.get('[data-state="glossary-empty"] a').attributes('href')
    expect(new URL(href, 'http://x').searchParams.get('keyword')).toBe('없는낱말')
  })

  it('UX-7 AC79 세 문서 모두 도움말 첫 화면으로 돌아가는 링크가 있다', async () => {
    for (const [component, doc] of [
      [HelpStartView, DOCS[0]],
      [HelpMapView, DOCS[1]],
      [HelpGlossaryView, DOCS[2]],
    ]) {
      const { wrapper } = await mountDoc(component, doc.path)
      expect(wrapper.find('[data-role="help-docs"] a[href="/help"]').exists()).toBe(true)
      expect(wrapper.get('[data-role="help-docs"] [aria-current=page]').text()).toBe(doc.title)
    }
  })
})
