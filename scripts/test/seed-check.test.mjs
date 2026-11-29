// 시드 카드 검사 보고서·종료 코드 (K-3a AC10). --be 없이 돈다
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { ROOT } from '../lib/common.mjs';
import { buildSql, parseCard, readCards, renderCard } from '../lib/seed/card.mjs';
import { cardHash, cardKey } from '../lib/seed/source.mjs';

const row = (over = {}) => ({
  name: '예외 처리',
  category: 'java',
  difficulty: 'BEGINNER',
  summary: '예외는 정상 흐름을 벗어난 상황을 호출한 쪽에 알리는 방법이다. 커스텀 예외로 원인을 드러낸다.',
  body: '## 핵심\n' + '본문 문장이다. '.repeat(20),
  reference_url: 'https://docs.oracle.com/javase/tutorial/essential/exceptions/',
  ...over,
});

function fixture(cards) {
  // CI 체크아웃에는 .harness가 없다 (gitignore)
  mkdirSync(join(ROOT, '.harness'), { recursive: true });
  const dir = mkdtempSync(join(ROOT, '.harness', 'seed-check-test-'));
  const src = join(dir, 'concepts');
  for (const [path, r, blocks] of cards) {
    mkdirSync(join(src, path.split('/')[0]), { recursive: true });
    writeFileSync(join(src, path), renderCard(r, blocks ?? [{ lang: 'java', code: 'int a = 1;' }]));
  }
  const sql = join(dir, 'R__seed.sql');
  writeFileSync(sql, buildSql(readCards(src, ROOT)));
  const run = (...extra) => {
    // ③ 결과 파일 기본값은 이 임시 폴더의 파일이다: 실제 data/seed/source-check.json(K-3b AC12)을 읽으면 픽스처 카드가
    // "판정 없음" 경고로 잡혀 K-3a 합계가 바뀐다. seed-check.mjs는 같은 옵션을 앞에서부터 읽으므로 extra가 이긴다
    const defaults = ['--source-check', join(dir, 'source-check.json'), '--pages', join(dir, 'pages')];
    const r = spawnSync(process.execPath, [join(ROOT, 'scripts/seed-check.mjs'), '--src', src, '--sql', sql, '--report-dir', join(dir, 'report'), ...extra, ...defaults], { encoding: 'utf8' });
    const read = (f) => readFileSync(join(dir, 'report', f), 'utf8');
    return { ...r, json: () => JSON.parse(read('report.json')), md: () => read('report.md') };
  };
  return { dir, sql, run, cleanup: () => rmSync(dir, { recursive: true, force: true }) };
}

test('AC10_오류가_있으면_종료_코드_1이고_보고서에_파일·단계·심각도·메시지와_합계가_남는다', () => {
  const f = fixture([
    ['java/good.md', row()],
    ['java/bad.md', row({ name: '나쁜 카드', difficulty: 'EXPERT', summary: '짧음' })],
  ]);
  try {
    const r = f.run();
    assert.equal(r.status, 1, r.stdout + r.stderr);
    const json = r.json();
    assert.equal(json.totals.cards, 2);
    assert.equal(json.totals.errors, 1);
    assert.equal(json.totals.warnings, 1);
    assert.equal(typeof json.totals.unchecked, 'number');
    const err = json.issues.find((i) => i.severity === 'error');
    assert.match(err.file, /concepts\/java\/bad\.md$/);
    assert.equal(err.stage, '①');
    assert.equal(err.item, 'difficulty');
    assert.ok(err.message);
    const md = r.md();
    assert.match(md, /카드 2장 · 오류 1 · 경고 1 · 검사 안 한 블록 \d+/);
    assert.match(md, /\| \S*bad\.md \| ① \| difficulty \|/);
    assert.match(md, /BE 검사\(java·sql·xml·yaml\): --be로 실행/);
    assert.match(r.stdout, /bad\.md/);
  } finally {
    f.cleanup();
  }
});

