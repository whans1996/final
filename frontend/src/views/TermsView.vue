<script setup>
// 이용 안내·개인정보 처리 방침 (WP-3 AC9, 7.8절 35 축소·P6). 공개 화면이고 한 화면에 모두 보인다.
// 본문은 src/content/terms.js. 버전은 서버(signup-options.termsVersion)를 보이고, 못 받으면 본문 파일의 버전을 보인다.
// UX-18 시안 terms: 맨 위에 "무엇이 어디로 가나요" 한눈 표, 아래에 절마다 접는 줄. 접힌 제목 7개가 목차다.
// 주소의 #terms-<절>로 오면 그 절이 펼쳐져 있다. 접힌 절도 화면에 있는 글이라 "모두 펼치기"로 한 번에 읽는다.
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowRight, ChevronDown, X } from 'lucide-vue-next'
import { fetchSignupOptions } from '@/api/auth'
import { TERMS_SECTIONS, TERMS_VERSION } from '@/content/terms'
import BaseButton from '@/components/common/BaseButton.vue'

const route = useRoute()
const version = ref(TERMS_VERSION)

onMounted(async () => {
  try {
    const options = await fetchSignupOptions()
    if (options?.termsVersion) version.value = options.termsVersion
  } catch {
    // 본문 파일의 버전을 그대로 보인다
  }
})

const anchor = (id) => `terms-${id}`

// 4절 그림: terms.js transfer 항목(외부 AI·모든 파일 해설·임베딩·저장소·보내지 않는 것)을 한 줄씩 줄였다 (#544)
const TRANSFER_FLOW = [
  { from: '선정한 주요 파일·분석 결과 일부', to: 'OpenAI', note: '설명·퀴즈·면접 질문' },
  { from: '나머지 코드 파일', to: 'OpenAI', note: '모든 파일 해설' },
  {
    from: '질문·코드 조각·파일 요약',
    to: 'Google Gemini 임베딩',
    note: '묻기 탭 · 모든 파일 해설',
  },
  { from: '공개 저장소 주소', to: 'GitHub · GitLab', note: '코드를 받아 옴' },
  { from: '이메일 · 비밀번호', to: '보내지 않아요', blocked: true },
]

// 펼친 절. 주소의 #절은 늘 펼쳐 둔다
const opened = ref(new Set())
const allOpen = computed(() => opened.value.size === TERMS_SECTIONS.length)
function setOpen(id, value) {
  if (opened.value.has(id) === value) return
  const next = new Set(opened.value)
  if (value) next.add(id)
  else next.delete(id)
  opened.value = next
}
const toggleAll = () =>
  (opened.value = new Set(allOpen.value ? [] : TERMS_SECTIONS.map((section) => section.id)))
watch(
  () => route.hash,
  (hash) => {
    const section = TERMS_SECTIONS.find(({ id }) => hash === `#${anchor(id)}`)
    if (section) setOpen(section.id, true)
  },
  { immediate: true },
)
</script>

<template>
  <article class="mx-auto flex w-full max-w-[45rem] min-w-0 flex-col gap-6 pt-6 pb-10 sm:pt-8">
    <header class="flex flex-col gap-1.5">
      <h1 class="m-0 text-xl leading-tight font-black tracking-[-0.03em] break-keep">
        이용 안내와 개인정보 처리 방침
      </h1>
      <p class="m-0 text-text-muted" data-role="terms-version">
        안내 버전 <span class="font-num">{{ version }}</span>
      </p>
    </header>

    <figure
      data-role="transfer-flow"
      class="press m-0 rounded-md bg-primary-soft px-5 pt-5 pb-2 [--edge:var(--color-primary)] [--line:var(--color-primary)] sm:px-6"
      aria-labelledby="terms-flow-caption"
    >
      <figcaption id="terms-flow-caption" class="mb-1 text-lg font-bold">
        무엇이 어디로 가나요
      </figcaption>
      <ul class="m-0 flex list-none flex-col ps-0">
        <li
          v-for="(row, i) in TRANSFER_FLOW"
          :key="row.from"
          data-role="flow-row"
          :data-blocked="row.blocked ? 'true' : undefined"
          class="grid gap-x-4 gap-y-0.5 border-primary/20 py-3 sm:grid-cols-[minmax(0,1fr)_minmax(0,1fr)] sm:items-center"
          :class="i ? 'border-t-2' : ''"
        >
          <b class="text-base break-keep">{{ row.from }}</b>
          <span class="flex items-start gap-2 text-base">
            <component
              :is="row.blocked ? X : ArrowRight"
              class="mt-0.5 size-5 shrink-0"
              :class="row.blocked ? 'text-danger' : 'text-primary'"
              aria-hidden="true"
            />
            <span class="min-w-0">
              <b :class="row.blocked ? 'text-danger' : ''">{{ row.to }}</b>
              <span v-if="row.note" class="block text-sm text-text-muted">{{ row.note }}</span>
            </span>
          </span>
        </li>
      </ul>
    </figure>

    <div>
      <div class="flex justify-end">
        <BaseButton
          variant="ghost"
          size="sm"
          :aria-pressed="allOpen"
          data-action="terms-all"
          @click="toggleAll"
        >
          {{ allOpen ? '모두 접기' : '모두 펼치기' }}
        </BaseButton>
      </div>
      <details
        v-for="section in TERMS_SECTIONS"
        :id="anchor(section.id)"
        :key="section.id"
        class="group scroll-mt-20 border-b-2 border-border"
        :data-terms-section="section.id"
        :open="opened.has(section.id)"
        @toggle="setOpen(section.id, $event.target.open)"
      >
        <summary
          class="flex min-h-16 cursor-pointer list-none items-center justify-between gap-3 rounded-sm focus-visible:outline-3 focus-visible:-outline-offset-2 focus-visible:outline-primary [&::-webkit-details-marker]:hidden"
        >
          <h2 class="m-0 text-lg font-bold break-keep">{{ section.title }}</h2>
          <ChevronDown class="size-5 shrink-0 group-open:rotate-180" aria-hidden="true" />
        </summary>
        <div class="pt-1 pb-6 leading-relaxed">
          <p v-for="(text, i) in section.paragraphs ?? []" :key="`p${i}`" class="m-0 [&+p]:mt-2.5">
            {{ text }}
          </p>
          <ul v-if="section.items" class="m-0 flex list-none flex-col gap-2.5 ps-0">
            <li
              v-for="(text, i) in section.items"
              :key="`i${i}`"
              class="relative ps-5.5 wrap-anywhere before:absolute before:top-[0.72em] before:left-1 before:size-[7px] before:rounded-full before:bg-way before:content-['']"
            >
              {{ text }}
            </li>
          </ul>
        </div>
      </details>
    </div>
  </article>
</template>
