<script setup>
// SC-07 "개념" 탭 (F-08 AC8·AC9). 분석 코드에 쓰인 공개 카드를 1회 불러와 카드와 위치·맥락을 보여 준다.
// 카드를 누르면 상세(/concepts/{id}, F-10)로, 위치를 누르면 파일 탭으로 간다.
import { onMounted, ref } from 'vue'
import { fetchAnalysisConcepts } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import JobBadge from '@/components/job/JobBadge.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 내 직무와 이어지는 개념 id (WP-8 AC24 job-focus). 해당 행에 "내 직무" 배지 */
  jobConceptIds: { type: Array, default: () => [] },
})

const emit = defineEmits(['select-file'])

const result = ref(null)
const loading = ref(true)
const loadError = ref('')

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    result.value = await fetchAnalysisConcepts(props.analysisId)
  } catch (error) {
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4">
    <p v-if="loading" class="text-text-muted">개념을 불러오는 중…</p>

    <div v-else-if="loadError" class="flex flex-col items-start gap-3">
      <p class="text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="load">
        다시 시도
      </BaseButton>
    </div>

    <template v-else-if="result">
      <p
        v-if="result.pendingCount > 0"
        class="rounded-sm bg-bg px-4 py-3"
        data-message="pending"
        role="status"
      >
        새 개념 {{ result.pendingCount }}개는 관리자 검수 후 카드로 공개됩니다.
      </p>
      <EmptyState
        v-if="result.items.length === 0"
        message="이 분석에서 연결된 개념 카드가 없습니다."
      />
      <ul
        v-else
        class="grid list-none grid-cols-[repeat(auto-fill,minmax(min(100%,320px),1fr))] gap-4 ps-0"
      >
        <li
          v-for="item in result.items"
          :key="item.concept.id"
          class="flex min-w-0 flex-col gap-2"
          data-concept-item
        >
          <ConceptCard :concept="item.concept" />
          <JobBadge v-if="jobConceptIds.includes(item.concept.id)" class="self-start" />
          <!-- 카드 아래 위치 링크라 BaseButton(버튼 모양) 대신 링크 모양 버튼으로 둔다 -->
          <button
            v-if="item.fileId"
            type="button"
            class="max-w-full cursor-pointer self-start text-left text-sm text-primary wrap-anywhere hover:underline"
            data-action="open-file"
            @click="emit('select-file', item.fileId)"
          >
            <FilePath v-if="item.filePath" :path="item.filePath" /><span v-if="item.lineHint">
              · {{ item.lineHint }}</span
            >
          </button>
          <p v-if="item.contextNote" class="text-sm wrap-anywhere" data-role="note">
            {{ item.contextNote }}
          </p>
        </li>
      </ul>
    </template>
  </div>
</template>
