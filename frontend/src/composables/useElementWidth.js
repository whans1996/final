// 요소의 지금 폭(px). SVG를 늘이지 않고 폭에 맞춰 다시 그릴 때 쓴다 (UX-17 물음표 길·지도)
import { onBeforeUnmount, onMounted, ref } from 'vue'

export function useElementWidth(el, initial = 0) {
  const width = ref(initial)
  let observer = null
  onMounted(() => {
    if (!el.value) return
    width.value = el.value.clientWidth || initial
    if (typeof ResizeObserver === 'undefined') return
    observer = new ResizeObserver(() => {
      if (el.value?.clientWidth) width.value = el.value.clientWidth
    })
    observer.observe(el.value)
  })
  onBeforeUnmount(() => observer?.disconnect())
  return width
}
