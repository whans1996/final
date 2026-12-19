<script setup>
// SC-09 개념 카드 검색·필터 바 (F-09 AC9·AC10). 조건의 정본은 라우트 쿼리라 화면이 filters로 내려 주고,
// NU-1f AC-F1 (시안 Q-Learn .q-cbar): 1024 이상에서 검색어·카테고리·난이도·정렬·검색 버튼이 이름 붙은 한 줄 격자다.
// 사용자가 검색(Enter·버튼)하거나 선택을 바꾸면 입력란 전체 값을 change로 올린다. 로그인하면 정렬에 "내 수준 먼저"가 생긴다 (K-2a AC14).
// NU-3 AC24 (시안 Q-Learn): units(능력단위 목록)를 주면 검색어 다음에 "능력단위" 칸이 생겨 검색·능력단위·카테고리·정렬이 한 줄이다.
// 칸에는 카드가 있는 단위(와 고른 단위)만 세분류별로 묶어 보인다. 전체 칩 묶음은 화면이 접힌 NcsUnitPicker로 따로 둔다.
// UX-5: 640 미만에서는 검색어 칸만 두고 능력단위·카테고리·난이도·정렬은 "거르기·정렬" 버튼으로 펼친다
// (모두 펼쳐 두면 첫 화면을 거르기 칸이 다 차지해 카드가 한 장도 보이지 않았다). 640 이상은 늘 펼친 그대로다.
import { useDebouncedSearch } from '@/composables/useDebouncedSearch'
import { computed, reactive, ref, watch } from 'vue'
import { LEVELS } from '@/utils/authValidation'
import { ncsUnitName } from '@/utils/ncsUnitLabel'
import { CONCEPT_CATEGORIES } from '@/utils/conceptCategories'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  /** { keyword, category, difficulty, sort, ncsUnit? } */
  filters: { type: Object, required: true },
  /** 능력단위 목록 (fetchNcsUnits 응답). 비어 있으면 능력단위 칸이 없다 */
  units: { type: Array, default: () => [] },
  /** 로그인해 "내 수준 먼저"(LEVEL_FIRST) 정렬을 쓸 수 있는가 (K-2a AC14) */
  levelFirst: { type: Boolean, default: false },
})

const emit = defineEmits(['change'])

// 입력란·선택 상자 공통 모양 (토큰 색이라 다크에서도 바뀐다). NU-1f: 시안 .q-in 48px·1.5px 입력 선
const FIELD =
  'h-12 w-full min-w-0 rounded-sm border-[1.5px] border-border-input bg-surface px-3.5 text-base font-normal text-text'
// 칸 이름 (시안 .q-fl)
const LABEL = 'flex min-w-0 flex-col gap-1.5 text-sm font-bold'

const BASE_SORTS = [
  { value: 'POPULAR', label: '인기순' },
  { value: 'LATEST', label: '최신순' },
]

const SORTS = computed(() =>
  props.levelFirst ? [{ value: 'LEVEL_FIRST', label: '내 수준 먼저' }, ...BASE_SORTS] : BASE_SORTS,
)

// 능력단위 칸: 세분류 순서(응답 순서)대로 묶고 카드 0장 단위는 뺀다 (고른 단위는 남긴다)
const unitGroups = computed(() => {
  const groups = new Map()
  for (const unit of props.units) {
    if (!(unit.conceptCount > 0) && unit.code !== props.filters.ncsUnit) continue
    if (!groups.has(unit.subClass)) groups.set(unit.subClass, [])
    groups.get(unit.subClass).push(unit)
  }
  return [...groups].map(([subClass, list]) => ({ subClass, units: list }))
})
const hasUnits = computed(() => unitGroups.value.length > 0)

const form = reactive({ ...props.filters })

