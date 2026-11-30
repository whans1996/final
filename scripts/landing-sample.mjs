#!/usr/bin/env node
// 랜딩 샘플 분석 데이터 (SD-1, docs/specs/SD-1-landing-sample.md)
//   node scripts/landing-sample.mjs fetch [--dataset DS-02-04]
//     → .harness/landing/<id>/ (원문) + .harness/prompt-eval/repos/<id>.zip (러너 fixture). LLM 없음
//   (사람 요청 → prompt-evaluator) cd backend && LLM_PROVIDER=gms ./gradlew promptEval -Pstage=all -Plevel=all -Pflows=0 -Pfixture=.harness/prompt-eval/repos/DS-02-04.zip
//   node scripts/landing-sample.mjs build --report <보고서> [--report <다시 돌린 수준 보고서>] --files <경로,경로[,경로]> [--out .harness/landing/sample.draft.json] [--src <원문 폴더>] [--date YYYY-MM-DD]
//   node scripts/landing-sample.mjs check [frontend/src/views/landing/sample.json]
// 실패하면 exit 1. demo 분할이 아니면 쓰지 않는다 (CLAUDE.md 절대 규칙 11).
import { spawnSync } from 'node:child_process';
import { cpSync, existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { ROOT, isWin } from './lib/common.mjs';
import { SAMPLE_PATH, SampleError, buildSample, checkSample, fetchPlan, findDataset, mergeReports } from './lib/landing-sample.mjs';
import { readCards, toRow } from './lib/seed/card.mjs';

const DATASETS = join(ROOT, 'data', 'datasets.json');
const SEED_DIR = join(ROOT, 'data', 'seed', 'concepts');
const NOTICE = join(ROOT, 'NOTICE');
const LANDING_DIR = join(ROOT, '.harness', 'landing');
const REPOS_DIR = join(ROOT, '.harness', 'prompt-eval', 'repos');

function option(args, name, fallback = null) {
  const k = args.indexOf(`--${name}`);
  return k >= 0 && args[k + 1] !== undefined ? args[k + 1] : fallback;
}

const readJson = (file) => JSON.parse(readFileSync(file, 'utf8'));
const catalog = () => readCards(SEED_DIR).map(toRow);
const todayKst = () => new Date(Date.now() + 9 * 3600_000).toISOString().slice(0, 10);

/** Windows의 Git Bash PATH에는 GNU tar가 먼저 있어 C: 경로를 원격 호스트로 읽는다. 시스템 bsdtar를 쓴다 (zip도 만든다) */
const TAR = isWin ? join(process.env.SystemRoot || 'C:\\Windows', 'System32', 'tar.exe') : 'tar';

function run(cmd, args, opts = {}) {
  const r = spawnSync(cmd, args, { stdio: ['ignore', 'pipe', 'pipe'], encoding: 'utf8', ...opts });
  if (r.status !== 0) throw new Error(`${cmd} ${args.join(' ')} 실패: ${(r.stderr || r.error?.message || '').trim()}`);
}

async function fetchCmd(args) {
  const id = option(args, 'dataset', 'DS-02-04');
  const dataset = findDataset(readJson(DATASETS), id);
  if (!dataset) throw new SampleError([`${id}: datasets.json에 없다`]);
  if (dataset.split !== 'demo') throw new SampleError([`demo 분할만 쓸 수 있다 (CLAUDE.md 절대 규칙 11): ${id} split=${dataset.split}`]);
  const plan = fetchPlan(dataset);
  const tmp = mkdtempSync(join(tmpdir(), 'landing-sample-'));
  try {
    console.log(`⬇️  ${plan.tarUrl}`);
    const res = await fetch(plan.tarUrl);
    if (!res.ok) throw new Error(`내려받기 실패: HTTP ${res.status}`);
    const tar = join(tmp, 'src.tar.gz');
    writeFileSync(tar, Buffer.from(await res.arrayBuffer()));
    const out = join(tmp, 'x');
    mkdirSync(out);
    // 하위 폴더만 푼다. 저장소 다른 곳의 비ASCII 경로(예: 일본어 테스트 패키지)는 Windows bsdtar가 풀지 못한다
    run(TAR, ['-xzf', tar, '-C', out, plan.prefix.replace(/\/$/, '')]);
    const from = join(out, plan.prefix);
    if (!existsSync(from)) throw new Error(`tarball에 ${plan.prefix}가 없다`);
    const dest = join(LANDING_DIR, plan.folder);
    rmSync(dest, { recursive: true, force: true });
    mkdirSync(LANDING_DIR, { recursive: true });
    cpSync(from, dest, { recursive: true });
    mkdirSync(REPOS_DIR, { recursive: true });
    const zip = join(REPOS_DIR, plan.zipName);
    rmSync(zip, { force: true });
    // 맨 위 폴더 하나를 둔다 (GitHub ZIP과 같은 모양, ZipArchiveReader가 공통 폴더를 벗긴다)
    if (process.platform === 'linux') run('zip', ['-qr', zip, plan.folder], { cwd: LANDING_DIR });
    else run(TAR, ['-a', '-cf', zip, '-C', LANDING_DIR, plan.folder]);
    console.log(`✅ 원문 ${dest}\n✅ ZIP ${zip}`);
    console.log(`다음 (사람 요청 → prompt-evaluator): cd backend && LLM_PROVIDER=gms ./gradlew promptEval -Pstage=all -Plevel=all -Pflows=0 -Pfixture=.harness/prompt-eval/repos/${plan.zipName}`);
  } finally {
    rmSync(tmp, { recursive: true, force: true });
  }
}

function buildCmd(args) {
  const reportFile = option(args, 'report');
  const filesArg = option(args, 'files');
  if (!reportFile || !filesArg) throw new SampleError(['사용법: build --report <보고서> --files <경로,경로[,경로]> [--out <파일>] [--src <폴더>] [--date YYYY-MM-DD]']);
  // --report를 여러 번 주면 뒤 보고서의 수준이 앞 것을 덮는다 (한 수준만 다시 돌린 경우)
  const reportFiles = args.flatMap((a, k) => (a === '--report' && args[k + 1] ? [args[k + 1]] : []));
  const report = mergeReports(reportFiles.map((f) => readJson(resolve(f))));
  const dataset = findDataset(readJson(DATASETS), report.fixture);
  if (!dataset) throw new SampleError([`${report.fixture}: datasets.json에 없다`]);
  const src = resolve(option(args, 'src', join(LANDING_DIR, report.fixture)));
  const out = resolve(option(args, 'out', join(LANDING_DIR, 'sample.draft.json')));
  const { sample, dropped } = buildSample({
    report,
    dataset,
    paths: filesArg.split(',').map((s) => s.trim()).filter(Boolean),
    readSource: (path) => {
      const f = join(src, path);
      return existsSync(f) ? readFileSync(f, 'utf8') : null;
    },
    catalog: catalog(),
    date: option(args, 'date', todayKst()),
  });
  mkdirSync(dirname(out), { recursive: true });
  writeFileSync(out, `${JSON.stringify(sample, null, 2)}\n`);
  for (const d of dropped) console.log(`ℹ️  버림: ${d}`);
  console.log(`✅ 초안 ${out} (개념 후보 ${sample.concepts.items.length}개, 퀴즈 후보 ${sample.quizCandidates.length}개)`);
  console.log(`다음: 다듬기(개념 2~3개·퀴즈 1문항 고르고 quizCandidates 지우기, source.generatedBy.curated=true) → ${SAMPLE_PATH} → (cd frontend && npx prettier --write src/views/landing/sample.json) → check`);
}

function checkCmd(args) {
  const file = resolve(ROOT, args.find((a) => !a.startsWith('--')) ?? SAMPLE_PATH);
  if (!existsSync(file)) throw new SampleError([`${file}: 없다`]);
  const problems = checkSample(readJson(file), {
    datasets: readJson(DATASETS),
    seedNames: new Set(catalog().map((c) => c.name)),
    notice: existsSync(NOTICE) ? readFileSync(NOTICE, 'utf8') : '',
  });
  if (problems.length) throw new SampleError(problems);
  console.log(`✅ ${file} 형식 통과`);
}

const [cmd, ...rest] = process.argv.slice(2);
const commands = { fetch: fetchCmd, build: buildCmd, check: checkCmd };
try {
  if (!commands[cmd]) throw new SampleError(['사용법: node scripts/landing-sample.mjs fetch|build|check (docs/specs/SD-1-landing-sample.md)']);
  await commands[cmd](rest);
} catch (e) {
  if (e instanceof SampleError) for (const line of e.problems) console.error(`❌ ${line}`);
  else console.error(`❌ ${e.message}`);
  process.exit(1);
}
