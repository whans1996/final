// 분석이 끝나면 브라우저 알림 (WP-4 AC11, B1). 권한은 "끝나면 알림 받기"를 누를 때만 묻고,
// 탭이 숨겨진 채 끝났을 때만 알림을 띄운다. 알림을 누르면 그 탭으로 돌아온다.
import { ref } from 'vue'

function currentPermission() {
  if (typeof window === 'undefined' || typeof window.Notification === 'undefined') {
    return 'unsupported'
  }
  return window.Notification.permission
}

export function useCompletionNotice() {
  /** 'default' | 'granted' | 'denied' | 'unsupported' */
  const permission = ref(currentPermission())
  /** 이 화면에서 알림을 켰는지 (권한이 granted이고 버튼을 눌렀다) */
  const enabled = ref(false)

  async function enable() {
    if (permission.value === 'unsupported' || permission.value === 'denied') return false
    if (permission.value !== 'granted') {
      try {
        permission.value = await window.Notification.requestPermission()
      } catch {
        permission.value = currentPermission()
      }
    }
    enabled.value = permission.value === 'granted'
    return enabled.value
  }

  /** 켜져 있고 탭이 숨겨져 있을 때만 알림 1개를 띄운다. 띄웠으면 true. */
  function notify(title, body) {
    if (!enabled.value || permission.value !== 'granted') return false
    if (document.visibilityState !== 'hidden') return false
    let notification
    try {
      notification = new window.Notification(title, { body })
    } catch {
      // Android Chrome은 권한이 granted여도 생성자가 TypeError를 던진다 (서비스 워커 알림만 됨).
      // 폴링을 깨지 않게 삼키고, "브라우저 알림이 꺼져 있어요"로 바꾼다 (리뷰 반영)
      permission.value = 'unsupported'
      enabled.value = false
      return false
    }
    notification.onclick = () => {
      window.focus()
      notification.close()
    }
    return true
  }

  return { permission, enabled, enable, notify }
}
