<script setup>
// 코드 층 지도 (NU-1b AC-B6, 시안 Q-Rules 05 연출 1·4). 층(필터·설정 → 컨트롤러 → 서비스 → 저장소·DB)을 CSS 3D 판으로 쌓고,
// current 타일을 띄우고 요청 점을 그 층으로 0.5초에 옮긴다. 랜딩 히어로·실행 흐름 재생·면접 코드 층·팀 담당 지도가 쓴다.
// 판 전체는 aria-hidden이다: 읽기용 글(단계 목록·파일 이름)은 쓰는 쪽이 따로 둔다.
// 동작 줄이기면 점이 바로 그 층에 있고(전환 없음) 타일은 떠오르지 않고 색만 바뀐다.
// 첫 층이 맨 위다. current.layer는 층 이름이나 번호(0부터)다.
import { computed } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  // [{ name, files: [파일 이름] }]
  layers: { type: Array, required: true },
  // { layer: 이름 | 번호, file } 또는 null
  current: { type: Object, default: null },
  // 판 한 변(px)
  size: { type: Number, default: 200 },
  // 층 사이 높이(px)
  gap: { type: Number, default: 46 },
  // 판 하나에 보일 파일 수 (넘치면 자른다)
  maxFiles: { type: Number, default: 4 },
})

const reduced = useReducedMotion()
const TILE_LIFT = 18
const DOT_LIFT = 28

const currentIndex = computed(() => {
  const key = props.current?.layer
  if (key == null) return -1
  if (typeof key === 'number') return key >= 0 && key < props.layers.length ? key : -1
  return props.layers.findIndex((layer) => layer.name === key)
})

// 판마다 보일 파일. maxFiles로 자르되 current 파일은 늘 보이게 마지막 칸에 넣는다.
// 같은 이름 파일(index.js 등)이 있을 수 있어 칸 번호로 구분하고, current는 그 이름의 첫 칸 하나만 켠다 (NU-1b reviewer)
const planes = computed(() =>
  props.layers.map((layer, i) => {
    const all = layer.files ?? []
    const files = all.slice(0, props.maxFiles)
    const target = i === currentIndex.value ? props.current?.file : undefined
    if (target != null && all.includes(target) && !files.includes(target) && files.length) {
      files[files.length - 1] = target
    }
    return {
      name: layer.name,
      files,
      currentSlot: target == null ? -1 : files.indexOf(target),
      z: (props.layers.length - 1 - i) * props.gap,
    }
  }),
)
const currentPlane = computed(() => planes.value[currentIndex.value] ?? null)

function isCurrent(planeIndex, slot) {
  return planes.value[planeIndex]?.currentSlot === slot
}

function tileStyle(planeIndex, slot) {
  if (!isCurrent(planeIndex, slot) || reduced.value) return undefined
  return {
    transform: `translateZ(${TILE_LIFT}px)`,
    transition: 'transform var(--vn-dur-ui) var(--vn-ease)',
  }
}

const dotStyle = computed(() => {
  const plane = currentPlane.value
  if (!plane) return undefined
  return {
    transform: `translateZ(${plane.z}px) translate3d(0, 0, ${DOT_LIFT}px)`,
    ...(reduced.value ? {} : { transition: 'transform 0.5s var(--vn-ease)' }),
  }
})

// 기울인 판이 들어갈 만큼의 높이
const stageStyle = computed(() => ({
  perspective: '1500px',
  height: `${Math.round(props.size * 1.2 + (props.layers.length - 1) * props.gap * 0.9)}px`,
}))
const mapStyle = computed(() => ({
  width: `${props.size}px`,
  height: `${props.size}px`,
  marginLeft: `${-props.size / 2}px`,
  marginTop: `${-props.size / 2}px`,
  transform: 'rotateX(60deg) rotateZ(-38deg)',
  transformStyle: 'preserve-3d',
}))
</script>

<template>
  <div class="relative w-full select-none" aria-hidden="true" :style="stageStyle">
    <div data-role="map" class="absolute top-[62%] left-1/2" :style="mapStyle">
      <div
        v-for="(plane, i) in planes"
        :key="plane.name"
        :data-layer="plane.name"
        class="absolute inset-0 rounded-md border-2 border-border bg-surface"
        :class="i === currentIndex ? 'border-evidence' : ''"
        :style="{ transform: `translateZ(${plane.z}px)`, transformStyle: 'preserve-3d' }"
      >
        <span class="absolute bottom-2 left-3 text-xs font-bold whitespace-nowrap text-evidence">
          {{ plane.name }}
        </span>
        <ul
          class="m-0 flex list-none flex-col gap-1.5 p-3 ps-3"
          :style="{ transformStyle: 'preserve-3d' }"
        >
          <li
            v-for="(file, slot) in plane.files"
            :key="slot"
            :data-file="file"
            :data-current="isCurrent(i, slot) ? 'true' : undefined"
            class="max-w-full truncate rounded-sm border px-2 py-1 font-mono text-xs leading-none"
            :class="
              isCurrent(i, slot)
                ? 'border-evidence bg-evidence font-bold text-on-solid'
                : 'border-border bg-surface text-text'
            "
            :style="tileStyle(i, slot)"
          >
            {{ file }}
          </li>
        </ul>
      </div>
      <span
        v-if="currentPlane"
        data-role="request-dot"
        :data-layer-at="currentPlane.name"
        class="absolute top-1/2 left-1/2 -mt-2 -ml-2 size-4 rounded-full border-2 border-surface bg-evidence ring-4 ring-path-glow/40"
        :style="dotStyle"
      />
    </div>
  </div>
</template>
