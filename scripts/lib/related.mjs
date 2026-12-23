// 바뀐 파일에서 검증 영역과 "관련 테스트"를 고른다 (H-1: 커밋 hook은 빠른 검사만, 전체는 pre-push·CI).
// git·파일 시스템 호출 없이 계산하는 부분이다 (scripts/test/related.test.mjs).
import { posix } from 'node:path';
import { OWNER_KEYS, nowRelPath, parseNowPath } from './common.mjs';

const HARNESS_RE = /^(scripts|\.claude\/hooks|\.githooks)\/.*\.mjs$/;
// 하네스가 읽는 문서·설정: 형식이 깨지면 표시·판정이 틀리므로 하네스 영역으로 보고 그 파일을 읽는 테스트를 고른다
// (로드맵 R-1, HP-4 AC3: NOW 머리말이 깨진 커밋이 커밋 hook·pre-push를 지나 CI에서만 잡혔다 #166, 설정 파일 H-10)
const NOW_FILES = OWNER_KEYS.map((k) => nowRelPath(k));
/** 메인 NOW와 레인 NOW(NOW-<key>.<레인>.md, #372). 레인 NOW도 같은 형식 검사(common.test)를 받는다 */
const isNowFile = (f) => Boolean(parseNowPath(f));
const NOW_TESTS = ['scripts/test/common.test.mjs'];
const HARNESS_DATA = {
  'docs/로드맵.md': ['scripts/test/roadmap.test.mjs'],
  ...Object.fromEntries(NOW_FILES.map((f) => [f, NOW_TESTS])),
  '.claude/settings.json': ['scripts/test/settings.test.mjs'],
  'scripts/lib/pcs.json': ['scripts/test/env-check.test.mjs'],
  '.github/CODEOWNERS': ['scripts/test/codeowners.test.mjs', 'scripts/test/owners.test.mjs'],
  '.github/workflows/ci.yml': ['scripts/test/ci-changes.test.mjs', 'scripts/test/ci-filter.test.mjs', 'scripts/test/roadmap.test.mjs'],
  '.github/workflows/roadmap.yml': ['scripts/test/roadmap.test.mjs'],
  '.claude/agents/verifier.md': ['scripts/test/verify.test.mjs'],
  // 랜딩 샘플 형식·NOTICE 표기 (SD-1 AC7·AC9)
  'frontend/src/views/landing/sample.json': ['scripts/test/landing-sample.test.mjs'],
  NOTICE: ['scripts/test/landing-sample.test.mjs'],
};
/** 하네스 영역에 드는 문서·설정 경로 (verify.mjs가 검증 캐시의 미커밋 변경 검사에 쓴다, Codex 리뷰) */
export const HARNESS_DATA_FILES = Object.keys(HARNESS_DATA);
const isHarness = (f) => HARNESS_RE.test(f) || Object.hasOwn(HARNESS_DATA, f) || isNowFile(f);
// 실제 Gemini·Ollama를 부르는 테스트는 `test` 태스크에서 빠진다 (build.gradle 태그 제외). 필터에 넣으면 "No tests found"로 실패한다
const LIVE_TEST_RE = /LiveTest$/;
const BE_TEST_DIR = 'backend/src/test/java/';
const BE_MAIN_DIR = 'backend/src/main/java/';
const FE_CODE_RE = /^frontend\/(src|scripts)\/.*\.(js|mjs|vue|ts|css)$|^frontend\/[^/]+\.(js|mjs|json)$/;

/** 시드 카드 원본과 출처 목록: BE(SeedConceptsTest + seed 영역의 예제 검사)·FE(seed-check) 모두 검사한다 (K-3a AC11) */
export const SEED_DATA_PATHS = ['data/seed', 'data/datasets.json'];
export const isSeedData = (f) => f.startsWith('data/seed/') || f === 'data/datasets.json';
/** 카드 ①형식 검사가 읽는 카테고리 목록. 이것만 바뀌어도 fe 카드 검사를 돌린다 (CI fe 필터와 같다) */
export const SEED_CATEGORIES = 'backend/src/main/java/com/vibenote/analysis/concept/ConceptCategories.java';
/**
 * 시드 예제 검사(seed 영역, Gradle seedExampleTest)를 다시 돌릴 파일: 카드 원본, 검사기·그 테스트, 태스크 설정 (F-26b, 12-01).
 * 예제 컴파일·MySQL 실행이 BE 전체 테스트의 약 2분 30초라, 이것들이 안 바뀐 push는 건너뛴다. CI는 항상 돈다
 */
