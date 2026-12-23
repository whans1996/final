// WP-2 배포 파일 검사 (docs/specs/WP-2-deploy-base.md AC1·AC3·AC4·AC5·AC8·AC10·AC15).
// compose·Caddyfile·dockerignore·이미지 워크플로·admin.sh를 텍스트로 본다 (루트에 YAML 파서 의존성을 두지 않는다).
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import {
  copyFileSync,
  existsSync,
  mkdirSync,
  mkdtempSync,
  readdirSync,
  readFileSync,
  rmSync,
  utimesSync,
  writeFileSync,
} from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { gunzipSync, gzipSync } from 'node:zlib';
import { ROOT } from '../lib/common.mjs';

const read = (path) => readFileSync(join(ROOT, path), 'utf8');

/** compose.yml의 services 블록을 서비스 이름 → 본문으로 나눈다 (2칸 들여쓴 키가 서비스). */
function services(compose) {
  const body = compose.split(/^services:\s*$/m)[1].split(/^\S/m)[0];
  const result = {};
  let name = null;
  for (const line of body.split('\n')) {
    const m = line.match(/^ {2}([a-z][\w-]*):\s*$/);
    if (m) {
      name = m[1];
      result[name] = '';
    } else if (name) {
      result[name] += line + '\n';
    }
  }
  return result;
}

/** frontend/index.html 인라인(모듈이 아닌) 스크립트들의 CSP 해시. */
function inlineScriptHashes() {
  const html = read('frontend/index.html');
  return [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].map(
    (m) => `'sha256-${createHash('sha256').update(m[1], 'utf8').digest('base64')}'`,
  );
}

test('AC1 배포 파일이 모두 있다', () => {
  for (const path of [
    'backend/Dockerfile',
    'frontend/Dockerfile',
    'deploy/compose.yml',
    'deploy/Caddyfile',
    'deploy/.env.example',
    'deploy/README.md',
    'deploy/admin.sh',
    'deploy/backup.sh',
    'deploy/restore.sh',
  ]) {
    assert.ok(existsSync(join(ROOT, path)), `${path}가 없다`);
  }
});

test('AC1 backend Dockerfile은 JDK 21 빌드 → JRE 21 실행, root가 아닌 사용자, MaxRAMPercentage', () => {
  const file = read('backend/Dockerfile');
  assert.match(file, /^FROM eclipse-temurin:21-jdk AS build/m);
  assert.match(file, /^FROM eclipse-temurin:21-jre\s*$/m);
  assert.match(file, /bootJar/);
  assert.match(file, /^USER app\s*$/m);
  assert.match(file, /-XX:MaxRAMPercentage=/);
});

test('AC1 frontend Dockerfile은 Node 24 빌드 → caddy:2에 dist와 Caddyfile', () => {
  const file = read('frontend/Dockerfile');
  assert.match(file, /^FROM node:24[\w.-]* AS build/m);
  assert.match(file, /npm ci/);
  assert.match(file, /npm run build/);
  assert.match(file, /^FROM caddy:2\s*$/m);
  assert.match(file, /COPY --from=deploy Caddyfile \/etc\/caddy\/Caddyfile/);
  assert.match(file, /COPY --from=build \S*dist \/srv/);
});

test('AC1 compose는 mysql:8.4·backend·web 3개와 볼륨 3개', () => {
  const compose = read('deploy/compose.yml');
  const svc = services(compose);
  assert.deepEqual(Object.keys(svc).sort(), ['backend', 'mysql', 'web']);
  assert.match(svc.mysql, /image: mysql:8\.4/);
  for (const volume of ['mysql-data', 'uploads', 'caddy-data']) {
    assert.match(compose.split(/^volumes:\s*$/m)[1], new RegExp(`^  ${volume}:`, 'm'));
  }
});

test('AC1 .env.example은 키 이름과 설명만 있고 값이 없다', () => {
  const lines = read('deploy/.env.example')
    .split('\n')
    .filter((l) => /^[A-Z][A-Z0-9_]*=/.test(l));
  assert.ok(lines.length >= 10);
  // 비밀이 될 수 있는 키는 값이 비어 있어야 한다
  for (const key of [
    'DB_PASSWORD',
    'MYSQL_ROOT_PASSWORD',
    'JWT_SECRET',
    'DEMO_PASSWORD',
    'GITHUB_TOKEN',
    'GMS_API_KEY',
  ]) {
    assert.ok(
      lines.includes(`${key}=`),
      `${key}는 값 없이 있어야 한다`,
    );
  }
});

test('AC3 ports는 web 하나이고 80·443만 연다 (R2)', () => {
  const svc = services(read('deploy/compose.yml'));
  for (const name of ['mysql', 'backend']) {
    assert.doesNotMatch(svc[name], /^\s+ports:/m, `${name}에 ports가 있다`);
    assert.doesNotMatch(svc[name], /^\s+network_mode:\s*host/m);
  }
  const ports = [...svc.web.matchAll(/^\s+- '?([\d.:]+)(?:\/\w+)?'?\s*$/gm)]
    .map((m) => m[1])
    .filter((p) => p.includes(':'));
  assert.deepEqual(ports.sort(), ['443:443', '80:80']);
});

