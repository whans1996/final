// 커밋 hook·pre-push의 검증 대상 선택 (H-1)
import assert from 'node:assert/strict';
import { existsSync, readFileSync } from 'node:fs';
import { test } from 'node:test';
import { HARNESS_DATA_FILES, SEED_EXAMPLE_PATHS, areasOf, fitsCommandLine, frontendCodeFiles, prePushPlan, protectedPushes, relatedBackendTests, workTreeMismatch, relatedHarnessTests } from '../lib/related.mjs';

const T = 'backend/src/test/java/com/vibenote/';
const M = 'backend/src/main/java/com/vibenote/';
const TESTS = [
  `${T}analysis/ConceptExtractorTest.java`,
  `${T}analysis/ConceptLinkServiceTest.java`,
  `${T}analysis/AnalysisControllerTest.java`,
  `${T}analysis/FakeLlmClient.java`,
  `${T}analysis/RepositoryArchiveFetcherLiveTest.java`,
  `${T}analysis/RepositoryArchiveFetcherTest.java`,
  `${T}auth/AuthServiceTest.java`,
  `${T}auth/LoginApiTest.java`,
  `${T}common/FlywayMigrationTest.java`,
  `${T}concept/ConceptListApiTest.java`,
];

test('영역: md만 바뀐 곳은 빼고 하네스 스크립트를 따로 본다', () => {
  assert.deepEqual(areasOf(['backend/CLAUDE.md', 'docs/a.md']), []);
  // build.gradle은 seedExampleTest 태스크 설정이라 seed 영역도 (F-26b)
  assert.deepEqual(areasOf(['backend/build.gradle', 'frontend/src/App.vue', 'scripts/lib/common.mjs']), ['be', 'fe', 'harness', 'seed']);
  assert.deepEqual(areasOf(['.claude/hooks/guard-bash.mjs', '.githooks/pre-push']), ['harness']);
  // frontend/scripts의 래퍼는 fe 영역이다
  assert.deepEqual(areasOf(['frontend/scripts/run-oxlint.mjs']), ['fe']);
  // 시드 카드 원본·출처 목록은 BE(SeedConceptsTest)·FE(seed-check)·seed(예제 검사) 모두 (K-3a AC11, F-26b)
  assert.deepEqual(areasOf(['data/seed/concepts/java/record.md']), ['be', 'fe', 'seed']);
  assert.deepEqual(areasOf(['data/datasets.json']), ['be', 'fe', 'seed']);
  assert.deepEqual(areasOf(['data/README.md']), []);
  // 카드 형식 검사의 카테고리 목록 → fe 카드 검사도 (CI fe 필터와 같다)
  assert.deepEqual(areasOf(['backend/src/main/java/com/vibenote/analysis/concept/ConceptCategories.java']), ['be', 'fe']);
});

test('seed 검증 기록 경로는 git pathspec으로 실제 파일·폴더를 가리킨다 (Codex P2, PR #301)', () => {
  // git status -- <경로>는 접두어가 아니라 폴더·파일 단위로 맞추므로 SeedExample 같은 접두어는 검사기 변경을 못 본다
  for (const p of SEED_EXAMPLE_PATHS) assert.ok(existsSync(p), `없는 경로: ${p}`);
  assert.ok(SEED_EXAMPLE_PATHS.includes(`${T}common/SeedExampleChecker.java`));
  assert.ok(SEED_EXAMPLE_PATHS.includes(`${T}common/SeedExampleTest.java`));
});

test('seed 영역: 커밋 hook 빠른 검사에서는 build.gradle만으로 seed를 돌리지 않는다 (F-26b 리뷰)', () => {
  assert.deepEqual(areasOf(['backend/build.gradle'], { staged: true }), ['be']);
  assert.deepEqual(areasOf(['backend/build.gradle']), ['be', 'seed']);
  assert.deepEqual(areasOf(['data/seed/concepts/java/record.md'], { staged: true }), ['be', 'fe', 'seed']);
  assert.deepEqual(areasOf([`${T}common/SeedExampleChecker.java`], { staged: true }), ['be', 'seed']);
});

