// 시드 카드 선수 개념 → R__seed_prereqs.sql (WP-7 AC12, G9).
// 카드 frontmatter `prereq:`는 쉼표로 나눈 다른 시드 카드 이름이다. 없는 이름·자기 자신·순환은 문제로 낸다
// (seed-build가 생성하지 않고, seed-check ① 형식 검사가 오류로 보인다).
import { sortCards, sqlString, toRow } from './card.mjs';

export const PREREQ_OUT = 'backend/src/main/resources/db/migration/R__seed_prereqs.sql';

/** "a, b ,a" → ['a', 'b'] (빈칸·중복 제거, 순서 유지) */
export function parsePrereqNames(value) {
  return [
    ...new Set(
      String(value ?? '')
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean),
    ),
  ];
}

const prereqsOf = (card) => parsePrereqNames(card.front.prereq);

/** 없는 이름·자기 자신·순환 → [{ file, message }]. 순환은 고리마다 한 번, 고리의 첫 카드 파일에 */
export function prereqProblems(cards) {
  const byName = new Map(cards.map((c) => [toRow(c).name, c]));
  const out = [];
  const edges = new Map();
  for (const card of cards) {
    const name = toRow(card).name;
    const next = [];
    for (const p of prereqsOf(card)) {
      if (p === name) out.push({ file: card.file, message: `선수 개념에 자기 자신(${p})을 넣음` });
      else if (!byName.has(p)) out.push({ file: card.file, message: `선수 개념 "${p}"인 시드 카드가 없음 (카드 name을 그대로 쓴다)` });
      else next.push(p);
    }
    edges.set(name, next);
  }
  // 깊이 우선 탐색으로 고리를 찾는다 (0 처음, 1 탐색 중, 2 끝남)
  const state = new Map();
  const seen = new Set();
  const visit = (name, path) => {
    state.set(name, 1);
    for (const p of edges.get(name) ?? []) {
      if (state.get(p) === 1) {
        const loop = [...path.slice(path.indexOf(p)), p];
        const key = [...loop.slice(0, -1)].sort().join('\u0000');
        if (!seen.has(key)) {
          seen.add(key);
          out.push({ file: byName.get(loop[0]).file, message: `선수 개념이 순환함: ${loop.join(' → ')}` });
        }
      } else if (!state.get(p)) visit(p, [...path, p]);
    }
    state.set(name, 2);
  };
  for (const name of edges.keys()) if (!state.get(name)) visit(name, [name]);
  return out;
}

const HEADER = `-- 생성 파일, 직접 고치지 말 것.
-- 원본은 시드 카드 frontmatter \`prereq:\`(쉼표로 나눈 카드 이름)이고 \`node scripts/seed-build.mjs\`로 다시 만든다 (WP-7 AC12, G9).
-- CI가 \`seed-build.mjs --check\`로 원본과 같은지 확인한다.
-- 이름순으로 R__seed_concepts.sql 뒤에 실행된다 (카드가 먼저 있어야 이름으로 연결한다).
-- 시드 카드(source=SEED)의 선수 연결은 지운 뒤 이름으로 다시 넣는다.
`;

/** 카드들로 R__seed_prereqs.sql 전체. 같은 입력이면 같은 출력 (카드 생성 순, 카드 안은 적은 순) */
export function buildPrereqSql(cards) {
  const out = [
    HEADER,
    "DELETE cp FROM concept_prerequisites cp JOIN concepts c ON c.id = cp.concept_id WHERE c.source = 'SEED';",
  ];
  const links = sortCards(cards).flatMap((card) => prereqsOf(card).map((p) => [toRow(card).name, p]));
  if (links.length) {
    out.push('', 'INSERT INTO concept_prerequisites (concept_id, prereq_id)', 'SELECT c.id, p.id', 'FROM (');
    links.forEach(([name, prereq], i) => {
      out.push(
        i === 0
          ? `    SELECT ${sqlString(name)} AS name, ${sqlString(prereq)} AS prereq`
          : `    UNION ALL SELECT ${sqlString(name)}, ${sqlString(prereq)}`,
      );
    });
    out.push(') l', "JOIN concepts c ON c.name = l.name AND c.source = 'SEED'", 'JOIN concepts p ON p.name = l.prereq;');
  }
  out.push('');
  return out.join('\n');
}
