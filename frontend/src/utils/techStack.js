// 기술 이름 목록에서 같은 것을 다르게 적은 항목을 하나로 합친다 (JWT / JWT (jjwt), H2 / H2 Database, Vue / Vue 3).
// 설정 파일에서 찾은 이름과 AI가 적은 이름이 함께 들어와 겹친다. 더 자세히 적은 쪽을 남기고 순서는 처음 나온 자리를 지킨다.
// Vue Router·Spring Data JPA처럼 다른 이름은 합치지 않는다.

function keyOf(name) {
  return name
    .toLowerCase()
    .replace(/\([^)]*\)/g, ' ')
    .replace(/\bv?\d+(\.(\d+|x))*\b/g, ' ')
    .replace(/\bdatabase\b/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
}

export function uniqueTech(names) {
  const byKey = new Map()
  for (const name of names ?? []) {
    const key = keyOf(name) || name
    const kept = byKey.get(key)
    if (!kept || name.length > kept.length) byKey.set(key, name)
  }
  return [...byKey.values()]
}
