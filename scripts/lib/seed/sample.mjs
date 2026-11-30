// 시드 카드 이해도 표본 (K-3c AC12). SF-1(B)이 "주니어가 읽고 이해되나"를 볼 카드를 카테고리마다 결정적으로 고른다.
// 카드 경로(<category>/<slug>)의 SHA-256 오름차순이라 두 PC에서 같은 목록이 나온다 (랜덤·파일 순서에 따르지 않음).
import { createHash } from 'node:crypto';
import { CATEGORY_ORDER } from './card.mjs';
import { cardKey } from './source.mjs';

/** 카테고리 장수 n → 표본 장수: max(3, ceil(n × 20%)), 단 n을 넘지 않는다 (ceil(n/5)는 실수 곱셈 오차가 없다) */
export const sampleSize = (n) => Math.min(n, Math.max(3, Math.ceil(n / 5)));

const sha = (s) => createHash('sha256').update(s, 'utf8').digest('hex');
const rank = (c) => {
  const i = CATEGORY_ORDER.indexOf(c);
  return i < 0 ? CATEGORY_ORDER.length : i;
};

/**
 * @param cards parseCard 결과 (file·front)
 * @param flaggedKeys ③ 플래그 카드 경로 집합
 * @returns {{key, category, name, difficulty, flagged}[]} 카테고리는 CATEGORY_ORDER 순(목록 밖은 그 뒤 이름순), 안에서는 해시순
 */
export function pickSample(cards, flaggedKeys = new Set()) {
  const byCategory = new Map();
  for (const c of cards) {
    const key = cardKey(c.file);
    const category = key.split('/')[0];
    if (!byCategory.has(category)) byCategory.set(category, []);
    byCategory.get(category).push({ key, hash: sha(key), card: c });
  }
  const categories = [...byCategory.keys()].sort((a, b) => rank(a) - rank(b) || a.localeCompare(b));
  const out = [];
  for (const category of categories) {
    const list = byCategory.get(category).sort((a, b) => (a.hash < b.hash ? -1 : a.hash > b.hash ? 1 : 0));
    for (const { key, card } of list.slice(0, sampleSize(list.length))) {
      out.push({ key, category, name: card.front.name ?? '', difficulty: card.front.difficulty ?? '', flagged: flaggedKeys.has(key) });
    }
  }
  return out;
}

const cell = (s) => String(s ?? '').replace(/\|/g, '\\|').replace(/\n/g, ' ');

/** 보고서 "이해도 표본" 절의 표 */
export function renderSample(sample) {
  if (!sample.length) return ['없음'];
  return ['| 카드 | 이름 | 난이도 | 플래그 |', '|---|---|---|---|', ...sample.map((s) => `| ${s.key} | ${cell(s.name)} | ${s.difficulty} | ${s.flagged ? '🚩' : ''} |`)];
}
