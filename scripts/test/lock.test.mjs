// verify.mjs의 Gradle 직렬화 잠금
import assert from 'node:assert/strict';
import { existsSync, mkdtempSync, readFileSync, rmSync, utimesSync, writeFileSync } from 'node:fs';
import { hostname, tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { STALE_MS, acquireLock, imageFromTasklist, isStale, lockHost, pidAlive, reapStale } from '../lib/lock.mjs';

test('주인이 죽었거나 오래되었거나 깨진 잠금은 버려진 것이다', () => {
  const now = 1_000_000_000;
  assert.ok(!isStale({ pid: 1, at: now - 1000 }, now, () => true));
  assert.ok(isStale({ pid: 1, at: now - 1000 }, now, () => false));
  assert.ok(isStale({ pid: 1, at: now - STALE_MS - 1 }, now, () => true));
  assert.ok(isStale(null, now, () => true));
  assert.ok(isStale({ pid: 'x', at: now }, now, () => true));
});

test('잠금을 얻고 풀며, 살아 있는 주인이 있으면 기다리다 시간 초과로 false', () => {
  const dir = mkdtempSync(join(tmpdir(), 'lock-'));
  const path = join(dir, 'gradle.lock');
  try {
    const release = acquireLock(path, { label: 'test' });
    assert.equal(typeof release, 'function');
    assert.ok(existsSync(path));
    let waitedOn = null;
    // 같은 프로세스(살아 있음)가 쥐고 있으므로 기다린다
    assert.equal(acquireLock(path, { pollMs: 10, timeoutMs: 50, onWait: (info) => (waitedOn = info) }), false);
    assert.equal(waitedOn.label, 'test');
    release();
    assert.ok(!existsSync(path));
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test('버려진 잠금은 지우고 가져간다', () => {
  const dir = mkdtempSync(join(tmpdir(), 'lock-'));
  const path = join(dir, 'gradle.lock');
  try {
    writeFileSync(path, JSON.stringify({ pid: process.pid, at: Date.now() - STALE_MS - 1 }));
    const release = acquireLock(path, { pollMs: 10, timeoutMs: 50 });
    assert.equal(typeof release, 'function');
    release();
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test('버려진 잠금을 늦게 지우러 온 프로세스는 그사이 다른 프로세스가 새로 만든 잠금을 지우지 않는다 (#131)', () => {
  const dir = mkdtempSync(join(tmpdir(), 'lock-'));
  const path = join(dir, 'gradle.lock');
  try {
    writeFileSync(path, JSON.stringify({ pid: process.pid, at: Date.now() - STALE_MS - 1 }));
    // A와 B가 같은 버려진 내용을 읽었다. A가 먼저 지우고 새 잠금을 만든다
    assert.equal(reapStale(path), true);
    assert.ok(!existsSync(path));
    const release = acquireLock(path, { label: 'A' });
    // B는 예전에 읽은 내용을 믿고 지우러 오지만, 지우기 전에 다시 읽어 살아 있는 A의 잠금은 그대로 둔다
    assert.equal(reapStale(path), false);
    assert.equal(JSON.parse(readFileSync(path, 'utf8')).label, 'A');
    release();
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test('다른 프로세스가 지우는 중이면 기다리고, 지우다 죽어 남은 보조 잠금은 치운다 (#131)', () => {
  const dir = mkdtempSync(join(tmpdir(), 'lock-'));
  const path = join(dir, 'gradle.lock');
  try {
    writeFileSync(path, JSON.stringify({ pid: process.pid, at: Date.now() - STALE_MS - 1 }));
    writeFileSync(`${path}.reap`, '');
    assert.equal(reapStale(path), false, '다른 프로세스가 지우는 중');
    assert.ok(existsSync(path));
    const old = new Date(Date.now() - 60_000);
    utimesSync(`${path}.reap`, old, old);
    reapStale(path); // 버려진 보조 잠금을 치운다
    assert.equal(reapStale(path), true);
    assert.ok(!existsSync(path));
    assert.ok(!existsSync(`${path}.reap`));
    // 보조 잠금이 남아 있어도 acquireLock은 시간 초과로 끝난다 (무한 대기 없음)
    writeFileSync(path, JSON.stringify({ pid: process.pid, at: Date.now() - STALE_MS - 1 }));
    writeFileSync(`${path}.reap`, '');
    assert.equal(acquireLock(path, { pollMs: 10, timeoutMs: 50 }), false);
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test('잠금에 PC 이름과 실행 파일을 남기고, 다른 PC의 잠금은 버려진 것으로 본다 (#131)', () => {
  const dir = mkdtempSync(join(tmpdir(), 'lock-'));
  const path = join(dir, 'gradle.lock');
  try {
    const release = acquireLock(path, { label: 't' });
    const info = JSON.parse(readFileSync(path, 'utf8'));
    assert.equal(info.host, lockHost());
    assert.ok(lockHost(), 'PC id나 hostname');
    assert.match(info.exe, /node/i);
    release();
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
  const now = 1_000_000_000;
  const seen = [];
  const alive = (pid, exe) => (seen.push([pid, exe]), true);
  assert.ok(isStale({ pid: 1, at: now, host: 'other-pc', exe: 'node.exe' }, now, alive, 'this-pc'));
  assert.ok(!isStale({ pid: 1, at: now, host: 'this-pc', exe: 'node.exe' }, now, alive, 'this-pc'));
  assert.deepEqual(seen.at(-1), [1, 'node.exe'], '살아 있는지 볼 때 주인 실행 파일을 넘긴다');
  // host가 없는 예전 잠금은 PID로만 본다
  assert.ok(!isStale({ pid: 1, at: now }, now, () => true, 'this-pc'));
});

test('Windows PID 재사용: tasklist 출력에서 그 PID의 실행 파일 이름을 읽는다 (#131)', () => {
  assert.equal(imageFromTasklist('"node.exe","12345","Console","1","81,234 K"\r\n'), 'node.exe');
  assert.equal(imageFromTasklist('"svchost.exe","12345","Services","0","9,000 K"'), 'svchost.exe');
  assert.equal(imageFromTasklist('정보: 지정된 조건에 일치하는 작업이 실행되고 있지 않습니다.'), null);
  assert.equal(imageFromTasklist(''), null);
});

test('잠금 주인 판정: PID가 없으면 죽음, Windows에서 실행 파일이 다르면 재사용된 PID, 확인 못 하면 살아 있다고 본다 (#131 reviewer)', () => {
  const alive = () => {};
  const dead = () => {
    throw Object.assign(new Error('x'), { code: 'ESRCH' });
  };
  const otherUser = () => {
    throw Object.assign(new Error('x'), { code: 'EPERM' });
  };
  const win = (image) => ({ kill: alive, image: () => image, platform: 'win32' });
  assert.equal(pidAlive(1, 'node.exe', { kill: dead, image: () => 'node.exe', platform: 'win32' }), false);
  assert.equal(pidAlive(1, 'node.exe', win('node.exe')), true);
  assert.equal(pidAlive(1, 'node.exe', win('NODE.EXE')), true, '대소문자 무시');
  assert.equal(pidAlive(1, 'node.exe', win('svchost.exe')), false, '다른 실행 파일에 재사용된 PID');
  assert.equal(pidAlive(1, 'node.exe', win(null)), false, 'tasklist에 그 PID가 없음');
  assert.equal(pidAlive(1, 'node.exe', win(undefined)), true, 'tasklist 실패·시간 초과는 살아 있다고 본다');
  assert.equal(pidAlive(1, 'node.exe', { kill: otherUser, image: () => 'node.exe', platform: 'win32' }), true);
  // 실행 파일을 모르는 예전 잠금과 Windows 밖은 PID만 본다
  assert.equal(pidAlive(1, undefined, win('svchost.exe')), true);
  assert.equal(pidAlive(1, 'node', { kill: alive, image: () => 'bash', platform: 'darwin' }), true);
});
