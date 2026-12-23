// 물음표 캐릭터의 그림과 움직임 (UX-18). 자세(pose)를 섞어 물음표 획을 느낌표까지 펴고, 몸·새싹·손은 무게만큼 늦게 따라온다.
// WayBuddy.vue가 svg <g> 하나를 주고 쓴다. 색은 assets/way.css의 --buddy-* 변수다. 이 파일은 Vue를 모른다.
// still이면 스스로 숨 쉬지 않고, reduce이면 동작을 끝 상태로 바로 옮긴다.
const wait = (ms) => new Promise((r) => setTimeout(r, ms))

export const POSES = {
  q: {
    p: [48, 104, 40, 42, 82, 28, 106, 30, 158, 34, 168, 92, 138, 114, 118, 128, 104, 126, 104, 144],
    f: [104, 34, 0],
    c: [100, 64],
  },
  ex: {
    p: [
      104, 24, 104, 34, 104, 44, 104, 56, 104, 70, 104, 84, 104, 98, 104, 116, 104, 130, 104, 144,
    ],
    f: [104, 40, 0],
    c: [104, 48],
  },
  droop: {
    p: [34, 146, 26, 96, 54, 70, 86, 72, 132, 76, 148, 108, 132, 128, 118, 140, 106, 136, 106, 146],
    f: [82, 76, -10],
    c: [84, 98],
  },
  up: {
    p: [54, 96, 46, 28, 90, 12, 112, 14, 164, 18, 172, 82, 140, 108, 120, 124, 104, 126, 104, 144],
    f: [110, 18, 5],
    c: [104, 50],
  },
  tilt: {
    p: [40, 116, 24, 58, 62, 36, 88, 34, 142, 32, 160, 88, 136, 112, 118, 128, 104, 126, 104, 144],
    f: [86, 40, -13],
    c: [86, 68],
  },
}
const dOf = (p) =>
  `M${p[0]} ${p[1]}C${p.slice(2, 8).join(' ')} ${p.slice(8, 14).join(' ')} ${p.slice(14).join(' ')}`
const EASE = {
  out: (t) => 1 - (1 - t) ** 3,
  in: (t) => t * t,
  io: (t) => (t < 0.5 ? 2 * t * t : 1 - (2 - 2 * t) ** 2 / 2),
  back: (t) => 1 + 2.7 * (t - 1) ** 3 + 1.7 * (t - 1) ** 2,
  lin: (t) => t,
  outq: (t) => 1 - (1 - t) * (1 - t),
  spring: (t) => (t >= 1 ? 1 : 1 - Math.exp(-6 * t) * Math.cos(11.5 * t)),
}

