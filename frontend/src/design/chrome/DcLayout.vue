<script setup>
// 시안에 따로 없는 화면(404·라이선스·학습 트랙·관리자·항목별 "관리" 등)을 시안 틀 안에 넣는다.
// .legacy: 안쪽 화면은 Tailwind 모양을 그대로 쓴다 (design.css)
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import DcShell from './DcShell.vue'

const route = useRoute()
const SECTIONS = { projects: 'projects', interview: 'prep', review: 'review', community: 'explore' }
const current = computed(() => SECTIONS[route.meta.navSection] ?? '')
</script>

<template>
  <DcShell :current="current">
    <div class="pg">
      <div
        class="legacy"
        :style="`width:100%;margin:0 auto;max-width:${route.meta.wide ? 1440 : 1080}px;display:flex;flex-direction:column;gap:20px`"
      >
        <slot />
      </div>
    </div>
  </DcShell>
</template>
