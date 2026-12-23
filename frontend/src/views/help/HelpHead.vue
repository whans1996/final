<script setup>
// 도움말 네 화면의 머리 (UX-18): 큰 제목 + 아래 탭 줄. 어느 문서에서든 한 번에 옮겨 간다.
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import ShellTabs from '@/components/shell/ShellTabs.vue'

defineProps({
  title: { type: String, required: true },
  lead: { type: String, default: '' },
})

const TABS = [
  { label: '처음 시작하기', to: '/help/start', attrs: { 'data-help-link': 'start' } },
  { label: '코드 지도 읽는 법', to: '/help/map', attrs: { 'data-help-link': 'map' } },
  { label: '용어 사전', to: '/help/glossary', attrs: { 'data-help-link': 'glossary' } },
  { label: '자주 묻는 질문', to: '/help', attrs: { 'data-help-link': 'faq' } },
]
const route = useRoute()
const active = computed(() => TABS.findIndex((t) => t.to === route?.path))
</script>

<template>
  <header class="flex flex-col gap-4">
    <div class="flex min-w-0 flex-col gap-1.5">
      <h1 class="m-0 text-xl leading-tight font-black tracking-[-0.03em] break-keep">
        {{ title }}
      </h1>
      <p v-if="lead" class="m-0 text-base break-keep text-text-muted">{{ lead }}</p>
    </div>
    <ShellTabs
      :items="TABS"
      :active="active"
      label="도움말 문서"
      class="border-b-2 border-border"
      data-role="help-docs"
    />
  </header>
</template>