// UX-5 좁은 화면의 거르기 칸 펼침. 적용 중인 거르기 수(정렬 제외)를 버튼에 보인다
const moreOpen = ref(false)
const activeCount = computed(
  () => ['category', 'difficulty', 'ncsUnit'].filter((key) => !!props.filters[key]).length,
)
/** 640 미만에서 접힌 동안 숨길 칸 */
const MORE = computed(() => (moreOpen.value ? '' : 'max-sm:hidden'))
/** 버튼이 펼치는 칸들의 id (aria-controls) */
const moreIds = computed(() =>
  [
    hasUnits.value && 'concept-filter-unit',
    'concept-filter-category',
    'concept-filter-difficulty',
    'concept-filter-sort',
  ]
    .filter(Boolean)
    .join(' '),
)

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
  <form
    :class="[
      'mt-4 grid items-end gap-3 rounded-md border border-border bg-surface p-4 shadow-1 sm:grid-cols-3 sm:px-5 dark:bg-surface-raised',
      hasUnits
        ? 'lg:grid-cols-[minmax(0,1.6fr)_minmax(0,1.4fr)_repeat(3,minmax(0,1fr))_auto]'
        : 'lg:grid-cols-[minmax(0,2fr)_repeat(3,minmax(0,1fr))_auto]',
    ]"
    role="search"
    aria-label="개념 카드 검색"
    @submit.prevent="searchNow"
  >
    <label :class="[LABEL, 'sm:col-span-2 lg:col-span-1']">
      검색어
      <input
        v-model="form.keyword"
        name="keyword"
        type="search"
        maxlength="50"
        placeholder="개념 이름이나 요약으로 검색"
        :class="FIELD"
      />
    </label>
    <button
      type="button"
      class="inline-flex min-h-11 cursor-pointer items-center justify-self-start rounded-sm border border-border-input bg-surface px-3 text-sm font-semibold text-text sm:hidden"
      :aria-expanded="moreOpen ? 'true' : 'false'"
      :aria-controls="moreIds"
      data-action="toggle-filters"
      @click="moreOpen = !moreOpen"
    >
      {{ moreOpen ? '거르기·정렬 접기' : '거르기·정렬' }}
      <span v-if="activeCount > 0" class="ml-1 text-evidence">({{ activeCount }}개 적용)</span>
    </button>
    <label v-if="hasUnits" id="concept-filter-unit" :class="[LABEL, MORE]" data-filter-more>
      능력단위
      <select v-model="form.ncsUnit" name="ncsUnit" :class="FIELD" @change="apply">
        <option value="">전체</option>
        <optgroup v-for="group in unitGroups" :key="group.subClass" :label="group.subClass">
          <option v-for="unit in group.units" :key="unit.code" :value="unit.code">
            {{ ncsUnitName(unit, units) }} ({{ unit.conceptCount }})
          </option>
        </optgroup>
      </select>
    </label>
    <label id="concept-filter-category" :class="[LABEL, MORE]" data-filter-more>
      카테고리
      <select v-model="form.category" name="category" :class="FIELD" @change="apply">
        <option value="">전체</option>
        <option v-for="c in CONCEPT_CATEGORIES" :key="c.value" :value="c.value">
          {{ c.label }}
        </option>
      </select>
    </label>
    <label id="concept-filter-difficulty" :class="[LABEL, MORE]" data-filter-more>
      난이도
      <select v-model="form.difficulty" name="difficulty" :class="FIELD" @change="apply">
        <option value="">전체</option>
        <option v-for="l in LEVELS" :key="l.value" :value="l.value">{{ l.label }}</option>
      </select>
    </label>
    <label id="concept-filter-sort" :class="[LABEL, MORE]" data-filter-more>
      정렬
      <select v-model="form.sort" name="sort" :class="FIELD" @change="apply">
        <option v-for="s in SORTS" :key="s.value" :value="s.value">{{ s.label }}</option>
      </select>
    </label>
    <BaseButton type="submit" class="min-h-12 justify-self-start whitespace-nowrap"
      >검색</BaseButton
    >
  </form>
</template>
