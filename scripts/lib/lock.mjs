// 프로세스 사이 잠금 파일. 같은 PC에서 Gradle이 동시에 돌면(커밋 hook + pre-push + verify를 부른 에이전트)
// 같은 build 폴더를 두고 다투어 테스트 결과가 섞이거나 "Timeout waiting to lock" 으로 실패한다. verify.mjs가 BE 단계를 이 잠금으로 직렬화한다.
// verify.mjs를 거치지 않는 Gradle 실행(gradlew --tests 직접 호출, bootRun)은 이 잠금 밖이다.
import { execFileSync } from 'node:child_process';
import { closeSync, existsSync, mkdirSync, openSync, readFileSync, rmSync, statSync, writeSync } from 'node:fs';
import { hostname } from 'node:os';
import { basename, dirname } from 'node:path';
import { localPcId } from './common.mjs';

// 살아 있는 주인도 이보다 오래되면 버린다 (PID가 다른 node.exe에 재사용된 경우의 상한). 부하 때 BE 전체 테스트가 22분 걸린 적이 있어(#278) 그 2배
export const STALE_MS = 45 * 60_000;
// 버려진 잠금을 지우는 보조 잠금(<path>.reap)은 몇 ms만 쥔다. 이보다 오래 남았으면 지우다 죽은 것이다
const REAP_STALE_MS = 10_000;

/** `tasklist /FO CSV /NH` 출력에서 실행 파일 이름. 그 PID의 프로세스가 없으면(안내 문구) null */
export function imageFromTasklist(out) {
  return /^"([^"]+)","\d+"/m.exec(out || '')?.[1] ?? null;
}

/** Windows에서 PID의 실행 파일 이름. 없으면 null, 확인하지 못하면 undefined */
function windowsImage(pid) {
  try {
    const out = execFileSync('tasklist', ['/FI', `PID eq ${pid}`, '/FO', 'CSV', '/NH'], { encoding: 'utf8', timeout: 3000, windowsHide: true });
    return imageFromTasklist(out);
  } catch {
    return undefined;
  }
}

/**
 * 잠금 주인이 살아 있는가. Windows는 PID를 빨리 재사용하므로(#131) PID가 살아 있어도 실행 파일이 잠금을 만든
 * 실행 파일(node.exe)과 다르면 죽은 것으로 본다. 확인하지 못하면 살아 있다고 본다(기다리는 쪽이 안전).
 * 한계: 다른 node.exe(Claude Code·vite)에 재사용되면 구분하지 못해 STALE_MS까지 기다린다 (프로세스 시작 시각은 Windows에서 싸게 못 얻는다)
 */
export function pidAlive(pid, exe, { kill = (p) => process.kill(p, 0), image: imageOf = windowsImage, platform = process.platform } = {}) {
  try {
    kill(pid);
  } catch (e) {
    if (e.code !== 'EPERM') return false; // EPERM: 다른 사용자의 살아 있는 프로세스
  }
  if (platform !== 'win32' || !exe) return true;
  const image = imageOf(pid);
  if (image === undefined) return true;
  return image !== null && image.toLowerCase() === exe.toLowerCase();
}

/** 잠금을 만든 PC. 등록된 PC id를 쓴다: macOS hostname은 네트워크에 따라 바뀐다 (HP-6a reviewer). 미등록이면 hostname */
export function lockHost() {
  return localPcId() || hostname();
}

/**
 * 잠금 정보가 버려진 것인가: 주인 프로세스가 죽었거나 STALE_MS를 넘겼거나 내용이 깨졌다.
 * 다른 PC가 남긴 잠금(폴더 동기화 등)은 그 PID를 이 PC에서 확인할 수 없으니 버려진 것으로 본다.
 */
export function isStale(info, now = Date.now(), alive = pidAlive, host = lockHost()) {
  if (!info || !Number.isInteger(info.pid) || !Number.isFinite(info.at)) return true;
  if (now - info.at > STALE_MS) return true;
  if (info.host && info.host !== host) return true;
  return !alive(info.pid, info.exe);
}

