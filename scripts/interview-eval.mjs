#!/usr/bin/env node
// 면접 채점 평가 집계 (UX-17): interviewEval 결과를 정답과 비교해 수치로 낸다. LLM을 부르지 않는다.
//   node scripts/interview-eval.mjs <이전 이름> [<이후 이름>]   (.harness/prompt-eval/interview-<이름>.json)
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { formatTable, scoreInterview } from './lib/interview-eval.mjs';

const names = process.argv.slice(2);
if (!names.length) {
  console.error('사용법: node scripts/interview-eval.mjs <이름> [<비교할 이름>]');
  process.exit(1);
}
const ROOT = join(fileURLToPath(new URL('.', import.meta.url)), '..');
const reports = names.map((n) => JSON.parse(readFileSync(join(ROOT, '.harness', 'prompt-eval', `interview-${n}.json`), 'utf8')));
for (const [split, title] of [['tune', '다듬을 때 본 문제'], ['holdout', '끝까지 보지 않은 문제 (1차)'], ['fresh', '새로 만든 문제 (2차)']]) {
  if (!reports.every((r) => r.rows.some((x) => x.split === split))) continue;
  console.log(`\n### ${title}\n`);
  console.log(formatTable(names, reports.map((r) => scoreInterview(r.rows.filter((x) => x.split === split)))));
}
console.log('');
reports.forEach((r, i) => console.log(`${names[i]}: 묶음 ${r.split} · 반복 ${r.repeat} · 호출 ${r.calls} · 토큰 ${r.inputTokens}/${r.outputTokens} · 판정 ${r.judge}`));
