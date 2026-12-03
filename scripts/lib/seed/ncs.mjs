// 시드 NCS 능력단위와 시드 카드 연결 → R__seed_ncs_units.sql (K-2a AC1·AC2, spec 4절).
// 능력단위 원본은 스냅샷 data/ncs/ncs-units.json(scripts/ncs-fetch.mjs), 카드 연결은 카드 frontmatter `ncs:`(쉼표로 나눈 코드)이고
// 없으면 카테고리 기본 연결(backend/src/main/resources/ncs/category-defaults.json, AI 초안 카드 연결 AC3과 같은 파일)을 쓴다.
import { sortCards, sqlString, toRow } from './card.mjs';

export const NCS_SNAPSHOT = 'data/ncs/ncs-units.json';
export const NCS_DEFAULTS = 'backend/src/main/resources/ncs/category-defaults.json';
export const NCS_OUT = 'backend/src/main/resources/db/migration/R__seed_ncs_units.sql';

/** "a, b ,a" → ['a', 'b'] (빈칸·중복 제거, 순서 유지) */
export function parseNcsCodes(value) {
  return [
    ...new Set(
      String(value ?? '')
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean),
    ),
  ];
}

/** 카드 하나의 연결 코드: frontmatter ncs가 있으면 그것, 없으면 카테고리 기본 연결 */
export function cardNcsCodes(card, defaults) {
  if (card.front.ncs !== undefined) return parseNcsCodes(card.front.ncs);
  return [...(defaults[toRow(card).category] ?? [])];
}

/** 스냅샷에 없는 코드, 연결이 하나도 없는 카드 → [{ file, message }] (카드 순, 그다음 기본 연결 파일) */
export function ncsProblems(cards, snapshot, defaults) {
  const known = new Set(snapshot.units.map((u) => u.code));
  const out = [];
  for (const card of cards) {
    const codes = cardNcsCodes(card, defaults);
    if (!codes.length) {
      out.push({ file: card.file, message: `연결할 NCS 능력단위가 없음 (frontmatter의 ncs 값도, 카테고리 ${toRow(card).category}의 기본 연결도 없음)` });
    }
    for (const c of codes) if (!known.has(c)) out.push({ file: card.file, message: `스냅샷에 없는 NCS 코드 ${c}: ${NCS_SNAPSHOT}의 코드를 쓴다` });
  }
  for (const [category, codes] of Object.entries(defaults)) {
    for (const c of codes) if (!known.has(c)) out.push({ file: NCS_DEFAULTS, message: `스냅샷에 없는 NCS 코드 ${c} (카테고리 ${category}): ${NCS_SNAPSHOT}의 코드를 쓴다` });
  }
  return out;
}

/** ISO 시각 → KST 'YYYY-MM-DD HH:MM:SS' (DB 세션 시간대 +09:00, backend/CLAUDE.md "시각") */
export function toKstDatetime(iso) {
  const t = new Date(iso);
  if (Number.isNaN(t.getTime())) throw new Error(`시각을 읽을 수 없음: ${iso}`);
  return new Date(t.getTime() + 9 * 3600_000).toISOString().slice(0, 19).replace('T', ' ');
}

const HEADER = `-- 생성 파일, 직접 고치지 말 것.
-- 원본은 NCS 스냅샷 ${NCS_SNAPSHOT}(scripts/ncs-fetch.mjs)과 시드 카드 frontmatter \`ncs:\`,
-- 카테고리 기본 연결 ${NCS_DEFAULTS}이고 \`node scripts/seed-build.mjs\`로 다시 만든다 (K-2a AC1·AC2).
-- CI가 \`seed-build.mjs --check\`로 원본과 같은지 확인한다.
--
-- NCS 능력단위 (DS-10, 한국산업인력공단 · 공공데이터포털 15150267 · 이용허락범위 제한 없음). 개발 6종 세분류, 구버전 제외.
-- 이름순으로 R__seed_concepts.sql 뒤에 실행된다 (카드가 먼저 있어야 이름으로 연결한다).
-- 주의
--   - 능력단위는 지우지 않고 upsert만 한다 (카드 연결 보존). 관리자 동기화(POST /api/admin/ncs-units/sync)가
--     스냅샷보다 최근에 받은 값이면 그대로 둔다 (synced_at 비교, synced_at은 마지막 줄에서 바꾼다).
--   - 시드 카드(source=SEED)의 연결은 지운 뒤 카드 이름으로 다시 넣는다. AI 초안 카드의 연결(AC3)은 건드리지 않는다.
`;

const pad = (col) => col.padEnd(17);
const KEEP_NEWER = ['name', 'level', 'definition', 'large_class', 'middle_class', 'small_class', 'sub_class', 'source_linked_on'];
const UNIT_UPSERT = [
  'AS seed',
  'ON DUPLICATE KEY UPDATE',
  ...KEEP_NEWER.map((c) => `    ${pad(c)}= IF(seed.synced_at >= ncs_units.synced_at, seed.${c}, ncs_units.${c}),`),
  `    ${pad('synced_at')}= GREATEST(seed.synced_at, ncs_units.synced_at);`,
].join('\n');

const sqlNullable = (v) => (v == null ? 'NULL' : sqlString(v));
const byCode = (a, b) => (a.code < b.code ? -1 : a.code > b.code ? 1 : 0);

/** 스냅샷·카드·기본 연결로 R__seed_ncs_units.sql 전체. 입력 순서와 관계없이 같은 입력이면 같은 출력 */
export function buildNcsSql(snapshot, cards, defaults) {
  const synced = sqlString(toKstDatetime(snapshot.source.fetchedAt));
  const units = [...snapshot.units].sort(byCode);
  const out = [
    HEADER,
    'INSERT INTO ncs_units (code, name, level, definition, large_class, middle_class, small_class, sub_class, source_linked_on, synced_at) VALUES',
  ];
  units.forEach((u, i) => {
    out.push(
      `(${sqlString(u.code)}, ${sqlString(u.name)}, ${Number(u.level)},`,
      ` ${sqlString(u.definition)}, ${sqlString(u.largeClass)}, ${sqlString(u.middleClass)}, ${sqlString(u.smallClass)}, ${sqlString(u.subClass)}, ${sqlNullable(u.sourceLinkedOn)}, ${synced})${i < units.length - 1 ? ',' : ''}`,
    );
  });
  out.push(UNIT_UPSERT, '');

  out.push('-- 시드 카드 ↔ 능력단위 (카드 생성 순)', "DELETE cnu FROM concept_ncs_units cnu JOIN concepts c ON c.id = cnu.concept_id WHERE c.source = 'SEED';");
  const links = sortCards(cards).flatMap((card) => cardNcsCodes(card, defaults).map((code) => [toRow(card).name, code]));
  if (links.length) {
    out.push('INSERT INTO concept_ncs_units (concept_id, ncs_code)', 'SELECT c.id, l.ncs_code', 'FROM concepts c JOIN (');
    links.forEach(([name, code], i) => {
      out.push(i === 0 ? `    SELECT ${sqlString(name)} AS name, ${sqlString(code)} AS ncs_code` : `    UNION ALL SELECT ${sqlString(name)}, ${sqlString(code)}`);
    });
    out.push(') l ON l.name = c.name', "WHERE c.source = 'SEED';");
  }
  out.push('');
  return out.join('\n');
}
