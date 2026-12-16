<script setup>
// 내 코드에서 이 개념이 등장한 위치 (F-10 AC10). 파일이 있으면 분석의 파일 탭, 없으면 분석 상세로 간다.
// WP-5 AC10: 서버가 코드로 확인한 줄(startLine·endLine)이 있으면 파일 탭의 그 줄(&lines=12-30)로 간다.
// NU-1f AC-F1 (시안 Q-Learn .q-apps): 한 줄씩 선으로 나누고, 링크 아래에 grade 표시(■ 코드로 확인 / □ AI 해석)를 둔다.
import { RouterLink } from 'vue-router'
import { EVIDENCE_KINDS } from '@/components/common/EvidenceMark.vue'
import { linesQuery } from '@/utils/flowEvidence'

// NU-1f AC-F1: ConceptLocation.grade → 근거 모양. 코드로 확인은 실선 파란 상자, AI 해석은 점선 흐린 상자 (색만으로 구분하지 않는다: ■/□와 글자)
const GRADES = {
  CODE: { ...EVIDENCE_KINDS.code, box: 'border-solid border-primary bg-primary-soft text-primary' },
  AI: { ...EVIDENCE_KINDS.ai, box: 'border-dashed border-text-muted text-text-muted' },
}

defineProps({
  /** [{ analysisId, analysisTitle, fileId, filePath, lineHint, contextNote, startLine?, endLine?, grade? }] */
  items: { type: Array, required: true },
})

function target(item) {
  if (item.fileId == null) return `/analyses/${item.analysisId}`
  const lines = linesQuery(item.startLine, item.endLine)
  const base = `/analyses/${item.analysisId}?tab=files&file=${item.fileId}`
  return lines ? `${base}&lines=${lines}` : base
}

/** "분석 제목 · 파일 경로 · 줄 힌트 · 맥락"에서 빈 값은 건너뛴다 */
function label(item) {
  return [item.analysisTitle, item.filePath, item.lineHint, item.contextNote]
    .filter((part) => part)
    .join(' · ')
}
</script>

<template>
  <ul class="m-0 flex list-none flex-col p-0">
    <li
      v-for="item in items"
      :key="item.analysisId"
      class="flex flex-col gap-1 border-t border-border py-3 first:border-t-0 first:pt-0 last:pb-0"
    >
      <RouterLink
        :to="target(item)"
        class="inline-flex min-h-8 items-center font-mono text-sm font-semibold [overflow-wrap:anywhere]"
        >{{ label(item) }}</RouterLink
      >
      <span v-if="GRADES[item.grade]">
        <span
          class="inline-flex items-baseline gap-1 rounded-full border-[1.5px] px-2 py-0.5 text-sm font-bold whitespace-nowrap"
          :class="GRADES[item.grade].box"
          :data-grade="item.grade"
          ><span aria-hidden="true" class="font-mono">{{ GRADES[item.grade].mark }}</span
          >{{ GRADES[item.grade].label }}</span
        >
      </span>
    </li>
  </ul>
</template>
