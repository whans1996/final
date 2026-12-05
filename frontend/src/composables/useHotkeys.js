// 화면 단축키 (WP-12a AC13·AC14). useHotkeys({ '[': prev, ']': next, 'Mod+k': open }, { label: '이전·다음 단계' })
// - 키 이름은 KeyboardEvent.key (글자는 대소문자 무시). 조합은 'Mod+k'(맥 ⌘, 그 밖 Ctrl)·'Ctrl+'·'Alt+'·'Shift+'
// - 입력창(input·textarea·select·contenteditable)에 포커스가 있으면 한 글자·화살표 단축키는 무시하고 Mod·Ctrl·Alt 조합과 Esc만 받는다
// - IME 조합 중(isComposing)이면 무시한다. 맞으면 preventDefault하고, 여러 화면이 같은 키를 쓰면 나중에 등록한 쪽이 받는다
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
  return pressed === key
}

function isTyping(target) {
  if (!(target instanceof Element)) return false
  return Boolean(
    target.closest('input, textarea, select, [contenteditable=""], [contenteditable="true"]'),
  )
}

const allowedWhileTyping = ({ key, mods }) =>
  key === 'Escape' || mods.has('mod') || mods.has('ctrl') || mods.has('meta') || mods.has('alt')

function onKeydown(event) {
  if (event.isComposing || event.keyCode === 229) return
  const typing = isTyping(event.target)
  for (let i = registry.length - 1; i >= 0; i--) {
    const entry = registry[i]
    const hit = entry.keys.find((k) => matches(k, event) && (!typing || allowedWhileTyping(k)))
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
