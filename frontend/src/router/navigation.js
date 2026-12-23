// 화면 이동의 기본기 (WP-12b). router/index.js는 붙이기만 한다.
// - AC13 scrollBehavior: 새 경로 맨 위, 뒤로·앞으로는 저장된 위치(화면이 길어질 때까지 기다린다, UX-17 AC39), 같은 경로에서 쿼리만 바뀌면 그대로, 해시는 그 요소(헤더 높이만큼 띄움)
// - AC16 재배포 뒤 열려 있던 탭의 화면 조각(동적 import) 로드 실패: 가려던 주소로 전체 새로고침.
//   같은 주소에서 RETRY_WINDOW_MS 안에 다시 실패하면 새로고침하지 않고(무한 반복 방지, sessionStorage) ChunkReloadNotice를 띄운다
// - AC14 탭 제목 `{meta.title} · 왜이코드`(없으면 nav.label). 상세 화면은 usePageTitle로 데이터 제목을 덮는다
// - AC15 앱 안에서 다른 경로로 가면 포커스를 #main으로 (첫 진입·쿼리만 바뀐 이동·새 화면이 이미 #main 안에 포커스를 둔 경우 제외)
import { nextTick, ref } from 'vue'
import { TAGLINE } from '@/utils/tagline'

export const SITE_TITLE = '왜이코드'

/** route → 탭 제목. meta.title이 빈 문자열이면(랜딩) 사이트 이름 + 한 줄 문구 (UX-8 AC46, index.html title과 같다) */
export function routeTitle(to) {
  const title = to.meta?.title ?? to.meta?.nav?.label
  return title ? `${title} · ${SITE_TITLE}` : `${SITE_TITLE} · ${TAGLINE}`
}

function focusMain() {
  const main = document.getElementById('main')
  if (!main) return
  const current = document.activeElement
  if (current && current !== document.body && main.contains(current)) return
  main.focus({ preventScroll: true })
}

/** 고정 헤더(h-14 = 56px) + 8px. 해시로 가는 요소가 헤더 밑에 가리지 않게 */
export const HASH_OFFSET = 64

// UX-17 AC39: 지금(마지막) 이동이 브라우저 뒤로·앞으로 가기인가. 가드와 화면이 새 이동과 나눠 다룬다
let popped = false
export const isPopNavigation = () => popped
export function trackPopNavigation(router) {
  let pending = false
  router.options.history.listen(() => {
    pending = true
  })
  router.beforeEach(() => {
    popped = pending
    pending = false
  })
}

/** 저장된 위치로 돌아가려고 화면이 길어지기를 기다리는 최대 시간 */
export const SCROLL_WAIT_MS = 1500
const SCROLL_CHECK_MS = 50
const USER_SCROLL = ['wheel', 'touchmove', 'keydown']
/** 기다리는 중인 위치 복원을 그만둔다. 라우터는 늦게 온 답도 그대로 적용하므로 다음 이동이 불러 준다 */
let cancelRestore = null

/**
 * UX-17 AC39: 뒤로 온 목록은 다시 불러오는 동안 짧아서 바로 옮기면 맨 위에 멈춘다. 저장된 위치까지 길어지면 옮긴다.
 * 끝내 짧으면 갈 수 있는 데까지 가고, 그사이 사용자가 직접 움직였거나 다른 곳으로 갔으면 건드리지 않는다(false).
 */
function restorePosition(saved) {
  const tallEnough = () =>
    document.documentElement.scrollHeight >= (saved.top ?? 0) + window.innerHeight
  if (!saved.top || tallEnough()) return saved
  return new Promise((resolve) => {
    let waited = 0
    const finish = (position) => {
      clearInterval(timer)
      cancelRestore = null
      USER_SCROLL.forEach((name) => window.removeEventListener(name, stop))
      resolve(position)
    }
    const stop = () => finish(false)
    cancelRestore = stop
    const timer = setInterval(() => {
      waited += SCROLL_CHECK_MS
      if (tallEnough() || waited >= SCROLL_WAIT_MS) finish(saved)
    }, SCROLL_CHECK_MS)
    USER_SCROLL.forEach((name) => window.addEventListener(name, stop, { passive: true }))
  })
}