test('AC4 Caddyfile은 /api·/uploads를 backend로, 나머지는 SPA, 본문 상한·대기 시간·actuator 404', () => {
  const caddy = read('deploy/Caddyfile');
  assert.match(caddy, /handle \/api\/\* \{[\s\S]*?reverse_proxy backend:8080/);
  assert.match(caddy, /handle \/uploads\/\* \{[\s\S]*?reverse_proxy backend:8080/);
  assert.match(caddy, /try_files \{path\} \/index\.html/);
  const size = caddy.match(/max_size (\d+)MB/);
  assert.ok(size && Number(size[1]) >= 13, '요청 본문 상한이 13MB 이상이어야 한다');
  const timeout = caddy.match(/read_timeout (\d+)s/);
  assert.ok(timeout && Number(timeout[1]) >= 400, 'BE 응답을 400초 이상 기다려야 한다');
  assert.match(caddy, /handle \/actuator\* \{\s*respond 404/);
});

test('AC5 보안 헤더와 CSP, script-src 해시가 index.html 인라인 스크립트와 같다', () => {
  const caddy = read('deploy/Caddyfile');
  const csp = caddy.match(/Content-Security-Policy "([^"]+)"/)?.[1];
  assert.ok(csp, 'CSP가 없다');
  for (const directive of [
    "default-src 'self'",
    "object-src 'none'",
    "base-uri 'self'",
    "frame-ancestors 'none'",
    "form-action 'self'",
  ]) {
    assert.ok(csp.includes(directive), `CSP에 ${directive}가 없다`);
  }
  const scriptSrc = csp.split(';').map((d) => d.trim()).find((d) => d.startsWith('script-src'));
  assert.ok(scriptSrc.includes("'self'"));
  assert.doesNotMatch(scriptSrc, /unsafe-inline|unsafe-eval/);
  for (const hash of inlineScriptHashes()) {
    assert.ok(
      scriptSrc.includes(hash),
      `frontend/index.html 인라인 스크립트를 바꿨다면 deploy/Caddyfile CSP script-src를 ${hash}로 고친다`,
    );
  }
  assert.match(caddy, /X-Frame-Options "DENY"/);
  assert.match(caddy, /X-Content-Type-Options "nosniff"/);
  assert.match(caddy, /Referrer-Policy "strict-origin-when-cross-origin"/);
  assert.match(caddy, /Strict-Transport-Security "max-age=\d+/);
  // BE(Spring Security) 헤더를 덮어 한 번씩만 나가게 한다 (AC6)
  assert.match(caddy, /header \{\s*defer/);
});

test('AC8 dockerignore에 비밀·빌드 산출물이 들어 있다 (R26)', () => {
  for (const path of ['backend/.dockerignore', 'frontend/.dockerignore']) {
    const lines = read(path).split('\n').map((l) => l.trim());
    for (const entry of ['.env', '**/.env', '*.env', 'build/', 'uploads/', 'node_modules/', 'dist/']) {
      assert.ok(lines.includes(entry), `${path}에 ${entry}가 없다`);
    }
  }
  // application.yml이 읽는 ../.env·~/.vibenote/.env가 이미지 안에서 없는 경로가 되게 작업 폴더·HOME을 정한다
  const docker = read('backend/Dockerfile');
  assert.match(docker, /^WORKDIR \/opt\/vibenote\/app\s*$/m);
  assert.match(docker, /HOME=\/home\/app/);
  assert.doesNotMatch(docker, /COPY[^\n]*\.env/);
});

test('AC10 이미지 워크플로는 deploy-* 태그와 수동 실행으로 GHCR에 올리고 compose는 image와 build를 함께 쓴다', () => {
  const workflow = read('.github/workflows/images.yml');
  assert.match(workflow, /tags: \['deploy-\*'\]/);
  assert.match(workflow, /workflow_dispatch:/);
  assert.match(workflow, /packages: write/);
  assert.match(workflow, /registry: ghcr\.io/);
  assert.match(workflow, /vibenote\/?-?backend|-backend:/);
  assert.match(workflow, /-web:/);
  // 비밀값을 추가하지 않는다 (GITHUB_TOKEN만)
  const secrets = [...workflow.matchAll(/secrets\.(\w+)/g)].map((m) => m[1]);
  assert.deepEqual([...new Set(secrets)], ['GITHUB_TOKEN']);
  // 필수 CI(ci.yml)는 그대로다: 이 워크플로는 PR에서 돌지 않는다
  assert.doesNotMatch(workflow, /pull_request/);

  const svc = services(read('deploy/compose.yml'));
  assert.match(svc.backend, /image: ghcr\.io\/.*vibenote-backend:/);
  assert.match(svc.backend, /build:/);
  assert.match(svc.web, /image: ghcr\.io\/.*vibenote-web:/);
  assert.match(svc.web, /build:/);
});

test('AC15 admin.sh는 숫자 회원 ID만 받고 확인 뒤 ACTIVE 회원만 승격한다', () => {
  const script = read('deploy/admin.sh');
  assert.match(script, /\[\[ "\$id" =~ \^\[1-9\]\[0-9\]\{0,18\}\$ \]\]/);
  // 숫자 검사가 SQL 실행보다 먼저다
  assert.ok(script.indexOf('=~') < script.indexOf('mysql_exec "'));
  assert.match(script, /read -r -p/);
  assert.match(script, /"\$answer" != "y"/);
  assert.match(script, /UPDATE users SET role = 'ADMIN' WHERE id = \$id AND status = 'ACTIVE'/);
  assert.doesNotMatch(script, /email\s*=/);
});

// ───────────── WP-3 AC7 가입 초대 코드 (docs/specs/WP-3-account-notice.md) ─────────────

/** ADMIN_SH_DRY_RUN=1로 admin.sh를 돌린다 (SQL을 실행하지 않고 출력만). */
const adminSh = (...args) =>
  spawnSync('bash', [join(ROOT, 'deploy/admin.sh'), ...args], {
    encoding: 'utf8',
    env: { ...process.env, ADMIN_SH_DRY_RUN: '1' },
  });

test('WP3 AC7 invite create는 백엔드와 같은 형식·해시로 코드를 만들고 원문을 한 번 출력한다', () => {
  const r = adminSh('invite', 'create', "12/24 발표 청중's", '50', '14');
  assert.equal(r.status, 0, r.stderr);
  const code = r.stdout.match(/초대 코드[^:]*: ([A-Z0-9-]+)/)[1];
  // SignupInviteCodes.ALPHABET: 0·O·1·I·L 없음
  assert.match(code, /^[ABCDEFGHJKMNPQRSTUVWXYZ2-9]{4}-[ABCDEFGHJKMNPQRSTUVWXYZ2-9]{4}-[ABCDEFGHJKMNPQRSTUVWXYZ2-9]{4}$/);
  const hash = createHash('sha256').update(code.replaceAll('-', '')).digest('hex');
  const sql = r.stdout.split(/\r?\n/).find((line) => line.startsWith('SQL: '));
  assert.ok(sql.includes(`'${hash}'`), '정규화한 12자의 SHA-256만 SQL에 들어간다');
  assert.ok(!sql.includes(code.replaceAll('-', '')), '원문은 SQL에 들어가지 않는다');
  // 이름표는 따옴표가 있어도 hex로만 들어간다
  const labelHex = Buffer.from("12/24 발표 청중's", 'utf8').toString('hex');
  assert.ok(sql.includes(`UNHEX('${labelHex}')`));
  assert.doesNotMatch(sql, /청중's/);
  assert.match(sql, /max_uses, expires_at\) VALUES \('[0-9a-f]{64}', CONVERT\(UNHEX\('[0-9a-f]+'\) USING utf8mb4\), 50, TIMESTAMP\(CURDATE\(\) \+ INTERVAL 14 DAY, '23:59:59'\)\)/);
  assert.match(sql, /SET time_zone = '\+09:00'/);
});

test('WP3 AC7 숫자 인자가 숫자가 아니거나 범위 밖이면 SQL을 실행하지 않는다', () => {
  for (const args of [
    ['invite', 'create', 'x', 'abc', '3'],
    ['invite', 'create', 'x', '0', '3'],
    ['invite', 'create', 'x', '501', '3'],
    ['invite', 'create', 'x', '5', '31'],
    ['invite', 'create', 'x', '5', '1;DROP'],
    ['invite', 'create', '', '5', '3'],
    ['invite', 'create', 'x'.repeat(51), '5', '3'],
    ['invite', 'revoke', '1 OR 1=1'],
    ['invite', 'nope'],
  ]) {
    const r = adminSh(...args);
    assert.equal(r.status, 2, `${args.join(' ')} → ${r.status}`);
    assert.doesNotMatch(r.stdout, /SQL:/, args.join(' '));
  }
});

test('WP3 AC7 invite list·revoke는 숫자 ID로만 SQL을 만든다', () => {
  const list = adminSh('invite', 'list');
  assert.equal(list.status, 0, list.stderr);
  assert.match(list.stdout, /FROM signup_invites ORDER BY created_at DESC, id DESC/);
  const revoke = adminSh('invite', 'revoke', '3');
  assert.equal(revoke.status, 0, revoke.stderr);
  assert.match(revoke.stdout, /UPDATE signup_invites SET revoked_at = NOW\(\) WHERE id = 3 AND revoked_at IS NULL/);
});

// ───────────── /pr-review 리뷰 반영 (12-05) ─────────────

test('리뷰 prod 프로필은 .env로 뺄 수 없다 (SPRING_PROFILES_INCLUDE 고정값)', () => {
  const backend = services(read('deploy/compose.yml')).backend;
  assert.match(backend, /^\s+SPRING_PROFILES_INCLUDE: prod\s*$/m);
});

test('리뷰 backend는 env_file로 .env를 통째로 받지 않고 MYSQL_ROOT_PASSWORD를 받지 않는다', () => {
  const backend = services(read('deploy/compose.yml')).backend;
  assert.doesNotMatch(backend, /^\s+env_file:/m);
  assert.doesNotMatch(backend, /^\s+MYSQL_ROOT_PASSWORD:/m);
  // 앱이 읽는 비밀·설정 키는 environment에 있다 (.env.example의 키 중 DB·이미지·주소용을 뺀 것)
  const example = read('deploy/.env.example');
  const keys = [...example.matchAll(/^([A-Z][A-Z0-9_]*)=/gm)].map((m) => m[1]);
  const composeOnly = ['SITE_ADDRESS', 'GHCR_OWNER', 'IMAGE_TAG', 'MYSQL_ROOT_PASSWORD'];
  for (const key of keys.filter((k) => !composeOnly.includes(k))) {
    assert.match(backend, new RegExp(`^\\s+${key}: `, 'm'), `${key}가 backend environment에 없다`);
  }
});

test('리뷰 latest 태그는 deploy-* 태그로 돌 때만 붙는다', () => {
  const workflow = read('.github/workflows/images.yml');
  assert.doesNotMatch(workflow, /-(backend|web):latest\s*$/m);
  assert.match(workflow, /refs\/tags\/deploy-\*/);
});

test('리뷰 backup.sh는 umask를 폴더보다 먼저, 임시 이름으로 쓴 뒤 바꾸고, restore.sh는 DB를 통째로 바꾼다', () => {
  const backup = read('deploy/backup.sh');
  assert.ok(backup.indexOf('umask 077') < backup.indexOf('mkdir -p'), 'umask가 mkdir보다 먼저');
  assert.match(backup, /\.part"\s*$/m);
  assert.match(backup, /mv "\$DB_OUT\.part" "\$DB_OUT"/);
  assert.match(backup, /--add-drop-database/);
  const restore = read('deploy/restore.sh');
  assert.match(restore, /DROP DATABASE IF EXISTS vibenote/);
});

// ── WP-12b (docs/specs/WP-12b-shell.md AC17·AC30) ──

/** Caddyfile에서 `<머리> {`로 시작하는 블록 본문 (중괄호 짝 맞춤). 없으면 null. */
function caddyBlock(caddy, head) {
  const start = caddy.indexOf(`${head} {`);
  if (start < 0) return null;
  let depth = 0;
  for (let i = caddy.indexOf('{', start); i < caddy.length; i++) {
    if (caddy[i] === '{') depth++;
    else if (caddy[i] === '}' && --depth === 0) return caddy.slice(start, i + 1);
  }
  return null;
}

/** Caddy 봇 matcher의 User-Agent 정규식 (Go RE2의 (?i)는 JS 플래그로 바꾼다). */
function botRegex(block) {
  const m = block.match(/header_regexp \w+ User-Agent \(\?i\)(\S+)/);
  return m ? new RegExp(m[1], 'i') : null;
}

const BOTS = [
  'facebookexternalhit/1.1',
  'Facebot',
  'Twitterbot/1.0',
  'Slackbot-LinkExpanding 1.0',
  'Mozilla/5.0 (compatible; Discordbot/2.0)',
  'kakaotalk-scrap/1.0',
  'LinkedInBot/1.0',
  'TelegramBot (like TwitterBot)',
  'WhatsApp/2.23',
  'Mattermost-Bot/1.1',
  'Mozilla/5.0 (compatible; Yeti/1.1; +https://naver.me/spd)',
  'Mozilla/5.0 (compatible; Googlebot/2.1)',
  'Mozilla/5.0 (compatible; bingbot/2.0)',
];

test('WP12b AC17 해시가 붙은 /assets/*는 파일이 있을 때만 1년 immutable, SPA 주소(index.html)는 no-cache', () => {
  const caddy = read('deploy/Caddyfile');
  const assets = caddyBlock(caddy, 'handle /assets/*');
  assert.ok(assets, 'handle /assets/* 블록이 있어야 한다');
  assert.match(assets, /@asset file/);
  assert.match(assets, /header @asset Cache-Control "public, max-age=31536000, immutable"/);
  assert.doesNotMatch(assets, /try_files/, '없는 조각을 index.html로 바꾸면 안 된다 (AC16 새로고침이 먹지 않음)');

  const spa = caddy.slice(caddy.lastIndexOf('\thandle {'));
  assert.match(spa, /header Cache-Control "no-cache"/);
  assert.match(spa, /try_files \{path\} \/index\.html/);
});

test('WP12b AC30 봇 User-Agent(대소문자 무시)만 OG로 보내고 일반 브라우저는 SPA 그대로', () => {
  const caddy = read('deploy/Caddyfile');
  const blocks = ['@ogAnalysis', '@ogUser', '@ogSite'].map((name) => caddyBlock(caddy, name));
  blocks.forEach((b, i) => assert.ok(b, `${['@ogAnalysis', '@ogUser', '@ogSite'][i]} matcher가 있어야 한다`));
  const regexes = blocks.map(botRegex);
  assert.ok(regexes.every(Boolean), '세 matcher 모두 header_regexp User-Agent (?i)… 이어야 한다');
  assert.ok(regexes.every((r) => r.source === regexes[0].source), '세 matcher의 봇 목록이 같아야 한다');

  for (const ua of BOTS) {
    assert.ok(regexes[0].test(ua), `봇으로 잡아야 한다: ${ua}`);
    assert.ok(regexes[0].test(ua.toUpperCase()), `대소문자 무시: ${ua}`);
  }
  for (const ua of [
    'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 Chrome/131.0 Safari/537.36',
    'Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 Version/18.0 Mobile Safari/604.1',
    'Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:133.0) Gecko/20100101 Firefox/133.0',
  ]) {
    assert.ok(!regexes[0].test(ua), `일반 브라우저는 봇이 아니다: ${ua}`);
  }
});

test('WP12b AC30 봇 경로: 공개 분석·프로필은 각 OG, 그 밖 화면은 사이트 기본, /api·/assets·/uploads는 그대로', () => {
  const caddy = read('deploy/Caddyfile');
  const analysis = caddyBlock(caddy, '@ogAnalysis');
  const user = caddyBlock(caddy, '@ogUser');
  const site = caddyBlock(caddy, '@ogSite');
  assert.match(analysis, /path_regexp analysis \^\/analyses\/\(\\d\+\)\$/);
  assert.match(user, /path_regexp user \^\/users\/\(\\d\+\)\$/);
  assert.match(caddyBlock(caddy, 'handle @ogAnalysis'), /rewrite \* \/api\/og\/analyses\/\{re\.analysis\.1\}[\s\S]*reverse_proxy backend:8080/);
  assert.match(caddyBlock(caddy, 'handle @ogUser'), /rewrite \* \/api\/og\/users\/\{re\.user\.1\}[\s\S]*reverse_proxy backend:8080/);
  assert.match(caddyBlock(caddy, 'handle @ogSite'), /rewrite \* \/api\/og\/site[\s\S]*reverse_proxy backend:8080/);
  // 사이트 기본은 다른 두 matcher와 경로로 겹치지 않고 /api·/assets·/uploads·/actuator를 뺀다
  assert.match(site, /not path \/api\/\* \/assets\/\* \/uploads\/\* \/actuator\*/);
  assert.match(site, /not path_regexp \^\/\(analyses\|users\)\/\\d\+\$/);
  // SPA 블록보다 앞에 있다 (일반 브라우저는 아래 SPA로 간다)
  assert.ok(caddy.indexOf('handle @ogSite') < caddy.lastIndexOf('\thandle {'));
});

test('WP12b AC30 봇이 받아 가는 대표 이미지·파비콘 같은 정적 파일(확장자 있음)은 OG HTML로 바꾸지 않는다 (PR 리뷰)', () => {
  const caddy = read('deploy/Caddyfile');
  const site = caddyBlock(caddy, '@ogSite');
  const m = site.match(/not path_regexp (?:\w+ )?(\S+)\s*$/m);
  const exts = [...site.matchAll(/not path_regexp (?:\w+ )?(\S+)/g)].map((x) => new RegExp(x[1]));
  assert.ok(m, '@ogSite에 not path_regexp가 있어야 한다');
  for (const path of ['/og-image.png', '/favicon.ico', '/robots.txt', '/fonts/a.woff2']) {
    assert.ok(exts.some((re) => re.test(path)), `${path}는 봇이어도 그대로 파일이어야 한다`);
  }
  for (const path of ['/', '/concepts', '/concepts/12', '/community/3', '/help']) {
    assert.ok(!exts.some((re) => re.test(path)), `${path}는 봇이면 사이트 기본 OG`);
  }
});

test('WP12b AC30 같은 주소가 User-Agent에 따라 OG·SPA로 갈리므로 Vary: User-Agent를 단다 (PR 리뷰)', () => {
  const caddy = read('deploy/Caddyfile');
  for (const head of ['handle @ogAnalysis', 'handle @ogUser', 'handle @ogSite']) {
    assert.match(caddyBlock(caddy, head), /header Vary User-Agent/, `${head}에 Vary`);
  }
  const spa = caddy.slice(caddy.lastIndexOf('\thandle {'));
  assert.match(spa, /header Vary User-Agent/, 'SPA handle에 Vary');
});

// ── O-1a 시험 배포 (docs/specs/O-1a-trial-deploy.md AC1·AC2) ──

/** 배포 backend가 읽는 설정 파일 (prod·demo 프로필). local은 배포에서 켜지지 않는다. */
const DEPLOY_APP_CONFIGS = [
  'backend/src/main/resources/application.yml',
  'backend/src/main/resources/application-prod.yml',
  'backend/src/main/resources/application-demo.yml',
];

/** 배포 compose가 일부러 넘기지 않는 키와 이유. 새 키를 더하면 compose에 넣거나 여기에 이유를 적는다. */
const NOT_PASSED_TO_BACKEND = {
  GMS_BASE_URL: 'GMS 주소는 application.yml 기본값 하나뿐이다',
  OPENAI_BASE_URL: 'OpenAI 주소는 application.yml 기본값 하나뿐이다 (O-1c, 바꾸면 OpenAI 키가 다른 곳으로 간다)',
  GMS_MODEL: '모델은 코드 기본값으로 고정한다 (평가 EV-3 기준과 같게)',
  OPENAI_MODULE_MODEL: '단계 모델은 코드 기본값으로 고정한다 (AX-1 spec 6절, 평가와 같게)',
  OPENAI_ROUTE_MODEL: '단계 모델은 코드 기본값으로 고정한다 (AX-1 spec 6절, 평가와 같게)',
  OPENAI_CONCEPT_EXPAND_MODEL: '단계 모델은 코드 기본값으로 고정한다 (AX-1 spec 6절, 평가와 같게)',
  OPENAI_FLOW_UNIT_MODEL: '단계 모델은 코드 기본값으로 고정한다 (UX-8 spec 6절, 평가와 같게)',
  OPENAI_INTERVIEW_FEEDBACK_MODEL: '단계 모델은 코드 기본값으로 고정한다 (UX-17, 평가와 같게)',
  OPENAI_INTERVIEW_MATCH_MODEL: '단계 모델은 코드 기본값으로 고정한다 (UX-17, 평가와 같게)',
  GEMINI_MODEL: '배포 공급자는 gms다. Gemini는 K2 임베딩만 쓴다',
  GEMINI_EMBEDDING_MODEL: '임베딩 모델은 코드 기본값으로 고정한다',
  OLLAMA_BASE_URL: '배포 VM(4GB)에는 Ollama를 넣지 않는다 (#391)',
  OLLAMA_MODEL: '배포 VM(4GB)에는 Ollama를 넣지 않는다 (#391)',
};

/** 설정 파일들의 `${KEY` 환경변수 이름. */
function appConfigEnvKeys() {
  const keys = new Set();
  for (const path of DEPLOY_APP_CONFIGS) {
    for (const m of read(path).matchAll(/\$\{([A-Z][A-Z0-9_]*)/g)) keys.add(m[1]);
  }
  return keys;
}

/** compose backend `environment:`의 키 이름. */
function backendEnvKeys() {
  const backend = services(read('deploy/compose.yml')).backend;
  const env = backend.split(/^ {4}environment:\s*$/m)[1].split(/^ {4}\S/m)[0];
  return new Set([...env.matchAll(/^ {6}([A-Z][A-Z0-9_]*):/gm)].map((m) => m[1]));
}

test('O1a AC1 설정 파일의 환경변수는 compose backend에 있거나 이유를 적은 넘기지 않는 키다', () => {
  const passed = backendEnvKeys();
  const missing = [...appConfigEnvKeys()].filter(
    (key) => !passed.has(key) && !(key in NOT_PASSED_TO_BACKEND),
  );
  assert.deepEqual(missing, [], `compose backend environment에 넣거나 넘기지 않는 이유를 적으세요: ${missing.join(', ')}`);
});

test('O1a AC1 넘기지 않는 키 목록은 실제로 쓰이고 compose에 없다 (목록이 낡지 않게)', () => {
  const used = appConfigEnvKeys();
  const passed = backendEnvKeys();
  for (const key of Object.keys(NOT_PASSED_TO_BACKEND)) {
    assert.ok(used.has(key), `${key}는 설정 파일에서 쓰지 않는다. 목록에서 빼세요`);
    assert.ok(!passed.has(key), `${key}는 compose에 있다. 목록에서 빼세요`);
  }
});

test('O1a AC2 backend가 GEMINI_API_KEY·WORK24_RECRUIT_AUTH_KEY를 받고 .env.example에 설명과 빈 값으로 있다', () => {
  const backend = services(read('deploy/compose.yml')).backend;
  const example = read('deploy/.env.example').split('\n');
  for (const key of ['GEMINI_API_KEY', 'WORK24_RECRUIT_AUTH_KEY']) {
    assert.match(backend, new RegExp(`^\\s+${key}: \\$\\{${key}:-\\}\\s*$`, 'm'), `${key}가 compose backend에 빈 기본값으로 없다`);
    const at = example.indexOf(`${key}=`);
    assert.ok(at > 0, `${key}는 .env.example에 값 없이 있어야 한다`);
    assert.match(example[at - 1], /^# /, `${key} 바로 위에 설명 주석이 있어야 한다`);
  }
});

/** `100s`·`30s`·`500ms` 같은 Spring Duration 문자열을 초로. */
function seconds(text) {
  const m = String(text).match(/^(\d+)(ms|s|m)$/);
  assert.ok(m, `알 수 없는 시간 형식: ${text}`);
  return Number(m[1]) / { ms: 1000, s: 1, m: 1 / 60 }[m[2]];
}

test('O1a AC10 NCS 전체 마감은 FE 대기보다 짧고 한 쪽 상한(연결 + 읽기)보다 길다 (#327, PR 리뷰)', () => {
  const props = read('backend/src/main/java/com/vibenote/concept/ncs/sync/NcsProperties.java');
  const yml = read('backend/src/main/resources/application.yml').split(/^ncs:\s*$/m)[1].split(/^\S/m)[0];
  const value = (key) => {
    const fromYml = yml.match(new RegExp(`^ {2}${key}:\\s*(\\S+)\\s*$`, 'm'));
    if (fromYml) return seconds(fromYml[1]);
    const camel = key.replace(/-(\w)/g, (_, c) => c.toUpperCase());
    const fromDefault = props.match(new RegExp(`@DefaultValue\\("([^"]+)"\\) Duration ${camel}\\b`));
    assert.ok(fromDefault, `ncs.${key}가 application.yml에도 NcsProperties 기본값에도 없다`);
    return seconds(fromDefault[1]);
  };
  const total = value('total-timeout');
  const onePage = value('connect-timeout') + value('read-timeout');
  const fe = read('frontend/src/api/adminConcepts.js').match(/NCS_SYNC_TIMEOUT_MS = ([\d_]+)/);
  assert.ok(fe, 'frontend/src/api/adminConcepts.js에 NCS_SYNC_TIMEOUT_MS가 없다');
  const feSeconds = Number(fe[1].replaceAll('_', '')) / 1000;
  // 서버는 남은 시간이 한 쪽 상한보다 짧으면 받지 않으므로 마감 안에 끝난다. 마감 + 저장 시간이 FE 대기 안에 들어와야 한다
  assert.ok(total + 10 <= feSeconds, `NCS 마감 ${total}초 + 저장 여유 10초가 FE 대기 ${feSeconds}초를 넘는다`);
  assert.ok(onePage < total, `한 쪽 상한 ${onePage}초가 마감 ${total}초보다 길면 한 쪽도 받지 못한다`);
});

// ── O-1b 최종 배포 (docs/specs/O-1b-final-deploy.md AC2·AC3) ──

const PREFLIGHT = 'deploy/preflight.sh';
/** preflight가 원문을 내보내면 안 되는 비밀 키 (backend 컨테이너 환경변수). */
const SECRET_KEYS = [
  'OPENAI_API_KEY',
  'GMS_API_KEY',
  'GEMINI_API_KEY',
  'DEMO_PASSWORD',
  'JWT_SECRET',
  'GITHUB_TOKEN',
  'DB_PASSWORD',
  'MYSQL_ROOT_PASSWORD',
  'DATA_GO_KR_SERVICE_KEY',
  'WORK24_RECRUIT_AUTH_KEY',
];
/** data/demo/README.md의 공개 시연 비밀번호 (배포 서버에 쓰면 안 되는 값). */
const PUBLIC_DEMO_PASSWORD = read('data/demo/README.md').match(/공개 비밀번호 \(8명 공통\): \*\*`([^`]+)`\*\*/)[1];

/**
 * 가짜 docker: `compose … ps`는 서비스·상태·이미지, `exec -T backend sh -c …`는 STUB_ENV_KEY를 KEY로 두고 그 스크립트를 돌리고,
 * `exec -T mysql …`은 표준입력 SQL을 STUB_SQL_LOG에 남기고 테이블 이름으로 STUB_SQL_* 값을 돌려준다.
 */
const DOCKER_STUB = `#!/usr/bin/env bash
args="$*"
case "$args" in
  *" ps "*)
    printf '%s\\n' "mysql \${STUB_HEALTH:-healthy} mysql:8.4" \\
      "backend \${STUB_HEALTH:-healthy} ghcr.io/whans1996/vibenote-backend:\${STUB_TAG}" \\
      "web \${STUB_HEALTH:-healthy} ghcr.io/whans1996/vibenote-web:\${STUB_TAG}"
    ;;
  *"exec -T backend sh -c "*)
    # 컨테이너 안 sh처럼: STUB_ENV_KEY를 KEY로 두고 받은 스크립트를 표준입력과 함께 sh로 돌린다
    # (CI ubuntu의 sh는 backend 이미지와 같은 dash라 bash 전용 문법을 잡는다)
    while [ "$1" != "-c" ]; do shift; done
    (
      for var in $(compgen -v STUB_ENV_); do export "\${var#STUB_ENV_}=\${!var}"; done
      exec sh -c "$2"
    )
    ;;
  *"exec -T mysql "*)
    sql="$(cat)"
    printf '%s\\n---\\n' "$sql" >> "$STUB_SQL_LOG"
    case "$sql" in
      *cover_letter_checks*) printf '%s\\n' "\${STUB_SQL_COVER}" ;;
      *team_members*) printf '%s\\n' "\${STUB_SQL_TEAMS}" ;;
      *analysis_flow_units*) printf '%s\\n' "\${STUB_SQL_UNITS}" ;;
      *analysis_flows*) printf '%s\\n' "\${STUB_SQL_FLOWS}" ;;
      *"FROM analyses"*) printf '%b' "\${STUB_SQL_SAMPLES}" ;;
      *"FROM users"*) printf '%s\\n' "\${STUB_SQL_DEMO_ID}" ;;
    esac
    ;;
  *) echo "stub docker: 모르는 명령 $args" >&2; exit 9 ;;
