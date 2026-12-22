// 시안 화면이 자기 머리말을 직접 그릴 때 쓰는 알림·내 메뉴·안내 한 줄 (지도 화면).
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchNotifications } from '@/api/notifications'
import { useLogout } from '@/components/shell/useLogout'
import { useAuthStore } from '@/stores/auth'
import { useNotificationsStore } from '@/stores/notifications'
import { formatRelativeTime } from '@/utils/relativeTime'

export function useDcApp() {
  const auth = useAuthStore()
  const notifications = useNotificationsStore()
  const router = useRouter()
  const logout = useLogout()
  const open = ref('')
  const list = ref([])
  const toast = ref('')
  let timer = null

  function say(text) {
    toast.value = text
    clearTimeout(timer)
    timer = setTimeout(() => (toast.value = ''), 3200)
  }
  async function bell() {
    open.value = open.value === 'bell' ? '' : 'bell'
    if (open.value !== 'bell') return
    try {
      list.value = (await fetchNotifications({ page: 1, size: 4 })).items ?? []
    } catch {
      list.value = []
    }
  }
  const onKey = (event) => {
    if (event.key === 'Escape') open.value = ''
  }
  onMounted(() => {
    window.addEventListener('keydown', onKey)
    if (auth.isLoggedIn) notifications.refreshCount().catch(() => {})
  })
  onBeforeUnmount(() => {
    window.removeEventListener('keydown', onKey)
    clearTimeout(timer)
  })

  /** 템플릿의 d.app */
  function app() {
    const name = auth.user?.nickname ?? ''
    const unread = notifications.unreadCount ?? 0
    return {
      me: name,
      ini: name.charAt(0),
      unread: unread > 0,
      bellL: unread ? `알림 ${unread}개` : '알림',
      bell: open.value === 'bell',
      menu: open.value === 'menu',
      bellGo: bell,
      menuGo: () => (open.value = open.value === 'menu' ? '' : 'menu'),
      readAll: () => notifications.markAllRead().catch(() => {}),
      out: logout,
      al: list.value.map((item) => ({
        t: item.title ?? item.message,
        s: formatRelativeTime(item.createdAt),
        c: item.read ? '#E4EBEA' : '#FF5C1A',
        go: () => {
          open.value = ''
          if (!item.read) notifications.markRead(item.id).catch(() => {})
          router.push(item.link)
        },
      })),
      ask: false,
      toast: toast.value,
    }
  }
  return { app, say }
}
