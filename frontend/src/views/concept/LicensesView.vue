<script setup>
// 참고 문서와 라이선스 (#291, 09 DS-01 카드 작성 규칙 ⑥). 공개 화면.
// 목록 정본은 data/datasets.json DS-01이고 빌드 때 Vite 가상 모듈로 들어온다 (scripts/referenceSources.mjs).
// 바탕 오픈데이터(DS-10 NCS 능력단위, K-2a AC16)도 같은 모듈의 openData로 받는다.
// 사용한 소프트웨어·글꼴 절(WP-3 AC11)은 src/content/ossLicenses.js에서 온다.
// 모양은 물음길 Q-Account 보드 (NU-1h AC-H2): 출처 2열 카드, 소프트웨어·글꼴 3열.
// 연출(화면에 하나, 들어올 때 한 번): "카드 한 장이 만들어지는 길" 세 단계 사이 선이 차례로 채워지고 빛 점이 한 번 지나간다.
// 동작 줄이기면 선이 다 채워진 채로 보이고 빛 점이 없다.
import { nextTick, ref, watch } from 'vue'
import { ExternalLink } from 'lucide-vue-next'
import sources, { openData } from 'virtual:reference-sources'
import { OSS_GROUP_LABELS, OSS_LICENSES } from '@/content/ossLicenses'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'

const ossGroups = Object.entries(OSS_GROUP_LABELS).map(([group, label]) => ({
  group,
  label,
  items: OSS_LICENSES.filter((item) => item.group === group),
}))

