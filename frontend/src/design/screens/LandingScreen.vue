<template>
  <div class="wc" style="display: contents" data-view="landing">
    <div
      :ref="d.root"
      :style="`position:relative;height:100vh;min-height:640px;overflow:${d.ov};background:#EDF2F1;color:#10262E;font-family:'Noto Sans KR Variable','Apple SD Gothic Neo',sans-serif;font-size:16px;line-height:1.5`"
    >
      <header
        style="
          position: absolute;
          inset: 0 0 auto 0;
          display: flex;
          align-items: center;
          height: 64px;
          padding: 0 20px;
          gap: 10px;
          font-weight: 900;
          font-size: 20px;
          letter-spacing: -0.03em;
          z-index: 2;
        "
      >
        <svg
          aria-hidden="true"
          width="32"
          height="32"
          viewBox="8 -8 156 132"
          fill="none"
          stroke-width="20"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path
            d="M24 38C24 18 40 6 60 6C80 6 94 20 94 37C94 54 80 58 70 64C62 69 60 74 60 80"
            stroke="#1F46F0"
          ></path>
          <path d="M60 98Q60 110 72 110H116" stroke="#FF5C1A"></path>
          <circle cx="148" cy="110" r="12" fill="#FF5C1A"></circle></svg
        ><span>왜이코드</span
        ><span
          lang="en"
          class="wy"
          style="
            flex: 1;
            min-width: 0;
            overflow: hidden;
            white-space: nowrap;
            font-weight: 500;
            color: #4c6470;
          "
          >WayCode</span
        ><RouterLink
          :to="L['Login']"
          style="
            min-height: 44px;
            display: flex;
            align-items: center;
            padding: 0 14px;
            font-size: 16px;
            font-weight: 700;
            letter-spacing: 0;
            text-decoration: none;
          "
          >로그인</RouterLink
        ><RouterLink
          :to="L['Join']"
          style="
            min-height: 44px;
            display: flex;
            align-items: center;
            padding: 0 18px;
            font-size: 16px;
            font-weight: 700;
            letter-spacing: 0;
            text-decoration: none;
            background: #fff;
            border-radius: 22px;
            white-space: nowrap;
          "
          >회원가입</RouterLink
        >
      </header>
      <main :style="`position:relative;height:${d.tall}px`">
        <svg
          aria-hidden="true"
          :width="d.w"
          :height="d.tall"
          style="position: absolute; left: 0; top: 0; pointer-events: none"
          fill="none"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path
            class="draw"
            pathLength="1"
            :d="d.mark"
            :stroke="d.markC"
            :stroke-width="d.sw"
          ></path>
          <path
            class="draw draw2"
            pathLength="1"
            :d="d.way"
            stroke="#FF5C1A"
            :stroke-width="d.rw"
          ></path>
          <path
            pathLength="1"
            :d="d.way"
            stroke="#10262E"
            :stroke-width="d.rw"
            :stroke-dasharray="d.inkD"
            :opacity="d.inkO"
          ></path>
          <template v-for="(p, pIndex) in d.stops" :key="pIndex">
            <circle
              :cx="p.x"
              :cy="p.y"
              :r="p.r"
              fill="#fff"
              :stroke="p.s"
              stroke-width="6"
            ></circle>
          </template>
        </svg>
        <!-- 큰 물음표를 잡는 곳 (장식 동작이라 읽지 않는다) -->
        <div
          aria-hidden="true"
          data-testid="landing-tug"
          :style="`position:absolute;left:${d.tX}px;top:${d.tY}px;width:${d.tW}px;height:${d.tH}px;z-index:3;cursor:grab;touch-action:pan-y`"
          @pointerdown="tug"
        ></div>
        <h1
          :style="`position:absolute;margin:0;left:${d.hx}px;top:${d.hy}px;font-size:${d.fs}px;font-weight:900;letter-spacing:-.06em;line-height:1.2;white-space:nowrap`"
        >
          <span :ref="d.title">왜 이 코드</span
          ><span
            style="
              position: absolute;
              width: 1px;
              height: 1px;
              overflow: hidden;
              clip-path: inset(50%);
            "
            >?</span
          >
        </h1>
        <div
          :style="`position:absolute;left:${d.fx}px;top:${d.fy}px;width:${d.fw}px;display:${d.fd};flex-wrap:wrap;align-items:center;gap:0 22px`"
        >
          <p
            :style="`flex:1 0 100%;margin:0 0 ${d.fg}px;font-size:${d.ps}px;font-weight:700;line-height:1.45;letter-spacing:-.02em`"
          >
            AI가 써 준 내 코드, 이제 내가 설명해요.
          </p>
          <RouterLink
            :to="L['Join']"
            :style="`display:inline-flex;align-items:center;justify-content:center;gap:12px;box-sizing:border-box;width:${d.bw};height:${d.bh}px;border-radius:34px;padding:0 34px;background:#FF5C1A;font-size:21px;font-weight:900;letter-spacing:-.02em;text-decoration:none;white-space:nowrap`"
            >내 코드 분석하기<svg
              aria-hidden="true"
              width="24"
              height="24"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="3"
              stroke-linecap="round"
              stroke-linejoin="round"
            >
              <path d="M4 12H20M14 6l6 6-6 6"></path></svg
          ></RouterLink>
          <div style="display: flex; flex-wrap: wrap; gap: 0 24px; margin-top: 6px">
            <RouterLink
              :to="L['Try']"
              style="padding: 9px 0; font-size: 17px; font-weight: 700; text-underline-offset: 5px"
              >샘플 기능 따라가 보기</RouterLink
            ><RouterLink
              :to="L['Sample']"
              style="padding: 9px 0; font-size: 17px; font-weight: 700; text-underline-offset: 5px"
              >샘플 분석 둘러보기</RouterLink
            >
          </div>
        </div>
        <section
          :aria-label="d.s0.t"
          class="sc"
          :style="`position:absolute;left:${d.s0.x}px;top:${d.s0.y}px;width:${d.s0.w}px;height:${d.s0.h}px;animation-delay:${d.s0.d}s;display:flex;flex-direction:column;justify-content:${d.just};gap:14px`"
        >
          <div style="flex: 1; min-height: 0"><DcSlabs name="Slabs"></DcSlabs></div>
        </section>
        <section
          :aria-label="d.s1.t"
          class="sc"
          :style="`position:absolute;left:${d.s1.x}px;top:${d.s1.y}px;width:${d.s1.w}px;height:${d.s1.h}px;animation-delay:${d.s1.d}s;display:flex;flex-direction:column;justify-content:${d.just};gap:14px`"
        >
          <div
            :style="`background:#10262E;color:#E9F0F1;border-radius:18px;padding:${d.cp}px 0;font-family:'JetBrains Mono',monospace;font-size:${d.cfs}px;line-height:${d.lhc};overflow:hidden;white-space:pre`"
          >
            <div style="padding: 0 18px; opacity: 0.6">if (!passwordEncoder</div>
            <div style="padding: 0 18px; background: rgba(255, 92, 26, 0.36)">
              .<strong>matches</strong>(…)) {
            </div>
            <div style="padding: 0 18px; opacity: 0.6">throw … 401</div>
          </div>
          <div aria-live="polite" style="display: flex; flex-direction: column">
            <template v-for="(y, yIndex) in d.whys" :key="yIndex"
              ><div class="drop" style="position: relative; padding: 0 0 12px 34px">
                <svg
                  aria-hidden="true"
                  width="20"
                  height="100%"
                  style="position: absolute; left: 2px; top: 0; overflow: visible"
                >
                  <line x1="10" y1="0" x2="10" y2="100%" stroke="#1F46F0" stroke-width="6"></line>
                  <circle
                    cx="10"
                    cy="13"
                    r="8"
                    fill="#fff"
                    stroke="#1F46F0"
                    stroke-width="5"
                  ></circle></svg
                ><strong style="display: block; color: #1f46f0; font-size: 17px">{{ y.q }}</strong
                ><span style="font-size: 17px">{{ y.a }}</span>
              </div></template
            >
          </div>
          <div>
            <button
              type="button"
              @click="d.why($event)"
              style="
                min-height: 48px;
                border: 0;
                border-radius: 24px;
                padding: 0 22px;
                font-weight: 800;
                font-size: 17px;
                display: inline-flex;
                align-items: center;
                gap: 8px;
                white-space: nowrap;
                background: #1f46f0;
                color: #fff;
              "
            >
              {{ d.whyT }}
            </button>
          </div>
        </section>
        <section
          :aria-label="d.s2.t"
          class="sc"
          :style="`position:absolute;left:${d.s2.x}px;top:${d.s2.y}px;width:${d.s2.w}px;height:${d.s2.h}px;animation-delay:${d.s2.d}s;display:flex;flex-direction:column;justify-content:${d.just};gap:0`"
        >
          <div
            :style="`background:#10262E;color:#E9F0F1;border-radius:18px;padding:14px 18px;font-family:'JetBrains Mono',monospace;font-size:${d.cfs}px;line-height:1.7;overflow:hidden;white-space:pre`"
          >
            <span style="color: #9db4ff">return</span> authService<br />&nbsp;&nbsp;.login(request);
          </div>
          <svg
            aria-hidden="true"
            viewBox="0 0 220 40"
            width="100%"
            height="40"
            preserveAspectRatio="none"
            fill="none"
            stroke-width="7"
            stroke-linecap="round"
          >
            <path
              :d="d.gp"
              :stroke="d.gc"
              vector-effect="non-scaling-stroke"
              :stroke-dasharray="d.gd"
            ></path>
          </svg>
          <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 8px">
            <template v-for="(g, gIndex) in d.gs" :key="gIndex"
              ><button
                type="button"
                @click="g.go($event)"
                :aria-pressed="g.on"
                :style="`min-height:52px;border:4px solid ${g.bd};border-radius:26px;background:${g.bg};padding:0 4px;font-weight:800;font-size:15px;letter-spacing:-.02em;white-space:nowrap`"
              >
                {{ g.t }}
              </button></template
            >
          </div>
          <p
            role="status"
            style="margin: 10px 0 0; font-size: 17px; font-weight: 700; white-space: nowrap"
          >
            {{ d.gm }}
          </p>
        </section>
        <section
          :aria-label="d.s3.t"
          class="sc"
          :style="`position:absolute;left:${d.s3.x}px;top:${d.s3.y}px;width:${d.s3.w}px;height:${d.s3.h}px;animation-delay:${d.s3.d}s;display:flex;flex-direction:column;justify-content:${d.just};gap:14px`"
        >
          <p
            :style="`margin:0;font-size:${d.askFs}px;font-weight:900;line-height:1.25;letter-spacing:-.04em;color:#1F46F0`"
          >
            왜 equals가 아니라 matches예요?
          </p>
          <template v-if="d.said"
            ><p class="drop" style="margin: 0; font-size: 17px; font-weight: 500">
              “DB에는 해시만 있어서, 글자를 그대로 비교하면 늘 달라요.”
            </p></template
          >
          <div style="display: flex; align-items: center; gap: 14px">
            <button
              type="button"
              @click="d.say($event)"
              aria-label="예시 답 보기"
              style="
                width: 64px;
                height: 64px;
                flex: none;
                border: 0;
                border-radius: 32px;
                background: #ff5c1a;
                display: grid;
                place-items: center;
              "
            >
              <svg
                aria-hidden="true"
                width="30"
                height="30"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2.2"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path
                  d="M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3"
                ></path>
              </svg></button
            ><template v-if="d.rec"
              ><span style="display: flex; align-items: center; gap: 5px; height: 48px"
                ><template v-for="(v, vIndex) in d.wave" :key="vIndex"
                  ><span
                    class="bar"
                    :style="`width:7px;height:${v.h}px;border-radius:4px;background:#FF5C1A;animation-delay:${v.d}s`"
                  ></span></template></span></template
            ><template v-if="d.said"
              ><span
                class="drop"
                style="
                  background: #ffd9c7;
                  border-radius: 20px;
                  padding: 7px 14px;
                  font-weight: 700;
                  font-size: 15px;
                "
                >근거 있음</span
              ></template
            >
          </div>
        </section>
        <template v-for="(c, cIndex) in d.caps" :key="cIndex"
          ><div :style="`position:absolute;left:${c.x}px;top:${c.y}px`">
            <h2
              :style="`margin:0;font-size:${c.fs}px;font-weight:900;letter-spacing:-.04em;line-height:1.25`"
            >
              {{ c.t }}
            </h2>
            <p style="margin: 0; font-size: 16px; color: #3b525d; white-space: nowrap">{{ c.s }}</p>
          </div></template
        >
      </main>
    </div>
  </div>
</template>

<script setup>
// SC-01 랜딩 (UX-16 시안 12-23 Landing). 자리 계산은 시안 코드 그대로.
import { computed, onBeforeUnmount, reactive } from 'vue'
import { RouterLink } from 'vue-router'
import DcSlabs from './DcSlabs.vue'
import { curlUp, CURL_UP_LENGTH } from '../chrome/curl'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { L } from '../links'
import '../design.css'

const YS = [
  ['왜 equals가 아니에요?', 'DB에는 해시만 있어요.'],
  ['왜 해시로 둬요?', 'DB가 새도 비밀번호는 안 보여요.'],
]
const CAP = [
  ['지도', '코드가 지나는 길을 봐요'],
  ['왜?', '모르는 줄을 눌러요'],
  ['확인', '다음 파일을 맞혀요'],
  ['면접', '직접 답해요'],
]

// g2: 물음표를 당긴 만큼 (0 말림 ~ 1 다 펴짐), th: 당기는 손 방향
const z = reactive({ W: 1440, H: 900, tw: 0, y: 1, g: -1, talk: 2, g2: 0, th: Math.PI / 2 })
const reduced = useReducedMotion()
let el = null
let tl = null
let ro = null
let tm = 0

function size() {
  if (!el) return
  const W = el.clientWidth
  const H = el.clientHeight
  const tw = tl?.offsetWidth ?? 0
  if (W && (W !== z.W || H !== z.H || tw !== z.tw)) Object.assign(z, { W, H, tw })
}
function root(e) {
  if (e === el) return
  ro?.disconnect()
  el = e
  if (!e || typeof ResizeObserver === 'undefined') return
  ro = new ResizeObserver(size)
  ro.observe(e)
  if (tl) ro.observe(tl)
  document.fonts?.ready.then(size)
}
function title(e) {
  if (e === tl) return
  tl = e
  if (!e) return
  e.style.display = 'inline-block'
  ro?.observe(e)
  size()
}
onBeforeUnmount(() => {
  ro?.disconnect()
  clearTimeout(tm)
  clearTimeout(tb)
  cancelAnimationFrame(rf)
})

// 큰 물음표를 당기면 펴지고, 당긴 만큼 길이 진하게 채워진다. 놓으면 끝까지 갔다가 다시 물음표로 돌아온다
let base = { x: 0, y: 0, l: 1 }
let rf = 0
let tb = 0
function roll(to, ms, then) {
  cancelAnimationFrame(rf)
  if (reduced.value) {
    z.g2 = to
    then?.()
    return
  }
  const from = z.g2
  const t0 = performance.now()
  const frame = (t) => {
    const p = Math.min(1, Math.max(0, (t - t0) / ms))
    z.g2 = from + (to - from) * (1 - Math.pow(1 - p, 3))
    if (p < 1) rf = requestAnimationFrame(frame)
    else then?.()
  }
  rf = requestAnimationFrame(frame)
}
function tug(event) {
  if (event.button || !el) return
  const handle = event.currentTarget
  const rect = el.getBoundingClientRect()
  const { x, y, l } = base
  const sx = event.clientX
  const sy = event.clientY
  const d0 = Math.hypot(sx - rect.left - x, sy - rect.top + el.scrollTop - y)
  let pulled = 0
  cancelAnimationFrame(rf)
  clearTimeout(tb)
  handle.setPointerCapture(event.pointerId)
  const move = (e) => {
    const px = e.clientX - rect.left - x
    const py = e.clientY - rect.top + el.scrollTop - y
    if (Math.hypot(e.clientX - sx, e.clientY - sy) < 4) return
    pulled = Math.max(0, Math.min(1, (Math.hypot(px, py) - d0) / Math.max(40, l - d0)))
    let th = Math.atan2(-py, -px)
    if (th < -Math.PI / 2) th += 2 * Math.PI
    z.g2 = pulled
    z.th = th
  }
  const off = () => {
    handle.removeEventListener('pointermove', move)
    handle.removeEventListener('pointerup', up)
    handle.removeEventListener('pointercancel', cancel)
  }
  // 살짝 당기면 되감고, 누르거나 많이 당기면 끝까지 폈다가 돌아온다
  const up = () => {
    off()
    if (pulled > 0 && pulled < 0.25) roll(0, 300)
    else roll(1, 200 + 700 * (1 - pulled), () => (tb = setTimeout(() => roll(0, 760), 700)))
  }
  const cancel = () => {
    off()
    roll(0, 300)
  }
  handle.addEventListener('pointermove', move)
  handle.addEventListener('pointerup', up)
  handle.addEventListener('pointercancel', cancel)
}
function say() {
  clearTimeout(tm)
  z.talk = 1
  tm = setTimeout(() => (z.talk = 2), 1700)
}

const d = computed(() => {
  // 1100px보다 좁거나 아주 낮으면 세로로 쌓고, 낮은 큰 화면(lo)은 조금 줄인다
  const m = z.W < 1100 || z.H < 520
  const lo = !m && z.H < 720
  const w = Math.min(z.W, 2000)
  const H = z.H
  const hx = m ? 20 : 64
  const fs = m
    ? Math.min(z.W < 760 ? 92 : 76, w * 0.172)
    : Math.min(w * 0.088, H * (lo ? 0.12 : 0.145))
  const hy = m ? 76 : 64 + H * (lo ? 0.012 : 0.032)
  const tw = z.tw || fs * 3.9
  // 물음표: 로고와 같은 획. 점 자리에서 주황 길이 시작한다
  const k = (fs * 0.78) / 92
  const qx = hx + tw + fs * 0.02
  const qy = hy + fs * 0.2
  const P = (x, y) => `${(qx + (x - 14) * k).toFixed(1)} ${(qy + y * k).toFixed(1)}`
  const mark = `M${P(24, 38)}C${P(24, 18)} ${P(40, 6)} ${P(60, 6)}C${P(80, 6)} ${P(94, 20)} ${P(94, 37)}C${P(94, 54)} ${P(80, 58)} ${P(70, 64)}C${P(62, 69)} ${P(60, 74)} ${P(60, 78)}`
  const sx = qx + 46 * k
  const sy = qy + 104 * k
  const y1 = hy + fs * 1.42
  const r = m ? 18 : 30
  const Lx = m ? 26 : 72
  const rw = m ? 10 : 16
  const x0 = 128
  const cw = (w - x0 - 40) / 4.4
  const cx = (i) => x0 + (i ? cw * (i + 0.4) : 0)
  const y2 = H - (lo ? 96 : 128)
  const top = y1 + 34
  const sh = y2 - (lo ? 26 : 40) - top
  const fx = m ? 58 : Math.max(sx + fs * 0.62, w * (lo ? 0.42 : 0.54))
  const mh = [330, 270, 190, 250]
  const my = [0, 1, 2, 3].map((i) => y1 + 260 + mh.slice(0, i).reduce((a, b) => a + b + 84, 0))
  const tall = m ? my[3] + 84 + mh[3] + 60 : H
  const way =
    `M${sx} ${sy}V${y1 - r}Q${sx} ${y1} ${sx - r} ${y1}H${Lx + r}Q${Lx} ${y1} ${Lx} ${y1 + r}` +
    (m ? `V${tall + 20}` : `V${y2 - r}Q${Lx} ${y2} ${Lx + r} ${y2}H${z.W + 40}`)
  const bx = qx + 46 * k
  const by = qy + 78 * k
  base = { x: bx, y: by, l: CURL_UP_LENGTH * k }
  // 길이 채워진 만큼 지난 역은 진해진다
  const la = y1 - sy + sx - Lx
  const lt = m ? la + tall + 20 - y1 : la + y2 - y1 + z.W + 40 - Lx
  const passed = (i) =>
    z.g2 > 0 && z.g2 >= (m ? la + my[i] + 22 - y1 : la + y2 - y1 + cx(i) + 14 - Lx) / lt
  const s = CAP.map((c, i) =>
    m
      ? {
          t: c[0],
          x: 58,
          y: my[i] + 72,
          w: Math.min(w - 78, i ? 620 : 400),
          h: mh[i],
          d: 1 + i * 0.3,
        }
      : {
          t: c[0],
          x: cx(i),
          y: top,
          w: (i ? cw : cw * 1.4) - 32,
          h: sh,
          d: (1.5 + i * 0.38).toFixed(2),
        },
  )
  return {
    app: {},
    root,
    title,
    w: z.W,
    tall,
    ov: m ? 'auto' : 'hidden',
    hx,
    hy,
    fs,
    mark: z.g2 ? curlUp(1 - z.g2, bx, by, k, z.th) : mark,
    markC: z.g2 > 0.6 ? '#FF5C1A' : '#1F46F0',
    way,
    inkD: `${z.g2} 2`,
    inkO: z.g2 ? 1 : 0,
    tX: qx - 6,
    tY: qy - 8,
    tW: 98 * k,
    tH: 92 * k,
    lhc: lo ? 1.7 : 2.1,
    cp: lo ? 10 : 16,
    fd: lo ? 'flex' : 'block',
    bh: lo ? 56 : 68,
    sw: 20 * k,
    rw,
    fx,
    fy: m ? y1 + 26 : hy + fs * 0.1,
    fw: m ? w - 78 : w - fx - 48,
    fg: m ? 14 : 16,
    ps: m ? 18 : Math.min(25, w * 0.0172),
    bw: m && w < 600 ? '100%' : 'auto',
    s0: s[0],
    s1: s[1],
    s2: s[2],
    s3: s[3],
    just: m ? 'flex-start' : 'flex-end',
    stops: CAP.map((c, i) => ({
      ...(m ? { x: Lx, y: my[i] + 22, r: 11 } : { x: cx(i) + 14, y: y2, r: 14 }),
      s: passed(i) ? '#10262E' : '#FF5C1A',
    })),
    caps: CAP.map((c, i) => ({
      t: c[0],
      s: c[1],
      fs: m ? 28 : 30,
      x: m ? 58 : cx(i),
      y: m ? my[i] : y2 + (lo ? 14 : 24),
    })),
    // 낮은 화면에는 지금 것 하나만
    whys: (lo ? YS.slice(z.y - 1, z.y) : YS.slice(0, z.y)).map(([q, a]) => ({ q, a })),
    why: () => (z.y = z.y < 2 ? 2 : 1),
    whyT: z.y < 2 ? '왜? 한 번 더' : '처음부터',
    gs: ['AuthService', 'StudyService'].map((t, i) => ({
      t,
      on: z.g === i,
      go: () => (z.g = i),
      bd: z.g === i ? (i ? '#1F46F0' : '#FF5C1A') : 'transparent',
      bg: z.g === 0 && !i ? '#FFD9C7' : '#fff',
    })),
    gp: z.g < 0 ? 'M110 4V34' : z.g ? 'M110 4C110 24 165 16 165 38' : 'M110 4C110 24 55 16 55 38',
    gc: z.g < 0 ? '#C0CDCF' : z.g ? '#1F46F0' : '#FF5C1A',
    gd: z.g < 0 ? '1 12' : 'none',
    gm: z.g < 0 ? '다음은 어디로 갈까요?' : z.g ? '한 번 더 볼까요?' : '맞아요. 이어졌어요',
    cfs: !m && (w < 1420 || lo) ? 13 : 15,
    askFs: m ? 26 : Math.min(32, w * 0.0215),
    say,
    rec: z.talk === 1,
    said: z.talk === 2,
    wave: [18, 32, 44, 26, 48, 34, 22, 38].map((h, i) => ({ h, d: (i * -0.13).toFixed(2) })),
  }
})
</script>
