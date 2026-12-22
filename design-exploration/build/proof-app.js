/* ══ 교정쇄에 새로 넣은 동작: 흐름 꿰기 · 흐름 원고 · 제본 ══ */
const PF_RED = '#d8321a';
let pfBound = false;
const pfStill = () => matchMedia('(prefers-reduced-motion: reduce)').matches;
function pfBinding(total, done, fresh) {
  const st = 'M10 5 L34 15 M34 5 L10 15 M46 5 L70 15 M70 5 L46 15';
  return '<div class="pf-bind" aria-label="제본된 흐름 ' + done + ' / ' + total + '">' + Array.from({ length: total }, (_, i) =>
    '<div class="' + (i < done ? 'done' : '') + (i === fresh ? ' new' : '') + '"><svg viewBox="0 0 80 20" preserveAspectRatio="none" aria-hidden="true">' +
    (i < done ? '<path pathLength="1" d="' + st + '"/>' : '<path class="hole" d="M22 10h.01M58 10h.01"/>') +
    '</svg>' + (i < done ? '묶음' : '빈 장') + '</div>').join('') + '</div>';
}

/* ── 꿰기 판 ── */
function pfSew(panel) {
  const NODES = [
    { name: 'TodoView.vue', role: '화면에서 보낸다', x: .22, y: .15 },
    { name: 'TodoController.create()', role: '받고 검사한다', x: .72, y: .25, say: '요청을 받았습니다. 그런데 물음표가 하나 걸렸습니다.' },
    { name: 'TodoService.add()', role: '저장 규칙을 지킨다', x: .29, y: .6, say: '규칙을 지났습니다. 이제 DB에 적을 차례.' },
    { name: 'TodoMapper', role: 'DB에 적는다', x: .7, y: .82, say: '다 꿰었습니다. 이 실이 "할 일 추가"의 뼈대입니다.' },
  ];
  const HINT = ['화면이 보낸 요청은 먼저 Controller가 받습니다.', '받은 다음에는 Service로 넘깁니다.', '마지막은 DB에 적는 Mapper입니다.'];
  panel.innerHTML = '<h3>요청의 길부터 꿰어 보세요</h3><p class="pf-lead">바늘을 끌어 요청이 지나가는 순서대로 조각을 꿰세요. 조각을 눌러도 됩니다.</p>' +
    '<div class="pf-bed"><canvas class="back"></canvas><canvas></canvas></div><p class="pf-hand" aria-live="polite"></p>' +
    '<div class="pf-q" tabindex="-1" hidden><b>교정자 질문 — Controller에 @Valid는 왜 붙였을까요?</b>' +
    '<button type="button" data-ok="0">① 더 빨리 저장하려고</button><button type="button" data-ok="1">② 잘못된 입력을 저장하기 전에 걸러내려고</button><button type="button" data-ok="0">③ 로그인한 사람만 부르게 하려고</button></div>' +
    '<div class="pf-row"><button type="button" class="pf-btn" data-go="read" hidden>꿴 길 따라 읽기</button><button type="button" class="pf-btn line" data-unsew>실 풀고 다시</button></div>';
  const bed = panel.querySelector('.pf-bed'), [back, front] = bed.querySelectorAll('canvas'), say = panel.querySelector('.pf-hand'), why = panel.querySelector('.pf-q'), go = panel.querySelector('[data-go]');
  const slips = NODES.map((n, i) => {
    const b = document.createElement('button'); b.type = 'button'; b.className = 'pf-slip';
    b.innerHTML = '<i>' + (i ? '교정 조각 ' + [1, 3, 4, 2][i] : '교정 조각 1 · 시작') + '</i><b>' + n.name.replace('.create', '<wbr>.create').replace('.add', '<wbr>.add') + '</b><small>' + n.role + '</small>';
    b.onclick = () => tap(i); bed.appendChild(b); return b;
  });
  let W = 0, H = 0, next = 1, eye = { x: 0, y: 0, vx: 0, vy: 0 }, rope = [], drag = null, target = null, locked = false, ang = -.6, shake = 0, raf = 0, last = 0;
  const mid = (i) => ({ x: NODES[i].x * W, y: NODES[i].y * H });
  const pin = (i) => ({ x: mid(i).x, y: mid(i).y + (slips[i].offsetHeight || 70) / 2 - 7 });
  const rest = () => { const p = pin(next - 1); return { x: Math.max(24, Math.min(W - 70, p.x + (p.x < W / 2 ? 70 : -104))), y: Math.min(H - 20, p.y + 54) }; };
  const makeRope = () => { const a = pin(next - 1); rope = Array.from({ length: 22 }, (_, i) => { const u = i / 21, x = a.x + (eye.x - a.x) * u, y = a.y + (eye.y - a.y) * u; return { x, y, ox: x, oy: y }; }); };
  function place() {
    const nw = bed.clientWidth, nh = bed.clientHeight; if (!nw || (nw === W && nh === H)) return; W = nw; H = nh;
    slips.forEach((s, i) => { const half = (s.offsetWidth || 130) / 2 + 8; const x = Math.max(half / W, Math.min(1 - half / W, NODES[i].x)); NODES[i].x = x; s.style.left = x * 100 + '%'; s.style.top = NODES[i].y * 100 + '%'; });
    Object.assign(eye, rest()); makeRope();
  }
  function reset() {
    next = 1; locked = false; target = null; why.hidden = true; go.hidden = true;
    slips.forEach((s, i) => s.classList.toggle('done', i === 0));
    say.textContent = '시작 조각에 첫 땀을 떴습니다. 요청은 제일 먼저 어디로 갈까요?';
    if (W) { Object.assign(eye, rest()); makeRope(); }
  }
  function stitch() {
    const i = next; slips[i].classList.add('done'); slips[i].classList.remove('near'); next++; say.textContent = NODES[i].say; target = null; drag = null;
    if (i === 1) { locked = true; Object.assign(eye, { x: pin(1).x - 90, y: pin(1).y + 74, vx: 0, vy: 0 }); makeRope(); why.hidden = false; why.focus({ preventScroll: true }); why.scrollIntoView({ block: 'nearest', behavior: pfStill() ? 'auto' : 'smooth' }); return; }
    Object.assign(eye, rest(), { vx: 0, vy: 0 }); makeRope();
    if (next >= NODES.length) { go.hidden = false; go.scrollIntoView({ block: 'nearest', behavior: pfStill() ? 'auto' : 'smooth' }); }
  }
  const wrong = () => { shake = .5; say.textContent = '× ' + HINT[next - 1]; target = rest(); };
  function tap(i) {
    if (locked || next >= NODES.length || i < next) return; if (i !== next) return wrong();
    target = pin(i); target.sew = true; if (pfStill()) { Object.assign(eye, target); stitch(); }
  }
  why.querySelectorAll('button').forEach((b) => b.onclick = () => {
    if (b.dataset.ok !== '1') { b.classList.remove('no'); void b.offsetWidth; b.classList.add('no'); say.textContent = '× @Valid 뒤에 오는 값이 비어 있으면 어떻게 될지 떠올려 보세요.'; return; }
    why.hidden = true; locked = false; Object.assign(eye, rest()); makeRope(); say.textContent = '○ 맞습니다. 저장하기 전에 본문 값을 검사합니다. 이어서 꿰세요.';
  });
  panel.querySelector('[data-unsew]').onclick = reset;
  const local = (e) => { const r = bed.getBoundingClientRect(); return { x: e.clientX - r.left - 1, y: e.clientY - r.top - 1 }; };
  const tip = () => ({ x: eye.x + Math.cos(ang) * 56, y: eye.y + Math.sin(ang) * 56 });
  bed.addEventListener('pointerdown', (e) => {
    const p = local(e), t = tip();
    if (locked || next >= NODES.length || Math.min(Math.hypot(p.x - eye.x, p.y - eye.y), Math.hypot(p.x - (eye.x + t.x) / 2, p.y - (eye.y + t.y) / 2), Math.hypot(p.x - t.x, p.y - t.y)) > 40) return;
    e.preventDefault(); drag = { dx: eye.x - p.x, dy: eye.y - p.y }; target = null; bed.setPointerCapture(e.pointerId);
  });
  const over = () => { const t = tip(); return NODES.findIndex((n, i) => { if (i < next) return false; const c = mid(i), w = slips[i].offsetWidth / 2 + 8, h = slips[i].offsetHeight / 2 + 8; return [t, eye].some((q) => Math.abs(q.x - c.x) < w && Math.abs(q.y - c.y) < h); }); };
  bed.addEventListener('pointermove', (e) => {
    if (!drag) return; const p = local(e), nx = Math.max(14, Math.min(W - 14, p.x + drag.dx)), ny = Math.max(14, Math.min(H - 14, p.y + drag.dy));
    if (Math.hypot(nx - eye.x, ny - eye.y) > 3) { const a = Math.atan2(ny - eye.y, nx - eye.x); ang += Math.atan2(Math.sin(a - ang), Math.cos(a - ang)) * .3; }
    eye.x = nx; eye.y = ny; const o = over(); slips.forEach((s, i) => s.classList.toggle('near', i === o));
  });
  const drop = () => { if (!drag) return; drag = null; const o = over(); slips.forEach((s) => s.classList.remove('near')); if (o === next) stitch(); else if (o > next) wrong(); else target = rest(); };
  bed.addEventListener('pointerup', drop); bed.addEventListener('pointercancel', drop);
  function strand(c, pts) {
    const path = () => { c.beginPath(); c.moveTo(pts[0].x, pts[0].y); for (let i = 1; i < pts.length - 1; i++) c.quadraticCurveTo(pts[i].x, pts[i].y, (pts[i].x + pts[i + 1].x) / 2, (pts[i].y + pts[i + 1].y) / 2); c.lineTo(pts[pts.length - 1].x, pts[pts.length - 1].y); };
    c.lineCap = 'round'; c.lineJoin = 'round';
    c.save(); c.translate(2, 5); c.strokeStyle = '#14130f26'; c.lineWidth = 4; path(); c.stroke(); c.restore();
    c.strokeStyle = PF_RED; c.lineWidth = 3.6; path(); c.stroke();
    c.strokeStyle = '#ffffff80'; c.lineWidth = 1; c.setLineDash([2, 6]); path(); c.stroke(); c.setLineDash([]);
  }
  function needle(c, x, y, a) {
    c.save(); c.translate(x, y); c.rotate(a);
    const g = c.createLinearGradient(0, -5, 0, 5); g.addColorStop(0, '#f2f2f0'); g.addColorStop(.45, '#8d8b85'); g.addColorStop(1, '#2e2d29');
    c.fillStyle = g; c.beginPath(); c.moveTo(-9, 0); c.quadraticCurveTo(-8, -5.5, 2, -4.5); c.lineTo(58, 0); c.lineTo(2, 4.5); c.quadraticCurveTo(-8, 5.5, -9, 0); c.fill();
    c.fillStyle = '#fffefb'; c.beginPath(); c.ellipse(0, 0, 4.5, 1.7, 0, 0, 7); c.fill();
    c.strokeStyle = PF_RED; c.lineWidth = 2.4; c.beginPath(); c.moveTo(-3, -1); c.lineTo(3, 1); c.stroke();
    c.restore();
  }
  function frame(now) {
    raf = 0; if (!bed.isConnected || !bed.offsetParent) return;
    const dt = Math.min(.033, (now - last) / 1000); last = now; place();
    if (W) {
      const d = Math.min(devicePixelRatio || 1, 2);
      const [c, under] = [front, back].map((cv) => { if (cv.width !== Math.round(W * d) || cv.height !== Math.round(H * d)) { cv.width = Math.round(W * d); cv.height = Math.round(H * d); } const x = cv.getContext('2d'); x.setTransform(d, 0, 0, d, 0, 0); x.clearRect(0, 0, W, H); return x; });
      if (target && !drag) { /* 감쇠 스프링: 강성 170, 감쇠 20 */
        const a = Math.atan2(target.y - eye.y, target.x - eye.x); if (Math.hypot(target.x - eye.x, target.y - eye.y) > 20) ang += Math.atan2(Math.sin(a - ang), Math.cos(a - ang)) * Math.min(1, dt * 12);
        eye.vx += ((target.x - eye.x) * 170 - eye.vx * 20) * dt; eye.vy += ((target.y - eye.y) * 170 - eye.vy * 20) * dt; eye.x += eye.vx * dt; eye.y += eye.vy * dt;
        if (Math.hypot(target.x - eye.x, target.y - eye.y) < 4 && Math.hypot(eye.vx, eye.vy) < 60) { const s = target.sew; target = null; eye.vx = eye.vy = 0; if (s) stitch(); }
      } else if (!drag) ang += Math.atan2(Math.sin(-.6 - ang), Math.cos(-.6 - ang)) * Math.min(1, dt * 5);
      const a = pin(next - 1), len = Math.max(Math.hypot(eye.x - a.x, eye.y - a.y) * 1.08, 60) / (rope.length - 1);
      for (const p of rope) { const vx = (p.x - p.ox) * .94, vy = (p.y - p.oy) * .94; p.ox = p.x; p.oy = p.y; p.x += vx; p.y += vy + (pfStill() ? 0 : 900 * dt * dt); }
      for (let k = 0; k < 14; k++) {
        rope[0].x = a.x; rope[0].y = a.y; rope[rope.length - 1].x = eye.x; rope[rope.length - 1].y = eye.y;
        for (let i = 0; i < rope.length - 1; i++) { const p = rope[i], q = rope[i + 1], dx = q.x - p.x, dy = q.y - p.y, dd = Math.hypot(dx, dy) || 1, f = (dd - len) / dd * .5; p.x += dx * f; p.y += dy * f; q.x -= dx * f; q.y -= dy * f; }
      }
      for (let i = 1; i < next; i++) { const p = pin(i - 1), q = pin(i); strand(under, [p, { x: (p.x + q.x) / 2, y: (p.y + q.y) / 2 + 22 }, q]); }
      if (next < NODES.length) { strand(c, rope); shake = Math.max(0, shake - dt); needle(c, eye.x + (pfStill() ? 0 : Math.sin(shake * 55) * shake * 14), eye.y, ang); }
      for (let i = 0; i < next; i++) { const p = pin(i); c.strokeStyle = PF_RED; c.lineWidth = 2.6; c.beginPath(); c.moveTo(p.x - 6, p.y - 6); c.lineTo(p.x + 6, p.y + 6); c.moveTo(p.x + 6, p.y - 6); c.lineTo(p.x - 6, p.y + 6); c.stroke(); c.fillStyle = PF_RED; c.font = 'italic 700 15px serif'; c.fillText(String(i + 1), p.x + 10, p.y + 4); }
      if (locked) { const p = pin(1); c.strokeStyle = PF_RED; c.lineWidth = 3.4; for (let k = 0; k < 4; k++) { c.beginPath(); c.ellipse(p.x + Math.cos(k * 2.2) * 5, p.y + 22 + Math.sin(k * 1.7) * 4, 13 - k, 6 + k, k * .9, 0, 7); c.stroke(); } c.fillStyle = PF_RED; c.font = '700 34px serif'; c.fillText('?', p.x + 22, p.y + 36); }
    }
    raf = requestAnimationFrame(frame);
  }
  reset();
  return () => { W = 0; last = performance.now(); if (!raf) raf = requestAnimationFrame(frame); };
}

