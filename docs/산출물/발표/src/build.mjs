// 발표 화면 HTML 하나를 만든다: node docs/산출물/발표/src/build.mjs
// 글꼴·캐릭터·그림을 모두 파일 안에 넣어, 인터넷 없이 그 파일만 열면 된다. PDF·PPT는 export.mjs
import { readFileSync, writeFileSync } from 'node:fs'
import { slides } from './slides.mjs'
const here = (p) => new URL(p, import.meta.url)
const fe = (p) => readFileSync(here('../../../../frontend/src/' + p), 'utf8')
const font = (family, w, f) =>
  `@font-face{font-family:${family};font-weight:${w};src:url(data:font/woff2;base64,${readFileSync(here('../../../../frontend/node_modules/' + f)).toString('base64')}) format('woff2')}`
const wayCss = fe('assets/way.css')
const vars = wayCss.slice(0, wayCss.indexOf('\n.way-night {')) // 색 변수만
const rig = fe('components/way/rig.js').replace(/^export /gm, '')
const esc = (s) => s.replace(/&(?!amp;)/g, '&amp;').replace(/"/g, '&quot;')

const star = (x, y, r) => `<circle cx="${x}" cy="${y}" r="${r}" fill="#dfe6ff" opacity=".5"/>`
const stars = [[70, 60, 3], [420, 40, 2.4], [760, 66, 3], [1110, 36, 2.4], [1420, 70, 3], [1700, 48, 3.4], [1850, 210, 2.4], [40, 330, 2.4], [1880, 470, 3], [60, 640, 3], [1290, 150, 2.4], [930, 180, 2]]
  .map((s) => star(...s)).join('')
const lamp = (x) =>
  `<path d="M${x} 900V700q0 -22 22 -22h26" fill="none" stroke="#7d929c" stroke-width="9" stroke-linecap="round"/><circle cx="${x + 56}" cy="690" r="46" fill="#ffd98a" opacity=".16"/><circle cx="${x + 56}" cy="690" r="13" fill="#ffd98a"/>`
const dash = (c) => `<path d="M14 930H1920" stroke="${c}" stroke-width="7" stroke-dasharray="44 34" stroke-linecap="round"/>`

const html = `<!doctype html>
<html lang="ko"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>왜이코드 발표</title>
<style>${font('DeckSans', '100 900', 'pretendard/dist/web/variable/woff2/PretendardVariable.woff2')}${font('DeckMono', '500', '@fontsource/jetbrains-mono/files/jetbrains-mono-latin-500-normal.woff2')}</style>
<style>${vars}
${readFileSync(here('deck.css'), 'utf8')}</style></head>
<body><div id="stage" class="dark">
<svg id="night" viewBox="0 0 1920 1080" data-shot="night">${stars}${lamp(1810)}</svg>
<svg id="road" viewBox="0 0 1920 1080" data-shot="road"><defs><clipPath id="walked"><rect id="paved" x="0" y="880" width="0" height="100"/></clipPath></defs>
<path d="M0 930H1920" stroke="var(--road-next-edge)" stroke-width="72"/><path d="M0 930H1920" stroke="var(--road-next)" stroke-width="64"/>${dash('var(--road-next-line)')}
<g clip-path="url(#walked)"><path d="M0 930H1920" stroke="var(--road-dark)" stroke-width="72"/><path d="M0 930H1920" stroke="var(--road)" stroke-width="64"/>${dash('var(--road-line)')}</g></svg>
<main>${slides.map((s) => `<section class="slide ${s.cls || ''}"${s.id ? ` id="${s.id}"` : ''} data-sky="${s.sky}" data-buddy="${s.buddy}" aria-label="${esc(s.title)}">${s.html}</section>`).join('\n')}</main>
<svg id="buddy" viewBox="14 -34 180 270" aria-hidden="true"><g></g></svg>
<p class="no"></p><div id="timer">0:00</div>
<div id="ui"><button class="g" data-a="help">?</button><button class="g" data-a="full">전체 화면</button><button class="g" data-a="prev">이전</button><button data-a="next">다음</button></div>
<video id="movie" playsinline></video><p id="say" role="status"></p><div id="help"><div><b>→ · Space · 클릭</b>다음<br><b>← · 오른쪽 클릭</b>이전<br><b>F</b>전체 화면<br><b>Q</b>Q&amp;A로<br><b>1 ~ 4</b>예비 장 (다시 넘기면 Q&amp;A)<br><b>J</b>캐릭터가 뛰기<br><b>V</b>DEMO 장에서 예비 영상<br><b>B</b>화면 끄기 · 켜기<br><b>T</b>시간 재기<br><b>M</b>움직임 줄이기<br><b>H</b>이 안내 열기 · 닫기</div></div>
</div><div id="black"></div>
<script>${rig}
${readFileSync(here('deck.js'), 'utf8')}</script></body></html>`
writeFileSync(here('../왜이코드-발표.html'), html)
console.log('왜이코드-발표.html', Math.round(html.length / 1024) + 'KB')