const SEED_EXAMPLE_SOURCES = 'backend/src/test/java/com/vibenote/common/SeedExample';
// git status -- <경로>는 폴더·파일 단위로 맞으므로(접두어 아님) 검사기 파일을 하나씩 적는다 (Codex P2, PR #301)
const SEED_EXAMPLE_FILES = ['SeedExampleChecker.java', 'SeedExampleCheckerTest.java', 'SeedExampleTest.java'].map(
  (f) => `backend/src/test/java/com/vibenote/common/${f}`,
);
export const SEED_EXAMPLE_PATHS = [...SEED_DATA_PATHS, ...SEED_EXAMPLE_FILES, 'backend/build.gradle'];
export const isSeedExampleInput = (f) => isSeedData(f) || f.startsWith(SEED_EXAMPLE_SOURCES) || f === 'backend/build.gradle';
// seed-example 태그 테스트는 `test` 태스크에서 빠진다 (build.gradle). 필터에 넣으면 "No tests found"로 실패한다
const SEED_EXAMPLE_TEST_RE = /^SeedExample\w*Test$/;

/**
 * 바뀐 파일이 걸친 검증 영역 (verify.mjs 대상 이름). md만 바뀐 영역은 빼고, frontend/scripts의 하네스 래퍼는 fe로 본다.
 * 시드 카드는 be·fe·seed, 시드 예제 검사기·build.gradle은 seed도.
 * staged(커밋 hook 빠른 검사)면 build.gradle만으로는 seed(약 2분 30초)를 돌리지 않는다. pre-push·CI가 돈다 (F-26b 리뷰)
 */
export function areasOf(files, { staged = false } = {}) {
  const areas = [];
  const seed = files.some(isSeedData);
  if (seed || files.some((f) => f.startsWith('backend/') && !f.endsWith('.md'))) areas.push('be');
  if (seed || files.includes(SEED_CATEGORIES) || files.some((f) => f.startsWith('frontend/') && !f.endsWith('.md'))) areas.push('fe');
  if (files.some(isHarness)) areas.push('harness');
  if (files.some((f) => isSeedExampleInput(f) && !(staged && f === 'backend/build.gradle'))) areas.push('seed');
  return areas;
}

const className = (path) => posix.basename(path).replace(/\.java$/, '');
const dirOf = (path) => posix.dirname(path);

/**
 * 바뀐 BE 파일과 관련된 테스트 클래스 이름 (Gradle `--tests` 필터용, 정렬됨).
 * - 테스트 클래스(*Test.java): 그 자신
 * - 테스트 지원 파일(FakeXxx, XxxTestSupport 등): 같은 패키지의 테스트
 * - 메인 클래스 X: 이름이 X로 시작하는 테스트(X·XImpl → XTest·XApiTest). 없으면 같은 패키지의 테스트
 * - Flyway 마이그레이션: FlywayMigrationTest
 * - MyBatis XML(XxxMapper.xml): Xxx로 시작하는 테스트
 * - 시드 카드 원본(data/seed·datasets.json): SeedConceptsTest. 생성본 R__seed_concepts.sql은 Flyway·SeedConceptsTest
 *   (예제 검사 SeedExample*Test는 `test`에서 빠지므로 여기서 고르지 않고 seed 영역이 돈다)
 * 그 밖의 파일(build.gradle, application.yml, 프롬프트 등)은 관련 테스트를 정하지 않는다. 컴파일만 하고 전체는 pre-push가 돈다.
 */
