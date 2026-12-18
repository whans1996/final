<script setup>
// 헤더 검색 (F-29b AC8·AC9). 검색 결과 화면은 따로 없고 기존 목록 화면으로 쿼리를 넘긴다.
// 대상 목록은 utils/searchTargets.js 한 곳에서 온다. 카테고리는 대상의 filters에 'category'가 있을 때만 보인다.
// stacked(🔍로 헤더 아래에 펼친 줄, WP-12b AC24 U20): 640 미만은 대상·카테고리 윗줄 + 검색어·버튼 아랫줄 전체 폭,
// 누르는 요소 44px. 640 이상은 한 줄 36px. stacked가 아니면(헤더 안) 지금처럼 한 줄이다
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search } from 'lucide-vue-next'
import { CONCEPT_CATEGORIES } from '@/utils/conceptCategories'
import { searchLocation, searchTargetsFor } from '@/utils/searchTargets'

const props = defineProps({
  stacked: { type: Boolean, default: false },
  /** 회원 셸이면 true. 비회원에게는 "내 분석" 대상을 숨긴다 (WP-11 U6 AC5) */
  member: { type: Boolean, default: false },
})

const emit = defineEmits(['searched'])
const router = useRouter()

const targets = computed(() => searchTargetsFor(props.member))
const targetKey = ref(targets.value[0].key)
const category = ref('')
const keyword = ref('')

const placeholder = computed(
  () => `${targets.value.find((t) => t.key === targetKey.value)?.label ?? ''} 검색`,
)

// UX-1: 헤더 안 한 줄 검색은 카테고리 선택을 두지 않는다 (개념 카드 목록에 카테고리 필터가 있다).
// 🔍로 펼친 줄(stacked)은 넓어서 그대로 둔다
const hasCategory = computed(
  () =>
    props.stacked &&
    (targets.value.find((t) => t.key === targetKey.value)?.filters ?? []).includes('category'),
)

async function onSubmit() {
  const filters = hasCategory.value ? { category: category.value } : {}
  const location = searchLocation(targetKey.value, keyword.value, filters)
  if (!location) return
  await router.push(location)
  emit('searched')
}

const field =
  'rounded-sm border border-border bg-surface px-2 text-sm text-text focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary'
// 칸 안의 선택·입력은 각자 테두리·초점선을 그리지 않는다 (바깥 칸이 focus-within으로 그린다)
const inlinePick = 'border-0 outline-none'
const submitButton =
  'flex shrink-0 items-center justify-center rounded-sm text-text-muted hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary'

// Tailwind가 찾을 수 있게 클래스는 통째로 적는다
const ui = computed(() =>
  props.stacked
    ? {
        form: 'flex w-full min-w-0 flex-col gap-2 sm:flex-row sm:items-center sm:gap-1',
        pickRow: 'flex min-w-0 gap-2 sm:shrink-0 sm:gap-1',
        queryRow: 'flex w-full min-w-0 gap-2 sm:flex-1 sm:gap-1',
        select: [field, 'h-11 min-w-0 flex-1 sm:h-9 sm:flex-none'],
        input: [field, 'h-11 min-w-0 flex-1 sm:h-9'],
        button: [submitButton, 'size-11 sm:size-9'],
      }
    : {
        // UX-1: 헤더 안에서는 테두리 하나인 검색 칸 하나로 보인다 (대상·카테고리는 칸 안의 작은 선택, 버튼은 돋보기).
        // 예전에는 선택 2개·입력·버튼이 따로 떠 있어 헤더가 입력 양식처럼 무거웠다
        form: 'flex w-full min-w-0 items-center rounded-full border-[1.5px] border-border-input bg-surface pl-1.5 pr-0.5 focus-within:outline-2 focus-within:outline-offset-1 focus-within:outline-primary',
        // 한 줄일 때 행 묶음은 상자를 만들지 않는다 (display: contents)
        pickRow: 'contents',
        queryRow: 'contents',
        select: [
          inlinePick,
          'h-9 max-w-28 shrink-0 cursor-pointer rounded-full bg-transparent pr-1 pl-2 text-sm font-semibold text-text-muted hover:text-text focus-visible:bg-primary-soft focus-visible:text-text',
        ],
        input: [
          inlinePick,
          'h-9 min-w-28 flex-1 border-l border-border bg-transparent px-3 text-sm text-text placeholder:text-text-muted',
        ],
        button: [submitButton, 'size-8 rounded-full'],
      },
)
</script>

<template>
  <form role="search" :class="ui.form" @submit.prevent="onSubmit">
    <div :data-row="stacked ? 'pick' : undefined" :class="ui.pickRow">
      <select v-model="targetKey" aria-label="검색 대상" :class="ui.select">
        <option v-for="target in targets" :key="target.key" :value="target.key">
          {{ target.label }}
        </option>
      </select>
      <select v-if="hasCategory" v-model="category" aria-label="카테고리" :class="ui.select">
        <option value="">전체</option>
        <option v-for="c in CONCEPT_CATEGORIES" :key="c.value" :value="c.value">
          {{ c.label }}
        </option>
      </select>
    </div>
    <div :data-row="stacked ? 'query' : undefined" :class="ui.queryRow">
      <input
        v-model="keyword"
        type="search"
        maxlength="50"
        aria-label="검색어"
        :placeholder="placeholder"
        :class="ui.input"
      />
      <button type="submit" aria-label="검색" :class="ui.button">
        <Search class="size-5" aria-hidden="true" />
      </button>
    </div>
  </form>
</template>
