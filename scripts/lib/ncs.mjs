// NCS 능력단위 스냅샷 (K-2a AC4). 공공데이터포털 15150267 "국가기술자격시험_공통 NCS 정보" 상세 API를 모든 쪽 받아
// 개발 6종 세분류·구버전 제외로 거른다. BE 관리자 동기화(AC10)도 같은 규칙을 따른다 (바꾸면 둘 다 고친다).
// 키는 DATA_GO_KR_SERVICE_KEY 환경변수로만 받고, 메시지에는 키 값을 남기지 않는다.
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';

export const NCS_API_BASE = 'https://c.q-net.or.kr/openapi/NcsInfo';
export const NCS_PAGE_SIZE = 1000;
/** 개발 직무 세분류 6종 (12-02 사용자 결정, spec 4절) */
export const NCS_SUB_CLASSES = ['응용SW엔지니어링', 'DB엔지니어링', '보안엔지니어링', 'UI/UX엔지니어링', 'SW아키텍처', 'IT테스트'];
export const NCS_SOURCE = {
  provider: '한국산업인력공단',
  dataset: '국가기술자격시험_공통 NCS 정보 (공공데이터포털 15150267)',
  url: 'https://www.data.go.kr/data/15150267/openapi.do',
  license: '이용허락범위 제한 없음',
};
const OLD_VERSION = '(구버전)';

/** 포털 키는 디코딩 값(+, /, =)과 인코딩 값(%2B …) 두 가지로 발급된다. 이미 인코딩된 값은 그대로 쓴다 */
const encodeKey = (key) => (key.includes('%') ? key : encodeURIComponent(key));

export function pageUrl({ base = NCS_API_BASE, key, pageNo, numOfRows = NCS_PAGE_SIZE }) {
  return `${base}/ncsinfodetail.do?serviceKey=${encodeKey(key)}&pageNo=${pageNo}&numOfRows=${numOfRows}&type=json`;
}

/** 응답 한 쪽 → { totalCount, items }. 결과 코드가 00이 아니거나 모양이 다르면 실패 */
export function parsePage(json) {
  const header = json?.response?.header;
  if (!header) throw new Error('NCS API 응답 형식이 예상과 다릅니다 (response.header 없음)');
  if (header.resultCode !== '00') throw new Error(`NCS API 오류 ${header.resultCode}: ${header.resultMsg ?? ''}`.trim());
  const root = json.response.body?.root;
  const totalCount = Number(root?.info?.totalCount);
  if (!root || !Number.isFinite(totalCount)) throw new Error('NCS API 응답 형식이 예상과 다릅니다 (body.root.info.totalCount 없음)');
  const raw = root.items ?? [];
  return { totalCount, items: Array.isArray(raw) ? raw : [raw] };
}

/** YYYYMMDD → YYYY-MM-DD, 비었거나 형식이 다르면 null */
const toDate = (s) => (/^\d{8}$/.test(s ?? '') ? `${s.slice(0, 4)}-${s.slice(4, 6)}-${s.slice(6, 8)}` : null);

export function toUnit(item) {
  return {
    code: item.ncsClCd,
    name: item.compeUnitName.trim(),
    level: Number(item.compeUnitLevel),
    definition: item.compeUnitDef.trim(),
    largeClass: item.ncsLclasCdnm,
    middleClass: item.ncsMclasCdnm,
    smallClass: item.ncsSclasCdnm,
    subClass: item.ncsSubdCdnm,
    sourceLinkedOn: toDate(item.ncsLastLinkDt),
  };
}

export const keepUnit = (item) => NCS_SUB_CLASSES.includes(item.ncsSubdCdnm) && !item.compeUnitName.includes(OLD_VERSION);

/**
 * 모든 쪽을 받아 거른다. fetchPage(pageNo, numOfRows)는 응답 JSON을 돌려준다.
 * 반환 { fetched: 받은 전체 건수, units: 거른 능력단위 }
 */
export async function fetchAllUnits({ fetchPage, numOfRows = NCS_PAGE_SIZE }) {
  const all = [];
  let total = Infinity;
  for (let pageNo = 1; all.length < total; pageNo++) {
    const { totalCount, items } = parsePage(await fetchPage(pageNo, numOfRows));
    total = totalCount;
    if (!items.length) break;
    all.push(...items);
  }
  return { fetched: all.length, units: all.filter(keepUnit).map(toUnit) };
}

export function buildSnapshot(units, fetchedAt) {
  return { source: { ...NCS_SOURCE, fetchedAt }, units: [...units].sort((a, b) => (a.code < b.code ? -1 : a.code > b.code ? 1 : 0)) };
}

/** 메시지에서 키 값(원래 값·인코딩 값)과 URL의 serviceKey 값을 가린다 */
export function maskKey(text, key) {
  let out = String(text).replace(/serviceKey=[^&\s)]*/g, 'serviceKey=***');
  for (const v of [key, encodeURIComponent(key ?? '')]) if (v) out = out.split(v).join('***');
  return out;
}

/** 실제 HTTP 받기. 읽기 30초 제한 */
export const httpPage = (key, base = NCS_API_BASE) => async (pageNo, numOfRows) => {
  const res = await fetch(pageUrl({ base, key, pageNo, numOfRows }), { signal: AbortSignal.timeout(30_000) });
  if (!res.ok) throw new Error(`NCS API HTTP ${res.status}`);
  return res.json();
};

/** 스크립트 본체. 종료 코드를 돌려준다 */
export async function runFetch({ env = process.env, out, numOfRows = NCS_PAGE_SIZE, fetchPage, now = () => new Date().toISOString(), log = console.log, error = console.error }) {
  const key = env.DATA_GO_KR_SERVICE_KEY;
  if (!key) {
    error('❌ DATA_GO_KR_SERVICE_KEY 환경변수가 없습니다. 사람이 실행합니다: node --env-file="$HOME/.vibenote/.env" scripts/ncs-fetch.mjs');
    return 1;
  }
  try {
    const { fetched, units } = await fetchAllUnits({ fetchPage: fetchPage ?? httpPage(key), numOfRows });
    const snapshot = buildSnapshot(units, now());
    mkdirSync(dirname(out), { recursive: true });
    writeFileSync(out, `${JSON.stringify(snapshot, null, 2)}\n`, 'utf8');
    const bySub = NCS_SUB_CLASSES.map((s) => `${s} ${units.filter((u) => u.subClass === s).length}`).join(' · ');
    log(`✅ 받은 ${fetched}건 → 6종·구버전 제외 ${units.length}건 (${bySub}) → ${out}`);
    return 0;
  } catch (e) {
    error(`❌ NCS 능력단위를 받지 못했습니다: ${maskKey(e?.cause ? `${e.message} (${e.cause.message ?? e.cause})` : e?.message ?? e, key)}`);
    return 1;
  }
}