export function relatedBackendTests(files, testFiles) {
  const tests = testFiles.filter(
    (f) => f.startsWith(BE_TEST_DIR) && /Test\.java$/.test(f) && !LIVE_TEST_RE.test(className(f)) && !SEED_EXAMPLE_TEST_RE.test(className(f)),
  );
  const picked = new Set();
  const addPrefix = (prefix) => {
    let found = false;
    for (const t of tests) {
      if (className(t).startsWith(prefix)) {
        picked.add(className(t));
        found = true;
      }
    }
    return found;
  };
  const addPackage = (testDir) => {
    for (const t of tests) if (dirOf(t) === testDir) picked.add(className(t));
  };
  for (const f of files) {
    if (f.startsWith(SEED_EXAMPLE_SOURCES)) continue; // 시드 예제 검사기는 seed 영역이 돈다
    if (f.startsWith(BE_TEST_DIR) && f.endsWith('.java')) {
      if (LIVE_TEST_RE.test(className(f))) continue; // 컴파일만 한다
      if (tests.includes(f)) picked.add(className(f));
      else addPackage(dirOf(f));
    } else if (f.startsWith(BE_MAIN_DIR) && f.endsWith('.java')) {
      const name = className(f).replace(/Impl$/, '');
      if (!addPrefix(name)) addPackage(BE_TEST_DIR + dirOf(f).slice(BE_MAIN_DIR.length));
    } else if (isSeedData(f)) {
      addPrefix('SeedConceptsTest');
    } else if (/^backend\/src\/main\/resources\/db\/migration\//.test(f)) {
      addPrefix('FlywayMigrationTest');
      if (f.endsWith('/R__seed_concepts.sql')) addPrefix('SeedConceptsTest');
    } else if (/^backend\/src\/main\/resources\/mapper\/.*Mapper\.xml$/.test(f)) {
      addPrefix(posix.basename(f).replace(/Mapper\.xml$/, ''));
    }
  }
  return [...picked].sort();
}

/** 파일 이름을 명령줄에 다 적을 수 있나. Windows cmd는 8,191자까지다 (UX-17: 436개를 바꾼 커밋이 린트 전에 거부됐다) */
export function fitsCommandLine(files, limit = 7000) {
  return files.reduce((n, f) => n + f.length + 1, 0) <= limit;
}

/** 린트·관련 테스트 대상 FE 파일 (frontend/ 기준 상대 경로) */
export function frontendCodeFiles(files) {
  return files.filter((f) => FE_CODE_RE.test(f)).map((f) => f.slice('frontend/'.length));
}

/**
 * 바뀐 하네스 파일과 관련된 단위 테스트 파일 (scripts/test/*.test.mjs, 정렬됨).
 * 테스트 파일 자신과, 바뀐 파일 이름(확장자 제외)을 import 문에 쓰는 테스트를 고른다.
 * readTest(path)는 테스트 파일 내용을 돌려준다.
 */
export function relatedHarnessTests(files, testFiles, readTest) {
  const picked = new Set();
  for (const f of files) for (const t of Object.hasOwn(HARNESS_DATA, f) ? HARNESS_DATA[f] : isNowFile(f) ? NOW_TESTS : []) if (testFiles.includes(t)) picked.add(t);
  const changed = files.filter((f) => HARNESS_RE.test(f));
  for (const f of changed) if (testFiles.includes(f)) picked.add(f);
  const names = changed.filter((f) => !testFiles.includes(f)).map((f) => posix.basename(f));
  if (!names.length) return [...picked].sort();
  for (const t of testFiles) {
    const imports = (readTest(t) || '').match(/from\s+['"][^'"]+['"]/g) || [];
    if (imports.some((line) => names.some((n) => line.includes(`/${n}'`) || line.includes(`/${n}"`)))) picked.add(t);
  }
  return [...picked].sort();
}

/**
 * pre-push에서 돌릴 verify 대상.
 * - tip 커밋이 wip면 건너뛴다 (교대 push, handoff.mjs)
 * - files: 이번 push로 바뀐 파일 중 develop과 내용이 다른 것 (develop을 합쳐 들어온 상대 변경은 상대 PR·CI가 검사했다)
 * - verified[영역]은 그 영역을 깨끗한 작업 트리에서 마지막으로 통과한 커밋이다 (verify.mjs가 남김). 그 커밋이 sha이거나,
 *   그 커밋 뒤로 바뀐 파일(changedSince)이 모두 어느 영역도 읽지 않는 문서(isInertDoc)면 같은 내용을 통과한 것이라 다시 돌리지 않는다 (#302 A).
 *   areasOf로 판정하지 않는다: 테스트가 읽는 파일이 영역 규칙보다 넓다 (하네스 테스트가 backend의 ncs JSON·CLAUDE.md를, BE가 data/ncs를 읽음)
 *   changedSince(from)는 from..sha에서 바뀐 파일(이름 바꾸기는 양쪽 경로), 비교할 수 없으면(커밋이 없음 등) null
 * - harnessData: 하네스 영역이 하네스가 읽는 문서(로드맵·NOW, HARNESS_DOCS)만으로 걸렸으면 그 파일들. pre-push는 관련 테스트만 돈다 (#302 B).
 *   설정 파일(settings·pcs.json·CI·CODEOWNERS·verifier.md)은 여러 테스트가 실제 내용을 읽으므로 전체를 돈다
 */
