<script setup>
// UX-9 랜딩 마무리: 밤 바탕에 점 입자 구가 천천히 돌고 그 위에 "첫 번째 길" 시작 버튼.
// 입자는 canvas라 화면 읽기에는 보이지 않는다(aria-hidden). 동작 줄이기면 한 번만 그리고 멈춘다.
import { onBeforeUnmount, onMounted, ref } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { SIGNUP_TO } from './links'

const props = defineProps({ still: { type: Boolean, default: false } })
const emit = defineEmits(['show-sample'])

const canvas = ref(null)
const reduced = useReducedMotion()
let raf = 0
let onResize = null

onMounted(() => {
  const el = canvas.value
  const ctx = el?.getContext?.('2d')
  if (!ctx) return
  const css = getComputedStyle(el)
  const colors = ['--vn-text', '--vn-way', '--vn-scene-code-ink', '--vn-scene-mic-ink'].map(
    (v) => css.getPropertyValue(v).trim() || 'currentColor',
  )
  const dpr = window.devicePixelRatio || 1
  let w = 0
  let h = 0
  onResize = () => {
    w = el.width = el.offsetWidth * dpr
    h = el.height = el.offsetHeight * dpr
  }
  onResize()
  window.addEventListener('resize', onResize)
  const pts = Array.from({ length: 1200 }, (_, i) => {
    const u = ((i * 7919) % 2000) / 1000 - 1
    const t = ((i * 104729) % 6283) / 1000
    const r = Math.sqrt(1 - u * u)
    return [r * Math.cos(t), u, r * Math.sin(t), i % 4]
  })
  let a = 0
  const draw = () => {
    ctx.clearRect(0, 0, w, h)
    a += 0.0025
    const R = Math.min(w, h) * 0.42
    const ca = Math.cos(a)
    const sa = Math.sin(a)
    for (const p of pts) {
      const x = p[0] * ca - p[2] * sa
      const z = p[0] * sa + p[2] * ca
      ctx.globalAlpha = 0.25 + (0.65 * (z + 1)) / 2
      ctx.fillStyle = colors[p[3]]
      const s = ((z + 2) / 3) * 1.6 * dpr
      ctx.fillRect(w / 2 + x * R, h / 2 + p[1] * R, s, s)
    }
    // 동작 줄이기·?motion=off(스크린샷)면 한 번만 그리고 프레임 예약을 멈춘다 (Codex #572)
    if (!reduced.value && !props.still) raf = requestAnimationFrame(draw)
  }
  draw()
})
onBeforeUnmount(() => {
  cancelAnimationFrame(raf)
  if (onResize) window.removeEventListener('resize', onResize)
})
</script>

<template>
  <section
    class="relative h-[760px] overflow-hidden border-t border-border bg-bg text-text"
    aria-labelledby="landing-closing-title"
  >
    <canvas ref="canvas" class="absolute inset-0 size-full" aria-hidden="true" />
    <div class="relative z-[2] flex h-full flex-col items-center justify-center px-4 text-center">
      <h2
        id="landing-closing-title"
        class="m-0 text-[clamp(2.25rem,4.4vw,4rem)] leading-tight font-normal tracking-[-0.04em] break-keep"
      >
        오늘 내 저장소에서<br />첫 번째 길을 따라가 보세요
      </h2>
      <p class="m-0 mt-5 mb-9 text-text-muted">샘플 분석은 로그인 없이 바로 열려요.</p>
      <div class="flex flex-col gap-3 sm:flex-row">
        <BaseButton :to="SIGNUP_TO" data-action="closing-signup">첫 길 따라가기</BaseButton>
        <button
          type="button"
          class="h-12 rounded-full border-[1.5px] border-ink bg-surface px-6 font-semibold text-text hover:bg-primary-soft"
          @click="emit('show-sample')"
        >
          샘플 분석 보기
        </button>
      </div>
    </div>
  </section>
</template>
