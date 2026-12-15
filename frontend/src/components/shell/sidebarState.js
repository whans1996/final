// 옆 메뉴 접힘 상태 (F-29b AC3, NU-1c AC-C2). 새로고침 뒤에도 유지되게 localStorage에 둔다.
// 사람이 한 번도 누르지 않았으면(저장값 없음) 화면이 정한 기본값을 따른다: 분석 상세만 접힌 채로 연다.
import { computed, ref, toValue } from 'vue'

export const SIDEBAR_KEY = 'vibenote.sidebar'

function readStored() {
  try {
    const value = localStorage.getItem(SIDEBAR_KEY)
    return value === 'collapsed' || value === 'expanded' ? value : null
  } catch {
    return null // 저장소가 막힌 브라우저
  }
}

/**
 * 저장값(없으면 기본값)으로 접힘 상태를 만든다. setCollapsed는 저장까지 한다.
 * @param defaultCollapsed 저장값이 없을 때 접을지 (boolean·ref·getter)
 */
export function useSidebarState(defaultCollapsed = false) {
  const stored = ref(readStored())
  const collapsed = computed(() =>
    stored.value === null ? Boolean(toValue(defaultCollapsed)) : stored.value === 'collapsed',
  )
  function setCollapsed(value) {
    stored.value = value ? 'collapsed' : 'expanded'
    try {
      localStorage.setItem(SIDEBAR_KEY, stored.value)
    } catch {
      // 저장하지 못해도 이번 방문에서는 반영한다
    }
  }
  return { collapsed, setCollapsed }
}
