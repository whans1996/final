// 움직임을 줄일지 (U-1a AC11·AC12, FR-1d AC43). 셋 중 하나라도 켜지면 줄인다:
// 1) OS 동작 줄이기(prefers-reduced-motion: reduce) — matchMedia를 구독해 바뀌면 따라가고 effect scope가 끝나면 끊는다
// 2) 앱 설정 "모션 끄기" — localStorage `vn.motion`이 'off' (setMotionPreference로 바꾸면 모든 화면이 바로 따라간다)
// 3) 주소의 `?motion=off` — 라우터가 있는 화면은 지금 route, 없으면 지금 주소
// matchMedia가 없는 환경(jsdom 등)은 OS 설정을 줄이지 않음(false)으로 본다.
import { computed, getCurrentInstance, getCurrentScope, onScopeDispose, ref, watch } from 'vue'

const QUERY = '(prefers-reduced-motion: reduce)'
const STORAGE_KEY = 'vn.motion'

function readPreference() {
  try {
    return localStorage.getItem(STORAGE_KEY) === 'off' ? 'off' : null
  } catch {
    return null
  }
}

// 앱 전체가 함께 보는 설정 (한 화면에서 바꾸면 다른 화면의 움직임도 멈춘다)
const preference = ref(readPreference())
syncMotionClass(preference.value === 'off')

/** 지금 모션 설정: 'off'(끔) 또는 null(기본, OS 설정을 따름) */
export function motionPreference() {
  return preference.value
}

/** CSS 움직임도 멈추게 <html>에 vn-motion-off를 붙이거나 뗀다 (main.css) */
export function syncMotionClass(off) {
  if (typeof document === 'undefined') return
  document.documentElement.classList.toggle('vn-motion-off', Boolean(off))
}

/** 모션 설정을 바꾼다. 'off'면 끄고, 그 밖의 값은 기본(OS 설정)으로 */
export function setMotionPreference(value) {
  preference.value = value === 'off' ? 'off' : null
  syncMotionClass(preference.value === 'off')
  try {
    if (preference.value) localStorage.setItem(STORAGE_KEY, 'off')
    else localStorage.removeItem(STORAGE_KEY)
  } catch {
    // 저장소를 못 쓰면 이번 방문에만
  }
}

export function useReducedMotion() {
  const media = typeof window !== 'undefined' ? window.matchMedia?.(QUERY) : null
  const osReduced = ref(Boolean(media?.matches))
  const onChange = (event) => {
    osReduced.value = event.matches
  }
  media?.addEventListener?.('change', onChange)
  if (getCurrentScope()) {
    onScopeDispose(() => media?.removeEventListener?.('change', onChange))
  }
  // 라우터를 쓰는 화면이면 route가 바뀔 때 따라간다 (currentRoute는 ref)
  const currentRoute =
    getCurrentInstance()?.appContext.config.globalProperties.$router?.currentRoute
  const urlOff = computed(() => {
    if (currentRoute) return currentRoute.value?.query?.motion === 'off'
    if (typeof window === 'undefined') return false
    return new URLSearchParams(window.location.search).get('motion') === 'off'
  })
  // ?motion=off도 CSS 움직임(hl-sweep 등)까지 멈추게 <html> 클래스를 맞춘다 (설정이 꺼짐이면 그대로 둔다)
  if (getCurrentScope()) {
    watch(urlOff, (off) => syncMotionClass(off || preference.value === 'off'), { immediate: true })
  }
  return computed(() => osReduced.value || preference.value === 'off' || urlOff.value)
}
