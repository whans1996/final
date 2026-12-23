<script setup>
// SC-07 "개요" 탭 (F-06 AC13): 요약, 기술 스택, 레이어별 역할, 읽는 순서, API 목록.
// 읽는 순서·API의 파일 링크는 같은 화면의 쿼리(?tab=files&file=id)로 이동해 파일 탭에서 그 파일을 고른다 (보던 수준 ?level=은 남긴다).
// 다른 수준을 보고 있으면 요약·레이어 역할·읽는 순서를 그 수준 글로 바꾸고, 만드는 중이면 원래 글을 흐리게, 빠졌으면 안내를 보인다 (WP-6 AC13·AC14).
// 기술 스택·API 목록은 수준과 무관해 늘 원래 값이다.
// 서버가 빌드 파일로 감지한 스택 칩(WP-4 AC25)과 읽지 않은 지원 밖 파일 안내(AC19)를 기술 스택 옆에 둔다.
// 요약은 문단 컴포넌트로 그려 고치기·틀렸어요를 붙이고, 입문 개요의 비유가 있으면 요약 아래 인용 상자로 보인다 (WP-6 AC17·AC20·AC24).
// 요약 속 사전 용어 툴팁(UX-7 AC78)은 ExplanationParagraph가 붙인다.
// UX-7 AC54: 로그인 회원이면 학습 길 진행(useJourney)을 불러와 읽는 순서 파일 옆에 읽음(체크)·안 읽음(빈 원)을 글자와 함께 보인다. 비회원·실패면 없다.
import { useMapHover } from '@/composables/useMapHover'
import { API_PAGE, prettyApiPath } from '@/utils/apiPath'
import { computed, ref, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useJourney } from '@/composables/useJourney'
import StateIcon from '@/components/common/StateIcon.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { RouterLink, useRoute } from 'vue-router'
import { layerLabel, sortByLayer } from '@/utils/layers'
import { uniqueTech } from '@/utils/techStack'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import LevelMissingNote from '@/components/analysis/LevelMissingNote.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import MethodBadge from '@/components/analysis/MethodBadge.vue'
import ExplanationParagraph from '@/components/analysis/ExplanationParagraph.vue'
import EvidenceMark from '@/components/common/EvidenceMark.vue'
import InlineCode from '@/components/common/InlineCode.vue'

const props = defineProps({
  overview: { type: Object, default: null },
  /** 수준 전환 store에서 이 분석의 글을 찾을 때 쓴다 (없으면 늘 원래 글) */
  analysisId: { type: Number, default: null },
  /** 서버가 감지한 스택 (WP-4 AC25). 이전 분석이면 null */
  stackSummary: { type: String, default: null },
  /** 스택별 읽은 깊이 [{ name, files, reached, depth: FLOW|ROUTE|STRUCTURE|NOT_READ }] (AS-1 AC1) */
  stackDepths: { type: Array, default: () => [] },
  /** 실행·배포 구성 [{ fileId, path, kind, facts: [{ label, value, line }] }] (AS-1 AC5) */
  deployConfigs: { type: Array, default: () => [] },
  /** 읽지 않은 지원 밖 파일 { count, extensions: [{ ext, count }] } (WP-4 AC19) */
  unsupportedFiles: { type: Object, default: null },
  /** 내 분석 (이슈 468): 주인은 선별 밖 파일도 연다 (F-28b) */
  mine: { type: Boolean, default: false },
})

const route = useRoute()
const levelStore = useAnalysisExplanationsStore()
const levelView = computed(() => levelStore.overviewView(props.analysisId))
const leveled = computed(() => (levelView.value.state === 'level' ? levelView.value.item : null))
const dimmed = computed(() => levelView.value.state === 'pending')

