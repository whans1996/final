// 흐름 단계를 물음표 길(FlowRail)의 역으로 바꾼다. 단원 화면과 샘플 체험이 같이 쓴다 (UX-17).
// puzzled: 지나왔지만 "왜?"를 아직 안 연 역 (파란 물음표로 남는다). settled면 모두 펴진다
export function toRailSteps(steps, { index, opened, settled = false }) {
  return steps.map((s, i) => ({
    order: s.order,
    // AS-1 AC4: 엔티티 단계(table)는 데이터 층에 둔다
    layer: s.table ? 'entity' : s.layer,
    title:
      s.symbol ||
      String(s.path ?? '')
        .split(/[\\/]/)
        .pop(),
    puzzled: i <= index && Boolean(s.why) && !opened.has(s.order) && !settled,
  }))
}
