<script setup>
// UX-17 AC39 흐름 목록을 못 불러왔을 때 (한눈에·배우기 방 공통): 말없이 비우지 않고 까닭과 다시 시도를 보인다
import BaseButton from '@/components/common/BaseButton.vue'

defineEmits(['retry'])
</script>

<template>
  <div class="flex flex-wrap items-center gap-3" data-message="flow-list-failed">
    <p class="m-0 text-danger" role="alert">흐름을 불러오지 못했어요.</p>
    <BaseButton variant="secondary" size="sm" data-action="retry-flows" @click="$emit('retry')">
      다시 시도
    </BaseButton>
  </div>
</template>
