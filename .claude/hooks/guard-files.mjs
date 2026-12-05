#!/usr/bin/env node
// PreToolUse(파일 쓰기·읽기 도구, Desktop Commander MCP 파일 도구 포함) hook. 판정은 scripts/lib/file-guard.mjs(테스트 있음)
//  - .env·키 파일 수정·읽기 금지 (.env.example은 허용)
//  - 이미 커밋된 Flyway 버전 마이그레이션(V*.sql) 수정 금지 → 새 버전 파일을 만들어야 함
//  - 상대의 NOW 파일(docs/handoff/NOW-<상대>.md)·내 다른 세션의 NOW 수정 금지, 다른 작업 트리(동시 세션 레인, #372) 아래 쓰기 금지
//  - 작성 내용에 실제 키로 보이는 문자열이 있으면 차단 (패턴은 scripts/lib/protect.mjs)
//  - 김동환 PC에서 data/raw/eval 읽기·쓰기·검색 금지 (eval 블라인드)
//  (상대 영역 코드는 막지 않고 PostToolUse area-notice hook이 알린다)
import { existsSync } from 'node:fs';
import { join } from 'node:path';
import { MAIN_ROOT, MY_LANE, ROOT, git, hasCommits, localPcId, nowRelPath, otherOwnerKey, ownerKey, readStdinJson, samePath } from '../../scripts/lib/common.mjs';
import { checkFileTool } from '../../scripts/lib/file-guard.mjs';
import { listTrees } from '../../scripts/lib/lanes.mjs';
import { EVAL_DIR_REL, evalBlockedFor } from '../../scripts/lib/protect.mjs';
import { secretFilesUnder } from '../../scripts/lib/secret-files.mjs';

const input = readStdinJson();
const me = ownerKey(localPcId());
const reason = checkFileTool(input?.tool_name, input?.tool_input || {}, {
  cwd: input?.cwd || ROOT,
  root: ROOT,
  exists: existsSync,
  // 검색 글롭이 고르는 실제 비밀 파일 (#188. git 조회는 글롭·숨김 파일 내용 검색일 때만)
  secretFiles: secretFilesUnder,
  // data/raw/는 gitignore라 eval 데이터는 메인 작업 트리에만 있다 → 레인 세션(#372)도 메인의 eval 폴더를 막는다 (reviewer)
  evalDir: evalBlockedFor(me) ? join(MAIN_ROOT, EVAL_DIR_REL) : null,
  // 동시 세션(#372): 다른 작업 트리(메인·다른 레인·서브에이전트 worktree) 아래 쓰기를 막는다. git을 띄우지 않고 .git/worktrees를 읽는다
  otherTrees: listTrees(MAIN_ROOT, { agents: true })
    .map((t) => t.root)
    .filter((r) => !samePath(r, ROOT)),
  committedMigration: (rel) => hasCommits() && git(['cat-file', '-e', `HEAD:${rel}`]).ok,
  // 사람별 스냅샷은 본인만 쓴다 (11-19 결정). 미등록 PC는 판정할 수 없어 건너뛴다
  peerNowRel: me ? nowRelPath(otherOwnerKey(me)) : null,
  // 동시 세션(#372): 이 세션(작업 트리)의 NOW만 쓴다. 상대 레인 NOW와 내 다른 세션 NOW는 막는다
  me,
  myNowRel: me ? nowRelPath(me, MY_LANE) : null,
});
if (!reason) process.exit(0);
console.error(`🚫 하네스 가드가 파일 접근을 차단했습니다: ${reason}`);
process.exit(2);
