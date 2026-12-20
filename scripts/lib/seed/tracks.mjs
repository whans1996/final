// 개념 카드 트랙 → R__seed_tracks.sql (UX-7 AC74).
// 원본 data/seed/tracks.json은 [{ key, name, description, cards: [카드 이름, …] }] 배열이고, 배열 순서가 목록 순서·cards 순서가 읽는 순서다.
// 카드는 시드 카드 이름(toRow(card).name)으로 적는다. 없는 이름·중복·선수 카드보다 앞선 순서는 문제로 낸다 (seed-build가 생성하지 않는다).
import { parsePrereqNames } from './prereq.mjs';
import { sqlString, toRow } from './card.mjs';

export const TRACKS_SRC = 'data/seed/tracks.json';
export const TRACKS_OUT = 'backend/src/main/resources/db/migration/R__seed_tracks.sql';

/** V74 concept_tracks 컬럼 길이 */
const KEY_PATTERN = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
const KEY_MAX = 40;
const NAME_MAX = 100;
const DESCRIPTION_MAX = 500;

const isText = (v) => typeof v === 'string' && v.trim() !== '';

/** 트랙 정의 문제 → [{ track, message }]. tracks는 JSON.parse 결과 그대로 */
export function trackProblems(tracks, cards) {
  if (!Array.isArray(tracks)) return [{ track: '(전체)', message: '트랙 파일은 배열이어야 함' }];
  const byName = new Map(cards.map((c) => [toRow(c).name, c]));
  const out = [];
  const keys = new Set();
  tracks.forEach((t, i) => {
    const label = t && isText(t.key) ? t.key : `#${i + 1}`;
    const add = (message) => out.push({ track: label, message });
    if (!t || typeof t !== 'object') return add('트랙은 객체여야 함');
    if (!isText(t.key) || !KEY_PATTERN.test(t.key) || t.key.length > KEY_MAX) add(`key는 소문자·숫자·하이픈 ${KEY_MAX}자 이내여야 함`);
    else if (keys.has(t.key)) add(`key "${t.key}"가 겹침`);
    else keys.add(t.key);
    if (!isText(t.name) || t.name.length > NAME_MAX) add(`name은 비어 있지 않은 ${NAME_MAX}자 이내 글이어야 함`);
    if (!isText(t.description) || t.description.length > DESCRIPTION_MAX) add(`description은 비어 있지 않은 ${DESCRIPTION_MAX}자 이내 글이어야 함`);
    if (!Array.isArray(t.cards) || !t.cards.length) return add('cards는 카드 이름 배열이고 비어 있지 않아야 함');
    const seen = new Map();
    t.cards.forEach((name, pos) => {
      if (!byName.has(name)) return add(`카드 "${name}"인 시드 카드가 없음 (카드 name을 그대로 쓴다)`);
      if (seen.has(name)) return add(`카드 "${name}"가 두 번 들어감`);
      seen.set(name, pos);
    });
    // 선수 카드가 같은 트랙에 있으면 먼저 읽게 한다
    for (const [name, pos] of seen) {
      for (const prereq of parsePrereqNames(byName.get(name).front.prereq)) {
        if (seen.has(prereq) && seen.get(prereq) > pos) add(`"${name}"의 선수 카드 "${prereq}"가 더 뒤에 있음`);
      }
    }
  });
  return out;
}

const HEADER = `-- 생성 파일, 직접 고치지 말 것.
-- 원본은 data/seed/tracks.json(트랙 이름·설명·카드 이름 순서)이고 \`node scripts/seed-build.mjs\`로 다시 만든다 (UX-7 AC74).
-- CI가 \`seed-build.mjs --check\`로 원본과 같은지 확인한다.
-- 이름순으로 R__seed_concepts.sql 뒤에 실행된다 (카드가 먼저 있어야 이름으로 연결한다).
-- 트랙 카드는 모두 지운 뒤 다시 넣고, 트랙은 key 기준 upsert, 파일에 없는 트랙은 지운다.
`;

/** 트랙들로 R__seed_tracks.sql 전체. 같은 입력이면 같은 출력 */
export function buildTracksSql(tracks) {
  const out = [HEADER, 'DELETE FROM concept_track_items;'];
  if (!tracks.length) {
    out.push('DELETE FROM concept_tracks;', '');
    return out.join('\n');
  }
  out.push('', 'INSERT INTO concept_tracks (track_key, name, description, sort_order)', 'VALUES');
  tracks.forEach((t, i) => {
    out.push(`(${sqlString(t.key)}, ${sqlString(t.name)}, ${sqlString(t.description)}, ${i + 1})${i === tracks.length - 1 ? '' : ','}`);
  });
  out.push(
    'AS seed',
    'ON DUPLICATE KEY UPDATE',
    '    name        = seed.name,',
    '    description = seed.description,',
    '    sort_order  = seed.sort_order;',
    '',
    `DELETE FROM concept_tracks WHERE track_key NOT IN (${tracks.map((t) => sqlString(t.key)).join(', ')});`,
    '',
    'INSERT INTO concept_track_items (track_key, position, concept_id)',
    'SELECT l.track_key, l.position, c.id',
    'FROM (',
  );
  let first = true;
  for (const t of tracks) {
    t.cards.forEach((name, i) => {
      out.push(
        first
          ? `    SELECT ${sqlString(t.key)} AS track_key, ${i + 1} AS position, ${sqlString(name)} AS name`
          : `    UNION ALL SELECT ${sqlString(t.key)}, ${i + 1}, ${sqlString(name)}`,
      );
      first = false;
    });
  }
  out.push(') l', "JOIN concepts c ON c.name = l.name AND c.source = 'SEED';", '');
  return out.join('\n');
}
