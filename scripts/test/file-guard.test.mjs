// guard-files hook의 파일 도구 판정 (H-1 MCP 쓰기·읽기 도구, H-2 비밀값, HX-1 비밀 파일 읽기, HX-2 eval 경로)
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { checkFileTool } from '../lib/file-guard.mjs';

const DC = 'mcp__plugin_desktop-commander_desktop-commander__';
const base = {
  cwd: '/repo',
  root: '/repo',
  committedMigration: (rel) => rel.endsWith('V1__init.sql'),
  peerNowRel: 'docs/handoff/NOW-js.md',
};
const check = (tool, input, ctx = {}) => checkFileTool(tool, input, { ...base, ...ctx });
const no = (tool, input, ctx) => assert.ok(check(tool, input, ctx), `차단되어야 함: ${tool} ${JSON.stringify(input)}`);
const ok = (tool, input, ctx) => assert.equal(check(tool, input, ctx), null, `차단되면 안 됨: ${tool} ${JSON.stringify(input)}`);
const V1 = '/repo/backend/src/main/resources/db/migration/V1__init.sql';

test('쓰기: .env·커밋된 마이그레이션·상대 NOW (내장 도구와 MCP 도구 모두)', () => {
  no('Write', { file_path: '/repo/.env', content: 'x' });
  no('Edit', { file_path: V1, old_string: 'a', new_string: 'b' });
  no('MultiEdit', { file_path: '/repo/docs/handoff/NOW-js.md', edits: [{ old_string: 'a', new_string: 'b' }] });
  no(`${DC}write_file`, { path: '/repo/backend/.env.local', content: 'x' });
  no(`${DC}edit_block`, { file_path: 'docs/handoff/NOW-js.md', old_string: 'a', new_string: 'b' });
  no(`${DC}move_file`, { source: V1, destination: '/repo/x.sql' });
  no(`${DC}move_file`, { source: '/repo/a.md', destination: '/repo/docs/handoff/NOW-js.md' });
  no(`${DC}move_file`, { source: '/repo/.env', destination: '/repo/env.txt' });
  ok('Write', { file_path: '/repo/.env.example', content: 'GMS_API_KEY=' });
  ok(`${DC}write_file`, { path: '/repo/backend/src/main/resources/db/migration/V14__new.sql', content: 'select 1;' });
  ok(`${DC}edit_block`, { file_path: '/repo/docs/handoff/NOW-dh.md', old_string: 'a', new_string: 'b' });
  // NTFS 대소문자 무시, PDF 쓰기 도구
  no(`${DC}edit_block`, { file_path: 'docs/handoff/now-js.md', old_string: 'a', new_string: 'b' });
  no(`${DC}write_pdf`, { path: '/repo/docs/handoff/NOW-js.md', content: 'x' });
  no(`${DC}write_pdf`, { outputPath: '/repo/.env', content: 'x' });
  no('Read', { file_path: 'C:/repo/.ENV' });
  // 상대 NOW를 모르는 PC(미등록)는 그 검사를 건너뛴다
  ok('Edit', { file_path: '/repo/docs/handoff/NOW-js.md', old_string: 'a', new_string: 'b' }, { peerNowRel: null });
});

test('동시 세션 NOW (#372): 이 세션 NOW만 쓰고 상대 레인 NOW·내 다른 세션 NOW는 막는다', () => {
  const lane = { me: 'dh', myNowRel: 'docs/handoff/NOW-dh.wp-4.md' };
  ok('Write', { file_path: '/repo/docs/handoff/NOW-dh.wp-4.md', content: 'x' }, lane);
  no('Edit', { file_path: '/repo/docs/handoff/NOW-dh.md', old_string: 'a', new_string: 'b' }, lane);
  no('Write', { file_path: '/repo/docs/handoff/NOW-dh.wp-5.md', content: 'x' }, lane);
  no('Write', { file_path: '/repo/docs/handoff/NOW-js.wp-12.md', content: 'x' }, lane);
  assert.match(check('Edit', { file_path: '/repo/docs/handoff/NOW-dh.md', old_string: 'a', new_string: 'b' }, lane), /메인 작업 트리/);
  // 메인 세션은 레인 NOW를 덮어쓰지 않는다
  const main = { me: 'dh', myNowRel: 'docs/handoff/NOW-dh.md' };
  ok('Edit', { file_path: '/repo/docs/handoff/NOW-dh.md', old_string: 'a', new_string: 'b' }, main);
  no('Edit', { file_path: 'docs/handoff/now-dh.wp-4.md', old_string: 'a', new_string: 'b' }, main);
  // 읽기는 막지 않는다 (상대·다른 레인 상태 확인)
  ok('Read', { file_path: '/repo/docs/handoff/NOW-dh.wp-5.md' }, lane);
});