test('seed 영역: 카드·예제 검사기·build.gradle이 바뀌었을 때만 (F-26b, pre-push 단축)', () => {
  assert.deepEqual(areasOf([`${T}common/SeedExampleChecker.java`]), ['be', 'seed']);
  assert.deepEqual(areasOf(['backend/src/main/java/com/vibenote/analysis/structure/js/JsTokenizer.java']), ['be']);
  assert.deepEqual(areasOf([`${T}common/SeedConceptsTest.java`]), ['be']);
});

test('BE: 시드 카드는 SeedConceptsTest(예제 검사는 seed 영역), 생성본 R__seed_concepts.sql은 Flyway·SeedConceptsTest', () => {
  const tests = [
    `${T}common/SeedExampleTest.java`,
    `${T}common/SeedExampleCheckerTest.java`,
    `${T}common/SeedConceptsTest.java`,
    `${T}common/FlywayMigrationTest.java`,
    `${T}common/SecurityConfigTest.java`,
  ];
  assert.deepEqual(relatedBackendTests(['data/seed/concepts/vue/slots.md'], tests), ['SeedConceptsTest']);
  // seed-example 태그 테스트는 test 태스크에서 빠지므로 고르지 않는다 (No tests found 방지). 검사기를 고쳐도 같은 패키지 테스트를 돌지 않는다
  assert.deepEqual(relatedBackendTests([`${T}common/SeedExampleChecker.java`, `${T}common/SeedExampleTest.java`], tests), []);
  assert.deepEqual(relatedBackendTests([`${T}common/SecurityConfigTest.java`], tests), ['SecurityConfigTest']);
  assert.deepEqual(relatedBackendTests(['backend/src/main/resources/db/migration/R__seed_concepts.sql'], tests), ['FlywayMigrationTest', 'SeedConceptsTest']);
  assert.deepEqual(relatedBackendTests(['backend/src/main/resources/db/migration/V15__x.sql'], tests), ['FlywayMigrationTest']);
});

test('BE: 메인 클래스는 이름이 같은 접두어인 테스트를 고른다', () => {
  assert.deepEqual(relatedBackendTests([`${M}analysis/ConceptExtractor.java`], TESTS), ['ConceptExtractorTest']);
  // Impl 접미사는 떼고 찾는다
  assert.deepEqual(relatedBackendTests([`${M}auth/AuthServiceImpl.java`], TESTS), ['AuthServiceTest']);
  // 접두어 테스트가 없으면 같은 패키지의 테스트
  assert.deepEqual(relatedBackendTests([`${M}auth/JwtFilter.java`], TESTS), ['AuthServiceTest', 'LoginApiTest']);
});

test('BE: 테스트 지원 파일은 같은 패키지, 실제 LLM을 부르는 LiveTest는 고르지 않는다', () => {
  assert.deepEqual(relatedBackendTests([`${T}analysis/FakeLlmClient.java`], TESTS), [
    'AnalysisControllerTest',
    'ConceptExtractorTest',
    'ConceptLinkServiceTest',
    'RepositoryArchiveFetcherTest',
  ]);
  assert.deepEqual(relatedBackendTests([`${M}analysis/RepositoryArchiveFetcher.java`], TESTS), ['RepositoryArchiveFetcherTest']);
  assert.deepEqual(relatedBackendTests([`${T}analysis/RepositoryArchiveFetcherLiveTest.java`], TESTS), []);
});

test('BE: 마이그레이션·Mapper XML·설정 파일', () => {
  assert.deepEqual(relatedBackendTests(['backend/src/main/resources/db/migration/V30__x.sql'], TESTS), ['FlywayMigrationTest']);
  assert.deepEqual(relatedBackendTests(['backend/src/main/resources/mapper/ConceptMapper.xml'], TESTS), [
    'ConceptExtractorTest',
    'ConceptLinkServiceTest',
    'ConceptListApiTest',
  ]);
  // 빌드·설정 변경은 관련 테스트를 정하지 않는다 (컴파일만, 전체는 pre-push)
  assert.deepEqual(relatedBackendTests(['backend/build.gradle', 'backend/src/main/resources/application.yml'], TESTS), []);
});

test('FE: 코드 파일만 frontend/ 기준 경로로', () => {
  assert.deepEqual(
    frontendCodeFiles(['frontend/src/views/A.vue', 'frontend/src/api/x.js', 'frontend/README.md', 'frontend/public/logo.png', 'frontend/vite.config.js']),
    ['src/views/A.vue', 'src/api/x.js', 'vite.config.js'],
  );
});

