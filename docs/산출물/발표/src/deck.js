// 발표 화면의 넘기기·캐릭터·길. rig.js(서비스의 캐릭터)가 앞에 붙어 Rig·POSES를 쓴다.
const $ = (s, el = document) => el.querySelector(s)
const $$ = (s, el = document) => [...el.querySelectorAll(s)]
const stage = $('#stage'), slides = $$('.slide'), ROAD = 930, W = 1920
const still = location.search.includes('still') // PDF·PPT를 뽑을 때: 모두 끝 모습으로 멈춘다
const calm = () => still || document.body.classList.contains('calm')
const later = (ms) => new Promise((r) => setTimeout(r, ms))
let index = -1, step = 0, token = 0

function fit() {
  const s = still ? 1 : Math.min(innerWidth / 1920, innerHeight / 1080)
  stage.style.transform = still ? 'translate(-50%,-50%)' : `scale(${s}) translate(-960px,-540px)`
  if (still) Object.assign(stage.style, { left: 0, top: 0, transform: 'none' })
}
addEventListener('resize', fit)
fit()

/* 길: 캐릭터가 지나온 데까지만 포장된다 */
const paved = $('#paved')
const pave = (x) => paved.setAttribute('width', Math.max(0, x))

/* 캐릭터 하나가 첫 장부터 끝까지 걷는다. at = 발이 닿은 가로 자리, 키 */
const buddyEl = $('#buddy'), at = { x: -200, h: 128 }
let rig = null, prop = null, allPaved = false
const put = (x, h, left) => {
  at.x = x; at.h = h
  const k = h / 270, q = left ? -1 : 1
  buddyEl.style.transform = `translate(${x - 90 * k * q}px,${ROAD + 4 - 260 * k}px) scale(${k * q},${k})`
  if (!slides[index]?.matches('#way:not(.open)')) pave(allPaved ? W : x)
}
function dress(p) {
  if (p === prop) return
  prop = p
  rig?.destroy()
  rig = new Rig($('#buddy g'), { prop, still })
}
function feel(b, pose = b.pose || 'q') {
  const p = POSES[pose]
  rig.s.pose = { p: [...p.p], f: [...p.f], c: [...p.c] }
  rig.base = b.mood || 'idle'
  rig.setMood(rig.base)
}
async function stroll(to, h, ms, onStep) {
  const x0 = at.x, h0 = at.h, k = (h + h0) / 2 / 270, d = Math.abs(to - x0)
  if (d < 30 && h === h0) return
  const my = token
  await rig.walk((t) => { put(x0 + (to - x0) * t, h0 + (h - h0) * Math.min(1, t * 1.3), to < x0); onStep?.(at.x) }, ms || Math.min(2200, Math.max(700, (d / (330 * k + 260)) * 1000)), d / k)
  if (my === token) put(to, h) // 걷는 사이 다른 장으로 넘어갔으면 건드리지 않는다
}
const parse = (s) => Object.fromEntries((s || '').split(' ').filter(Boolean).map((p) => p.split('=')).map(([k, v]) => [k, isNaN(v) ? v : +v]))

async function buddyTo(slide, walkIn) {
  const my = ++token, b = parse(slide.dataset.buddy), gone = () => my !== token
  const signs = $$('.sign', slide)
  const light = (x) => signs.forEach((s) => s.classList.toggle('lit', Math.abs(x - s.dataset.x) < 110))
  signs.forEach((s) => s.classList.remove('lit'))
  rig.home = 'q'
  if (b.none && !slide.classList.contains('open')) {
    if (walkIn && at.x < W + 200) { await stroll(W + 260, at.h, 900); if (gone()) return }
    put(-260, 230); pave(0)
    return
  }
  const goal = b.none ? { x: 90, h: 230, mood: 'happy', tour: 1 } : b
  dress(goal.prop || 'sprout')
  allPaved = !!goal.paved
  const end = goal.tour ? 1800 : goal.x
  if (!walkIn) {
    // 걷다가 끊겨도 두 발로 바로 선다
    const pose = goal.act === 'done' ? 'ex' : goal.pose || 'q'
    rig.home = pose; rig.halt()
    put(end, goal.h); feel(goal, pose)
    if (goal.tour) signs.at(-1)?.classList.add('lit')
    return
  }
  feel({ mood: 'idle' })
  if (goal.x < at.x - 40 && at.x - goal.x > 700) {
    if (at.x < W + 150) { await stroll(W + 40 + at.h * 0.4, at.h); if (gone()) return }
    put(-goal.h * 0.4 - 20, goal.h)
  }
  await stroll(goal.x, goal.h)
  if (gone()) return
  if (goal.tour) {
    await later(300); if (gone()) return
    await stroll(end, goal.h, 5200, light); if (gone()) return
    feel(goal); rig.right()
    return
  }
  feel(goal)
  if (goal.act) {
    await later(goal.delay || 250); if (gone()) return
    rig[goal.act]?.({ stay: true })
    if (goal.act === 'wrong') { await later(3600); if (!gone()) feel(goal) }
  }
}
buddyEl.addEventListener('click', (e) => { e.stopPropagation(); rig.right() })