function readInfo(path) {
  try {
    return JSON.parse(readFileSync(path, 'utf8'));
  } catch {
    return null;
  }
}

function justCreated(path) {
  try {
    return Date.now() - statSync(path).mtimeMs < 5000;
  } catch {
    return false;
  }
}

const sleep = (ms) => Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, ms);

/**
 * 버려진 잠금을 지운다 (#131). 두 프로세스가 같은 버려진 내용을 읽고 차례로 지우면, 먼저 지우고 새로 만든 잠금을
 * 뒤의 프로세스가 지워 둘 다 잠금을 쥔다. 그래서 지우기는 보조 잠금(<path>.reap) 안에서 하나씩 하고,
 * 그 안에서 다시 읽어 여전히 버려졌을 때만 지운다.
 * 지웠거나 이미 없으면 true(바로 다시 잡아 본다), 다른 프로세스가 지우는 중이거나 살아 있는 잠금이면 false.
 */
export function reapStale(path) {
  const reap = `${path}.reap`;
  try {
    closeSync(openSync(reap, 'wx'));
  } catch (e) {
    // EPERM·EACCES: Windows에서 지워지는 중(delete-pending)인 .reap을 다시 만들거나 OneDrive가 쥐고 있다. 다른 프로세스가 지우는 중으로 본다
    if (!['EEXIST', 'EPERM', 'EACCES'].includes(e.code)) throw e;
    // 한계: 버려진 .reap을 두 프로세스가 함께 보고 차례로 지우면 그사이 셋째가 만든 .reap을 지울 수 있다 (보조 잠금을 쥔 몇 ms 안에 죽어야 해서 둔다)
    try {
      if (Date.now() - statSync(reap).mtimeMs > REAP_STALE_MS) rmSync(reap, { force: true });
    } catch {
      // 그사이 주인이 지웠다
    }
    return false;
  }
  try {
    if (!existsSync(path)) return true;
    const info = readInfo(path);
    // 막 만들어져 아직 내용을 쓰는 중인 잠금은 깨진 것으로 보지 않는다
    if (!isStale(info) || (info === null && justCreated(path))) return false;
    rmSync(path, { force: true });
    return true;
  } finally {
    rmSync(reap, { force: true });
  }
}

/**
 * 잠금을 얻는다. 이미 있으면 풀릴 때까지 pollMs마다 기다리고, 처음 기다릴 때 onWait(주인 정보)를 한 번 부른다.
 * 버려진 잠금은 지우고 가져간다. timeoutMs를 넘기면 false. 얻으면 해제 함수를 돌려준다.
 */
export function acquireLock(path, { label = '', pollMs = 2000, timeoutMs = STALE_MS, onWait = () => {} } = {}) {
  mkdirSync(dirname(path), { recursive: true });
  const started = Date.now();
  let waited = false;
  for (;;) {
    try {
      const fd = openSync(path, 'wx');
      writeSync(fd, JSON.stringify({ pid: process.pid, at: Date.now(), label, host: lockHost(), exe: basename(process.execPath) }));
      closeSync(fd);
      return () => {
        if (readInfo(path)?.pid === process.pid) rmSync(path, { force: true });
      };
    } catch (e) {
      if (e.code !== 'EEXIST') throw e;
    }
    const info = readInfo(path);
    if (isStale(info) && !(info === null && justCreated(path))) {
      if (reapStale(path)) continue;
      // 다른 프로세스가 지우는 중이다. 짧게 쉬고 다시 본다
      if (Date.now() - started > timeoutMs) return false;
      sleep(Math.min(pollMs, 100));
      continue;
    }
    if (!waited) {
      onWait(info);
      waited = true;
    }
    if (Date.now() - started > timeoutMs) return false;
    sleep(pollMs);
  }
}