test('하네스: 테스트 자신과, 바뀐 모듈을 import하는 테스트', () => {
  const files = { 'scripts/test/a.test.mjs': "import { x } from '../lib/common.mjs';", 'scripts/test/b.test.mjs': "import { y } from '../lib/sync.mjs';" };
  const testFiles = Object.keys(files);
  const read = (p) => files[p];
  assert.deepEqual(relatedHarnessTests(['scripts/lib/common.mjs'], testFiles, read), ['scripts/test/a.test.mjs']);
  assert.deepEqual(relatedHarnessTests(['scripts/test/b.test.mjs'], testFiles, read), ['scripts/test/b.test.mjs']);
  // 이름이 겹치는 다른 파일(lib/common.mjs ↔ x-common.mjs)은 고르지 않는다
  assert.deepEqual(relatedHarnessTests(['scripts/lib/x-common.mjs'], testFiles, read), []);
  // 테스트가 없는 hook은 고를 것이 없다 (전체는 pre-push)
  assert.deepEqual(relatedHarnessTests(['.claude/hooks/guard-bash.mjs'], testFiles, read), []);
  // 하네스가 읽는 문서(로드맵)는 그 파일을 파싱하는 테스트를 고른다
  assert.deepEqual(relatedHarnessTests(['docs/로드맵.md'], [...testFiles, 'scripts/test/roadmap.test.mjs'], read), ['scripts/test/roadmap.test.mjs']);
  assert.deepEqual(areasOf(['docs/로드맵.md']), ['harness']);
  assert.deepEqual(areasOf(['docs/기획서.md']), []);
  // 검증 캐시(verify.mjs recordVerified)의 미커밋 변경 검사도 같은 문서를 본다 (Codex 리뷰)
  assert.ok(HARNESS_DATA_FILES.includes('docs/로드맵.md'));
  const verifySrc = readFileSync(new URL('../verify.mjs', import.meta.url), 'utf8');
  assert.match(verifySrc, /harness: \[[^\]]*\.\.\.HARNESS_DATA_FILES\]/);
});

test('HP-4 AC3: 하네스가 읽는 설정·NOW 파일은 harness 영역이고 그 파일을 읽는 테스트를 고른다 (#166, H-10)', () => {
  const testFiles = [
    'scripts/test/common.test.mjs',
    'scripts/test/settings.test.mjs',
    'scripts/test/env-check.test.mjs',
    'scripts/test/codeowners.test.mjs',
    'scripts/test/owners.test.mjs',
    'scripts/test/ci-filter.test.mjs',
    'scripts/test/ci-changes.test.mjs',
    'scripts/test/roadmap.test.mjs',
    'scripts/test/verify.test.mjs',
    'scripts/test/landing-sample.test.mjs',
  ];
  const cases = {
    'docs/handoff/NOW-dh.md': ['scripts/test/common.test.mjs'],
    'docs/handoff/NOW-js.md': ['scripts/test/common.test.mjs'],
    '.claude/settings.json': ['scripts/test/settings.test.mjs'],
    'scripts/lib/pcs.json': ['scripts/test/env-check.test.mjs'],
    '.github/CODEOWNERS': ['scripts/test/codeowners.test.mjs', 'scripts/test/owners.test.mjs'],
    // ci.yml은 CI 필터 테스트(AC7), changes job 출력(AC8), PR 제목 정규식을 읽는 로드맵 테스트
    '.github/workflows/ci.yml': ['scripts/test/ci-changes.test.mjs', 'scripts/test/ci-filter.test.mjs', 'scripts/test/roadmap.test.mjs'],
    // roadmap.yml은 넘겨주기 알림(AC13), verifier.md는 verify --tests 사용(AC1)
    '.github/workflows/roadmap.yml': ['scripts/test/roadmap.test.mjs'],
    '.claude/agents/verifier.md': ['scripts/test/verify.test.mjs'],
    // 랜딩 샘플(FE 영역이기도 하다)·NOTICE는 형식 검사 (SD-1)
    'frontend/src/views/landing/sample.json': ['scripts/test/landing-sample.test.mjs'],
    NOTICE: ['scripts/test/landing-sample.test.mjs'],
  };
  for (const [file, tests] of Object.entries(cases)) {
    assert.deepEqual(areasOf([file]), file.startsWith('frontend/') ? ['fe', 'harness'] : ['harness'], file);
    assert.deepEqual(relatedHarnessTests([file], testFiles, () => ''), tests, file);
    // 검증 캐시의 미커밋 변경 검사(AREA_PATHS)에도 든다
    assert.ok(HARNESS_DATA_FILES.some((p) => file === p || file.startsWith(`${p}/`)), file);
  }
  // NOW 파일 밖의 handoff 문서, 다른 워크플로는 영역이 없다
  assert.deepEqual(areasOf(['docs/handoff/README.md', '.github/workflows/codex-status.yml', '.claude/settings.local.json']), []);
});