/* ── 흐름 원고: 내 말로 쓰고 교정받는다 ── */
function pfWrite(panel) {
  const POINTS = [
    { label: '화면이 요청을 보낸다는 것', key: /화면|프론트|TodoView|POST|요청|보내|보냄/i },
    { label: '저장하기 전에 값을 검사한다는 것', key: /검사|검증|@?Valid|유효|확인/i },
    { label: 'DB에 저장한다는 것', key: /저장|데이터베이스|DB|insert|적/i },
  ];
  const EXAMPLE = '화면에서 할 일 제목을 POST로 보내면, Controller가 @Valid로 값을 검사하고 Service를 거쳐 DB에 저장해요.';
  panel.innerHTML = '<h3>"할 일 추가"를 내 문장으로</h3><p class="pf-lead">면접관에게 말하듯 한두 문장이면 됩니다. 빨간 펜이 담긴 것과 빠진 것을 짚어 줍니다.</p>' +
    '<textarea aria-label="내 설명" placeholder="여기에 당신의 문장을…"></textarea><div class="pf-proofed" hidden></div>' +
    '<div class="pf-row"><button type="button" class="pf-btn" data-check>교정 받기</button><button type="button" class="pf-btn line" data-again hidden>고쳐 쓰기</button><button type="button" class="pf-btn line" data-fill>예시 문장 넣기</button></div>' +
    '<ul class="pf-marks" aria-live="polite"></ul><p class="pf-hand"></p><div data-pass hidden><div class="pf-stamp">제 본 합 격</div><div data-bind style="margin-top:14px"></div></div>' +
    '<p class="pf-lead" style="margin-top:14px">시안용 간이 판정입니다 (핵심 낱말 확인). 실제 AI 채점이 아닙니다.</p>';
  const $ = (s) => panel.querySelector(s), ta = $('textarea'), out = $('.pf-proofed'), advice = $('.pf-hand');
  const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;');
  const edit = () => { ta.hidden = false; out.hidden = true; $('[data-again]').hidden = true; $('[data-check]').hidden = false; $('[data-pass]').hidden = true; };
  $('[data-fill]').onclick = () => { edit(); ta.value = EXAMPLE; };
  $('[data-again]').onclick = () => { edit(); ta.focus(); };
  $('[data-check]').onclick = () => {
    const t = ta.value.trim(); if (!t) { ta.focus(); advice.textContent = '한 줄이면 됩니다. 틀린 문장도 교정할 수 있지만, 빈 원고는 못 합니다.'; return; }
    const hits = POINTS.map((p) => p.key.exec(t));
    const spans = [];
    hits.forEach((m) => { if (m && !spans.some((s) => m.index < s.e && m.index + m[0].length > s.s)) spans.push({ s: m.index, e: m.index + m[0].length }); });
    spans.sort((a, b) => a.s - b.s);
    let html = '', at = 0;
    spans.forEach((s, i) => { html += esc(t.slice(at, s.s)) + '<span class="pf-mark">' + esc(t.slice(s.s, s.e)) + '<svg viewBox="0 0 100 40" preserveAspectRatio="none" aria-hidden="true"><path pathLength="1" style="animation-delay:' + i * .35 + 's" d="M62 4C30 -1 3 8 3 21s25 17 50 16 45-7 44-19S75 2 45 6"/></svg></span>'; at = s.e; });
    html += esc(t.slice(at));
    const n = hits.filter(Boolean).length;
    out.innerHTML = html; ta.hidden = true; out.hidden = false; $('[data-again]').hidden = false; $('[data-check]').hidden = true;
    $('.pf-marks').innerHTML = POINTS.map((p, i) => '<li><b>' + (hits[i] ? '○' : '∨') + (i + 1) + '</b><span>' + p.label + (hits[i] ? '' : ' — 아직 문장에 없어요') + '</span></li>').join('');
    advice.textContent = n === 3 ? '잘 썼습니다. 이대로 제본합니다.' : '거의 다 왔어요. 빠진 말을 넣어 고쳐 써 보세요.';
    $('[data-pass]').hidden = n !== 3;
    if (n === 3) { pfBound = true; $('[data-bind]').innerHTML = pfBinding(5, 3, 2); }
  };
}

