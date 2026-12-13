// UC-6 C3·C5 NCS 능력단위 칩 라벨 (순수 함수).
// C5: 같은 목록에 이름이 같은 단위가 둘 이상이면 이름 뒤에 수준을 붙여 구분한다 ("SW아키텍처 설계 · 6수준").
// C3: 코드로 다루지 않는 단위(codeCovered === false)는 title로 알린다. 값이 없으면(옛 응답) 코드로 다루는 단위로 본다.

/** 칩에 보일 이름. units는 같은 칩 줄에 함께 보이는 단위들 */
export function ncsUnitName(unit, units = []) {
  const same = units.filter((u) => u.name === unit.name).length
  return same > 1 ? `${unit.name} · ${unit.level}수준` : unit.name
}

/** 코드로 다루지 않는 단위인가 */
export function isNonCodeUnit(unit) {
  return unit?.codeCovered === false
}

/** 칩 title (마우스를 올리면 보이는 설명) */
export function ncsUnitTitle(unit) {
  const base = `NCS 수준 ${unit.level}`
  return isNonCodeUnit(unit) ? `${base} · 코드로 다루지 않는 단위` : base
}