test('pre-push: wip는 건너뛰고, 같은 커밋을 이미 통과한 영역은 다시 돌리지 않는다', () => {
  const files = ['backend/src/main/java/A.java', 'frontend/src/A.vue'];
  assert.equal(prePushPlan({ tipSubject: 'wip(F-08): 교대', files, sha: 'abc' }).skip, 'wip');
  assert.equal(prePushPlan({ tipSubject: 'docs: 진행현황', files: ['docs/a.md'], sha: 'abc' }).skip, 'none');
  assert.deepEqual(prePushPlan({ tipSubject: 'feat(F-08): x', files, sha: 'abc', verified: { be: 'abc', fe: 'old' } }), {
    skip: null,
    targets: ['fe'],
    cached: ['be'],
    harnessData: [],
  });
});

test('pre-push: 통과 기록 뒤로 어느 영역도 읽지 않는 문서만 바뀌었으면 다시 돌리지 않는다 (#302 A)', () => {
  const files = ['backend/src/main/java/A.java', 'frontend/src/A.vue', 'docs/결정로그.md'];
  // 전체 검증(sha v1) 뒤 결정로그·산출물만 고친 커밋을 push: 같은 내용을 통과했으니 다시 돌지 않는다
  const diffs = { v1: ['docs/결정로그.md', 'docs/산출물/04-WBS.md'], v0: ['frontend/src/A.vue', 'docs/결정로그.md'] };
  const changedSince = (from) => diffs[from] ?? null;
  assert.deepEqual(prePushPlan({ tipSubject: 'docs(F-08): x', files, sha: 'v2', verified: { be: 'v1', fe: 'v0' }, changedSince }), {
    skip: null,
    targets: ['fe'],
    cached: ['be'],
    harnessData: [],
  });
  // 비교할 수 없으면(null: 다른 PC의 커밋 등) 다시 돈다
  assert.deepEqual(prePushPlan({ tipSubject: 'feat(F-08): x', files, sha: 'v2', verified: { be: 'gone', fe: 'gone' }, changedSince }).targets, ['be', 'fe']);
  // 다른 영역의 코드만 바뀌어도 재사용하지 않는다: 영역 규칙(areasOf)보다 테스트가 읽는 파일이 넓다 (reviewer 반드시 1)
  //  하네스 테스트(seed-ncs)는 backend의 category-defaults.json을, BE NcsUnitSeedTest는 data/ncs를 읽는다
  const plan = (changed, area) =>
    prePushPlan({ tipSubject: 'x(y): z', files: ['scripts/lib/seed.mjs', 'backend/src/main/java/A.java'], sha: 'v2', verified: { [area]: 'v1' }, changedSince: () => changed }).cached;
  assert.deepEqual(plan(['backend/src/main/resources/ncs/category-defaults.json'], 'harness'), []);
  assert.deepEqual(plan(['data/ncs/ncs-units.json'], 'be'), []);
  assert.deepEqual(plan(['scripts/test/fixtures/ncs-pages.json'], 'harness'), []);
  assert.deepEqual(plan(['CLAUDE.md'], 'harness'), []);
  assert.deepEqual(plan(['.claude/skills/handoff/SKILL.md'], 'harness'), []);
  // 하네스가 읽는 문서(로드맵·NOW)와 API 명세는 문서여도 재사용하지 않는다
  assert.deepEqual(plan(['docs/로드맵.md'], 'harness'), []);
  assert.deepEqual(plan(['docs/api/openapi.json'], 'be'), []);
  assert.deepEqual(plan(['docs/결정로그.md'], 'harness'), ['harness']);
});

