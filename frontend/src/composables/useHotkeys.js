// 화면 단축키 (WP-12a AC13·AC14). useHotkeys({ '[': prev, ']': next, 'Mod+k': open }, { label: '이전·다음 단계' })
// - 키 이름은 KeyboardEvent.key (글자는 대소문자 무시). 조합은 'Mod+k'(맥 ⌘, 그 밖 Ctrl)·'Ctrl+'·'Alt+'·'Shift+'
// - 입력창(input·textarea·select·contenteditable)에 포커스가 있으면 한 글자·화살표 단축키는 무시하고 Mod·Ctrl·Alt 조합과 Esc만 받는다
// - IME 조합 중(isComposing)이면 모두 무시한다. 맞으면 preventDefault하고, 여러 화면이 같은 키를 쓰면 나중에 등록한 쪽이 받는다
// - 다른 처리기가 이미 처리한 키(defaultPrevented: StepRail·ScenarioTabs·BaseTabs의 화살표)와 열린 대화상자·메뉴·목록 상자
//   안에서 난 키는 받지 않는다 (Esc가 대화상자를 닫고, 모달 뒤 화면으로 키가 새지 않게, PR 리뷰)
// - 조합 없는 스페이스·Enter는 버튼·링크 등에 포커스가 있으면 받지 않는다 (그 요소를 누르는 키라서, WP-7 PR 리뷰)
// - 글자·숫자 키는 event.code(KeyK·Digit1)로도 맞춘다 (맥 Alt+k는 key가 ˚, 한글 입력 상태는 자모로 온다)
// - effect scope(컴포넌트)가 사라지면 해제된다. registeredHotkeys()는 label이 있는 살아 있는 등록 목록 (WP-12b `?` 도움말)
import { getCurrentScope, onScopeDispose, shallowReactive } from 'vue'

const registry = shallowReactive([])
let listening = false

/** 맥(⌘)인지. userAgentData가 있으면 그것을, 없으면 navigator.platform을 본다 */
export function isMac() {
  if (typeof navigator === 'undefined') return false
  const platform = navigator.userAgentData?.platform || navigator.platform || ''
  return /mac|iphone|ipad|ipod/i.test(platform)
}

function parse(combo) {
  const parts = combo.split('+')
  // '+' 키 자체('Shift++')는 마지막 빈 조각 두 개로 나온다
  const key = combo.endsWith('++') ? '+' : parts.at(-1)
  const mods = new Set(parts.slice(0, combo.endsWith('++') ? -2 : -1).map((m) => m.toLowerCase()))
  return { combo, key: key.length === 1 ? key.toLowerCase() : key, mods }
}

function matches({ key, mods }, event) {
  const mac = isMac()
  const wantMeta = mods.has('meta') || (mods.has('mod') && mac)
  const wantCtrl = mods.has('ctrl') || (mods.has('mod') && !mac)
  if (event.metaKey !== wantMeta || event.ctrlKey !== wantCtrl) return false
  if (event.altKey !== mods.has('alt')) return false
  // Shift는 적었을 때만 본다 ('?'·'['처럼 Shift로 치는 글자가 있다)
  if (mods.has('shift') && !event.shiftKey) return false
  const pressed = event.key.length === 1 ? event.key.toLowerCase() : event.key
  if (pressed === key) return true
  if (/^[a-z]$/.test(key)) return event.code === `Key${key.toUpperCase()}`
  if (/^[0-9]$/.test(key)) return event.code === `Digit${key}`
  return false
}

const OVERLAY = '[role="dialog"], [role="alertdialog"], [role="menu"], [role="listbox"]'
const inOverlay = (target) => target instanceof Element && Boolean(target.closest(OVERLAY))

/** 포커스를 받으면 스페이스·Enter로 누르는 요소 (버튼·링크·summary·탭·체크박스 역할 등) */
export const ACTIVATABLE =
  'button, a[href], summary, [role="button"], [role="link"], [role="checkbox"], [role="radio"], [role="switch"], [role="tab"], [role="menuitem"]'
/** target이 ACTIVATABLE 요소이거나 그 안에 있는지. 화면 단축키가 그 요소의 키와 겹치지 않게 비킬 때 쓴다 (GradeButtons 1~4) */
export const isActivatable = (target) =>
  target instanceof Element && Boolean(target.closest(ACTIVATABLE))
/** 조합 없는 스페이스·Enter는 포커스 받은 버튼·링크를 누르는 키다 */
const activatesFocused = ({ key, mods }, target) =>
  (key === ' ' || key === 'Enter') && mods.size === 0 && isActivatable(target)

function isTyping(target) {
  if (!(target instanceof Element)) return false
  return Boolean(
    target.closest('input, textarea, select, [contenteditable=""], [contenteditable="true"]'),
  )
}

const allowedWhileTyping = ({ key, mods }) =>
  key === 'Escape' || mods.has('mod') || mods.has('ctrl') || mods.has('meta') || mods.has('alt')

function onKeydown(event) {
  if (event.defaultPrevented || event.isComposing || event.keyCode === 229) return
  if (inOverlay(event.target)) return
  const typing = isTyping(event.target)
  for (let i = registry.length - 1; i >= 0; i--) {
    const entry = registry[i]
    const hit = entry.keys.find(
      (k) =>
        matches(k, event) &&
        (!typing || allowedWhileTyping(k)) &&
        !activatesFocused(k, event.target),
    )
    if (hit) {
      event.preventDefault()
      entry.handlers[hit.combo](event)
      return
    }
  }
}

function sync() {
  if (typeof window === 'undefined') return
  if (registry.length > 0 && !listening) window.addEventListener('keydown', onKeydown)
  if (registry.length === 0 && listening) window.removeEventListener('keydown', onKeydown)
  listening = registry.length > 0
}

/** 단축키를 등록하고 해제 함수를 돌려준다 (scope가 사라질 때도 해제된다) */
export function useHotkeys(handlers, { label } = {}) {
  const entry = { handlers, label, keys: Object.keys(handlers).map(parse) }
  registry.push(entry)
  sync()
  const dispose = () => {
    const i = registry.indexOf(entry)
    if (i >= 0) registry.splice(i, 1)
    sync()
  }
  if (getCurrentScope()) onScopeDispose(dispose)
  return dispose
}

/** 지금 살아 있는 단축키 중 label이 있는 것: [{ label, keys: ['[', ']'] }] (반응형으로 읽힌다) */
export function registeredHotkeys() {
  return registry
    .filter((e) => e.label)
    .map((e) => ({ label: e.label, keys: Object.keys(e.handlers) }))
}
