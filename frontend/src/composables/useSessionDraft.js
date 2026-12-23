import { ref, watch } from 'vue'

/**
 * 쓰던 글을 sessionStorage에 둔다 (탭을 닫으면 사라진다). 칸이 v-if로 사라졌다 다시 생겨도 이어 쓸 수 있게 한다 (강사 리뷰 6).
 * `key`는 회원과 대상을 포함한 문자열을 돌려주는 함수다 (예: `vibenote.fileExplain.{회원}.{분석}.{파일}`).
 *
 * - `reload()` 대상이 바뀌었을 때 그 대상의 글을 읽는다.
 * - `discard(at)` 보낸 글을 지운다. 응답을 기다리는 사이 대상이 바뀌거나 화면이 사라져도 맞게 지우도록 보낼 때의 key를 준다.
 */
export function useSessionDraft(key) {
  function read() {
    try {
      return sessionStorage.getItem(key()) ?? ''
    } catch {
      return ''
    }
  }
  function store(at, value) {
    try {
      if (value.trim()) sessionStorage.setItem(at, value)
      else sessionStorage.removeItem(at)
    } catch {
      // 저장소를 못 쓰면 초안만 남지 않는다
    }
  }

  const text = ref(read())
  // sync: 글과 대상이 한꺼번에 바뀌어도 앞 대상의 글을 새 대상의 key에 쓰지 않는다
  watch(text, (value) => store(key(), value), { flush: 'sync' })

  return {
    text,
    reload: () => {
      text.value = read()
    },
    discard: (at = key()) => {
      store(at, '')
      if (at === key()) text.value = ''
    },
  }
}
