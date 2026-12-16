<script>
// 지금 파일을 가리키는 근거 항목을 모은다 (NU-1e AC-E2). 새 API 없이 이미 받는 개념 위치와 흐름 단계 중
// fileId가 같고 줄 범위(startLine)가 있는 것만 줄 순서로. 문장별 근거는 만들지 않는다.
export function evidenceForFile(fileId, concepts = [], flows = []) {
  if (fileId == null) return []
  const items = []
  for (const c of Array.isArray(concepts) ? concepts : []) {
    if (c?.fileId !== fileId || c.startLine == null) continue
    items.push({
      key: `c-${c.concept?.id}-${c.startLine}`,
      kind: '개념',
      name: c.concept?.name ?? '',
      startLine: c.startLine,
      endLine: c.endLine ?? c.startLine,
      grade: c.grade ?? null,
      description: c.contextNote ?? null,
    })
  }
  for (const flow of Array.isArray(flows) ? flows : []) {
    if (flow?.status !== 'DONE' || !Array.isArray(flow.steps)) continue
    for (const step of flow.steps) {
      if (step?.fileId !== fileId || step.startLine == null) continue
      items.push({
        key: `f-${flow.id}-${step.no}`,
        kind: `흐름 ${step.no}단계 · ${flow.method} ${flow.path}`,
        name: step.title,
        startLine: step.startLine,
        endLine: step.endLine ?? step.startLine,
        grade: step.grade ?? null,
        description: step.description ?? null,
      })
    }
  }
  return items.sort((a, b) => a.startLine - b.startLine || a.endLine - b.endLine)
}
</script>

<script setup>
// "코드 줄로 확인한 설명" 목록 (NU-1e AC-E2·AC-E3, 시안 Q-Analysis). 항목은 EvidenceLink이고,
// 근거선·형광펜은 부모(AnalysisFilesTab)가 그린다. 여기서는 항목 요소를 itemEl(key)로 내준다.
import { ref } from 'vue'
import EvidenceLink from '@/components/analysis/EvidenceLink.vue'

defineProps({
  items: { type: Array, default: () => [] },
  activeKey: { type: String, default: null },
  pinnedKey: { type: String, default: null },
})

defineEmits(['preview', 'leave', 'pin'])

const root = ref(null)

function itemEl(key) {
  return root.value?.querySelector(`[data-evidence="${key}"]`) ?? null
}

defineExpose({ itemEl })
</script>

<template>
  <section
    ref="root"
    class="flex flex-col border-t border-border pt-4"
    aria-labelledby="code-evidence-title"
    data-section="code-evidence"
  >
    <h4 id="code-evidence-title" class="m-0 text-lg font-bold">코드 줄로 확인한 설명</h4>
    <template v-if="items.length">
      <p class="m-0 mt-1 mb-3 text-sm text-text-muted">
        개념 카드와 실행 흐름 단계가 가리키는 줄이에요. 누르면 그 줄이 고정돼요.
      </p>
      <ol class="m-0 flex list-none flex-col gap-2 ps-0">
        <li v-for="item in items" :key="item.key">
          <EvidenceLink
            :item="item"
            :active="item.key === activeKey"
            :pinned="item.key === pinnedKey"
            @preview="$emit('preview', item)"
            @leave="$emit('leave', item)"
            @pin="$emit('pin', item)"
          />
        </li>
      </ol>
    </template>
    <p
      v-else
      class="m-0 mt-3 rounded-sm border border-dashed border-border p-4 text-sm text-text-muted"
      data-message="no-evidence"
    >
      이 파일을 가리키는 개념·흐름 단계가 없어요. 위 설명은 AI 해석만으로 쓴 글이에요.
    </p>
  </section>
</template>
