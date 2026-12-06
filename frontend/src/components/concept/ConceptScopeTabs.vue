<script setup>
// 카드 목록 "전체 / 내 카드" 탭 (WP-13a I8 AC10). 고른 값의 정본은 부모의 쿼리 scope('' = 전체, 'MINE')다.
// 목록은 기본 슬롯으로 받아 지금 탭의 패널 안에 둔다 (BoardTabs와 같은 방식). enabled가 거짓(비회원)이면 탭 없이 슬롯만 그린다.
import { computed } from 'vue'
import BaseTabs from '@/components/common/BaseTabs.vue'

const props = defineProps({
  modelValue: { type: String, default: '' },
  enabled: { type: Boolean, default: true },
})
const emit = defineEmits(['change'])

const tabs = [
  { value: 'ALL', label: '전체', attrs: { 'data-scope': 'ALL' } },
  { value: 'MINE', label: '내 카드', attrs: { 'data-scope': 'MINE' } },
]
const current = computed(() => (props.modelValue === 'MINE' ? 'MINE' : 'ALL'))

function onPick(value) {
  emit('change', value === 'MINE' ? 'MINE' : '')
}
</script>

<template>
  <BaseTabs
    v-if="enabled"
    class="mt-4"
    :model-value="current"
    :items="tabs"
    label="카드 범위"
    @update:model-value="onPick"
  >
    <template v-for="tab in tabs" :key="tab.value" #[tab.value]>
      <slot />
    </template>
  </BaseTabs>
  <slot v-else />
</template>
