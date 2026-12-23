// 발표 화면(HTML)을 PDF와 PPT로 옮긴다: node export.mjs <pptxgenjs·pdf-lib가 있는 폴더>
// PPT의 글과 상자는 고칠 수 있는 것으로, 캐릭터는 움직이는 그림(GIF)으로 넣는다. Python + Pillow가 필요하다 (GIF 묶기)
import { createRequire } from 'node:module'
import { execFileSync } from 'node:child_process'
import { mkdirSync, rmSync, readFileSync, writeFileSync } from 'node:fs'
import { fileURLToPath, pathToFileURL } from 'node:url'
import path from 'node:path'
import { slides } from './slides.mjs'

const tools = path.resolve(process.argv[2]), T = path.join(tools, 'frames')
const lib = createRequire(path.join(tools, 'package.json'))
const PptxGen = lib('pptxgenjs'), JSZip = lib('jszip'), { PDFDocument } = lib('pdf-lib')
const { chromium } = createRequire(new URL('../../../../frontend/package.json', import.meta.url))('playwright')
const out = (n) => fileURLToPath(new URL('../' + n, import.meta.url))
const url = pathToFileURL(out('왜이코드-발표.html')).href
const qa = slides.findIndex((s) => s.id === 'qa'), way = slides.findIndex((s) => s.id === 'way')
// 물음표 장은 PPT·PDF에서 두 장(물음표 → 길), 맨 끝에 Q&A를 한 번 더 둔다
const pages = slides.flatMap((s, i) => (i === way ? [{ i, open: false }, { i, open: true }] : [{ i }])).concat({ i: qa })
const opt = (i) => Object.fromEntries(slides[i].buddy.split(' ').map((p) => p.split('=')))
const only = process.argv[3]

rmSync(T, { recursive: true, force: true })
mkdirSync(T, { recursive: true })
const browser = await chromium.launch()
const pool = async (list, n, open, fn) => {
  const q = [...list.entries()]
  await Promise.all(Array.from({ length: n }, async () => { const p = await open(); for (let x; (x = q.shift()); ) await fn(p, x[1], x[0]); await p.close() }))
}
const view = { viewport: { width: 1920, height: 1080 } }
const show = (p, { i, open }) => p.evaluate(([i, open]) => { deck.go(i === 0 ? 1 : 0, { walk: false }); deck.go(i, { all: open !== false, walk: false }) }, [i, open])

