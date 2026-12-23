// UX-17 AC39 알림 링크 열기. 지금 보고 있는 화면의 알림이면(예: 보던 글의 새 댓글) 라우터는 같은 주소라 움직이지 않으므로
// 화면을 새로 그려 새 내용을 불러온다. App.vue의 RouterView가 screenKey를 key로 쓴다.
import { ref } from 'vue'
import { askConfirm } from '@/composables/useConfirmDialog'
import { LEAVE_DIALOG, hasUnsavedInput } from '@/composables/useLeaveGuard'

export const screenKey = ref(0)

/** 해시(#comment-5)만 다른 주소도 같은 화면이다 */
const screenOf = (location) => location.fullPath.replace(/#.*$/, '')

/**
 * @param {import('vue-router').Router} router
 * @param {string} link 앱 안 주소
 */
export async function openLink(router, link) {
  const to = router.resolve(link)
  const now = router.currentRoute.value
  if (screenOf(to) !== screenOf(now)) return router.push(link)
  if (
    hasUnsavedInput() &&
    !(await askConfirm(`${LEAVE_DIALOG.title}. 새 내용을 보려면 이 화면을 다시 불러와야 해요.`, {
      confirmLabel: '다시 불러오기',
    }))
  )
    return
  if (to.fullPath !== now.fullPath) await router.push(link)
  screenKey.value += 1
}
