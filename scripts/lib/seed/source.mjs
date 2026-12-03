// 시드 카드 검수 ③출처 대조 결과 읽기 (K-3b AC10·AC11). 판정은 BE 수동 러너(./gradlew seedSource, GMS)가 하고
// data/seed/source-check.json에 남긴다. 여기서는 LLM·네트워크 없이 그 결과를 카드와 맞춰 경고·플래그 목록만 만든다 (오류는 내지 않음).
import { createHash } from 'node:crypto';
import { existsSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

/** 판정 대상 절. 카드 해시도 이 순서다 (BE SeedCard.JUDGED_SECTIONS와 같아야 한다) */
export const JUDGED_SECTIONS = ['summary', 'body', 'summary-beginner', 'summary-junior', 'summary-senior', 'body-beginner', 'body-junior', 'body-senior'];

/** BE SourceCheckStore.cardHash와 같은 값: `## <절>\n<내용>\n`을 이어 붙인 UTF-8의 SHA-256 앞 16자리 */
export function cardHash(card) {
  let s = '';
  for (const name of JUDGED_SECTIONS) {
    if (Object.hasOwn(card.sections, name)) s += `## ${name}\n${card.sections[name]}\n`;
  }
  return createHash('sha256').update(s, 'utf8').digest('hex').slice(0, 16);
}

/** 카드 파일 경로 → source-check.json 키 (`<category>/<slug>`) */
export const cardKey = (file) => file.split('/').slice(-2).join('/').replace(/\.md$/, '');

export const RUN_HINT = 'LLM_PROVIDER=gms ./gradlew seedSource (backend, 사람 요청 시만)';
/** 판정 방식 버전. BE SourceJudge.PROMPT_VERSION과 같아야 한다 (seed-check.test.mjs K3c_AC3). 다르면 판정 낡음이다 */
export const PROMPT_VERSION = 'seed-source-v3';
/** 추출 본문이 이보다 짧으면 개요 페이지일 수 있다고 알린다 (K-3c AC4) */
export const SHORT_PAGE_CHARS = 3000;
/** 카드의 ADVICE 문장 비율이 이 이상이면 따로 보인다 (K-3c spec 9절 위험 ② ADVICE 남용) */
export const ADVICE_HEAVY = 0.5;
export const VERDICTS = ['SUPPORTED', 'CONTRADICTED', 'NOT_FOUND', 'ADVICE'];
const EXCERPT = 400;

/** 결과 파일. 없으면 null, 읽을 수 없으면(병합 충돌 표시 등) 예외 — 호출부가 경고로 바꾼다 */
export function readStore(file) {
  if (!existsSync(file)) return null;
  const store = JSON.parse(readFileSync(file, 'utf8'));
  if (!store || typeof store !== 'object' || typeof store.cards !== 'object') throw new Error('cards 객체 없음');
  return store;
}

/**
 * 판정에 쓴 단락 캐시(.harness). 단락 고르기·번호는 페이지·판정 방식·카드 문장·reference(URL 조각)에 따르므로, 넷이 모두 판정 때와
 * 같을 때만 발췌로 쓴다 (-Pjudge=none이 다른 입력으로 캐시를 덮어쓴 뒤 카드를 되돌린 경우 등, Codex 리뷰)
 */
function readPassages(pagesDir, key, entry) {
  const file = join(pagesDir, `${key}.json`);
  if (!entry.pageHash || !existsSync(file)) return null;
  try {
    const p = JSON.parse(readFileSync(file, 'utf8'));
    if (
      p.pageHash !== entry.pageHash ||
      p.promptVersion !== entry.promptVersion ||
      p.cardHash !== entry.cardHash ||
      p.reference !== entry.reference
    )
      return null;
    return new Map((p.passages ?? []).map((x) => [x.no, x.text]));
  } catch {
    return null;
  }
}

/**
 * @param cards parseCard 결과 (file은 ROOT 기준 경로)
 * @param store source-check.json 내용 (없으면 null)
 * @returns {{issues, flags, totals, adviceHeavy}} issues는 모두 경고(stage ③). flags는 보고서 "③ 플래그 목록" 재료.
 *   totals.verdicts는 지금 판정(카드·reference·판정 방식이 같은 결과)의 문장 판정 분포, adviceHeavy는 ADVICE 비율 50% 이상 카드
 */
export function checkSource(cards, store, pagesDir) {
  const issues = [];
  const flags = [];
  const totals = { judged: 0, flagged: 0, stale: 0, missing: 0, saved: 0, verdicts: Object.fromEntries(VERDICTS.map((v) => [v, 0])) };
  const adviceHeavy = [];
  // 결과 파일 자체가 없으면(첫 판정 전) 카드마다 경고하지 않고 호출부가 "건너뜀" 한 줄로 알린다
  if (!store) return { issues, flags, adviceHeavy, totals: { ...totals, missing: cards.length }, absent: true };
  const entries = store.cards ?? {};
  const warn = (file, item, message) => issues.push({ file, stage: '③', severity: 'warn', item, message });

  for (const card of cards) {
    const key = cardKey(card.file);
    const e = entries[key];
    const reference = card.front.reference ?? '';
    if (!e) {
      totals.missing++;
      warn(card.file, 'source', `③ 판정 없음 → ${RUN_HINT}`);
      continue;
    }
    // 마지막으로 받은 본문 길이 (K-3c AC4). open은 -Pjudge=none 때도 지금 reference로 갱신되므로 reference가 바뀐 결과·열림만 확인한 결과도 본다
    // (AC5: reference를 바꾸고 -Pjudge=none으로 받은 뒤 이 경고가 없어지는지 확인한다). chars가 없는 옛 결과는 알리지 않는다
    if (e.open?.ok && typeof e.open.chars === 'number' && e.open.chars < SHORT_PAGE_CHARS) {
      warn(card.file, 'source', `③ 본문 짧음 (${e.open.chars}자, 개요 페이지일 수 있음)`);
    }
    // reference를 먼저 본다: 고친 reference로 다시 돌리기 전까지 옛 주소의 열림 실패·판정을 보여 주지 않게
    if (e.reference !== reference) {
      totals.stale++;
      warn(card.file, 'source', `③ 판정 낡음 (판정 뒤 reference가 바뀜) → ${RUN_HINT}`);
      continue;
    }
    // 403이라 사람이 저장한 페이지로 연 카드 (K-3d AC5, #280)
    const saved = e.open?.via === 'saved';
    if (saved) totals.saved++;
    if (e.open && !e.open.ok) {
      totals.flagged++;
      warn(card.file, 'source', `③ 플래그: ${(e.flagReasons ?? []).join(', ') || `열리지 않음: ${e.open.note}`}`);
      flags.push({ file: card.file, key, reference, reasons: e.flagReasons ?? [], sentences: [] });
      continue;
    }
    if (!e.cardHash) {
      totals.missing++;
      warn(card.file, 'source', `③ 판정 없음 (열림만 확인함) → ${RUN_HINT}`);
      continue;
    }
    if (e.cardHash !== cardHash(card)) {
      totals.stale++;
      warn(card.file, 'source', `③ 판정 낡음 (판정 뒤 카드 문장이 바뀜) → ${RUN_HINT}`);
      continue;
    }
    // 판정 방식이 바뀐 결과(K-3c AC3: v1은 ADVICE 없이 판정했다)는 BE 러너가 모두 다시 판정한다
    if (e.promptVersion !== PROMPT_VERSION) {
      totals.stale++;
      warn(card.file, 'source', `③ 판정 낡음 (판정 방식이 바뀜: ${e.promptVersion} → ${PROMPT_VERSION}) → ${RUN_HINT}`);
      continue;
    }
    totals.judged++;
    const sentences = e.sentences ?? [];
    for (const s of sentences) if (Object.hasOwn(totals.verdicts, s.verdict)) totals.verdicts[s.verdict]++;
    const advice = sentences.filter((s) => s.verdict === 'ADVICE').length;
    if (sentences.length && advice / sentences.length >= ADVICE_HEAVY) adviceHeavy.push({ key, advice, total: sentences.length, flag: !!e.flag });
    if (e.open?.note) warn(card.file, 'source', `③ ${e.open.note}`);
    if (!e.flag) continue;
    totals.flagged++;
    warn(card.file, 'source', `③ 플래그: ${(e.flagReasons ?? []).join(', ')}`);
    const passages = readPassages(pagesDir, key, e);
    flags.push({
      file: card.file,
      key,
      reference,
      saved,
      reasons: e.flagReasons ?? [],
      hasExcerpts: !!passages,
      // 근거 있음·조언(ADVICE)은 고칠 문장이 아니라 목록에 넣지 않는다 (조언 남용은 "③ ADVICE 50% 이상" 절이 따로 보인다)
      sentences: sentences
        .filter((s) => s.verdict === 'CONTRADICTED' || s.verdict === 'NOT_FOUND')
        .map((s) => ({
          ...s,
          excerpts: passages ? s.passages.map((no) => ({ no, text: clip(passages.get(no)) })).filter((x) => x.text) : [],
        })),
    });
  }
  return { issues, flags, totals, adviceHeavy };
}

const clip = (t) => (t == null ? null : t.length > EXCERPT ? `${t.slice(0, EXCERPT)}…` : t);

const VERDICT = { CONTRADICTED: '어긋남', NOT_FOUND: '근거 없음', SUPPORTED: '근거 있음', ADVICE: '조언(ADVICE)' };

/** 문장 판정 분포 한 줄 (요약·보고서) */
export const verdictLine = (v) => `문장: ${['SUPPORTED', 'CONTRADICTED', 'NOT_FOUND', 'ADVICE'].map((k) => `${VERDICT[k]} ${v[k] ?? 0}`).join(' · ')}`;

/** 보고서 "③ ADVICE 50% 이상" 절 (위험 ②: 근거 없는 사실 문장을 ADVICE로 돌렸는지 B가 이해도 표본과 함께 본다) */
export function renderAdviceHeavy(list) {
  if (!list.length) return ['없음'];
  return ['| 카드 | ADVICE/문장 | 플래그 |', '|---|---|---|', ...list.map((a) => `| ${a.key} | ${a.advice}/${a.total} | ${a.flag ? '🚩' : ''} |`)];
}
const cell = (s) => String(s ?? '').replace(/\|/g, '\\|').replace(/\n/g, ' ');

/** 보고서 "③ 플래그 목록" 절 (④ 사람 검수용) */
export function renderFlags(flags) {
  if (!flags.length) return ['없음'];
  const out = [];
  for (const f of flags) {
    out.push(`### ${f.key}${f.saved ? ' (저장본)' : ''}`, '', `- reference: ${f.reference}`, `- 이유: ${f.reasons.join(', ')}`);
    if (f.sentences.length && !f.hasExcerpts) {
      out.push('- 근거 발췌 없음: `cd backend && ./gradlew seedSource -Pjudge=none -Pcard=' + f.key + '`로 페이지를 받으면 발췌가 붙음 (LLM 안 씀)');
    }
    out.push('');
    if (f.sentences.length) {
      out.push('| 절 | 문장 | 판정 | 이유 | 단락 |', '|---|---|---|---|---|');
      for (const s of f.sentences) {
        out.push(`| ${s.section} | ${cell(s.text)} | ${VERDICT[s.verdict] ?? s.verdict} | ${cell(s.reason)} | ${s.passages.join(', ')} |`);
      }
      out.push('');
      // 여러 문장이 같은 단락을 가리키면 발췌는 한 번만
      const excerpts = new Map();
      for (const s of f.sentences) for (const x of s.excerpts) excerpts.set(x.no, x.text);
      for (const [no, text] of [...excerpts].sort((a, b) => a[0] - b[0])) out.push(`> [${no}] ${cell(text)}`, '');
    }
  }
  return out;
}
