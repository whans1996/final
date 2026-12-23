import assert from 'node:assert/strict';
import { test } from 'node:test';
import { editDistance, scoreSpeech } from '../lib/speech-eval.mjs';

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
