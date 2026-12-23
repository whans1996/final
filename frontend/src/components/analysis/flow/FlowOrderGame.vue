<script setup>
// UX-18 AC15 순서 맞추기 (시안 order): 요청이 지나가는 차례대로 파일을 누르면 길 칸이 하나씩 채워진다. 채운 칸을 누르면 빠진다.
// 맞고 틀림은 화면에서만 가리고 서버에 남기지 않는다 (퀴즈 기록·복습 계획과 상관없다).
import { computed, ref, useTemplateRef, nextTick } from 'vue'
import { ArrowRight, RotateCcw } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import { identityOrder, reshuffle } from '@/utils/quizShuffle'
import FlowBar from './FlowBar.vue'

const props = defineProps({
  /** 맞는 차례대로의 파일 이름 */
  labels: { type: Array, required: true },
  title: { type: String, default: '' },
})
const emit = defineEmits(['next'])

/** 보기의 차례 (맞는 차례와 다르게 섞는다) */
const cards = ref(reshuffle(identityOrder(props.labels.length)))
/** 칸마다 놓은 단계 (labels의 자리) */
const picked = ref([])
const checked = ref(false)
const full = computed(() => picked.value.length === props.labels.length)
const wrongCount = computed(() => picked.value.filter((step, i) => step !== i).length)
const buddy = useTemplateRef('buddy')

function pick(step) {
  if (checked.value || picked.value.includes(step)) return
  picked.value = [...picked.value, step]
}
function drop(i) {
  if (!checked.value) picked.value = picked.value.filter((_, at) => at !== i)
}
async function check() {
  checked.value = true
  await nextTick()
  buddy.value?.[wrongCount.value === 0 ? 'right' : 'wrong']()
}
function reset() {
  picked.value = []
  checked.value = false
}
function retry() {
  cards.value = reshuffle(cards.value)
  reset()
}
</script>

<template>
  <div class="flex min-w-0 flex-1 flex-col" data-section="flow-order">
    <div class="mx-auto flex w-full max-w-[45rem] min-w-0 flex-col gap-6 pb-8">
      <div class="flex flex-col gap-1">
        <h3 class="m-0 text-xl font-black break-keep">요청이 지나가는 순서로 눌러 보세요</h3>
        <p v-if="title" class="m-0 text-sm wrap-anywhere text-text-muted">{{ title }}</p>
      </div>
      <ol
        class="relative m-0 flex list-none flex-col gap-2.5 p-0 before:absolute before:inset-y-6 before:left-[18px] before:w-1 before:bg-[repeating-linear-gradient(180deg,var(--vn-way)_0_10px,transparent_10px_18px)]"
        aria-label="내가 이은 길"
        data-role="order-slots"
      >
        <li v-for="(name, i) in labels" :key="i" class="relative flex min-w-0 items-center gap-3">
          <span
            class="grid size-10 shrink-0 place-items-center rounded-full border-2 bg-bg font-num text-sm font-bold"
            :class="picked[i] != null ? 'border-way' : 'border-border-input text-text-muted'"
            aria-hidden="true"
            >{{ i + 1 }}</span
          >
          <button
            v-if="picked[i] != null"
            type="button"
            class="way-pop flex min-h-13 min-w-0 flex-1 cursor-pointer flex-wrap items-center justify-between gap-x-3 rounded-sm border-2 border-way bg-way-soft px-4 py-2 text-left text-sm font-bold focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:cursor-default data-[mark=bad]:border-danger data-[mark=bad]:bg-danger-soft data-[mark=good]:border-success data-[mark=good]:bg-success-soft"
            :disabled="checked"
            :data-slot="i + 1"
            :data-mark="checked ? (picked[i] === i ? 'good' : 'bad') : undefined"
            @click="drop(i)"
          >
            <span class="min-w-0 font-mono wrap-anywhere"
              ><span class="sr-only">{{ i + 1 }}번째 </span>{{ labels[picked[i]] }}</span
            >
            <span v-if="checked && picked[i] !== i" class="shrink-0 text-xs text-danger">{{
              `여기는 ${name}`
            }}</span>
            <span v-else-if="!checked" class="sr-only">빼기</span>
          </button>
          <span
            v-else
            class="min-h-13 flex-1 rounded-sm border-2 border-dashed border-border-input"
            :data-slot="i + 1"
            ><span class="sr-only">{{ i + 1 }}번째 빈칸</span></span
          >
        </li>
      </ol>
      <ul
        v-if="!checked"
        class="m-0 flex list-none flex-wrap gap-3 p-0"
        aria-label="파일"
        data-role="order-cards"
      >
        <li v-for="step in cards" :key="step">
          <button
            type="button"
            class="press min-h-12 cursor-pointer rounded-sm bg-surface px-4 font-mono text-sm font-semibold wrap-anywhere [--line:var(--vn-edge)] hover:bg-field focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:cursor-default disabled:opacity-35"
            :disabled="picked.includes(step)"
            data-order-card
            @click="pick(step)"
          >
            {{ labels[step] }}
          </button>
        </li>
      </ul>
    </div>

    <section
      v-if="checked"
      class="way-up sticky bottom-[var(--bar-bottom,calc(4rem+env(safe-area-inset-bottom)))] z-20 mt-auto before:absolute before:inset-y-0 before:left-1/2 before:-z-1 before:w-screen before:-translate-x-1/2 sm:bottom-0"
      :class="wrongCount === 0 ? 'before:bg-success-soft' : 'before:bg-danger-soft'"
      aria-label="순서 맞추기 결과"
      data-section="order-result"
    >
      <div
        class="mx-auto flex w-full max-w-[45rem] items-center gap-x-6 gap-y-3 py-4 max-sm:flex-wrap sm:py-5"
      >
        <WayBuddy ref="buddy" :size="116" class="max-sm:hidden" />
        <div class="flex min-w-0 flex-1 flex-col gap-1 max-sm:basis-full" role="status">
          <p
            class="m-0 text-lg font-black"
            :class="wrongCount === 0 ? 'text-success' : 'text-danger'"
          >
            {{ wrongCount === 0 ? '길이 이어졌어요!' : `${wrongCount}칸이 바뀌었어요` }}
          </p>
          <p class="m-0 text-sm">
            {{
              wrongCount === 0
                ? '요청이 지나가는 순서를 그대로 이었어요.'
                : '빨간 칸에 원래 올 파일을 적어 두었어요.'
            }}
          </p>
        </div>
        <div class="flex flex-wrap items-center gap-3 max-sm:w-full">
          <BaseButton v-if="wrongCount > 0" data-action="order-retry" @click="retry">
            다시 해 보기
          </BaseButton>
          <BaseButton
            :variant="wrongCount === 0 ? 'primary' : 'secondary'"
            data-action="check-next"
            @click="emit('next')"
          >
            내 말로 설명하기 <ArrowRight class="size-5" aria-hidden="true" />
          </BaseButton>
        </div>
      </div>
    </section>
    <FlowBar v-else>
      <template #back>
        <slot name="back" />
        <button
          v-if="picked.length"
          type="button"
          class="inline-flex min-h-11 cursor-pointer items-center gap-1.5 rounded-sm px-2 text-xs font-bold text-text-muted hover:bg-field focus-visible:outline-2 focus-visible:outline-primary"
          data-action="order-reset"
          @click="reset"
        >
          <RotateCcw class="size-4" aria-hidden="true" /> 처음부터
        </button>
      </template>
      <BaseButton :disabled="!full" data-action="order-check" @click="check">확인하기</BaseButton>
    </FlowBar>
  </div>
</template>
