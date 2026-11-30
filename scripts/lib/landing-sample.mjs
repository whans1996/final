// 랜딩 샘플 분석 데이터 (SD-1, docs/specs/SD-1-landing-sample.md). 파일·네트워크 호출 없이 계산하는 부분이다 (scripts/test/landing-sample.test.mjs).
// build: 러너 보고서(promptEval -Pstage=all) + 받은 원문 → sample.json 초안. check: 고정한 sample.json 형식 검사.

export const SAMPLE_VERSION = 1;
export const LEVELS = ['BEGINNER', 'JUNIOR', 'SENIOR'];
/** 개념·퀴즈를 고르는 수준 (11-30 사용자 선택) */
export const PICK_LEVEL = 'JUNIOR';
export const SAMPLE_PATH = 'frontend/src/views/landing/sample.json';

/** 데이터셋별 원본 NOTICE 요약 (Apache-2.0 4(d)). 새 demo 저장소를 쓰면 여기에 더한다 */
export const ATTRIBUTIONS = {
  'DS-02-04': 'MyBatis Spring Boot · Copyright 2015-2023 The MyBatis Team · Apache License 2.0',
};

export class SampleError extends Error {
  constructor(problems) {
    super(problems.join('\n'));
    this.problems = problems;
  }
}

/** 줄 수 (마지막 줄바꿈 뒤 빈 줄은 세지 않는다) */
export function lineCount(content) {
  if (!content) return 0;
  const n = content.split('\n').length;
  return content.endsWith('\n') ? n - 1 : n;
}

/**
 * 맨 위 라이선스 주석이 끝나는 줄 번호 (1부터). 없으면 0.
 * `<?xml …?>` 선언 다음의 첫 `/* … *\/`·`<!-- … -->` 블록이나 맨 위의 연속한 `#` 주석이 Copyright·License를 말하면 그 블록을 머리 주석으로 본다.
 */
export function headerLines(content) {
  const lines = (content || '').split('\n');
  let i = 0;
  while (i < lines.length && (lines[i].trim() === '' || /^<\?xml\b.*\?>\s*$/.test(lines[i].trim()))) i++;
  if (i >= lines.length) return 0;
  const first = lines[i].trim();
  const pairs = [['/*', '*/'], ['<!--', '-->']];
  for (const [open, close] of pairs) {
    if (!first.startsWith(open)) continue;
    for (let j = i; j < lines.length; j++) {
      const from = j === i ? lines[j].indexOf(open) + open.length : 0;
      if (lines[j].indexOf(close, from) >= 0) {
        return isLicense(lines.slice(i, j + 1)) ? j + 1 : 0;
      }
    }
    return 0;
  }
  if (first.startsWith('#')) {
    let j = i;
    while (j < lines.length && lines[j].trim().startsWith('#')) j++;
    return isLicense(lines.slice(i, j)) ? j : 0;
  }
  return 0;
}

const isLicense = (block) => /copyright|licen[cs]e/i.test(block.join('\n'));

/** `L12` 또는 `L12-L30` → { start, end }. 형식이 틀리면 null */
export function parseLineHint(hint) {
  const m = /^L(\d+)(?:-L(\d+))?$/.exec(String(hint ?? '').trim());
  if (!m) return null;
  const start = Number(m[1]);
  const end = m[2] ? Number(m[2]) : start;
  return start >= 1 && end >= start ? { start, end } : null;
}

/** lineHint가 머리 주석 뒤 ~ 마지막 줄 안인가 */
export function hintInBody(hint, file) {
  const r = parseLineHint(hint);
  return !!r && r.start > file.headerLines && r.end <= lineCount(file.content);
}

/** datasets.json에서 id 항목 (하위 repos 포함) */
export function findDataset(datasets, id) {
  let found = null;
  const walk = (node) => {
    if (found || !node || typeof node !== 'object') return;
    if (!Array.isArray(node) && node.id === id && node.split) {
      found = node;
      return;
    }
    for (const v of Object.values(node)) walk(v);
  };
  walk(datasets);
  return found;
}

