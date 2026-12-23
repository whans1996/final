#!/usr/bin/env node
// git pre-push hook (사람과 Claude 모두에게 적용, H-1)
// 커밋 hook은 포맷·린트·관련 테스트만 하므로, push 전에 바뀐 영역의 전체 검증(verify be|fe|harness)을 돌린다.
//  - tip 커밋이 wip면 건너뛴다 (교대 push, handoff.mjs)
//  - develop을 합쳐 들어온 상대 변경은 빼고, 이번 push에서 develop과 달라진 파일만 본다
//  - 깨끗한 작업 트리에서 통과한 커밋(.harness/verified.json, verify.mjs가 남김) 뒤로 어느 영역도 읽지 않는 문서만 바뀌었으면 다시 돌리지 않는다 (#302)
//  - 하네스 영역이 로드맵·NOW만으로 걸렸으면 그 문서를 읽는 하네스 테스트만 돈다 (#302)
//  - 브랜치 삭제 push는 검사하지 않는다
//  - main·develop으로 가는 push(삭제 포함)는 거부한다 (규칙 1. develop에는 PR로만 합친다)
// stdin: <local ref> <local sha> <remote ref> <remote sha> (줄마다)
import { spawnSync } from 'node:child_process';
import { readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { PROTECTED_BRANCHES, ROOT, git } from '../scripts/lib/common.mjs';
import { prePushPlan, protectedPushes, relatedHarnessTests, workTreeMismatch } from '../scripts/lib/related.mjs';

const ZERO = /^0+$/;
const all = readFileSync(0, 'utf8')
  .split('\n')
  .map((l) => l.trim().split(/\s+/))
  .filter((p) => p.length === 4);
const blocked = protectedPushes(all, PROTECTED_BRANCHES);
if (blocked.length) {
  console.error(`\n❌ push가 거부되었습니다: ${blocked.join(', ')}에는 직접 push할 수 없습니다. feature 브랜치를 push하고 PR로 합치세요.\n`);
  process.exit(1);
}
const updates = all.filter((p) => !ZERO.test(p[1]));
if (!updates.length) process.exit(0);

const develop = ['origin/develop', 'develop'].find((b) => git(['rev-parse', '--verify', '-q', b]).ok);
let verified = {};
try {
  verified = JSON.parse(readFileSync(join(ROOT, '.harness', 'verified.json'), 'utf8'));
} catch {
  verified = {};
}

const lines = (args) => git(args).out.split('\n').filter(Boolean);
const targets = new Set();
const notes = [];
const pushes = [];
// 하네스 영역: 스크립트가 바뀐 push가 하나라도 있으면 전체, 데이터 문서만이면 그 문서들의 관련 테스트만
let harnessFull = false;
const harnessData = new Set();
for (const [, sha, , remoteSha] of updates) {
  // 새 브랜치면 develop에서 갈라진 지점부터, 원격 sha가 로컬에 없으면(다른 PC push 등) develop 기준으로 본다
  const known = !ZERO.test(remoteSha) && git(['cat-file', '-e', `${remoteSha}^{commit}`]).ok;
  const base = known ? remoteSha : develop ? git(['merge-base', develop, sha]).out : '';
  // --no-renames: 이름 바꾸기는 원래 경로도 넣는다 (영역을 넘는 이동에서 원래 영역을 놓치지 않게, HP-6a reviewer)
  const pushed = base ? lines(['diff', '--name-only', '--no-renames', base, sha]) : lines(['show', '--name-only', '--no-renames', '--format=', sha]);
  const own = develop ? new Set(lines(['diff', '--name-only', '--no-renames', develop, sha])) : null;
  const files = own ? pushed.filter((f) => own.has(f)) : pushed;
  // 통과 기록 커밋 → 이번 커밋에서 바뀐 파일. 그 커밋이 없으면(다른 PC·지운 커밋) null이라 다시 돈다
  const changedSince = (from) => {
    const d = git(['diff', '--name-only', '--no-renames', from, sha]);
    return d.ok ? d.out.split('\n').filter(Boolean) : null;
  };
  const plan = prePushPlan({ tipSubject: git(['log', '-1', '--format=%s', sha]).out, files, verified, sha, changedSince });
  if (plan.skip === 'wip') notes.push(`⏭  ${sha.slice(0, 7)}: wip 커밋이라 검증을 건너뜁니다 (PR 전에 verify를 돌리세요)`);
  if (plan.cached.length) notes.push(`✅ ${sha.slice(0, 7)}: ${plan.cached.join(' ')}는 통과한 커밋 뒤로 문서만 바뀌어 다시 돌지 않습니다`);
  plan.targets.forEach((t) => targets.add(t));
  if (plan.harnessData.length) plan.harnessData.forEach((f) => harnessData.add(f));
  else if (plan.targets.includes('harness')) harnessFull = true;
  pushes.push({ sha, targets: plan.targets });
}
if (notes.length) console.log(notes.join('\n'));
if (!targets.size) process.exit(0);

// verify는 작업 트리를 검사하므로, 작업 트리가 push하는 커밋과 같을 때만 검증 결과를 믿는다
// (-z: 한글 경로를 따옴표로 감싸지 않게. 이름 바꾸기 항목 뒤의 원래 경로도 그대로 넣는다. git()은 앞 공백을 trim하므로 직접 부른다)
const dirtyFiles = String(spawnSync('git', ['status', '--porcelain', '-z'], { cwd: ROOT, encoding: 'utf8', windowsHide: true }).stdout || '')
  .split('\0')
  .filter(Boolean)
  .map((e) => (e[2] === ' ' ? e.slice(3) : e));
const mismatch = workTreeMismatch({ head: git(['rev-parse', 'HEAD']).out, dirtyFiles, pushes });
if (mismatch) {
  console.error(`\n❌ push가 거부되었습니다: ${mismatch}\n`);
  process.exit(1);
}

const verify = (args) => spawnSync(process.execPath, [join(ROOT, 'scripts', 'verify.mjs'), ...args], { cwd: ROOT, stdio: 'inherit', windowsHide: true }).status === 0;
const full = [...targets].filter((t) => t !== 'harness' || harnessFull);
let ok = true;
if (full.length) {
  console.log(`🧪 pre-push 전체 검증: verify ${full.join(' ')} 실행 중… (wip push는 건너뜀)`);
  ok = verify(full);
}
if (ok && !harnessFull && harnessData.size) {
  const testFiles = readdirSync(join(ROOT, 'scripts', 'test'))
    .filter((f) => f.endsWith('.test.mjs'))
    .map((f) => `scripts/test/${f}`);
  const picked = relatedHarnessTests([...harnessData], testFiles, () => '');
  if (picked.length) {
    console.log(`🧪 pre-push 하네스 데이터(${[...harnessData].join(', ')})만 바뀜: 관련 테스트 ${picked.length}개만 실행 중…`);
    ok = verify(['harness', ...picked.flatMap((t) => ['--tests', t])]);
  }
}
if (!ok) {
  console.error(
    [
      '',
      '❌ push가 거부되었습니다: 전체 검증에 실패했습니다.',
      '   테스트를 고쳐 커밋한 뒤 다시 push하세요. 교대 중이라 지금 올려야 하면 node scripts/handoff.mjs (wip 커밋 후 push).',
      '',
    ].join('\n'),
  );
  process.exit(1);
}
process.exit(0);
