// 떠나기 경고 (WP-12a AC16·AC17). dirty(ref·getter)가 참인 동안
// - 앱 안 다른 화면으로 가면 ConfirmDialog("작성 중인 내용이 사라져요" · 머물기/떠나기)로 묻는다. 머물기면 이동을 취소한다
//   (App.vue는 aborted 이동에 셸을 바꾸지 않는다), 떠나기면 이동한다. 경로가 바뀌는 이동은 모두 묻고(같은 화면 안 params 변경 포함),
//   같은 경로에서 쿼리·해시만 바뀌는 이동은 묻지 않는다. 단 options.queryKeys에 든 쿼리(예: 한 화면 탭 'tab', NU-3 복습 탭)가
//   바뀌면 묻는다 — 탭을 바꾸면 그 탭 내용이 지워져서 (Codex P2)
// - 새로고침·탭 닫기는 beforeunload로 브라우저 기본 경고를 띄운다
// 저장 성공 뒤 이동은 dirty를 거짓으로 만든 다음 한다. 화면이 RouterView 밖에서 떠도(테스트) 동작하도록 router.beforeEach를 쓴다.
//
//   const { open: leaveOpen, stay, leave, dialog: leaveDialog } = useLeaveGuard(dirty)
//   <ConfirmDialog v-model:open="leaveOpen" v-bind="leaveDialog" @confirm="leave" @cancel="stay" />
import { getCurrentScope, onScopeDispose, ref, toValue } from 'vue'
import { useRouter } from 'vue-router'

export const LEAVE_DIALOG = Object.freeze({
  title: '작성 중인 내용이 사라져요',
  message: '이 화면을 떠나면 저장하지 않은 내용이 없어져요.',
  confirmLabel: '떠나기',
  cancelLabel: '머물기',
  initialFocus: 'cancel', // 머무는 쪽이 안전하다 (Enter로 바로 떠나지 않게)
})

/** "떠나기"를 고른 이동. 한 화면에 초안이 여러 개여도(질문 카드마다 가드 하나) 이동 하나에 한 번만 묻는다 (강사 리뷰 15) */
const approved = new WeakSet()

/** 지금 화면들에 걸린 dirty */
const watching = new Set()
/** 저장하지 않은 글이 있는가 (이동이 아닌 일로 화면을 다시 그리기 전에 묻는 곳이 쓴다: useOpenLink) */
export const hasUnsavedInput = () => [...watching].some((dirty) => toValue(dirty))

/**
 * @param {import('vue').MaybeRefOrGetter<boolean>} dirty
 * @param {{ queryKeys?: import('vue').MaybeRefOrGetter<string[]>, keeps?: (to, from) => boolean }} [options]
 *   keeps: 경로가 바뀌어도 쓰던 글이 남는 이동이면 true (예: 분석 방 이동, 서랍은 그대로다). 묻지 않는다
 */
export function useLeaveGuard(dirty, { queryKeys = [], keeps = () => false } = {}) {
  const router = useRouter()
  const open = ref(false)
  let pending = null
  // 라우터 없이 그려진 부품에서도 켜진 동안만 센다
  if (getCurrentScope()) {
    watching.add(dirty)
    onScopeDispose(() => watching.delete(dirty))
  }

  function settle(value) {
    open.value = false
    const resolve = pending
    pending = null
    resolve?.(value)
  }

  // 라우터 없이 그려지는 부품(단독 테스트·미리보기)은 새로고침 경고만 둔다 (UC-5 P1)
  const removeGuard = router
    ? router.beforeEach((to, from) => {
        const sameScreen =
          to.path === from.path &&
          (toValue(queryKeys) ?? []).every((k) => to.query[k] === from.query[k])
        if (!toValue(dirty) || sameScreen || keeps(to, from) || approved.has(to)) return true
        settle(false) // 묻는 중에 또 이동하면 앞의 이동은 취소
        open.value = true
        return new Promise((resolve) => {
          pending = (ok) => {
            if (ok) approved.add(to)
            resolve(ok)
          }
        })
      })
    : () => {}

  function onBeforeUnload(event) {
    if (!toValue(dirty)) return
    event.preventDefault()
    event.returnValue = ''
  }
  window.addEventListener('beforeunload', onBeforeUnload)

  if (getCurrentScope()) {
    onScopeDispose(() => {
      settle(false)
      removeGuard()
      window.removeEventListener('beforeunload', onBeforeUnload)
    })
  }

  return {
    open,
    dialog: LEAVE_DIALOG,
    /** 머물기 (ConfirmDialog @cancel: 대화상자는 스스로 닫힌다) */
    stay: () => settle(false),
    /** 떠나기 (ConfirmDialog @confirm) */
    leave: () => settle(true),
  }
}
