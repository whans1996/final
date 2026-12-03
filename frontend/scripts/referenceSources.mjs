// 개념 카드 참고 문서 목록을 Vite 가상 모듈 `virtual:reference-sources`로 내보낸다 (#291).
// 정본은 저장소 루트 data/datasets.json의 DS-01 sources다. 화면(/licenses)이 쓰는 필드만 골라
// 번들에 넣으므로 다른 데이터셋(eval 보관 위치 등)의 메타데이터는 브라우저로 나가지 않는다.
// 바탕 오픈데이터(DS-10 NCS, K-2a AC16)는 같은 모듈의 이름 있는 export `openData`로 내보낸다.
import { readFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const VIRTUAL_ID = 'virtual:reference-sources'
const RESOLVED_ID = '\0' + VIRTUAL_ID
// new URL()은 테스트(jsdom)에서 jsdom URL이 되어 fileURLToPath가 거부하므로 문자열로 푼다
const DATASETS = resolve(dirname(fileURLToPath(import.meta.url)), '../../data/datasets.json')
const FIELDS = ['name', 'url', 'license', 'licenseUrl', 'use']
const LINK_FIELDS = ['url', 'licenseUrl']

export function pickReferenceSources(datasets) {
  const sources = datasets?.datasets?.find((d) => d.id === 'DS-01')?.sources
  if (!Array.isArray(sources) || sources.length === 0) {
    throw new Error('data/datasets.json에 DS-01 sources가 없습니다 (#291 참고 문서와 라이선스)')
  }
  return sources.map((s, i) => {
    const picked = Object.fromEntries(FIELDS.map((f) => [f, String(s[f] ?? '').trim()]))
    // 빈 이름이나 https가 아닌 주소는 빈 항목·현재 페이지 링크·javascript: 링크가 되므로 빌드를 멈춘다
    const bad = [
      !picked.name && 'name',
      ...LINK_FIELDS.filter((f) => !/^https:\/\/\S+$/i.test(picked[f])),
    ].filter(Boolean)
    if (bad.length) {
      throw new Error(
        `data/datasets.json DS-01 sources[${i}]의 ${bad.join('·')}가 비었거나 https 주소가 아닙니다`,
      )
    }
    return picked
  })
}

// 화면에 보이는 바탕 오픈데이터 (K-2a AC16). id 순서대로 이름·제공 기관·주소·라이선스만 고른다
const OPEN_DATA_IDS = ['DS-10']
const OPEN_DATA_FIELDS = ['name', 'provider', 'url', 'license']

export function pickOpenData(datasets) {
  return OPEN_DATA_IDS.map((id) => {
    const dataset = datasets?.datasets?.find((d) => d.id === id)
    const picked = Object.fromEntries(
      OPEN_DATA_FIELDS.map((f) => [f, String(dataset?.[f] ?? '').trim()]),
    )
    const bad = [
      ...OPEN_DATA_FIELDS.filter((f) => f !== 'url' && !picked[f]),
      !/^https:\/\/\S+$/i.test(picked.url) && 'url',
    ].filter(Boolean)
    if (bad.length) {
      throw new Error(
        `data/datasets.json ${id}의 ${bad.join('·')}가 비었거나 https 주소가 아닙니다`,
      )
    }
    return picked
  })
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
      const datasets = JSON.parse(readFileSync(file, 'utf8'))
      const sources = pickReferenceSources(datasets)
      const openData = pickOpenData(datasets)
      return [
        `export default ${JSON.stringify(sources)}`,
        `export const openData = ${JSON.stringify(openData)}`,
      ].join('\n')
    },
  }
}
