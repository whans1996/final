<script setup>
// "내 직무" 배지 (WP-8 AC24). 분석 개념·파일 행이 내 직무 능력단위와 이어질 때 붙인다.
// 체크 원(StateIcon, AU-1 AC51) 표시와 글자를 늘 함께 보인다 (색만으로 알리지 않는다). 표시는 aria-hidden, 글자가 읽힌다
import StateIcon from '@/components/common/StateIcon.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'

defineProps({
  label: { type: String, default: '내 직무' },
})
</script>

<template>
  <BaseBadge data-job-badge>
    <StateIcon state="done" />
    <span>{{ label }}</span>
  </BaseBadge>
</template>
