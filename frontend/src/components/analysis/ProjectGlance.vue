<script setup>
// AX-1 AC41 "프로젝트 한눈에": 옛 개요 탭 내용을 코드 지도 탭 맨 위 접힘 카드로 옮겼다. 예전 주소 ?tab=overview로 오면 펼친 채 연다 (AC42).
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'

const open = defineModel('open', { type: Boolean, default: false })
</script>

<template>
  <section class="rounded-md border border-border bg-surface p-4" data-section="project-glance">
    <BaseDisclosure v-model:open="open" label="프로젝트 한눈에">
      <div class="mt-3 flex flex-col gap-4">
        <slot />
      </div>
    </BaseDisclosure>
  </section>
</template>
