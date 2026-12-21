<script setup>
// 안내 글 줄이기 (UX-8 AC45): 한 줄 요약 + 핵심 최대 3개 + "더 보기" 접기.
// 접기는 브라우저 기본 <details>라 펼침 상태를 화면 낭독기가 알리고, 접힌 글도 DOM에 남아 펼쳐 읽을 수 있다.
// 4번째 이후 점과 기본 슬롯(자세한 설명)이 접힌 쪽에 들어간다. 접을 것이 없으면 더 보기를 그리지 않는다.
import { computed, useSlots } from 'vue'

const MAX_POINTS = 3

const props = defineProps({
  /** 한 줄 요약 */
  lead: { type: String, required: true },
  /** 핵심 점 (앞 3개만 처음부터 보인다) */
  points: { type: Array, default: () => [] },
  moreLabel: { type: String, default: '더 보기' },
})

const slots = useSlots()
const shown = computed(() => props.points.slice(0, MAX_POINTS))
const rest = computed(() => props.points.slice(MAX_POINTS))
const hasMore = computed(() => rest.value.length > 0 || Boolean(slots.default))
</script>

<template>
  <div class="flex max-w-[70ch] flex-col gap-1.5 text-text-muted">
    <p data-lead class="m-0">{{ lead }}</p>
    <ul v-if="shown.length" data-points class="m-0 flex list-disc flex-col gap-0.5 ps-5 text-sm">
      <li v-for="point in shown" :key="point">{{ point }}</li>
    </ul>
    <details v-if="hasMore" class="text-sm">
      <summary
        class="inline-flex min-h-11 cursor-pointer items-center rounded-sm font-semibold text-text hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary sm:min-h-0"
      >
        {{ moreLabel }}
      </summary>
      <div class="flex flex-col gap-1.5 pt-1.5">
        <ul v-if="rest.length" class="m-0 flex list-disc flex-col gap-0.5 ps-5">
          <li v-for="point in rest" :key="point">{{ point }}</li>
        </ul>
        <slot />
      </div>
    </details>
  </div>
</template>