/* 화면에 놓인 글·상자·그림의 자리를 읽는다 */
const read = () => {
  const items = [], stage = document.querySelector('#stage')
  const rgb = (c) => { const m = c.match(/[\d.]+/g).map(Number); return m[3] === 0 ? null : m.slice(0, 3).map((v) => Math.round(v).toString(16).padStart(2, '0')).join('') }
  const box = (r) => ({ x: r.left, y: r.top, w: r.width, h: r.height })
  let n = 0
  const visit = (el, delay) => {
    const cs = getComputedStyle(el)
    if (cs.display === 'none' || cs.visibility === 'hidden' || +cs.opacity === 0) return
    const d = el.matches('.step') ? 'c' : el.matches('.r, .sign') ? parseFloat(cs.getPropertyValue('--d')) || 0 : delay
    if (el.tagName === 'svg') {
      if (el.id === 'curl') return items.push({ kind: 'curl', delay: d })
      el.dataset.pic = n
      return items.push({ kind: 'pic', n: n++, ...box(el.getBoundingClientRect()), delay: d })
    }
    const r = el.getBoundingClientRect(), fill = rgb(cs.backgroundColor), lw = parseFloat(cs.borderTopWidth), bw = parseFloat(cs.borderBottomWidth)
    if (!el.matches('.slide') && r.width && (fill || (lw && lw === bw)))
      items.push({ kind: 'box', ...box(r), fill, line: lw && lw === bw ? rgb(cs.borderTopColor) : null, lw, round: Math.min(parseFloat(cs.borderTopLeftRadius) || parseFloat(cs.borderBottomLeftRadius) || 0, r.height / 2), top: !parseFloat(cs.borderBottomLeftRadius), bottom: !parseFloat(cs.borderTopLeftRadius), delay: d })
    else if (bw && !lw) items.push({ kind: 'line', x: r.left, y: r.bottom - bw / 2, w: r.width, color: rgb(cs.borderBottomColor), lw: bw, delay: d })
    else if (lw && !bw) items.push({ kind: 'line', x: r.left, y: r.top + lw / 2, w: r.width, color: rgb(cs.borderTopColor), lw, delay: d })
    const own = [...el.childNodes].some((c) => c.nodeType === 3 && c.textContent.trim())
    if (!own) return [...el.children].forEach((c) => visit(c, d))
    // 글 묶음: 안쪽 글자 모양을 그대로 옮긴다
    const runs = [], rects = [], pre = cs.whiteSpace === 'pre'
    const walk = (node) => {
      if (node.nodeType === 3) {
        const t = pre ? node.textContent : node.textContent.replace(/\s+/g, ' ')
        if (!t || (!t.trim() && !runs.length)) return
        const s = getComputedStyle(node.parentElement), g = document.createRange()
        g.selectNodeContents(node); rects.push(...g.getClientRects())
        return runs.push({ t, color: rgb(s.color), size: parseFloat(s.fontSize), bold: +s.fontWeight >= 700, mono: s.fontFamily.includes('Mono'), gap: parseFloat(s.letterSpacing) || 0, lh: parseFloat(s.lineHeight) || parseFloat(s.fontSize) * 1.3 })
      }
      if (node.tagName === 'BR') return runs.length && (runs.at(-1).br = true)
      const c = getComputedStyle(node)
      if (c.display === 'inline-block') return visit(node, d)
      if (c.display === 'block' && runs.length) runs.at(-1).br = true
      node.childNodes.forEach(walk)
    }
    el.childNodes.forEach(walk)
    const l = Math.min(...rects.map((q) => q.left)), t = Math.min(...rects.map((q) => q.top)), rr = Math.max(...rects.map((q) => q.right)), b = Math.max(...rects.map((q) => q.bottom))
    items.push({ kind: 'text', x: l, y: t, w: rr - l, h: b - t, runs, align: cs.textAlign === 'center' ? 'center' : cs.textAlign === 'right' ? 'right' : cs.display === 'grid' ? 'center' : 'left', delay: d })
  }
  visit(document.querySelector('.slide.active'), null)
  visit(document.querySelector('.no'), null)
  return { items, bg: rgb(getComputedStyle(stage).backgroundColor) }
}

console.time('화면 읽기')
const data = []
await pool(pages, 4, async () => { const p = await browser.newPage({ ...view, deviceScaleFactor: 2 }); await p.goto(url + '?still=1'); await p.waitForTimeout(400); return p }, async (p, page, n) => {
  await show(p, page); await p.waitForTimeout(60)
  writeFileSync(path.join(T, `p${String(n).padStart(2, '0')}.pdf`), await p.pdf({ width: '1920px', height: '1080px', printBackground: true, pageRanges: '1' }))
  await p.emulateMedia({ media: 'screen' })
  if (only === 'pdf') return
  const d = await p.evaluate(read)
  for (const it of d.items.filter((x) => x.kind === 'pic')) { it.file = path.join(T, `i${n}-${it.n}.png`); await p.locator(`[data-pic="${it.n}"]`).last().screenshot({ path: it.file }) }
  await p.evaluate(() => document.querySelectorAll('[data-pic]').forEach((e) => delete e.dataset.pic))
  const hide = await p.addStyleTag({ content: `main > :not(#none) > :not(#curl), .no, #buddy { visibility: hidden !important }${opt(page.i).tour || page.open ? '#road g { display: none }' : ''}` })
  d.back = path.join(T, `b${n}.png`)
  await p.locator('#stage').screenshot({ path: d.back })
  await hide.evaluate((e) => e.remove())
  data[n] = d
})
const pdf = await PDFDocument.create()
for (let n = 0; n < pages.length; n++) {
  const one = await PDFDocument.load(readFileSync(path.join(T, `p${String(n).padStart(2, '0')}.pdf`)))
  pdf.addPage((await pdf.copyPages(one, [0]))[0])
}
pdf.setTitle('왜이코드 발표')
writeFileSync(out('왜이코드-발표.pdf'), await pdf.save())
console.timeEnd('화면 읽기')
if (only === 'pdf') { await browser.close(); process.exit() }

