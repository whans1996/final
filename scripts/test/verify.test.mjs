// verify.mjs 인자 해석과 검증 기록 판정 (HP-4)
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { test } from 'node:test';
import { parseVerifyArgs, shouldRecord } from '../lib/verify.mjs';

test('HP-4 AC1: be --tests는 여러 개를 받고, 부분 실행이라 검증 기록을 남기지 않는다', () => {
  const p = parseVerifyArgs(['be', '--tests', 'ConceptExtractorTest', '--tests', 'Eval*']);
  assert.equal(p.error, null);
  assert.deepEqual(p.targets, ['be']);
  assert.deepEqual(p.tests, ['ConceptExtractorTest', 'Eval*']);
  assert.equal(p.record, false);
  // --tests=패턴 형식도, 영역을 생략하면 be로
  assert.deepEqual(parseVerifyArgs(['--tests=AuthServiceTest']), { targets: ['be'], tests: ['AuthServiceTest'], fix: false, staged: false, record: false, error: null });
});

test('HP-4 AC1: be 외 영역·--staged·패턴 없는 --tests는 사용법 오류', () => {
  for (const args of [['fe', '--tests', 'X'], ['all', '--tests', 'X'], ['be', 'harness', '--tests', 'X'], ['be', '--staged', '--tests', 'X'], ['be', '--tests'], ['be', '--tests', '--fix']]) {
    assert.match(parseVerifyArgs(args).error || '', /--tests/, args.join(' '));
  }
});

test('#302: harness --tests는 그 테스트 파일만 돌고 검증 기록을 남기지 않는다 (pre-push 하네스 데이터 push)', () => {
  const p = parseVerifyArgs(['harness', '--tests', 'scripts/test/roadmap.test.mjs', '--tests', 'scripts/test/common.test.mjs']);
  assert.equal(p.error, null);
  assert.deepEqual(p.targets, ['harness']);
  assert.deepEqual(p.tests, ['scripts/test/roadmap.test.mjs', 'scripts/test/common.test.mjs']);
  assert.equal(p.record, false);
  // be와 harness를 섞거나 하네스 테스트 파일이 아닌 것은 사용법 오류
  assert.match(parseVerifyArgs(['harness', '--tests', 'RoadmapTest']).error || '', /--tests/);
  assert.match(parseVerifyArgs(['be', '--tests', 'scripts/test/roadmap.test.mjs']).error || '', /--tests/);
});

test('HP-4 AC1: --tests 없는 기존 사용법은 그대로 (기본 be·fe·seed, 전체 검증만 기록)', () => {
  assert.deepEqual(parseVerifyArgs([]), { targets: ['be', 'fe', 'seed'], tests: [], fix: false, staged: false, record: true, error: null });
  assert.deepEqual(parseVerifyArgs(['all', 'harness']).targets, ['harness', 'be', 'fe', 'seed']);
  assert.deepEqual(parseVerifyArgs(['be', 'seed']).targets, ['be', 'seed']);
  assert.deepEqual(parseVerifyArgs(['fe', '--fix']), { targets: ['fe'], tests: [], fix: true, staged: false, record: false, error: null });
  assert.equal(parseVerifyArgs(['harness', '--staged']).record, false);
  assert.equal(parseVerifyArgs(['harness', '--staged']).staged, true);
});

test('HP-4 AC1: verifier 에이전트는 gradlew --tests를 직접 부르지 않고 verify.mjs be --tests를 쓴다', () => {
  const src = readFileSync(new URL('../../.claude/agents/verifier.md', import.meta.url), 'utf8');
  assert.match(src, /node scripts\/verify\.mjs be --tests/);
  assert.doesNotMatch(src, /gradlew(\.bat)? test[^\n]*--tests/);
});

test('HP-4 AC2: 검증 중 HEAD가 바뀌었으면 기록하지 않는다 (#133)', () => {
  assert.deepEqual(shouldRecord({ startHead: 'a1', endHead: 'a1', dirty: false }), { record: true, reason: null });
  assert.deepEqual(shouldRecord({ startHead: 'a1', endHead: 'b2', dirty: false }), { record: false, reason: 'head-changed' });
  assert.deepEqual(shouldRecord({ startHead: 'a1', endHead: 'a1', dirty: true }), { record: false, reason: 'dirty' });
  assert.deepEqual(shouldRecord({ startHead: '', endHead: '', dirty: false }), { record: false, reason: 'no-head' });
});

test('#319: 검증 단계에는 hook이 넘긴 GIT_* 환경변수를 물려주지 않는다', () => {
  // verify.mjs는 불러오면 바로 실행되므로 소스로 확인한다. GIT_로 시작하는 변수를 모두 거르고, process.env를 그대로 펼치지 않는다
  const src = readFileSync(new URL('../verify.mjs', import.meta.url), 'utf8');
  assert.ok(src.includes("filter(([k]) => !k.startsWith('GIT_'))"), 'withoutGitHookEnv가 GIT_로 시작하는 변수를 모두 걸러야 한다');
  assert.ok(src.includes('...withoutGitHookEnv(process.env),'), '검증 단계 env는 withoutGitHookEnv로 만든다');
  assert.ok(!src.includes('...process.env,'), 'process.env를 그대로 펼치면 hook의 GIT_DIR이 테스트로 넘어간다');
});

test('#319: 임시 git 저장소를 만드는 하네스 테스트는 시작 때 GIT_* 환경변수를 지운다 (verify를 거치지 않고 hook 안에서 돌 때 대비)', () => {
  const dir = new URL('./', import.meta.url);
  const createsRepo = /\[\s*['"]init['"]|['"]init['"]\s*,\s*['"]-q/;
  const clearsGitEnv = /startsWith\(['"]GIT_['"]\)\)\s*delete process\.env\[/;
  const files = readdirSync(dir).filter((f) => f.endsWith('.test.mjs'));
  const repoTests = files.filter((f) => createsRepo.test(readFileSync(new URL(f, dir), 'utf8')));
  assert.ok(repoTests.length >= 3, `임시 저장소 테스트를 찾지 못함: ${repoTests}`); // sync·peer·records
  const missing = repoTests.filter((f) => !clearsGitEnv.test(readFileSync(new URL(f, dir), 'utf8')));
  assert.deepEqual(missing, [], `GIT_* 정리 줄이 없는 테스트: ${missing.join(', ')} (sync.test.mjs 상단 참고)`);
});