test('pre-push: 하네스 데이터 문서만 바뀐 push는 관련 하네스 테스트만 돈다 (#302 B)', () => {
  const plan = prePushPlan({ tipSubject: 'docs(HP-6a): 로드맵', files: ['docs/로드맵.md', 'docs/handoff/NOW-dh.md', 'docs/a.md'], sha: 'x' });
  assert.deepEqual(plan.targets, ['harness']);
  assert.deepEqual(plan.harnessData, ['docs/로드맵.md', 'docs/handoff/NOW-dh.md']);
  // 하네스 스크립트가 하나라도 바뀌면 전체를 돈다
  assert.deepEqual(prePushPlan({ tipSubject: 'chore(harness): x', files: ['docs/로드맵.md', 'scripts/lib/roadmap.mjs'], sha: 'x' }).harnessData, []);
  // 설정 파일(settings·pcs.json·CI·CODEOWNERS·verifier.md)은 여러 테스트가 실제 내용을 읽으므로 전체를 돈다 (reviewer 권장 2)
  for (const f of ['.claude/settings.json', 'scripts/lib/pcs.json', '.github/workflows/ci.yml', '.github/CODEOWNERS', '.claude/agents/verifier.md']) {
    assert.deepEqual(prePushPlan({ tipSubject: 'chore(harness): x', files: ['docs/로드맵.md', f], sha: 'x' }).harnessData, [], f);
  }
  // 관련 테스트는 커밋 hook과 같은 규칙으로 고른다
  assert.deepEqual(relatedHarnessTests(plan.harnessData, ['scripts/test/roadmap.test.mjs', 'scripts/test/common.test.mjs', 'scripts/test/x.test.mjs'], () => ''), [
    'scripts/test/common.test.mjs',
    'scripts/test/roadmap.test.mjs',
  ]);
});

test('pre-push: main·develop으로 가는 push(삭제 포함)는 사람이든 Claude든 거부한다', () => {
  const Z = '0'.repeat(40);
  const line = (local, remote, sha = 'a'.repeat(40)) => [local, sha, remote, Z];
  assert.deepEqual(protectedPushes([line('refs/heads/feature/x', 'refs/heads/feature/x')]), []);
  assert.deepEqual(protectedPushes([line('HEAD', 'refs/heads/develop'), line('refs/heads/x', 'refs/heads/main')]), ['develop', 'main']);
  assert.deepEqual(protectedPushes([line('(delete)', 'refs/heads/develop', Z)]), ['develop']);
  assert.deepEqual(protectedPushes([line('refs/tags/v1', 'refs/tags/develop')]), []);
});

test('pre-push: 검증할 커밋이 HEAD가 아니거나 그 영역에 커밋 안 된 변경이 있으면 작업 트리로 검증할 수 없다 (Codex P1)', () => {
  const head = 'h'.repeat(40);
  assert.equal(workTreeMismatch({ head, dirtyFiles: [], pushes: [{ sha: head, targets: ['be'] }] }), null);
  assert.match(workTreeMismatch({ head, dirtyFiles: [], pushes: [{ sha: 'o'.repeat(40), targets: ['be'] }] }), /HEAD/);
  assert.match(workTreeMismatch({ head, dirtyFiles: ['backend/src/main/java/A.java'], pushes: [{ sha: head, targets: ['be'] }] }), /backend\/src\/main\/java\/A\.java/);
  // 다른 영역·문서의 미커밋 변경, 검증할 것이 없는 push는 상관없다
  assert.equal(workTreeMismatch({ head, dirtyFiles: ['frontend/src/A.vue', 'docs/handoff/NOW-dh.md'], pushes: [{ sha: head, targets: ['be'] }] }), null);
  assert.equal(workTreeMismatch({ head, dirtyFiles: ['backend/A.java'], pushes: [{ sha: 'o'.repeat(40), targets: [] }] }), null);
});

test('UX-17 파일이 너무 많으면 명령줄에 적지 않는다 (Windows cmd 8,191자)', () => {
  assert.equal(fitsCommandLine(['src/A.vue', 'src/B.vue']), true);
  assert.equal(fitsCommandLine(Array.from({ length: 436 }, (_, i) => `src/components/analysis/File${i}.vue`)), false);
});
