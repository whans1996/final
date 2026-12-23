<script setup>
// 근거 코드 칩 (I-1a AC13, I-2 AC15). 누르면 지도 방 파일 보기의 그 줄들(/analyses/:id/map?tab=files&file=..&lines=12-30,
// utils/codeLink.js codeLink, FR-1a AC14 · #604)로 간다.
// 면접 질문 카드와 소개 자료의 기술 선택 이유가 함께 쓴다.
// NU-1g AC-T2: `mark`면 칩 앞에 `■ 코드로 확인`(EvidenceMark code)을 붙인다. 면접 질문 카드만 켠다(시안 "면접 질문").
// 이 칩의 근거는 모두 파일·줄 범위를 가진 코드 근거라 □(AI 추정)는 나오지 않는다.
// NU-3 AC28: `short`면 `파일이름:a–b`로 짧게 보이고 전체 경로는 title에 둔다 (면접 질문 카드).
// UX-17: `panel`이면 밤 판 상자로 세로로 쌓고 그 줄의 코드를 함께 보인다 (면접 질문 한 문제 보기 "근거가 될 코드").
// 코드는 `active`가 된 첫 번째에 파일을 한 번 불러 읽고, 못 불러오면 파일 이름과 줄만 남는다.
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchAnalysisFile } from '@/api/analyses'
import { shortEvidenceLabel } from '@/components/interview/evidenceLayers'
import EvidenceMark from '@/components/common/EvidenceMark.vue'
import { formatLines, lineLabel } from '@/utils/interviewFormat'
import { codeLink } from '@/utils/codeLink'
import FilePath from '@/components/analysis/FilePath.vue'

const props = defineProps({
  evidence: { type: Array, required: true },
  analysisId: { type: Number, required: true },
  /** 칩 앞에 ■ 코드로 확인 표시를 붙인다 (NU-1g AC-T2, 면접 질문 카드) */
  mark: { type: Boolean, default: false },
  /** 파일이름:a–b로 짧게 (전체 경로는 title, NU-3 AC28) */
  short: { type: Boolean, default: false },
  /** 칩 끝에 "코드 보기"를 붙인다 (AU-1 AC46, 면접 질문 카드) */
  viewLabel: { type: Boolean, default: false },
  /** 밤 판 상자로 쌓고 코드 줄을 함께 보인다 (UX-17) */
  panel: { type: Boolean, default: false },
  /** panel에서 보일 코드 줄 수 */
  codeLines: { type: Number, default: 4 },
  /** panel일 때 지금 보이는 질문인가 (숨은 질문의 코드는 부르지 않는다) */
  active: { type: Boolean, default: true },
})

// UX-18: 첫 근거만 크게 두고 나머지는 버튼으로 편다
const allShown = ref(false)
const shownPanels = computed(() => (allShown.value ? props.evidence : props.evidence.slice(0, 1)))

const contents = ref({})
const asked = new Set()
async function loadCode(fileId) {
  if (fileId == null || asked.has(fileId)) return
  asked.add(fileId)
  try {
    const file = await fetchAnalysisFile(props.analysisId, fileId)
    if (typeof file?.content === 'string') contents.value[fileId] = file.content.split('\n')
  } catch {
    // 코드 줄만 빠진다. 파일 이름·줄과 코드 보기 링크는 그대로다
  }
}
watch(
  () => props.panel && props.active,
  (on) => on && props.evidence.forEach((item) => loadCode(item.fileId)),
  { immediate: true },
)

/** 근거 줄을 앞 공통 들여쓰기를 빼고 최대 4줄 */
function codeOf({ fileId, startLine, endLine }) {
  const lines =
    contents.value[fileId]?.slice(startLine - 1, endLine).slice(0, props.codeLines) ?? []
  const indents = lines.filter((l) => l.trim()).map((l) => l.length - l.trimStart().length)
  const cut = indents.length ? Math.min(...indents) : 0
  return lines.map((l) => l.slice(cut).trimEnd()).join('\n')
}

function fullTitle(evidence) {
  const lines =
    evidence.startLine === evidence.endLine
      ? `${evidence.startLine}`
      : `${evidence.startLine}–${evidence.endLine}`
  return `${evidence.path}:${lines}`
}

function evidenceTo(evidence) {
  return codeLink(props.analysisId, { fileId: evidence.fileId, lines: formatLines(evidence) })
}
</script>

<template>
  <div v-if="panel" class="flex min-w-0 flex-col gap-3" data-section="evidence">
    <RouterLink
      v-for="(item, index) in shownPanels"
      :key="index"
      :to="evidenceTo(item)"
      :title="fullTitle(item)"
      class="group flex min-h-11 min-w-0 flex-col gap-2 overflow-hidden rounded-sm bg-night py-3 font-mono text-[15px] text-night-text no-underline transition-colors hover:bg-night-2 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      data-evidence
    >
      <span class="flex flex-wrap items-baseline justify-between gap-x-3 px-4 text-night-muted">
        <span class="min-w-0 wrap-anywhere">{{ shortEvidenceLabel(item) }}</span>
        <span class="font-sans text-sm font-semibold text-primary" data-role="view-code"
          >코드 보기</span
        >
      </span>
      <span
        v-if="codeOf(item)"
        class="border-l-5 border-way bg-highlight-line py-1.5 pr-4 pl-3 leading-relaxed whitespace-pre-wrap text-on-highlight wrap-anywhere"
        data-role="evidence-code"
        >{{ codeOf(item) }}</span
      >
    </RouterLink>
    <button
      v-if="evidence.length > 1 && !allShown"
      type="button"
      class="min-h-11 cursor-pointer self-start rounded-sm border-0 bg-transparent px-1 font-bold text-primary hover:underline focus-visible:outline-2 focus-visible:outline-primary"
      data-action="more-evidence"
      @click="allShown = true"
    >
      근거 코드 {{ evidence.length - 1 }}개 더 보기
    </button>
  </div>
  <div v-else class="flex flex-wrap items-center gap-2" data-section="evidence">
    <span class="text-sm text-text-muted">근거</span>
    <RouterLink
      v-for="(item, index) in evidence"
      :key="index"
      :to="evidenceTo(item)"
      :title="short ? fullTitle(item) : undefined"
      class="inline-flex min-h-11 max-w-full flex-wrap items-center rounded-sm bg-night px-4 py-1.5 font-mono text-sm text-night-text no-underline transition-colors hover:bg-night-2 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      data-evidence
    >
      <span v-if="mark" class="me-1.5 font-sans max-sm:hidden"
        ><EvidenceMark kind="code" on-night data-grade="CODE"
      /></span>
      <!-- FR-1e: 전체 경로는 short가 아닐 때만 (전에는 viewLabel에 걸려 short만 켜면 짧은 라벨과 경로가 둘 다 나왔다) -->
      <span v-if="short" class="min-w-0 wrap-anywhere">{{
        shortEvidenceLabel(item)
      }}</span><template v-else
        ><FilePath :path="item.path" /><span class="whitespace-nowrap"
          >:{{ lineLabel(item) }}</span
        ></template
      ><span
        v-if="viewLabel"
        class="ms-2 font-sans text-sm font-semibold text-primary"
        data-role="view-code"
        >코드 보기</span
      >
    </RouterLink>
  </div>
</template>
