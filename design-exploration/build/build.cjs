// 원본(app-mockup-retro.html)은 읽기만 한다. 복사본에 교정쇄 모양과 꿰기·원고를 얹는다.
// 실행: node design-exploration/build/build.cjs
const fs = require('fs');
const path = require('path');
const here = __dirname;
const src = path.join(here, '../../docs/specs/app-mockup-retro.html');
const out = path.join(here, '../app-proof.html');
const read = (n) => fs.readFileSync(here + '/' + n, 'utf8');
let s = fs.readFileSync(src, 'utf8').replace(/\r\n/g, '\n');
const R = (a, b) => { if (!s.includes(a)) throw new Error('missing: ' + a.slice(0, 60)); s = s.replace(a, () => b); };
const FONT = '<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Gowun+Batang:wght@400;700&family=Nanum+Pen+Script&display=swap">';

// 1) 랜딩 문서: 마지막 상자 덧칠 스크립트를 빼고 교정쇄 스타일을 뒤에 붙인다
const m = s.match(/const LANDING = "([A-Za-z0-9+/=]+)"/);
let land = Buffer.from(m[1], 'base64').toString('utf8');
const cut = land.lastIndexOf('<script>');
const tailEnd = land.indexOf('</script>', cut) + '</script>'.length;
if (!land.slice(cut, tailEnd).includes('boxify')) throw new Error('landing script changed');
land = land.slice(0, cut) + FONT + '<style id="proof-landing">' + read('proof-landing.css') + '</style>' + land.slice(tailEnd);
R(m[0], 'const LANDING = "' + Buffer.from(land, 'utf8').toString('base64') + '"');

// 2) 앱: 레트로 덧칠을 교정쇄로 바꾼다
const a = s.indexOf('<style id="retro">');
const b = s.indexOf('</style>', a);
s = s.slice(0, a) + FONT + '\n<style id="retro">\n' + read('proof-app.css') + s.slice(b);

// 3) 새 화면 두 개(꿰기·원고)를 흐름 단원 앞뒤에 끼우고, 화면을 그린 뒤 proof()를 부른다
R('let now = 0, fresh = true;', `{
  const k = PAGES.findIndex((p) => p.label === '분석 · 흐름 단원');
  const unit = PAGES[k];
  PAGES.splice(k, 0, { ...unit, label: '분석 · 흐름 꿰기 (새로)', path: unit.path + '?stage=sew' });
  PAGES.splice(k + 2, 0, { ...unit, label: '분석 · 흐름 원고 (새로)', path: unit.path + '?stage=explain' });
}
let now = 0, fresh = true;
` + read('proof-app.js'));
R('if (fresh) boxify();', 'if (fresh) proof(p.path);');
R("mode.textContent = fresh ? '새 모양' : '원래 모양';", "mode.textContent = fresh ? '교정쇄' : '원래 모양';");
R('aria-pressed="true">새 모양</button>', 'aria-pressed="true">교정쇄</button>');
R("const start = PAGES.findIndex", "addEventListener('hashchange', () => { const i = PAGES.findIndex((p) => p.path === decodeURIComponent(location.hash.slice(1))); if (i >= 0 && i !== now) show(i); });\nconst start = PAGES.findIndex");
s = s.replace(/<title>[^<]*<\/title>/, '<title>왜이코드 전체 화면 — 교정쇄 + 실 꿰기</title>');
fs.writeFileSync(out, s);
console.log('ok', s.length);
