// 랜딩 샘플 분석 데이터 build·check (SD-1 AC2~AC8). 합성 보고서·미니 저장소만 쓴다 (dev·eval 데이터 없음, LLM·네트워크 없음)
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { test } from 'node:test';
import { ROOT } from '../lib/common.mjs';
import { SampleError, buildSample, checkSample, fetchPlan, headerLines, lineCount, mergeReports, parseLineHint } from '../lib/landing-sample.mjs';

const APP = 'src/main/java/demo/App.java';
const MAPPER = 'src/main/java/demo/mapper/HotelMapper.java';
const XML = 'src/main/resources/demo/mapper/HotelMapper.xml';
const DOMAIN = 'src/main/java/demo/domain/Hotel.java';

const JAVA_HEADER = '/*\n *    Copyright 2015-2022 the original author or authors.\n *    Licensed under the Apache License, Version 2.0\n */\n';
const SOURCES = {
  [APP]: `${JAVA_HEADER}package demo;\n\n@SpringBootApplication\npublic class App implements CommandLineRunner {\n  private final HotelMapper hotelMapper;\n\n  public App(HotelMapper hotelMapper) {\n    this.hotelMapper = hotelMapper;\n  }\n}\n`,
  [MAPPER]: `${JAVA_HEADER}package demo.mapper;\n\n@Mapper\npublic interface HotelMapper {\n  Hotel selectByCityId(int cityId);\n}\n`,
  [XML]: '<?xml version="1.0" encoding="UTF-8" ?>\r\n<!--\r\n  Copyright 2015-2022 the original author or authors.\r\n  Licensed under the Apache License\r\n-->\r\n<mapper namespace="demo.mapper.HotelMapper">\r\n  <select id="selectByCityId" resultType="Hotel">select * from hotel</select>\r\n</mapper>\r\n',
};

const DATASET = {
  id: 'DS-02-04',
  repo: 'mybatis/spring-boot-starter (sample: xml)',
  url: 'https://github.com/mybatis/spring-boot-starter',
  license: 'Apache-2.0 (+NOTICE)',
  commit: 'abc123',
  split: 'demo',
  paths: ['samples/sample-xml'],
};
const DATASETS = { datasets: [{ id: 'DS-02', repos: [DATASET, { ...DATASET, id: 'DS-02-01', split: 'dev' }] }] };

const CATALOG = [
  { name: 'Mapper 인터페이스와 XML 매퍼', category: 'mybatis', difficulty: 'JUNIOR', summary: '인터페이스와 XML을 namespace로 잇는다.' },
  { name: '의존성 주입 (DI)', category: 'spring', difficulty: 'BEGINNER', summary: '필요한 객체를 밖에서 받는다.' },
  { name: '스프링 부트 자동 구성', category: 'spring', difficulty: 'JUNIOR', summary: '설정을 자동으로 만든다.' },
];
const SEED_NAMES = new Set(CATALOG.map((c) => c.name));
const NOTICE = '... DS-02-04 mybatis/spring-boot-starter Apache-2.0 ...';

function levelResult(level) {
  return {
    overview: {
      summary: `${level} 요약`,
      techStack: ['Spring Boot', 'MyBatis'],
      layers: [{ layer: 'mapper', role: `${level} 매퍼 역할` }],
      readingOrder: [
        { fileId: 21, path: APP, reason: '시작점' },
        { fileId: 99, path: 'src/test/java/demo/AppTest.java', reason: '테스트' },
      ],
      apis: [],
    },
    files: [APP, MAPPER, XML, DOMAIN].map((path) => ({ path, layer: 'other', role: `${level} ${path} 역할`, explanation: `${level} ${path} 설명` })),
    concepts: [
      { name: 'Mapper 인터페이스와 XML 매퍼', conceptId: 7, draft: false, category: 'mybatis', path: MAPPER, lineHint: 'L8-L10', contextNote: '인터페이스만 선언' },
      { name: '의존성 주입 (DI)', conceptId: 3, draft: false, category: 'spring', path: APP, lineHint: 'L10-L12', contextNote: '생성자 주입' },
      { name: '새 개념', conceptId: null, draft: true, category: 'mybatis', path: XML, lineHint: 'L6', contextNote: '' },
      { name: '시드에 없는 개념', conceptId: 50, draft: false, category: 'java', path: APP, lineHint: 'L5', contextNote: '' },
      { name: '스프링 부트 자동 구성', conceptId: 9, draft: false, category: 'spring', path: DOMAIN, lineHint: 'L5', contextNote: '' },
      { name: '스프링 부트 자동 구성', conceptId: 9, draft: false, category: 'spring', path: APP, lineHint: 'L2-L6', contextNote: '머리 주석' },
    ],
    quiz: [
      { conceptName: 'Mapper 인터페이스와 XML 매퍼', question: 'SQL은 어디에?', choices: ['a', 'b', 'c', 'd'], answerIndex: 2, explanation: 'XML' },
      { conceptName: null, question: '두 번째', choices: ['a', 'b', 'c', 'd'], answerIndex: 0, explanation: '해설' },
    ],
    skipped: {},
    errors: {},
  };
}

