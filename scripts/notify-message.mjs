#!/usr/bin/env node
// GitHub Actions(notify.yml)용: 이벤트(GITHUB_EVENT_NAME·GITHUB_EVENT_PATH)를 읽어 Mattermost 웹훅 본문 JSON을 출력한다.
// 알릴 것이 없으면 아무것도 출력하지 않는다. 로컬 확인: GITHUB_EVENT_NAME=push GITHUB_EVENT_PATH=<json> node scripts/notify-message.mjs
// --sender: 본문 대신 이벤트를 일으킨 사람 key(dh/js, 모르면 빈 줄)를 출력한다. notify.yml이 그 사람의 웹훅을 고른다
import { readFileSync } from 'node:fs';
import { git, nowFileOf, readText } from './lib/common.mjs';
import { loadPcs } from './lib/env-check.mjs';
import { buildMessage, changedNows, senderKey } from './lib/notify.mjs';

const eventName = process.env.GITHUB_EVENT_NAME;
const payload = JSON.parse(readFileSync(process.env.GITHUB_EVENT_PATH, 'utf8'));
const pcs = loadPcs();

if (process.argv.includes('--sender')) {
  process.stdout.write(`${senderKey(payload, pcs) ?? ''}\n`);
  process.exit(0);
}

// Actions의 push payload에는 커밋별 added·modified가 없다 → 커밋 id로 조회 (checkout fetch-depth: 0 필요).
// webhook 형식으로 파일 목록이 이미 있으면 그대로 쓴다 (로컬 fixture)
const filesOf = (c) =>
  c.added || c.modified ? [...(c.added || []), ...(c.modified || [])] : git(['show', '--name-only', '--format=', c.id]).out.split('\n').filter(Boolean);

// NOW 경로별 본문 (동시 세션 레인 NOW-<key>.<레인>.md 포함, #373)
const nowTexts = {};
if (eventName === 'push') for (const n of changedNows(payload, pcs, filesOf)) nowTexts[n.rel] = readText(nowFileOf(n.key, n.lane));

const text = buildMessage(eventName, payload, { pcs, nowTexts, filesOf });
// username은 넣지 않는다: 서버가 허용하면 글쓴이가 "VibeNote"로 바뀌어 누가 했는지가 다시 가려진다
if (text) process.stdout.write(JSON.stringify({ text }));