esac
`;

/** backup.sh가 만드는 덤프의 모양 (mysqldump --databases: USE 줄이 있고, 끝까지 성공하면 마지막 줄이 Dump completed) */
const DUMP_SQL = [
  '-- MySQL dump 10.13  Distrib 8.4.3, for Linux (x86_64)',
  'CREATE DATABASE /*!32312 IF NOT EXISTS*/ `vibenote` /*!40100 DEFAULT CHARACTER SET utf8mb4 */;',
  'USE `vibenote`;',
  // 잘랐을 때 중간에서 끊기게 잘 눌리지 않는 내용을 넣는다
  ...Array.from({ length: 50 }, (_, i) => `INSERT INTO t VALUES ('${createHash('sha256').update(String(i)).digest('hex')}');`),
  '-- Dump completed on 2026-12-23  4:30:00',
  '',
].join('\n');

/** 모두 준비된 발표 서버 (⚠️ 0). 비밀 값에는 SECRET을 넣어 출력에 새는지 본다 */
const READY = {
  STUB_TAG: 'deploy-1218',
  STUB_ENV_LLM_PROVIDER: 'openai',
  STUB_ENV_ALLOW_MOCK_LLM: 'false',
  STUB_ENV_LLM_DISABLED: 'false',
  STUB_ENV_OPENAI_API_KEY: 'sk-SECRET-openai-111',
  STUB_ENV_GMS_API_KEY: 'gms-SECRET-222',
  STUB_ENV_GEMINI_API_KEY: 'gem-SECRET-333',
  STUB_ENV_DEMO_PASSWORD: 'Strong-SECRET-demo-444',
  STUB_ENV_JWT_SECRET: 'jwt-SECRET-555',
  STUB_ENV_GITHUB_TOKEN: 'ghp-SECRET-666',
  STUB_ENV_AUTH_LOGIN_LIMIT: '60',
  STUB_ENV_AUTH_SIGNUP_LIMIT: '30',
  STUB_ENV_AUTH_REFRESH_LIMIT: '300',
  STUB_ENV_SAMPLE_ANALYSIS_IDS: '12,15',
  STUB_ENV_AI_LIMITS_EXEMPT_USER_IDS: '1,16',
  STUB_SQL_DEMO_ID: '1',
  STUB_SQL_TEAMS: '1',
  STUB_SQL_COVER: '1',
  STUB_SQL_FLOWS: '1',
  STUB_SQL_UNITS: '4',
  // 분석 ID<TAB>주인 ID
  STUB_SQL_SAMPLES: '12\\t1\\n15\\t1\\n',
};

/**
 * 가짜 docker를 PATH 앞에 두고 preflight.sh를 돌린다 (Git Bash·CI ubuntu).
 * backupAgeHours가 null이면 백업 파일이 없다. backup은 백업 파일 내용. 돌려주는 sql은 mysql로 보낸 SQL 전부다
 */
function runPreflight(env, { backupAgeHours = 1, backup = gzipSync(DUMP_SQL) } = {}) {
  const dir = mkdtempSync(join(tmpdir(), 'preflight-'));
  try {
    const stubDir = join(dir, 'bin');
    const backups = join(dir, 'backups');
    mkdirSync(stubDir);
    mkdirSync(backups);
    writeFileSync(join(stubDir, 'docker'), DOCKER_STUB, { mode: 0o755 });
    if (backupAgeHours !== null) {
      const file = join(backups, 'db-20261218-043000.sql.gz');
      writeFileSync(file, backup);
      const at = new Date(Date.now() - backupAgeHours * 3600_000);
      utimesSync(file, at, at);
    }
    const sqlLog = join(dir, 'sql.log');
    writeFileSync(sqlLog, '');
    // 백업 폴더는 상대 경로로 준다: preflight가 deploy/로 cd하기 전에 실행 폴더 기준으로 풀어야 한다 (리뷰)
    const r = spawnSync(
      'bash',
      [
        '-c',
        'PATH="$(cygpath -u "$STUB_DIR" 2>/dev/null || printf %s "$STUB_DIR"):$PATH"; exec bash "$0" "$@"',
        join(ROOT, PREFLIGHT),
        'backups',
      ],
      {
        cwd: dir,
        encoding: 'utf8',
        env: { ...process.env, DEMO_EMAIL: '', ...env, STUB_DIR: stubDir, STUB_SQL_LOG: sqlLog.replaceAll('\\', '/') },
      },
    );
    return { ...r, lines: r.stdout.trimEnd().split(/\r?\n/), sql: readFileSync(sqlLog, 'utf8') };
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
}

/** 준비된 서버 결과는 여러 테스트가 같이 본다 (Windows에서 bash 프로세스가 느리다) */
let readyRun = null;
const runReady = () => (readyRun ??= runPreflight(READY));

/** ⚠️로 시작하는 줄 */
const warnings = (r) => r.lines.filter((line) => line.startsWith('⚠️'));

test('O1b AC2 준비된 서버는 항목마다 ✅ 한 줄, 끝에 ⚠️ 0개, 종료 코드 0', () => {
  const r = runReady();
  assert.equal(r.status, 0, r.stdout + r.stderr);
  const [last, ...items] = [...r.lines].reverse();
  assert.match(last, /⚠️ 0개/);
  for (const line of items) assert.match(line, /^✅ /, `항목 줄은 ✅/⚠️로 시작한다: ${line}`);
  const out = r.stdout;
  for (const label of [
    'mysql',
    'backend',
    'web',
    'deploy-1218',
    'LLM_PROVIDER',
    'OPENAI_API_KEY',
    'GEMINI_API_KEY',
    'DEMO_PASSWORD',
    'AUTH_LOGIN_LIMIT',
    'AUTH_SIGNUP_LIMIT',
    'AUTH_REFRESH_LIMIT',
    'SAMPLE_ANALYSIS_IDS',
    '사전 분석 ①(#12) 흐름 단원 4개',
    '마무리 사전 분석 ②(#15) DONE 실행 흐름',
    'AI_LIMITS_EXEMPT_USER_IDS',
    '팀',
    '자소서',
    '백업',
  ]) {
    assert.ok(out.includes(label), `${label} 항목이 없다`);
  }
});

test('O1b AC2 비밀값 원문은 출력하지 않는다 (키는 있음/없음만)', () => {
  const r = runReady();
  assert.doesNotMatch(r.stdout + r.stderr, /SECRET/);
  assert.match(r.stdout, /OPENAI_API_KEY[^\n]*있음/);
});

test('O1b AC2 준비 안 된 항목은 ⚠️ 한 줄씩, 끝 개수가 ⚠️ 줄 수와 같고 종료 코드 1', () => {
  const r = runPreflight(
    {
      ...READY,
      STUB_HEALTH: 'starting',
      STUB_TAG: 'latest',
      STUB_ENV_LLM_PROVIDER: 'mock',
      STUB_ENV_ALLOW_MOCK_LLM: 'true',
      STUB_ENV_DEMO_PASSWORD: PUBLIC_DEMO_PASSWORD,
      STUB_ENV_AUTH_LOGIN_LIMIT: '10',
      STUB_ENV_AI_LIMITS_EXEMPT_USER_IDS: '16',
      // 15는 DONE·공개가 아니고, 12는 시연 계정(1)이 아닌 회원 7의 분석
      STUB_SQL_SAMPLES: '12\\t7\\n',
      STUB_SQL_TEAMS: '0',
      STUB_SQL_COVER: '0',
      STUB_SQL_FLOWS: '0',
      STUB_SQL_UNITS: '0',
    },
    { backupAgeHours: 30 },
  );
  assert.equal(r.status, 1);
  const warned = warnings(r);
  const count = Number(r.lines.at(-1).match(/⚠️ (\d+)개/)[1]);
  assert.equal(count, warned.length);
  const has = (pattern) => assert.ok(warned.some((line) => pattern.test(line)), `${pattern} ⚠️가 없다:\n${r.stdout}`);
  has(/^⚠️ mysql: starting/);
  has(/^⚠️ backend: starting/);
  has(/^⚠️ web: starting/);
  has(/^⚠️ 이미지 태그: backend latest, web latest/);
  has(/LLM_PROVIDER/);
  has(/DEMO_PASSWORD/);
  has(/AUTH_LOGIN_LIMIT/);
  has(/SAMPLE_ANALYSIS_IDS[^\n]*15/);
  has(/AI_LIMITS_EXEMPT_USER_IDS/);
  has(/시연 계정\(1\)의 분석이 아닌 사전 분석: 12/);
  has(/팀/);
  has(/사전 분석 ①\(#12\) 자소서 확인 기록 없음/);
  has(/마무리 사전 분석 ②\(#15\)에 DONE 실행 흐름이 없다/);
  // QA-1: 흐름 단원이 없는 옛 분석을 ①로 쓰면 비회원 체험(/try)이 빈다
  has(/사전 분석 ①\(#12\)에 따라 읽을 흐름 단원이 없다/);
  has(/최근 백업 db-[\d-]+\.sql\.gz가 24시간보다 오래됐다/);
  assert.ok(!warned.some((line) => /AUTH_SIGNUP_LIMIT|AUTH_REFRESH_LIMIT/.test(line)), '발표 값 이상인 AUTH_*는 ✅');
  // 공개 비밀번호와 같다고 알리지만 그 값은 출력하지 않는다
  assert.ok(!r.stdout.includes(PUBLIC_DEMO_PASSWORD));
});

test('O1b AC2 백업·시연 계정이 없어도 멈추지 않고 ⚠️, openai인데 키가 없거나 SAMPLE_ANALYSIS_IDS가 숫자 목록이 아니면 ⚠️', () => {
  const r = runPreflight(
    { ...READY, STUB_SQL_DEMO_ID: '', STUB_ENV_OPENAI_API_KEY: '', STUB_ENV_SAMPLE_ANALYSIS_IDS: '12) OR (1=1' },
    { backupAgeHours: null },
  );
  assert.equal(r.status, 1);
  const warned = warnings(r).join('\n');
  assert.match(warned, /OPENAI_API_KEY 없음/);
  assert.match(warned, /백업/);
  assert.match(warned, /시연 계정/);
  assert.match(warned, /SAMPLE_ANALYSIS_IDS/);
  // 공백을 지운 뒤 검사하므로 원문 모양이 아니라 사전 분석 조회 자체가 없어야 한다 (리뷰: 거짓 통과)
  assert.doesNotMatch(r.sql, /FROM analyses|1=1/, '숫자 목록이 아닌 SAMPLE_ANALYSIS_IDS는 SQL에 넣지 않는다');
  assert.match(r.lines.at(-1), /⚠️ \d+개/);
});

test('강사 리뷰 3 preflight는 크기 0·잘린 백업을 통과시키지 않는다', () => {
  const full = gzipSync(DUMP_SQL);
  for (const [name, backup] of [
    ['크기 0', ''],
    ['잘린 gz', full.subarray(0, full.length / 2)],
  ]) {
    const r = runPreflight(READY, { backup });
    assert.equal(r.status, 1, `${name}: ${r.stdout}`);
    assert.match(warnings(r).join('\n'), /최근 백업 db-[\d-]+\.sql\.gz가 비었거나 손상됐다/, name);
  }
});

test('O1b AC2 DEMO_EMAIL에 따옴표 등 이메일이 아닌 값이 오면 SQL에 넣지 않고 ⚠️', () => {
  const r = runPreflight({ ...READY, DEMO_EMAIL: "x' OR '1'='1" });
  assert.equal(r.status, 1);
  assert.match(warnings(r).join('\n'), /DEMO_EMAIL 형식이 이메일이 아니다/);
  assert.doesNotMatch(r.sql, /email =|'1'='1/);
});

test('O1b AC2 DB에는 읽기 전용 트랜잭션의 SELECT만 보낸다', () => {
  const r = runReady();
  const statements = r.sql.split('\n---\n').map((s) => s.trim()).filter(Boolean);
  assert.ok(statements.length >= 4, `DB 조회가 ${statements.length}번뿐이다`);
  // 장면 5는 사전 분석 ①(SAMPLE_ANALYSIS_IDS 첫 ID)의 기록만 연다 (리뷰)
  assert.ok(statements.some((sql) => /cover_letter_checks[\s\S]*analysis_id = 12 /.test(sql)), '자소서 기록은 사전 분석 ①로 거른다');
  for (const sql of statements) {
    assert.match(sql, /^SET SESSION TRANSACTION READ ONLY;/, sql);
    assert.doesNotMatch(sql, /\b(INSERT|UPDATE|DELETE|DROP|ALTER|TRUNCATE|CREATE|GRANT|REPLACE)\b/i, sql);
  }
});

test('O1b AC3 preflight.sh는 bash -n 문법 검사를 통과하고 LF·실행 권한이다', () => {
  const r = spawnSync('bash', ['-n', join(ROOT, PREFLIGHT)], { encoding: 'utf8' });
  assert.equal(r.status, 0, r.stderr);
  assert.ok(!read(PREFLIGHT).includes('\r'), 'CRLF가 있으면 VM bash가 실패한다');
  const mode = spawnSync('git', ['ls-files', '-s', PREFLIGHT], { cwd: ROOT, encoding: 'utf8' }).stdout;
  assert.match(mode, /^100755 /, 'git에 실행 권한(100755)으로 넣는다 (git update-index --chmod=+x)');
});

test('O1b AC3 preflight.sh는 비밀 키 변수를 echo·printf로 내보내지 않고 .env를 통째로 읽거나 set -x를 켜지 않으며 bash 3.2 문법만 쓴다', () => {
  const script = read(PREFLIGHT);
  for (const line of script.split('\n')) {
    if (!/\b(echo|printf)\b/.test(line)) continue;
    for (const key of SECRET_KEYS) {
      assert.doesNotMatch(line, new RegExp(`\\$\\{?${key}\\b`), `비밀 키 ${key}를 출력한다: ${line.trim()}`);
    }
  }
  assert.doesNotMatch(script, /^\s*set\s+-[a-z]*x/m, 'set -x는 비밀값을 명령 줄째 출력한다');
  assert.doesNotMatch(script, /(^|\s)(source|\.)\s+\S*\.env\b/m, '.env를 셸로 읽지 않는다 (컨테이너 환경변수만 본다)');
  assert.doesNotMatch(script, /\b(INSERT|UPDATE|DELETE|DROP|ALTER|TRUNCATE)\b/, 'SQL은 SELECT만');
  // macOS 기본 bash 3.2(js-home)에서도 하네스 테스트가 돈다: bash 4+ 전용 문법을 쓰지 않는다 (Codex 리뷰)
  assert.doesNotMatch(script, /declare -A|\b(mapfile|readarray)\b|\$\{\w+(,,|\^\^)\}/, 'bash 4+ 전용 문법');
});

/** README 9절 `deploy/.env` 최종값 표의 키 (첫 칸이 `KEY`인 줄). */
function readmeFinalEnvKeys() {
  const section = read('deploy/README.md').split(/^## 9\. /m)[1];
  assert.ok(section, 'deploy/README.md에 9절이 없다');
  const body = section.split(/^## /m)[0];
  return [...body.matchAll(/^\| `([A-Z][A-Z0-9_]*)`/gm)].map((m) => m[1]);
}

test('O1b AC3 README 9절 .env 표의 키는 모두 compose backend environment에 있다', () => {
  const keys = readmeFinalEnvKeys();
  const passed = backendEnvKeys();
  for (const key of [
    'LLM_PROVIDER',
    'ALLOW_MOCK_LLM',
    'OPENAI_API_KEY',
    'GMS_API_KEY',
    'GEMINI_API_KEY',
    'AI_LIMITS_EXEMPT_USER_IDS',
    'SAMPLE_ANALYSIS_IDS',
    'AUTH_LOGIN_LIMIT',
    'AUTH_SIGNUP_LIMIT',
    'AUTH_REFRESH_LIMIT',
    'DEMO_PASSWORD',
    'LLM_DAILY_TOKEN_LIMIT',
  ]) {
    assert.ok(keys.includes(key), `README 9절 표에 ${key}가 없다 (spec AC1 ②)`);
  }
  const missing = keys.filter((key) => !passed.has(key));
  assert.deepEqual(missing, [], `compose backend environment에 없는 키: ${missing.join(', ')}`);
});

// ── 강사 코드 리뷰 3·11 (백업·복구) ──

/**
 * 가짜 docker: 받은 인자를 STUB_LOG에 한 줄씩 남긴다. mysqldump·tar -cf는 백업 내용을 내보내고, 나머지 exec는 표준입력을 끝까지 읽는다.
 * mysql로 들어온 SQL은 STUB_SQL에 남긴다
 */
const BACKUP_DOCKER_STUB = `#!/usr/bin/env bash
args="$*"
printf '%s\\n' "$args" >> "$STUB_LOG"
case "$args" in
  *mysqldump*) cat "$STUB_DUMP" ;;
  *"tar -C /data -cf - uploads"*) printf 'tar' ;;
  *"DROP DATABASE"*) ;;
  *"exec -T mysql "*) cat >> "$STUB_SQL" ;;
  *"exec -T backend tar "*) cat > /dev/null ;;
  *" stop backend" | *" start backend") ;;
  *) echo "stub docker: 모르는 명령 $args" >&2; exit 9 ;;