/* 움직이는 캐릭터: 시계를 멈추고 60ms씩 넘기며 찍는다 */
console.time('캐릭터')
const FRAME = 60, movies = []
await pool(pages, 5, async () => { const p = await browser.newPage(view); await p.clock.install({ time: 0 }); await p.goto(url); while (await p.evaluate(() => deck.index) < 0) await new Promise((r) => setTimeout(r, 100)); await p.clock.runFor(300); await p.addStyleTag({ content: 'main, .no, #ui { visibility: hidden !important } #stage, #stage * { transition: none !important }' }); return p }, async (p, page, n) => {
  const b = opt(page.i)
  if (b.none && !page.open) return
  const tour = b.tour || page.open, h = tour ? 230 : +b.h, k = h / 270
  await p.clock.runFor(40); await show(p, page); await p.clock.runFor(200)
  // 뛰는 자리까지 넉넉히 담는다
  const up = tour || b.act ? 100 * k : 12
  const clip = tour ? { x: 0, y: Math.round(934 - 260 * k - up), width: 1920, height: 0 } : { x: Math.round(b.x - 112 * k), y: Math.round(934 - 262 * k - up), width: Math.round(224 * k), height: 0 }
  clip.height = 974 - clip.y
  const dir = path.join(T, `m${n}`); mkdirSync(dir)
  const snap = (name) => p.screenshot({ path: path.join(dir, name + '.png'), clip })
  await p.evaluate((t) => { document.querySelector('#buddy').style.opacity = 0; if (t) document.querySelector('#road g').style.display = 'none' }, !!tour)
  await snap('base')
  await p.evaluate(() => { document.querySelector('#buddy').style.opacity = 1; document.querySelector('#road g').style.display = '' })
  let frames = 80
  if (tour) {
    frames = 190
    await p.evaluate((h) => { const r = deck.rig(), a = -120, z = 1800; deck.put(a, h); r.walk((t) => deck.put(a + (z - a) * t, h), 5400, (z - a) / (h / 270)).then(() => r.right()) }, h)
  } else if (b.act === 'right' || b.act === 'wrong') { frames = 120; await p.evaluate((a) => setTimeout(() => deck.rig()[a](), 900), b.act) }
  for (let f = 0; f < frames; f++) { await snap(String(f).padStart(3, '0')); await p.clock.runFor(FRAME) }
  movies[n] = { ...clip, dir, tour, file: path.join(T, `m${n}.gif`) }
})
await browser.close()
writeFileSync(path.join(T, 'gif.py'), `
import sys, glob
from concurrent.futures import ProcessPoolExecutor
from PIL import Image, ImageChops
def make(d):
    fs = sorted(f for f in glob.glob(d + '/*.png') if not f.endswith('base.png'))
    base = Image.open(d + '/base.png').convert('RGB')
    ims = [Image.open(f).convert('RGB') for f in fs]
    pick = ims[:: max(1, len(ims) // 8)]
    sheet = Image.new('RGB', (base.width, base.height * len(pick)))
    for i, m in enumerate(pick): sheet.paste(m, (0, i * base.height))
    pal = sheet.quantize(254, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
    out = []
    for m in ims:
        q = m.quantize(palette=pal, dither=Image.Dither.NONE)
        r, g, b = ImageChops.difference(m, base).split()
        same = ImageChops.lighter(ImageChops.lighter(r, g), b).point(lambda v: 255 if v < 3 else 0)
        q.paste(255, mask=same)
        out.append(q)
    out[0].save(d + '.gif', save_all=True, append_images=out[1:], duration=${FRAME}, loop=0, transparency=255, disposal=2, optimize=False)
if __name__ == '__main__':
    with ProcessPoolExecutor(4) as ex: list(ex.map(make, sys.argv[1:]))
`)
execFileSync('python', [path.join(T, 'gif.py'), ...movies.filter(Boolean).map((m) => m.dir)], { stdio: 'inherit' })
console.timeEnd('캐릭터')

