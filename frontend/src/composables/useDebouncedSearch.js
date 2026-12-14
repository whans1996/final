// 서버 검색 칸 (UC-9 U10): 입력을 멈추고 0.3초 뒤 검색하고, Enter(폼 제출)는 기다리지 않고 바로 검색한다.
// const { searchNow } = useDebouncedSearch(keywordInput, (opts) => onSearch(opts), { current: () => conditions.value.keyword })
// - search({ debounced: true })로 부르면 쓰는 쪽이 router.replace로 기록을 쌓지 않게 할 수 있다 (한 글자마다 뒤로 가기가 늘지 않게)
// - current: 지금 적용된 검색어. 주소에서 입력란을 다시 채우는 것처럼 값이 같아지는 변경은 검색하지 않는다
import { onBeforeUnmount, watch } from 'vue'

export const SEARCH_DEBOUNCE_MS = 300

export function useDebouncedSearch(input, search, { delay = SEARCH_DEBOUNCE_MS, current } = {}) {
  let timer = null
  const cancel = () => {
    clearTimeout(timer)
    timer = null
  }

  watch(input, (value) => {
    cancel()
    if (current && String(value ?? '').trim() === String(current() ?? '').trim()) return
    timer = setTimeout(() => {
      timer = null
      search({ debounced: true })
    }, delay)
  })

  onBeforeUnmount(cancel)

  /** Enter·검색 버튼: 기다리던 검색을 버리고 바로 */
  function searchNow() {
    cancel()
    search({ debounced: false })
  }

  return { searchNow, cancel }
}
