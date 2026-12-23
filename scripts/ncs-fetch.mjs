#!/usr/bin/env node
// NCS 능력단위 스냅샷 data/ncs/ncs-units.json을 만든다 (K-2a AC4).
//
// 사용법 (키가 필요하므로 사람이 실행한다. AI는 .env를 읽지 않는다):
//   node --env-file="$HOME/.vibenote/.env" scripts/ncs-fetch.mjs [--out <JSON 파일>]
// 공공데이터포털 15150267 상세 API의 모든 쪽(약 16쪽)을 받아 개발 6종 세분류·구버전 제외로 거른다.
// 원본 전체 응답(15,520건, 9MB)은 쓰지 않는다. CI·다른 PC는 커밋된 스냅샷만 쓰고 키가 필요 없다.
import { relative, resolve } from 'node:path';
import { ROOT } from './lib/common.mjs';
import { runFetch } from './lib/ncs.mjs';

const args = process.argv.slice(2);
const i = args.indexOf('--out');
const out = resolve(ROOT, i >= 0 && args[i + 1] ? args[i + 1] : 'data/ncs/ncs-units.json');

process.exitCode = await runFetch({ out, log: (m) => console.log(m.replace(out, relative(ROOT, out).replace(/\\/g, '/'))) });
