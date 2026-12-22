<script setup>
// 랜딩 샘플 분석 절 (LP-1 AC4~AC9·AC11). 고정 JSON(sample.json, A 소유, SD-1 3절)만 쓰고 서버를 부르지 않는다.
// 수준 탭은 설명(요약·기술·레이어 역할·파일 역할·읽기 순서 이유)만 바꾸고, 개념·퀴즈·코드 지도·지금 파일·형광펜은 그대로다.
// 첫 화면은 첫 개념이 고른 상태다 (AC6). 코드 상자는 상자 안에서만 스크롤하고 페이지는 움직이지 않는다.
// 사용자가 파일을 바꿀 때만(개념·읽기 순서·코드 지도) 코드 상자가 화면 밖이면 보이게 스크롤한다.
import { computed, nextTick, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { BookOpen, ExternalLink } from 'lucide-vue-next'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import StructureGraphLoader from '@/components/graph/StructureGraphLoader.vue'
import ShikiCode from '@/components/replay/ShikiCode.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { LEVELS } from '@/utils/authValidation'
import { categoryLabel } from '@/utils/conceptCategories'
import { layerLabel } from '@/utils/layers'
import defaultSample from './sample.json'
import LandingQuiz from './LandingQuiz.vue'
import { parseLineHint } from './lineHint'

const props = defineProps({
  // 테스트에서 바꿔 끼운다 (기본은 sample.json)
  sample: { type: Object, default: () => defaultSample },
})

const reduced = useReducedMotion()
const levelTabs = LEVELS.map(({ value, label }) => ({ value, label }))
const level = ref('JUNIOR')

const files = computed(() => props.sample.files)
const fileIds = computed(() => files.value.map((f) => f.id))
const concepts = computed(() => props.sample.concepts.items)
const overview = computed(() => props.sample.levels[level.value].overview)
// 지금 수준의 파일별 { role, summary }
const levelFiles = computed(
  () => new Map(props.sample.levels[level.value].files.map((f) => [f.id, f])),
)

const firstConcept = concepts.value[0]
const selectedConcept = ref(firstConcept ? 0 : null)
const fileId = ref(firstConcept?.fileId ?? files.value[0]?.id)
const highlight = ref(parseLineHint(firstConcept?.lineHint))
// 첫 화면은 칠하는 연출 없이, 사용자가 개념을 누를 때만 (reduced-motion이면 끈다)
const animate = ref(false)

const file = computed(() => files.value.find((f) => f.id === fileId.value) ?? files.value[0])
const fileName = (path) => path.split('/').pop()
const codeSection = ref(null)

// 코드 상자가 화면에 다 보이면 그대로 두고, 아니면 코드 절 맨 위로 올린다. always면(코드 지도, AC9) 늘 올린다.
// nearest는 코드 절이 화면에 조금 걸쳐 있으면 움직이지 않아 바뀐 코드를 못 본다 (ui-verifier)
function revealCode({ always = false, focus = false } = {}) {
  nextTick(() => {
    const el = codeSection.value
    const box = el?.querySelector('[data-code-box]')
    const rect = box?.getBoundingClientRect?.()
    const inView = rect && rect.top >= 0 && rect.bottom <= window.innerHeight
    if (always || !inView) {
      el?.scrollIntoView?.({ behavior: reduced.value ? 'auto' : 'smooth', block: 'start' })
    }
    if (focus) box?.focus({ preventScroll: true })
  })
}

function pickConcept(index) {
  const item = concepts.value[index]
  selectedConcept.value = index
  fileId.value = item.fileId
  highlight.value = parseLineHint(item.lineHint)
  animate.value = !reduced.value
  revealCode()
}

function openFile(id, { reveal = true, always = false, focus = false } = {}) {
  selectedConcept.value = null
  fileId.value = id
  highlight.value = null
  animate.value = false
  if (reveal) revealCode({ always, focus })
}

const conceptLink = (name) => `/concepts?keyword=${encodeURIComponent(name)}`
const generatedBy = computed(() => props.sample.source.generatedBy)

// 긴 설명은 문장마다 줄을 나눠 빽빽하지 않게 보인다 (UX-16 AC14)
const sentences = (text) => String(text ?? '').split(/(?<=\.)\s+/)

const sectionTitle = 'm-0 text-lg'
</script>

<template>
  <div class="flex flex-col gap-8">
    <div class="grid min-w-0 gap-6 lg:grid-cols-[minmax(0,7fr)_minmax(0,5fr)]">
      <!-- 코드 (모바일에서 맨 앞) -->
      <div class="flex min-w-0 flex-col gap-6">
        <section
          ref="codeSection"
          class="flex min-w-0 scroll-mt-20 flex-col gap-3"
          aria-labelledby="landing-code-title"
          data-role="code"
          :data-file-id="file.id"
        >
          <h3 id="landing-code-title" :class="sectionTitle">코드</h3>
          <ul class="m-0 flex list-none flex-col gap-2 p-0" data-role="file-list">
            <li v-for="f in files" :key="f.id">
              <button
                type="button"
                class="flex w-full min-w-0 flex-col items-start gap-0.5 rounded-sm border px-3 py-2 text-left hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary sm:flex-row sm:items-center sm:gap-3"
                :class="
                  f.id === file.id ? 'border-primary bg-primary-soft' : 'border-border bg-surface'
                "
                :data-file-id="f.id"
                :aria-pressed="f.id === file.id ? 'true' : 'false'"
                :title="`${f.path}\n${levelFiles.get(f.id)?.role ?? ''}`"
                @click="openFile(f.id, { reveal: false })"
              >
                <span class="font-mono text-sm font-semibold break-all sm:shrink-0">{{
                  fileName(f.path)
                }}</span>
                <BaseBadge class="shrink-0">{{ layerLabel(f.layer) }}</BaseBadge>
                <span class="sr-only">
                  {{ levelFiles.get(f.id)?.role }}
                </span>
              </button>
            </li>
          </ul>
          <p class="m-0 font-mono text-xs break-all text-text-muted">{{ file.path }}</p>
          <ShikiCode
            :content="file.content"
            :path="file.path"
            :highlight="highlight"
            :animate="animate"
            :fold-lines="file.headerLines"
            :label="`샘플 코드: ${fileName(file.path)}`"
          />
          <details class="text-sm">
            <summary class="cursor-pointer font-semibold">이 파일 설명 보기</summary>
            <p class="m-0 mt-3 flex flex-col gap-3 leading-relaxed" data-role="file-summary">
              <span v-for="line in sentences(levelFiles.get(file.id)?.summary)" :key="line">{{
                `${line} `
              }}</span>
            </p>
          </details>
        </section>

        <section class="flex flex-col gap-3" aria-labelledby="landing-order-title">
          <h3 id="landing-order-title" :class="sectionTitle">이 순서로 읽어 보세요</h3>
          <ol class="m-0 flex list-none flex-col gap-3 p-0" data-role="reading-order">
            <li
              v-for="(step, index) in overview.readingOrder"
              :key="step.fileId"
              class="flex gap-3 text-sm"
            >
              <span
                class="flex size-6 shrink-0 items-center justify-center rounded-full bg-primary-soft text-xs font-bold text-primary"
                aria-hidden="true"
                >{{ index + 1 }}</span
              >
              <span class="flex min-w-0 flex-col gap-0.5">
                <button
                  v-if="fileIds.includes(step.fileId)"
                  type="button"
                  class="self-start rounded-sm text-left font-mono font-semibold break-all text-primary underline-offset-2 hover:underline focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary"
                  :data-file-id="step.fileId"
                  :title="`${step.path}\n${step.reason}`"
                  @click="openFile(step.fileId)"
                >
                  <span aria-hidden="true">{{ fileName(step.path) }}</span>
                  <span class="sr-only">{{ step.path }}</span>
                </button>
                <span v-else class="font-mono break-all" :title="`${step.path}\n${step.reason}`">
                  <span aria-hidden="true">{{ fileName(step.path) }}</span>
                  <span class="sr-only">{{ step.path }}</span>
                </span>
                <span class="sr-only">{{ step.reason }}</span>
              </span>
            </li>
          </ol>
        </section>
      </div>

      <!-- 수준별 설명 · 개념 · 읽기 순서 -->
      <div class="flex min-w-0 flex-col gap-6">
        <section class="flex flex-col gap-3" aria-labelledby="landing-level-title">
          <h3 id="landing-level-title" :class="sectionTitle">수준별 설명</h3>
          <div class="[&_[role=tab]]:flex-1 [&_[role=tab]]:shrink">
            <BaseTabs v-model="level" :items="levelTabs" label="설명 수준">
              <template v-for="tab in levelTabs" :key="tab.value" #[tab.value]>
                <div class="flex flex-col gap-3" data-role="overview">
                  <p class="m-0 flex flex-col gap-3 leading-relaxed">
                    <span v-for="line in sentences(overview.summary)" :key="line">{{
                      `${line} `
                    }}</span>
                  </p>
                  <ul class="m-0 flex list-none flex-wrap gap-1.5 p-0" aria-label="기술 스택">
                    <li v-for="tech in overview.techStack" :key="tech">
                      <BaseBadge tone="primary">{{ tech }}</BaseBadge>
                    </li>
                  </ul>
                  <details class="text-sm">
                    <summary class="cursor-pointer font-semibold">층별 역할 보기</summary>
                    <dl class="m-0 mt-2 flex flex-col gap-2">
                      <div v-for="layer in overview.layers" :key="layer.layer">
                        <dt class="font-semibold">{{ layerLabel(layer.layer) }}</dt>
                        <dd class="m-0 text-text-muted">{{ layer.role }}</dd>
                      </div>
                    </dl>
                  </details>
                </div>
              </template>
            </BaseTabs>
          </div>
        </section>

        <section class="flex flex-col gap-3" aria-labelledby="landing-concepts-title">
          <h3 id="landing-concepts-title" :class="sectionTitle">이 코드에서 나온 개념</h3>
          <ul class="m-0 flex list-none flex-col gap-3 p-0">
            <li
              v-for="(item, index) in concepts"
              :key="item.concept.name"
              class="flex flex-col gap-3 rounded-md border p-4"
              :class="
                selectedConcept === index
                  ? 'border-primary bg-primary-soft'
                  : 'border-border bg-surface'
              "
            >
              <button
                type="button"
                class="flex w-full flex-col items-start gap-2 rounded-sm text-left focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
                :data-concept-index="index"
                :aria-pressed="selectedConcept === index ? 'true' : 'false'"
                @click="pickConcept(index)"
              >
                <span class="flex flex-wrap items-center gap-2">
                  <span class="font-semibold">{{ item.concept.name }}</span>
                  <BaseBadge>{{ categoryLabel(item.concept.category) }}</BaseBadge>
                  <BaseBadge tone="highlight"
                    >{{ fileName(item.filePath) }} {{ item.lineHint }}</BaseBadge
                  >
                </span>
              </button>
              <p
                v-if="selectedConcept === index"
                class="m-0 border-l-2 border-primary ps-2 text-sm"
                data-role="concept-note"
              >
                {{ item.contextNote }}
              </p>
              <RouterLink
                :to="conceptLink(item.concept.name)"
                class="inline-flex items-center gap-1 self-start text-sm"
                data-action="concept-card"
              >
                <BookOpen class="size-4" aria-hidden="true" />
                카드 보기
              </RouterLink>
            </li>
          </ul>
        </section>
      </div>
    </div>

    <LandingQuiz :quiz="sample.quiz" />

    <section class="flex flex-col gap-3" aria-labelledby="landing-map-title">
      <h3 id="landing-map-title" :class="sectionTitle">코드 지도</h3>
      <p class="m-0 text-sm text-text-muted">파일을 누르면 이어진 파일만 밝게 보여요.</p>
      <StructureGraphLoader
        :structure="sample.structure"
        :openable-file-ids="fileIds"
        compact
        @open-file="openFile($event, { always: true, focus: true })"
      />
    </section>

    <!-- FR-1b AC15 샘플 흐름 하나를 4단계로 따라가는 체험 (가입 없이, 저장 없음) -->
    <RouterLink :to="{ name: 'trial' }" class="self-start font-semibold" data-action="trial">
      샘플 흐름 따라가 보기 →
    </RouterLink>

    <div
      class="flex flex-col gap-1 border-t border-border pt-4 text-xs text-text-muted"
      data-role="source"
    >
      <p class="m-0">
        샘플 코드: {{ sample.source.attribution }} ·
        <a
          :href="sample.source.url"
          target="_blank"
          rel="noopener noreferrer"
          class="inline-flex items-center gap-0.5"
        >
          원본 보기
          <ExternalLink class="size-3" aria-hidden="true" />
          <span class="sr-only">(새 탭)</span>
        </a>
      </p>
      <p v-if="generatedBy?.curated" class="m-0">AI가 만든 결과를 사람이 다듬었어요.</p>
    </div>
  </div>
</template>
