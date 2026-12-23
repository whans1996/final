// 흐름 단계를 표지판 길(FlowRail)의 표지로 바꾼다. 단원 화면과 샘플 체험이 같이 쓴다 (UX-17).
// puzzled: 지나왔지만 "왜?"를 아직 안 연 단계 (파란 ? 표지로 남는다). settled면 모두 !로 바뀐다
export function toRailSteps(steps, { index, opened, settled = false }) {
  return steps.map((s, i) => ({
    order: s.order,
    // AS-1 AC4: 엔티티 단계(table)는 데이터 층에 둔다
    layer: s.table ? 'entity' : s.layer,
    title: s.symbol || fileName(s.path),
    puzzled: i <= index && Boolean(s.why) && !opened.has(s.order) && !settled,
  }))
}

const fileName = (path) =>
  String(path ?? '')
    .split(/[\\/]/)
    .pop()

const LAYER = {
  vue: ['fe', '화면'],
  js: ['fe', '화면'],
  controller: ['controller', 'API 입구'],
  config: ['controller', 'API 입구'],
  service: ['service', '업무 처리'],
  mapper: ['db', '데이터 접근'],
  repository: ['db', '데이터 접근'],
  domain: ['db', '데이터 모양'],
  entity: ['db', '데이터 모양'],
}
/** 층 키와 이름. 모르는 층은 업무 처리로, 층이 비면 이름을 붙이지 않는다 (거짓 위치를 보이지 않게) */
export function layerOf(layer) {
  if (layer == null || layer === '') return ['', '']
  return LAYER[String(layer).toLowerCase()] ?? LAYER.service
}

/** 순서 맞추기 칸의 글자: 파일 이름, 같은 파일을 두 번 지나면 메서드 이름까지 */
export function orderLabels(steps) {
  const names = steps.map((s) => fileName(s.path))
  return steps.map((s, i) =>
    names.filter((n) => n === names[i]).length > 1 && s.symbol
      ? `${names[i]} · ${s.symbol}`
      : names[i],
  )
}
