// 환경 점검의 외부 명령 실행 (세션 시작 3초 제한)
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { feDepsRow, gitBareRow, gitUserRow, run } from '../lib/env-check.mjs';

const node = (code) => `"${process.execPath}" -e "${code}"`;

test('외부 명령이 제한 시간을 넘으면 실패와 시간 초과를 함께 알린다 (#67)', async () => {
  const r = await run(node('setTimeout(()=>{},3000)'), 300);
  assert.equal(r.ok, false);
  assert.equal(r.timedOut, true);
});

test('이벤트 루프가 막힌 사이 제한 시간이 지나 출력이 버려지면 성공이 아니라 시간 초과다 (#67 reviewer)', async () => {
  // 타이머가 먼저 터지면 exec는 출력 스트림을 버리고, 이미 코드 0으로 끝난 자식이면 err 없이 빈 출력으로 콜백한다 (거짓 ✅)
  const p = run(node("process.stdout.write('hello')"), 500);
  const t = Date.now();
  while (Date.now() - t < 2500) {
    // 동기 git처럼 이벤트 루프를 막는다
  }
  const r = await p;
  assert.equal(r.ok, false);
  assert.equal(r.timedOut, true);
});

test('제한 시간 안에 끝나면 출력과 성공을 돌려준다', async () => {
  const r = await run(node("console.log('hi')"), 5000);
  assert.deepEqual(r, { ok: true, out: 'hi', timedOut: false });
  const bad = await run(node('process.exit(3)'), 5000);
  assert.equal(bad.ok, false);
  assert.equal(bad.timedOut, false);
});

test('git 이름이 이 PC의 GitHub 계정과 다르면 맞추라고 알린다 (H-7)', () => {
  const diff = gitUserRow({ name: 'someone@example.com', email: 'someone@example.com', github: 'whans1996' });
  assert.equal(diff.status, 'warn');
  assert.match(diff.detail, /git config user\.name whans1996/);
  assert.equal(gitUserRow({ name: 'whans1996', email: 'a@b', github: 'whans1996' }).status, 'ok');
  // 계정을 모르는 PC(github null)는 이름만 있으면 된다
  assert.equal(gitUserRow({ name: 'x', email: 'a@b', github: null }).status, 'ok');
  assert.equal(gitUserRow({ name: '', email: 'a@b', github: 'whans1996' }).status, 'warn');
});

test('공용 저장소가 core.bare=true로 바뀌었으면 실패로 알리고 되돌리는 명령을 준다 (#319)', () => {
  const bad = gitBareRow('true\n');
  assert.equal(bad.status, 'fail');
  assert.match(bad.detail, /git config core\.bare false/);
  // 설정 없음(빈 출력)·false는 정상
  assert.equal(gitBareRow(''), null);
  assert.equal(gitBareRow('false'), null);
});

test('FE 의존성은 node_modules 폴더만이 아니라 설치 기록과 vite 실행 파일까지 있어야 ✅다 (#241)', () => {
  const fe = mkdtempSync(join(tmpdir(), 'vn-fe-'));
  try {
    const nm = join(fe, 'node_modules');
    assert.equal(feDepsRow(fe).status, 'warn');
    assert.match(feDepsRow(fe).detail, /없음 → cd frontend && npm ci/);
    // js-ssafy 사례: 폴더는 있는데 패키지 몇 개만 있고 .bin·vite가 없다 (설치가 중간에 끊김)
    mkdirSync(join(nm, 'vue'), { recursive: true });
    let row = feDepsRow(fe);
    assert.equal(row.status, 'warn');
    assert.match(row.detail, /설치 불완전/);
    assert.match(row.detail, /npm ci/);
    writeFileSync(join(nm, '.package-lock.json'), '{}');
    mkdirSync(join(nm, 'vite'), { recursive: true });
    writeFileSync(join(nm, 'vite', 'package.json'), '{}');
    assert.equal(feDepsRow(fe).status, 'warn', '.bin/vite가 없으면 build가 실패한다');
    mkdirSync(join(nm, '.bin'), { recursive: true });
    writeFileSync(join(nm, '.bin', process.platform === 'win32' ? 'vite.cmd' : 'vite'), '');
    row = feDepsRow(fe);
    assert.equal(row.status, 'ok');
    assert.equal(row.item, 'FE 의존성');
  } finally {
    rmSync(fe, { recursive: true, force: true });
  }
});
