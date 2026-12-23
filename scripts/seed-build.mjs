#!/usr/bin/env node
// 시드 카드 원본(data/seed/concepts/**.md)으로 R__seed_concepts.sql을 만든다 (K-3a AC1·AC3).
// NCS 스냅샷(data/ncs/ncs-units.json)과 카드 frontmatter `ncs:`로 R__seed_ncs_units.sql도 만든다 (K-2a AC1·AC2).
// 카드 frontmatter `prereq:`(선수 개념 카드 이름)로 R__seed_prereqs.sql도 만든다 (WP-7 AC12).
// 트랙 정의(data/seed/tracks.json)로 R__seed_tracks.sql도 만든다 (UX-7 AC74).
//
// 사용법: node scripts/seed-build.mjs [--check] [--src <카드 폴더>] [--out <SQL 파일>] [--ncs-out <SQL 파일>] [--ncs-snapshot <JSON 파일>] [--prereq-out <SQL 파일>] [--tracks <JSON 파일>] [--tracks-out <SQL 파일>]
//   --prereq-out을 빼고 --out만 주면 선수 개념 SQL은 --out 옆(R__seed_prereqs.sql)에 쓴다 (테스트가 진짜 생성본을 덮어쓰지 않게)
//   트랙은 --tracks를 주거나 --src를 바꾸지 않았을 때만 만든다 (다른 카드 폴더로는 트랙 카드 이름이 맞지 않는다).
//   --tracks-out을 빼고 --out만 주면 트랙 SQL은 --out 옆(R__seed_tracks.sql)에 쓴다
//   (기본)   카드 파일을 읽어 SQL을 다시 쓴다
//   --check  쓰지 않고 비교만 한다. 다르면 종료 코드 1 (CI 하네스 잡)
// 형식·예제 검사는 seed-check.mjs가 한다. 여기서는 읽을 수 없는 카드(구조 문제)와 NCS 연결 문제(스냅샷에 없는 코드, 연결 없는 카드)만 막는다.
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join, relative, resolve } from 'node:path';
import { ROOT } from './lib/common.mjs';
import { buildSql, readCards } from './lib/seed/card.mjs';
import { NCS_DEFAULTS, NCS_OUT, NCS_SNAPSHOT, buildNcsSql, ncsProblems } from './lib/seed/ncs.mjs';
import { PREREQ_OUT, buildPrereqSql, prereqProblems } from './lib/seed/prereq.mjs';
import { TRACKS_OUT, TRACKS_SRC, buildTracksSql, trackProblems } from './lib/seed/tracks.mjs';

const DEFAULT_SRC = 'data/seed/concepts';
const DEFAULT_OUT = 'backend/src/main/resources/db/migration/R__seed_concepts.sql';

const args = process.argv.slice(2);
const opt = (name, fallback) => {
  const i = args.indexOf(name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
};
const check = args.includes('--check');
const src = resolve(ROOT, opt('--src', DEFAULT_SRC));
const out = resolve(ROOT, opt('--out', DEFAULT_OUT));
const ncsOut = resolve(ROOT, opt('--ncs-out', NCS_OUT));
const ncsSnapshot = opt('--ncs-snapshot', NCS_SNAPSHOT);
const prereqOut = resolve(
  ROOT,
  opt('--prereq-out', args.includes('--out') ? join(dirname(out), 'R__seed_prereqs.sql') : PREREQ_OUT),
);
const tracksSrc = opt('--tracks', args.includes('--src') ? null : TRACKS_SRC);
const tracksOut = resolve(
  ROOT,
  opt('--tracks-out', args.includes('--out') ? join(dirname(out), 'R__seed_tracks.sql') : TRACKS_OUT),
);
const rel = (p) => relative(ROOT, p).replace(/\\/g, '/') || '.';

const cards = readCards(src, ROOT);
if (!cards.length) {
  console.error(`❌ 카드 파일이 없음: ${rel(src)}`);
  process.exit(1);
}
const broken = cards.filter((c) => c.problems.length);
if (broken.length) {
  for (const c of broken) for (const p of c.problems) console.error(`❌ ${c.file} · ${p.item}: ${p.message}`);
  console.error('카드를 읽을 수 없어 생성하지 않음 (node scripts/seed-check.mjs로 전체 형식 확인)');
  process.exit(1);
}

const readJson = (p) => {
  const abs = resolve(ROOT, p);
  if (!existsSync(abs)) {
    console.error(`❌ 파일이 없음: ${p}`);
    process.exit(1);
  }
  return JSON.parse(readFileSync(abs, 'utf8'));
};
const snapshot = readJson(ncsSnapshot);
const defaults = readJson(NCS_DEFAULTS);
const problems = ncsProblems(cards, snapshot, defaults);
if (problems.length) {
  for (const p of problems) console.error(`❌ ${p.file} · ncs: ${p.message}`);
  console.error('NCS 연결 문제로 생성하지 않음');
  process.exit(1);
}
const prereqs = prereqProblems(cards);
if (prereqs.length) {
  for (const p of prereqs) console.error(`❌ ${p.file} · prereq: ${p.message}`);
  console.error('선수 개념 문제로 생성하지 않음');
  process.exit(1);
}

const tracks = tracksSrc ? readJson(tracksSrc) : null;
if (tracks) {
  const trackIssues = trackProblems(tracks, cards);
  if (trackIssues.length) {
    for (const p of trackIssues) console.error(`❌ ${tracksSrc} · ${p.track}: ${p.message}`);
    console.error('트랙 정의 문제로 생성하지 않음');
    process.exit(1);
  }
}

const outputs = [
  { path: out, sql: buildSql(cards), what: `카드 ${cards.length}장` },
  { path: ncsOut, sql: buildNcsSql(snapshot, cards, defaults), what: `NCS 능력단위 ${snapshot.units.length}건·카드 연결` },
  { path: prereqOut, sql: buildPrereqSql(cards), what: '선수 개념 연결' },
  ...(tracks ? [{ path: tracksOut, sql: buildTracksSql(tracks), what: `트랙 ${tracks.length}개` }] : []),
];
if (check) {
  let ok = true;
  for (const o of outputs) {
    const current = existsSync(o.path) ? readFileSync(o.path, 'utf8').replace(/\r\n/g, '\n') : null;
    if (current !== o.sql) {
      ok = false;
      console.error(`❌ 생성본이 원본과 다름: ${rel(o.path)}`);
      console.error(`   카드 파일(${rel(src)})·${NCS_SNAPSHOT}·${NCS_DEFAULTS}·${TRACKS_SRC}를 고친 뒤 다시 생성하지 않았거나 SQL을 손으로 고쳤습니다. node scripts/seed-build.mjs로 다시 생성하세요`);
    } else console.log(`✅ 생성본이 원본과 같음 (${o.what} → ${rel(o.path)})`);
  }
  if (!ok) process.exit(1);
} else {
  for (const o of outputs) {
    mkdirSync(dirname(o.path), { recursive: true });
    writeFileSync(o.path, o.sql, 'utf8');
    console.log(`✅ ${o.what} → ${rel(o.path)}`);
  }
}