export function scrollBehavior(to, from, savedPosition) {
  cancelRestore?.()
  if (savedPosition) return restorePosition(savedPosition)
  const samePath = to.path === from.path
  if (to.hash && (!samePath || to.hash !== from.hash)) return { el: to.hash, top: HASH_OFFSET }
  if (samePath) return false
  return { top: 0 }
}

// Chrome·Edge / Safari / Firefox
const CHUNK_ERROR =
  /Failed to fetch dynamically imported module|Importing a module script failed|error loading dynamically imported module/i

export function isChunkLoadError(error) {
  const message = typeof error === 'string' ? error : error?.message
  return typeof message === 'string' && CHUNK_ERROR.test(message)
}

export const CHUNK_RELOAD_KEY = 'vibenote.chunkReload'
export const RETRY_WINDOW_MS = 10_000

/** 같은 주소에서 다시 실패해 새로고침을 멈췄는지 (ChunkReloadNotice가 본다) */
export const chunkReloadFailed = ref(false)

// 저장소가 차단되면 window.sessionStorage 접근 자체가 SecurityError를 던진다 → 저장소 없이 (Codex 리뷰)
function defaultStorage() {
  try {
    return typeof window !== 'undefined' ? window.sessionStorage : null
  } catch {
    return null
  }
}
const defaultAssign = (url) => window.location.assign(url)

function readLast(storage) {
  try {
    return JSON.parse(storage?.getItem(CHUNK_RELOAD_KEY) ?? 'null')
  } catch {
    return null
  }
}

/**
 * 조각 로드 실패면 가려던 주소로 새로고침하고(같은 주소 10초 안 반복이면 안내만) true, 아니면 false.
 * @param {unknown} error
 * @param {string} path 가려던 주소 (fullPath)
 */
export function handleChunkError(
  error,
  path,
  { storage = defaultStorage(), assign = defaultAssign, now = Date.now() } = {},
) {
  if (!isChunkLoadError(error)) return false
  const last = readLast(storage)
  if (last?.path === path && now - last.at < RETRY_WINDOW_MS) {
    chunkReloadFailed.value = true
    return true
  }
  try {
    storage?.setItem(CHUNK_RELOAD_KEY, JSON.stringify({ path, at: now }))
  } catch {
    // 사생활 모드 등에서 못 쓰면 반복 방지 없이 새로고침만 한다
  }
  assign(path)
  return true
}

/**
 * 라우터에 조각 로드 실패 처리를 붙인다. 해제 함수를 돌려준다 (테스트용).
 * vite:preloadError(조각이 미리 받는 CSS·JS 실패)는 메시지가 달라 이동 중인 주소로 바로 새로고침한다.
 */
export function installNavigation(
  router,
  { storage = defaultStorage(), assign = defaultAssign, now = () => Date.now() } = {},
) {
  const deps = () => ({ storage, assign, now: now() })
  let pending = null

  router.beforeEach((to) => {
    pending = to.fullPath
  })
  router.afterEach((to, from, failure) => {
    pending = null
    if (failure) return
    // vue-router의 첫 진입은 from이 START_LOCATION(matched 빈 배열)이다
    const first = Array.isArray(from.matched) && from.matched.length === 0
    if (first || to.path !== from.path) document.title = routeTitle(to)
    if (!first && to.path !== from.path) nextTick().then(focusMain)
    // 새로고침 뒤 그 주소가 열렸으면 반복 방지 기록을 지운다
    if (readLast(storage)?.path === to.fullPath) {
      try {
        storage?.removeItem(CHUNK_RELOAD_KEY)
      } catch {
        // 무시
      }
    }
  })
  // 처리기를 하나라도 달면 라우터가 기본 콘솔 출력을 하지 않으므로, 조각 로드가 아닌 오류는 지금처럼 콘솔에 남긴다
  router.onError((error, to) => {
    const path = to?.fullPath ?? pending ?? window.location.pathname
    if (!handleChunkError(error, path, deps())) console.error(error)
  })

  const onPreloadError = (event) => {
    event.preventDefault()
    const path =
      pending ?? `${window.location.pathname}${window.location.search}${window.location.hash}`
    handleChunkError(new Error('Failed to fetch dynamically imported module'), path, deps())
  }
  window.addEventListener('vite:preloadError', onPreloadError)
  return () => window.removeEventListener('vite:preloadError', onPreloadError)
}