/* 물음표 → 길. 획의 방향을 조금씩 0으로 돌려 곧게 편다 */
const CURVES = [[26,40,26,20,38,13,51,13],[51,13,67,13,76,23,76,35],[76,35,76,50,62,54,55,60],[55,60,50,64,50,68,50,73]]
const M = 70, pts = []
for (const c of CURVES) for (let i = 0; i <= 40; i++) {
  const t = i / 40, u = 1 - t
  pts.push([0, 1].map((j) => u*u*u*c[j] + 3*u*u*t*c[j+2] + 3*u*t*t*c[j+4] + t*t*t*c[j+6]))
}
const lens = [0]
for (let i = 1; i < pts.length; i++) lens.push(lens[i-1] + Math.hypot(pts[i][0]-pts[i-1][0], pts[i][1]-pts[i-1][1]))
const TOTAL = lens.at(-1), angles = []
for (let s = 0, j = 1, prev = -Math.PI / 2; s < M; s++) {
  while (lens[j] < ((s + 0.5) / M) * TOTAL) j++
  let a = Math.atan2(pts[j][1]-pts[j-1][1], pts[j][0]-pts[j-1][0])
  while (a - prev > Math.PI) a -= 2 * Math.PI
  while (a - prev < -Math.PI) a += 2 * Math.PI
  angles.push((prev = a))
}
const way = $('#way'), line = $('#curl path'), dot = $('#curl circle')
function drawCurl(c) {
  const S = 5.8, mix = (a, b) => a + (b - a) * c
  const x = mix(W + 60, 960 - 1 * S), y = mix(ROAD, 300 + 73 * S)
  const len = (TOTAL * S + (W + 160 - TOTAL * S) * Math.pow(1 - c, 2)) / M
  const list = [[x, y]]
  for (let i = M - 1; i >= 0; i--) {
    const [px, py] = list[0]
    list.unshift([px - len * Math.cos(angles[i] * c), py - len * Math.sin(angles[i] * c)])
  }
  line.setAttribute('d', 'M' + list.map((p) => p.map((v) => v.toFixed(1)).join(' ')).join('L'))
  line.setAttribute('stroke-width', mix(64, 25 * S))
  line.setAttribute('stroke', '#ff6a2b')
  line.setAttribute('opacity', Math.min(1, c * 12))
  dot.setAttribute('cx', mix(W + 160, 960 - 1 * S)); dot.setAttribute('cy', mix(ROAD - 60, 300 + 94 * S))
  dot.setAttribute('r', 10.5 * S); dot.setAttribute('fill', '#2f55f2')
}
let curlRun = 0
async function curl(open, animate) {
  const my = ++curlRun
  if (!animate || calm()) return drawCurl(open ? 0 : 1)
  const t0 = performance.now()
  await new Promise((res) => {
    const f = (t) => {
      if (my !== curlRun) return res()
      const k = Math.min(1, (t - t0) / 1500), e = k < 0.5 ? 4 * k ** 3 : 1 - (2 - 2 * k) ** 3 / 2
      drawCurl(open ? 1 - e : e)
      k < 1 ? requestAnimationFrame(f) : res()
    }
    requestAnimationFrame(f)
  })
}

