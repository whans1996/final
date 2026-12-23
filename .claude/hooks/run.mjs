#!/usr/bin/env node
// hook 진입점 (#372). .claude/settings.json의 모든 hook과 상태 표시줄이 `node .../run.mjs <hook 이름>`으로 부른다.
//
// Claude Code는 hook을 세션을 연 폴더($CLAUDE_PROJECT_DIR)의 스크립트로 부른다. 세션이 worktree(레인)로 옮겨 가면(EnterWorktree)
// hook이 메인 작업 트리의 브랜치·NOW 파일·변경을 보게 된다 (12-04 WP-4 세션이 WP-1 세션의 변경으로 체크포인트 경고를 받음).
// 그래서 입력의 cwd가 같은 저장소의 다른 작업 트리면 **그 트리의 hook**에 입력을 넘겨 실행하고, 아니면 여기서 실행한다.
// 레인 폴더에서 claude를 바로 연 세션은 $CLAUDE_PROJECT_DIR가 이미 그 트리라 넘기지 않는다.
import { spawnSync } from 'node:child_process';
import { existsSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { ROOT, readStdinJson, readStdinRaw, sessionTreeFor } from '../../scripts/lib/common.mjs';

const HOOKS_DIR = dirname(fileURLToPath(import.meta.url));
const name = process.argv[2] ?? '';
if (!/^[a-z][a-z-]*$/.test(name) || name === 'run' || !existsSync(join(HOOKS_DIR, `${name}.mjs`))) {
  // hook 실패로 세션을 막지 않는다 (doctor·settings 테스트가 이름을 검사한다)
  process.stderr.write(`run.mjs: 알 수 없는 hook "${name}"\n`);
  process.exit(0);
}

const input = readStdinJson();
// 넘겨받은 쪽은 다시 넘기지 않는다 (cwd가 또 다른 트리를 가리켜도 고리가 생기지 않게)
const target = process.env.VIBENOTE_HOOK_RELAYED ? null : sessionTreeFor(input.cwd ?? input.workspace?.current_dir, ROOT);
if (target) {
  const runner = join(target, '.claude', 'hooks', 'run.mjs');
  const direct = join(target, '.claude', 'hooks', `${name}.mjs`);
  // 이 변경 전에 갈라진 브랜치의 작업 트리에는 run.mjs가 없다 → 그 트리의 hook을 바로 부른다
  const script = existsSync(runner) ? [runner, name] : existsSync(direct) ? [direct] : null;
  if (script) {
    const env = { ...process.env, VIBENOTE_HOOK_RELAYED: '1', CLAUDE_PROJECT_DIR: target };
    // 테스트용 저장소 지정(VIBENOTE_ROOT)이 넘겨받은 트리를 가리지 않게 뺀다
    delete env.VIBENOTE_ROOT;
    const r = spawnSync(process.execPath, script, { cwd: target, input: readStdinRaw(), stdio: ['pipe', 'inherit', 'inherit'], env, windowsHide: true });
    if (r.status === null && name.startsWith('guard-')) {
      // 넘겨받은 가드가 띄워지지 못했거나 신호로 끝났다: 통과(0)로 두면 가드가 꺼진 것과 같다 → 막는다 (#372 reviewer)
      process.stderr.write(`🚫 하네스 가드(${name})를 작업 트리 ${target}에서 실행하지 못했습니다 (${r.error?.message ?? r.signal ?? '알 수 없음'}). 다시 시도하세요.\n`);
      process.exit(2);
    }
    process.exit(r.status ?? 0);
  }
}
await import(pathToFileURL(join(HOOKS_DIR, `${name}.mjs`)).href);
