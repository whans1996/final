import assert from 'node:assert/strict';
import { test } from 'node:test';
import { editDistance, madeUp, scoreSpeech } from '../lib/speech-eval.mjs';

test('UX-17 AC17 글자 오류율과 코드 이름을 모델·힌트별로 센다', () => {
  assert.equal(editDistance('가나다', '가다'), 1);
  const base = { model: 'm', reference: 'PostService에서 저장합니다' };
  const s = scoreSpeech([
    { ...base, hinted: true, text: 'PostService에서 저장합니다.' },
    { ...base, hinted: false, text: '포스트 서비스에서 저장합니다' },
    { model: 'm', hinted: false, reference: '', text: '시청해 주셔서 감사합니다' },
    { model: 'm', hinted: true, reference: '', error: '429' },
  ]);
  const [yes, no] = [s.find((g) => g.hinted), s.find((g) => !g.hinted)];
  assert.deepEqual([yes.cer, yes.names, yes.errors], [0, 1, 1]);
  assert.deepEqual([no.names, no.namesAll, no.silence], [0, 1, 1]);
  assert.ok(no.cer > 0.5);
});

test('UX-17 AC31 하지 않은 말을 지어 적은 글만 센다', () => {
  const said = '음, 이 질문은 잘 모르겠습니다. 다음으로 넘어갈게요.';
  assert.equal(madeUp(said, 'AuthService에서 이메일을 확인하고 AUTH_001을 돌려줍니다. 가입 여부를 숨기려는 것입니다.'), true);
  assert.equal(madeUp(said, '음 이 질문은 잘 모르겠습니다 다음으로 넘어갈게요'), false);
  assert.equal(madeUp('', '네'), false);
  const [g] = scoreSpeech([{ id: 'off-none-room', model: 'm', hinted: 'names', reference: '', text: '오늘도 시청해 주셔서 감사합니다' }]);
  assert.deepEqual([g.off, g.madeUp, g.clips], [1, 1, 0]);
});
