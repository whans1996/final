#!/usr/bin/env node
// DS-09 시연용 소형 팀 저장소 빌더.
//   node data/demo/team-repo/build.mjs --out <빈 폴더> [--with-v2]   v1 커밋(+v2)을 쌓은 git 저장소를 만든다
//   node data/demo/team-repo/build.mjs --patch <파일>                  v1 저장소에 `git am`으로 적용할 v2 패치를 만든다
// steps/의 `NN-*` 폴더가 v1, `v2-*` 폴더가 v2 커밋 하나다. 폴더마다 commit.json(message·author·date·delete)과
// files/(그 커밋에서 새로 쓰거나 바꾼 파일, 저장소 루트 기준 경로)가 있다.
// 같은 입력이면 어느 PC에서 몇 번을 빌드해도 커밋 SHA가 같다 (시각·작성자 고정, 줄바꿈 LF, 사용자 git 설정 무시).
// 저장소는 출력 폴더 옆 임시 폴더에 다 만든 뒤 옮긴다. 중간에 실패하면 출력 폴더를 남기지 않아 바로 다시 실행할 수 있다.
import { spawnSync } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, renameSync, rmdirSync, rmSync, statSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const HERE = dirname(fileURLToPath(import.meta.url));
const STEPS = join(HERE, 'steps');
const USAGE = 'usage: node build.mjs --out <빈 폴더> [--with-v2] | --patch <파일>';

function parseArgs(argv) {
  const opts = { out: null, withV2: false, patch: null };
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a === '--out') opts.out = argv[++i];
    else if (a === '--patch') opts.patch = argv[++i];
    else if (a === '--with-v2') opts.withV2 = true;
    else throw new Error(`알 수 없는 인자: ${a}`);
  }
  if ((opts.out === null && opts.patch === null) || opts.out === undefined || opts.patch === undefined) {
    throw new Error(USAGE);
  }
  return opts;
}

function listSteps() {
  const dirs = readdirSync(STEPS)
    .filter((n) => statSync(join(STEPS, n)).isDirectory())
    .sort();
  const v1 = dirs.filter((n) => /^\d\d-/.test(n));
  const v2 = dirs.filter((n) => n.startsWith('v2-'));
  if (v1.length === 0 || v2.length !== 1) throw new Error(`steps/ 구성이 이상하다: v1 ${v1.length}개, v2 ${v2.length}개`);
  return { v1, v2: v2[0] };
}

/** "2026-11-03T10:12:00+09:00" → git 내부 형식 "1793668320 +0900" */
function gitDate(iso) {
  const m = /([+-])(\d\d):?(\d\d)$/.exec(iso);
  if (!m) throw new Error(`시각에 시간대가 없다: ${iso}`);
  const epoch = Date.parse(iso);
  if (Number.isNaN(epoch)) throw new Error(`시각 형식 오류: ${iso}`);
  return `${Math.floor(epoch / 1000)} ${m[1]}${m[2]}${m[3]}`;
}

/** 사용자·시스템 git 설정과 hook이 넘긴 GIT_* 변수를 끊은 환경 */
function isolatedEnv(emptyConfig) {
  const env = Object.fromEntries(Object.entries(process.env).filter(([k]) => !k.startsWith('GIT_')));
  return { ...env, GIT_CONFIG_NOSYSTEM: '1', GIT_CONFIG_GLOBAL: emptyConfig, GIT_TERMINAL_PROMPT: '0' };
}

function run(dir, env, args, input) {
  const r = spawnSync('git', ['-C', dir, ...args], { env, input, encoding: 'utf8' });
  if (r.status !== 0) throw new Error(`git ${args.join(' ')} 실패: ${r.stderr || r.error}`);
  return r.stdout;
}

function walk(dir, base = dir) {
  return readdirSync(dir).flatMap((name) => {
    const full = join(dir, name);
    return statSync(full).isDirectory() ? walk(full, base) : [full.slice(base.length + 1).split('\\').join('/')];
  });
}