/** 받을 곳·ZIP 이름 (fetch). 커밋에 고정한 GitHub tarball에서 첫 paths 폴더만 쓴다 */
export function fetchPlan(dataset) {
  const repo = String(dataset.repo).replace(/\s*\(.*\)\s*$/, '');
  const path = dataset.paths?.[0] && dataset.paths[0] !== '/' ? dataset.paths[0] : '';
  return {
    repo,
    path,
    tarUrl: `https://codeload.github.com/${repo}/tar.gz/${dataset.commit}`,
    // tarball 맨 위 폴더는 `<저장소 이름>-<커밋>`
    prefix: `${repo.split('/')[1]}-${dataset.commit}/${path ? `${path}/` : ''}`,
    folder: dataset.id,
    zipName: `${dataset.id}.zip`,
  };
}

/** 원본 정보 (source) */
export function sourceOf(dataset, report, date) {
  const plan = fetchPlan(dataset);
  const base = String(dataset.url).replace(/\/$/, '');
  return {
    dataset: dataset.id,
    repo: plan.repo,
    path: plan.path,
    commit: dataset.commit,
    url: plan.path ? `${base}/tree/${dataset.commit}/${plan.path}` : `${base}/tree/${dataset.commit}`,
    license: String(dataset.license).replace(/\s*\(.*\)\s*$/, ''),
    attribution: ATTRIBUTIONS[dataset.id] ?? null,
    generatedBy: { provider: report.provider ?? null, model: report.model ?? null, date, curated: false },
  };
}

/**
 * 같은 fixture의 보고서 여러 개를 하나로 합친다 (한 수준만 다시 돌린 경우). 뒤 보고서에 있는 수준이 앞 보고서의 그 수준을 덮는다.
 * structure는 코드로 계산해 실행마다 같으므로 첫 보고서 것을 쓴다. 모두 demo여야 한다.
 */
export function mergeReports(reports) {
  const bad = reports.find((r) => r?.split !== 'demo');
  if (bad) throw new SampleError([`demo 분할만 쓸 수 있다 (CLAUDE.md 절대 규칙 11): 보고서 split=${bad?.split ?? '없음'}`]);
  if (reports.length === 1) return reports[0];
  const fixtures = [...new Set(reports.map((r) => r.fixture))];
  if (fixtures.length > 1) throw new SampleError([`같은 fixture의 보고서만 합칠 수 있다: ${fixtures.join(', ')}`]);
  const models = [...new Set(reports.flatMap((r) => String(r.model ?? '').split(', ').filter(Boolean)))];
  return {
    ...reports[0],
    model: models.join(', '),
    structure: reports.find((r) => r.structure)?.structure,
    results: Object.assign({}, ...reports.map((r) => r.results ?? {})),
  };
}

const summaryOf = (card) => ({ name: card.name, category: card.category, difficulty: card.difficulty, summary: card.summary });
const byPath = (a, b) => (a.path < b.path ? -1 : a.path > b.path ? 1 : 0);

/**
 * 초안을 만든다. 문제가 있으면 SampleError(problems[])를 던진다.
 * @param {object} o
 * @param {object} o.report 러너 보고서 (stage all, 세 수준)
 * @param {object} o.dataset datasets.json 항목 (report.fixture)
 * @param {string[]} o.paths 보여 줄 파일 경로 2~3개 (저장소 기준)
 * @param {(path: string) => string|null} o.readSource 원문 읽기 (없으면 null)
 * @param {{name,category,difficulty,summary}[]} o.catalog 시드 카드
 * @param {string} o.date 생성일 YYYY-MM-DD
 * @returns {{ sample: object, dropped: string[] }}
 */