test('AC10_경고만_있으면_종료_코드_0', () => {
  const f = fixture([['java/a.md', row({ summary: '짧은 요약' })]]);
  try {
    const r = f.run();
    assert.equal(r.status, 0, r.stdout + r.stderr);
    assert.deepEqual([r.json().totals.errors, r.json().totals.warnings], [0, 1]);
  } finally {
    f.cleanup();
  }
});

test('AC10_생성본이_원본과_다르면_오류, --card는_그_카드만_보고한다', () => {
  const f = fixture([
    ['java/a.md', row()],
    ['java/b.md', row({ name: '두 번째', difficulty: 'EXPERT', summary: '빈은 스프링 컨테이너가 만들고 관리하는 객체다. 생명주기와 스코프를 컨테이너가 정한다.' })],
  ]);
  try {
    let r = f.run('--card', 'a');
    assert.equal(r.status, 0, r.stdout + r.stderr);
    assert.equal(r.json().totals.cards, 1);
    assert.equal(r.json().totals.errors, 0);

    writeFileSync(f.sql, readFileSync(f.sql, 'utf8').replace('두 번째', '손으로 고침'));
    r = f.run();
    assert.equal(r.status, 1);
    assert.ok(r.json().issues.some((i) => i.item === 'generated' && /생성본이 원본과 다름/.test(i.message)));
  } finally {
    f.cleanup();
  }
});

// ── K-3b ③출처 대조 결과 보고 (AC10·AC11). 판정 결과 파일만 읽고 LLM·네트워크는 쓰지 않는다 ──

const sourceEntry = (card, over = {}) => ({
  reference: card.front.reference,
  finalUrl: card.front.reference,
  open: { ok: true, status: 200, note: null },
  cardHash: cardHash(card),
  pageHash: 'aaaaaaaaaaaaaaaa',
  model: 'gpt-4.1-mini',
  respondedModel: 'gpt-4.1-mini-2025-04-14',
  promptVersion: 'seed-source-v1',
  judgedAt: '2026-11-30',
  sentences: [
    { section: 'summary', no: 1, text: '첫 문장이다.', verdict: 'SUPPORTED', passages: [1], reason: '단락 1' },
    { section: 'body', no: 2, text: '틀린 설명 문장이다.', verdict: 'CONTRADICTED', passages: [2], reason: '단락 2와 반대' },
  ],
  flag: true,
  flagReasons: ['어긋남 1'],
  ...over,
});

function sourceFixture() {
  const f = fixture([
    ['java/missing.md', row({ name: '판정 없는 카드' })],
    ['java/stale.md', row({ name: '낡은 카드' })],
    ['java/flagged.md', row({ name: '플래그 카드' })],
    ['java/fine.md', row({ name: '통과 카드' })],
    ['java/closed.md', row({ name: '안 열린 카드' })],
  ]);
  const cards = Object.fromEntries(readCards(join(f.dir, 'concepts'), ROOT).map((c) => [cardKey(c.file), c]));
  const store = {
    version: 1,
    cards: {
      'java/stale': sourceEntry(cards['java/stale'], { cardHash: '0000000000000000', flag: false, flagReasons: [] }),
      'java/flagged': sourceEntry(cards['java/flagged']),
      'java/fine': sourceEntry(cards['java/fine'], { flag: false, flagReasons: [] }),
      'java/closed': sourceEntry(cards['java/closed'], {
        open: { ok: false, status: 404, note: 'HTTP 404' },
        flagReasons: ['열리지 않음: HTTP 404'],
      }),
    },
  };
  const storeFile = join(f.dir, 'source-check.json');
  writeFileSync(storeFile, JSON.stringify(store));
  const pages = join(f.dir, 'pages');
  const runSource = () => f.run('--source-check', storeFile, '--pages', pages);
  return { ...f, pages, runSource };
}

