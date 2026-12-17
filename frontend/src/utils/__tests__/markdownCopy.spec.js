import { describe, expect, it } from 'vitest'
import { blobText, stripRepoLinks } from '@/utils/markdownCopy'

const REPO = 'https://github.com/whans/todo-app'

// NU-3 AC36: "저장소 링크 넣기"를 끄면 Markdown에서 저장소 주소 줄·링크를 뺀다 (링크 글자는 남긴다)
describe('stripRepoLinks (NU-3 AC36)', () => {
  it('AC36 저장소 주소로 가는 Markdown 링크는 글자만 남긴다 (커밋 고정 링크 포함)', () => {
    const md = [
      '- 근거: [src/App.vue#L3-L9](https://github.com/whans/todo-app/blob/abc1234/src/App.vue#L3-L9)',
      '- 문서: [MDN](https://developer.mozilla.org/ko/)',
    ].join('\n')

    expect(stripRepoLinks(md, REPO)).toBe(
      ['- 근거: src/App.vue#L3-L9', '- 문서: [MDN](https://developer.mozilla.org/ko/)'].join('\n'),
    )
  })

  it('AC36 분석 내보내기의 "저장소: 주소 · " 조각을 빼고 같은 줄의 나머지는 남긴다', () => {
    const md = `# todo (v2)\n\n- 저장소: ${REPO} · 수준: 주니어 · 만든 날: 2026-12-16\n\n## 개요`

    expect(stripRepoLinks(md, REPO)).toBe(
      '# todo (v2)\n\n- 수준: 주니어 · 만든 날: 2026-12-16\n\n## 개요',
    )
  })

  it('AC36 저장소 주소만 있는 줄은 통째로 뺀다 (.git·끝 / 차이는 같게 본다)', () => {
    const md = `# 제목\n저장소: ${REPO}/\n${REPO}.git\n본문`

    expect(stripRepoLinks(md, `${REPO}.git`)).toBe('# 제목\n본문')
  })

  it('AC36 저장소 주소를 모르면 GitHub 링크와 "저장소:" 조각을 뺀다', () => {
    const md = `- 저장소: ${REPO} · 수준: 입문\n- [a.js#L1](${REPO}/blob/s/a.js#L1)`

    expect(stripRepoLinks(md, null)).toBe('- 수준: 입문\n- a.js#L1')
  })

  it('AC36 저장소와 상관없는 글은 그대로다', () => {
    const md = '# 제목\n\n- 수준: 주니어\n\n```js\nconst a = 1\n```'
    expect(stripRepoLinks(md, REPO)).toBe(md)
  })
})

describe('blobText', () => {
  it('Blob을 글로 읽는다', async () => {
    expect(await blobText(new Blob(['# 한글'], { type: 'text/markdown' }))).toBe('# 한글')
    expect(await blobText('그냥 글')).toBe('그냥 글')
  })
})
