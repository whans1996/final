import { readFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { afterEach, describe, expect, it } from 'vitest'
import { nextTick } from 'vue'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import LicensesView from '@/views/concept/LicensesView.vue'
import { OSS_GROUP_LABELS } from '@/content/ossLicenses'
import {
  REDUCED,
  mockIntersectionObserver,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'
import { pickOpenData, pickReferenceSources } from '../../../scripts/referenceSources.mjs'

// 정본은 data/datasets.json DS-01 (#291). 화면은 Vite 가상 모듈로 같은 파일을 읽는다
const datasets = JSON.parse(
  readFileSync(
    resolve(dirname(fileURLToPath(import.meta.url)), '../../../../data/datasets.json'),
    'utf8',
  ),
)
const ds01 = datasets.datasets.find((d) => d.id === 'DS-01').sources
const ds10 = datasets.datasets.find((d) => d.id === 'DS-10')

async function mountView() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:any(.*)*', component: { template: '<div />' } }],
  })
  await router.push('/licenses')
  await router.isReady()
  const wrapper = mount(LicensesView, { global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

describe('LicensesView (#291 참고 문서와 라이선스)', () => {
  it('#291 DS-01 출처마다 문서(새 창 링크)·라이선스(새 창 링크)·쓰는 방식을 보여 준다', async () => {
    const wrapper = await mountView()

    expect(wrapper.find('h1').text()).toBe('참고 문서와 라이선스')
    const items = wrapper.findAll('[data-role="reference-source"]')
    expect(items).toHaveLength(ds01.length)
    ds01.forEach((source, i) => {
      const item = items[i]
      const doc = item.find('[data-role="doc"]')
      expect(doc.text()).toBe(source.name)
      expect(doc.attributes('href')).toBe(source.url)
      expect(doc.attributes('target')).toBe('_blank')
      expect(doc.attributes('rel')).toBe('noopener noreferrer')
      const license = item.find('[data-role="license"]')
      expect(license.text()).toBe(source.license)
      expect(license.attributes('href')).toBe(source.licenseUrl)
      expect(license.attributes('rel')).toBe('noopener noreferrer')
      expect(item.find('[data-role="use"]').text()).toBe(source.use)
    })
  })

  it('#291 카드 작성 원칙과 카드별 출처 위치를 안내하고 개념 카드 목록으로 연결한다', async () => {
    const wrapper = await mountView()

    const intro = wrapper.find('[data-role="intro"]').text()
    expect(intro).toContain('새로 쓴')
    expect(intro).toContain('관리자가 검토')
    // WP-7 AC36 (R22): 기본 카드는 AI와 함께 새로 쓴 글, 검사기로 원문 인용을 막고 위험군은 다시 써서 원문과 대조
    expect(intro).toContain(
      '기본 카드는 팀이 AI(Claude Code)와 함께 공식 문서를 읽고 새로 쓴 글입니다. 원문 문장을 그대로 옮기지 않도록 검사기로 막고, 저작권 위험이 큰 출처(Oracle Java·MDN·MySQL 문서)의 카드는 원문 문장·예제를 옮기지 않고 다시 쓴 뒤 원문과 대조해 검수했습니다. 출처 링크는 더 읽을 곳입니다.',
    )
    expect(intro).toContain('Adapted from')
    expect(intro).toContain('출처')
    expect(wrapper.find('a[href="/concepts"]').exists()).toBe(true)
  })
})

describe('pickReferenceSources (#291)', () => {
  it('#291 DS-01 sources에서 화면에 쓰는 필드만 고르고 다른 데이터셋은 넣지 않는다', () => {
    const picked = pickReferenceSources({
      datasets: [
        {
          id: 'DS-01',
          sources: [
            {
              name: 'A 문서',
              url: 'https://a.example/',
              license: 'MIT',
              licenseUrl: 'https://a.example/LICENSE',
              use: '요약·링크',
              note: '내부 메모',
            },
          ],
        },
        { id: 'DS-04', split: 'eval', storage: 'private' },
      ],
    })

    expect(picked).toEqual([
      {
        name: 'A 문서',
        url: 'https://a.example/',
        license: 'MIT',
        licenseUrl: 'https://a.example/LICENSE',
        use: '요약·링크',
      },
    ])
  })

  it.each([
    ['name', ''],
    ['url', ''],
    ['url', 'javascript:alert(1)'],
    ['licenseUrl', undefined],
    ['licenseUrl', 'http://a.example/LICENSE'],
  ])(
    '#291 출처 필드 %s = %j이면 빌드를 멈춘다 (빈 이름·https 아닌 링크를 그리지 않는다)',
    (field, value) => {
      const source = {
        name: 'A 문서',
        url: 'https://a.example/',
        license: 'MIT',
        licenseUrl: 'https://a.example/LICENSE',
        use: '요약',
        [field]: value,
      }
      expect(() =>
        pickReferenceSources({ datasets: [{ id: 'DS-01', sources: [source] }] }),
      ).toThrow(/DS-01/)
    },
  )

  it('#291 DS-01 sources가 없으면 빌드를 멈춘다 (빈 안내 화면으로 배포하지 않는다)', () => {
    expect(() => pickReferenceSources({ datasets: [{ id: 'DS-02' }] })).toThrow(/DS-01/)
  })
})

describe('LicensesView 바탕 오픈데이터 (K-2a AC16)', () => {
  it('AC16 DS-01 출처 목록과 함께 DS-10 NCS(한국산업인력공단, 이용허락범위 제한 없음, 공공데이터포털 주소)를 보인다', async () => {
    const wrapper = await mountView()

    const item = wrapper.find('[data-role="open-data"]')
    expect(item.exists()).toBe(true)
    expect(item.text()).toContain('NCS')
    expect(item.text()).toContain('한국산업인력공단')
    expect(item.text()).toContain('이용허락범위 제한 없음')
    const link = item.find('a[data-role="open-data-link"]')
    expect(link.attributes('href')).toBe(ds10.url)
    expect(link.attributes('href')).toContain('data.go.kr')
    expect(link.attributes('rel')).toBe('noopener noreferrer')
    expect(wrapper.findAll('[data-role="reference-source"]')).toHaveLength(ds01.length)
  })
})

describe('pickOpenData (K-2a AC16)', () => {
  it('AC16 DS-10에서 화면에 쓰는 필드(이름·제공 기관·주소·라이선스)만 고른다', () => {
    expect(
      pickOpenData({
        datasets: [
          {
            id: 'DS-10',
            name: 'NCS 능력단위',
            provider: '한국산업인력공단',
            url: 'https://www.data.go.kr/data/15150267/openapi.do',
            license: '이용허락범위 제한 없음',
            path: 'data/ncs/ncs-units.json',
          },
        ],
      }),
    ).toEqual([
      {
        name: 'NCS 능력단위',
        provider: '한국산업인력공단',
        url: 'https://www.data.go.kr/data/15150267/openapi.do',
        license: '이용허락범위 제한 없음',
      },
    ])
  })

  it('AC16 DS-10 주소가 https가 아니면 빌드를 멈춘다', () => {
    expect(() =>
      pickOpenData({
        datasets: [
          { id: 'DS-10', name: 'NCS', provider: '공단', url: 'javascript:alert(1)', license: 'x' },
        ],
      }),
    ).toThrow(/DS-10/)
  })
})

describe('LicensesView 사용한 소프트웨어·글꼴 (WP-3 AC11)', () => {
  it('WP-3 AC11 package.json dependencies의 모든 패키지와 BE 주요 의존성을 이름·라이선스·주소로 보인다', async () => {
    const pkg = JSON.parse(
      readFileSync(
        resolve(dirname(fileURLToPath(import.meta.url)), '../../../package.json'),
        'utf8',
      ),
    )
    const wrapper = await mountView()

    expect(wrapper.find('[data-role="oss-heading"]').text()).toBe('사용한 소프트웨어·글꼴')
    const shown = wrapper.findAll('[data-role="oss"]').map((li) => ({
      name: li.find('[data-role="oss-name"]').text(),
      license: li.find('[data-role="oss-license"]').text(),
      href: li.find('[data-role="oss-name"]').attributes('href'),
    }))
    const missing = Object.keys(pkg.dependencies).filter(
      (dep) => !shown.some((item) => item.name === dep),
    )
    expect(missing).toEqual([])
    for (const be of [
      'Spring Boot',
      'MyBatis',
      'JJWT',
      'MySQL Connector/J',
      'springdoc',
      'Flyway',
    ]) {
      expect(shown.some((item) => item.name.includes(be))).toBe(true)
    }
    // 지운 의존성이 목록에 남지 않는다 (WP-12b AC6에서 gsap 제거, PR 리뷰)
    expect(shown.some((item) => item.name === 'gsap')).toBe(false)
    shown.forEach((item) => {
      expect(item.license).not.toBe('')
      expect(item.href).toMatch(/^https:\/\//)
    })
  })
})

describe('LicensesView 물음길 모양 (NU-1h AC-H2)', () => {
  afterEach(restoreBrowserMocks)

  it('NU1h AC-H2 "카드 한 장이 만들어지는 길" 세 단계(첫 단계는 출처 수)와 출처·오픈데이터·소프트웨어 절 제목을 보인다', async () => {
    const wrapper = await mountView()

    const figure = wrapper.find('[data-role="card-flow"]')
    expect(figure.find('figcaption').text()).toBe('카드 한 장이 만들어지는 길')
    const steps = figure.findAll('[data-role="flow-step"]').map((s) => s.text())
    expect(steps).toEqual([
      `공식 문서를 읽고참고 문서 ${ds01.length}곳`,
      '새로 써서원문 문장을 옮기지 않음',
      '원문과 대조검사기 + 사람 검수',
    ])
    expect(wrapper.find('#licenses-sources').text()).toBe(`참고한 공식 문서 ${ds01.length}`)
    expect(wrapper.find('#licenses-open-data').text()).toBe('바탕 오픈데이터')
    expect(wrapper.findAll('[data-oss-group]').map((g) => g.attributes('data-oss-group'))).toEqual(
      Object.keys(OSS_GROUP_LABELS),
    )
  })

  it('NU1h AC-H2 연출: 그림이 들어오면 단계 사이 선 2개가 차례로 한 번 채워지고 빛 점이 한 번 지나간다', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    const wrapper = await mountView()

    const lines = () => wrapper.findAll('[data-role="flow-line"]')
    expect(lines()).toHaveLength(2)
    lines().forEach((l) => expect(l.attributes('style')).toContain('scaleX(0)'))

    observers.forEach((o) => o.emit(true))
    await nextTick()
    lines().forEach((l) => {
      expect(l.attributes('style')).toContain('vn-rail-fill')
      expect(l.attributes('style')).not.toContain('infinite')
    })
    expect(wrapper.findAll('[data-role="flow-dot"]')).toHaveLength(2)
  })

  it('NU1h AC-H2 동작 줄이기면 선이 다 채워진 채로 보이고 빛 점이 없다', async () => {
    mockMatchMedia(REDUCED)
    const wrapper = await mountView()

    lines(wrapper).forEach((l) => expect(l.attributes('style') ?? '').not.toContain('scaleX(0)'))
    expect(wrapper.find('[data-role="flow-dot"]').exists()).toBe(false)
  })
})

function lines(wrapper) {
  return wrapper.findAll('[data-role="flow-line"]')
}
