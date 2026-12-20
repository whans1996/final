// 시드 카드 ①형식 검사 (K-3a AC4~AC6). 심각도: error(CI 실패) · warn(보고서에만, K-3c 플래그 목록 재료)
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { ROOT } from '../common.mjs';
import { CHECKED_LANGS, DIFFICULTIES, EXTRA_SECTIONS, FRONT_KEYS, LEVEL_SECTIONS, OPTIONAL_FRONT_KEYS, SECTIONS, UNCHECKED_LANGS, toRow } from './card.mjs';
// UX-7 AC70: 카드 화면이 그리는 것과 같은 파서로 그림을 검사한다 (순수 ESM 파일)
import { parseDiagram } from '../../../frontend/src/utils/miniDiagram.js';
import { prereqProblems } from './prereq.mjs';

export const SEED_SRC = 'data/seed/concepts';
const SLUG_RE = /^[a-z0-9]+(-[a-z0-9]+)*\.md$/;
const LANGS = new Set([...CHECKED_LANGS, ...UNCHECKED_LANGS]);

/** DB 한도(오류)와 권장 범위(경고). 글자 수는 코드 포인트 기준 (VARCHAR(n)은 문자 수) */
export const LIMITS = {
  nameMax: 100,
  nameWarn: 60,
  summaryMax: 500,
  summaryWarn: [40, 200],
  levelSummaryMax: 300,
  levelBodyMax: 10000,
  referenceMax: 500,
  textMaxBytes: 65535,
  bodyWarn: [150, 2000],
  exampleLinesWarn: 60,
  similarSummary: 0.5,
};

/** 형식 규칙: 카테고리는 BE ConceptCategories.ORDERED(15종, K-1·WP-7b AC37), 출처 호스트는 datasets.json DS-01 */
export function loadRules(root = ROOT) {
  const java = readFileSync(join(root, 'backend/src/main/java/com/vibenote/analysis/concept/ConceptCategories.java'), 'utf8');
  const set = /ORDERED\s*=\s*List\.of\(([^)]*)\)/.exec(java);
  if (!set) throw new Error('ConceptCategories.ORDERED를 읽을 수 없음');
  const categories = new Set([...set[1].matchAll(/"([^"]+)"/g)].map((m) => m[1]));
  const datasets = JSON.parse(readFileSync(join(root, 'data/datasets.json'), 'utf8')).datasets;
  const ds01 = datasets.find((d) => d.id === 'DS-01');
  const hosts = new Set((ds01?.sources ?? []).map((s) => new URL(s.url).host));
  return { src: SEED_SRC, categories, hosts };
}

const len = (s) => [...s].length;
const bytes = (s) => Buffer.byteLength(s ?? '', 'utf8');
/** MySQL utf8mb4_0900_ai_ci에서 같은 값인지 (대소문자·악센트 무시. NO PAD라 공백은 그대로) */
export const aiCiKey = (s) => s.normalize('NFKD').replace(/\p{M}/gu, '').toLowerCase().normalize('NFC');
/** 공백·기호까지 무시한 이름 */
const looseKey = (s) => aiCiKey(s).replace(/[^\p{L}\p{N}]/gu, '');

function trigrams(s) {
  const t = s.replace(/\s+/g, ' ').trim();
  const chars = [...t];
  const set = new Set();
  if (chars.length < 3) set.add(t);
  for (let i = 0; i + 3 <= chars.length; i++) set.add(chars.slice(i, i + 3).join(''));
  return set;
}
export function jaccard(a, b) {
  let inter = 0;
  for (const x of a) if (b.has(x)) inter++;
  const union = a.size + b.size - inter;
  return union ? inter / union : 0;
}

/**
 * AI를 주어로 한 빈도 주장 (K-3d AC3, #333): 같은 문장·같은 줄 안에서 AI 뒤 120자 이내.
 * CONSTRAINT·EMAIL처럼 영어 단어 속 AI는 보지 않는다. 인라인 코드 안 마침표는 hasFrequencyClaim이 지운 뒤 본다
 */
export const FREQUENCY_CLAIM = /(?<![A-Za-z])AI(?![A-Za-z])[^.\n]{0,120}(흔하|흔한|흔히|자주|습관)/;

/** 빈도 낱말만 (AI가 소제목에 있을 때 그 아래 본문에서 찾는다) */
const FREQUENCY_WORD = /흔하|흔한|흔히|자주|습관/;

/** AI가 든 소제목(`## AI 코드에서 보이는 모습`) 줄. 영어 단어 속 AI는 보지 않는다 */
const AI_HEADING = /^#{2,6}[^\n]*(?<![A-Za-z])AI(?![A-Za-z])/;

