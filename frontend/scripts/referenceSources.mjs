// 개념 카드 참고 문서 목록을 Vite 가상 모듈 `virtual:reference-sources`로 내보낸다 (#291).
// 정본은 저장소 루트 data/datasets.json의 DS-01 sources다. 화면(/licenses)이 쓰는 필드만 골라
// 번들에 넣으므로 다른 데이터셋(eval 보관 위치 등)의 메타데이터는 브라우저로 나가지 않는다.
import { readFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const VIRTUAL_ID = 'virtual:reference-sources'
const RESOLVED_ID = '\0' + VIRTUAL_ID
// new URL()은 테스트(jsdom)에서 jsdom URL이 되어 fileURLToPath가 거부하므로 문자열로 푼다
const DATASETS = resolve(dirname(fileURLToPath(import.meta.url)), '../../data/datasets.json')
const FIELDS = ['name', 'url', 'license', 'licenseUrl', 'use']

export function pickReferenceSources(datasets) {
  const sources = datasets?.datasets?.find((d) => d.id === 'DS-01')?.sources
  if (!Array.isArray(sources) || sources.length === 0) {
    throw new Error('data/datasets.json에 DS-01 sources가 없습니다 (#291 참고 문서와 라이선스)')
  }
  return sources.map((s) => Object.fromEntries(FIELDS.map((f) => [f, s[f] ?? ''])))
}

export default function referenceSources(file = DATASETS) {
  return {
    name: 'vibenote:reference-sources',
    resolveId(id) {
      if (id === VIRTUAL_ID) return RESOLVED_ID
    },
    load(id) {
      if (id !== RESOLVED_ID) return
      this.addWatchFile(file)
      const sources = pickReferenceSources(JSON.parse(readFileSync(file, 'utf8')))
      return `export default ${JSON.stringify(sources)}`
    },
  }
}
