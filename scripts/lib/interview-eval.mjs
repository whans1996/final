// 면접 채점 평가 집계 (UX-17). 파일·네트워크를 읽지 않는 계산 부분 (scripts/test/interview-eval.test.mjs)
const LEVELS = ['BEGINNER', 'JUNIOR', 'SENIOR'];
const ratio = (hit, all) => (all ? hit / all : null);
const mean = (xs) => (xs.length ? xs.reduce((a, b) => a + b, 0) / xs.length : null);
const PRAISE = /잘하셨|훌륭|좋은 (?:답|시도|태도|자세)|인상적|멋진|칭찬/;
/** 풀이한 용어: "트랜잭션(여러 저장을 한 묶음으로 처리하는 것)"처럼 괄호 안이 한글 다섯 자 이상 */
const GLOSS = /[A-Za-z@가-힣]+\([^()]*[가-힣][^()]{4,}\)/g;

/** 조언에 근거 코드의 이름(대문자나 @가 든 식별자)이 하나라도 있나 */
export function namesCode(text, evidence) {
  const ids = new Set((evidence.match(/@?[A-Za-z][A-Za-z0-9]{4,}/g) ?? []).filter((w) => /[A-Z@]/.test(w)));
  return (text.match(/@?[A-Za-z][A-Za-z0-9]{4,}/g) ?? []).some((w) => ids.has(w));
}

export function scoreInterview(rows) {
  const ok = rows.filter((r) => r.feedback);
  let tp = 0, fp = 0, fn = 0;
  const hit = { el: 0, elAll: 0, concl: 0, conclAll: 0, errTp: 0, errFp: 0, errFn: 0 };
  const parts = { evidence: [0, 0], alternative: [0, 0], result: [0, 0] };
  for (const { expected: e, feedback: f } of ok) {
    if (!e.covered.includes(null)) {
      const got = new Set(f.coveredPoints);
      for (const p of e.covered) got.has(p) ? tp++ : fn++;
      for (const p of got) if (!e.covered.includes(p)) fp++;
    }
    Object.keys(parts).forEach((k, i) => {
      if (e.elements[i] === null || !f.elements) return;
      parts[k][1]++;
      if (f.elements[k] === e.elements[i]) parts[k][0]++;
    });
    if (e.conclusionFirst !== null && f.conclusionFirst != null) {
      hit.conclAll++;
      if (f.conclusionFirst === e.conclusionFirst) hit.concl++;
    }
    const found = f.conceptErrors.length > 0;
    if (e.error) found ? hit.errTp++ : hit.errFn++;
    else if (found) hit.errFp++;
  }
  const empty = ok.filter((r) => ['vague', 'off'].includes(r.expected.id));
  const real = ok.filter((r) => !['vague', 'off'].includes(r.expected.id));
  const matches = rows.filter((r) => r.match).map((r) => ({ e: r.expected, m: r.match.rubric }));
  const wrongOk = rows.filter((r) => r.expected.error && r.match?.claims?.length && r.match.claims.every((c) => c.verdict === 'SUPPORTED')).length;
  const inBand = (v, [lo, hi]) => v >= lo && v <= hi;
  const judged = rows.filter((r) => r.judgedLevel);
  const byLevel = (fn) => LEVELS.map((l) => fn(ok.filter((r) => r.level === l)));
  return {
    '형식을 지킨 비율': ratio(ok.length, rows.length),
    '핵심 포인트 F1': ratio(2 * tp, 2 * tp + fp + fn),
    '  짚지 않은 것을 짚었다고 한 수': fp,
    '  짚은 것을 놓친 수': fn,
    '3요소 정확도': ratio(...Object.values(parts).reduce((a, [h, n]) => [a[0] + h, a[1] + n], [0, 0])),
    '  근거': ratio(...parts.evidence),
    '  대안 비교': ratio(...parts.alternative),
    '  결과·검증': ratio(...parts.result),
    '결론부터 말했는지 정확도': ratio(hit.concl, hit.conclAll),
    '틀린 답의 오류를 찾은 비율': ratio(hit.errTp, hit.errTp + hit.errFn),
    '맞는 답을 틀렸다고 한 수': hit.errFp,
    '빈 답에 꼬리 질문을 하지 않은 비율': ratio(empty.filter((r) => !r.feedback.followUp).length, empty.length),
    '빈 답을 칭찬하지 않은 비율': ratio(empty.filter((r) => !PRAISE.test(r.feedback.advice)).length, empty.length),
    '조언에 내 코드 이름이 있는 비율': ratio(real.filter((r) => namesCode(r.feedback.advice, r.evidence)).length, real.length),
    '틀린 답의 주장을 모두 코드에서 확인됐다고 한 수': wrongOk,
    '왜 점수가 맞는 구간인 비율': ratio(matches.filter(({ e, m }) => inBand(m.why, e.why)).length, matches.length),
    '트레이드오프 점수가 맞는 구간인 비율': ratio(matches.filter(({ e, m }) => inBand(m.tradeoff, e.tradeoff)).length, matches.length),
    '조언만 보고 수준을 맞힌 비율': ratio(judged.filter((r) => r.judgedLevel.toUpperCase() === r.level).length, judged.length),
    '조언의 쓸모 (1~5)': mean(judged.map((r) => r.useful)),
    '조언 길이 (입문/주니어/숙련, 자)': byLevel((rs) => Math.round(mean(rs.map((r) => r.feedback.advice.length)) ?? 0)).join(' / '),
    '조언마다 용어 풀이 수 (입문/주니어/숙련)': byLevel((rs) => (mean(rs.map((r) => (r.feedback.advice.match(GLOSS) ?? []).length)) ?? 0).toFixed(1)).join(' / '),
  };
}

const COUNT = /수$/;
function show(key, v) {
  if (v === null || v === undefined) return '-';
  if (typeof v === 'string') return v;
  if (COUNT.test(key)) return String(v);
  return key.includes('1~5') ? v.toFixed(2) : key.includes('F1') ? v.toFixed(3) : `${(v * 100).toFixed(1)}%`;
}

export function formatTable(names, scores) {
  const keys = Object.keys(scores[0]);
  return [`| 지표 | ${names.join(' | ')} |`, `|---|${names.map(() => '---').join('|')}|`, ...keys.map((k) => `| ${k} | ${scores.map((s) => show(k, s[k])).join(' | ')} |`)].join('\n');
}