/**
 * 인라인 코드(`findById(...)`) 안 마침표를 문장 경계로 보지 않고 FREQUENCY_CLAIM을 검사한다 (#333).
 * AI가 소제목에 있으면 그 아래 다음 소제목 전까지의 본문은 주어가 AI인 셈이라 빈도 낱말만 본다 (#333 리뷰)
 */
export function hasFrequencyClaim(text) {
  const plain = text.replace(/`[^`\n]*`/g, (code) => code.replaceAll('.', ' '));
  if (FREQUENCY_CLAIM.test(plain)) return true;
  return plain
    .split(/^(?=#{2,6} )/m)
    .some((part) => AI_HEADING.test(part) && FREQUENCY_WORD.test(part.slice(part.indexOf('\n') + 1)));
}

/** ④ 원문 인용 (WP-7 AC35, R22): 코드 밖에서 라틴 문자 단어가 이만큼 이어지면 원문 문장을 옮긴 것으로 본다 */
export const QUOTE_RUN_WORDS = 8;
/**
 * 인라인 코드 안의 영어 구절: 소문자 기능어가 든 3단어 이상 (예: `store or transfer data`). SQL 키워드(대문자)는 걸리지 않고,
 * TS·JS 문법에 쓰는 is·as·in·of·on은 기능어로 보지 않는다 (`pet is Fish`, `x as T`, `item in items`). 오류 메시지 원문은 코드 블록에 둔다
 */
const STOPWORDS = new Set(['the', 'to', 'or', 'and', 'are', 'a', 'an', 'that', 'which', 'for', 'with', 'be', 'can', 'this', 'it', 'from', 'when', 'not', 'should', 'does']);
const PHRASE_WORD = /^[A-Za-z][A-Za-z'-]*[,.]?$/;

/** 인라인 코드 내용이 영어 문장 구절인가 */
export function isEnglishPhrase(code) {
  const words = code.trim().split(/\s+/);
  if (words.length < 3 || !words.every((w) => PHRASE_WORD.test(w))) return false;
  return words.some((w) => STOPWORDS.has(w.replace(/[,.]$/, '')));
}

/**
 * 원문 인용 의심 목록 (코드 블록은 보지 않는다). ① 코드 밖 라틴 단어 QUOTE_RUN_WORDS개 이상 연속 ② 인라인 코드 속 영어 구절
 * @returns {string[]} 걸린 구절
 */
export function findQuotes(text) {
  const out = [];
  const noBlocks = text.replace(/```[\s\S]*?```/g, ' ');
  for (const m of noBlocks.matchAll(/`([^`\n]+)`/g)) if (isEnglishPhrase(m[1])) out.push(m[1].trim());
  const prose = noBlocks.replace(/`[^`\n]*`/g, ' · ');
  const run = new RegExp(`(?:[A-Za-z][A-Za-z'-]*[,.;:]?\\s+){${QUOTE_RUN_WORDS - 1},}[A-Za-z][A-Za-z'-]*`, 'g');
  for (const m of prose.matchAll(run)) out.push(m[0].trim());
  return out;
}

function checkCard(card, rules, add) {
  const err = (item, message) => add('error', item, message);
  const warn = (item, message) => add('warn', item, message);
  for (const p of card.problems) err(p.item, p.message);

  // 경로: <src>/<category>/<slug>.md
  const prefix = `${rules.src}/`;
  const rel = card.file.startsWith(prefix) ? card.file.slice(prefix.length) : null;
  const parts = rel ? rel.split('/') : [];
  if (parts.length !== 2) err('path', `경로가 ${rules.src}/<category>/<slug>.md 형식이 아님`);
  else if (!SLUG_RE.test(parts[1])) err('path', `파일 이름 "${parts[1]}"이 영문 소문자 kebab(.md)이 아님`);
  const folder = parts.length >= 2 ? parts[0] : null;

  const f = card.front;
  for (const k of FRONT_KEYS) if (!Object.hasOwn(f, k)) err(k, `frontmatter에 ${k}가 없음`);
  const keys = [...FRONT_KEYS, ...OPTIONAL_FRONT_KEYS];
  for (const k of Object.keys(f)) if (!keys.includes(k)) err(k, `모르는 frontmatter 키 (허용: ${keys.join('·')})`);
  for (const s of SECTIONS) if (!Object.hasOwn(card.sections, s)) err(s, `## ${s} 섹션이 없음`);
  const allowed = [...SECTIONS, ...Object.keys(LEVEL_SECTIONS), ...Object.keys(EXTRA_SECTIONS)];
  for (const s of Object.keys(card.sections)) if (!allowed.includes(s)) err(s, `모르는 섹션 ## ${s} (허용: ${allowed.join('·')})`);

  const r = toRow(card);
  if (Object.hasOwn(f, 'category')) {
    if (!rules.categories.has(r.category)) err('category', `"${r.category}"는 허용 카테고리가 아님 (ConceptCategories.ALL: ${[...rules.categories].join('·')})`);
    else if (folder && folder !== r.category) err('category', `category "${r.category}"와 폴더 "${folder}"가 다름`);
  }
  if (Object.hasOwn(f, 'difficulty') && !DIFFICULTIES.includes(r.difficulty)) err('difficulty', `"${r.difficulty}"는 난이도가 아님 (${DIFFICULTIES.join('·')})`);

  if (Object.hasOwn(f, 'name')) {
    if (!r.name.trim()) err('name', 'name이 비어 있음');
    else if (len(r.name) > LIMITS.nameMax) err('name', `name ${len(r.name)}자 > ${LIMITS.nameMax}자 (DB 한도)`);
    else if (len(r.name) > LIMITS.nameWarn) warn('name', `name ${len(r.name)}자 > 권장 ${LIMITS.nameWarn}자`);
  }
  if (Object.hasOwn(card.sections, 'summary')) {
    const n = len(r.summary);
    const [lo, hi] = LIMITS.summaryWarn;
    if (!r.summary.trim()) err('summary', 'summary가 비어 있음');
    else if (n > LIMITS.summaryMax) err('summary', `summary ${n}자 > ${LIMITS.summaryMax}자 (DB 한도)`);
    else if (n < lo || n > hi) warn('summary', `summary ${n}자, 권장 ${lo}~${hi}자 밖`);
  }
  if (Object.hasOwn(card.sections, 'body')) {
    const n = len(r.body);
    const [lo, hi] = LIMITS.bodyWarn;
    if (!r.body.trim()) err('body', 'body가 비어 있음');
    else if (bytes(r.body) > LIMITS.textMaxBytes) err('body', `body ${bytes(r.body)}바이트 > ${LIMITS.textMaxBytes}바이트 (DB 한도 TEXT)`);
    else if (n < lo || n > hi) warn('body', `body ${n}자, 권장 ${lo}~${hi}자 밖`);
  }
  // 수준별 절 6칸 (K-3c AC8): 시드는 모두 채운다. 빠지면 경고 한 줄로 알린다 (공통 summary·body는 그대로 둔다)
  const missingLevels = Object.keys(LEVEL_SECTIONS).filter((s) => !Object.hasOwn(card.sections, s));
  if (missingLevels.length) warn('level', `① 수준별 절 없음: ${missingLevels.join(', ')}`);
  // 근거 없는 빈도 주장 (K-3d AC3, SF-1 부록 C 작성 지침 1유형): "AI 코드에 흔하다"처럼 AI를 주어로 빈도를 말하면 절마다 경고.
  // "자주 쓰인다"처럼 AI와 상관없는 사용 빈도 표현은 잡지 않는다. 예제 코드는 보지 않는다
  for (const [section, text] of Object.entries(card.sections)) {
    if (section === 'example') continue;
    if (hasFrequencyClaim(text)) warn('frequency', `① 빈도 주장: ${section}`);
    // ④ 원문 인용 (WP-7 AC35, R22): 출처 문장을 옮기거나 영어 구절을 인용하지 않는다 (라이선스 "링크만")
    for (const q of findQuotes(text)) err('quote', `④ 원문 인용 의심 (${section}): "${q.length > 60 ? `${q.slice(0, 59)}…` : q}" → 자기 말로 다시 쓴다`);
  }
  // 수준별 선택 절 (K-1 AC13): 쓰면 비어 있지 않아야 하고 DB 한도(요약 VARCHAR(300), 본문은 관리자 API와 같은 10,000자) 안이어야 한다
  for (const [section, column] of Object.entries(LEVEL_SECTIONS)) {
    if (!Object.hasOwn(card.sections, section)) continue;
    const v = r[column];
    const max = column.startsWith('summary') ? LIMITS.levelSummaryMax : LIMITS.levelBodyMax;
    if (v == null || !v.trim()) err(section, `## ${section} 절이 비어 있음 (쓰지 않을 거면 절을 지운다)`);
    else if (len(v) > max) err(section, `${section} ${len(v)}자 > ${max}자`);
  }
  // UX-7 AC70: 그림·실무·면접 선택 절. 쓰면 비어 있지 않아야 하고, 그림은 펜스 없는 Mermaid 원문이며 첫 줄이 허용 종류다
  for (const [section, column] of Object.entries(EXTRA_SECTIONS)) {
    if (!Object.hasOwn(card.sections, section)) continue;
    const v = r[column];
    if (v == null || !v.trim()) err(section, `## ${section} 절이 비어 있음 (쓰지 않을 거면 절을 지운다)`);
    else if (bytes(v) > LIMITS.textMaxBytes) err(section, `${section} ${bytes(v)}바이트 > ${LIMITS.textMaxBytes}바이트 (DB 한도 TEXT)`);
  }
  if (r.diagram) {
    if (r.diagram.trim().startsWith('```')) err('diagram', '## diagram 절은 펜스(```) 없이 Mermaid 원문만 쓴다');
    else {
      const parsed = parseDiagram(r.diagram);
      if (parsed.error) err('diagram', `그림을 읽을 수 없음: ${parsed.error}`);
    }
  }
  if (Object.hasOwn(card.sections, 'example')) {
    if (!card.blocks.length || !r.example_code.trim()) err('example', '예제 코드 블록이 없거나 비어 있음');
    for (const b of card.blocks) {
      if (!b.lang) err('example', `${b.line}번 줄 코드 블록에 언어 태그가 없음`);
      else if (!LANGS.has(b.lang)) err('example', `${b.line}번 줄 언어 태그 "${b.lang}"는 허용 목록 밖 (${[...LANGS].join(' ')})`);
    }
    if (card.outside.length) err('example', `example 섹션의 코드 블록 밖에 텍스트가 있음 (${card.outside.join(', ')}번 줄, DB에 들어가지 않는다)`);
    if (bytes(r.example_code) > LIMITS.textMaxBytes) err('example', `예제 ${bytes(r.example_code)}바이트 > ${LIMITS.textMaxBytes}바이트 (DB 한도 TEXT)`);
    const lines = r.example_code ? r.example_code.split('\n').length : 0;
    if (lines > LIMITS.exampleLinesWarn) warn('example', `예제 ${lines}줄 > 권장 ${LIMITS.exampleLinesWarn}줄`);
  }
  if (Object.hasOwn(f, 'reference')) {
    let url = null;
    try {
      url = new URL(r.reference_url);
    } catch {
      url = null;
    }
    if (len(r.reference_url) > LIMITS.referenceMax) err('reference', `reference ${len(r.reference_url)}자 > ${LIMITS.referenceMax}자 (DB 한도)`);
    else if (!url || url.protocol !== 'https:') err('reference', `reference "${r.reference_url}"가 https:// 주소가 아님`);
    else if (!rules.hosts.has(url.host)) err('reference', `reference 호스트 ${url.host}는 DS-01 출처가 아님 (data/datasets.json)`);
  }
}

/**
 * 카드 전체의 ①형식 검사. file은 저장소 기준 상대 경로여야 한다 (rules.src 아래).
 * @returns {{file, stage: '①', severity: 'error'|'warn', item, message}[]} 파일 경로순
 */
export function checkFormat(cards, rules) {
  const out = [];
  const adder = (file) => (severity, item, message) => out.push({ file, stage: '①', severity, item, message });
  for (const card of cards) checkCard(card, rules, adder(card.file));

  // 선수 개념 (WP-7 AC12): 없는 이름·자기 자신·순환
  for (const p of prereqProblems(cards)) adder(p.file)('error', 'prereq', p.message);

  // 이름 충돌: 콜레이션상 같으면 한 INSERT 안에서 앞 행이 조용히 덮어써진다 (AC5)
  const named = cards.map((c) => ({ c, name: toRow(c).name })).filter((x) => x.name.trim());
  for (let i = 0; i < named.length; i++) {
    for (let j = i + 1; j < named.length; j++) {
      const a = named[i];
      const b = named[j];
      if (aiCiKey(a.name) === aiCiKey(b.name)) {
        adder(a.c.file)('error', 'name', `이름 "${a.name}"이 ${b.c.file}의 "${b.name}"과 DB에서 같은 값 (대소문자·악센트 무시)`);
        adder(b.c.file)('error', 'name', `이름 "${b.name}"이 ${a.c.file}의 "${a.name}"과 DB에서 같은 값 (대소문자·악센트 무시)`);
      } else if (looseKey(a.name) && looseKey(a.name) === looseKey(b.name)) {
        adder(a.c.file)('warn', 'name', `이름 "${a.name}"이 ${b.c.file}의 "${b.name}"과 공백·기호만 다름`);
        adder(b.c.file)('warn', 'name', `이름 "${b.name}"이 ${a.c.file}의 "${a.name}"과 공백·기호만 다름`);
      }
    }
  }

  // 비슷한 요약 (AC6): 쌍마다 한 번, 앞 파일에 남긴다
  const grams = cards.map((c) => ({ c, g: trigrams(toRow(c).summary) })).filter((x) => toRow(x.c).summary.trim());
  for (let i = 0; i < grams.length; i++) {
    for (let j = i + 1; j < grams.length; j++) {
      const score = jaccard(grams[i].g, grams[j].g);
      if (score >= LIMITS.similarSummary) {
        adder(grams[i].c.file)('warn', 'summary', `요약이 ${grams[j].c.file}과 비슷함 (문자 3-gram Jaccard ${score.toFixed(2)})`);
      }
    }
  }

  return out.sort((a, b) => (a.file < b.file ? -1 : a.file > b.file ? 1 : 0));
}
