import { readFileSync } from 'node:fs'
import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'
import vueDevTools from 'vite-plugin-vue-devtools'
import referenceSources from './scripts/referenceSources.mjs'

// 동시 세션 레인(worktree, #372)이면 그 레인의 포트 (.harness/lane.json, scripts/lane.mjs). 아니면 기본 BE 8080·FE 5173
function lanePorts() {
  try {
    const { ports } = JSON.parse(
      readFileSync(new URL('../.harness/lane.json', import.meta.url), 'utf8'),
    )
    if (Number.isInteger(ports?.be) && Number.isInteger(ports?.fe)) return ports
  } catch {
    // 레인이 아니다 (메인 작업 트리)
  }
  return { be: 8080, fe: 5173 }
}
const PORTS = lanePorts()

// 백엔드(local 프로필, 레인이 아니면 8080)로 /api와 /uploads를 프록시한다. 브라우저는 같은 출처로 보므로 CORS 설정이 필요 없다.
const BACKEND = `http://localhost:${PORTS.be}`

// https://vite.dev/config/
export default defineConfig({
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
    proxy: {
      '/api': BACKEND,
      '/uploads': BACKEND,
    },
  },
})