export function buildSample({ report, dataset, paths, readSource, catalog, date }) {
  if (report?.split !== 'demo' || dataset?.split !== 'demo') {
    throw new SampleError([`demo 분할만 쓸 수 있다 (CLAUDE.md 절대 규칙 11): 보고서 split=${report?.split ?? '없음'}`]);
  }
  const problems = [];
  const dropped = [];
  if (!Array.isArray(paths) || paths.length < 2 || paths.length > 3) problems.push(`보여 줄 파일은 2~3개다: ${paths?.length ?? 0}개`);
  const structure = report.structure;
  if (!structure?.nodes?.length) throw new SampleError([...problems, '보고서에 structure가 없다 (SD-1 AC1 이후 러너로 다시 돌린다)']);

  // 파일 ID: 노드 경로 순서로 1부터
  const nodes = [...structure.nodes].sort(byPath);
  const idOfOld = new Map(nodes.map((n, k) => [n.fileId, k + 1]));
  const idOfPath = new Map(nodes.map((n, k) => [n.path, k + 1]));

  const results = report.results ?? {};
  const levelResult = (level) => results[level.toLowerCase()] ?? null;

  const files = [];
  for (const path of paths ?? []) {
    const id = idOfPath.get(path);
    if (!id) {
      problems.push(`${path}: 선별 파일(structure.nodes)에 없다`);
      continue;
    }
    const content = readSource(path);
    if (content == null) {
      problems.push(`${path}: 원문이 없다 (fetch 먼저)`);
      continue;
    }
    const text = content.replace(/\r\n/g, '\n');
    const node = nodes[id - 1];
    files.push({ id, path, layer: node.layer, headerLines: headerLines(text), content: text });
  }
  files.sort((a, b) => a.id - b.id);

  const levels = {};
  for (const level of LEVELS) {
    const r = levelResult(level);
    if (!r?.overview) {
      problems.push(`${level}: 개요 없음${r?.skipped?.overview || r?.errors?.overview ? ` (${r.skipped?.overview ?? r.errors?.overview})` : ''}`);
      continue;
    }
    const o = r.overview;
    const readingOrder = [];
    for (const step of o.readingOrder ?? []) {
      const id = idOfPath.get(step.path);
      if (id) readingOrder.push({ fileId: id, path: step.path, reason: step.reason });
      else dropped.push(`${level} readingOrder ${step.path}: 선별 파일 아님`);
    }
    const apis = (o.apis ?? []).filter((a) => idOfOld.has(a.fileId)).map((a) => ({ ...a, fileId: idOfOld.get(a.fileId) }));
    const levelFiles = [];
    for (const f of files) {
      const row = (r.files ?? []).find((x) => x.path === f.path);
      if (!row?.role || !row?.explanation) {
        problems.push(`${level}: ${f.path} 설명 없음`);
        continue;
      }
      levelFiles.push({ id: f.id, role: row.role, summary: row.explanation });
    }
    levels[level] = {
      overview: { summary: o.summary, techStack: o.techStack ?? [], layers: o.layers ?? [], readingOrder, apis },
      files: levelFiles,
    };
  }

  const pick = levelResult(PICK_LEVEL) ?? {};
  const cards = new Map((catalog ?? []).map((c) => [c.name, c]));
  const fileOfPath = new Map(files.map((f) => [f.path, f]));
  const items = [];
  for (const c of pick.concepts ?? []) {
    const label = `개념 ${c.name}`;
    if (c.draft || c.conceptId == null) dropped.push(`${label}: 초안 카드`);
    else if (!cards.has(c.name)) dropped.push(`${label}: 시드 카드에 없음`);
    else if (!fileOfPath.has(c.path)) dropped.push(`${label}: 다른 파일 (${c.path ?? '없음'})`);
    else if (!hintInBody(c.lineHint, fileOfPath.get(c.path))) dropped.push(`${label}: 줄 범위 밖 (${c.lineHint ?? '없음'})`);
    else {
      const f = fileOfPath.get(c.path);
      items.push({ concept: summaryOf(cards.get(c.name)), fileId: f.id, filePath: f.path, lineHint: c.lineHint, contextNote: c.contextNote ?? null });
    }
  }
  items.sort((a, b) => a.fileId - b.fileId || (a.concept.name < b.concept.name ? -1 : a.concept.name > b.concept.name ? 1 : 0));
  if (items.length < 2) problems.push(`${PICK_LEVEL}: 보여 줄 파일에 걸린 시드 개념이 2개 미만 (${items.length}개)`);

  const quizCandidates = (pick.quiz ?? []).map((q, k) => ({
    no: k + 1,
    question: q.question,
    choices: q.choices,
    answerIndex: q.answerIndex,
    explanation: q.explanation,
    concept: q.conceptName && cards.has(q.conceptName) ? summaryOf(cards.get(q.conceptName)) : null,
  }));
  if (!quizCandidates.length) problems.push(`${PICK_LEVEL}: 퀴즈 없음`);

  if (problems.length) throw new SampleError(problems);

  const juniorRole = new Map((levelResult(PICK_LEVEL)?.files ?? []).map((x) => [x.path, x.role ?? null]));
  const sample = {
    version: SAMPLE_VERSION,
    source: sourceOf(dataset, report, date),
    projectName: fetchPlan(dataset).path.split('/').pop() || dataset.id,
    files,
    levels,
    concepts: { items, pendingCount: 0 },
    quiz: { ...quizCandidates[0], no: 1 },
    quizCandidates,
    structure: {
      nodes: nodes.map((n, k) => ({ fileId: k + 1, path: n.path, name: n.name, layer: n.layer, role: juniorRole.get(n.path) ?? n.role ?? null })),
      edges: (structure.edges ?? [])
        .filter((e) => idOfOld.has(e.from) && idOfOld.has(e.to))
        .map((e) => ({ from: idOfOld.get(e.from), to: idOfOld.get(e.to), type: e.type, line: e.line }))
        .sort((a, b) => a.from - b.from || a.to - b.to || (a.type < b.type ? -1 : a.type > b.type ? 1 : 0)),
      edgesTruncated: !!structure.edgesTruncated,
      unresolved: (structure.unresolved ?? [])
        .filter((u) => idOfOld.has(u.fileId))
        .map((u) => ({ ...u, fileId: idOfOld.get(u.fileId) })),
      unresolvedTruncated: !!structure.unresolvedTruncated,
    },
  };
  return { sample, dropped };
}

