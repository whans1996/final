import { readFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import LicensesView from '@/views/concept/LicensesView.vue'
import { pickReferenceSources } from '../../../scripts/referenceSources.mjs'

// 정본은 data/datasets.json DS-01 (#291). 화면은 Vite 가상 모듈로 같은 파일을 읽는다
const datasets = JSON.parse(
  readFileSync(
    resolve(dirname(fileURLToPath(import.meta.url)), '../../../../data/datasets.json'),
    'utf8',
  ),
)
const ds01 = datasets.datasets.find((d) => d.id === 'DS-01').sources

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
