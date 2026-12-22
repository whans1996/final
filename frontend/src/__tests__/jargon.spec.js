import { describe, expect, it } from 'vitest'
import { sources } from './sourceScan.js'

// WP-5 AC12 (U10): 분석 화면 문구에 내부 용어가 남지 않는다. 주석은 지우고 본다 (코드 설명의 "선별"은 괜찮다).
// 대상은 A 영역 분석 화면(views/Analysis*·components/analysis/*·utils/analysisStatus.js)과 UX-16 새 분석 화면(design/screens). B 개념 화면의 "능력단위"는 범위 밖(spec 8절).
const JARGON = ['인덱스', '선별', 'GMS']

const SRC = sources()
const TARGETS = Object.keys(SRC).filter(
  (path) =>
    /^views\/Analysis[^/]*\.vue$/.test(path) ||
    /^components\/analysis\/[^/]+\.(vue|js)$/.test(path) ||
    /^design\/screens\/(Analyze|Run|Projects|Overview|Main|Files)Screen\.vue$/.test(path) ||
    path === 'utils/analysisStatus.js',
)

describe('분석 화면 쉬운 말 (WP-5 AC12)', () => {
  it('WP5_AC12 대상 파일을 찾는다', () => {
    expect(TARGETS).toContain('design/screens/OverviewScreen.vue')
    expect(TARGETS).toContain('components/analysis/AnalysisManagePanel.vue')
    expect(TARGETS).toContain('utils/analysisStatus.js')
  })

  it.each(JARGON)('WP5_AC12 화면 문구에 "%s"가 없다', (word) => {
    const found = TARGETS.filter((path) => SRC[path].includes(word))
    expect(found, `${word}가 남은 파일`).toEqual([])
  })
})