test('K3b_AC10_판정_없음·낡음·플래그는_경고이고_오류가_아니라_종료_코드가_0이다', () => {
  const f = sourceFixture();
  try {
    const r = f.runSource();
    assert.equal(r.status, 0, r.stdout + r.stderr);
    const json = r.json();
    assert.deepEqual(json.source.totals, { judged: 2, flagged: 2, stale: 1, missing: 1 });
    const third = json.issues.filter((i) => i.stage === '③');
    assert.ok(third.every((i) => i.severity === 'warn'));
    const msg = (key) => third.filter((i) => i.file.endsWith(`/${key}.md`)).map((i) => i.message).join(' | ');
    assert.match(msg('missing'), /③ 판정 없음/);
    assert.match(msg('stale'), /③ 판정 낡음/);
    assert.match(msg('flagged'), /③ 플래그: 어긋남 1/);
    assert.match(msg('closed'), /③ 플래그: 열리지 않음: HTTP 404/);
    assert.equal(msg('fine'), '');
    assert.match(r.stdout, /③ 출처 대조: 판정 2 · 플래그 2 · 낡음 1 · 판정 없음 1/);
  } finally {
    f.cleanup();
  }
});

test('K3b_AC10_플래그_목록에_reference·문제_문장·판정·이유·단락이_나오고_캐시가_없으면_받는_방법을_알린다', () => {
  const f = sourceFixture();
  try {
    const md = f.runSource().md();
    const section = md.slice(md.indexOf('## ③ 플래그 목록'), md.indexOf('## 검사 안 한 블록'));
    assert.match(section, /### java\/flagged/);
    assert.match(section, /reference: https:\/\/docs\.oracle\.com/);
    assert.match(section, /\| body \| 틀린 설명 문장이다\. \| 어긋남 \| 단락 2와 반대 \| 2 \|/);
    assert.doesNotMatch(section, /첫 문장이다/); // 근거 있음 문장은 목록에 넣지 않는다
    assert.match(section, /seedSource -Pjudge=none -Pcard=java\/flagged/);
    assert.match(section, /### java\/closed/);
    assert.doesNotMatch(section, /### java\/fine/);
  } finally {
    f.cleanup();
  }
});

test('K3b_AC10_페이지_캐시의_해시가_판정_때와_같을_때만_근거_발췌를_붙인다', () => {
  const f = sourceFixture();
  try {
    mkdirSync(join(f.pages, 'java'), { recursive: true });
    const flaggedCard = readCards(join(f.dir, 'concepts'), ROOT).find((c) => cardKey(c.file) === 'java/flagged');
    const cache = (pageHash, promptVersion = 'seed-source-v1', hash = cardHash(flaggedCard), reference = flaggedCard.front.reference) =>
      writeFileSync(
        join(f.pages, 'java', 'flagged.json'),
        JSON.stringify({ pageHash, promptVersion, cardHash: hash, reference, passages: [{ no: 1, index: 0, text: '첫 단락' }, { no: 2, index: 3, text: 'Only public methods are proxied.' }] }),
      );
    cache('aaaaaaaaaaaaaaaa');
    assert.match(f.runSource().md(), /> \[2\] Only public methods are proxied\./);
    cache('bbbbbbbbbbbbbbbb');
    assert.doesNotMatch(f.runSource().md(), /Only public methods/);
    cache('aaaaaaaaaaaaaaaa', 'seed-source-v0'); // 판정 방식이 다르면 단락 번호가 다른 단락을 가리킬 수 있다
    assert.doesNotMatch(f.runSource().md(), /Only public methods/);
    // judge=none으로 바뀐 카드·reference의 단락을 받았다가 카드를 되돌리면 캐시는 판정 때 입력이 아니다 (Codex 리뷰)
    cache('aaaaaaaaaaaaaaaa', 'seed-source-v1', '0000000000000000');
    assert.doesNotMatch(f.runSource().md(), /Only public methods/);
    cache('aaaaaaaaaaaaaaaa', 'seed-source-v1', undefined, 'https://docs.oracle.com/other/');
    assert.doesNotMatch(f.runSource().md(), /Only public methods/);
  } finally {
    f.cleanup();
  }
});

test('K3b_AC11_카드_해시가_BE_SourceCheckStore와_같다', () => {
  const file = join(ROOT, 'backend/src/test/resources/seedsource/hash-card.md');
  // backend SourceCheckJobTest#AC11과 같은 상수
  assert.equal(cardHash(parseCard(readFileSync(file, 'utf8'), file)), '9866526a3a32bdd9');
});

test('K3b_AC10_결과_파일이_없으면_카드마다_경고하지_않고_건너뜀으로_알린다', () => {
  const f = fixture([['java/a.md', row()]]);
  try {
    const r = f.run('--source-check', join(f.dir, 'none.json'));
    assert.equal(r.status, 0, r.stdout + r.stderr);
    assert.equal(r.json().issues.filter((i) => i.stage === '③').length, 0);
    assert.ok(r.json().skipped.some((s) => /③ 출처 대조: .*none\.json 없음/.test(s)));
  } finally {
    f.cleanup();
  }
});

test('K3b_AC10_결과_파일이_깨져도_종료_코드_0이고_경고로_알린다', () => {
  const f = fixture([['java/a.md', row()]]);
  try {
    const broken = join(f.dir, 'broken.json');
    writeFileSync(broken, '<<<<<<< HEAD\n{"version":1}\n=======\n');
    const r = f.run('--source-check', broken);
    assert.equal(r.status, 0, r.stdout + r.stderr);
    assert.ok(r.json().issues.some((i) => i.stage === '③' && i.severity === 'warn' && /결과 파일을 읽을 수 없음/.test(i.message)));
  } finally {
    f.cleanup();
  }
});

test('K3b_AC10_reference가_바뀌면_옛_열림_실패보다_판정_낡음을_먼저_알린다', () => {
  const f = fixture([['java/moved.md', row({ name: '옮긴 카드', reference_url: 'https://docs.oracle.com/javase/tutorial/new/' })]]);
  try {
    const card = readCards(join(f.dir, 'concepts'), ROOT)[0];
    const storeFile = join(f.dir, 'source-check.json');
    writeFileSync(
      storeFile,
      JSON.stringify({
        version: 1,
        cards: {
          'java/moved': sourceEntry(card, {
            reference: 'https://docs.oracle.com/javase/tutorial/old/',
            open: { ok: false, status: 404, note: 'HTTP 404' },
            flagReasons: ['열리지 않음: HTTP 404'],
          }),
        },
      }),
    );
    const r = f.run('--source-check', storeFile);
    const msgs = r.json().issues.filter((i) => i.stage === '③').map((i) => i.message);
    assert.deepEqual(msgs, [`③ 판정 낡음 (판정 뒤 reference가 바뀜) → LLM_PROVIDER=gms ./gradlew seedSource (backend, 사람 요청 시만)`]);
    assert.equal(r.json().source.totals.stale, 1);
  } finally {
    f.cleanup();
  }
});

test('K3b_AC10_결과_파일의_필드_형식이_틀려도_종료_코드_0이고_경고로_알린다', () => {
  const f = fixture([['java/a.md', row()]]);
  try {
    const card = readCards(join(f.dir, 'concepts'), ROOT)[0];
    const storeFile = join(f.dir, 'bad-fields.json');
    writeFileSync(storeFile, JSON.stringify({ version: 1, cards: { 'java/a': sourceEntry(card, { flagReasons: '어긋남 1' }) } }));
    const r = f.run('--source-check', storeFile);
    assert.equal(r.status, 0, r.stdout + r.stderr);
    assert.ok(r.json().issues.some((i) => i.stage === '③' && i.severity === 'warn' && /결과 파일을 읽을 수 없음/.test(i.message)));
  } finally {
    f.cleanup();
  }
});