function report(over = {}) {
  return {
    fixture: 'DS-02-04',
    provider: 'gms',
    model: 'gpt-test',
    split: 'demo',
    stage: 'all',
    // 러너 ID는 선별 순서라 경로 순서와 다르다
    structure: {
      nodes: [
        { fileId: 21, path: APP, name: 'App.java', layer: 'other', role: null },
        { fileId: 22, path: MAPPER, name: 'HotelMapper.java', layer: 'mapper', role: null },
        { fileId: 23, path: XML, name: 'HotelMapper.xml', layer: 'mapper', role: null },
        { fileId: 24, path: DOMAIN, name: 'Hotel.java', layer: 'domain', role: null },
      ],
      edges: [
        { from: 22, to: 23, type: 'MYBATIS', line: 9 },
        { from: 21, to: 22, type: 'IMPORT', line: 9 },
      ],
      edgesTruncated: false,
      unresolved: [{ fileId: 21, kind: 'IMPORT', line: 3, detail: 'x', reason: 'NOT_SELECTED' }],
      unresolvedTruncated: false,
    },
    results: { beginner: levelResult('BEGINNER'), junior: levelResult('JUNIOR'), senior: levelResult('SENIOR') },
    ...over,
  };
}

const build = (over = {}, paths = [APP, MAPPER, XML]) =>
  buildSample({ report: report(over), dataset: DATASET, paths, readSource: (p) => SOURCES[p] ?? null, catalog: CATALOG, date: '2026-12-01', ...(over.args ?? {}) });

const errorOf = (fn) => {
  try {
    fn();
  } catch (e) {
    assert.ok(e instanceof SampleError, `SampleError가 아니다: ${e}`);
    return e.problems;
  }
  assert.fail('SampleError가 나지 않았다');
};

/** 다듬기를 마친 꼴: 퀴즈 1문항만 남기고 후보를 지운다 */
function curated() {
  const { sample } = build();
  delete sample.quizCandidates;
  sample.source.generatedBy.curated = true;
  return sample;
}
const check = (sample, ctx = {}) => checkSample(sample, { datasets: DATASETS, seedNames: SEED_NAMES, notice: NOTICE, ...ctx });

test('AC2 headerLines는 맨 위 라이선스 주석이 끝나는 줄 번호다', () => {
  assert.equal(headerLines(SOURCES[APP]), 4);
  assert.equal(headerLines(SOURCES[XML].replace(/\r\n/g, '\n')), 5);
  assert.equal(headerLines('package a;\n/* Copyright */\n'), 0);
  assert.equal(headerLines('/* 그냥 설명 */\nclass A {}\n'), 0);
  assert.equal(headerLines('/** Copyright 2020 */ class A {}\n'), 1);
  assert.equal(headerLines('#\n# Copyright 2015 the authors\n#\nspring.a=1\n'), 3);
  assert.equal(headerLines(''), 0);
  assert.equal(lineCount('a\nb\n'), 2);
  assert.equal(lineCount('a\nb'), 2);
  assert.deepEqual(parseLineHint('L12-L30'), { start: 12, end: 30 });
  assert.deepEqual(parseLineHint('L7'), { start: 7, end: 7 });
  assert.equal(parseLineHint('L9-L3'), null);
  assert.equal(parseLineHint('12'), null);
});

