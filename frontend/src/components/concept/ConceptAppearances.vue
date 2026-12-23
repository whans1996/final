<script setup>
// 내 코드에서 이 개념이 등장한 위치 (F-10 AC10). 파일이 있으면 분석의 파일 탭, 없으면 분석 상세로 간다.
// WP-5 AC10: 서버가 코드로 확인한 줄(startLine·endLine)이 있으면 파일 탭의 그 줄(&lines=12-30)로 간다.
// NU-1f AC-F1 (시안 Q-Learn .q-apps): 한 줄씩 선으로 나누고, 링크 아래에 grade 표시(■ 코드로 확인 / □ AI 해석)를 둔다.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowRight } from 'lucide-vue-next'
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
  <ul class="m-0 flex list-none flex-col gap-5 p-0">
    <li v-for="(item, i) in uniqueItems" :key="itemKey(item, i)" class="flex flex-col gap-2">
      <!-- UX-18: 도로 표지판. 누르면 내 코드의 그 줄로 간다. 파일 이름(굵게)·줄 범위가 링크다 (UX-1, AU-1 AC53) -->
      <RouterLink
        :to="target(item)"
        class="flex min-h-16 items-center gap-4 rounded-sm border-3 border-bg bg-primary px-4 py-3 text-on-solid no-underline ring-3 ring-primary hover:bg-primary-pressed focus-visible:outline-3 focus-visible:outline-offset-5 focus-visible:outline-primary"
        :title="item.filePath || item.analysisTitle"
      >
        <ArrowRight class="size-7 shrink-0" stroke-width="3" aria-hidden="true" />
        <span class="flex min-w-0 flex-col">
          <span v-if="i === 0" class="font-bold">내 코드에서는 여기</span>
          <span class="wrap-anywhere">
            <b class="font-bold" data-field="file">{{ fileName(item) }}</b>{{ ' '
            }}<span v-if="lines(item)" class="font-num" data-field="lines">{{ lines(item) }}</span>
          </span>
        </span>
      </RouterLink>
      <p v-if="item.contextNote" class="m-0 px-1" data-field="note">
        <InlineCode :text="item.contextNote" />
      </p>
      <p class="m-0 flex flex-wrap items-center gap-x-3 gap-y-1 px-1 text-sm text-text-muted">
        <span
          v-if="GRADES[item.grade]"
          class="inline-flex items-baseline gap-1 rounded-[8px] border-[1.5px] bg-surface px-2 py-0.5 text-sm font-bold whitespace-nowrap"
          :class="GRADES[item.grade].box"
          :data-grade="item.grade"
          ><span aria-hidden="true" class="font-mono">{{ GRADES[item.grade].mark }}</span
          >{{ GRADES[item.grade].label }}</span
        >
        <span v-if="item.filePath" class="wrap-anywhere" data-field="where"
          >{{ item.analysisTitle }} · {{ item.filePath }}</span
        >
      </p>
    </li>
  </ul>
</template>
