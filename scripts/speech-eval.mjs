#!/usr/bin/env node
// 받아쓰기 평가 집계 (UX-17 AC17): 글자 오류율과 코드 이름을 철자 그대로 적은 비율. LLM을 부르지 않는다.
//   node scripts/speech-eval.mjs   (.harness/prompt-eval/speech.json)
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { scoreSpeech } from './lib/speech-eval.mjs';

const ROOT = join(fileURLToPath(new URL('.', import.meta.url)), '..');
const rows = JSON.parse(readFileSync(join(ROOT, '.harness', 'prompt-eval', 'speech.json'), 'utf8'));
console.log('| 모델 | 도움 글 | 녹음 | 글자 오류율 | 코드 이름 그대로 | 무음에 지어낸 글 | 다른 말·잡음에 지어낸 글 | 실패 |\n|---|---|---|---|---|---|---|---|');
for (const s of scoreSpeech(rows))
  console.log(`| ${s.model} | ${s.hinted} | ${s.clips} | ${(s.cer * 100).toFixed(1)}% | ${s.names}/${s.namesAll} (${((s.names / s.namesAll) * 100).toFixed(1)}%) | ${s.silence} | ${s.madeUp}/${s.off} | ${s.errors} |`);