// 카드가 만들어지는 길 (보드 문구). 첫 단계의 곳 수는 DS-01 출처 수다
const CARD_STEPS = [
  { title: '공식 문서를 읽고', note: `참고 문서 ${sources.length}곳` },
  { title: '새로 써서', note: '원문 문장을 옮기지 않음' },
  { title: '원문과 대조', note: '검사기 + 사람 검수' },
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

const LINK = '[overflow-wrap:anywhere]'
const CARD = 'flex flex-col gap-1.5 rounded-md border border-border bg-surface px-4.5 py-4'
const DL = 'm-0 grid grid-cols-[72px_1fr] gap-x-2.5 gap-y-0.5 text-sm'
const SECTION = 'flex flex-col gap-3 border-t border-border py-7'
</script>

<template>
  <section class="flex flex-col gap-6 py-8">
    <h1 class="m-0 text-2xl">참고 문서와 라이선스</h1>

    <div data-role="intro" class="flex max-w-[46em] flex-col gap-2.5">
      <p class="m-0">
        <RouterLink to="/concepts">개념 카드</RouterLink>의 설명은 아래 공식 문서를 참고해 새로 쓴
        글입니다. 기본 카드는 팀이 AI(Claude Code)와 함께 공식 문서를 읽고 새로 쓴 글입니다. 원문
        문장을 그대로 옮기지 않도록 검사기로 막고, 저작권 위험이 큰 출처(Oracle Java·MDN·MySQL
        문서)의 카드는 원문 문장·예제를 옮기지 않고 다시 쓴 뒤 원문과 대조해 검수했습니다. 출처
        링크는 더 읽을 곳입니다. 코드 분석 중 AI가 만든 카드 초안은 관리자가 검토한 뒤 공개하고,
        직접 인용은 한두 문장만 따옴표와 출처를 붙여 씁니다.
      </p>
      <p class="m-0 text-text-muted">
        예제 코드는 개념에 맞게 새로 쓰고, 원문 예제를 거의 그대로 가져온 곳에는 카드 안에 "Adapted
        from …(라이선스)"를 적습니다. 카드마다 참고한 문서는 카드 상세의 "출처"에서 볼 수 있습니다.
        문서마다 허락하는 범위가 달라 아래 "쓰는 방식"을 지킵니다.
      </p>
    </div>

    <figure
      ref="figure"
      data-role="card-flow"
      class="m-0 max-w-[1000px] rounded-md border border-border bg-surface-2 px-6 py-5.5"
      aria-labelledby="licenses-flow-caption"
    >
      <figcaption id="licenses-flow-caption" class="mb-3.5 text-sm font-semibold">
        카드 한 장이 만들어지는 길
      </figcaption>
      <ol class="m-0 flex list-none flex-col gap-3 ps-0 sm:flex-row sm:items-center sm:gap-0">
        <li
          v-for="(step, i) in CARD_STEPS"
          :key="step.title"
          data-role="flow-step"
          class="flex items-center gap-3.5"
          :class="i < CARD_STEPS.length - 1 ? 'sm:flex-1 sm:pe-3.5' : 'sm:flex-none'"
        >
          <span
            class="flex flex-col rounded-sm border border-border bg-surface px-4 py-2.5 text-sm leading-snug"
          >
            <b class="font-semibold">{{ step.title }}</b>
            <span class="text-text-muted">{{ step.note }}</span>
          </span>
          <!-- 장식 선: 단계 글은 상자가 말한다 -->
          <span
            v-if="i < CARD_STEPS.length - 1"
            aria-hidden="true"
            class="relative hidden h-[3px] flex-1 rounded-full bg-border sm:block"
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
        </li>
      </ol>
    </figure>

    <section class="flex flex-col gap-3 pt-2" aria-labelledby="licenses-sources">
      <h2 id="licenses-sources" class="m-0 text-lg font-bold">
        참고한 공식 문서
        <span class="font-num text-base font-medium text-text-muted">{{ sources.length }}</span>
      </h2>
      <ul class="m-0 grid list-none gap-3.5 ps-0 sm:grid-cols-2">
        <li v-for="source in sources" :key="source.url" data-role="reference-source" :class="CARD">
          <a
            data-role="doc"
            :href="source.url"
            target="_blank"
            rel="noopener noreferrer"
            :class="['text-base font-semibold', LINK]"
            >{{ source.name
            }}<ExternalLink class="ms-1 inline size-[15px] align-[-2px]" aria-hidden="true"
          /></a>
          <dl :class="DL">
            <dt class="text-text-muted">라이선스</dt>
            <dd class="m-0">
              <a
                data-role="license"
                :href="source.licenseUrl"
                target="_blank"
                rel="noopener noreferrer"
                :class="LINK"
                >{{ source.license }}</a
              >
            </dd>
            <dt class="text-text-muted">쓰는 방식</dt>
            <dd data-role="use" class="m-0">{{ source.use }}</dd>
          </dl>
        </li>
      </ul>
    </section>

    <section :class="SECTION" aria-labelledby="licenses-open-data">
      <h2 id="licenses-open-data" class="m-0 text-lg font-bold">바탕 오픈데이터</h2>
      <p class="m-0 max-w-[40em]">
        개념 카드는 아래 공공데이터의 능력단위에 연결되어 있습니다. 카드 목록의 "능력단위로 찾기"와
        카드 상세의 "NCS 능력단위"가 이 데이터를 씁니다.
      </p>
      <ul class="m-0 grid list-none gap-3.5 ps-0">
        <li v-for="data in openData" :key="data.url" data-role="open-data" :class="CARD">
          <a
            data-role="open-data-link"
            :href="data.url"
            target="_blank"
            rel="noopener noreferrer"
            :class="['text-base font-semibold', LINK]"
            >{{ data.name
            }}<ExternalLink class="ms-1 inline size-[15px] align-[-2px]" aria-hidden="true"
          /></a>
          <dl :class="DL">
            <dt class="text-text-muted">제공</dt>
            <dd class="m-0">{{ data.provider }}, 공공데이터포털</dd>
            <dt class="text-text-muted">라이선스</dt>
            <dd class="m-0">{{ data.license }}</dd>
          </dl>
        </li>
      </ul>
    </section>

    <section :class="SECTION" aria-labelledby="licenses-oss">
      <h2 id="licenses-oss" class="m-0 text-lg font-bold" data-role="oss-heading">
        사용한 소프트웨어·글꼴
      </h2>
      <p class="m-0 max-w-[40em]">
        왜이코드는 아래 오픈소스 소프트웨어와 글꼴로 만들었습니다. 이 저장소의 코드에는 따로
        라이선스를 부여하지 않았습니다 (학습 프로젝트, 모든 권리 보유).
      </p>
      <div class="mt-1 grid gap-6 lg:grid-cols-3">
        <div
          v-for="group in ossGroups"
          :key="group.group"
          class="flex min-w-0 flex-col"
          :data-oss-group="group.group"
        >
          <h3 class="m-0 mb-1.5 text-base font-bold">{{ group.label }}</h3>
          <ul class="m-0 flex list-none flex-col ps-0 text-sm">
            <li
              v-for="item in group.items"
              :key="item.name"
              data-role="oss"
              class="flex justify-between gap-2.5 border-t border-border py-2"
            >
              <a
                data-role="oss-name"
                :href="item.url"
                target="_blank"
                rel="noopener noreferrer"
                :class="['min-w-0 font-medium', LINK]"
                >{{ item.name }}</a
              >
              <span data-role="oss-license" class="min-w-0 text-end text-text-muted">{{
                item.license
              }}</span>
            </li>
          </ul>
        </div>
      </div>
    </section>
  </section>
</template>
