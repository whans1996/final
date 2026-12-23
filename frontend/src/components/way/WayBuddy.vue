<script setup>
// 물음표 캐릭터 (UX-18). 평소에는 숨 쉬고 가끔 둘러보며, right()·wrong()·walk()·done()으로 크게 반응한다.
// 장식이라 화면 낭독기는 읽지 않는다: 맞음·틀림은 쓰는 쪽이 글로 함께 적는다.
// 동작 줄이기면 끝 자세로 서 있고, still이면 처음부터 그 자세로 멈춰 있다 (목록 속 작은 그림).
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { POSES, Rig } from './rig'

const props = defineProps({
  /** 키 (px) */
  size: { type: Number, default: 120 },
  /** 자세: q(물음표) · ex(느낌표) · droop · up · tilt */
  pose: { type: String, default: 'q', validator: (v) => v in POSES },
  /** 평소 표정: idle curious think focus smile happy star wow worry sad sleepy sleep */
  mood: { type: String, default: 'idle' },
  /** 꾸미기: sprout(새싹) · helmet(안전모) · scarf(목도리) · bag(가방) · none */
  prop: { type: String, default: 'sprout' },
  still: { type: Boolean, default: false },
})
const g = ref(null)
const reduced = useReducedMotion()
let rig = null

function build() {
  rig?.destroy()
  if (!g.value) return
  rig = new Rig(g.value, { prop: props.prop, still: props.still, reduce: reduced.value })
  apply()
}
function apply() {
  if (!rig) return
  const p = POSES[props.pose]
  rig.s.pose = { p: [...p.p], f: [...p.f], c: [...p.c] }
  rig.home = props.pose
  rig.base = props.mood
  rig.setMood(props.mood)
}
onMounted(build)
onBeforeUnmount(() => rig?.destroy())
watch([reduced, () => props.still, () => props.prop], build, { flush: 'post' })
watch([() => props.pose, () => props.mood], apply)

defineExpose({
  /** 맞음: 두 번 뛴다 */
  right: () => rig?.right(),
  /** 틀림: 놀랐다가 고개를 숙이고 다시 일어선다 */
  wrong: () => rig?.wrong(),
  /** 다 이해함: 느낌표로 펴진다. { stay: true }면 펴진 채로 남는다 */
  done: (options) => rig?.done(options),
  look: () => rig?.look(),
  /** 걷기를 그만두고 그 자리에 선다 */
  halt: () => rig?.halt(),
  /** move(0~1)로 실제 자리를 옮기며 걷는다. distance는 캐릭터 키 270을 기준으로 한 거리 */
  walk: (move, ms, distance) => (rig ? rig.walk(move, ms, distance) : Promise.resolve(move?.(1))),
})
</script>

<template>
  <svg
    class="block shrink-0 overflow-visible"
    :width="Math.round((size * 180) / 270)"
    :height="size"
    viewBox="14 -34 180 270"
    aria-hidden="true"
    data-way="buddy"
    :data-pose="pose"
  >
    <g ref="g" />
  </svg>
</template>
