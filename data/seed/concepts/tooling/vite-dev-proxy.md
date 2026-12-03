---
name: Vite 개발 서버 프록시 (server.proxy)
category: tooling
difficulty: JUNIOR
reference: https://vite.dev/config/server-options
---

## summary

`server.proxy`는 Vite 개발 서버에 들어온 요청 가운데 경로가 정한 키(예: `/api`)로 시작하는 것을 다른 서버(`target`)로 넘기는 설정이다. 프론트엔드 코드는 `/api/...`처럼 상대 경로로 부르고, 개발 중 백엔드 주소는 설정 파일 한 곳에 둔다.

## body

## 핵심
- `vite.config.js`의 `server.proxy`에 `{ 키: 옵션 }` 쌍을 적는다. 요청 경로가 키로 시작하면 그 규칙의 `target`으로 넘어간다.
- 값을 문자열로 쓰면 짧은 형식(`'/foo': 'http://localhost:4567'`)이고, 객체로 쓰면 `target`·`changeOrigin`·`rewrite`·`ws` 같은 옵션을 함께 준다.
- 키가 `^`로 시작하면 정규식으로 해석한다.
- `rewrite: (path) => path.replace(/^\/api/, '')`처럼 넘기기 전에 경로를 바꿀 수 있다. 쓰지 않으면 경로가 그대로 넘어간다.
- 프록시 규칙에 맞은 요청은 Vite가 변환하지 않고 그대로 넘긴다.

## 주의
- `server.proxy`는 개발 서버 설정이다. `vite build` 결과물에는 프록시가 없으니, 배포 환경에서는 웹 서버나 리버스 프록시에 같은 경로 규칙을 따로 두기를 권한다.
- 웹소켓을 넘기려면 `ws: true`를 준다. Vite는 웹소켓 요청의 출처(Origin)를 확인하지 않고 넘기므로 확인은 대상 서버가 해야 한다.
- `rewriteWsOrigin`은 출처를 대상 출처로 바꿔 출처 검사를 우회하게 만들어 CSRF 공격에 열릴 수 있으니 조심해서 쓴다.

## summary-beginner

Vite 프록시는 화면 쪽 개발 서버가 "이 요청은 백엔드 담당이에요" 하고 대신 전달해 주는 안내 데스크예요. 화면 코드는 `/api`로만 부르고, 실제 백엔드 주소는 설정 파일에만 적어요.

## summary-junior

`server.proxy`의 키가 요청 경로의 앞부분과 맞으면 `target`으로 넘긴다. `changeOrigin: true`로 Host 헤더를 대상에 맞추고, `rewrite`로 경로 앞부분을 떼며, `ws: true`로 웹소켓도 넘긴다.

## summary-senior

브라우저가 개발 서버 한 곳만 보게 해 프론트엔드 코드에서 백엔드 주소를 빼는 설계다. 대신 개발 서버에만 있는 장치라 배포 환경의 경로 연결은 따로 맞춰야 하고, 웹소켓 출처 검사는 대상 서버 몫으로 남는다.

## body-beginner

Vite 프록시는 회사 안내 데스크와 비슷해요. 손님(브라우저)은 안내 데스크(Vite 개발 서버, 보통 `localhost:5173`)에만 말을 걸고, 안내 데스크가 "이건 백엔드 부서 일이네요" 하고 `localhost:8080`으로 대신 전달해 줘요. 그래서 화면 코드에는 `fetch('/api/users')`처럼 앞부분 경로만 쓰고, 백엔드 주소는 `vite.config.js` 한 곳에만 적어요. 개발 중 다른 출처 요청 때문에 생기는 문제는 `web/cors` 카드에서 따로 다뤄요.

## 용어
- 프록시: 요청을 받아 다른 서버에 대신 전달해 주는 중간 서버예요.
- 개발 서버: `npm run dev`로 띄우는, 코드를 고치면 바로 화면에 반영해 주는 서버예요.
- target: 요청을 넘겨받을 실제 서버 주소예요.
- 경로(path): 주소에서 `/api/users`처럼 도메인 뒤에 오는 부분이에요.

## 언제 보나요
AI가 만든 Vue·React 프로젝트의 `vite.config.js`에 `server: { proxy: { '/api': ... } }`가 있으면 이 기능이에요. `npm run dev`로 실행할 때만 동작한다는 점을 기억해 두세요.