test('AC2 build는 원문 그대로 넣고 파일 ID를 노드 경로 순서로 1부터 다시 매긴다', () => {
  const { sample } = build();
  // 경로 순서: App.java(1) < domain/Hotel.java(2) < mapper/HotelMapper.java(3) < resources/…xml(4)
  assert.deepEqual(sample.structure.nodes.map((n) => [n.fileId, n.path]), [[1, APP], [2, DOMAIN], [3, MAPPER], [4, XML]]);
  assert.deepEqual(sample.files.map((f) => [f.id, f.path, f.headerLines]), [[1, APP, 4], [3, MAPPER, 4], [4, XML, 5]]);
  assert.equal(sample.files[0].content, SOURCES[APP]);
  assert.equal(sample.files[2].content, SOURCES[XML].replace(/\r\n/g, '\n'), 'CRLF만 LF로 바꾼다');
  assert.deepEqual(sample.structure.edges, [
    { from: 1, to: 3, type: 'IMPORT', line: 9 },
    { from: 3, to: 4, type: 'MYBATIS', line: 9 },
  ]);
  assert.equal(sample.structure.unresolved[0].fileId, 1);
  assert.equal(sample.structure.nodes[2].role, `JUNIOR ${MAPPER} 역할`, '노드 role은 JUNIOR 값');
  for (const level of ['BEGINNER', 'JUNIOR', 'SENIOR']) {
    assert.deepEqual(sample.levels[level].files.map((f) => f.id), [1, 3, 4]);
    assert.equal(sample.levels[level].files[1].summary, `${level} ${MAPPER} 설명`);
    assert.equal(sample.levels[level].overview.summary, `${level} 요약`);
    assert.deepEqual(sample.levels[level].overview.readingOrder, [{ fileId: 1, path: APP, reason: '시작점' }], '선별 밖 경로는 버린다');
  }
  assert.deepEqual(sample.concepts.items.map((c) => c.fileId), [1, 3]);
  assert.equal(sample.source.dataset, 'DS-02-04');
  assert.equal(sample.source.repo, 'mybatis/spring-boot-starter');
  assert.equal(sample.source.license, 'Apache-2.0');
  assert.equal(sample.source.url, 'https://github.com/mybatis/spring-boot-starter/tree/abc123/samples/sample-xml');
  assert.deepEqual(sample.source.generatedBy, { provider: 'gms', model: 'gpt-test', date: '2026-12-01', curated: false });
  assert.equal(sample.projectName, 'sample-xml');
});

test('AC2 보여 줄 파일이 2~3개가 아니거나 선별 밖·원문 없음이면 실패한다', () => {
  assert.match(errorOf(() => build({}, [APP])).join('\n'), /2~3개/);
  assert.match(errorOf(() => build({}, [APP, MAPPER, 'src/none.java'])).join('\n'), /src\/none\.java: 선별 파일/);
  assert.match(errorOf(() => build({}, [APP, MAPPER, DOMAIN])).join('\n'), /Hotel\.java: 원문이 없다/);
  assert.match(errorOf(() => build({ structure: undefined })).join('\n'), /structure가 없다/);
});

test('AC2 보고서를 여러 개 주면 뒤 보고서에 있는 수준이 앞 보고서를 덮는다 (한 수준만 다시 돌린 경우)', () => {
  const retry = report({ model: 'gpt-retry', results: { junior: { ...levelResult('JUNIOR'), quiz: [levelResult('JUNIOR').quiz[1]] } } });
  const first = report();
  first.results.junior = { ...first.results.junior, concepts: [], quiz: [], errors: { concept: 'GMS 오류' } };
  const merged = mergeReports([first, retry]);
  assert.equal(merged.results.beginner, first.results.beginner);
  assert.equal(merged.results.junior, retry.results.junior);
  assert.equal(merged.model, 'gpt-test, gpt-retry');
  assert.deepEqual(merged.structure, first.structure);
  const { sample } = buildSample({ report: merged, dataset: DATASET, paths: [APP, MAPPER, XML], readSource: (p) => SOURCES[p], catalog: CATALOG, date: 'x' });
  assert.equal(sample.quizCandidates.length, 1);
  assert.equal(sample.quizCandidates[0].question, '두 번째');
  assert.match(errorOf(() => mergeReports([first, report({ split: 'eval' })])).join('\n'), /demo 분할만 쓸 수 있다/);
  assert.match(errorOf(() => mergeReports([first, report({ fixture: 'DS-02-03' })])).join('\n'), /같은 fixture/);
  assert.equal(mergeReports([first]), first);
});