test('동시 세션 (#372 reviewer): 다른 작업 트리 아래 파일은 절대 경로로도 쓰지 않는다', () => {
  const LANE = '/repo/.claude/worktrees/wp-4';
  // 메인 세션: 레인 NOW·레인 코드를 덮어쓰지 않는다 (레인은 메인 트리 안에 있다)
  const main = { me: 'dh', myNowRel: 'docs/handoff/NOW-dh.md', otherTrees: [LANE] };
  no('Write', { file_path: `${LANE}/docs/handoff/NOW-dh.wp-4.md`, content: 'x' }, main);
  no('Edit', { file_path: `${LANE}/frontend/src/App.vue`, old_string: 'a', new_string: 'b' }, main);
  no(`${DC}write_file`, { path: '.claude/worktrees/wp-4/a.md', content: 'x' }, main);
  assert.match(check('Write', { file_path: `${LANE}/a.md`, content: 'x' }, main), /다른 작업 트리/);
  ok('Edit', { file_path: '/repo/docs/handoff/NOW-dh.md', old_string: 'a', new_string: 'b' }, main);
  ok('Write', { file_path: '/repo/frontend/src/App.vue', content: 'x' }, main);
  ok('Read', { file_path: `${LANE}/docs/handoff/NOW-dh.wp-4.md` }, main);
  // 레인 세션: 메인 NOW·메인 코드를 덮어쓰지 않고, 자기 트리는 쓴다
  const lane = { cwd: LANE, root: LANE, me: 'dh', myNowRel: 'docs/handoff/NOW-dh.wp-4.md', otherTrees: ['/repo'] };
  no('Edit', { file_path: '/repo/docs/handoff/NOW-dh.md', old_string: 'a', new_string: 'b' }, lane);
  no('Write', { file_path: '../../../backend/build.gradle', content: 'x' }, lane);
  ok('Write', { file_path: `${LANE}/docs/handoff/NOW-dh.wp-4.md`, content: 'x' }, lane);
  ok('Write', { file_path: 'frontend/src/App.vue', content: 'x' }, lane);
  // 저장소 밖(임시 폴더 등)은 이 검사와 무관하다
  ok('Write', { file_path: '/tmp/x.md', content: 'x' }, lane);
});

test('쓰기 내용의 비밀값 (H-2)', () => {
  no(`${DC}write_file`, { path: '/repo/a.yml', content: 'key: ' + 'ghp_' + 'a'.repeat(36) });
  no('Edit', { file_path: '/repo/a.md', old_string: 'x', new_string: 'https://meeting.ssafy.com/hooks/' + 'a1b2c3d4e5f6g7h8i9j0k1l2m3' });
  no('Write', { file_path: '/repo/a.txt', content: 'github_pat_' + 'A'.repeat(30) });
  no('Write', { file_path: '/repo/.env.example', content: 'GMS_API_KEY=' + 'x1'.repeat(12) });
  no(`${DC}edit_block`, { file_path: '/repo/a.md', old_string: 'x', new_string: 'AIza' + 'q'.repeat(35) });
  no(`${DC}write_pdf`, { path: '/repo/report.pdf', content: '# 보고서\n' + 'github_pat_' + 'A'.repeat(30) });
  no(`${DC}write_pdf`, { path: '/repo/report.pdf', content: [{ text: 'ghp_' + 'b'.repeat(36) }] });
  ok('Write', { file_path: '/repo/.env.example', content: 'GMS_API_KEY=\n# GMS_BASE_URL=https://gms.ssafy.io/gmsapi/api.openai.com/v1' });
});

test('읽기·검색: 비밀 파일 (HX-1)', () => {
  no(`${DC}read_file`, { path: '/repo/.env' });
  no(`${DC}read_multiple_files`, { paths: ['/repo/README.md', '/repo/backend/.env.local'] });
  no('Read', { file_path: '/repo/certs/server.pem' });
  no('Grep', { pattern: 'KEY', path: '/repo/.env' });
  no('Grep', { pattern: 'KEY', glob: '.env*' });
  no(`${DC}start_search`, { path: '/repo', pattern: 'KEY', searchType: 'content', filePattern: '.env' });
  no(`${DC}get_file_info`, { path: '/repo/.env' });
  ok('Grep', { pattern: '\\.env', path: '/repo/scripts' });
  ok(`${DC}start_search`, { path: '/repo', pattern: '.env', searchType: 'files' });
  ok(`${DC}read_file`, { path: '/repo/.env.example' });
  ok(`${DC}read_file`, { path: 'https://example.com/a', isUrl: true });
  ok('Read', { file_path: '/repo/README.md' });
  ok('Glob', { pattern: '**/.env*' });
});

