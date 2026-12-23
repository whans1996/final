// 시드 카드 검사 보고서·종료 코드 (K-3a AC10). --be 없이 돈다
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { ROOT } from '../lib/common.mjs';
import { buildSql, parseCard, readCards, renderCard } from '../lib/seed/card.mjs';
import { collectUnchecked } from '../lib/seed/examples.mjs';
import { cardHash, cardKey } from '../lib/seed/source.mjs';

// K-3c AC8부터 수준별 절 6칸이 없으면 ① 경고다. 기존 합계(K-3a·K-3b)가 바뀌지 않게 기본 픽스처는 6칸을 채운다
const LEVELS = {
  summary_beginner: '예외는 일이 틀어졌을 때 울리는 알림이다.',
  summary_junior: 'throw로 던지고 try-catch로 받는다.',
  summary_senior: '검사 예외와 비검사 예외의 경계를 설계한다.',
  body_beginner: '- 예외는 경보기처럼 문제를 알린다.',
  body_junior: '- throw new IllegalStateException()으로 던진다.',
  body_senior: '- 검사 예외는 호출자에게 처리를 강제한다.',
};

const row = (over = {}) => ({
  name: '예외 처리',
  category: 'java',
  difficulty: 'BEGINNER',
  summary: '예외는 정상 흐름을 벗어난 상황을 호출한 쪽에 알리는 방법이다. 커스텀 예외로 원인을 드러낸다.',
  body: '## 핵심\n' + '본문 문장이다. '.repeat(20),
  reference_url: 'https://docs.oracle.com/javase/tutorial/essential/exceptions/',
  ...LEVELS,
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
  promptVersion: 'seed-source-v3',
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
    // K-3c AC3에서 문장 판정 분포(verdicts)가 더해졌다. 여기서는 카드 집계만 본다
    const { verdicts, ...cardTotals } = json.source.totals;
    assert.deepEqual(cardTotals, { judged: 2, flagged: 2, stale: 1, missing: 1, saved: 0 });
    assert.deepEqual(verdicts, { SUPPORTED: 2, CONTRADICTED: 2, NOT_FOUND: 0, ADVICE: 0 });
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
    const cache = (pageHash, promptVersion = 'seed-source-v3', hash = cardHash(flaggedCard), reference = flaggedCard.front.reference) =>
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
    cache('aaaaaaaaaaaaaaaa', 'seed-source-v3', '0000000000000000');
    assert.doesNotMatch(f.runSource().md(), /Only public methods/);
    cache('aaaaaaaaaaaaaaaa', 'seed-source-v3', undefined, 'https://docs.oracle.com/other/');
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

// ── K-3c 판정 보완 (AC3·AC4)·수준별 절 경고 (AC8)·dockerfile (AC9)·이해도 표본 (AC12) ──

/** 카드 하나와 그 판정 결과로 seed-check를 돌린다 */
function oneCard(over, entryOver, blocks) {
  const f = fixture([['java/one.md', row({ name: '한 장', ...over }), blocks]]);
  const card = readCards(join(f.dir, 'concepts'), ROOT)[0];
  const storeFile = join(f.dir, 'source-check.json');
  if (entryOver !== undefined) writeFileSync(storeFile, JSON.stringify({ version: 1, cards: { 'java/one': sourceEntry(card, entryOver) } }));
  const r = f.run('--source-check', storeFile);
  const third = r.json().issues.filter((i) => i.stage === '③').map((i) => i.message);
  return { f, r, third };
}

test('K3c_AC3_v1_결과는_판정_낡음으로_경고한다', () => {
  const { f, r, third } = oneCard({}, { promptVersion: 'seed-source-v1' });
  try {
    assert.equal(r.status, 0, r.stdout + r.stderr);
    assert.deepEqual(third, [`③ 판정 낡음 (판정 방식이 바뀜: seed-source-v1 → seed-source-v3) → LLM_PROVIDER=gms ./gradlew seedSource (backend, 사람 요청 시만)`]);
    assert.equal(r.json().source.totals.stale, 1);
    assert.equal(r.json().source.totals.flagged, 0);
  } finally {
    f.cleanup();
  }
});

test('K3c_AC3_판정_방식_버전이_BE_SourceJudge와_같다', async () => {
  const { PROMPT_VERSION } = await import('../lib/seed/source.mjs');
  const java = readFileSync(join(ROOT, 'backend/src/test/java/com/vibenote/seedsource/SourceJudge.java'), 'utf8');
  assert.equal(PROMPT_VERSION, /PROMPT_VERSION = "([^"]+)"/.exec(java)[1]);
  assert.equal(PROMPT_VERSION, 'seed-source-v3');
});

test('K3c_AC3_문장_판정_분포에_ADVICE_칸이_있고_ADVICE_문장은_플래그_표에_넣지_않는다', () => {
  const sentences = [
    { section: 'summary', no: 1, text: '근거 있는 문장이다.', verdict: 'SUPPORTED', passages: [1], reason: 'r' },
    { section: 'body', no: 2, text: '조언 문장이다.', verdict: 'ADVICE', passages: [], reason: '학습 조언' },
    { section: 'body', no: 3, text: '조언 문장 둘이다.', verdict: 'ADVICE', passages: [], reason: '권장' },
    { section: 'body', no: 4, text: '틀린 문장이다.', verdict: 'CONTRADICTED', passages: [1], reason: '반대' },
  ];
  const { f, r } = oneCard({}, { sentences, flagReasons: ['어긋남 1'] });
  try {
    const json = r.json();
    assert.deepEqual(json.source.totals.verdicts, { SUPPORTED: 1, CONTRADICTED: 1, NOT_FOUND: 0, ADVICE: 2 });
    assert.match(r.stdout, /문장: 근거 있음 1 · 어긋남 1 · 근거 없음 0 · 조언\(ADVICE\) 2/);
    const md = r.md();
    assert.match(md, /문장: 근거 있음 1 · 어긋남 1 · 근거 없음 0 · 조언\(ADVICE\) 2/);
    const section = md.slice(md.indexOf('## ③ 플래그 목록'), md.indexOf('## ③ ADVICE 50% 이상'));
    assert.match(section, /틀린 문장이다/);
    assert.doesNotMatch(section, /조언 문장/);
    // 위험 ② ADVICE 남용: 조언 비율 50% 이상 카드는 따로 보인다 (2/4)
    assert.match(md, /## ③ ADVICE 50% 이상[\s\S]*\| java\/one \| 2\/4 \|/);
  } finally {
    f.cleanup();
  }
});

test('K3c_AC4_본문이_3000자_미만이면_경고하고_3000자_이상이거나_chars가_없으면_경고하지_않는다', () => {
  const open = (chars) => ({ open: { ok: true, status: 200, note: null, ...(chars === undefined ? {} : { chars }) }, flag: false, flagReasons: [] });
  for (const [chars, expected] of [
    [2999, ['③ 본문 짧음 (2999자, 개요 페이지일 수 있음)']],
    [3000, []],
    [undefined, []],
  ]) {
    const { f, r, third } = oneCard({}, open(chars));
    try {
      assert.equal(r.status, 0, r.stdout + r.stderr);
      assert.deepEqual(third, expected, `chars=${chars}`);
    } finally {
      f.cleanup();
    }
  }
});

test('K3c_AC4_열림만_확인한_결과나_reference가_바뀐_결과도_마지막으로_받은_본문이_짧으면_알린다', () => {
  // -Pjudge=none으로 reference를 바꾼 뒤 받은 본문 길이를 보는 것이 AC5 확인 방법이다
  for (const entry of [
    { cardHash: null, sentences: [], flag: false, flagReasons: [], open: { ok: true, status: 200, note: null, chars: 1200 } },
    { reference: 'https://docs.oracle.com/javase/tutorial/old/', flag: false, flagReasons: [], open: { ok: true, status: 200, note: null, chars: 1200 } },
  ]) {
    const { f, third } = oneCard({}, entry);
    try {
      assert.ok(third.includes('③ 본문 짧음 (1200자, 개요 페이지일 수 있음)'), third.join(' | '));
    } finally {
      f.cleanup();
    }
  }
});

test('K3c_AC8_수준별_절이_빠지면_①_경고로_알린다', () => {
  const f = fixture([
    ['java/full.md', row({ name: '다 쓴 카드' })],
    ['java/part.md', row({ name: '덜 쓴 카드', body_senior: null, summary_beginner: null })],
  ]);
  try {
    const r = f.run();
    assert.equal(r.status, 0, r.stdout + r.stderr);
    const level = r.json().issues.filter((i) => i.item === 'level');
    assert.equal(level.length, 1);
    assert.match(level[0].file, /java\/part\.md$/);
    assert.equal(level[0].stage, '①');
    assert.equal(level[0].severity, 'warn');
    assert.equal(level[0].message, '① 수준별 절 없음: summary-beginner, body-senior');
  } finally {
    f.cleanup();
  }
});

test('WP7_AC37_html·css_예제는_오류가_아니라_검사_안_함으로_보고한다', () => {
  const f = fixture([['html/landmark.md', row({ name: 'HTML 카드', category: 'html' }), [
    { lang: 'html', code: '<main><h1>왜이코드</h1></main>' },
    { lang: 'css', code: 'main { display: grid; }' },
  ]]]);
  try {
    const r = f.run();
    assert.equal(r.status, 0, r.stdout + r.stderr);
    assert.equal(r.json().totals.errors, 0, r.stdout);
    assert.deepEqual(r.json().unchecked.map((u) => u.lang).sort(), ['css', 'html']);
  } finally {
    f.cleanup();
  }
});

test('K3c_AC9_dockerfile_예제는_오류가_아니라_검사_안_함으로_보고한다', () => {
  const f = fixture([['java/docker.md', row({ name: '도커 카드' }), [{ lang: 'dockerfile', code: 'FROM eclipse-temurin:21-jre\nCOPY app.jar /app.jar' }]]]);
  try {
    const r = f.run();
    assert.equal(r.status, 0, r.stdout + r.stderr);
    assert.equal(r.json().totals.errors, 0);
    assert.ok(r.json().unchecked.some((u) => u.lang === 'dockerfile'));
  } finally {
    f.cleanup();
  }
});

test('K3c_AC9_검사_안_함_블록은_FE_도구가_없어도_모은다_(하네스_잡은_frontend_의존성이_없다)', () => {
  const blocks = [
    { lang: 'dockerfile', code: 'FROM eclipse-temurin:21-jre' },
    { lang: 'java', code: 'int a = 1;' },
    { lang: 'bash', code: 'docker build .' },
  ];
  const card = parseCard(renderCard(row({ name: '도커 카드' }), blocks), 'data/seed/concepts/java/docker.md');
  assert.deepEqual(collectUnchecked([card]).map((u) => u.lang), ['dockerfile', 'bash']);
  assert.ok(collectUnchecked([card]).every((u) => u.file === card.file && Number.isInteger(u.line)));
});

test('K3c_AC12_이해도_표본은_카테고리마다_max(3,ceil(20%))장이고_장수를_넘지_않으며_경로_해시순이다', async () => {
  const { pickSample } = await import('../lib/seed/sample.mjs');
  const make = (category, n) =>
    Array.from({ length: n }, (_, i) => ({ file: `data/seed/concepts/${category}/c${i}.md`, front: { name: `${category} ${i}`, category, difficulty: 'JUNIOR' } }));
  const cards = [...make('java', 16), ...make('spring', 22), ...make('vue', 15), ...make('cs', 2)];
  const sample = pickSample(cards, new Set(['spring/c3']));
  const count = (c) => sample.filter((s) => s.category === c).length;
  assert.deepEqual([count('java'), count('spring'), count('vue'), count('cs')], [4, 5, 3, 2]);
  // 경로의 SHA-256 오름차순 앞 n장 (두 PC에서 같은 목록)
  const sha = (k) => createHash('sha256').update(k, 'utf8').digest('hex');
  const expected = cards
    .filter((c) => c.front.category === 'java')
    .map((c) => cardKey(c.file))
    .sort((a, b) => (sha(a) < sha(b) ? -1 : 1))
    .slice(0, 4);
  assert.deepEqual(sample.filter((s) => s.category === 'java').map((s) => s.key), expected);
  // 카테고리 순서는 CATEGORY_ORDER (java → spring → vue → cs)
  assert.deepEqual([...new Set(sample.map((s) => s.category))], ['java', 'spring', 'vue', 'cs']);
  assert.deepEqual(pickSample([...cards].reverse(), new Set(['spring/c3'])), sample);
  // 표본에 실제로 들어가는 카드를 플래그로 주면 flagged가 true로 전파된다
  const inSample = sample.find((s) => s.category === 'spring').key;
  const withFlag = pickSample(cards, new Set([inSample]));
  assert.equal(withFlag.find((s) => s.key === inSample).flagged, true);
  assert.ok(withFlag.filter((s) => s.key !== inSample).every((s) => s.flagged === false));
  assert.ok(sample.every((s) => s.name && s.difficulty === 'JUNIOR' && typeof s.flagged === 'boolean'));
});

test('K3c_AC12_보고서에_이해도_표본_절과_report.json_sample이_있다', () => {
  const f = sourceFixture();
  try {
    const r = f.runSource();
    const json = r.json();
    // java 5장 → max(3, ceil(1)) = 3장
    assert.equal(json.sample.length, 3);
    assert.ok(json.sample.every((s) => /^java\//.test(s.key) && s.name && s.difficulty));
    const md = r.md();
    const section = md.slice(md.indexOf('## 이해도 표본'));
    assert.match(section, /\| 카드 \| 이름 \| 난이도 \| 플래그 \|/);
    for (const s of json.sample) assert.ok(section.includes(`| ${s.key} | ${s.name} | ${s.difficulty} | ${s.flagged ? '🚩' : ''} |`), s.key);
    const flaggedKeys = json.source.flags.map((x) => x.key);
    for (const s of json.sample) assert.equal(s.flagged, flaggedKeys.includes(s.key));
  } finally {
    f.cleanup();
  }
});

test('K3d_AC3_AI를_주어로_한_빈도_주장은_절마다_①_경고이고_일반_빈도_표현은_잡지_않는다', () => {
  const f = fixture([
    ['java/claim.md', row({
      name: '빈도 주장 카드',
      body: '## 핵심\n' + '본문 문장이다. '.repeat(20) + '\n- 매퍼만 보려고 앱 전체를 띄우는 AI 코드가 흔하다.\n- AI 코드에서 자주 빠진다.',
      body_junior: '- AI가 쓴 매퍼 XML에서 이 태그들을 자주 보게 될 거예요.',
    })],
    ['java/plain.md', row({
      name: '일반 카드',
      body: '## 핵심\n' + '본문 문장이다. '.repeat(20) + '\n- 긴 SQL 문자열에 텍스트 블록이 자주 쓰인다.\n- "인코딩했으니 안전하다"는 오해가 흔하다.',
    })],
  ]);
  try {
    const r = f.run();
    assert.equal(r.status, 0, r.stdout + r.stderr);
    const freq = r.json().issues.filter((i) => i.item === 'frequency');
    assert.deepEqual(
      freq.map((i) => [i.file.replace(/.*concepts\//, ''), i.stage, i.severity, i.message]),
      [
        ['java/claim.md', '①', 'warn', '① 빈도 주장: body'],
        ['java/claim.md', '①', 'warn', '① 빈도 주장: body-junior'],
      ],
    );
  } finally {
    f.cleanup();
  }
});

test('issue333_빈도_주장은_같은_문장_120자까지_보고_코드_안_마침표와_영어_단어_속_AI는_경계로_보지_않는다', () => {
  const f = fixture([
    ['java/code-dot.md', row({
      name: '코드 마침표 카드',
      body_beginner: '- AI가 만든 저장소·서비스 코드에서 `findById(...)` 같은 조회 뒤에 `.orElseThrow()`를 붙인 모습을 자주 봐요.',
    })],
    ['java/long.md', row({
      name: '긴 문장 카드',
      body_beginner: '- AI가 만든 코드에서 가입일·작성일 같은 날짜 필드가 시간대 정보 없이 `LocalDateTime`으로 선언된 모습을 자주 봐요.',
    })],
    ['java/boundary.md', row({
      name: '문장 경계 카드',
      body_beginner: '- AI 도구로 만든 코드를 예로 든다. 이 메서드는 자주 쓰인다.\n- UNIQUE CONSTRAINT 이름은 팀마다 정하는 습관이 있다.\n- EMAIL 칸은 자주 비어 있다.',
    })],
  ]);
  try {
    const r = f.run();
    assert.equal(r.status, 0, r.stdout + r.stderr);
    const freq = r.json().issues.filter((i) => i.item === 'frequency');
    assert.deepEqual(
      freq.map((i) => [i.file.replace(/.*concepts\//, ''), i.message]).sort(),
      [
        ['java/code-dot.md', '① 빈도 주장: body-beginner'],
        ['java/long.md', '① 빈도 주장: body-beginner'],
      ],
    );
  } finally {
    f.cleanup();
  }
});

test('issue333_AI가_든_소제목_아래_빈도_주장도_잡고_AI_뒤_120자를_넘으면_잡지_않는다', () => {
  // 120자 상한: AI와 빈도 낱말 사이 글자 수가 120이면 경고, 121이면 경고 없음.
  // 조언형 "습관"("AI가 만든 코드는 … 확인하는 습관부터")도 같은 문장이면 경고한다 (경고일 뿐이라 문장을 바꾸거나 그대로 둔다. tooling/package-json은 바꿈)
  const gap = (n) => '가'.repeat(n);
  const f = fixture([
    ['java/heading.md', row({
      name: '소제목 카드',
      body: '## 핵심\n' + '본문 문장이다. '.repeat(20) + '\n\n## AI 코드에서 보이는 모습\nLombok `@RequiredArgsConstructor`와 `private final` 필드 조합이 자주 보인다.\n\n## 주의\n- 이 설정은 자주 바뀐다.',
    })],
    ['java/heading-plain.md', row({
      name: '소제목 밖 카드',
      body: '## 핵심\n' + '본문 문장이다. '.repeat(20) + '\n\n## AI 코드에서 보이는 모습\n생성자 주입으로 쓴다.\n\n## 주의\n- 이 설정은 자주 바뀐다.',
    })],
    ['java/gap120.md', row({ name: '120자 카드', body_beginner: `- AI${gap(120)}자주 봐요.` })],
    ['java/gap121.md', row({ name: '121자 카드', body_beginner: `- AI${gap(121)}자주 봐요.` })],
  ]);
  try {
    const r = f.run();
    assert.equal(r.status, 0, r.stdout + r.stderr);
    const freq = r.json().issues.filter((i) => i.item === 'frequency');
    assert.deepEqual(
      freq.map((i) => [i.file.replace(/.*concepts\//, ''), i.message]).sort(),
      [
        ['java/gap120.md', '① 빈도 주장: body-beginner'],
        ['java/heading.md', '① 빈도 주장: body'],
      ],
    );
  } finally {
    f.cleanup();
  }
});

test('K3d_AC5_저장본으로_연_카드는_요약에_수를_보이고_플래그_목록에_저장본을_표시한다', () => {
  const f = fixture([
    ['java/saved.md', row({ name: '저장본 카드' })],
    ['java/direct.md', row({ name: '직접 받은 카드' })],
  ]);
  try {
    const cards = readCards(join(f.dir, 'concepts'), ROOT);
    const store = { version: 1, cards: {} };
    for (const c of cards) {
      const key = cardKey(c.file);
      store.cards[key] = sourceEntry(c, key === 'java/saved' ? { open: { ok: true, status: 403, note: null, chars: 5000, via: 'saved' } } : {});
    }
    const storeFile = join(f.dir, 'source-check.json');
    writeFileSync(storeFile, JSON.stringify(store));
    const r = f.run('--source-check', storeFile);
    assert.equal(r.status, 0, r.stdout + r.stderr);
    assert.equal(r.json().source.totals.saved, 1);
    assert.match(r.md(), /③ 출처 대조: 판정 2 · 플래그 2 · 낡음 0 · 판정 없음 0 · 저장본 1/);
    assert.match(r.md(), /### java\/saved \(저장본\)/);
    assert.match(r.md(), /### java\/direct\n/);
  } finally {
    f.cleanup();
  }
});
