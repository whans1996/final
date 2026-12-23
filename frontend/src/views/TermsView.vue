<script setup>
// 이용 안내·개인정보 처리 방침 (WP-3 AC9, 7.8절 35 축소·P6). 공개 화면이고 한 화면에 모두 보인다.
// 본문은 src/content/terms.js. 버전은 서버(signup-options.termsVersion)를 보이고, 못 받으면 본문 파일의 버전을 보인다.
// 모양은 물음길 Q-Account 보드 (NU-1h AC-H2): 왼쪽 목차(지금 위치는 주소의 #절) + 오른쪽 본문.
// 연출(화면에 하나, 들어올 때 한 번): 4절 아래 "무엇이 어디로" 그림. 보내는 것 → 받는 곳 사이 선이 차례로 채워지고
// 빛 점이 한 번 지나간다. 보내지 않는 것(이메일·비밀번호)은 빨간 점선과 ✕. 그림 글은 terms.js transfer 항목을 줄인 것이다.
// 동작 줄이기면 선이 다 채워진 채로 보이고 빛 점이 없다.
import { nextTick, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { X } from 'lucide-vue-next'
import { fetchSignupOptions } from '@/api/auth'
import { TERMS_SECTIONS, TERMS_VERSION } from '@/content/terms'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'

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

const reduced = useReducedMotion()
const figure = ref(null)
const { inView } = useInView(figure, { threshold: 0.3 })
const played = ref(false)
const dots = ref([])

const lineDelay = (i) => 300 + i * 250
function lineStyle(i) {
  if (reduced.value) return {}
  if (!played.value) return { transform: 'scaleX(0)' }
  return { animation: `vn-rail-fill 900ms var(--vn-ease) ${lineDelay(i)}ms both` }
}

// 빛 점: 선 폭(부모)만큼 옮기는 래퍼를 Web Animations로 한 번 움직인다 (반복 없음). 지원하지 않으면 건너뛴다
function runDots() {
  dots.value.forEach((el, i) =>
    el?.animate?.(
      [
        { transform: 'translateX(0)', opacity: 0 },
        { opacity: 1, offset: 0.15 },
        { opacity: 1, offset: 0.85 },
        { transform: 'translateX(calc(100% - 11px))', opacity: 0 },
      ],
      { duration: 1200, delay: lineDelay(i) + 1000, easing: 'ease-in-out', fill: 'both' },
    ),
  )
}

watch(
  inView,
  async (value) => {
    if (!value || played.value) return
    played.value = true
    if (reduced.value) return
    await nextTick()
    runDots()
  },
  { immediate: true },
)

const BOX = 'rounded-sm bg-surface px-3 py-2 leading-snug'
</script>

<template>
  <article class="flex min-w-0 flex-col gap-5 pt-6 pb-8 sm:pt-7">
    <header class="flex flex-col gap-2">
      <h1 class="m-0 text-xl leading-tight font-black tracking-[-0.045em] sm:text-2xl">
        이용 안내·개인정보 처리 방침
      </h1>
      <p class="m-0 text-text-muted" data-role="terms-version">
        안내 버전 <span class="font-num">{{ version }}</span>
      </p>
    </header>

    <div class="grid gap-8 lg:grid-cols-[200px_minmax(0,1fr)] lg:gap-8">
      <nav
        aria-label="목차"
        data-role="terms-toc"
        class="relative self-start ps-5 before:absolute before:top-2.5 before:bottom-2.5 before:left-[5px] before:w-0.5 before:bg-border before:content-[''] lg:sticky lg:top-20"
      >
        <h2 class="m-0 mb-1.5 text-sm font-semibold text-text-muted">목차</h2>
        <RouterLink
          v-for="section in TERMS_SECTIONS"
          :key="section.id"
          :to="{ hash: `#${anchor(section.id)}` }"
          :aria-current="route.hash === `#${anchor(section.id)}` ? 'location' : undefined"
          class="relative flex min-h-11 items-center text-sm text-text-muted no-underline hover:text-text aria-[current]:font-semibold aria-[current]:text-text aria-[current]:before:absolute aria-[current]:before:top-1/2 aria-[current]:before:-left-5 aria-[current]:before:-mt-1.5 aria-[current]:before:size-3 aria-[current]:before:rounded-full aria-[current]:before:bg-primary aria-[current]:before:content-['']"
        >
          {{ section.title }}
        </RouterLink>
      </nav>

      <div class="flex min-w-0 flex-col rounded-md bg-surface px-5 sm:px-10">
        <section
          v-for="(section, sectionIndex) in TERMS_SECTIONS"
          :id="anchor(section.id)"
          :key="section.id"
          class="scroll-mt-20 border-border py-7 lg:grid lg:grid-cols-[180px_minmax(0,1fr)] lg:gap-x-8 lg:[&>*:not(h2)]:col-start-2"
          :class="sectionIndex === 0 ? '' : 'border-t'"
          :data-terms-section="section.id"
          :aria-labelledby="`${anchor(section.id)}-h`"
        >
          <h2
            :id="`${anchor(section.id)}-h`"
            class="m-0 mb-3 text-lg font-bold break-keep lg:col-start-1 lg:row-start-1"
          >
            {{ section.title }}
          </h2>
          <p
            v-for="(text, i) in section.paragraphs ?? []"
            :key="`p${i}`"
            class="m-0 max-w-[40em] [&+p]:mt-2.5"
          >
            {{ text }}
          </p>
          <ul v-if="section.items" class="m-0 flex list-none flex-col gap-2 ps-0">
            <li
              v-for="(text, i) in section.items"
              :key="`i${i}`"
              class="relative max-w-[40em] ps-5.5 before:absolute before:top-[0.72em] before:left-1 before:size-[7px] before:rounded-full before:bg-primary before:content-['']"
            >
              {{ text }}
            </li>
          </ul>

          <figure
            v-if="section.id === 'transfer'"
            :ref="(el) => (figure = el)"
            data-role="transfer-flow"
            class="m-0 mt-5 rounded-md bg-surface-2 px-6 py-5.5"
            aria-labelledby="terms-flow-caption"
          >
            <figcaption id="terms-flow-caption" class="mb-3.5 text-sm font-semibold">
              한눈에 보기: 무엇이 어디로 가나요
            </figcaption>
            <ul class="m-0 flex list-none flex-col gap-3 ps-0">
              <li
                v-for="(row, i) in TRANSFER_FLOW"
                :key="row.from"
                data-role="flow-row"
                :data-blocked="row.blocked ? 'true' : undefined"
                class="grid items-center gap-2 text-sm sm:grid-cols-[minmax(0,200px)_1fr_minmax(0,200px)] sm:gap-3.5"
              >
                <span :class="BOX">{{ row.from }}</span>
                <!-- 장식 선: 글은 양쪽 상자가 말한다 -->
                <span
                  v-if="row.blocked"
                  aria-hidden="true"
                  class="relative hidden h-0 border-t-[3px] border-dashed border-danger sm:block"
                >
                  <span
                    class="absolute -top-3.5 left-1/2 -ml-[13px] flex size-[26px] items-center justify-center rounded-full bg-surface-2 text-danger"
                  >
                    <X class="size-4" />
                  </span>
                </span>
                <span
                  v-else
                  aria-hidden="true"
                  class="relative hidden h-[3px] rounded-full bg-border sm:block"
                >
                  <span
                    data-role="flow-line"
                    class="absolute inset-0 origin-left rounded-full bg-primary"
                    :style="lineStyle(i)"
                  />
                  <span
                    v-if="!reduced"
                    :ref="(el) => (dots[i] = el)"
                    data-role="flow-dot"
                    class="pointer-events-none absolute inset-0 opacity-0"
                  >
                    <span class="absolute -top-1 left-0 size-[11px] rounded-full bg-path-glow" />
                  </span>
                </span>
                <span
                  :class="[
                    BOX,
                    row.blocked ? 'border-dashed border-danger font-semibold text-danger' : '',
                  ]"
                >
                  <b class="block font-semibold">{{ row.to }}</b>
                  <span v-if="row.note" class="text-text-muted">{{ row.note }}</span>
                </span>
              </li>
            </ul>
          </figure>
        </section>
      </div>
    </div>
  </article>
</template>
