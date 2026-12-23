<script setup>
// 지도 파일 노드 패널 (AX-1 AC20). 간단 해설(역할·요약·태그·근거 줄)을 보이고, 근거 줄은 파일 탭의 그 줄로 연다.
// 선별 밖 파일이면 "간단 해설", grounded=false면 "추정"과 안내. 해설이 아직 없으면(404) 지도에 온 역할만 보인다.
// AC26 이 파일을 확인하는 테스트(누르면 그 파일 패널), AC27 마이그레이션이 바꾼 테이블·열,
// AC32 바뀐 파일이면 "이전 요약 → 지금 요약", AC33 "줄 비교 보기"로 바뀐 부분 탭과 같은 줄 차이(FileDiffView)를 펼친다.
import { ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FileDiffView from '@/components/analysis/FileDiffView.vue'
import { fetchFileDigest } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import InlineCode from '@/components/common/InlineCode.vue'
import { keepRoomQuery } from '@/utils/codeLink'

const route = useRoute()

const props = defineProps({
  analysisId: { type: Number, required: true },
  // GET /map 의 파일 하나
  file: { type: Object, required: true },
  // 비교 기준 분석 id (GET /map 의 base, 없으면 null)
  baseId: { type: Number, default: null },
})

defineEmits(['close', 'select-file'])

const CHANGE_LABEL = { ADDED: '새 파일', MODIFIED: '바뀐 파일' }
const diffOpen = ref(false)

const digest = ref(null)
const loading = ref(false)
const error = ref('')
const latest = useLatestRequest()

async function load() {
  const req = latest.begin()
  digest.value = null
  error.value = ''
  loading.value = true
  try {
    const data = await fetchFileDigest(props.analysisId, props.file.fileId)
    if (!req.isCurrent()) return
    digest.value = data
  } catch (e) {
    if (!req.isCurrent()) return
    if (errorCode(e) !== 'ANALYSIS_001') error.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}

// 다른 파일을 열거나, 진행 중 지도 폴링으로 열린 파일의 해설이 생기거나 바뀌면 다시 불러온다 (AC19, Codex 리뷰).
// 값이 같은 새 객체로 오면 부르지 않게 문자열 키로 본다
watch(
  () => [
    `${props.analysisId}|${props.file.fileId}`,
    `${props.file.summarySource ?? ''}|${props.file.role ?? ''}|${props.file.grounded}`,
  ],
  ([target, info], old) => {
    if (old && old[0] === target && old[1] === info) return
    if (!old || old[0] !== target) diffOpen.value = false
    load()
  },
  { immediate: true },
)

function lines(e) {
  return e.startLine === e.endLine ? String(e.startLine) : `${e.startLine}-${e.endLine}`
}

function evidenceLink(e) {
  return {
    query: {
      ...keepRoomQuery(route?.query),
      tab: 'files',
      file: String(props.file.fileId),
      lines: lines(e),
    },
  }
}
</script>

<template>
  <section
    class="flex flex-col gap-3 rounded-md border border-border bg-surface p-4"
    :aria-label="`${file.name} 해설`"
    data-section="map-node-panel"
  >
    <header class="flex flex-wrap items-center gap-2">
      <h3 class="m-0 text-base font-semibold">{{ file.name }}</h3>
      <BaseBadge v-if="!file.selected">간단 해설</BaseBadge>
      <BaseBadge v-if="file.change" data-badge="change">{{ CHANGE_LABEL[file.change] }}</BaseBadge>
      <BaseBadge v-if="digest && !digest.grounded">추정</BaseBadge>
      <BaseButton
        class="ms-auto"
        variant="ghost"
        size="sm"
        data-action="close-panel"
        @click="$emit('close')"
      >
        닫기
      </BaseButton>
    </header>
    <code class="text-xs text-text-muted">{{ file.path }}</code>

    <p v-if="loading" class="m-0 text-text-muted">해설을 불러오는 중이에요…</p>
    <div v-else-if="error" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert">{{ error }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-digest" @click="load"
        >다시 시도</BaseButton
      >
    </div>
    <template v-else-if="digest">
      <p v-if="!digest.grounded" class="m-0 text-sm" data-message="guess">
        코드에서 이름을 확인하지 못한 부분이 있어요.
      </p>
      <p v-if="digest.role" class="m-0 font-medium" data-field="role">{{ digest.role }}</p>
      <p v-if="digest.summary" class="m-0" data-field="summary">
        <InlineCode :text="digest.summary" />
      </p>
      <div v-if="digest.previous" class="flex flex-col gap-1 text-sm" data-section="previous">
        <p class="m-0 font-semibold">이전 요약 → 지금 요약</p>
        <p class="m-0 text-text-muted" data-field="previous-summary">
          이전: <InlineCode :text="digest.previous.summary" />
        </p>
        <p class="m-0" data-field="current-summary">지금: <InlineCode :text="digest.summary" /></p>
      </div>
      <p v-if="digest.verifies" class="m-0 text-sm" data-field="verifies">
        확인하는 것: {{ digest.verifies }}
      </p>
      <div v-if="digest.schemaChange?.length > 0" class="flex flex-col gap-1">
        <p class="m-0 text-sm font-semibold">바꾼 테이블·열</p>
        <ul class="m-0 flex list-none flex-wrap gap-1.5 ps-0" data-section="schema-change">
          <li v-for="name in digest.schemaChange" :key="name">
            <code>{{ name }}</code>
          </li>
        </ul>
      </div>
      <div v-if="digest.testedBy?.length > 0" class="flex flex-col gap-1">
        <p class="m-0 text-sm font-semibold" data-field="tested-by-count">
          이 파일을 확인하는 테스트 {{ digest.testedBy.length }}개
        </p>
        <ul class="m-0 flex list-none flex-col gap-1 ps-0 text-sm" data-section="tested-by">
          <li v-for="t in digest.testedBy" :key="t.fileId">
            <button
              type="button"
              class="cursor-pointer bg-transparent p-0 text-left text-primary hover:underline"
              data-action="open-test"
              @click="$emit('select-file', t.fileId)"
            >
              {{ t.path.slice(t.path.lastIndexOf('/') + 1) }}
            </button>
            <span v-if="t.verifies" class="ms-2 text-text-muted">{{ t.verifies }}</span>
          </li>
        </ul>
      </div>
      <ul
        v-if="digest.tags.length > 0"
        class="m-0 flex list-none flex-wrap gap-1.5 ps-0"
        aria-label="태그"
      >
        <li v-for="tag in digest.tags" :key="tag">
          <BaseBadge>{{ tag }}</BaseBadge>
        </li>
      </ul>
      <div v-if="digest.evidence.length > 0" class="flex flex-col gap-1">
        <p class="m-0 text-sm font-semibold">근거 줄</p>
        <ul class="m-0 flex list-none flex-col gap-1 ps-0 text-sm" data-section="evidence">
          <li v-for="(e, i) in digest.evidence" :key="i">
            <RouterLink :to="evidenceLink(e)">{{ lines(e) }}줄</RouterLink>
            <code v-if="e.symbol" class="ms-2">{{ e.symbol }}</code>
          </li>
        </ul>
      </div>
    </template>
    <p v-else-if="file.role" class="m-0" data-field="role">{{ file.role }}</p>
    <p v-else class="m-0 text-text-muted" data-message="no-digest">아직 해설이 없어요.</p>

    <template v-if="file.change === 'MODIFIED' && baseId != null">
      <button
        type="button"
        class="cursor-pointer self-start bg-transparent p-0 text-sm text-primary hover:underline"
        :aria-expanded="diffOpen"
        data-action="toggle-diff"
        @click="diffOpen = !diffOpen"
      >
        {{ diffOpen ? '줄 비교 접기' : '줄 비교 보기' }}
      </button>
      <FileDiffView v-if="diffOpen" :analysis-id="analysisId" :path="file.path" :base="baseId" />
    </template>
  </section>
</template>
