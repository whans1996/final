// 시안의 아래쪽 알림 한 줄 (.tst)
import { onBeforeUnmount, ref } from 'vue'

export function useToast() {
  const toast = ref('')
  let timer
  function say(message) {
    toast.value = message
    clearTimeout(timer)
    timer = setTimeout(() => (toast.value = ''), 3200)
  }
  onBeforeUnmount(() => clearTimeout(timer))
  return { toast, say }
}