/* PPT */
const FONT = '맑은 고딕', SCALE = 0.92 // 맑은 고딕이 화면 글꼴보다 넓다
const pptx = new PptxGen()
pptx.defineLayout({ name: 'WAY', width: 13.333, height: 7.5 })
pptx.layout = 'WAY'
pptx.theme = { headFontFace: FONT, bodyFontFace: FONT }
pptx.title = '왜이코드 발표'
const inch = (v) => v / 144
pages.forEach((page, n) => {
  const s = pptx.addSlide(), d = data[n], src = slides[page.i]
  let id = 0
  const name = (it, what) => `${it.delay === null ? '' : `@${it.delay ?? 0}@`}${what} ${++id}`
  s.background = { path: d.back }
  // 슬라이드 쇼는 감사 → 맨 끝 Q&A로 끝나게, 가운데 Q&A와 예비 장은 숨긴다
  if (src.cls?.includes('backup') || (page.i === qa && n < pages.length - 1)) s.hidden = true
  s.addNotes(page.open === false ? '다음을 누르면 물음표가 펴져 길이 됩니다.' : src.notes)
  for (const it of d.items) {
    if (it.kind === 'pic') s.addImage({ path: it.file, x: inch(it.x), y: inch(it.y), w: inch(it.w), h: inch(it.h), objectName: name(it, '그림') })
    if (it.kind === 'line') s.addShape('line', { x: inch(it.x), y: inch(it.y), w: inch(it.w), h: 0, line: { color: it.color, width: it.lw / 2 }, objectName: name(it, '선') })
    if (it.kind === 'box') {
      // 위나 아래만 둥근 칸은 모서리를 살리되 이웃 칸과 맞닿는 쪽은 반듯하게
      const shape = it.round && it.top !== it.bottom ? 'round2SameRect' : it.round ? 'roundRect' : 'rect'
      s.addShape(shape, { x: inch(it.x + it.lw / 2), y: inch(it.y + it.lw / 2), w: inch(it.w - it.lw), h: inch(it.h - it.lw), fill: it.fill ? { color: it.fill } : undefined, line: it.line ? { color: it.line, width: it.lw / 2 } : undefined, rectRadius: shape === 'roundRect' ? inch(it.round) : undefined, flipV: shape === 'round2SameRect' && it.bottom, objectName: name(it, '칸') })
    }
    if (it.kind === 'text') {
      const pad = it.w * 0.12 + 20, cy = it.y + it.h / 2, h = it.h + 16
      const x = it.align === 'center' ? it.x - pad / 2 : it.align === 'right' ? it.x - pad : it.x
      s.addText(it.runs.map((r, i) => ({ text: i === 0 && !r.mono ? r.t.trimStart() : r.t, options: { color: r.color, fontSize: Math.round(r.size * (r.mono ? 0.54 : 0.5 * SCALE) * 10) / 10, bold: r.bold && !r.mono, fontFace: r.mono ? 'Consolas' : FONT, charSpacing: r.gap ? Math.round(r.gap * 5) / 10 : undefined, breakLine: !!r.br } })), {
        x: inch(x), y: inch(cy - h / 2), w: inch(it.w + pad), h: inch(h), align: it.align, valign: 'middle', margin: 0, wrap: false, isTextBox: true, lang: 'ko-KR',
        lineSpacing: it.runs.some((r) => r.br) ? Math.max(...it.runs.map((r) => r.lh)) * 0.5 : undefined, objectName: name(it, '글'),
      })
    }
  }
  const m = movies[n]
  if (m) s.addImage({ path: m.file, x: inch(m.x), y: inch(m.y), w: inch(m.width), h: inch(m.height), altText: '물음표 캐릭터', objectName: m.tour ? '캐릭터 걷기' : '!!캐릭터' })
})
const zip = await JSZip.loadAsync(await pptx.write({ outputType: 'nodebuffer' }))
const NS = 'xmlns:p14="http://schemas.microsoft.com/office/powerpoint/2010/main" xmlns:p159="http://schemas.microsoft.com/office/powerpoint/2015/09/main" xmlns:mc="http://schemas.openxmlformats.org/markup-compatibility/2006"'
const morph = `<mc:AlternateContent ${NS}><mc:Choice Requires="p159"><p:transition spd="slow" p14:dur="900"><p159:morph option="byObject"/></p:transition></mc:Choice><mc:Fallback><p:transition spd="med"><p:fade/></p:transition></mc:Fallback></mc:AlternateContent>`
for (let n = 0; n < pages.length; n++) {
  const f = `ppt/slides/slide${n + 1}.xml`
  let xml = await zip.file(f).async('string')
  const all = [...xml.matchAll(/<p:cNvPr id="(\d+)" name="@([\d.]+|c)@/g)]
  const list = all.filter((m) => m[2] !== 'c').map((m) => [m[1], Math.round(m[2] * 1000)]), clicks = all.filter((m) => m[2] === 'c').map((m) => [m[1], 0])
  xml = xml.replace(/name="@(?:[\d.]+|c)@/g, 'name="')
  let t = 5
  const enter = (items, first) => items.map(([id, ms], i) => {
    const to = `<p:tgtEl><p:spTgt spid="${id}"/></p:tgtEl>`
    return `<p:par><p:cTn id="${t++}" presetID="42" presetClass="entr" presetSubtype="0" fill="hold" nodeType="${i ? 'withEffect' : first}"><p:stCondLst><p:cond delay="${ms}"/></p:stCondLst><p:childTnLst><p:set><p:cBhvr><p:cTn id="${t++}" dur="1" fill="hold"><p:stCondLst><p:cond delay="0"/></p:stCondLst></p:cTn>${to}<p:attrNameLst><p:attrName>style.visibility</p:attrName></p:attrNameLst></p:cBhvr><p:to><p:strVal val="visible"/></p:to></p:set><p:animEffect transition="in" filter="fade"><p:cBhvr><p:cTn id="${t++}" dur="450"/>${to}</p:cBhvr></p:animEffect><p:anim calcmode="lin" valueType="num"><p:cBhvr><p:cTn id="${t++}" dur="450" decel="100000" fill="hold"/>${to}<p:attrNameLst><p:attrName>ppt_y</p:attrName></p:attrNameLst></p:cBhvr><p:tavLst><p:tav tm="0"><p:val><p:strVal val="#ppt_y+.03"/></p:val></p:tav><p:tav tm="100000"><p:val><p:strVal val="#ppt_y"/></p:val></p:tav></p:tavLst></p:anim></p:childTnLst></p:cTn></p:par>`
  }).join('')
  const fx = enter(list, 'afterEffect')
  // 한 번 더 눌러야 나오는 글
  const click = clicks.length ? `<p:par><p:cTn id="${t++}" fill="hold"><p:stCondLst><p:cond delay="indefinite"/></p:stCondLst><p:childTnLst><p:par><p:cTn id="${t++}" fill="hold"><p:stCondLst><p:cond delay="0"/></p:stCondLst><p:childTnLst>${enter(clicks, 'clickEffect')}</p:childTnLst></p:cTn></p:par></p:childTnLst></p:cTn></p:par>` : ''
  const timing = list.length
    ? `<p:timing><p:tnLst><p:par><p:cTn id="1" dur="indefinite" restart="never" nodeType="tmRoot"><p:childTnLst><p:seq concurrent="1" nextAc="seek"><p:cTn id="2" dur="indefinite" nodeType="mainSeq"><p:childTnLst><p:par><p:cTn id="3" fill="hold"><p:stCondLst><p:cond delay="indefinite"/><p:cond evt="onBegin" delay="0"><p:tn val="2"/></p:cond></p:stCondLst><p:childTnLst><p:par><p:cTn id="4" fill="hold"><p:stCondLst><p:cond delay="0"/></p:stCondLst><p:childTnLst>${fx}</p:childTnLst></p:cTn></p:par></p:childTnLst></p:cTn></p:par>${click}</p:childTnLst></p:cTn><p:prevCondLst><p:cond evt="onPrev" delay="0"><p:tgtEl><p:sldTgt/></p:tgtEl></p:cond></p:prevCondLst><p:nextCondLst><p:cond evt="onNext" delay="0"><p:tgtEl><p:sldTgt/></p:tgtEl></p:cond></p:nextCondLst></p:seq></p:childTnLst></p:cTn></p:par></p:tnLst></p:timing>`
    : ''
  xml = xml.replace('</p:clrMapOvr>', `</p:clrMapOvr>${morph}${timing}`)
  zip.file(f, xml)
}
writeFileSync(out('왜이코드-발표.pptx'), await zip.generateAsync({ type: 'nodebuffer', compression: 'DEFLATE' }))
console.log('PDF', pages.length, '쪽 · PPT', pages.length, '장')
