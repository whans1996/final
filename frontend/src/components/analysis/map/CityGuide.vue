<script setup>
// 지도 방 "보는 법" (UX-18 AC12): 번호를 붙인 작은 지도와 표시 일곱 가지. 번호나 글을 누르면 그 자리를 크게 짚는다.
// 그림은 보기용으로 정해 둔 배치다 (내 코드가 아니다). "캐릭터 안내 보기"는 실제 지도에서 차례로 짚어 준다.
import { computed, ref, useTemplateRef } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import CityFlag from '@/components/analysis/map/CityFlag.vue'
import CityGround from '@/components/analysis/map/CityGround.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import { cityLayout, cityOf, stopsOf } from '@/components/way/cityLayout'
import { useElementWidth } from '@/composables/useElementWidth'

defineProps({
  /** 지도가 있는 분석이면 캐릭터 안내 단추를 보인다 */
  canTour: { type: Boolean, default: true },
})
const emit = defineEmits(['tour'])

const COUNTS = { SCREEN: 4, API: 1, SERVICE: 2, DATA: 3, CONFIG: 3 }
let id = 0
const SAMPLE = {
  layers: Object.entries(COUNTS).map(([group, n]) => ({
    group,
    modules: Array.from({ length: n }, (_, i) => ({
      key: `${group}${i}`,
      name: group,
      files: [{ fileId: ++id }],
    })),
  })),
}
const steps = ['SCREEN', 'API', 'SERVICE', 'DATA'].map((g) => ({
  fileId: SAMPLE.layers.find((l) => l.group === g).modules[0].files[0].fileId,
}))
const city = cityOf(SAMPLE, [{ steps }])
const { stops } = stopsOf(steps, city.byFile)
const lit = new Set(stops.map((s) => s.building.key))
const FLAG = 'SCREEN1'

const box = useTemplateRef('box')
const width = useElementWidth(box, 600)
const root = computed(
  () => (width.value, (parseFloat(getComputedStyle(document.documentElement).fontSize) || 16) / 16),
)
const small = computed(() => width.value / root.value < 480)
const layout = computed(() => cityLayout(city, { width: small.value ? 354 : 1000, stops }))
const zoom = computed(() =>
  Math.min(small.value ? 0.72 : 1, width.value / root.value / layout.value.width),
)
const rem = (v) => `${(v * zoom.value) / 16}rem`

const picked = ref(2)
const ITEMS = computed(() => {
  const l = layout.value
  const b = (key) => l.buildings.find((x) => x.key === key)
  const mid = (x) => [x.x + x.w / 2, x.y + x.h / 2]
  const stand = l.point(l.stopAt[1])
  const road = l.point((l.stopAt[2] + l.stopAt[3]) / 2)
  const flag = b(FLAG)
  return [
    [
      '구역',
      '파일이 하는 일로 나눴어요. 요청은 화면에서 저장 쪽으로 가요.',
      [l.zones[0].labelX + 14, 28],
    ],
    ['건물', '파일 묶음이에요. 누르면 파일이 하나씩 보여요.', mid(b('SCREEN2'))],
    ['주황색 건물', '고른 흐름이 지나는 곳이에요.', mid(b('SERVICE0'))],
    ['주황색 길', '요청이 가는 차례예요.', road],
    ['캐릭터', '지금 읽을 차례인 곳에 서 있어요.', [stand[0] + 46, stand[1] - 44]],
    ['길 밖의 건물', '설정처럼 요청이 직접 지나지 않는 파일이에요.', mid(b('CONFIG0'))],
    ['깃발', '파일을 다 읽은 건물이에요.', [flag.x + flag.w - 62, flag.y - 18]],
  ].map(([title, text, at]) => ({ title, text, at }))
})
const manAt = computed(() => layout.value.point(layout.value.stopAt[1]))
</script>

<template>
  <section
    class="grid min-w-0 items-start gap-6 lg:grid-cols-[minmax(0,1.35fr)_minmax(0,1fr)] lg:gap-8"
    aria-label="지도 보는 법"
    data-section="city-guide"
  >
    <div ref="box" class="flex min-w-0 flex-col items-center gap-5">
      <div
        class="relative overflow-hidden rounded-md bg-(--city-ground)"
        :style="{ width: rem(layout.width), height: rem(layout.height) }"
        aria-hidden="true"
      >
        <CityGround class="absolute top-0 left-0" :layout="layout" :zoom="zoom" />
        <span
          v-for="b in layout.buildings"
          :key="b.key"
          class="absolute rounded-[8px] shadow-[0_4px_0_var(--edge)]"
          :class="
            lit.has(b.key)
              ? 'bg-(--bldg-on) [--edge:var(--bldg-on-edge)]'
              : 'bg-(--bldg) [--edge:var(--bldg-edge)]'
          "
          :style="{ left: rem(b.x), top: rem(b.y), width: rem(b.w), height: rem(b.h) }"
        >
          <CityFlag
            v-if="b.key === FLAG"
            class="absolute right-1 bottom-[calc(100%-3px)]"
            :height="rem(42)"
          />
        </span>
        <span
          class="absolute"
          :style="{
            left: rem(manAt[0]),
            top: rem(manAt[1]),
            transform: 'translate(-50%, calc(-96.3% + 3px))',
          }"
        >
          <WayBuddy :size="Math.round(82 * zoom * root)" />
        </span>
        <span
          v-for="(item, i) in ITEMS"
          :key="item.title"
          class="absolute grid -translate-x-1/2 -translate-y-1/2 place-items-center rounded-full border-[3px] font-num font-bold"
          :class="
            picked === i
              ? 'z-2 size-11 border-(--buddy-white) bg-(--bldg-on-edge) text-lg text-(--buddy-white)'
              : 'z-1 size-8 border-(--buddy-white) bg-(--sign-why) text-sm text-(--buddy-white)'
          "
          :style="{ left: rem(item.at[0]), top: rem(item.at[1]) }"
          :data-mark="i + 1"
          :data-on="picked === i ? 'true' : 'false'"
          >{{ i + 1 }}</span
        >
      </div>
      <div
        v-if="canTour"
        class="flex w-full items-center gap-4 rounded-md bg-surface-2 px-6 py-4"
        data-section="city-guide-tour"
      >
        <WayBuddy :size="88" pose="tilt" />
        <div class="flex min-w-0 flex-col items-start gap-2">
          <strong>제가 직접 짚어 드릴까요?</strong>
          <BaseButton variant="secondary" size="sm" data-action="city-tour" @click="emit('tour')">
            캐릭터 안내 보기
          </BaseButton>
        </div>
      </div>
    </div>
    <ol class="m-0 flex list-none flex-col gap-1.5 p-0">
      <li v-for="(item, i) in ITEMS" :key="item.title">
        <button
          type="button"
          class="flex min-h-14 w-full cursor-pointer items-center gap-3.5 rounded-sm border-2 border-transparent bg-transparent px-3 py-2 text-left text-text hover:bg-code-bg focus-visible:outline-2 focus-visible:outline-primary aria-pressed:border-primary aria-pressed:bg-primary-soft"
          :aria-pressed="picked === i"
          :data-guide-item="i + 1"
          @click="picked = i"
        >
          <span
            class="grid size-8 shrink-0 place-items-center rounded-full bg-(--sign-why) font-num font-bold text-(--buddy-white)"
            aria-hidden="true"
            >{{ i + 1 }}</span
          >
          <span class="flex flex-col leading-normal"
            ><strong>{{ item.title }}</strong
            ><span>{{ item.text }}</span></span
          >
        </button>
      </li>
    </ol>
  </section>
</template>
