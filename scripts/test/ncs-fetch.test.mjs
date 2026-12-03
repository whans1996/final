// NCS 능력단위 스냅샷 받기 (K-2a AC4). 실제 호출 없이 저장된 응답 fixture(scripts/test/fixtures/ncs-pages.json)로 돈다
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { ROOT } from '../lib/common.mjs';
import { NCS_SOURCE, NCS_SUB_CLASSES, buildSnapshot, fetchAllUnits, pageUrl, parsePage, runFetch, toUnit } from '../lib/ncs.mjs';

const PAGES = JSON.parse(readFileSync(join(ROOT, 'scripts/test/fixtures/ncs-pages.json'), 'utf8'));
const KEY = 'abc+/def==';

/** fixture 쪽을 pageNo로 돌려주는 가짜 받기 함수. 부른 쪽 번호를 calls에 남긴다 */
function fakePages(pages = PAGES) {
  const calls = [];
  const fetchPage = async (pageNo, numOfRows) => {
    calls.push({ pageNo, numOfRows });
    return pages[pageNo - 1];
  };
  return { calls, fetchPage };
}

test('AC4_세분류는 개발 6종이다', () => {
  assert.deepEqual([...NCS_SUB_CLASSES].sort(), ['DB엔지니어링', 'IT테스트', 'SW아키텍처', 'UI/UX엔지니어링', '보안엔지니어링', '응용SW엔지니어링'].sort());
});

test('AC4_응답 항목을 능력단위로 바꾼다 (수준은 숫자, 연계일은 날짜, 빈 연계일은 null)', () => {
  const [, screen, old] = PAGES[0].response.body.root.items;
  assert.deepEqual(toUnit(screen), {
    code: '2001020225_23v6',
    name: '화면 구현',
    level: 5,
    definition: '화면 구현이란 UI 설계를 바탕으로 화면을 구현하는 능력이다.',
    largeClass: '정보통신',
    middleClass: '정보기술',
    smallClass: '정보기술개발',
    subClass: '응용SW엔지니어링',
    sourceLinkedOn: '2023-12-29',
  });
  assert.equal(toUnit(old).sourceLinkedOn, null);
});

test('AC4_정상 응답이 아니면 결과 코드와 메시지로 실패한다', () => {
  const bad = { response: { header: { resultCode: '30', resultMsg: 'SERVICE KEY IS NOT REGISTERED ERROR.' } } };
  assert.throws(() => parsePage(bad), /30.*SERVICE KEY IS NOT REGISTERED/);
  assert.throws(() => parsePage({ nope: 1 }), /응답 형식/);
});

test('AC4_항목이 하나면 객체로 와도 목록으로 읽는다', () => {
  const one = structuredClone(PAGES[1]);
  one.response.body.root.items = one.response.body.root.items[0];
  assert.equal(parsePage(one).items.length, 1);
});

test('AC4_모든 쪽을 받은 뒤 6종 세분류만, 구버전은 빼고 거른다', async () => {
  const { calls, fetchPage } = fakePages();
  const { fetched, units } = await fetchAllUnits({ fetchPage, numOfRows: 3 });
  assert.deepEqual(calls, [
    { pageNo: 1, numOfRows: 3 },
    { pageNo: 2, numOfRows: 3 },
  ]);
  assert.equal(fetched, 5);
  assert.deepEqual(
    units.map((u) => u.code),
    ['2001020225_23v6', '2001020413_19v4'],
  );
});

test('AC4_스냅샷은 코드 순이고 출처 메타를 담는다', () => {
  const units = [{ code: 'b' }, { code: 'a' }];
  const snap = buildSnapshot(units, '2026-12-02T16:30:00+09:00');
  assert.deepEqual(
    snap.units.map((u) => u.code),
    ['a', 'b'],
  );
  assert.deepEqual(snap.source, { ...NCS_SOURCE, fetchedAt: '2026-12-02T16:30:00+09:00' });
  assert.match(NCS_SOURCE.url, /data\.go\.kr\/data\/15150267/);
  assert.equal(NCS_SOURCE.license, '이용허락범위 제한 없음');
});

test('AC4_요청 주소는 디코딩 키를 인코딩하고 이미 인코딩된 키는 그대로 쓴다', () => {
  const url = pageUrl({ base: 'https://c.q-net.or.kr/openapi/NcsInfo', key: KEY, pageNo: 2, numOfRows: 1000 });
  assert.equal(url, 'https://c.q-net.or.kr/openapi/NcsInfo/ncsinfodetail.do?serviceKey=abc%2B%2Fdef%3D%3D&pageNo=2&numOfRows=1000&type=json');
  assert.match(pageUrl({ base: 'https://x', key: 'abc%2Bdef', pageNo: 1, numOfRows: 1 }), /serviceKey=abc%2Bdef&/);
});

test('AC4_runFetch는 받은 스냅샷을 파일로 쓴다', async () => {
  const dir = mkdtempSync(join(tmpdir(), 'ncs-'));
  try {
    const out = join(dir, 'ncs', 'ncs-units.json');
    const { fetchPage } = fakePages();
    const logs = [];
    const code = await runFetch({ env: { DATA_GO_KR_SERVICE_KEY: KEY }, out, numOfRows: 3, fetchPage, now: () => '2026-12-02T16:30:00+09:00', log: (m) => logs.push(m) });
    assert.equal(code, 0);
    const snap = JSON.parse(readFileSync(out, 'utf8'));
    assert.equal(snap.units.length, 2);
    assert.equal(snap.source.fetchedAt, '2026-12-02T16:30:00+09:00');
    assert.ok(!logs.join('\n').includes(KEY));
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test('AC4_받다가 실패하면 키 값을 가린 메시지로 종료 코드 1', async () => {
  const errors = [];
  const fetchPage = async () => {
    throw new Error(`fetch failed: https://c.q-net.or.kr/openapi/NcsInfo/ncsinfodetail.do?serviceKey=${encodeURIComponent(KEY)}&pageNo=1 (${KEY})`);
  };
  const code = await runFetch({ env: { DATA_GO_KR_SERVICE_KEY: KEY }, out: join(tmpdir(), 'never.json'), fetchPage, log: () => {}, error: (m) => errors.push(m) });
  assert.equal(code, 1);
  const text = errors.join('\n');
  assert.match(text, /fetch failed/);
  assert.ok(!text.includes(KEY));
  assert.ok(!text.includes(encodeURIComponent(KEY)));
});

test('AC4_키가 없으면 종료 코드 1이고 키 이름만 알린다', () => {
  const env = { ...process.env };
  delete env.DATA_GO_KR_SERVICE_KEY;
  const r = spawnSync(process.execPath, [join(ROOT, 'scripts/ncs-fetch.mjs'), '--out', join(tmpdir(), 'ncs-never.json')], { env, encoding: 'utf8' });
  assert.equal(r.status, 1);
  assert.match(r.stderr, /DATA_GO_KR_SERVICE_KEY/);
});
