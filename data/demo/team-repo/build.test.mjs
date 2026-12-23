// DS-09 시연용 소형 팀 저장소 빌더 (AC1~AC5, AC14). 실행: node --test "data/demo/team-repo/*.test.mjs"
// CI·hook 대상(scripts/test/)이 아니므로 PR 전에 직접 돌리고 결과를 PR 본문에 적는다.
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { existsSync, mkdtempSync, readdirSync, readFileSync, rmSync, statSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { after, test } from 'node:test';
import { fileURLToPath } from 'node:url';

const HERE = dirname(fileURLToPath(import.meta.url));
const BUILD = join(HERE, 'build.mjs');
const STEPS = join(HERE, 'steps');
const REPO_ROOT = join(HERE, '..', '..', '..');

const temps = [];
after(() => temps.forEach((d) => rmSync(d, { recursive: true, force: true })));

function tempDir() {
  const d = mkdtempSync(join(tmpdir(), 'ds09-'));
  temps.push(d);
  return d;
}

function build(...args) {
  return spawnSync(process.execPath, [BUILD, ...args], { encoding: 'utf8' });
}

function git(dir, ...args) {
  const r = spawnSync('git', ['-C', dir, ...args], { encoding: 'utf8' });
  assert.equal(r.status, 0, `git ${args.join(' ')}: ${r.stderr}`);
  return r.stdout.trim();
}

function stepDirs() {
  return readdirSync(STEPS).filter((n) => statSync(join(STEPS, n)).isDirectory()).sort();
}
const v1Steps = () => stepDirs().filter((n) => /^\d\d-/.test(n));
const v2Steps = () => stepDirs().filter((n) => n.startsWith('v2-'));
const commitJson = (step) => JSON.parse(readFileSync(join(STEPS, step, 'commit.json'), 'utf8'));

function buildOk(...args) {
  const out = join(tempDir(), 'repo');
  const r = build('--out', out, ...args);
  assert.equal(r.status, 0, r.stderr);
  return out;
}

/** 커밋 목록 (오래된 것부터): sha, 작성자·커미터 이름·이메일·시각(초), 메시지 첫 줄 */
function log(dir) {
  const raw = git(dir, 'log', '--reverse', '--format=%H%x1f%an%x1f%ae%x1f%at%x1f%cn%x1f%ce%x1f%ct%x1f%s', 'main');
  return raw.split('\n').map((line) => {
    const [sha, an, ae, at, cn, ce, ct, subject] = line.split('\x1f');
    return { sha, an, ae, at: Number(at), cn, ce, ct: Number(ct), subject };
  });
}

const changedPaths = (dir, sha) => git(dir, 'show', '--format=', '--name-only', sha).split('\n').filter(Boolean);
const trackedFiles = (dir) => git(dir, 'ls-files').split('\n').filter(Boolean);

// AC4 담당 폴더 (README·빌드 파일을 만든 첫 커밋은 예외)
const JAVA = 'backend/src/main/java/com/studymate/';
const OWNED = {
  'minjun@example.com': [`${JAVA}auth/`, `${JAVA}config/`],
  'seoyeon@example.com': [`${JAVA}study/`],
  'jiho@example.com': ['frontend/'],
};

test('AC1 v1 단계가 main에 순서대로 쌓이고 작성자·시각은 commit.json 값이다', () => {
  const steps = v1Steps();
  assert.ok(steps.length >= 6 && steps.length <= 9, `v1 단계 ${steps.length}개`);
  const out = buildOk();
  assert.equal(git(out, 'symbolic-ref', '--short', 'HEAD'), 'main');
  const commits = log(out);
  assert.equal(commits.length, steps.length);
  steps.forEach((step, i) => {
    const c = commitJson(step);
    const at = Math.floor(Date.parse(c.date) / 1000);
    assert.deepEqual(
      [commits[i].an, commits[i].ae, commits[i].at, commits[i].cn, commits[i].ce, commits[i].ct],
      [c.author.name, c.author.email, at, c.author.name, c.author.email, at],
      step,
    );
    assert.equal(commits[i].subject, c.message.split('\n')[0], step);
  });
  assert.equal(git(out, 'status', '--porcelain'), '', '작업 트리가 깨끗해야 한다');
});

test('AC1 같은 입력이면 몇 번을 빌드해도 커밋 SHA가 같다', () => {
  const a = log(buildOk()).map((c) => c.sha);
  const b = log(buildOk()).map((c) => c.sha);
  assert.deepEqual(a, b);
});

test('AC1 출력 폴더가 비어 있지 않으면 아무것도 바꾸지 않고 exit 1', () => {
  const out = tempDir();
  writeFileSync(join(out, 'keep.txt'), 'x');
  const r = build('--out', out);
  assert.equal(r.status, 1);
  assert.deepEqual(readdirSync(out), ['keep.txt']);
  assert.equal(readFileSync(join(out, 'keep.txt'), 'utf8'), 'x');
});

test('AC1 빌드가 중간에 실패하면 출력 폴더를 남기지 않아 다시 실행할 수 있다', () => {
  const out = join(tempDir(), 'repo');
  // git을 찾지 못하게 해 저장소를 만들다 실패시킨다
  const r = spawnSync(process.execPath, [BUILD, '--out', out], { encoding: 'utf8', env: { ...process.env, PATH: '' } });
  assert.equal(r.status, 1);
  assert.equal(existsSync(out), false, '반쯤 만든 출력 폴더가 남았다');
});

test('AC1 --out도 --patch도 없으면 exit 1', () => {
  assert.equal(build().status, 1);
});

test('AC2 --with-v2면 v1 뒤에 v2 커밋이 하나 더 쌓인다', () => {
  assert.equal(v2Steps().length, 1);
  const v1 = log(buildOk());
  const v2 = log(buildOk('--with-v2'));
  assert.equal(v2.length, v1.length + 1);
  assert.deepEqual(v2.slice(0, -1).map((c) => c.sha), v1.map((c) => c.sha), 'v1 부분 SHA는 같다');
  assert.equal(v2.at(-1).subject, commitJson(v2Steps()[0]).message.split('\n')[0]);
});

test('AC2 --patch 파일을 v1 저장소에 git am으로 적용하면 --with-v2와 같은 트리가 된다', () => {
  const patch = join(tempDir(), 'v2.patch');
  const r = build('--patch', patch);
  assert.equal(r.status, 0, r.stderr);
  assert.ok(existsSync(patch));
  // 안내는 README 5절과 같다: 시연 때는 커미터 시각이 push하는 지금이어야 하므로 플래그 없이 적용한다
  assert.match(r.stdout, /git am /);
  assert.doesNotMatch(r.stdout, /--committer-date-is-author-date/);

  const v1 = buildOk();
  const am = spawnSync('git', ['-C', v1, 'am', patch], {
    encoding: 'utf8',
    env: { ...process.env, GIT_COMMITTER_NAME: 'presenter', GIT_COMMITTER_EMAIL: 'presenter@example.com' },
  });
  assert.equal(am.status, 0, am.stderr);

  const withV2 = buildOk('--with-v2');
  assert.equal(git(v1, 'rev-parse', 'HEAD^{tree}'), git(withV2, 'rev-parse', 'HEAD^{tree}'));
  const [applied] = log(v1).slice(-1);
  const [built] = log(withV2).slice(-1);
  assert.deepEqual([applied.an, applied.ae, applied.at, applied.subject], [built.an, built.ae, built.at, built.subject]);
});

test('AC3 v1 트리는 Spring Boot + Vue 3 스터디 모집 앱이고 크기·라이선스·README를 지킨다', () => {
  const out = buildOk();
  const files = trackedFiles(out);
  assert.ok(files.length >= 25 && files.length <= 45, `파일 ${files.length}개`);
  const total = files.reduce((sum, f) => sum + statSync(join(out, f)).size, 0);
  assert.ok(total <= 300 * 1024, `합계 ${total}B`);

  assert.ok(files.some((f) => f.startsWith(JAVA) && f.endsWith('.java')), 'Java 백엔드');
  assert.ok(files.includes('backend/build.gradle'));
  assert.match(readFileSync(join(out, 'backend/build.gradle'), 'utf8'), /org\.springframework\.boot/);
  assert.ok(files.some((f) => f.startsWith('frontend/src/') && f.endsWith('.vue')), 'Vue 프론트엔드');
  assert.match(readFileSync(join(out, 'frontend/package.json'), 'utf8'), /"vue": "\^3/);

  const readme = readFileSync(join(out, 'README.md'), 'utf8');
  assert.match(readme, /스터디/);
  for (const email of Object.keys(OWNED)) assert.ok(readme.includes(email.split('@')[0]) || readme.includes(email), `README 담당자 ${email}`);
  const license = readFileSync(join(out, 'LICENSE'), 'utf8');
  assert.match(license, /^MIT License/);
  assert.match(license, /VibeNote Team/);
});

test('AC3 .env·키 파일·비밀값이 없고 JWT 비밀키는 JWT_SECRET 환경변수로 받는다', () => {
  const out = buildOk('--with-v2');
  const all = git(out, 'log', '--all', '--format=', '--name-only').split('\n').filter(Boolean);
  for (const f of all) {
    const name = f.split('/').at(-1).toLowerCase();
    assert.ok(!(name === '.env' || name.startsWith('.env.')), f);
    assert.ok(!/\.(pem|key|p12|pfx|jks|keystore)$/.test(name), f);
  }
  const secretLike = [/-----BEGIN [A-Z ]*PRIVATE KEY-----/, /AKIA[0-9A-Z]{16}/, /gh[pousr]_[A-Za-z0-9]{20,}/, /secret:\s*[A-Za-z0-9+/=]{16,}/i];
  for (const f of trackedFiles(out)) {
    const text = readFileSync(join(out, f), 'utf8');
    for (const re of secretLike) assert.doesNotMatch(text, re, f);
  }
  assert.match(readFileSync(join(out, 'backend/src/main/resources/application.yml'), 'utf8'), /\$\{JWT_SECRET\}/);
});

test('AC4 작성자 3명이 담당 폴더를 나누고 첫 커밋 말고는 자기 폴더 밖을 바꾸지 않는다', () => {
  const out = buildOk();
  const commits = log(out);
  assert.deepEqual([...new Set(commits.map((c) => c.ae))].sort(), Object.keys(OWNED).sort());
  for (const c of commits.slice(1)) {
    const prefixes = OWNED[c.ae];
    for (const p of changedPaths(out, c.sha)) {
      assert.ok(prefixes.some((pre) => p.startsWith(pre)), `${c.subject}: ${c.ae}가 ${p}를 바꿈`);
    }
  }
  for (const email of Object.keys(OWNED)) assert.match(email, /@example\.com$/);
});

test('AC4 작성자는 데모 회원 SQL(2.2절)에 같은 이메일·닉네임으로 있다', () => {
  const sql = readFileSync(join(REPO_ROOT, 'backend/src/main/resources/db/demo/R__seed_demo_data.sql'), 'utf8');
  const authors = new Map();
  for (const step of readdirSync(STEPS)) {
    const { author } = JSON.parse(readFileSync(join(STEPS, step, 'commit.json'), 'utf8'));
    authors.set(author.email, author.name);
  }
  assert.equal(authors.size, 3);
  for (const [email, name] of authors) {
    assert.match(sql, new RegExp(`\\('${email.replace('.', '\\.')}',\\s*'${name}'`), `${email} ${name}`);
  }
});

test('AC5 v2는 인증 담당이 리프레시 토큰(BE 재발급 + FE 401 재발급)을 넣고 파일 3~8개를 바꾼다', () => {
  const out = buildOk('--with-v2');
  const v2 = log(out).at(-1);
  assert.equal(v2.subject, 'feat: 리프레시 토큰으로 로그인 유지');
  assert.equal(v2.ae, 'minjun@example.com');
  const paths = changedPaths(out, v2.sha);
  assert.ok(paths.length >= 3 && paths.length <= 8, `파일 ${paths.length}개`);
  assert.ok(paths.some((p) => p.startsWith(`${JAVA}auth/`)), 'BE 인증');
  assert.ok(paths.some((p) => p.startsWith('frontend/src/')), 'FE');
  const controller = readFileSync(join(out, `${JAVA}auth/AuthController.java`), 'utf8');
  assert.match(controller, /reissue/);
  const client = readFileSync(join(out, 'frontend/src/api/client.js'), 'utf8');
  assert.match(client, /401/);
  assert.match(client, /reissue/);
});

/** datasets.json의 eval 분할 항목 (DS-02 repos 같은 하위 목록 포함): ID와 저장소 이름(owner/name, name) */
function evalMarkers() {
  const datasets = JSON.parse(readFileSync(join(REPO_ROOT, 'data/datasets.json'), 'utf8'));
  const entries = (datasets.datasets ?? datasets).flatMap((d) => [d, ...(Array.isArray(d.repos) ? d.repos : [])]);
  const evals = entries.filter((d) => d.split === 'eval');
  const markers = new Set();
  for (const d of evals) {
    if (d.id) markers.add(d.id);
    const repo = typeof d.repo === 'string' ? d.repo.split(' ')[0] : '';
    if (repo.includes('/')) {
      markers.add(repo.toLowerCase());
      markers.add(repo.split('/')[1].toLowerCase());
    }
  }
  return { evals, markers: [...markers] };
}

test('AC14 eval 데이터 ID·저장소 이름·경로를 참조하지 않는다', () => {
  const { evals, markers } = evalMarkers();
  assert.ok(evals.some((d) => d.repo), 'DS-02 하위 eval 저장소까지 펼쳐야 한다');
  const out = buildOk('--with-v2');
  for (const f of trackedFiles(out)) {
    const text = readFileSync(join(out, f), 'utf8');
    const lower = text.toLowerCase();
    for (const m of markers) assert.ok(!(m.startsWith('DS-') ? text : lower).includes(m), `${f}에 eval 표식 ${m}`);
    assert.ok(!text.includes('data/raw/eval'), f);
  }
});