esac
`;

/**
 * 임시 폴더에 deploy/<script>를 복사하고 가짜 docker를 PATH 앞에 둔 채 임시 폴더에서 돌린다 (실제 docker·DB·백업은 건드리지 않는다.
 * DOCKER_HOST도 없는 주소라 가짜가 빠져도 실제 docker에 닿지 않는다). files는 임시 폴더에 둘 파일, check는 지우기 전에 볼 것
 */
function runBackupScript(script, args, { files = {}, input = 'y\n', check = () => {} } = {}) {
  const dir = mkdtempSync(join(tmpdir(), 'backup-script-'));
  try {
    const stubDir = join(dir, 'bin');
    mkdirSync(stubDir);
    mkdirSync(join(dir, 'deploy'));
    copyFileSync(join(ROOT, 'deploy', script), join(dir, 'deploy', script));
    writeFileSync(join(stubDir, 'docker'), BACKUP_DOCKER_STUB, { mode: 0o755 });
    for (const [name, content] of Object.entries(files)) writeFileSync(join(dir, name), content);
    const paths = { STUB_LOG: 'docker.log', STUB_SQL: 'restored.sql', STUB_DUMP: 'dump.sql' };
    for (const name of Object.values(paths)) writeFileSync(join(dir, name), name === 'dump.sql' ? DUMP_SQL : '');
    const stubEnv = Object.fromEntries(Object.entries(paths).map(([key, name]) => [key, join(dir, name).replaceAll('\\', '/')]));
    const r = spawnSync(
      'bash',
      [
        '-c',
        'PATH="$(cygpath -u "$STUB_DIR" 2>/dev/null || printf %s "$STUB_DIR"):$PATH"; exec bash "$0" "$@"',
        `deploy/${script}`,
        ...args.map((arg) => arg.replace('<dir>', dir.replaceAll('\\', '/'))),
      ],
      {
        cwd: dir,
        encoding: 'utf8',
        input,
        env: { ...process.env, ...stubEnv, HOME: dir, STUB_DIR: stubDir, DOCKER_HOST: 'tcp://127.0.0.1:1' },
      },
    );
    check(dir);
    return { ...r, docker: readFileSync(join(dir, 'docker.log'), 'utf8'), sql: readFileSync(join(dir, 'restored.sql'), 'utf8') };
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
}

const DB_GZ = gzipSync(DUMP_SQL);

/** uploads 폴더 하나가 든 tar.gz (ustar 머리 512바이트 + 끝을 알리는 빈 블록 2개). */
function uploadsTarGz() {
  const header = Buffer.alloc(512);
  header.write('uploads/', 0);
  header.write('0000755\0', 100);
  header.write('0000000\0', 108);
  header.write('0000000\0', 116);
  header.write('00000000000\0', 124);
  header.write('00000000000\0', 136);
  header.write('        ', 148);
  header.write('5', 156);
  header.write('ustar\x0000', 257);
  const sum = header.reduce((a, b) => a + b, 0);
  header.write(`${sum.toString(8).padStart(6, '0')}\0 `, 148);
  return gzipSync(Buffer.concat([header, Buffer.alloc(1024)]));
}

test('강사 리뷰 3 restore.sh는 백업을 끝까지 확인하지 못하면 docker를 한 번도 부르지 않는다 (DROP·backend 정지 없음)', () => {
  const uploads = uploadsTarGz();
  for (const [name, files, args] of [
    ['빈 파일', { 'db.sql.gz': '' }, ['db.sql.gz']],
    ['잘린 gz', { 'db.sql.gz': DB_GZ.subarray(0, DB_GZ.length / 2) }, ['db.sql.gz']],
    ['완료 문구 없는 덤프', { 'db.sql.gz': gzipSync(DUMP_SQL.replace(/-- Dump completed.*\n/, '')) }, ['db.sql.gz']],
    ['vibenote DB를 고르지 않는 덤프', { 'db.sql.gz': gzipSync(DUMP_SQL.replace('USE `vibenote`;', '')) }, ['db.sql.gz']],
    ['DB 자리에 uploads', { 'uploads.tar.gz': uploads }, ['uploads.tar.gz']],
    ['두 파일 순서를 바꿈', { 'db.sql.gz': DB_GZ, 'uploads.tar.gz': uploads }, ['uploads.tar.gz', 'db.sql.gz']],
    ['uploads 자리에 DB 백업', { 'db.sql.gz': DB_GZ }, ['db.sql.gz', 'db.sql.gz']],
    ['잘린 uploads', { 'db.sql.gz': DB_GZ, 'uploads.tar.gz': uploads.subarray(0, 40) }, ['db.sql.gz', 'uploads.tar.gz']],
    ['uploads 파일 없음', { 'db.sql.gz': DB_GZ }, ['db.sql.gz', 'none.tar.gz']],
    ['DB 파일 없음', {}, ['none.sql.gz']],
    ['인자 없음', {}, []],
  ]) {
    // 절대 경로로 넘겨 경로 해석(리뷰 11)과 따로 본다
    const r = runBackupScript('restore.sh', args.map((arg) => `<dir>/${arg}`), { files });
    assert.equal(r.docker, '', `${name}: docker를 불렀다`);
    assert.equal(r.status, 2, `${name}: ${r.stdout}${r.stderr}`);
    assert.notEqual(r.stderr, '', `${name}: 이유를 알려야 한다`);
  }
});

test('강사 리뷰 3·11 restore.sh는 정상 백업을 실행한 폴더 기준 상대 경로로도 받아 업로드 → 정지 → DROP → 복구 → 시작 순서로 한다', () => {
  const files = { 'db.sql.gz': DB_GZ, 'uploads.tar.gz': uploadsTarGz() };
  for (const args of [['db.sql.gz', './uploads.tar.gz'], ['<dir>/db.sql.gz', '<dir>/uploads.tar.gz']]) {
    const r = runBackupScript('restore.sh', args, { files });
    assert.equal(r.status, 0, r.stdout + r.stderr);
    const order = ['tar -C /data -xf -', 'stop backend', 'DROP DATABASE IF EXISTS vibenote', 'mysql -uroot\n', 'start backend'].map((s) =>
      r.docker.indexOf(s),
    );
    assert.ok(order.every((at, i) => at >= 0 && (i === 0 || at > order[i - 1])), `순서 ${order}:\n${r.docker}`);
    assert.equal(r.sql, DUMP_SQL, '덤프 전체가 mysql로 간다');
  }
});

test('강사 리뷰 3 restore.sh는 확인 질문에 y가 아니면 아무것도 하지 않는다', () => {
  const r = runBackupScript('restore.sh', ['db.sql.gz'], { files: { 'db.sql.gz': DB_GZ }, input: 'n\n' });
  assert.equal(r.status, 0, r.stderr);
  assert.match(r.stdout, /취소했습니다/);
  assert.equal(r.docker, '');
});

test('강사 리뷰 11 backup.sh의 상대 경로는 실행한 폴더 기준이고, 만든 백업은 restore.sh 검사를 통과할 모양이다', () => {
  const list = (dir) => (existsSync(dir) ? readdirSync(dir).sort() : null);
  for (const arg of ['./backups', '<dir>/backups']) {
    let made;
    let inDeploy;
    let dump;
    const r = runBackupScript('backup.sh', [arg], {
      check: (dir) => {
        made = list(join(dir, 'backups'));
        inDeploy = list(join(dir, 'deploy'));
        const db = made?.find((name) => name.startsWith('db-'));
        if (db) dump = gunzipSync(readFileSync(join(dir, 'backups', db))).toString('utf8');
      },
    });
    assert.equal(r.status, 0, r.stdout + r.stderr);
    assert.deepEqual(inDeploy, ['backup.sh'], 'deploy/ 안에 백업 폴더를 만들지 않는다');
    assert.equal(made?.length, 2, `backups에 ${made}`);
    assert.match(made[0], /^db-\d{8}-\d{6}\.sql\.gz$/);
    assert.match(made[1], /^uploads-\d{8}-\d{6}\.tar\.gz$/);
    assert.equal(dump, DUMP_SQL);
  }
  // restore.sh·preflight.sh는 덤프 끝의 완료 문구(주석)를 본다: 주석을 빼는 옵션을 쓰면 모든 백업이 거절된다
  assert.doesNotMatch(read('deploy/backup.sh'), /--(skip-comments|compact|comments=0)/);
});

test('강사 리뷰 11 저장소 안에 만든 백업은 커밋 후보가 되지 않는다 (회원 이메일·비밀번호 해시가 들어 있다)', () => {
  for (const path of ['backups/db-20261223-043000.sql.gz', 'deploy/backups/uploads-20261223-043000.tar.gz', 'db-20261223-043000.sql.gz.part']) {
    const r = spawnSync('git', ['check-ignore', '-q', path], { cwd: ROOT });
    assert.equal(r.status, 0, `${path}가 .gitignore에 없다`);
  }
});

// ── 강사 코드 리뷰 19 (실행기 스레드 수) ──

test('강사 리뷰 19 실행기 스레드 수는 모두 환경변수로 받고 yml·compose·.env.example의 기본값이 같다', () => {
  const block = read('backend/src/main/resources/application.yml').split(/^ {2}executors:\s*$/m)[1].split(/^ {0,2}\S/m)[0];
  const rows = [...block.matchAll(/^ {4}([a-z][a-z-]*): \{ threads: (.+?), queue: \d+ \}\s*$/gm)];
  assert.equal(rows.length, [...block.matchAll(/^ {4}[a-z][a-z-]*:/gm)].length, '읽지 못한 실행기 줄이 있다');
  assert.ok(rows.length >= 6);
  const compose = services(read('deploy/compose.yml')).backend;
  const example = read('deploy/.env.example').split(/\r?\n/);
  for (const [, name, threads] of rows) {
    const key = `JOBS_EXECUTORS_${name.toUpperCase().replaceAll('-', '_')}_THREADS`;
    const value = threads.match(new RegExp(`^"\\$\\{${key}:(\\d+)\\}"$`))?.[1];
    assert.ok(value, `${name} 스레드 수를 "\${${key}:기본값}"으로 적는다 (지금 ${threads})`);
    assert.ok(compose.includes(`${key}: \${${key}:-${value}}`), `compose backend에 ${key} 기본값 ${value}이 없다`);
    assert.ok(example.includes(`${key}=${value}`), `.env.example에 ${key}=${value}가 없다`);
  }
});
