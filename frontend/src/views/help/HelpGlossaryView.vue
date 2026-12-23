<script setup>
// UX-7 AC79 도움말 문서 "용어 사전". 해설의 점선 밑줄 툴팁(GlossaryTerm, AC78)과 같은 utils/glossary.js 사전을
// 사전에 적힌 순서 그대로 모두 보이고, 항목마다 관련 개념 카드 검색(/concepts?keyword=)으로 잇는다.
// 공개 화면이고 API를 부르지 않는다.
// UX-18: 낱말 찾기는 화면 안에서 거른다 (용어·뜻).
import { computed, ref } from 'vue'
import { Search } from 'lucide-vue-next'
import HelpHead from './HelpHead.vue'
import { GLOSSARY } from '@/utils/glossary'

const keyword = ref('')
const found = computed(() => {
  const word = keyword.value.trim().toLowerCase()
  return GLOSSARY.filter((entry) => `${entry.term} ${entry.short}`.toLowerCase().includes(word))
})
</script>

<template>
  <section
    class="mx-auto flex w-full max-w-[45rem] flex-col gap-6 pt-6 pb-10 sm:pt-8"
    data-help-doc="glossary"
  >
    <HelpHead
      title="용어 사전"
      :lead="`해설에 자주 나오는 말 ${GLOSSARY.length}개예요. 해설 속 점선 밑줄 말을 누르면 같은 뜻이 떠요.`"
    />

    <label class="flex flex-col gap-2 text-base font-bold">
      낱말 찾기
      <span class="relative block font-normal">
        <input
          v-model="keyword"
          type="search"
          placeholder="예: 해시"
          class="min-h-14 w-full rounded-sm border-2 border-border-input bg-bg ps-4.5 pe-12 text-base text-text placeholder:text-text-muted focus-visible:border-primary focus-visible:outline-2 focus-visible:outline-offset-0 focus-visible:outline-primary"
          data-field="glossary-search"
        />
        <Search
          class="pointer-events-none absolute top-1/2 right-4 size-5 -translate-y-1/2"
          aria-hidden="true"
        />
      </span>
    </label>
    <p class="sr-only" role="status">{{ keyword.trim() ? `${found.length}개를 찾았어요` : '' }}</p>

    <p v-if="!found.length" class="m-0 text-base" data-state="glossary-empty">
      찾는 낱말이 없어요. 다른 말로 찾아보거나
      <RouterLink :to="{ path: '/concepts', query: { keyword: keyword.trim() } }"
        >개념 카드에서 찾기</RouterLink
      >를 눌러요.
    </p>
    <dl v-else class="m-0" data-role="glossary-list">
      <div
        v-for="entry in found"
        :key="entry.term"
        :data-term="entry.term"
        class="relative flex min-h-16 flex-col justify-center gap-0.5 border-b-2 border-border py-3 pe-24"
      >
        <dt class="text-base font-bold">{{ entry.term }}</dt>
        <dd class="m-0">
          <span class="text-base leading-normal break-keep text-text-muted">{{ entry.short }}</span>
          <RouterLink
            :to="{ path: '/concepts', query: { keyword: entry.keyword } }"
            class="absolute end-0 top-1/2 inline-flex min-h-11 -translate-y-1/2 items-center text-sm font-bold no-underline hover:underline"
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
