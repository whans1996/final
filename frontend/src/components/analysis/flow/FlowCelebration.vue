<script setup>
// FR-1d AC51 흐름 완료 축하 (결정 21: 축하는 설명이 통과한 그때만). UX-18 시안 done: 이어진 길 위에서 캐릭터가 느낌표로 펴진다. 반복 없음.
// complete(UX-18 AC14): 면접 답까지 네 단계를 다 끝냈을 때 같은 길을 끝까지 이어진 모습으로 보인다. 화면 아래쪽에 나타나므로 보일 때 편다.
// 글은 role=status라 화면 읽기도 한 번 알린다. 그림은 장식이고, 동작 줄이기면 캐릭터가 처음부터 느낌표로 서 있다.
import { computed, onBeforeUnmount, onMounted, useTemplateRef } from 'vue'
import { useRoomFlowUnits } from '@/composables/useAnalysisRoom'
import { useReducedMotion } from '@/composables/useReducedMotion'
import WayBuddy from '@/components/way/WayBuddy.vue'
import WaySign from '@/components/way/WaySign.vue'
import { FLOW_STAGES } from './flowStages'

const props = defineProps({
  /** 흐름 이름 */
  title: { type: String, default: '' },
  /** 지금 끝낸 흐름. 목록이 아직 새로 고쳐지지 않았어도 아는 것으로 센다 */
  unitId: { type: Number, default: null },
  /** 네 단계를 모두 끝냈다 (면접까지) */
  complete: { type: Boolean, default: false },
})
const reduced = useReducedMotion()
/** 이 프로젝트의 흐름마다 표지판 하나: 내 말로 설명한 흐름은 !, 남은 흐름은 ? (많으면 글만) */
const units = useRoomFlowUnits()
const signs = computed(() =>
  units.value.map((u) => ({
    id: u.id,
    known: u.id === props.unitId || Boolean(u.progress?.explained),
  })),
)
const known = computed(() => signs.value.filter((s) => s.known).length)
const buddy = useTemplateRef('buddy')
const road = useTemplateRef('road')
let timer = 0
let watcher = null
// 물음표로 한 번 서 있다가 편다
function open() {
  watcher?.disconnect()
  timer = setTimeout(() => buddy.value?.done({ stay: true }), reduced.value ? 0 : 350)
}
onMounted(() => {
  if (typeof IntersectionObserver === 'undefined') return open()
  watcher = new IntersectionObserver((entries) => entries.some((e) => e.isIntersecting) && open(), {
    threshold: 0.6,
  })
  watcher.observe(road.value)
})
onBeforeUnmount(() => {
  watcher?.disconnect()
  clearTimeout(timer)
})
/** 내 말로까지 왔으면 면접은 다음 길이다 */
const done = (key) => props.complete || key !== 'interview'
</script>

<template>
  <div
    class="flex flex-col items-center gap-5 pb-4 text-center"
    :data-role="complete ? 'flow-complete' : 'flow-celebration'"
    role="status"
    :data-motion="reduced ? 'off' : 'on'"
  >
    <div ref="road" class="relative w-full pt-14" aria-hidden="true">
      <WayBuddy ref="buddy" :size="210" class="relative z-1 mx-auto -mb-5 max-sm:hidden" />
      <WayBuddy
        :size="150"
        pose="ex"
        mood="star"
        still
        class="relative z-1 mx-auto -mb-4 sm:hidden"
      />
      <div
        class="relative left-1/2 grid h-14 w-screen -translate-x-1/2 items-center bg-(--road) shadow-[inset_0_4px_0_var(--road-edge),inset_0_-4px_0_var(--road-edge)]"
      >
        <span
          class="h-1.5 bg-[linear-gradient(90deg,var(--road-line)_55%,transparent_0)] bg-size-[44px_6px]"
        />
      </div>
      <ol class="m-0 grid list-none grid-cols-4 p-0 pt-2 text-xs font-bold">
        <li
          v-for="s in FLOW_STAGES"
          :key="s.key"
          :data-done="done(s.key)"
          :class="done(s.key) ? 'text-text' : 'text-text-muted'"
        >
          {{ s.label }}
        </li>
      </ol>
    </div>
    <div class="flex flex-col gap-1.5">
      <p class="m-0 text-xl leading-snug font-black tracking-tight break-keep sm:text-2xl">
        {{ complete ? '이 흐름의 길을 끝까지 걸었어요!' : '이 흐름을 내 말로 설명할 수 있어요!' }}
      </p>
      <p v-if="title" class="m-0 text-base wrap-anywhere text-text-muted">
        {{ title }} 길이 {{ complete ? '끝까지 ' : '' }}이어졌어요.
      </p>
    </div>
    <div v-if="signs.length > 1" class="flex flex-col items-center gap-2.5" data-role="flow-signs">
      <div
        v-if="signs.length <= 8"
        class="flex flex-wrap justify-center gap-2.5"
        aria-hidden="true"
      >
        <WaySign v-for="s in signs" :key="s.id" :known="s.known" :size="52" />
      </div>
      <p class="m-0 font-bold">설명할 수 있는 흐름 {{ known }} / {{ signs.length }}</p>
    </div>
  </div>
</template>
