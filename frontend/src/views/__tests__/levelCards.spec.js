// AU-1 AC49: 분석 요청·내 설정의 수준 카드 3개는 1024에서 글자가 세로로 쌓이지 않게
// 최소 폭 200px 자동 줄바꿈 격자 + 한글 단어 단위 줄바꿈(break-keep)이다
import { describe, expect, it } from 'vitest'
import analysisRequest from '../AnalysisRequestView.vue?raw'
import mySettings from '../MySettingsView.vue?raw'

describe('수준 카드 격자 (AU-1 AC49)', () => {
  it.each([
    ['AnalysisRequestView', analysisRequest],
    ['MySettingsView', mySettings],
  ])('AU1 AC49 %s 수준 카드는 minmax(200px) 자동 격자이고 단어 단위로 줄바꿈한다', (_, src) => {
    const grid = src.match(/class="([^"]*)"\s+data-role="level-cards"/)
    expect(grid).not.toBeNull()
    expect(grid[1]).toMatch(
      /grid-cols-\[repeat\(auto-fit,minmax\((?:200px|min\(180px,100%\)),1fr\)\)\]/,
    )
    expect(grid[1]).toContain('break-keep')
    expect(grid[1]).not.toContain('sm:grid-cols-3')
  })
})
