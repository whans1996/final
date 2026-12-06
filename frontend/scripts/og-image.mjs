// 공유 미리보기 대표 이미지 만들기 (WP-12b 3절). scripts/og-image.html을 1200×630으로 찍어 public/og-image.png에 쓴다.
// 사람이 문구·토큰을 바꿨을 때만 다시 돌린다: node scripts/og-image.mjs (frontend 폴더, Playwright chromium 필요)
import { fileURLToPath, pathToFileURL } from 'node:url'
import { chromium } from 'playwright'

const here = (p) => fileURLToPath(new URL(p, import.meta.url))
const browser = await chromium.launch()
try {
  const page = await browser.newPage({ viewport: { width: 1200, height: 630 } })
  await page.goto(pathToFileURL(here('./og-image.html')).href)
  await page.evaluate(() => document.fonts.ready)
  await page.screenshot({ path: here('../public/og-image.png') })
} finally {
  await browser.close()
}