const summary = computed(() => leveled.value?.summary?.text ?? props.overview?.summary)
const layers = computed(() =>
  sortByLayer(
    leveled.value?.layers?.length ? leveled.value.layers : (props.overview?.layers ?? []),
  ),
)
// UX-7 AC48: 읽는 순서의 파일에 마우스를 올리면 아래 지도에서 그 노드가 밝아진다
const { hoverFile, clearHover } = useMapHover()
const readingOrder = computed(() =>
  leveled.value?.readingOrder?.length
    ? leveled.value.readingOrder
    : (props.overview?.readingOrder ?? []),
)
const apis = computed(() => props.overview?.apis ?? [])
// AU-1 AC27: 50개 뒤는 "더 보기"로 (BE는 최대 300개, 관리자 API는 뒤)
const apiLimit = ref(API_PAGE)
const shownApis = computed(() => apis.value.slice(0, apiLimit.value))
// 그 수준 개요가 있으면 그 비유(입문만 있음), 원래 수준이면 원래 개요의 비유. 만드는 중·빠짐이면 보이지 않는다
const metaphor = computed(() => {
  if (levelView.value.state === 'level') return leveled.value?.metaphor ?? null
  if (levelView.value.state === 'original') return props.overview?.metaphor ?? null
  return null
})
const unsupportedNotice = computed(() => {
  const u = props.unsupportedFiles
  if (!u || !u.count) return ''
  const exts = (u.extensions ?? []).map((e) => `.${e.ext} ${e.count}`).join(', ')
  return `지원하지 않는 파일 ${u.count}개는 읽지 않았어요${exts ? ` (${exts})` : ''}`
})
// AS-1 AC1: 색만으로 알리지 않게 깊이를 글자와 설명으로 함께 보인다
const DEPTHS = {
  FLOW: {
    label: '흐름까지',
    tone: 'success',
    note: (n) => `요청이 지나가는 파일 ${n}개를 이어서 따라갔어요`,
  },
  ROUTE: { label: '라우트까지', tone: 'info', note: (n) => `파일 ${n}개에서 API 주소를 찾았어요` },
  STRUCTURE: {
    label: '구조만',
    tone: 'neutral',
    note: () => '파일은 읽었지만 요청 흐름은 잇지 못했어요',
  },
  NOT_READ: { label: '읽지 않음', tone: 'warning', note: () => '아직 지원하지 않아요' },
}
const depthRows = computed(() =>
  (props.stackDepths ?? [])
    .filter((s) => DEPTHS[s.depth])
    .map((s) => ({
      ...s,
      ...DEPTHS[s.depth],
      note: DEPTHS[s.depth].note(s.reached),
    })),
)
// UX-7 AC54 읽음 체크. 다른 화면(맨 위 막대·파일 탭)이 이미 불렀으면 같은 값을 쓴다
const auth = useAuthStore()
const { journey, isRead, load: loadJourney } = useJourney(() => props.analysisId)
watch(
  () => props.analysisId,
  (id) => {
    if (id == null || !auth.isLoggedIn || journey.value) return
    // 진행을 못 불러와도 개요는 그대로 보인다
    Promise.resolve()
      .then(() => loadJourney())
      .catch(() => {})
  },
  { immediate: true },
)

const paragraphActive = computed(() => ['original', 'level'].includes(levelView.value.state))

// 표 칸 공통 모양 (예전 th·td 규칙)
const CELL = 'border-b border-border p-2 text-left align-top'

const DEPLOY_KINDS = {
  DOCKERFILE: 'Dockerfile',
  COMPOSE: 'Docker Compose',
  WORKFLOW: 'GitHub Actions',
}

function fileLink(fileId, line) {
  const level = typeof route.query.level === 'string' ? { level: route.query.level } : {}
  return {
    query: {
      ...level,
      tab: 'files',
      file: String(fileId),
      ...(line ? { lines: String(line) } : {}),
    },
  }
}
</script>