function applyStep(repo, step) {
  const stepDir = join(STEPS, step);
  const meta = JSON.parse(readFileSync(join(stepDir, 'commit.json'), 'utf8'));
  for (const rel of meta.delete ?? []) rmSync(join(repo, rel), { force: true });
  const filesDir = join(stepDir, 'files');
  if (existsSync(filesDir)) {
    for (const rel of walk(filesDir)) {
      const target = join(repo, rel);
      mkdirSync(dirname(target), { recursive: true });
      const text = readFileSync(join(filesDir, rel), 'utf8').replace(/\r\n/g, '\n');
      writeFileSync(target, text, { mode: 0o644 });
    }
  }
  return meta;
}

function commitStep(repo, env, step) {
  const meta = applyStep(repo, step);
  const { name, email } = meta.author;
  const date = gitDate(meta.date);
  const who = {
    GIT_AUTHOR_NAME: name,
    GIT_AUTHOR_EMAIL: email,
    GIT_AUTHOR_DATE: date,
    GIT_COMMITTER_NAME: name,
    GIT_COMMITTER_EMAIL: email,
    GIT_COMMITTER_DATE: date,
  };
  run(repo, env, ['add', '-A']);
  run(repo, { ...env, ...who }, ['commit', '--quiet', '--cleanup=strip', '-F', '-'], `${meta.message.trim()}\n`);
}

function buildRepo(repo, steps, env) {
  mkdirSync(repo, { recursive: true });
  run(repo, env, ['init', '--quiet', '--initial-branch=main']);
  for (const [k, v] of Object.entries({ 'core.autocrlf': 'false', 'core.fileMode': 'true', 'commit.gpgSign': 'false' })) {
    run(repo, env, ['config', k, v]);
  }
  for (const step of steps) commitStep(repo, env, step);
}

function main() {
  let opts;
  try {
    opts = parseArgs(process.argv.slice(2));
  } catch (e) {
    console.error(e.message);
    return 1;
  }
  const out = opts.out && resolve(opts.out);
  if (out && existsSync(out) && readdirSync(out).length > 0) {
    console.error(`출력 폴더가 비어 있지 않다: ${out} (아무것도 바꾸지 않았다)`);
    return 1;
  }
  const work = mkdtempSync(join(tmpdir(), 'ds09-build-'));
  try {
    const emptyConfig = join(work, 'empty.gitconfig');
    writeFileSync(emptyConfig, '');
    const env = isolatedEnv(emptyConfig);
    const { v1, v2 } = listSteps();

    if (out) {
      // 같은 드라이브에서 옮기도록 출력 폴더 옆에 만든다 (tmpdir은 드라이브가 다를 수 있다)
      mkdirSync(dirname(out), { recursive: true });
      const staging = mkdtempSync(join(dirname(out), '.ds09-staging-'));
      try {
        const repo = join(staging, 'repo');
        buildRepo(repo, opts.withV2 ? [...v1, v2] : v1, env);
        if (existsSync(out)) rmdirSync(out); // 위에서 비어 있음을 확인했다
        renameSync(repo, out);
      } finally {
        rmSync(staging, { recursive: true, force: true });
      }
      console.log(`저장소: ${out} (커밋 ${v1.length + (opts.withV2 ? 1 : 0)}개, HEAD ${run(out, env, ['rev-parse', '--short', 'HEAD']).trim()})`);
    }
    if (opts.patch) {
      const tmpRepo = join(work, 'repo');
      buildRepo(tmpRepo, [...v1, v2], env);
      const patch = run(tmpRepo, env, ['format-patch', '-1', '--stdout', '--no-signature', 'HEAD']);
      const target = resolve(opts.patch);
      mkdirSync(dirname(target), { recursive: true });
      writeFileSync(target, patch);
      console.log(`v2 패치: ${target} (적용: git am ${target})`);
    }
    return 0;
  } catch (e) {
    console.error(e.message);
    return 1;
  } finally {
    rmSync(work, { recursive: true, force: true });
  }
}

process.exitCode = main();
