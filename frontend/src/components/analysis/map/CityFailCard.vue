<script setup>
// 동네 지도의 실패하는 길 (UX-18 AC22): 멈춘 건물과, 화면으로 돌아온 뒤 무엇이 보이는지 알려 주는 아래 칸.
import { computed } from 'vue'
import { ChevronLeft, RotateCcw } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import InlineCode from '@/components/common/InlineCode.vue'

const props = defineProps({
  /** 멈춘 건물의 단계 (path·sentence) */
  step: { type: Object, required: true },
  /** 멈춘 건물의 구역 이름 */
  zone: { type: String, default: '' },
  /** 길의 첫 건물에서 처음 만나는 단계 */
  first: { type: Object, required: true },
  firstZone: { type: String, default: '' },
  /** 돌아온 뒤 할 말 (실패 흐름 요약) */
  summary: { type: String, default: '' },
  /** 화면까지 돌아왔나 */
  back: { type: Boolean, default: false },
  /** 돌아올 길이 있나 (첫 건물에서 멈췄으면 없다) */
  canReturn: { type: Boolean, default: true },
})
defineEmits(['walk', 'read', 'close'])
const shown = computed(() => (props.back ? props.first : props.step))
const name = computed(() =>
  String(shown.value.path ?? '')
    .split('/')
    .pop(),
)
</script>

<template>
  <div
    class="flex min-w-0 flex-col gap-3 rounded-md border-2 border-b-[5px] border-danger bg-danger-soft px-5 py-3 max-lg:sticky max-lg:bottom-3 max-lg:z-10 max-sm:bottom-[calc(76px+env(safe-area-inset-bottom))] lg:flex-row lg:items-center lg:justify-between lg:gap-6"
    data-section="city-fail"
    :data-back="back ? 'true' : 'false'"
  >
    <div class="min-w-0 flex-1" aria-live="polite">
      <p class="m-0 flex flex-wrap items-center gap-x-2.5 gap-y-1">
        <strong class="text-lg wrap-anywhere" data-field="fail-file">{{ name }}</strong>
        <span class="rounded-[8px] bg-bg px-2.5 py-0.5 text-sm font-bold">{{
          back ? firstZone : zone
        }}</span>
        <span
          class="rounded-[8px] bg-danger px-2.5 py-0.5 text-sm font-bold text-on-solid"
          data-field="fail-state"
          >{{ back ? '돌아온 곳' : '멈춘 곳' }}</span
        >
      </p>
      <p class="m-0 mt-1" data-field="fail-sentence">
        <InlineCode :text="(back ? summary : step.sentence) || step.sentence || summary" />
      </p>
    </div>
    <div class="flex shrink-0 flex-wrap items-center gap-2 sm:gap-2.5">
      <BaseButton
        variant="secondary"
        size="sm"
        class="max-sm:px-3"
        data-action="fail-read"
        @click="$emit('read', shown)"
        >이 파일 읽기</BaseButton
      >
      <BaseButton
        variant="secondary"
        size="sm"
        class="max-sm:px-3"
        data-action="fail-close"
        @click="$emit('close')"
        >성공하는 길 보기</BaseButton
      >
      <BaseButton
        v-if="canReturn"
        size="sm"
        class="max-sm:flex-1"
        data-action="fail-walk"
        @click="$emit('walk')"
      >
        <component :is="back ? RotateCcw : ChevronLeft" class="size-4" aria-hidden="true" />
        {{ back ? '다시 걸어 보기' : '화면까지 돌아가기' }}
      </BaseButton>
    </div>
  </div>
</template>
