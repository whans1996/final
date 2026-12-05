# 바이브노트 웹 이미지: FE 빌드 결과 + Caddy (docs/specs/WP-2-deploy-base.md AC1, 결정 ⑤ Caddy 하나).
# Caddy가 정적 파일을 서빙하고 /api·/uploads를 backend로 보내고 TLS를 받는다. 설정은 deploy/Caddyfile.
# 빌드 맥락은 frontend/라 frontend/.dockerignore가 적용된다. 저장소의 다른 폴더는 추가 빌드 맥락으로 받는다
# (compose additional_contexts, images.yml build-contexts):
#   deploy = deploy/ (Caddyfile), data = data/ (datasets.json만. /licenses 화면 빌드가 읽는다, scripts/referenceSources.mjs)

# ── 1단계: Node 24로 빌드 ──
FROM node:24-alpine AS build
# scripts/referenceSources.mjs가 ../../data/datasets.json을 읽으므로 저장소와 같은 배치로 둔다
WORKDIR /build/frontend
COPY --from=data datasets.json /build/data/datasets.json
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

# ── 2단계: Caddy ──
FROM caddy:2
COPY --from=deploy Caddyfile /etc/caddy/Caddyfile
COPY --from=build /build/frontend/dist /srv
