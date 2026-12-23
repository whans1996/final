<script setup>
// 공개 분석 행 하나 (WP-13a AC18·AC19). 프로필 "공개 분석" 절과 쇼케이스가 같이 쓴다. RowList 안의 <li>다.
// 제목이 분석 상세 링크이고, 행 안에 다른 링크(닉네임)·버튼(링크 복사)이 있어 행 전체를 링크로 만들지 않는다.
// copyable이면 "링크 복사"가 분석 상세 절대 주소를 클립보드에 넣고, 막히면 주소를 고를 수 있는 글로 보인다.
import { formatDate } from '@/utils/dateFormat'
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowRight } from 'lucide-vue-next'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { LEVELS } from '@/utils/authValidation'

const props = defineProps({
  /** PublicAnalysisItemResponse */
  item: { type: Object, required: true },
  showOwner: { type: Boolean, default: true },
  copyable: { type: Boolean, default: false },
  /** 흰 카드로 그린다 (UX-17 시안 Public, 공개 분석 화면). 아니면 줄로 나눈 행 */
  card: { type: Boolean, default: false },
})

const initial = computed(() => ([...(props.item.owner?.nickname ?? '')][0] ?? '?').toUpperCase())

const copyState = ref('') // '' | 'copied' | 'failed'
const url = computed(() => `${window.location.origin}/analyses/${props.item.id}`)
const levelLabel = computed(
  () => LEVELS.find((l) => l.value === props.item.level)?.label ?? props.item.level,
)
const date = computed(() => formatDate(props.item.createdAt))

async function copy() {
  try {
    if (!navigator.clipboard?.writeText) throw new Error('clipboard unavailable')
    await navigator.clipboard.writeText(url.value)
    copyState.value = 'copied'
  } catch {
    copyState.value = 'failed'
  }
}
</script>

<template>
  <li
    :class="
      card
        ? 'flex min-w-0 flex-col gap-3 rounded-md bg-surface p-5 sm:p-7'
        : 'border-b-2 border-border py-3 last:border-b-0'
    "
    :data-analysis-id="item.id"
  >
    <div v-if="card && showOwner" class="flex items-center gap-3">
      <span
        class="grid size-11 shrink-0 place-items-center rounded-full bg-primary-soft font-bold text-primary"
        aria-hidden="true"
        >{{ initial }}</span
      >
      <span class="min-w-0 flex-1">
        <RouterLink
          :to="`/users/${item.owner.id}`"
          class="font-bold text-text no-underline wrap-anywhere hover:underline"
          data-field="owner"
          >{{ item.owner.nickname }}</RouterLink
        >
      </span>
      <BaseButton variant="secondary" :to="`/analyses/${item.id}`" data-action="open-analysis"
        >보기<ArrowRight class="size-5" stroke-width="3" aria-hidden="true"
      /></BaseButton>
    </div>
    <div class="flex flex-wrap items-start justify-between gap-x-4 gap-y-2">
      <div class="grid min-w-0 flex-1 gap-1">
        <RouterLink
          :to="`/analyses/${item.id}`"
          class="font-bold text-text no-underline [overflow-wrap:anywhere] hover:underline"
          :class="card ? 'text-xl font-black' : 'text-lg'"
          data-field="title"
        >
          {{ item.title }}
        </RouterLink>
        <p
          v-if="item.summary"
          class="m-0 line-clamp-2 [overflow-wrap:anywhere]"
          data-field="summary"
        >
          {{ item.summary }}
        </p>
        <span v-if="item.techStack?.length" class="flex flex-wrap gap-1" data-field="stack">
          <BaseBadge v-for="tech in item.techStack.slice(0, 3)" :key="tech">{{ tech }}</BaseBadge>
        </span>
        <p class="m-0 flex flex-wrap gap-x-2 text-sm text-text-muted" data-field="facts">
          <RouterLink v-if="showOwner && !card" :to="`/users/${item.owner.id}`" data-field="owner">
            {{ item.owner.nickname }}
          </RouterLink>
          <span>{{ levelLabel }}</span>
          <span>개념 {{ item.conceptCount }}개</span>
          <span>{{ date }}</span>
        </p>
      </div>
      <BaseButton v-if="copyable" variant="ghost" size="sm" data-action="copy-link" @click="copy">
        링크 복사
      </BaseButton>
    </div>
    <p aria-live="polite" class="m-0 text-sm">
      <span v-if="copyState === 'copied'" data-message="copied">링크를 복사했어요</span>
    </p>
    <label v-if="copyState === 'failed'" class="mt-1 grid gap-1 text-sm" data-message="copy-failed">
      <span class="text-text-muted">복사하지 못했어요. 주소를 골라 복사하세요</span>
      <input
        :value="url"
        readonly
        class="rounded-[26px] border-0 bg-field px-5 py-2 min-h-13 w-full text-text"
        @focus="$event.target.select()"
      />
    </label>
  </li>
</template>
