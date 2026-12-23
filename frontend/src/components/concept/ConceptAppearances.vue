<script setup>
// 내 코드에서 이 개념이 등장한 위치 (F-10 AC10). 파일이 있으면 분석의 파일 탭, 없으면 분석 상세로 간다.
// WP-5 AC10: 서버가 코드로 확인한 줄(startLine·endLine)이 있으면 파일 탭의 그 줄(&lines=12-30)로 간다.
// NU-1f AC-F1 (시안 Q-Learn .q-apps): 한 줄씩 선으로 나누고, 링크 아래에 grade 표시(■ 코드로 확인 / □ AI 해석)를 둔다.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { EVIDENCE_KINDS } from '@/components/common/EvidenceMark.vue'
import { fileLinesTarget } from '@/utils/codeLink'
import InlineCode from '@/components/common/InlineCode.vue'

// NU-1f AC-F1: ConceptLocation.grade → 근거 모양. 코드로 확인은 실선 파란 상자, AI 해석은 점선 흐린 상자 (색만으로 구분하지 않는다: ■/□와 글자)
const GRADES = {
  CODE: { ...EVIDENCE_KINDS.code, box: 'border-solid border-primary text-primary' },
  AI: { ...EVIDENCE_KINDS.ai, box: 'border-dashed border-text-muted text-text-muted' },
}

const props = defineProps({
  /** [{ analysisId, analysisTitle, fileId, filePath, lineHint, contextNote, startLine?, endLine?, grade? }] */
  items: { type: Array, required: true },
})

// UX-7 AC24: 같은 분석·파일·줄 범위가 여러 번 오면(개념이 한 파일에 여러 번 연결됨) 처음 것 하나만 보인다
const uniqueItems = computed(() => {
  const seen = new Set()
  return props.items.filter((item) => {
    const key = [
      item.analysisId,
      item.fileId ?? item.filePath ?? '',
      item.startLine ?? item.lineHint ?? '',
      item.endLine ?? '',
    ].join('|')
    if (seen.has(key)) return false
    seen.add(key)
    return true
  })
})

function itemKey(item, i) {
  return `${item.analysisId}-${item.fileId ?? item.filePath ?? ''}-${item.startLine ?? i}`
}

// 파일이 있으면 파일 탭의 그 줄(NU-3 AC4 근거 링크와 같은 규칙), 없으면 분석 상세
function target(item) {
  return fileLinesTarget(item.analysisId, item) ?? `/analyses/${item.analysisId}`
}

/** 링크 글: 파일 이름(경로 끝), 파일이 없으면 분석 제목 (UX-1, AU-1 AC53) */
function fileName(item) {
  return item.filePath ? item.filePath.split('/').pop() : item.analysisTitle
}

/** 줄 범위: 코드로 확인한 줄(12–30줄)이 있으면 그것, 없으면 줄 힌트 */
function lines(item) {
  if (item.startLine) {
    return item.endLine && item.endLine !== item.startLine
      ? `${item.startLine}–${item.endLine}줄`
      : `${item.startLine}줄`
  }
  return item.lineHint || ''
}
</script>

<template>
  <ul class="m-0 flex list-none flex-col p-0">
    <li
      v-for="(item, i) in uniqueItems"
      :key="itemKey(item, i)"
      class="flex flex-col gap-1 border-t-2 border-text/10 py-3 first:border-t-0 first:pt-0 last:pb-0"
    >
      <!-- UX-1 (AU-1 AC53): 파일 이름(굵게)·줄 범위가 링크이고, 분석·경로와 설명은 그 아래 따로 둔다 -->
      <RouterLink
        :to="target(item)"
        class="inline-flex min-h-11 flex-wrap items-center gap-x-2 text-text hover:underline [overflow-wrap:anywhere]"
        :title="item.filePath || item.analysisTitle"
      >
        <b class="font-mono font-bold" data-field="file">{{ fileName(item) }}</b>{{ ' '
        }}<span v-if="lines(item)" class="font-num text-text-muted" data-field="lines">{{
          lines(item)
        }}</span>
      </RouterLink>
      <span
        v-if="item.filePath"
        class="font-mono text-xs text-text-muted [overflow-wrap:anywhere]"
        data-field="where"
        >{{ item.analysisTitle }} · {{ item.filePath }}</span
      >
      <p v-if="item.contextNote" class="m-0 text-sm" data-field="note">
        <InlineCode :text="item.contextNote" />
      </p>
      <span v-if="GRADES[item.grade]">
        <span
          class="inline-flex items-baseline gap-1 rounded-full border-[1.5px] bg-surface px-2.5 py-0.5 text-sm font-bold whitespace-nowrap"
          :class="GRADES[item.grade].box"
          :data-grade="item.grade"
          ><span aria-hidden="true" class="font-mono">{{ GRADES[item.grade].mark }}</span
          >{{ GRADES[item.grade].label }}</span
        >
      </span>
    </li>
  </ul>
</template>
