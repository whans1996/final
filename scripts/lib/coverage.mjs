// JaCoCo XML 보고서 읽기 (V-3 AC2·AC3, docs/specs/V-3-e2e-coverage-injection.md).
// 의존성 없이 정규식으로 보고서 전체와 패키지별 LINE·BRANCH 카운터를 읽는다.
// JaCoCo XML 구조: <report> 안에 <package name="a/b"> … 클래스·소스 파일 … 패키지 합계 <counter>들 </package>, 맨 끝에 보고서 합계 <counter>들.
import { existsSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { ROOT } from './common.mjs';

export const REPORT_XML = join(ROOT, 'backend', 'build', 'reports', 'jacoco', 'test', 'jacocoTestReport.xml');
const BUILD_GRADLE = join(ROOT, 'backend', 'build.gradle');

const COUNTER = /<counter type="(LINE|BRANCH)" missed="(\d+)" covered="(\d+)"\/>/g;

/** 문자열 끝에 붙은(마지막) LINE·BRANCH 카운터. 요소의 합계 카운터는 자식 요소 뒤, 닫는 태그 바로 앞에 온다. */
function trailingCounters(xml) {
  const out = {};
  for (const m of xml.matchAll(COUNTER)) out[m[1]] = { missed: Number(m[2]), covered: Number(m[3]) };
  return { line: out.LINE ?? null, branch: out.BRANCH ?? null };
}

/** 비율(0~100, 소수 1자리). 셀 것이 없으면 null. */
export function percent(counter) {
  if (!counter) return null;
  const total = counter.missed + counter.covered;
  return total === 0 ? null : Math.round((counter.covered / total) * 1000) / 10;
}

/**
 * @returns {{ total: {line, branch}, packages: Array<{name, line, branch}> }}
 */
export function parseJacoco(xml) {
  const packages = [];
  const re = /<package name="([^"]*)">([\s\S]*?)<\/package>/g;
  let last = 0;
  for (const m of xml.matchAll(re)) {
    packages.push({ name: m[1].replace(/\//g, '.'), ...trailingCounters(m[2]) });
    last = m.index + m[0].length;
  }
  return { total: trailingCounters(xml.slice(last)), packages };
}

/** build.gradle의 줄 커버리지 하한 (ext.minLineCoverage, 0~1) → 백분율 (소수 둘째 자리까지). 없으면 null. */
export function minLineCoverage(gradle = existsSync(BUILD_GRADLE) ? readFileSync(BUILD_GRADLE, 'utf8') : '') {
  const m = gradle.match(/ext\.minLineCoverage\s*=\s*([0-9.]+)/);
  return m ? Number((Number(m[1]) * 100).toFixed(2)) : null;
}

/** 한 줄 요약: 📊 BE 커버리지 줄 71.2% · 분기 55.0% (하한 69%) */
export function oneLine(report, min) {
  const line = percent(report.total.line);
  const branch = percent(report.total.branch);
  const fmt = (v) => (v == null ? '-' : `${v.toFixed(1)}%`);
  // 판정은 반올림 전 비율로 한다 (93.96%는 표시가 94.0%여도 JaCoCo 하한 94%에 걸린다)
  const c = report.total.line;
  const below = min != null && line != null && c.covered * 100 < min * (c.missed + c.covered) ? ` ❌ 줄 커버리지 ${fmt(line)} < 하한 ${min}%` : '';
  return `📊 BE 커버리지 줄 ${fmt(line)} · 분기 ${fmt(branch)}${min != null ? ` (하한 ${min}%)` : ''}${below}`;
}

/** CI job 요약 Markdown: 전체 + 줄 커버리지가 낮은 패키지 상위 `top`개. */
export function markdown(report, min, top = 10) {
  const fmt = (c) => {
    const p = percent(c);
    return p == null ? '-' : `${p.toFixed(1)}% (${c.covered}/${c.missed + c.covered})`;
  };
  const rows = report.packages
    .filter((p) => p.line && p.line.missed + p.line.covered > 0)
    .sort((a, b) => percent(a.line) - percent(b.line) || a.name.localeCompare(b.name))
    .slice(0, top);
  return [
    '### 📊 BE 커버리지 (JaCoCo)',
    '',
    `줄 커버리지 하한: ${min == null ? '없음' : `${min}%`} (\`backend/build.gradle\` \`ext.minLineCoverage\`)`,
    '',
    '| 범위 | 줄 | 분기 |',
    '|---|---|---|',
    `| **전체** | ${fmt(report.total.line)} | ${fmt(report.total.branch)} |`,
    ...rows.map((p) => `| \`${p.name}\` | ${fmt(p.line)} | ${fmt(p.branch)} |`),
    '',
    `낮은 순 상위 ${rows.length}개 패키지. 전체 보고서는 artifact \`backend-coverage\`(HTML).`,
  ].join('\n');
}
