// 확인창 하나를 앱 전체가 나눠 쓴다 (UC-9 U3: window.confirm 대신 ConfirmDialog).
// App.vue가 <ConfirmHost />를 한 번 마운트하고, 화면은 `if (!(await askConfirm(문구))) return`으로 묻는다.
// 문구의 첫 문장(? 또는 .까지)이 제목, 나머지가 본문이 된다. 호스트가 없으면(부품 단독 테스트) window.confirm으로 묻는다.
import { reactive } from 'vue'

export const confirmState = reactive({
  open: false,
  title: '',
  message: '',
  confirmLabel: '확인',
  danger: true,
})

let resolver = null
let hosts = 0

/** ConfirmHost가 마운트·해제될 때 부른다 */
export function registerConfirmHost() {
  hosts += 1
  return () => {
    hosts -= 1
    settleConfirm(false)
  }
}

export function splitConfirmText(text) {
  const match = /^([^\n]+?[?.])(?:\s+|\n)([\s\S]+)$/.exec(text.trim())
  return match ? { title: match[1], message: match[2].trim() } : { title: text.trim(), message: '' }
}

/**
 * @param {string} text 물을 문구 ("이 댓글을 삭제할까요?" 또는 "제목? 본문")
 * @param {{ confirmLabel?: string, danger?: boolean }} [options] 확인 버튼 글자(기본: 삭제를 묻으면 "삭제", 아니면 "확인")
 * @returns {Promise<boolean>}
 */
export function askConfirm(text, { confirmLabel, danger = true } = {}) {
  if (hosts === 0) return Promise.resolve(window.confirm(text))
  settleConfirm(false) // 앞의 질문이 열려 있으면 취소로 끝낸다
  const { title, message } = splitConfirmText(text)
  Object.assign(confirmState, {
    title,
    message,
    confirmLabel: confirmLabel ?? (/삭제|지워요|지웁니다|지울/.test(text) ? '삭제' : '확인'),
    danger,
    open: true,
  })
  return new Promise((resolve) => {
    resolver = resolve
  })
}

export function settleConfirm(value) {
  confirmState.open = false
  const resolve = resolver
  resolver = null
  resolve?.(value)
}