## body-junior

## 순서
1. 브라우저가 `http://localhost:5173/api/users`로 요청한다.
2. Vite 개발 서버가 경로 `/api/users`를 `server.proxy`의 키와 비교한다. `/api`로 시작하므로 그 규칙을 고른다.
3. `rewrite`가 있으면 경로를 바꾼다. 없으면 `/api/users` 그대로다.
4. `target`(예: `http://localhost:8080`)으로 요청을 넘기고, 받은 응답을 브라우저에 돌려준다. 이 요청은 Vite가 변환하지 않는다.

## 왜 이 순서인가
경로 앞부분으로 규칙을 고르므로 화면 코드는 상대 경로만 알면 되고, 백엔드가 `/api`로 시작하는 경로를 그대로 쓰면 `rewrite` 없이 넘길 수 있다. 백엔드 경로에 `/api`가 없다면 `rewrite`로 떼어 낸다. 예제의 `/legacy` 규칙이 그 경우다.

## 주의
- `changeOrigin`은 Vite가 확장한 http-proxy-3의 옵션이다. 대상 서버가 Host 헤더를 보고 동작하면 `true`로 둔다.
- 키는 앞부분 일치라서 `'/api'`는 `/apis/...` 경로도 잡는다. 겹치지 않게 `'/api/'`처럼 끝에 슬래시를 붙이거나 `^`로 시작하는 정규식 키를 쓴다.
- 설정한 `server.port`가 이미 쓰이고 있으면 Vite가 다음 빈 포트로 옮겨 가므로, 접속 주소가 바뀌었는지 터미널 출력을 확인한다.

## body-senior

## 설계 의도
브라우저가 개발 서버 한 출처만 보게 하고, 경로 앞부분으로 요청을 나눠 백엔드에 넘긴다. 백엔드 주소가 설정 파일 한 곳에 모이므로 화면 코드는 환경과 상관없이 같은 상대 경로를 쓴다. 대가는 이 연결이 개발 서버에만 있다는 점이다. 배포 환경에서는 같은 경로 규칙을 다른 곳에서 다시 만들어야 하고, 두 규칙이 어긋나면 개발에서만 되는 코드가 생긴다.

## 다른 선택지
- 규칙이 커지면 `configure: (proxy, options) => { ... }`로 http-proxy-3 인스턴스에 직접 접근할 수 있다.
- 프록시로 부족하고 개발 서버 자체에 미들웨어를 붙여야 하면 플러그인을 만들어 `configureServer`를 쓴다.
- 프록시 대신 `server.cors`로 개발 서버의 CORS를 열 수도 있지만, `true`로 두면 어떤 웹사이트든 개발 서버에 요청해 소스 코드를 받아 갈 수 있다. 문서는 허용 출처를 명시한 목록을 권한다.

## 위험
- Vite는 웹소켓 요청의 출처를 확인하지 않고 넘긴다. 대상 서버가 Origin 헤더를 검사해야 하며, `rewriteWsOrigin`을 켜면 그 검사가 우회된다.
- `server.allowedHosts`를 `true`로 두면 DNS 리바인딩으로 다른 사이트가 개발 서버의 소스를 내려받을 수 있다. 명시적인 호스트 목록을 쓰기를 권한다.

## example

```js
// vite.config.js
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      // 짧은 형식: /health → http://localhost:8080/health
      '/health': 'http://localhost:8080',

      // /api/users → http://localhost:8080/api/users (경로 그대로)
      '/api/': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },

      // /legacy/items → http://localhost:9000/items (앞부분을 떼고 넘긴다)
      '/legacy': {
        target: 'http://localhost:9000',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/legacy/, ''),
      },

      // 웹소켓: ws://localhost:5173/ws → ws://localhost:8080/ws
      '/ws': {
        target: 'ws://localhost:8080',
        ws: true,
      },
    },
  },
})
```

```js
// src/api/users.js
// 백엔드 주소 없이 상대 경로로 부른다. 개발 중에는 Vite가 8080으로 넘긴다
export async function fetchUsers() {
  const res = await fetch('/api/users')
  if (!res.ok) throw new Error(`HTTP ${res.status}`)
  return res.json()
}
```
