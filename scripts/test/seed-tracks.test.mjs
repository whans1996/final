// 개념 카드 트랙 (UX-7 AC74). data/seed/tracks.json → R__seed_tracks.sql
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { ROOT } from '../lib/common.mjs';
import { parseCard, readCards, renderCard, toRow } from '../lib/seed/card.mjs';
import { TRACKS_OUT, TRACKS_SRC, buildTracksSql, trackProblems } from '../lib/seed/tracks.mjs';

const card = (name, prereq) => {
  const c = parseCard(
    renderCard(
      { name, category: 'java', difficulty: 'BEGINNER', summary: `${name} 요약`, body: '본문', example_code: '', reference_url: 'https://docs.oracle.com/javase/' },
      [{ lang: 'java', code: 'int a = 1;' }],
    ),
    `${name}.md`,
  );
  if (prereq !== undefined) c.front.prereq = prereq;
  return c;
};
const track = (over = {}) => ({ key: 'web-basics', name: '웹 기본', description: '설명', cards: ['A', 'B'], ...over });
const CARDS = [card('A'), card('B', 'A'), card("C's")];

test('UX7_AC74 정상 트랙은 문제가 없다', () => {
  assert.deepEqual(trackProblems([track(), track({ key: 'db-sql', cards: ["C's", 'A'] })], CARDS), []);
});

test('UX7_AC74 없는 카드·겹친 key·중복 카드·빈 값·선수 카드보다 앞선 순서를 문제로 낸다', () => {
  const problems = trackProblems(
    [
      track(),
      track({ name: '같은 key' }),
      track({ key: 'Bad Key', cards: ['A'] }),
      track({ key: 'missing', cards: ['A', '없는 카드'] }),
      track({ key: 'dup', cards: ['A', 'A'] }),
      track({ key: 'empty', name: '', description: ' ', cards: [] }),
      track({ key: 'order', cards: ['B', 'A'] }),
    ],
    CARDS,
  );
  const of = (key) => problems.filter((p) => p.track === key).map((p) => p.message);
  assert.ok(of('web-basics').some((m) => m.includes('겹침')));
  assert.ok(of('Bad Key').some((m) => m.includes('key는')));
  assert.ok(of('missing').some((m) => m.includes('"없는 카드"인 시드 카드가 없음')));
  assert.ok(of('dup').some((m) => m.includes('두 번')));
  assert.equal(of('empty').length, 3, 'name·description·cards');
  assert.deepEqual(of('order'), ['"B"의 선수 카드 "A"가 더 뒤에 있음']);
  assert.deepEqual(trackProblems({}, CARDS), [{ track: '(전체)', message: '트랙 파일은 배열이어야 함' }]);
});

test('UX7_AC74 SQL은 트랙 카드를 지우고 트랙을 upsert한 뒤 파일에 없는 트랙을 지우고 이름으로 카드를 넣는다', () => {
  const sql = buildTracksSql([track({ cards: ['A', "C's"] }), track({ key: 'db-sql', name: "DB 'SQL'", cards: ['B'] })]);
  assert.match(sql, /^-- 생성 파일, 직접 고치지 말 것\./);
  const order = ['DELETE FROM concept_track_items;', 'INSERT INTO concept_tracks', 'ON DUPLICATE KEY UPDATE', 'DELETE FROM concept_tracks WHERE', 'INSERT INTO concept_track_items'];
  const at = order.map((s) => sql.indexOf(s));
  assert.ok(at.every((v, i) => v >= 0 && (i === 0 || v > at[i - 1])), `순서: ${at}`);
  assert.match(sql, /\('web-basics', '웹 기본', '설명', 1\),\n\('db-sql', 'DB ''SQL''', '설명', 2\)\nAS seed/);
  assert.match(sql, /NOT IN \('web-basics', 'db-sql'\);/);
  assert.match(sql, /SELECT 'web-basics' AS track_key, 1 AS position, 'A' AS name\n {4}UNION ALL SELECT 'web-basics', 2, 'C''s'\n {4}UNION ALL SELECT 'db-sql', 1, 'B'\n\) l/);
  assert.match(sql, /JOIN concepts c ON c\.name = l\.name AND c\.source = 'SEED';\n$/);
  assert.equal(buildTracksSql([track()]), buildTracksSql([track()]), '결정적');
});