test('#188: 검색 글롭이 비밀 파일 이름에 맞으면 내용 검색을 막는다', () => {
  for (const glob of ['*env*', '**/.env*', '*.{pem,key}', '.e?v', '*']) no('Grep', { pattern: 'KEY', glob });
  no(`${DC}start_search`, { path: '/repo', pattern: 'KEY', searchType: 'content', filePattern: '*env*' });
  no(`${DC}start_search`, { path: '/repo', pattern: 'KEY', searchType: 'content', filePattern: '*.js|*.env.*' });
  // 숨김 파일까지 보는 내용 검색은 파일 글롭으로 좁혀야 한다
  no(`${DC}start_search`, { path: '/repo', pattern: 'KEY', searchType: 'content', includeHidden: true });
  for (const glob of ['*.{js,ts}', '*.md', '**/*.java', '.env.example']) ok('Grep', { pattern: 'KEY', glob });
  ok(`${DC}start_search`, { path: '/repo', pattern: 'KEY', searchType: 'content', filePattern: '*.js|*.ts', includeHidden: true });
  ok(`${DC}start_search`, { path: '/repo', pattern: '*env*', searchType: 'files' });
  // 경로 글롭은 경로 전체로 맞춘다 (리뷰 반영: backend/**는 루트 .env를 고르지 않는다)
  for (const glob of ['backend/**', '{src,docs}/**', 'src/**']) ok('Grep', { pattern: 'KEY', glob });
});

test('리뷰 반영: hook이 넘긴 실제 비밀 파일로 검색 글롭을 판정한다', () => {
  const sf = { secretFiles: (dir) => [{ path: '/repo/.env', ignored: true }, { path: '/repo/backend/.env.local', ignored: true }].filter((f) => f.path.startsWith(dir.replace(/\/$/, '') + '/')) };
  for (const glob of ['backend/**', '*env*', '**/.env.local']) no('Grep', { pattern: 'KEY', glob }, sf);
  no('Grep', { pattern: 'KEY', path: '/repo/backend', glob: '*' }, sf);
  no(`${DC}start_search`, { path: '/repo', pattern: 'KEY', searchType: 'content', includeHidden: true }, sf);
  for (const glob of ['src/**', '*.java', 'docs/*']) ok('Grep', { pattern: 'KEY', glob }, sf);
  ok('Grep', { pattern: 'KEY', path: '/repo/scripts', glob: '*' }, sf);
  ok(`${DC}start_search`, { path: '/repo/scripts', pattern: 'KEY', searchType: 'content', includeHidden: true }, sf);
  // Codex 반영: 목록을 모르는 곳(저장소 밖, secretFiles가 null)은 대표 이름으로 본다
  const outside = { secretFiles: (dir) => (dir.startsWith('/repo') ? [] : null) };
  no('Grep', { pattern: 'KEY', path: '/tmp/other-worktree', glob: '.env' }, outside);
  no(`${DC}start_search`, { path: '/tmp/x', pattern: 'KEY', searchType: 'content', filePattern: '*env*' }, outside);
  ok('Grep', { pattern: 'KEY', path: '/tmp/other-worktree', glob: '*.md' }, outside);
  ok('Grep', { pattern: 'KEY', path: '/repo/scripts', glob: '.env' }, outside); // 확인한 빈 목록
});

test('eval 경로: 김동환 PC(evalDir 지정)에서만 막는다 (HX-2)', () => {
  const ev = { evalDir: '/repo/data/raw/eval', exists: () => true };
  no('Read', { file_path: '/repo/data/raw/eval/sets.json' }, ev);
  no('Read', { file_path: 'data/raw/eval/sets.json' }, ev);
  no('Glob', { pattern: '**/*', path: '/repo/data/raw/eval' }, ev);
  no('Glob', { pattern: 'data/raw/eval/**' }, ev);
  no('Grep', { pattern: 'x', path: '/repo/data/raw/eval' }, ev);
  no(`${DC}list_directory`, { path: '/repo/data/raw/eval' }, ev);
  no(`${DC}write_file`, { path: '/repo/data/raw/eval/x.md', content: 'x' }, ev);
  // gitignore를 따르지 않는 MCP 검색이 상위 폴더에서 시작하면 eval 폴더가 있을 때만 막는다
  no(`${DC}start_search`, { path: '/repo', pattern: 'x', searchType: 'content' }, ev);
  ok(`${DC}start_search`, { path: '/repo', pattern: 'x', searchType: 'content' }, { ...ev, exists: () => false });
  ok(`${DC}start_search`, { path: '/repo/scripts', pattern: 'x', searchType: 'content' }, ev);
  ok('Grep', { pattern: 'x', path: '/repo' }, ev); // 내장 Grep은 .gitignore(data/raw/)를 따른다
  ok('Read', { file_path: '/repo/data/raw/README.md' }, ev);
  ok('Read', { file_path: '/repo/data/raw/eval/sets.json' }); // 김준섭 PC
});

test('모르는 도구는 통과', () => {
  ok('WebFetch', { url: 'https://x/.env' });
  ok(`${DC}list_processes`, {});
});