/* 숫자 · 타자 */
function counts(slide) {
  $$('[data-count]', slide).forEach((el) => {
    const to = +el.dataset.count, dec = +el.dataset.dec, fmt = (v) => v.toFixed(dec)
    if (calm()) return (el.textContent = fmt(to))
    const t0 = performance.now() + 400
    const f = (t) => {
      if (slides[index] !== slide) return (el.textContent = fmt(to))
      const p = Math.max(0, Math.min(1, (t - t0) / 1100))
      el.textContent = fmt(to * (1 - (1 - p) ** 4))
      if (p < 1) requestAnimationFrame(f)
    }
    f(performance.now())
  })
}
let typing = 0
function type(slide) {
  clearInterval(typing)
  const el = $('[data-type]', slide)
  if (!el) return
  const text = el.dataset.type
  if (calm()) return (el.textContent = text)
  let i = -12
  el.textContent = ''
  typing = setInterval(() => { el.textContent = text.slice(0, Math.max(0, ++i)); if (i >= text.length) clearInterval(typing) }, 70)
}

/* Q&A: 만든 방법이 천천히 올라간다 */
const qa = $('#qa'), credits = $('.credits'), roll = $('.roll')
let rolling = null
function credit(on) {
  rolling?.cancel(); rolling = null
  credits.classList.toggle('on', on && !still)
  if (still) credits.remove()
  if (on && !calm()) {
    const h = roll.scrollHeight
    rolling = roll.animate([{ transform: 'translateY(760px)' }, { transform: `translateY(${-h - 40}px)` }], { duration: (h + 800) * 17, iterations: Infinity })
  }
}

/* 넘기기 */
const stepsOf = (s) => $$('.step', s).length
const showSteps = (s) => $$('.step', s).forEach((e, i) => e.classList.toggle('on', i < step))
const move = (d) => { if (slides[index] === way) return void unfold(d > 0); step += d; showSteps(slides[index]) }
function go(to, { all = false, walk = true } = {}) {
  to = Math.max(0, Math.min(slides.length - 1, to))
  if (to === index) return
  index = to
  const s = slides[index]
  step = all ? stepsOf(s) : 0
  slides.forEach((el, i) => { el.classList.toggle('active', i === index); el.classList.toggle('past', i < index) })
  if (s === way) { way.classList.toggle('open', step > 0); way.classList.toggle('signs-on', step > 0); curl(step > 0, false) }
  way.classList.toggle('settled', s === way && step > 0)
  showSteps(s)
  sky(s)
  buddyEl.classList.toggle('behind', s.matches('.hero, .cover, .center'))
  counts(s); type(s); credit(s === qa)
  $('.no').textContent = s.classList.contains('backup') ? '' : `${index + 1} / ${slides.indexOf(qa) + 1}`
  history.replaceState(null, '', '#' + (index + 1))
  buddyTo(s, walk && !calm())
}
function sky(s) {
  const night = s.dataset.sky === 'night' && !(s === way && step > 0)
  stage.classList.toggle('dark', night); stage.classList.toggle('day', !night)
  stage.classList.toggle('no-road', s === way && (step === 0 || !calm()) && !s.matches('.settled'))
}
async function unfold(open) {
  step = open ? 1 : 0
  way.classList.toggle('open', open); way.classList.toggle('signs-on', open)
  const my = ++token
  if (!open) { put(-260, 230); pave(0) }
  setTimeout(() => my === token && sky(way), open && !calm() ? 700 : 0)
  setTimeout(() => my === token && stage.classList.toggle('no-road', !open), open && !calm() ? 1400 : 0)
  await curl(open, true)
  if (my === token) buddyTo(way, open && !calm())
}
/* DEMO 장: scripts/present.mjs로 띄웠으면 다음을 누를 때 배포 사이트 시연을 켜고, 끝나면 다음 장으로 간다. 켜지 못하면 V로 예비 영상 */
let demoing = false, demoDone = false
async function runDemo() {
  demoing = true
  say('시연을 켜는 중')
  const ok = await window.__wayDemo().catch(() => false)
  demoing = false; demoDone = true
  if (ok) { say(''); go(index + 1) } else say('시연을 켜지 못했어요. V를 누르면 예비 영상이 나와요')
}
const say = (t) => { $('#say').textContent = t }
const movie = $('#movie')
function play(on) {
  if (!on) { movie.pause(); movie.style.display = 'none'; return }
  say(''); movie.src ||= encodeURI('시연-예비영상.webm'); movie.currentTime = 0; movie.style.display = 'block'
  movie.play().catch(() => { movie.style.display = 'none'; say('예비 영상 파일이 없어요 (시연-예비영상.webm)') })
}
movie.addEventListener('ended', () => { play(false); demoDone = true; go(index + 1) })
const playing = () => movie.style.display === 'block'
const isBackup = () => slides[index].classList.contains('backup')
const next = () => {
  if (demoing) return
  if (playing()) { play(false); demoDone = true; return go(index + 1) }
  if (slides[index].matches('.demo') && window.__wayDemo && !demoDone) return void runDemo()
  say('')
  if (step < stepsOf(slides[index])) move(1)
  else if (isBackup()) go(slides.indexOf(qa), { walk: false })
  else if (slides[index] !== qa) go(index + 1)
}
const prev = () => {
  if (demoing) return
  if (playing()) return play(false)
  say(''); demoDone = false
  if (step > 0) move(-1)
  else if (isBackup()) go(slides.indexOf(qa), { walk: false })
  else go(index - 1, { all: true, walk: false })
}
window.deck = { go, next, prev, count: slides.length, put, get index() { return index }, rig: () => rig }