test('UX7_AC74 트랙이 없으면 모두 지운다', () => {
  const sql = buildTracksSql([]);
  assert.match(sql, /DELETE FROM concept_track_items;\nDELETE FROM concept_tracks;\n$/);
  assert.doesNotMatch(sql, /INSERT/);
});

test('UX7_AC74 저장소 트랙 정의는 문제가 없고 5개 이상, 트랙마다 8~12장이며 생성본과 같다', () => {
  const tracks = JSON.parse(readFileSync(join(ROOT, TRACKS_SRC), 'utf8'));
  const cards = readCards(join(ROOT, 'data/seed/concepts'), ROOT);
  assert.deepEqual(trackProblems(tracks, cards), []);
  assert.ok(tracks.length >= 5, `트랙 ${tracks.length}개`);
  for (const t of tracks) assert.ok(t.cards.length >= 8 && t.cards.length <= 12, `${t.key}: ${t.cards.length}장`);
  assert.ok(cards.some((c) => toRow(c).name === tracks[0].cards[0]));
  assert.equal(readFileSync(join(ROOT, TRACKS_OUT), 'utf8').replace(/\r\n/g, '\n'), buildTracksSql(tracks));
});

function runBuild(args) {
  return spawnSync(process.execPath, [join(ROOT, 'scripts/seed-build.mjs'), ...args], { encoding: 'utf8' });
}

test('UX7_AC74 seed-build는 --tracks가 있으면 트랙 SQL을 --out 옆에 쓰고, 트랙 문제가 있으면 생성하지 않는다', () => {
  const real = readFileSync(join(ROOT, TRACKS_OUT), 'utf8');
  const dir = mkdtempSync(join(tmpdir(), 'seed-tracks-'));
  try {
    const src = join(dir, 'concepts');
    mkdirSync(join(src, 'java'), { recursive: true });
    writeFileSync(join(src, 'java', 'a.md'), renderCard({ ...toRow(card('예외 처리')), example_code: '' }, [{ lang: 'java', code: 'int a = 1;' }]));
    const codes = [...new Set(Object.values(JSON.parse(readFileSync(join(ROOT, 'backend/src/main/resources/ncs/category-defaults.json'), 'utf8'))).flat())];
    const snapshot = join(dir, 'ncs-units.json');
    const units = codes.map((code) => ({ code, name: code, level: 5, definition: '정의', largeClass: '정보통신', middleClass: '정보기술', smallClass: '정보기술개발', subClass: '응용SW엔지니어링', sourceLinkedOn: null }));
    writeFileSync(snapshot, JSON.stringify({ source: { fetchedAt: '2026-12-02T07:30:00.000Z' }, units }));
    const tracksFile = join(dir, 'tracks.json');
    writeFileSync(tracksFile, JSON.stringify([track({ cards: ['예외 처리'] })]));
    const io = ['--src', src, '--out', join(dir, 'R__seed.sql'), '--ncs-out', join(dir, 'ncs.sql'), '--ncs-snapshot', snapshot, '--tracks', tracksFile];

    let r = runBuild(io);
    assert.equal(r.status, 0, r.stderr);
    assert.match(readFileSync(join(dir, 'R__seed_tracks.sql'), 'utf8'), /'web-basics', 1, '예외 처리'|'web-basics' AS track_key, 1 AS position, '예외 처리'/);
    assert.equal(runBuild([...io, '--check']).status, 0);

    writeFileSync(tracksFile, JSON.stringify([track({ cards: ['예외 처리', '없는 카드'] })]));
    r = runBuild([...io, '--check']);
    assert.equal(r.status, 1);
    assert.match(r.stderr, /없는 카드/);

    // --tracks 없이 --src만 바꾸면 트랙은 만들지 않는다 (기존 테스트·픽스처 생성용)
    rmSync(join(dir, 'R__seed_tracks.sql'));
    assert.equal(runBuild(io.slice(0, -2)).status, 0);
    assert.ok(!existsSync(join(dir, 'R__seed_tracks.sql')));
    assert.equal(readFileSync(join(ROOT, TRACKS_OUT), 'utf8'), real);
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});
