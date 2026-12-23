// 사람에게 가는 알림(Mattermost 웹훅) 메시지. GitHub Actions(.github/workflows/notify.yml)가 scripts/notify-message.mjs로 부른다.
// Claude를 켜지 않은 상대도 PR 열림·머지와 NOW 갱신(= 지금 무엇을 하는지)을 바로 알 수 있게 한다.
import { ownerKey, parseNowPath } from './common.mjs';
import { accountsOf, personOf } from './owners.mjs';
import { nowHeadline } from './peer.mjs';

const AREA = { dh: 'A', js: 'B' };

/** github 계정 → "A 김동환" (모르면 계정 그대로) */
export function whoOf(login, pcs) {
  const a = accountsOf(pcs)[String(login || '').toLowerCase()];
  return a ? `${AREA[a.key] ?? ''} ${a.owner}`.trim() : login || '?';
}

/**
 * 이벤트를 일으킨 사람(sender: PR을 열거나 머지하거나 push한 계정)의 key (dh/js, 모르면 null).
 * Mattermost 수신 웹훅은 웹훅을 만든 사람 이름으로 글을 올리고 SSAFY 서버는 이름 바꾸기(username)를 무시한다.
 * 그래서 사람마다 자기 웹훅을 두고, 행동한 사람의 웹훅으로 보내 글쓴이가 실제 행동한 사람이 되게 한다 (11-19).
 */
export function senderKey(payload, pcs) {
  return accountsOf(pcs)[String(payload?.sender?.login || '').toLowerCase()]?.key ?? null;
}

/**
 * push 이벤트에서 바뀐 NOW 파일의 사람 key 목록.
 * develop 합치기로 딸려 온 커밋(distinct:false)은 빼고, push한 사람을 알면 그 사람의 NOW만 남긴다
 * (머지 직전 develop을 합쳐 push하면 상대의 옛 NOW 커밋이 payload.commits에 섞인다).
 * filesOf(commit): 커밋의 변경 파일. GitHub Actions의 push payload에는 added·modified가 없으므로
 * notify-message.mjs가 커밋 id로 git에서 조회해 넘긴다. 기본값은 webhook payload의 added·modified.
 */
export function changedNowKeys(payload, pcs = {}, filesOf = undefined) {
  return [...new Set(changedNows(payload, pcs, filesOf).map((n) => n.key))];
}

/**
 * changedNowKeys와 같은 규칙으로 바뀐 NOW 파일 [{ key, lane, rel }] (바뀐 순서). 동시 세션 레인 NOW(NOW-<key>.<레인>.md)도 넣는다 (#373)
 */
export function changedNows(payload, pcs = {}, filesOf = (c) => [...(c.added || []), ...(c.modified || [])]) {
  const pusher = senderKey(payload, pcs);
  const found = new Map();
  for (const c of payload?.commits || []) {
    if (c.distinct === false) continue;
    for (const f of filesOf(c) || []) {
      const p = parseNowPath(f);
      if (p && ownerKey(`${p.key}-x`) && (!pusher || pusher === p.key) && !found.has(f)) found.set(f, { ...p, rel: f });
    }
  }
  return [...found.values()];
}

/**
 * 이벤트 → 메시지 본문 (알릴 것이 없으면 null). 순수 함수.
 * nowTexts: push 이벤트에서 바뀐 NOW 파일 본문 { 'docs/handoff/NOW-dh.md': '...', 'docs/handoff/NOW-dh.wp-4.md': '...' } (사람 key 형식 { dh }도 메인 NOW로 받는다)
 */
export function buildMessage(eventName, payload, { pcs = {}, nowTexts = {}, filesOf } = {}) {
  if (eventName === 'pull_request') {
    const pr = payload?.pull_request;
    if (!pr) return null;
    const verb =
      {
        opened: pr.draft ? '초안 열림' : '열림',
        reopened: '다시 열림',
        ready_for_review: '리뷰 준비됨',
        closed: pr.merged ? '✅ 머지됨' : '닫힘',
      }[payload.action] ?? null;
    if (!verb) return null;
    const tail = payload.action === 'closed' && pr.merged ? ` → 상대는 \`git merge origin/${pr.base.ref}\`` : '';
    return `🔀 **${whoOf(pr.user?.login, pcs)}** [PR #${pr.number} ${pr.title}](${pr.html_url}) ${verb} (\`${pr.head.ref}\` → \`${pr.base.ref}\`)${tail}`;
  }

  if (eventName === 'push') {
    const branch = String(payload?.ref || '').replace(/^refs\/heads\//, '');
    // nowTexts는 NOW 경로별 본문. 예전 형식(사람 key별)은 메인 NOW로 본다
    const textOf = (n) => nowTexts[n.rel] ?? (n.lane ? null : nowTexts[n.key]);
    const lines = changedNows(payload, pcs, filesOf)
      .filter((n) => textOf(n))
      .map((n) => {
        const h = nowHeadline(textOf(n));
        const who = personOf(n.key, pcs);
        const lane = n.lane ? ` · 레인 ${n.lane}` : '';
        return `📝 **${AREA[n.key] ?? ''} ${who?.owner ?? n.key}** 작업 상태 (\`${branch}\`${lane})\n- 현재: ${h.feature}\n- 다음: ${h.next}`;
      });
    return lines.length ? lines.join('\n') : null;
  }
  return null;
}