const isText = (v) => typeof v === 'string' && v.trim() !== '';
const isInt = (v) => Number.isInteger(v);

/**
 * 고정한 sample.json 검사. 어긴 곳을 모두 돌려준다 (빈 배열이면 통과).
 * @param {object} sample
 * @param {{ datasets: object, seedNames: Set<string>, notice: string }} ctx
 */
export function checkSample(sample, { datasets, seedNames, notice }) {
  const p = [];
  if (!sample || typeof sample !== 'object') return ['JSON 객체가 아니다'];
  if (sample.version !== SAMPLE_VERSION) p.push(`version은 ${SAMPLE_VERSION}이어야 한다: ${sample.version}`);

  const ds = sample.source?.dataset;
  const entry = ds ? findDataset(datasets, ds) : null;
  if (!entry) p.push(`source.dataset ${ds ?? '없음'}: datasets.json에 없다`);
  else if (entry.split !== 'demo') p.push(`source.dataset ${ds}: split이 demo가 아니다 (${entry.split})`);
  for (const k of ['repo', 'commit', 'url', 'license', 'attribution']) if (!isText(sample.source?.[k])) p.push(`source.${k} 없음`);
  if (ds && !String(notice ?? '').includes(ds)) p.push(`NOTICE에 ${ds} 항목이 없다`);

  const files = Array.isArray(sample.files) ? sample.files : [];
  if (files.length < 2 || files.length > 3) p.push(`files는 2~3개다: ${files.length}개`);
  const fileById = new Map();
  files.forEach((f, k) => {
    const at = `files[${k}]`;
    if (!isInt(f?.id)) p.push(`${at}.id 없음`);
    else if (fileById.has(f.id)) p.push(`${at}.id ${f.id} 중복`);
    else fileById.set(f.id, f);
    if (!isText(f?.path)) p.push(`${at}.path 없음`);
    if (!isText(f?.content)) p.push(`${at}.content 없음`);
    if (!isInt(f?.headerLines) || f.headerLines < 0 || f.headerLines >= lineCount(f?.content)) p.push(`${at}.headerLines가 0 ~ 줄 수-1이 아니다: ${f?.headerLines}`);
  });

  const nodeIds = new Set();
  const nodes = Array.isArray(sample.structure?.nodes) ? sample.structure.nodes : [];
  if (!nodes.length) p.push('structure.nodes 없음');
  nodes.forEach((n, k) => {
    if (!isInt(n?.fileId) || nodeIds.has(n.fileId)) p.push(`structure.nodes[${k}].fileId 없음 또는 중복`);
    else nodeIds.add(n.fileId);
  });
  for (const f of files) {
    const n = nodes.find((x) => x.fileId === f.id);
    if (!n) p.push(`structure.nodes에 files id ${f.id}가 없다`);
    else if (n.path !== f.path) p.push(`structure.nodes id ${f.id}의 path가 files와 다르다`);
  }
  (sample.structure?.edges ?? []).forEach((e, k) => {
    if (!nodeIds.has(e?.from) || !nodeIds.has(e?.to)) p.push(`structure.edges[${k}]의 from·to가 노드 ID가 아니다`);
  });
  for (const k of ['edgesTruncated', 'unresolvedTruncated']) if (typeof sample.structure?.[k] !== 'boolean') p.push(`structure.${k} 없음`);
  if (!Array.isArray(sample.structure?.unresolved)) p.push('structure.unresolved 없음');

  const levelKeys = Object.keys(sample.levels ?? {});
  for (const k of levelKeys) if (!LEVELS.includes(k)) p.push(`levels.${k}: 알 수 없는 수준`);
  for (const level of LEVELS) {
    const l = sample.levels?.[level];
    if (!l) {
      p.push(`levels.${level} 없음`);
      continue;
    }
    if (!isText(l.overview?.summary)) p.push(`levels.${level}.overview.summary 없음`);
    (l.overview?.readingOrder ?? []).forEach((s, k) => {
      if (!nodeIds.has(s?.fileId)) p.push(`levels.${level}.overview.readingOrder[${k}].fileId가 노드 ID가 아니다`);
    });
    const lf = Array.isArray(l.files) ? l.files : [];
    files.forEach((f, k) => {
      const row = lf.find((x) => x?.id === f.id);
      if (!row) p.push(`levels.${level}.files에 id ${f.id} 없음`);
      else {
        if (!isText(row.role)) p.push(`levels.${level}.files[${k}].role 없음`);
        if (!isText(row.summary)) p.push(`levels.${level}.files[${k}].summary 없음`);
      }
    });
  }

  const items = Array.isArray(sample.concepts?.items) ? sample.concepts.items : [];
  if (items.length < 2 || items.length > 3) p.push(`concepts.items는 2~3개다: ${items.length}개`);
  items.forEach((c, k) => {
    const at = `concepts.items[${k}]`;
    const f = fileById.get(c?.fileId);
    if (!f) p.push(`${at}.fileId가 files에 없다: ${c?.fileId}`);
    else {
      if (c.filePath !== f.path) p.push(`${at}.filePath가 files의 path와 다르다`);
      if (!hintInBody(c.lineHint, f)) p.push(`${at}.lineHint가 머리 주석 뒤 줄 범위 밖이다: ${c.lineHint}`);
    }
    if (!seedNames.has(c?.concept?.name)) p.push(`${at}.concept.name이 시드 카드에 없다: ${c?.concept?.name}`);
    for (const key of ['category', 'difficulty', 'summary']) if (!isText(c?.concept?.[key])) p.push(`${at}.concept.${key} 없음`);
  });

  const q = sample.quiz;
  if (!q || typeof q !== 'object') p.push('quiz 없음');
  else {
    if (!isText(q.question)) p.push('quiz.question 없음');
    if (!Array.isArray(q.choices) || q.choices.length !== 4 || !q.choices.every(isText)) p.push('quiz.choices는 글자가 있는 4개다');
    if (!isInt(q.answerIndex) || q.answerIndex < 0 || q.answerIndex > 3) p.push(`quiz.answerIndex는 0~3이다: ${q.answerIndex}`);
    if (!isText(q.explanation)) p.push('quiz.explanation 없음');
    if (q.concept && !seedNames.has(q.concept.name)) p.push(`quiz.concept.name이 시드 카드에 없다: ${q.concept.name}`);
  }
  if ('quizCandidates' in sample) p.push('quizCandidates가 남아 있다 (1문항을 골라 quiz에 두고 지운다)');
  return p;
}