<template>
  <div v-if="!overview" class="flex flex-col gap-6">
    <p class="text-sm text-text-muted">개요가 아직 없어요.</p>
  </div>

  <div v-else class="flex flex-col gap-6">
    <LevelMissingNote v-if="levelView.state === 'missing'" />
    <p v-if="dimmed" class="sr-only" data-state="level-pending">
      이 수준 설명을 만드는 중이라 원래 수준 글을 흐리게 보여요
    </p>
    <section data-section="summary" :class="{ 'opacity-60': dimmed }">
      <h2 class="mb-2 flex flex-wrap items-baseline gap-2 text-base">
        프로젝트 요약
        <!-- WP-5 AC8: 개요는 코드로 확인하지 않은 AI 글이다 -->
        <EvidenceMark kind="ai" class="text-sm font-normal" data-e2e="summary-grade" />
      </h2>
      <ExplanationParagraph
        :analysis-id="analysisId"
        target-type="OVERVIEW"
        :target-id="analysisId"
        field="summary"
        :fallback="summary ?? ''"
        :active="paragraphActive"
      />
      <!-- UX-7 AC9: 비유와 층별 역할은 "비유로 보기" 하나로 접는다 (첫 화면에 지도가 들어오게). 접혀도 DOM은 남는다 -->
      <details
        v-if="metaphor || layers.length"
        class="mt-3 rounded-sm border border-border px-3 py-2"
        data-fold="metaphor"
      >
        <summary class="cursor-pointer text-sm font-semibold">
          {{ metaphor ? '비유로 보기' : '층별 역할 보기' }}
        </summary>
        <div class="mt-2 flex flex-col gap-3">
          <blockquote
            v-if="metaphor"
            class="border-l-4 border-primary bg-bg py-2 ps-4 pe-3"
            data-section="metaphor"
          >
            <p class="font-semibold">이 프로젝트의 비유: {{ metaphor.theme }}</p>
            <ul class="mt-1 flex list-none flex-col gap-1 ps-0 text-sm">
              <li v-for="(m, i) in metaphor.mappings" :key="`${i}-${m.layer}`">
                <span class="font-semibold">{{ layerLabel(m.layer) }}</span> → {{ m.role }}
              </li>
            </ul>
          </blockquote>
          <section v-if="layers.length" data-section="layers" :class="{ 'opacity-60': dimmed }">
            <h3 class="mb-2 text-sm font-semibold">층별 역할</h3>
            <ul class="flex list-none flex-col gap-2 ps-0">
              <!-- 이전 전 배치를 지키려고 480px 기준을 그대로 둔다 (sm·lg와 다름, CD-1b와 같은 예외) -->
              <li
                v-for="item in layers"
                :key="item.layer"
                class="grid grid-cols-1 min-[481px]:grid-cols-[7em_1fr] min-[481px]:gap-3"
              >
                <span class="font-bold">{{ layerLabel(item.layer) }}</span>
                <span>{{ item.role }}</span>
              </li>
            </ul>
          </section>
        </div>
      </details>
    </section>

    <!-- UX-7 AC9: 기술 스택 칩과 감지한 스택 문장을 한 절로 (같은 말을 두 번 하지 않게) -->
    <section
      v-if="overview.techStack?.length || stackSummary"
      data-section="tech-stack"
      class="flex flex-col gap-2"
    >
      <h2 class="m-0 text-base">기술 스택</h2>
      <ul v-if="overview.techStack?.length" class="m-0 flex list-none flex-wrap gap-2 ps-0">
        <li v-for="tech in uniqueTech(overview.techStack)" :key="tech">
          <BaseBadge tone="primary">{{ tech }}</BaseBadge>
        </li>
      </ul>
      <!-- 긴 스택 요약이 390px에서 가로 스크롤을 만들지 않게 줄바꿈되는 칩 (NU-1e 화면 점검, BaseBadge는 줄바꿈 금지) -->
      <p v-if="stackSummary" class="m-0 text-sm text-text-muted" data-section="detected-stack">
        <span
          class="inline-block max-w-full rounded-sm border border-border px-1.5 py-0.5 text-xs font-semibold wrap-anywhere"
          data-chip="stack"
          >{{ stackSummary }}</span
        >
      </p>
    </section>

    <section
      v-if="depthRows.length"
      data-section="stack-depth"
      data-testid="stack-depth"
      class="flex flex-col gap-2"
    >
      <h2 class="m-0 text-base">어디까지 읽었나요</h2>
      <ul class="m-0 flex list-none flex-col gap-1.5 ps-0 text-sm">
        <li
          v-for="s in depthRows"
          :key="s.name"
          class="flex flex-wrap items-center gap-x-2 gap-y-0.5"
          :data-stack-depth="s.depth"
        >
          <span class="font-semibold">{{ s.name }}</span>
          <span class="font-num text-text-muted">파일 {{ s.files }}개</span>
          <BaseBadge :tone="s.tone">{{ s.label }}</BaseBadge>
          <span class="text-text-muted">{{ s.note }}</span>
        </li>
      </ul>
    </section>

    <!-- AS-1 AC5: 설정 파일에 적힌 그대로다. AI 글이 아니라 근거 줄로 바로 간다 -->
    <section
      v-if="deployConfigs?.length"
      data-section="deploy-config"
      data-testid="deploy-config"
      class="flex flex-col gap-2"
    >
      <h2 class="m-0 flex flex-wrap items-baseline gap-2 text-base">
        실행·배포 구성
        <EvidenceMark kind="code" class="text-sm font-normal" />
      </h2>
      <ul class="m-0 flex list-none flex-col gap-3 ps-0 text-sm">
        <li
          v-for="config in deployConfigs"
          :key="config.fileId"
          class="flex min-w-0 flex-col gap-1"
          :data-deploy-kind="config.kind"
        >
          <p class="m-0 flex min-w-0 flex-wrap items-center gap-x-2">
            <span class="font-semibold">{{ DEPLOY_KINDS[config.kind] ?? config.kind }}</span>
            <RouterLink :to="fileLink(config.fileId)" class="min-w-0 font-mono wrap-anywhere"
              ><FilePath :path="config.path"
            /></RouterLink>
          </p>
          <dl v-if="config.facts.length" class="m-0 flex flex-col gap-0.5">
            <div
              v-for="fact in config.facts"
              :key="`${fact.line}-${fact.label}-${fact.value}`"
              class="flex min-w-0 flex-wrap gap-x-2"
            >
              <dt class="text-text-muted">{{ fact.label }}</dt>
              <dd class="m-0 min-w-0 wrap-anywhere">
                {{ fact.value }}
                <RouterLink
                  :to="fileLink(config.fileId, fact.line)"
                  class="font-mono text-xs"
                  :aria-label="`L${fact.line} · ${config.path} ${fact.line}번째 줄 보기`"
                  >L{{ fact.line }}</RouterLink
                >
              </dd>
            </div>
          </dl>
          <p v-else class="m-0 text-text-muted">파일은 읽었지만 구성을 해석하지 못했어요.</p>
        </li>
      </ul>
    </section>

    <p v-if="unsupportedNotice" class="text-sm text-text-muted" data-notice="unsupported">
      {{ unsupportedNotice }}
    </p>

    <section
      v-if="readingOrder.length"
      data-section="reading-order"
      :class="{ 'opacity-60': dimmed }"
    >
      <h2 class="mb-2 text-base">이 순서로 읽어 보세요</h2>
      <ol class="flex flex-col gap-2 ps-[1.4em]">
        <li v-for="item in readingOrder" :key="item.fileId ?? item.path">
          <span
            v-if="journey && item.fileId != null"
            class="me-1.5 inline-flex items-center"
            data-role="read-mark"
            :data-read="isRead(item.fileId) ? 'true' : 'false'"
            ><StateIcon :state="isRead(item.fileId) ? 'done' : 'todo'" /><span class="sr-only">{{
              isRead(item.fileId) ? '읽음' : '안 읽음'
            }}</span></span
          >
          <RouterLink
            v-if="item.fileId != null"
            :to="fileLink(item.fileId)"
            class="font-mono text-sm wrap-anywhere"
            :data-hover-file="item.fileId"
            @mouseenter="hoverFile(item.fileId)"
            @mouseleave="clearHover"
            @focus="hoverFile(item.fileId)"
            @blur="clearHover"
            ><FilePath :path="item.path"
          /></RouterLink>
          <FilePath v-else class="font-mono text-sm wrap-anywhere" :path="item.path" />
          <p class="text-sm text-text-muted"><InlineCode :text="item.reason" /></p>
        </li>
      </ol>
    </section>

    <!-- UX-7 AC10: API 목록은 접어 둔다 (입문자에게 첫 화면은 지도). 접혀도 DOM은 남는다 -->
    <details data-section="apis" data-fold="apis" class="rounded-sm border border-border px-3 py-2">
      <summary class="cursor-pointer text-base font-semibold">
        API 목록 <span class="font-num text-sm text-text-muted">{{ apis.length }}개</span>
      </summary>
      <div class="mt-2">
        <p v-if="!apis.length" class="text-sm text-text-muted">탐지된 API가 없어요.</p>
        <div v-else class="overflow-x-auto">
          <table class="w-full border-collapse text-sm">
            <thead>
              <tr>
                <th scope="col" :class="CELL" class="font-semibold text-text-muted">메서드</th>
                <th scope="col" :class="CELL" class="font-semibold text-text-muted">경로</th>
                <th scope="col" :class="CELL" class="font-semibold text-text-muted">파일</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="api in shownApis" :key="`${api.method} ${api.path}`">
                <td :class="CELL">
                  <MethodBadge :method="api.method" />
                </td>
                <td :class="CELL" class="font-mono wrap-anywhere" :title="api.path">
                  {{ prettyApiPath(api.path) }}
                </td>
                <td :class="CELL" class="whitespace-nowrap">
                  <!-- F-26b AC13·F-28b·이슈 468: 선별 밖 파일은 남에게 열리지 않아 링크를 걸지 않는다(주인은 연다).
                     값이 없는 옛 개요는 선별로 본다 -->
                  <span v-if="api.fileSelected === false && !mine" class="text-text-muted"
                    >설명 대상 아님</span
                  >
                  <RouterLink
                    v-else-if="api.fileId != null"
                    :to="fileLink(api.fileId)"
                    :aria-label="`${api.method} ${api.path} 코드 보기`"
                  >
                    코드 보기
                  </RouterLink>
                </td>
              </tr>
            </tbody>
          </table>
          <BaseButton
            v-if="apis.length > shownApis.length"
            variant="secondary"
            size="sm"
            class="mt-2"
            data-action="more-apis"
            @click="apiLimit += API_PAGE"
          >
            더 보기 ({{ apis.length - shownApis.length }}개 남음)
          </BaseButton>
        </div>
      </div>
    </details>
  </div>
</template>
