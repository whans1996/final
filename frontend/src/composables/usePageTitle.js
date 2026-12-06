// 상세 화면의 탭 제목 (WP-12b AC14): usePageTitle(() => concept.value?.name). 값이 생기면 "{값} · 바이브노트"로 바꾼다.
// 값이 없는 동안(불러오는 중)은 router/navigation.js가 정한 route 제목(meta.title)이 그대로다. 화면을 떠나면 더 바꾸지 않는다
import { watchEffect } from 'vue'
import { SITE_TITLE } from '@/router/navigation'

export function usePageTitle(getter) {
  watchEffect(() => {
    const name = String(getter() ?? '').trim()
    if (name) document.title = `${name} · ${SITE_TITLE}`
  })
}
