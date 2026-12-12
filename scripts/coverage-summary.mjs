#!/usr/bin/env node
// BE 커버리지 요약 (V-3 AC3). backend 테스트 뒤 JaCoCo XML을 읽어 한 줄 또는 Markdown 표로 보인다.
//
// 사용법: node scripts/coverage-summary.mjs [--markdown] [--xml <경로>]
//   기본          한 줄 요약 (verify be가 같은 줄을 쓴다)
//   --markdown    CI job 요약용 표 (>> "$GITHUB_STEP_SUMMARY")
// 보고서가 없으면 안내하고 exit 2 (BE 테스트를 먼저 돌린다: node scripts/verify.mjs be)
import { existsSync, readFileSync } from 'node:fs';
import { REPORT_XML, markdown, minLineCoverage, oneLine, parseJacoco } from './lib/coverage.mjs';

const args = process.argv.slice(2);
const xmlAt = args.indexOf('--xml');
const xmlPath = xmlAt >= 0 ? args[xmlAt + 1] : REPORT_XML;

if (!existsSync(xmlPath)) {
  console.log(`⏭  JaCoCo 보고서가 없습니다: ${xmlPath}\n   BE 테스트를 먼저 돌리세요: node scripts/verify.mjs be`);
  process.exit(2);
}
const report = parseJacoco(readFileSync(xmlPath, 'utf8'));
const min = minLineCoverage();
console.log(args.includes('--markdown') ? markdown(report, min) : oneLine(report, min));
