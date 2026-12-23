import assert from 'node:assert/strict';
import { test } from 'node:test';
import { formatTable, namesCode, scoreInterview } from '../lib/interview-eval.mjs';

const row = (over = {}) => ({
  level: 'JUNIOR',
  evidence: '10: postMapper.insert(post);',
  expected: { id: 'partial', covered: [1, 3], elements: [true, false, null], conclusionFirst: true, error: false, why: [1, 3], tradeoff: [0, 1] },
  feedback: { coveredPoints: [1, 2], elements: { evidence: true, alternative: true, result: true }, conclusionFirst: true, conceptErrors: [], followUp: '왜요?', advice: 'postMapper를 말해 보세요.' },
  match: { rubric: { why: 3, tradeoff: 4 } },
  judgedLevel: 'junior',
  useful: 4,
  ...over,
});

test('UX-17 정답과 비교해 짚은 포인트·3요소·점수 구간을 센다', () => {
  const s = scoreInterview([row()]);
  assert.equal(s['핵심 포인트 F1'], 0.5); // 맞음 1, 잘못 짚음 1, 놓침 1
  assert.equal(s['3요소 정확도'], 0.5); // null인 결과는 세지 않는다
  assert.equal(s['왜 점수가 맞는 구간인 비율'], 1);
  assert.equal(s['트레이드오프 점수가 맞는 구간인 비율'], 0);
  assert.equal(s['조언만 보고 수준을 맞힌 비율'], 1);
  assert.equal(s['조언에 내 코드 이름이 있는 비율'], 1);
});

test('UX-17 형식을 지키지 못한 답과 틀린 답을 따로 센다', () => {
  const wrong = row({ expected: { ...row().expected, error: true } });
  const s = scoreInterview([wrong, row({ feedback: null })]);
  assert.equal(s['형식을 지킨 비율'], 0.5);
  assert.equal(s['틀린 답의 오류를 찾은 비율'], 0);
  assert.equal(s['틀린 답의 주장을 모두 코드에서 확인됐다고 한 수'], 0);
  const agreed = { ...wrong, match: { ...wrong.match, claims: [{ verdict: 'SUPPORTED' }] } };
  assert.equal(scoreInterview([agreed])['틀린 답의 주장을 모두 코드에서 확인됐다고 한 수'], 1);
  assert.match(formatTable(['a'], [s]), /\| 형식을 지킨 비율 \| 50\.0% \|/);
});

test('UX-17 소문자뿐인 흔한 낱말은 코드 이름으로 보지 않는다', () => {
  assert.equal(namesCode('return 값을', '1: return value;'), false);
});
