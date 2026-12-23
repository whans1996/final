import { readFileSync, realpathSync } from 'node:fs'
import { fileURLToPath, URL } from 'node:url'

import { defineConfig, searchForWorkspaceRoot } from 'vite'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'
import vueDevTools from 'vite-plugin-vue-devtools'
import referenceSources from './scripts/referenceSources.mjs'
import { laneCookieProxy } from './scripts/laneCookie.mjs'

// 동시 세션 레인(worktree, #372)이면 그 레인의 포트 (.harness/lane.json, scripts/lane.mjs). 아니면 기본 BE 8080·FE 5173
function laneInfo() {
  try {
    const { name, ports } = JSON.parse(
      readFileSync(new URL('../.harness/lane.json', import.meta.url), 'utf8'),
    )
    if (Number.isInteger(ports?.be) && Number.isInteger(ports?.fe))
      return { lane: true, name: String(name || 'lane'), ports }
  } catch {
    // 레인이 아니다 (메인 작업 트리)
  }
  return { lane: false, name: null, ports: { be: 8080, fe: 5173 } }
}
const LANE = laneInfo()
const PORTS = LANE.ports

// 백엔드(local 프로필, 레인이 아니면 8080)로 /api와 /uploads를 프록시한다. 브라우저는 같은 출처로 보므로 CORS 설정이 필요 없다.
const BACKEND = `http://localhost:${PORTS.be}`

// https://vite.dev/config/
export default defineConfig({
  // 레인의 node_modules는 메인 작업 트리로 이은 junction이라 기본 캐시(node_modules/.vite, Vitest 의존성 묶음 포함)를 메인과 함께 쓴다.
  // 둘이 함께 돌면 서로의 의존성 최적화를 지우고 다시 만든다 → 레인은 frontend/.vite에 따로 둔다 (#372 reviewer). 메인·CI는 기본 그대로.
  // frontend 밖(.harness)에 두면 Vitest가 묶은 reka-ui가 `vue`를 찾지 못한다(node_modules를 위로 찾는다). eslint는 .vite를 무시한다
  ...(LANE.lane ? { cacheDir: fileURLToPath(new URL('./.vite', import.meta.url)) } : {}),
  // referenceSources: /licenses 화면의 참고 문서 목록 (data/datasets.json DS-01, #291)
  plugins: [vue(), tailwindcss(), vueDevTools(), referenceSources()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: PORTS.fe,
    // 포트가 차 있으면 다음 번호로 넘어가지 않고 실패한다 (다음 번호는 다른 레인의 포트다)
    strictPort: true,
    // 레인의 node_modules는 메인 작업 트리로 이은 junction이라 실제 경로가 이 작업 트리 밖이다. 기본 fs.allow면 글꼴(@fontsource woff2)이
    // 403으로 막혀 레인 화면 확인이 대체 글꼴로 보인다 → 레인이면 그 실제 경로를 허용 목록에 더한다 (NU-1b ui 확인 중 발견)
    ...(LANE.lane
      ? {
          fs: {
            allow: [
              searchForWorkspaceRoot(fileURLToPath(new URL('.', import.meta.url))),
              realpathSync(fileURLToPath(new URL('./node_modules', import.meta.url))),
            ],
          },
        }
      : {}),
    proxy: {
      // 레인이면 refresh 쿠키를 레인 이름으로 바꿔 둔다: 쿠키는 포트를 가리지 않아 메인·레인 로그인이 서로 덮어쓴다 (scripts/laneCookie.mjs)
      '/api': LANE.lane ? { target: BACKEND, ...laneCookieProxy(LANE.name) } : BACKEND,
      '/uploads': BACKEND,
    },
  },
})
