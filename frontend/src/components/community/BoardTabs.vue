<script setup>
// SC-14 게시판 탭 (F-17 AC13, WP-12b AC23 U19). 전체('') + 게시판 3종을 BaseTabs(v2 글자 탭)로 그린다.
// ←→·Home·End·누르기는 Reka가 맡고, 바뀌면 change로 게시판 값('' = 전체)을 내보내 목록 쿼리(?boardType=)를 바꾼다.
// 글 목록은 기본 슬롯으로 받아 지금 탭의 패널 안에 둔다 (tab의 aria-controls가 실제 패널을 가리키게)
import { computed } from 'vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import { BOARD_TYPES } from './boardTypes'

const props = defineProps({
  modelValue: { type: String, default: '' },
})

const emit = defineEmits(['change'])

// Reka 탭 값과 슬롯 이름에 빈 문자열을 쓰지 않게 전체는 'ALL'로 둔다
const ALL = 'ALL'
const tabs = [{ value: '', label: '전체' }, ...BOARD_TYPES].map(({ value, label }) => ({
  value: value || ALL,
  label,
  attrs: { 'data-board': value || ALL },
}))

const current = computed(() => props.modelValue || ALL)

function onPick(value) {
  emit('change', value === ALL ? '' : value)
}
</script>

<template>
  <BaseTabs :model-value="current" :items="tabs" label="게시판" @update:model-value="onPick">
    <template v-for="tab in tabs" :key="tab.value" #[tab.value]>
      <slot />
    </template>
  </BaseTabs>
</template>
