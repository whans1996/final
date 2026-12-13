<script setup>
// SC-09 개념 카드 검색·필터 바 (F-09 AC9·AC10). 조건의 정본은 라우트 쿼리라 화면이 filters로 내려 주고,
// 사용자가 검색(Enter·버튼)하거나 선택을 바꾸면 입력란 전체 값을 change로 올린다. 로그인하면 정렬에 "내 수준 먼저"가 생긴다 (K-2a AC14).
import { useDebouncedSearch } from '@/composables/useDebouncedSearch'
import { computed, reactive, watch } from 'vue'
import { LEVELS } from '@/utils/authValidation'
import { CONCEPT_CATEGORIES } from '@/utils/conceptCategories'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  /** { keyword, category, difficulty, sort } */
  filters: { type: Object, required: true },
  /** 로그인해 "내 수준 먼저"(LEVEL_FIRST) 정렬을 쓸 수 있는가 (K-2a AC14) */
  levelFirst: { type: Boolean, default: false },
})

const emit = defineEmits(['change'])

// 입력란·선택 상자 공통 모양 (토큰 색이라 다크에서도 바뀐다)
const FIELD = 'h-10 min-w-0 rounded-sm border border-border bg-surface px-3 text-text'

const BASE_SORTS = [
  { value: 'POPULAR', label: '인기순' },
  { value: 'LATEST', label: '최신순' },
]

const SORTS = computed(() =>
  props.levelFirst ? [{ value: 'LEVEL_FIRST', label: '내 수준 먼저' }, ...BASE_SORTS] : BASE_SORTS,
)

const form = reactive({ ...props.filters })

// 뒤로 가기·필터 초기화로 쿼리가 바뀌면 입력란도 따라간다
watch(
  () => props.filters,
  (filters) => Object.assign(form, filters),
)

function apply() {
  emit('change', { ...form, keyword: form.keyword.trim() })
}
// UC-9 U10: 검색어는 입력을 멈추면 0.3초 뒤 (주소에서 다시 채운 값은 검색하지 않는다)
const { searchNow } = useDebouncedSearch(() => form.keyword, apply, {
  current: () => props.filters.keyword ?? '',
})
</script>

<template>
  <form class="mt-4 flex flex-wrap gap-2" role="search" @submit.prevent="searchNow">
    <div class="flex min-w-0 flex-[1_1_260px] gap-2">
      <input
        v-model="form.keyword"
        name="keyword"
        type="search"
        maxlength="50"
        placeholder="개념 이름이나 요약으로 검색"
        aria-label="검색어"
        class="flex-1"
        :class="FIELD"
      />
      <BaseButton type="submit" class="whitespace-nowrap">검색</BaseButton>
    </div>
    <select
      v-model="form.category"
      name="category"
      aria-label="카테고리"
      :class="FIELD"
      @change="apply"
    >
      <option value="">전체</option>
      <option v-for="c in CONCEPT_CATEGORIES" :key="c.value" :value="c.value">
        {{ c.label }}
      </option>
    </select>
    <select
      v-model="form.difficulty"
      name="difficulty"
      aria-label="난이도"
      :class="FIELD"
      @change="apply"
    >
      <option value="">전체</option>
      <option v-for="l in LEVELS" :key="l.value" :value="l.value">{{ l.label }}</option>
    </select>
    <select v-model="form.sort" name="sort" aria-label="정렬" :class="FIELD" @change="apply">
      <option v-for="s in SORTS" :key="s.value" :value="s.value">{{ s.label }}</option>
    </select>
  </form>
</template>
