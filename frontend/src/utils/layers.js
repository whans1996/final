// 파일 레이어의 화면 라벨과 순서 (docs/specs/F-06-overview-explanation.md 5.5절).
// 순서는 F-05a 선별 우선순위(controller → service → mapper → vue → js → config → domain → other)와 같다.

export const LAYER_ORDER = [
  'controller',
  'service',
  'mapper',
  'vue',
  'js',
  'config',
  'domain',
  'other',
  // 분석 때 선별하지 않는 인덱스 전용 레이어 (F-26a, 선별 밖 목록 F-28b)
  'test',
  'migration',
  'deploy',
  'doc',
]

// UX-7 AC37: 코드 지도의 모든 보기(공부용 지도·층 목록·폴더·표)와 파일 탭이 같은 이름 한 벌을 쓴다.
// 입문자가 기술 이름(컨트롤러·매퍼) 대신 하는 일로 읽게 한다. 기술 이름은 LAYER_TECH로 옆에 작게 붙인다
export const LAYER_LABELS = {
  vue: '화면',
  js: '화면 도우미',
  controller: 'API 입구',
  service: '업무 처리',
  mapper: '데이터 접근',
  domain: '데이터 모양',
  config: '설정·보안',
  other: '기타',
  test: '테스트',
  migration: '마이그레이션',
  deploy: '실행·배포',
  // 요청 경로에만 나온다: 다른 서버 파일의 함수 (AS-1 AC6)
  server: '서버 함수',
  doc: '문서',
}

/** 층의 기술 이름 (UX-7 AC37, 툴팁·보조 글) */
export const LAYER_TECH = {
  vue: 'Vue 컴포넌트',
  js: 'JS·TS 모듈',
  controller: '컨트롤러',
  service: '서비스',
  mapper: '매퍼·리포지토리',
  domain: '도메인·DTO',
  config: '설정',
}

export function layerLabel(layer) {
  return LAYER_LABELS[layer] ?? layer
}

function rank(layer) {
  const index = LAYER_ORDER.indexOf(layer)
  return index === -1 ? LAYER_ORDER.length : index
}

/** `layer` 필드를 가진 항목을 레이어 순서로 정렬한다 (같은 레이어는 원래 순서 유지). */
export function sortByLayer(items) {
  return [...items].sort((a, b) => rank(a.layer) - rank(b.layer))
}

/** 항목을 레이어별로 묶어 `[{ layer, label, items }]`를 레이어 순서로 돌려준다. 묶음 안 순서는 입력 순서. */
export function groupByLayer(items) {
  const groups = new Map()
  for (const item of items) {
    if (!groups.has(item.layer)) groups.set(item.layer, [])
    groups.get(item.layer).push(item)
  }
  return sortByLayer([...groups.keys()].map((layer) => ({ layer }))).map(({ layer }) => ({
    layer,
    label: layerLabel(layer),
    items: groups.get(layer),
  }))
}