let t0 = 0
setInterval(() => {
  if (!t0) return
  const s = Math.floor((Date.now() - t0) / 1000)
  $('#timer').textContent = `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`
}, 250)
const full = () => (document.fullscreenElement ? document.exitFullscreen() : document.documentElement.requestFullscreen())
const toggle = (sel) => { const e = $(sel), on = getComputedStyle(e).display === 'none'; e.style.display = on ? 'block' : 'none'; return on }
addEventListener('keydown', (e) => {
  if (e.ctrlKey || e.metaKey || e.altKey) return
  const k = e.key.length === 1 ? e.key.toLowerCase() : e.key
  const code = e.code.startsWith('Key') ? e.code.slice(3).toLowerCase() : k
  if (['ArrowRight', 'ArrowDown', 'PageDown', 'Enter', ' '].includes(k)) next()
  else if (['ArrowLeft', 'ArrowUp', 'PageUp', 'Backspace'].includes(k)) prev()
  else if (k === 'Home') go(0)
  else if (k === 'End' || code === 'q') go(slides.indexOf(qa))
  else if (/^[1-4]$/.test(k)) go(slides.findIndex((s) => s.id === 'x' + k), { walk: false })
  else if (code === 'f') full()
  else if (code === 'b' || k === '.') toggle('#black')
  else if (code === 'm') document.body.classList.toggle('calm')
  else if (code === 't') t0 = toggle('#timer') ? Date.now() : 0
  else if (code === 'j') rig.right()
  else if (code === 'v' && slides[index].matches('.demo') && !demoing) play(!playing())
  else if (code === 'h' || k === '?') $('#help').classList.toggle('on')
  else if (k === 'Escape') $('#help').classList.remove('on')
  else return
  e.preventDefault()
})
addEventListener('click', (e) => {
  if (e.target.closest('#help')) return $('#help').classList.remove('on')
  if (!e.target.closest('#ui')) next()
})
addEventListener('contextmenu', (e) => { e.preventDefault(); prev() })
$('#ui').addEventListener('click', (e) => {
  const a = e.target.closest('button')?.dataset.a
  e.target.closest('button')?.blur()
  if (a) ({ next, prev, full, help: () => $('#help').classList.toggle('on') })[a]()
})
let moved = 0
addEventListener('pointermove', () => { document.body.classList.add('mouse'); clearTimeout(moved); moved = setTimeout(() => document.body.classList.remove('mouse'), 1800) })
let touch = 0
addEventListener('touchstart', (e) => (touch = e.touches[0].clientX), { passive: true })
addEventListener('touchend', (e) => { const d = e.changedTouches[0].clientX - touch; if (Math.abs(d) > 60) d < 0 ? next() : prev() })

if (matchMedia('(prefers-reduced-motion: reduce)').matches || still) document.body.classList.add('calm')
dress('sprout')
const start = Math.max(1, +location.hash.slice(1) || 1) - 1
document.fonts.ready.then(() => go(start, { all: still || start > 0, walk: start === 0 }))