export function prePushPlan({ tipSubject, files, verified = {}, sha, changedSince = () => null }) {
  if (/^wip\(/.test(tipSubject || '')) return { skip: 'wip', targets: [], cached: [], harnessData: [] };
  const areas = areasOf(files);
  const unchangedSince = (a) => {
    if (!verified[a]) return false;
    if (verified[a] === sha) return true;
    const changed = changedSince(verified[a]);
    return Array.isArray(changed) && changed.every(isInertDoc);
  };
  const cached = sha ? areas.filter(unchangedSince) : [];
  const targets = areas.filter((a) => !cached.includes(a));
  const harnessFiles = files.filter(isHarness);
  const harnessData = targets.includes('harness') && harnessFiles.every((f) => HARNESS_DOCS.includes(f) || isNowFile(f)) ? harnessFiles : [];
  return { skip: areas.length ? null : 'none', targets, cached, harnessData };
}

/** 하네스 영역에 드는 문서 중 그 문서를 읽는 테스트만 돌려도 되는 것: 로드맵·NOW (#302 B) */
const HARNESS_DOCS = ['docs/로드맵.md', ...NOW_FILES];
/** 어느 검증 영역(BE·FE·하네스·seed)의 테스트도 읽지 않는 문서: docs/ 아래 md 중 하네스가 읽는 것(로드맵·NOW) 밖 (#302 A) */
const isInertDoc = (f) => f.startsWith('docs/') && f.endsWith('.md') && !Object.hasOwn(HARNESS_DATA, f) && !isNowFile(f);

/**
 * pre-push stdin 줄([local ref, local sha, remote ref, remote sha]) 중 main·develop으로 가는 것(삭제 포함)의 브랜치 이름.
 * guard-bash는 Claude 명령만 보고 `git push`(HEAD)처럼 지금 브랜치로 가는 push는 모른다. 사람의 push도 여기서 막는다 (규칙 1).
 */
export function protectedPushes(updates, protectedBranches = ['main', 'develop']) {
  return updates.map((u) => String(u[2] || '').replace(/^refs\/heads\//, '')).filter((b, k) => /^refs\/heads\//.test(updates[k][2]) && protectedBranches.includes(b));
}

/**
 * pre-push는 작업 트리에서 verify를 돈다. 검증할 커밋이 HEAD가 아니거나 그 영역에 커밋 안 된 변경이 있으면
 * 작업 트리의 결과가 push하는 커밋의 결과가 아니므로 거부 사유를 돌려준다 (PR #138 Codex P1). 문제없으면 null.
 * pushes: [{ sha, targets }] (prePushPlan의 targets), dirtyFiles: `git status --porcelain`의 경로
 */
export function workTreeMismatch({ head, dirtyFiles, pushes }) {
  const need = pushes.filter((p) => p.targets.length);
  const other = need.find((p) => p.sha !== head);
  if (other) return `push하려는 커밋 ${other.sha.slice(0, 7)}이 지금 체크아웃(HEAD ${head.slice(0, 7)})과 달라 검증할 수 없습니다. 그 브랜치로 switch한 뒤 push하세요.`;
  const targets = new Set(need.flatMap((p) => p.targets));
  const dirty = dirtyFiles.filter((f) => areasOf([f]).some((a) => targets.has(a)));
  if (dirty.length) return `검증할 영역에 커밋 안 된 변경이 있어 push하는 커밋을 검증할 수 없습니다: ${dirty.slice(0, 5).join(', ')}${dirty.length > 5 ? ' 외' : ''}. 커밋하거나 되돌린 뒤 push하세요.`;
  return null;
}