function eyes(mood) {
  const ink = 'var(--buddy-ink)'
  const L = 88,
    R = 120,
    y = 34
  if (mood === 'happy')
    return [L, R]
      .map(
        (x) =>
          `<path d="M${x - 9} ${y + 3}q9 -13 18 0" fill="none" stroke="${ink}" stroke-width="5" stroke-linecap="round"/>`,
      )
      .join('')
  if (mood === 'sleep')
    return [L, R]
      .map(
        (x) =>
          `<path d="M${x - 8} ${y}q8 8 16 0" fill="none" stroke="${ink}" stroke-width="4.5" stroke-linecap="round"/>`,
      )
      .join('')
  const line = (d, w = 4.5) =>
    `<path d="${d}" fill="none" stroke="${ink}" stroke-width="${w}" stroke-linecap="round"/>`
  const pupil = (x, r) =>
    `<g data-look><circle cx="${x}" cy="${y}" r="${r}" fill="${ink}"/><circle cx="${x + r * 0.35}" cy="${y - r * 0.4}" r="${r * 0.36}" fill="var(--buddy-white)"/></g>`
  const ball = (x, w, p) =>
    `<circle cx="${x}" cy="${y}" r="${w}" fill="var(--buddy-white)"/>${pupil(x, p)}`
  if (mood === 'wow')
    return (
      ball(L, 14.5, 5.4) +
      ball(R, 14.5, 5.4) +
      line(`M${L - 8} 13q7 -6 13 -2`) +
      line(`M${R + 8} 13q-7 -6 -13 -2`)
    )
  if (mood === 'curious')
    return (
      ball(L, 12, 7) +
      ball(R, 14.5, 8.4) +
      line(`M${L - 8} 17q8 -3 14 1`) +
      line(`M${R - 7} 13q8 -9 16 -2`)
    )
  if (mood === 'think')
    return (
      [L, R]
        .map(
          (x) =>
            `<circle cx="${x}" cy="${y}" r="13" fill="var(--buddy-white)"/><circle cx="${x + 4}" cy="${y - 5}" r="6.8" fill="${ink}"/><circle cx="${x + 6.4}" cy="${y - 7.6}" r="2.4" fill="var(--buddy-white)"/>`,
        )
        .join('') +
      line(`M${L - 8} 16h15`) +
      line(`M${R - 6} 13q7 -7 14 -3`)
    )
  if (mood === 'focus')
    return (
      ball(L, 12.5, 7.6) +
      ball(R, 12.5, 7.6) +
      line(`M${L - 9} 15.5q9 -1 16 3`) +
      line(`M${R + 9} 15.5q-9 -1 -16 3`)
    )
  if (mood === 'worry')
    return (
      ball(L, 13, 6.8) +
      ball(R, 13, 6.8) +
      line(`M${L - 10} 19q6 -1 14 -8`) +
      line(`M${R + 10} 19q-6 -1 -14 -8`)
    )
  if (mood === 'star')
    return [L, R]
      .map(
        (x) =>
          `<circle cx="${x}" cy="${y}" r="14" fill="var(--buddy-white)"/><circle cx="${x}" cy="${y}" r="11" fill="${ink}"/><path d="M${x} ${y - 8.5}q1.4 7 8 8.5q-6.6 1.5 -8 8.5q-1.4 -7 -8 -8.5q6.6 -1.5 8 -8.5z" fill="var(--buddy-yellow)"/>`,
      )
      .join('')
  if (mood === 'sleepy')
    return [
      [L, -1],
      [R, 1],
    ]
      .map(
        ([x, d]) =>
          `<path d="M${x + 13 * d} ${y + 5}Q${x + 4 * d} ${y - 6} ${x - 12 * d} ${y + 1}A12.5 12.5 0 0 ${d < 0 ? 1 : 0} ${x + 13 * d} ${y + 5}z" fill="var(--buddy-white)"/><path d="M${x - 6} ${y + 1}a6 7 0 0 0 12 0z" fill="${ink}"/>` +
          line(`M${x + 14 * d} ${y + 6}Q${x + 4 * d} ${y - 6} ${x - 12 * d} ${y + 1}`),
      )
      .join('')
  const big = [L, R]
    .map((x) => `<circle cx="${x}" cy="${y}" r="13" fill="var(--buddy-white)"/>${pupil(x, 7.6)}`)
    .join('')
  return big
}
function mouth(mood) {
  const ink = 'var(--buddy-ink)'
  const x = 104,
    y = 50
  const st = `fill="none" stroke="${ink}" stroke-width="3.6" stroke-linecap="round" stroke-linejoin="round"`
  if (mood === 'happy' || mood === 'star' || mood === 'smile')
    return `<path d="M${x - 9} ${y - 3}h18q-1 13 -9 13t-9 -13z" fill="var(--buddy-mouth)"/><path d="M${x - 5} ${y + 7}q5 -5 10 0q-2 3 -5 3t-5 -3z" fill="var(--buddy-tongue)"/>`
  if (mood === 'sad') return `<path d="M${x - 7} ${y + 4}q7 -8 14 0" ${st}/>`
  if (mood === 'wow')
    return `<ellipse cx="${x}" cy="${y + 2}" rx="5" ry="6.5" fill="var(--buddy-mouth)"/>`
  if (mood === 'curious')
    return `<ellipse cx="${x}" cy="${y + 2}" rx="3.8" ry="4.4" fill="var(--buddy-mouth)"/>`
  if (mood === 'think') return `<path d="M${x - 2} ${y + 3}q6 1 10 -4" ${st}/>`
  if (mood === 'focus') return `<path d="M${x - 7} ${y + 1}q7 5 14 0" ${st}/>`
  if (mood === 'worry') return `<path d="M${x - 9} ${y + 3}q4.5 -6 9 0q4.5 6 9 0" ${st}/>`
  if (mood === 'sleepy')
    return `<ellipse cx="${x}" cy="${y + 4}" rx="5" ry="6" fill="var(--buddy-mouth)"/>`
  if (mood === 'sleep') return `<circle cx="${x}" cy="${y + 1}" r="3.4" fill="${ink}"/>`
  return `<path d="M${x - 10} ${y - 2}q5 7 10 0q5 7 10 0" ${st}/>`
}
const PROPS = {
  none: {},
  sprout: {
    face: '<path d="M104 4C104 -8 103 -14 104 -20" stroke="var(--buddy-stem)" stroke-width="5" fill="none" stroke-linecap="round"/><path d="M104 -18C88 -38 72 -28 74 -20C82 -10 96 -10 104 -18Z" fill="var(--buddy-leaf)"/><path d="M104 -20C112 -42 134 -36 133 -26C126 -14 112 -12 104 -20Z" fill="var(--buddy-leaf-2)"/>',
  },
  helmet: {
    face: '<path d="M68 10C68 -28 140 -28 140 10Z" fill="var(--buddy-yellow)"/><path d="M96 -20h16v30h-16z" fill="var(--buddy-yellow-2)"/><rect x="58" y="5" width="92" height="11" rx="5.5" fill="var(--buddy-yellow-3)"/>',
  },
  scarf: {
    neck: '<g transform="translate(6 2) rotate(-16 104 130)"><path d="M126 132l20 28l-14 5l-15 -24z" fill="var(--buddy-scarf-2)"/><rect x="74" y="120" width="62" height="19" rx="9.5" fill="var(--buddy-scarf)"/><path d="M90 120v19M104 120v19M118 120v19" stroke="var(--buddy-white)" stroke-width="4" opacity=".7"/></g>',
  },
  bag: {
    back: '<g transform="translate(20 0)"><rect x="112" y="106" width="50" height="60" rx="15" fill="var(--buddy-bag)"/><rect x="120" y="134" width="36" height="24" rx="8" fill="var(--buddy-bag-2)"/><rect x="117" y="95" width="42" height="15" rx="7.5" fill="var(--buddy-bag-3)"/></g>',
    neck: '<path d="M131 112q-26 8 -20 48" fill="none" stroke="var(--buddy-bag)" stroke-width="7" stroke-linecap="round"/>',
  },
}

