<script setup>
// UX-7 AC79 도움말 문서 "용어 사전". 해설의 점선 밑줄 툴팁(GlossaryTerm, AC78)과 같은 utils/glossary.js 사전을
// 사전에 적힌 순서 그대로 모두 보이고, 항목마다 관련 개념 카드 검색(/concepts?keyword=)으로 잇는다.
// 공개 화면이고 API를 부르지 않는다.
import BackLink from '@/components/common/BackLink.vue'
import { GLOSSARY } from '@/utils/glossary'
</script>

<template>
  <section class="flex flex-col py-8" data-help-doc="glossary">
    <BackLink to="/help">도움말</BackLink>
    <header class="mt-2 flex flex-col gap-2">
      <h1 class="m-0 text-2xl">용어 사전</h1>
      <p class="m-0 text-base text-text-muted">
        해설에 자주 나오는 말 {{ GLOSSARY.length }}개의 한 줄 뜻이에요. 해설 속 점선 밑줄 말을
        누르면 같은 뜻이 떠요.
      </p>
    </header>

    <dl class="m-0 mt-7 flex max-w-[860px] flex-col" data-role="glossary-list">
      <div
        v-for="entry in GLOSSARY"
        :key="entry.term"
        :data-term="entry.term"
        class="flex flex-col gap-1 border-b border-border py-3.5 sm:flex-row sm:items-baseline sm:gap-4"
      >
        <dt class="shrink-0 text-base font-semibold sm:w-36">{{ entry.term }}</dt>
        <dd class="m-0 flex flex-1 flex-col gap-1 sm:flex-row sm:items-baseline sm:gap-4">
          <span class="flex-1 text-base leading-relaxed">{{ entry.short }}</span>
          <RouterLink
            :to="{ path: '/concepts', query: { keyword: entry.keyword } }"
            class="shrink-0 text-sm"
            data-action="glossary-card"
            :aria-label="`${entry.term} 관련 개념 카드 보기`"
          >
            개념 카드
          </RouterLink>
        </dd>
      </div>
    </dl>
  </section>
</template>
