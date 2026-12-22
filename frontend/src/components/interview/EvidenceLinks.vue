<script setup>
// 근거 코드 칩 (I-1a AC13, I-2 AC15). 누르면 지도 방 파일 보기의 그 줄들(/analyses/:id/map?tab=files&file=..&lines=12-30,
// utils/codeLink.js codeLink, FR-1a AC14 · #604)로 간다.
// 면접 질문 카드와 소개 자료의 기술 선택 이유가 함께 쓴다.
// NU-1g AC-T2: `mark`면 칩 앞에 `■ 코드로 확인`(EvidenceMark code)을 붙인다. 면접 질문 카드만 켠다(시안 "면접 질문").
// 이 칩의 근거는 모두 파일·줄 범위를 가진 코드 근거라 □(AI 추정)는 나오지 않는다.
// NU-3 AC28: `short`면 `파일이름:a–b`로 짧게 보이고 전체 경로는 title에 둔다 (면접 질문 카드).
import { RouterLink } from 'vue-router'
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
})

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
  <div class="flex flex-wrap items-center gap-2" data-section="evidence">
    <span class="text-sm text-text-muted">근거</span>
    <RouterLink
      v-for="(item, index) in evidence"
      :key="index"
      :to="evidenceTo(item)"
      :title="short ? fullTitle(item) : undefined"
      class="inline max-w-full rounded-sm border border-border bg-code-bg px-2 py-0.5 font-mono text-xs text-code-text no-underline box-decoration-clone hover:border-primary"
      data-evidence
    >
      <span v-if="mark" class="me-1.5 font-sans"
        ><EvidenceMark kind="code" data-grade="CODE"
      /></span>
      <!-- FR-1e: 전체 경로는 short가 아닐 때만 (전에는 viewLabel에 걸려 short만 켜면 짧은 라벨과 경로가 둘 다 나왔다) -->
      <span v-if="short" class="whitespace-nowrap">{{ shortEvidenceLabel(item) }}</span><template
        v-else
        ><FilePath :path="item.path" /><span class="whitespace-nowrap"
          >:{{ lineLabel(item) }}</span
        ></template
      ><span v-if="viewLabel" class="ms-1.5 font-sans text-primary underline" data-role="view-code"
        >코드 보기</span
      >
    </RouterLink>
  </div>
</template>