const clamp = (v, a, b) => Math.max(a, Math.min(b, v))
// 보이는 캐릭터만 매 순간 숨 쉬고, 무게에 따라 몸·새싹·손이 한 박자 늦게 따라온다.
let seen = null
function observe(svg) {
  if (typeof IntersectionObserver === 'undefined') return
  seen ||= new IntersectionObserver((es) =>
    es.forEach((e) => e.target._rigs?.forEach((r) => (r.vis = e.isIntersecting))),
  )
  seen.observe(svg)
}
const STEP = 21
export class Rig {
  constructor(g, cfg = {}) {
    this.g = g
    this.tok = 0
    this.reduce = !!cfg.reduce
    this.still = this.reduce || !!cfg.still
    this.reset()
    this.draw(cfg)
    if (!this.still) {
      const svg = g.closest('svg')
      this.svg = svg
      ;(svg._rigs ||= []).push(this)
      observe(svg)
      this.vis = true
      this.born = performance.now() + Math.random() * 4000
      this.nextBlink = 1200 + Math.random() * 2500
      this.nextGlance = 1500 + Math.random() * 2500
      let last = performance.now()
      const tick = (t) => {
        if (this.dead) return
        const dt = Math.min(0.034, (t - last) / 1000)
        last = t
        if (this.vis && dt > 0) this.tick(dt, t)
        requestAnimationFrame(tick)
      }
      requestAnimationFrame(tick)
    }
  }
  destroy() {
    this.dead = true
    this.tok++
    if (this.svg) {
      this.svg._rigs = this.svg._rigs.filter((r) => r !== this)
      seen?.unobserve(this.svg)
    }
  }
  reset() {
    this.s = {
      x: 0,
      y: 0,
      sx: 1,
      sy: 1,
      rot: 0,
      h: 0,
      sw: 0,
      lx: 0,
      ly: 0,
      lid: 1,
      sh: 1,
      bd: 0,
      bend: 0,
      turn: 0,
      aX: 0,
      aY: 0,
      aR: 0,
      bX: 0,
      bY: 0,
      bR: 0,
      pose: { p: [...POSES.q.p], f: [...POSES.q.f], c: [...POSES.q.c] },
    }
    this.f = {
      bend: 0,
      bendV: 0,
      tip: 0,
      tipV: 0,
      hy: 0,
      hyV: 0,
      hx: 0,
      hxV: 0,
      ex: 0,
      ey: 0,
      gx: 0,
      gy: 0,
      br: 0,
      pv: 0,
      py: 0,
      vx: 0,
      pvx: 0,
      lid: 1,
    }
    this.mood = 'idle'
    this.base = 'idle'
    this.home = 'q' // 동작이 끊겨도 돌아올 자세
  }
  draw(cfg) {
    this.cfg = cfg
    const pr = PROPS[cfg.prop] || {}
    const P = (stroke, w, extra = '') =>
      `<path data-d fill="none" stroke="${stroke}" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round" ${extra}/>`
    const body =
      P('var(--buddy-dark)', 66, 'transform="translate(0 6)"') +
      P('var(--buddy-main)', 66) +
      P(
        'var(--buddy-light)',
        7,
        'data-hl transform="translate(-11 -17)" stroke-dasharray="40 400" stroke-dashoffset="-32"',
      )
    const shoe = (k) =>
      `<g data-shoe="${k}"><path d="M-10 9V-6Q-10 -11 -4 -11H5Q8 -11 9 -7Q11 -2 18 0Q25 2 25 9Z" fill="var(--buddy-dot)"/><path d="M8 -6l5 -2M10.5 -2l5 -2.5" stroke="var(--buddy-white)" stroke-width="2.6" stroke-linecap="round"/><rect x="-11" y="7" width="37" height="6" rx="3" fill="var(--buddy-white)" stroke="var(--buddy-dot-dark)" stroke-width="1.6"/></g>`
    const leg = (k) =>
      `<path data-leg="${k}" fill="none" stroke="var(--buddy-dark)" stroke-width="9" stroke-linecap="round"/>${shoe(k)}`
    const hand = (x, s) =>
      `<g data-hand="${s}"><circle cx="${x}" cy="158.5" r="11" fill="var(--buddy-dot-dark)"/><circle cx="${x}" cy="156" r="11" fill="var(--buddy-dot)"/><circle cx="${x + (s === 'l' ? 8 : -8)}" cy="149" r="4.6" fill="var(--buddy-dot)"/></g>`
    this.g.innerHTML = `<g data-pos><ellipse data-shadow cx="104" cy="227" rx="36" ry="6.5" fill="var(--buddy-ink)" opacity=".18"/><g data-dust></g><g data-hop><g data-feet>${leg('b')}${leg('a')}</g><g data-sq>${pr.back ? `<g data-neck>${pr.back}</g>` : ''}${body}${pr.neck ? `<g data-neck>${pr.neck}</g>` : ''}<g data-face><g data-cheek fill="var(--buddy-blush)"><ellipse cx="72" cy="47" rx="7" ry="4.6"/><ellipse cx="136" cy="47" rx="7" ry="4.6"/></g><g data-eyes></g><g data-mouth></g>${pr.face ? `<g data-top>${pr.face}</g>` : ''}</g>${hand(50, 'l')}${hand(158, 'r')}</g><g data-fx></g></g></g>`
    const one = (k) => this.g.querySelector(`[data-${k}]`),
      all = (k) => [...this.g.querySelectorAll(`[data-${k}]`)]
    this.el = Object.fromEntries(
      ['pos', 'shadow', 'dust', 'hop', 'sq', 'face', 'eyes', 'mouth', 'fx', 'cheek', 'top'].map(
        (k) => [k, one(k)],
      ),
    )
    this.paths = all('d')
    this.hl = all('hl')
    this.necks = all('neck')
    this.hands = all('hand')
    this.shoes = Object.fromEntries(all('shoe').map((e) => [e.dataset.shoe, e]))
    this.legs = Object.fromEntries(all('leg').map((e) => [e.dataset.leg, e]))
    this.setMood(this.mood)
    this.render()
  }
  setMood(m) {
    if (m === 'idle') m = this.base
    this.mood = m
    this.el.eyes.innerHTML = eyes(m)
    this.el.mouth.innerHTML = mouth(m)
    this.looks = [...this.el.eyes.querySelectorAll('[data-look]')]
    this.render()
  }
  tick(dt, t) {
    const s = this.s,
      f = this.f
    // 속도와 가속도: 출발할 때 몸이 뒤에 남고, 멈출 때 앞으로 쏠린다
    const y = s.y + s.bd,
      vy = clamp((y - f.py) / dt, -900, 900)
    f.py = y
    const ax = clamp((f.vx - f.pvx) / dt, -2600, 2600),
      ay = clamp((vy - f.pv) / dt, -9000, 9000)
    f.pvx = f.vx
    f.pv = vy
    f.bendV +=
      (-150 * f.bend - 11 * f.bendV - ax * 0.75 + ((s.rot - (f.prot ?? s.rot)) / dt) * 1.2) * dt
    f.bend = clamp(f.bend + f.bendV * dt, -26, 26)
    f.prot = s.rot
    f.tipV += (-190 * f.tip - 7.5 * f.tipV - ax * 1.1 + ay * 0.045 - f.bendV * 2.2) * dt
    f.tip = clamp(f.tip + f.tipV * dt, -46, 46)
    f.hyV += (-210 * f.hy - 15 * f.hyV - vy * 9) * dt
    f.hy = clamp(f.hy + f.hyV * dt, -34, 34)
    f.hxV += (-170 * f.hx - 12 * f.hxV - ax * 0.9 - f.vx * 2.2) * dt
    f.hx = clamp(f.hx + f.hxV * dt, -26, 26)
    // 눈은 톡 옮겨 가고, 가끔 다른 곳을 본다
    if (t > (this.gt ||= t + this.nextGlance)) {
      this.gt = t + 1400 + Math.random() * 3200
      const back = f.gx || f.gy
      f.gx = back ? 0 : Math.random() * 1.7 - 0.85
      f.gy = back ? 0 : Math.random() * 0.8 - 0.45
    }
    const quiet = !this.busy,
      k = 1 - Math.exp(-dt * 24)
    f.ex += (clamp(s.lx + (quiet ? f.gx : 0), -1, 1) - f.ex) * k
    f.ey += (clamp(s.ly + (quiet ? f.gy : 0), -1, 1) - f.ey) * k
    if (t > (this.bt ||= t + this.nextBlink)) {
      const u = (t - this.bt) / 190
      f.lid = u < 0.35 ? 1 - (u / 0.35) * 0.92 : u < 1 ? 0.08 + ((u - 0.35) / 0.65) * 0.92 : 1
      if (u >= 1) this.bt = t + (Math.random() < 0.2 ? 160 : 1900 + Math.random() * 3000)
    }
    f.br = Math.sin((t + this.born) / 760)
    this.render()
  }
  render() {
    const s = this.s,
      f = this.f,
      G = 226,
      SX = s.sx,
      SY = s.sy
    const br = this.still ? 0 : f.br,
      bend = s.bend + f.bend
    const at = (y) => bend * clamp((156 - y) / 120, 0, 1.15) ** 1.5
    const p = s.pose.p.map((v, i) =>
      i % 2 ? v - br * 1.1 * clamp((150 - v) / 110, 0, 1) : v + at(s.pose.p[i + 1]),
    )
    const F = [s.pose.f[0] + at(s.pose.f[1]), s.pose.f[1] - br * 1.1, s.pose.f[2] + bend * 0.45]
    const straight = clamp((s.pose.p[0] - 54) / 50, 0, 1)
    this.hl.forEach((e) => e.setAttribute('opacity', 1 - straight))
    this.el.cheek.setAttribute(
      'transform',
      `translate(104 47) scale(${1 - straight * 0.28}) translate(-104 -47)`,
    )
    const d = dOf(p)
    for (const e of this.paths) e.setAttribute('d', d)
    this.el.face.setAttribute(
      'transform',
      `translate(${F[0] - 104} ${F[1] - 34}) rotate(${F[2]} 104 34)`,
    )
    this.el.top?.setAttribute(
      'transform',
      this.cfg.prop === 'sprout'
        ? `rotate(${f.tip + br * 1.6} 104 5)`
        : `translate(0 ${-Math.max(0, f.hy) * 0.22}) rotate(${f.tip * 0.2} 104 5)`,
    )
    this.necks.forEach((e) =>
      e.setAttribute(
        'transform',
        `translate(${(p[16] - 104) * 0.6} 0) rotate(${f.tip * 0.25} 104 130)`,
      ),
    )
    this.hands.forEach((e) => {
      const l = e.dataset.hand === 'l',
        q = l ? -1 : 1
      e.setAttribute(
        'transform',
        `translate(${q * s.h * 8 + q * s.sw * 15 + f.hx + bend * 0.25} ${-s.h * 78 - Math.abs(s.sw) * 5 + f.hy * 0.6 + br * 1.5 + (l ? s.hl || 0 : s.hr || 0)})`,
      )
    })
    this.el.eyes.setAttribute(
      'transform',
      `translate(0 34) scale(1 ${Math.min(s.lid, /idle|wow|curious|focus|worry|smile/.test(this.mood) ? f.lid : 1)}) translate(0 -34)`,
    )
    const ex = this.still ? s.lx : f.ex,
      ey = this.still ? s.ly : f.ey
    this.looks?.forEach((e) => e.setAttribute('transform', `translate(${ex * 4.4} ${ey * 4.2})`))
    const bd = s.bd - br * 0.7 - 13
    this.el.sq.setAttribute(
      'transform',
      `translate(104 ${G + bd}) rotate(${s.rot}) scale(${SX} ${SY}) translate(-104 -${G})`,
    )
    // 다리: 엉덩이와 발목 사이가 가까우면 무릎이 굽는다
    const rad = (s.rot * Math.PI) / 180
    for (const k of ['a', 'b']) {
      const e = this.shoes[k]
      if (!e) continue
      const l = k === 'a',
        q = l ? -1 : 1,
        X = 104 + q * 13 + s[k + 'X'],
        Y = 213 + s[k + 'Y']
      const face = q + (1 - q) * s.turn
      e.setAttribute(
        'transform',
        `translate(${X} ${Y}) scale(${Math.abs(face) < 0.15 ? 0.15 : face} 1) rotate(${s[k + 'R']} 0 6)`,
      )
      const leg = this.legs[k]
      if (!leg) continue
      const hx0 = q * 11,
        hy0 = -50 * SY,
        hx = 104 + hx0 * Math.cos(rad) - hy0 * Math.sin(rad),
        hy = G + bd + hx0 * Math.sin(rad) + hy0 * Math.cos(rad),
        ay = Y - 8
      const dx = X - hx,
        dy = ay - hy,
        D = Math.hypot(dx, dy) || 1,
        kn = Math.sqrt(Math.max(0, 48 ** 2 - D ** 2)) * 0.95,
        side = q + (1 - q) * s.turn
      leg.setAttribute(
        'd',
        `M${hx} ${hy}Q${(hx + X) / 2 + (dy / D) * kn * side} ${(hy + ay) / 2 - (dx / D) * kn * side} ${X} ${ay}`,
      )
    }
    this.el.hop.setAttribute('transform', `translate(0 ${s.y})`)
    const k = clamp((1 + s.y / 170) * s.sh, 0.4, 1.4)
    this.el.shadow.setAttribute('rx', 38 * k)
    this.el.shadow.setAttribute('opacity', 0.19 * clamp(k, 0.45, 1))
    this.el.pos.setAttribute('transform', `translate(${s.x} 0)`)
  }
  to(target, ms = 200, ease = 'out') {
    const tok = this.tok,
      from = { ...this.s },
      a = this.s.pose,
      b = target.pose ? POSES[target.pose] : null
    if (this.reduce) ms = 0
    const pr = new Promise((res, rej) => {
      const t0 = performance.now()
      const step = (now) => {
        if (tok !== this.tok) return rej('stop')
        const k = ms ? clamp((now - t0) / ms, 0, 1) : 1,
          e = EASE[ease](k)
        for (const n in target)
          if (n !== 'pose') this.s[n] = (from[n] || 0) + (target[n] - (from[n] || 0)) * e
        if (b) {
          const m = (x, y) => x.map((v, i) => v + (y[i] - v) * e)
          this.s.pose = { p: m(a.p, b.p), f: m(a.f, b.f), c: m(a.c, b.c) }
        }
        if (this.still) this.render()
        if (k < 1) requestAnimationFrame(step)
        else res()
      }
      if (ms) requestAnimationFrame(step)
      else step(t0)
    })
    pr.catch(() => {})
    return pr
  }
  async run(fn) {
    const tok = ++this.tok
    this.el.fx.innerHTML = ''
    this.busy = true
    this.f.vx = 0
    Object.assign(this.s, {
      y: 0,
      sx: 1,
      sy: 1,
      rot: 0,
      h: 0,
      sw: 0,
      lx: 0,
      ly: 0,
      lid: 1,
      bd: 0,
      bend: 0,
      turn: 0,
      aX: 0,
      aY: 0,
      aR: 0,
      bX: 0,
      bY: 0,
      bR: 0,
      hl: 0,
      hr: 0,
      sh: 1,
    })
    // 앞 동작이 끊겼으면(고개 숙인 채로 걷지 않게) 기본 자세부터 편다
    this.to({ pose: this.home }, 110)
    try {
      await fn.call(this)
    } catch (e) {
      if (e !== 'stop') throw e
    }
    if (tok === this.tok) {
      this.busy = false
      this.f.vx = 0
    }
  }
  async pause(ms) {
    const t = this.tok
    await wait(ms)
    if (t !== this.tok) throw 'stop'
  }
  // 땅을 박차고 오르고 떨어지는 것은 포물선으로, 내려앉은 뒤에는 무릎으로 받는다
  async leap(h, end = 0) {
    const T = Math.sqrt(h) * 31
    const crouch = clamp(h * 0.22, 6, 14)
    await this.to({ bd: crouch, sy: 0.93, sx: 1.05, h: -0.12 }, 190, 'io')
    await this.to({ bd: -5, sy: 1.09, sx: 0.95, h: 0.35, aR: 24, bR: 24 }, 75, 'in')
    this.to(
      { aY: -7, bY: -4, aX: -3, bX: 3, aR: 16, bR: 10, h: 0.95, bd: 0, sy: 1.02, sx: 0.99 },
      T * 0.9,
    )
    await this.to({ y: -h }, T, 'outq')
    this.to({ aY: 0, bY: 0, aR: -4, bR: -4, h: 0.7, sy: 1.05, sx: 0.97 }, T)
    await this.to({ y: 0 }, T, 'in')
    this.puff()
    await this.to({ bd: crouch * 1.15, sy: 0.91, sx: 1.07, h: 0.1, aR: 0, bR: 0, aX: 0, bX: 0 }, 85)
    await this.to({ bd: 0, sy: 1, sx: 1, h: end }, 620, 'spring')
  }
  puff(x = 104, n = 2) {
    if (this.still) return
    const g = document.createElementNS('http://www.w3.org/2000/svg', 'g')
    this.el.dust.append(g)
    g.innerHTML = Array.from(
      { length: n * 2 },
      () => '<circle r="5" fill="var(--buddy-dust)"/>',
    ).join('')
    const t0 = performance.now(),
      cs = [...g.children]
    const f = (t) => {
      const k = (t - t0) / 460
      if (k >= 1 || this.dead) return g.remove()
      cs.forEach((e, i) => {
        const q = i % 2 ? 1 : -1,
          r = 26 + 26 * EASE.out(k) + (i >> 1) * 9
        e.setAttribute(
          'transform',
          `translate(${x + q * r} ${224 - 9 * EASE.out(k) * (1 + (i >> 1))}) scale(${(0.6 + k) * (1 - (i >> 1) * 0.3)})`,
        )
        e.setAttribute('opacity', 0.65 * (1 - k))
      })
      requestAnimationFrame(f)
    }
    requestAnimationFrame(f)
  }
  spark(n = 9) {
    if (this.reduce) return
    const cols = [
      'var(--buddy-main)',
      'var(--buddy-dot)',
      'var(--buddy-yellow)',
      'var(--road-dark)',
    ]
    this.el.fx.innerHTML = Array.from(
      { length: n },
      (_, i) => `<rect x="-9" y="-3.5" width="18" height="7" rx="3.5" fill="${cols[i % 4]}"/>`,
    ).join('')
    const els = [...this.el.fx.children],
      t0 = performance.now(),
      tok = this.tok,
      v = els.map((_, i) => ({
        a: Math.PI * (1.1 + (0.8 * i) / (n - 1)),
        s: 210 + Math.random() * 130,
        r: Math.random() * 700 - 350,
      }))
    const f = (t) => {
      const k = (t - t0) / 1000
      if (k >= 1.25 || tok !== this.tok) return void els.forEach((e) => e.remove())
      els.forEach((e, i) => {
        const q = v[i],
          dr = 0.22 + (1 - Math.exp(-2.2 * k)) / 2.2
        e.setAttribute(
          'transform',
          `translate(${104 + Math.cos(q.a) * q.s * dr} ${48 + Math.sin(q.a) * q.s * dr + 190 * k * k}) rotate(${q.r * k}) scale(1 ${Math.cos(k * 14 + i)})`,
        )
        e.setAttribute('opacity', clamp((1.25 - k) * 2.5, 0, 1))
      })
      requestAnimationFrame(f)
    }
    requestAnimationFrame(f)
  }
  right() {
    return this.run(async () => {
      await this.to({ ly: 0.3, lid: 1 }, 60)
      this.setMood('happy')
      await this.leap(62, 0.25)
      await this.leap(30)
      await this.pause(260)
      this.setMood('idle')
    })
  }
  wrong() {
    return this.run(async () => {
      this.setMood('wow')
      await this.to({ bend: -5, bd: -2 }, 120)
      this.setMood('sad')
      await this.to({ pose: 'droop', bd: 11, ly: 0.9, bend: 0, h: -0.16 }, 520, 'io')
      await this.to({ sy: 1.035, bd: 9 }, 380, 'io')
      await this.to({ sy: 0.96, bd: 13 }, 420, 'io')
      for (const q of [-7, 7, -5, 0]) await this.to({ bend: q, lx: q / 9 }, 150, 'io')
      await this.pause(140)
      this.setMood('idle')
      await this.to({ ly: -0.4, lx: 0 }, 110)
      await this.to({ pose: 'up', sy: 1.04, sx: 0.98, bd: -3, h: 0.35 }, 260, 'io')
      await this.to({ pose: this.home, sy: 1, sx: 1, bd: 0, ly: 0, h: 0 }, 620, 'spring')
    })
  }
  /** 물음표가 느낌표로 펴진다. stay면 느낌표로 남는다 */
  done({ stay = false } = {}) {
    return this.run(async () => {
      this.setMood('wow')
      await this.to({ ly: -0.8 }, 90)
      await this.pause(120)
      await this.to({ bd: 17, sy: 0.88, sx: 1.08, pose: 'droop', h: -0.2 }, 330, 'io')
      await this.pause(70)
      this.setMood('star')
      await this.to({ bd: -5, sy: 1.1, sx: 0.95, aR: 24, bR: 24 }, 70, 'in')
      this.to({ pose: 'ex', h: 1, aY: -8, bY: -4, aX: -4, bX: 4, bd: 0, sy: 1.04 }, 250)
      await this.to({ y: -84 }, 285, 'outq')
      this.spark(16)
      await this.pause(50)
      this.to({ aY: 0, bY: 0, aR: 0, bR: 0, aX: 0, bX: 0 }, 260)
      await this.to({ y: 0, sx: 1 }, 285, 'in')
      this.puff(104, 3)
      await this.to({ bd: 15, sy: 0.88, sx: 1.08, h: 0.5 }, 90)
      await this.to({ bd: 0, sy: 1, sx: 1, h: 0.6 }, 700, 'spring')
      if (stay) {
        this.base = 'star'
        this.home = 'ex'
        return
      }
      await this.pause(1000)
      this.el.fx.innerHTML = ''
      this.setMood('idle')
      await this.to({ pose: this.home, h: 0 }, 520, 'io')
    })
  }
  /** 하던 동작을 멈추고 기본 자세로 선다 */
  halt() {
    return this.run(async () => this.setMood('idle'))
  }
  /** 둘러보기 */
  look() {
    return this.run(async () => {
      // 눈이 먼저, 몸이 나중에 돌아본다
      await this.to({ lx: -1 }, 90)
      await this.to({ rot: -3.5, bend: -7, bd: 2 }, 340, 'io')
      await this.pause(620)
      await this.to({ lx: 1 }, 100)
      await this.to({ rot: 3.5, bend: 7, bX: 5 }, 460, 'io')
      await this.pause(420)
      for (let i = 0; i < 2; i++) {
        await this.to({ bR: -20 }, 110)
        await this.to({ bR: 0 }, 90, 'in')
        await this.pause(90)
      }
      await this.to({ lx: 0, ly: -1 }, 100)
      await this.to({ rot: 0, bend: 0, pose: 'up', bX: 0, bd: 0 }, 330, 'io')
      await this.pause(480)
      await this.to({ ly: 0, pose: this.home }, 420, 'io')
    })
  }
  // 걷기. move(k)가 k(0~1)만큼 실제로 옮긴다. dist는 캐릭터 크기 기준 거리라서 발이 땅에서 미끄러지지 않는다.
  walk(move = () => {}, ms = 1900, dist = 340) {
    return this.run(async () => {
      this.setMood('idle')
      const tok = this.tok,
        s = this.s
      if (this.reduce) {
        move(1)
        return
      }
      {
        const S = STEP,
          cyc = Math.max(1, Math.round((dist / (4 * S)) * 2) / 2)
        await this.to({ lx: 0.9, turn: 1, bend: 3 }, 170, 'io')
        await new Promise((res, rej) => {
          const t0 = performance.now()
          let pk = 0,
            pt = t0
          const g = (now) => {
            if (tok !== this.tok) return rej('stop')
            const u = clamp((now - t0) / ms, 0, 1)
            // 출발 가속, 등속, 멈춤 감속
            const A = 0.2,
              k =
                u < A
                  ? (u * u) / (2 * A * (1 - A))
                  : u > 1 - A
                    ? 1 - (1 - u) ** 2 / (2 * A * (1 - A))
                    : (u - A / 2) / (1 - A)
            const dt = Math.max(1, now - pt) / 1000
            if (now > pt) this.f.vx = ((k - pk) * dist) / dt
            pk = k
            pt = now
            const amp = clamp(Math.min(u, 1 - u) * 9, 0, 1),
              ph = k * cyc
            {
              for (const [n, o] of [
                ['a', 0.25],
                ['b', 0.75],
              ]) {
                const q = (ph + o) % 1,
                  home = n === 'a' ? 13 : -13 // 옆으로 벌린 발을 걸을 때는 한 줄로 모은다
                let x,
                  y = 0,
                  r
                if (q < 0.5) {
                  x = S - 4 * S * q
                  r = q < 0.08 ? -16 * (1 - q / 0.08) : q > 0.36 ? ((q - 0.36) / 0.14) * 26 : 0
                  if (r > 0) y = -r * 0.13
                } else {
                  const w = (q - 0.5) * 2,
                    e = w * w * (3 - 2 * w)
                  x = -S + 2 * S * e
                  y = -(Math.max(0, Math.sin(w * Math.PI)) ** 0.9) * 13 - 3.4 * (1 - w)
                  r = w < 0.4 ? 26 + 14 * (w / 0.4) : 40 - 56 * ((w - 0.4) / 0.6)
                }
                s[n + 'X'] = (x + home * 0.75) * amp
                s[n + 'Y'] = y * amp
                s[n + 'R'] = r * amp
              }
              const c2 = Math.cos((ph + 0.25) * 4 * Math.PI),
                sn = Math.sin((ph + 0.25) * 2 * Math.PI)
              s.bd = (2.2 + 3.4 * c2) * amp
              s.rot = 2.6 * sn * amp + 2.5 * amp
              s.sw = Math.cos((ph + 0.25) * 2 * Math.PI) * 0.95 * amp
              s.bend = 3 * amp
              s.sy = 1 - 0.018 * c2 * amp
              s.sx = 1 + 0.012 * c2 * amp
            }
            move(k)
            if (u < 1) requestAnimationFrame(g)
            else res()
          }
          requestAnimationFrame(g)
        })
      }
      this.f.vx = 0
      await this.to(
        {
          y: 0,
          bd: 0,
          sy: 1,
          sx: 1,
          rot: 0,
          h: 0,
          sw: 0,
          lx: 0,
          turn: 0,
          bend: 0,
          aX: 0,
          aY: 0,
          aR: 0,
          bX: 0,
          bY: 0,
          bR: 0,
        },
        560,
        'spring',
      )
    })
  }
}
