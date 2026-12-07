// V-3 AC2·AC3: JaCoCo XML 요약 (scripts/lib/coverage.mjs, scripts/coverage-summary.mjs)
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { markdown, minLineCoverage, oneLine, parseJacoco, percent } from '../lib/coverage.mjs';

// 실제 보고서 구조를 줄인 것: 패키지 안 클래스·소스 파일 카운터 뒤에 패키지 합계, 마지막에 보고서 합계
const XML = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?><!DOCTYPE report PUBLIC "-//JACOCO//DTD Report 1.1//EN" "report.dtd"><report name="backend"><sessioninfo id="x" start="1" dump="2"/>
<package name="com/vibenote/quiz"><class name="com/vibenote/quiz/QuizService" sourcefilename="QuizService.java"><method name="a" desc="()V" line="1"><counter type="LINE" missed="1" covered="1"/></method><counter type="LINE" missed="5" covered="5"/><counter type="BRANCH" missed="2" covered="2"/></class><sourcefile name="QuizService.java"><line nr="1" mi="0" ci="1" mb="0" cb="0"/><counter type="LINE" missed="5" covered="5"/></sourcefile><counter type="INSTRUCTION" missed="10" covered="30"/><counter type="BRANCH" missed="2" covered="2"/><counter type="LINE" missed="5" covered="5"/></package>
<package name="com/vibenote/auth"><class name="com/vibenote/auth/A" sourcefilename="A.java"><counter type="LINE" missed="1" covered="9"/></class><counter type="LINE" missed="1" covered="9"/><counter type="BRANCH" missed="0" covered="4"/></package>
<package name="com/vibenote/empty"><counter type="INSTRUCTION" missed="0" covered="0"/></package>
<counter type="INSTRUCTION" missed="10" covered="70"/><counter type="BRANCH" missed="2" covered="6"/><counter type="LINE" missed="6" covered="14"/></report>`;

test('AC3 보고서 합계와 패키지 합계를 읽는다 (클래스·소스 파일 카운터가 아니라 패키지 끝 카운터)', () => {
  const r = parseJacoco(XML);
  assert.deepEqual(r.total.line, { missed: 6, covered: 14 });
  assert.deepEqual(r.total.branch, { missed: 2, covered: 6 });
  assert.equal(r.packages.length, 3);
  const quiz = r.packages.find((p) => p.name === 'com.vibenote.quiz');
  assert.deepEqual(quiz.line, { missed: 5, covered: 5 });
  assert.deepEqual(quiz.branch, { missed: 2, covered: 2 });
  assert.equal(percent({ missed: 0, covered: 0 }), null);
  assert.equal(percent(null), null);
});

test('AC2 한 줄 요약은 하한보다 낮으면 ❌와 두 값을 보인다', () => {
  const r = parseJacoco(XML);
  assert.equal(oneLine(r, 60), '📊 BE 커버리지 줄 70.0% · 분기 75.0% (하한 60%)');
  assert.match(oneLine(r, 75), /❌ 줄 커버리지 70\.0% < 하한 75%$/);
  assert.equal(oneLine(r, null), '📊 BE 커버리지 줄 70.0% · 분기 75.0%');
});

test('AC3 Markdown 표: 전체 + 줄 커버리지 낮은 순 패키지, 셀 것 없는 패키지는 뺀다', () => {
  const md = markdown(parseJacoco(XML), 68);
  const rows = md.split('\n').filter((l) => l.startsWith('| `'));
  assert.deepEqual(
    rows.map((l) => l.split('|')[1].trim()),
    ['`com.vibenote.quiz`', '`com.vibenote.auth`'],
  );
  assert.match(md, /\| \*\*전체\*\* \| 70\.0% \(14\/20\) \| 75\.0% \(6\/8\) \|/);
  assert.match(md, /하한: 68%/);
});

test('AC2 하한은 build.gradle ext.minLineCoverage 한 곳에서 읽는다', () => {
  assert.equal(minLineCoverage("ext.minLineCoverage = 0.69\n"), 69);
  assert.equal(minLineCoverage('plugins {}'), null);
  // 실제 build.gradle에 값이 있다
  assert.equal(typeof minLineCoverage(), 'number');
});

test('AC2 하한 판정은 반올림 전 값으로 한다 (93.96%는 표시 94.0%여도 하한 94% 미만)', () => {
  const r = { total: { line: { missed: 604, covered: 9396 }, branch: null }, packages: [] };
  assert.match(oneLine(r, 94), /줄 94\.0% .*❌ 줄 커버리지 94\.0% < 하한 94%$/);
  assert.equal(minLineCoverage('ext.minLineCoverage = 0.945\n'), 94.5);
});
