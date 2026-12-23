// 받아쓰기 평가 집계 (UX-17 AC17). 파일을 읽지 않는 계산 부분 (scripts/test/speech-eval.test.mjs)
const letters = (t) => t.toLowerCase().replace(/[^0-9a-z가-힣]/g, '');

export function editDistance(a, b) {
  let prev = Array.from({ length: b.length + 1 }, (_, i) => i);
  for (let i = 1; i <= a.length; i++) {
    const cur = [i];
    for (let j = 1; j <= b.length; j++) cur[j] = Math.min(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + (a[i - 1] === b[j - 1] ? 0 : 1));
    prev = cur;
  }
  return prev[b.length];
}

/** 코드 이름: 대문자가 섞인 영문 다섯 글자 이상 (글마다 한 번) */
export const codeNames = (t) => [...new Set((t.match(/[A-Za-z][A-Za-z0-9_]{4,}/g) ?? []).filter((w) => /[A-Z]/.test(w)))];

/**
 * 하지 않은 말을 지어 적었나: 말한 것보다 눈에 띄게 길거나, 받아쓴 글자의 대부분이 말한 글에 없다. 짧은 오인식(열 글자 미만)은 세지 않는다.
 * 어림이라 숫자가 0이 아니면 원문을 사람이 읽는다.
 */
export function madeUp(reference, text) {
  const [said, wrote] = [letters(reference), letters(text)];
  if (wrote.length < 10) return false;
  return wrote.length > said.length * 1.5 || editDistance(said, wrote) > Math.max(said.length, wrote.length) * 0.7;
}

export function scoreSpeech(rows) {
  const groups = new Map();
  for (const r of rows) {
    const key = `${r.model}|${r.hinted}`;
    if (!groups.has(key)) groups.set(key, { model: r.model, hinted: r.hinted, clips: 0, dist: 0, len: 0, names: 0, namesAll: 0, silence: 0, off: 0, madeUp: 0, errors: 0 });
    const g = groups.get(key);
    if (r.error) g.errors++;
    else if (r.id?.startsWith('off-')) {
      g.off++;
      g.madeUp += !r.echoed && madeUp(r.reference, r.text) ? 1 : 0;
    } else if (!r.reference) g.silence += letters(r.text) && !r.echoed ? 1 : 0;
    else {
      const ref = letters(r.reference);
      g.clips++;
      g.dist += editDistance(ref, letters(r.text));
      g.len += ref.length;
      const names = codeNames(r.reference);
      g.namesAll += names.length;
      g.names += names.filter((n) => r.text.includes(n)).length;
    }
  }
  return [...groups.values()].map((g) => ({ ...g, cer: g.len ? g.dist / g.len : 0 }));
}
