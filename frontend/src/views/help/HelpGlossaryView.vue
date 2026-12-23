<script setup>
// UX-7 AC79 도움말 문서 "용어 사전". 해설의 점선 밑줄 툴팁(GlossaryTerm, AC78)과 같은 utils/glossary.js 사전을
// 사전에 적힌 순서 그대로 모두 보이고, 항목마다 관련 개념 카드 검색(/concepts?keyword=)으로 잇는다.
// 공개 화면이고 API를 부르지 않는다.
import HelpHead from './HelpHead.vue'
import { GLOSSARY } from '@/utils/glossary'
</script>

<template>
  <section class="flex flex-col pt-6 pb-8 sm:pt-7" data-help-doc="glossary">
    <HelpHead
      title="용어 사전"
      :lead="`해설에 자주 나오는 말 ${GLOSSARY.length}개예요. 해설 속 점선 밑줄 말을 누르면 같은 뜻이 떠요.`"
    />

    <dl
      class="m-0 mt-6 rounded-md bg-surface px-5 py-3 sm:px-8 lg:columns-2 lg:gap-12"
      data-role="glossary-list"
    >
      <div
        v-for="entry in GLOSSARY"
        :key="entry.term"
        :data-term="entry.term"
        class="relative flex min-h-16 break-inside-avoid flex-col justify-center gap-1 border-b border-border py-2.5 pe-20"
      >
        <dt class="shrink-0 text-base font-bold">{{ entry.term }}</dt>
        <dd class="m-0">
          <span class="text-base leading-normal break-keep">{{ entry.short }}</span>
          <RouterLink
            :to="{ path: '/concepts', query: { keyword: entry.keyword } }"
            class="absolute end-0 top-1 inline-flex min-h-11 items-center text-sm font-semibold"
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