test('AC3 보고서 split이 demo가 아니면 쓰지 않는다', () => {
  for (const split of ['eval', 'dev', 'unknown', undefined]) {
    assert.match(errorOf(() => build({ split })).join('\n'), /demo 분할만 쓸 수 있다 \(CLAUDE\.md 절대 규칙 11\)/, String(split));
  }
});

test('AC3 CLI build는 demo가 아닌 보고서면 exit 1이고 파일을 쓰지 않는다', () => {
  mkdirSync(join(ROOT, '.harness'), { recursive: true });
  const dir = mkdtempSync(join(ROOT, '.harness', 'landing-sample-test-'));
  try {
    const reportFile = join(dir, 'report.json');
    const out = join(dir, 'out.json');
    writeFileSync(reportFile, JSON.stringify(report({ split: 'eval' })));
    const r = spawnSync(process.execPath, [join(ROOT, 'scripts', 'landing-sample.mjs'), 'build', '--report', reportFile, '--files', `${APP},${MAPPER}`, '--out', out, '--src', dir], { encoding: 'utf8' });
    assert.equal(r.status, 1);
    assert.match(r.stderr, /demo 분할만 쓸 수 있다/);
    assert.equal(existsSync(out), false);
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test('AC4 한 수준이라도 개요·보여 줄 파일 설명이 비면 빠진 곳을 모두 알린다', () => {
  const r = report();
  r.results.senior.overview = null;
  r.results.senior.skipped = { overview: 'LLM 실패' };
  r.results.beginner.files = r.results.beginner.files.map((f) => (f.path === MAPPER ? { ...f, explanation: null } : f));
  const problems = errorOf(() => buildSample({ report: r, dataset: DATASET, paths: [APP, MAPPER, XML], readSource: (p) => SOURCES[p], catalog: CATALOG, date: 'x' }));
  assert.ok(problems.some((p) => /^SENIOR: 개요 없음 \(LLM 실패\)/.test(p)), problems.join('\n'));
  assert.ok(problems.some((p) => p === `BEGINNER: ${MAPPER} 설명 없음`), problems.join('\n'));
});

test('AC5 개념은 시드 카드이고 보여 줄 파일의 머리 주석 뒤 줄 범위 안인 것만 남긴다', () => {
  const { sample, dropped } = build();
  assert.deepEqual(
    sample.concepts.items.map((c) => [c.concept.name, c.fileId, c.lineHint]),
    [['의존성 주입 (DI)', 1, 'L10-L12'], ['Mapper 인터페이스와 XML 매퍼', 3, 'L8-L10']],
  );
  assert.deepEqual(sample.concepts.items[1].concept, CATALOG[0], '카드 요약은 시드 원본에서 (id 없음)');
  assert.equal(sample.concepts.items[1].contextNote, '인터페이스만 선언');
  assert.equal(sample.concepts.pendingCount, 0);
  const reasons = dropped.join('\n');
  assert.match(reasons, /새 개념: 초안 카드/);
  assert.match(reasons, /시드에 없는 개념: 시드 카드에 없음/);
  assert.match(reasons, /스프링 부트 자동 구성: 다른 파일 \(src\/main\/java\/demo\/domain\/Hotel\.java\)/);
  assert.match(reasons, /스프링 부트 자동 구성: 줄 범위 밖 \(L2-L6\)/);
});

test('AC5 남은 개념이 2개 미만이면 실패한다', () => {
  const r = report();
  r.results.junior.concepts = r.results.junior.concepts.slice(0, 1);
  const problems = errorOf(() => buildSample({ report: r, dataset: DATASET, paths: [APP, MAPPER, XML], readSource: (p) => SOURCES[p], catalog: CATALOG, date: 'x' }));
  assert.match(problems.join('\n'), /시드 개념이 2개 미만 \(1개\)/);
});

test('AC6 JUNIOR 퀴즈를 모두 후보로 옮기고 첫 문항을 quiz에 둔다', () => {
  const { sample } = build();
  assert.equal(sample.quizCandidates.length, 2);
  assert.deepEqual(sample.quizCandidates[0], { no: 1, question: 'SQL은 어디에?', choices: ['a', 'b', 'c', 'd'], answerIndex: 2, explanation: 'XML', concept: CATALOG[0] });
  assert.equal(sample.quizCandidates[1].concept, null);
  assert.deepEqual(sample.quiz, sample.quizCandidates[0]);
  const r = report();
  r.results.junior.quiz = [];
  assert.match(errorOf(() => buildSample({ report: r, dataset: DATASET, paths: [APP, MAPPER, XML], readSource: (p) => SOURCES[p], catalog: CATALOG, date: 'x' })).join('\n'), /JUNIOR: 퀴즈 없음/);
});

test('AC8 다듬은 샘플은 check를 통과하고 초안(quizCandidates 남음)은 실패한다', () => {
  assert.deepEqual(check(curated()), []);
  assert.deepEqual(check(build().sample), ['quizCandidates가 남아 있다 (1문항을 골라 quiz에 두고 지운다)']);
});

test('AC8 check는 어긴 곳을 위치와 함께 모두 알린다', () => {
  const s = curated();
  delete s.levels.SENIOR.files[1].summary;
  s.quiz.answerIndex = 4;
  s.quiz.choices = ['a', 'b', 'c'];
  s.concepts.items = s.concepts.items.slice(0, 1);
  s.structure.edges.push({ from: 1, to: 99, type: 'IMPORT', line: 1 });
  s.files[0].headerLines = 999;
  s.levels.JUNIOR.overview.readingOrder.push({ fileId: 42, path: 'x', reason: 'y' });
  const problems = check(s, { notice: 'fonts only' });
  for (const expected of [
    'levels.SENIOR.files[1].summary 없음',
    'quiz.answerIndex는 0~3이다: 4',
    'quiz.choices는 글자가 있는 4개다',
    'concepts.items는 2~3개다: 1개',
    'structure.edges[2]의 from·to가 노드 ID가 아니다',
    'files[0].headerLines가 0 ~ 줄 수-1이 아니다: 999',
    'levels.JUNIOR.overview.readingOrder[1].fileId가 노드 ID가 아니다',
    'NOTICE에 DS-02-04 항목이 없다',
  ]) {
    assert.ok(problems.includes(expected), `${expected}\n--- 실제:\n${problems.join('\n')}`);
  }
});

test('AC8 check는 demo가 아닌 데이터셋·시드에 없는 카드·범위 밖 lineHint·빠진 수준을 잡는다', () => {
  const s = curated();
  s.source.dataset = 'DS-02-01';
  s.concepts.items[0].concept.name = '없는 카드';
  s.concepts.items[1].lineHint = 'L2';
  delete s.levels.BEGINNER;
  s.levels.EXPERT = {};
  const problems = check(s, { notice: 'DS-02-01' });
  assert.ok(problems.includes('source.dataset DS-02-01: split이 demo가 아니다 (dev)'), problems.join('\n'));
  assert.ok(problems.includes('concepts.items[0].concept.name이 시드 카드에 없다: 없는 카드'), problems.join('\n'));
  assert.ok(problems.includes('concepts.items[1].lineHint가 머리 주석 뒤 줄 범위 밖이다: L2'), problems.join('\n'));
  assert.ok(problems.includes('levels.BEGINNER 없음'), problems.join('\n'));
  assert.ok(problems.includes('levels.EXPERT: 알 수 없는 수준'), problems.join('\n'));
  assert.deepEqual(checkSample(null, {}), ['JSON 객체가 아니다']);
});

test('fetch 계획은 커밋에 고정한 tarball과 하위 폴더·ZIP 이름이다', () => {
  assert.deepEqual(fetchPlan(DATASET), {
    repo: 'mybatis/spring-boot-starter',
    path: 'samples/sample-xml',
    tarUrl: 'https://codeload.github.com/mybatis/spring-boot-starter/tar.gz/abc123',
    prefix: 'spring-boot-starter-abc123/samples/sample-xml/',
    folder: 'DS-02-04',
    zipName: 'DS-02-04.zip',
  });
  assert.equal(fetchPlan({ ...DATASET, paths: ['/'] }).prefix, 'spring-boot-starter-abc123/');
});

test('AC7 커밋된 sample.json이 check를 통과한다 (AC9 NOTICE 표기 포함)', () => {
  const r = spawnSync(process.execPath, [join(ROOT, 'scripts', 'landing-sample.mjs'), 'check'], { encoding: 'utf8' });
  assert.equal(r.status, 0, r.stderr);
  assert.match(r.stdout, /형식 통과/);
});