/* 흐름 단원 원본 화면은 '확인' 단계라서, '읽기' 본문은 체험 화면의 것을 그대로 가져온다 */
function pfReadBody() {
  const trial = PAGES.find((p) => p.html.includes('data-trial-stage="read"'));
  if (!trial) return null;
  const box = document.createElement('div');
  box.innerHTML = trial.html;
  let n = box.querySelector('[data-trial-stage="read"]').closest('ol');
  while (!n.nextElementSibling && n.parentElement) n = n.parentElement;
  return n.nextElementSibling;
}

/* ── 화면이 그려질 때마다 얹는 것 ── */
function proof(path) {
  const ex = app.querySelector('[data-role="explainable-flows"]');
  if (ex) {
    const field = ex.querySelector('[data-field="explained"]');
    const [done, total] = field.textContent.split('/').map(Number);
    const now = pfBound ? Math.max(done, 3) : done;
    field.textContent = now + '/' + total;
    field.parentElement.insertAdjacentHTML('afterend', pfBinding(total, now));
  }
  const nav = app.querySelector('[data-role="flow-stage-steps"]');
  const first = app.querySelector('[data-flow-stage="read"], [data-trial-stage="read"]');
  if (!first) return;
  const attr = first.hasAttribute('data-flow-stage') ? 'data-flow-stage' : 'data-trial-stage';
  const list = first.closest('ol');
  let host = nav || list;
  while (!host.nextElementSibling && host.parentElement) host = host.parentElement;
  const original = [];
  for (let n = host.nextElementSibling; n; n = n.nextElementSibling) original.push(n);
  const li = document.createElement('li'), btn = first.cloneNode(false);
  btn.setAttribute(attr, 'sew'); btn.removeAttribute('aria-current'); btn.removeAttribute('data-done');
  btn.innerHTML = '<span class="text-sm font-semibold">1. 꿰기</span>'; li.appendChild(btn); list.prepend(li);
  list.querySelectorAll('button').forEach((b, i) => {
    const walker = document.createTreeWalker(b, NodeFilter.SHOW_TEXT);
    for (let t = walker.nextNode(); t; t = walker.nextNode()) if (/\d\./.test(t.data)) { t.data = t.data.replace(/\d\./, i + 1 + '.'); break; }
  });
  const sewPanel = document.createElement('div'), writePanel = document.createElement('div');
  sewPanel.className = writePanel.className = 'pf'; sewPanel.hidden = writePanel.hidden = true;
  host.after(sewPanel, writePanel);
  const body = attr === 'data-flow-stage' ? pfReadBody() : null;
  const readPanel = body ? document.createElement('div') : null;
  if (readPanel) { readPanel.className = 'pf-read'; readPanel.hidden = true; readPanel.appendChild(body); writePanel.after(readPanel); }
  const startSew = pfSew(sewPanel); pfWrite(writePanel);
  const initial = list.querySelector('[aria-current="step"]');
  function select(stage) {
    const b = list.querySelector('[' + attr + '="' + stage + '"]');
    list.querySelectorAll('button').forEach((x) => x.removeAttribute('aria-current'));
    if (b) b.setAttribute('aria-current', 'step');
    sewPanel.hidden = stage !== 'sew'; writePanel.hidden = stage !== 'explain';
    const reading = readPanel && stage === 'read';
    if (readPanel) readPanel.hidden = !reading;
    original.forEach((n) => { n.style.display = stage === 'sew' || stage === 'explain' || reading ? 'none' : ''; });
    if (stage === 'sew') startSew();
  }
  list.querySelectorAll('button').forEach((b) => b.addEventListener('click', () => select(b.getAttribute(attr))));
  sewPanel.querySelector('[data-go]').onclick = () => select('read');
  const want = /stage=(sew|explain)/.exec(path || '');
  if (want) select(want[1]); else if (initial) initial.setAttribute('aria-current', 'step');
}
