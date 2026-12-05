<script setup>
// SC-07 "바뀐 부분" 탭 (P-1b AC12). 같은 프로젝트·수준의 이전 분석(기준)과 비교한 결과를 1회 불러온다.
// 새·바뀐 파일을 누르면 파일 탭으로, 새 개념 카드를 누르면 카드 상세(/concepts/{id})로 간다. 지워진 파일은 접어 둔다.
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { FileCode, Link2 } from 'lucide-vue-next'
import { fetchAnalysisChanges } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import FilePath from '@/components/analysis/FilePath.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
})

const emit = defineEmits(['select-file'])

const result = ref(null)
const loading = ref(true)
const loadError = ref('')

const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const value = await fetchAnalysisChanges(props.analysisId, { signal: request.signal })
    if (!request.isCurrent()) return
    result.value = value
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(() => props.analysisId, load, { immediate: true })

const summary = computed(() => result.value?.summary)
const base = computed(() => result.value?.base ?? null)
// "v2와"·"v3과": 끝자리를 읽은 소리(이·사·오·구)에 받침이 없으면 "와". 0으로 끝나면 십·백처럼 받침이 있다
const baseWithJosa = computed(() => {
  const n = base.value?.versionNumber
  return `v${n}${[2, 4, 5, 9].includes(n % 10) ? '와' : '과'}`
})
// 지워진 경로는 200개까지만 오므로 나머지 수를 따로 보인다
const hiddenRemoved = computed(() =>
  result.value?.removedPathsTruncated
    ? summary.value.removed - result.value.removedPaths.length
    : 0,
)
const nothingChanged = computed(
  () => result.value?.files.length === 0 && summary.value?.removed === 0,
)
</script>

<template>
  <AsyncState :loading="loading" :error="loadError" @retry="load">
    <EmptyState
      v-if="result && !base"
      data-message="no-base"
      message="비교할 이전 분석이 없어요. 같은 수준으로 다시 분석하면 바뀐 부분을 볼 수 있어요."
    />
    <div v-else-if="result" class="flex min-w-0 flex-col gap-6">
      <p class="flex flex-wrap items-center gap-x-2 gap-y-1 text-sm" data-summary>
        <span class="font-semibold text-text">{{ baseWithJosa }} 비교</span>
        <span class="text-text-muted">· 새 파일 {{ summary.added }}</span>
        <span class="text-text-muted">· 바뀐 파일 {{ summary.modified }}</span>
        <span class="text-text-muted">· 지워진 파일 {{ summary.removed }}</span>
        <span class="text-text-muted">· 설명 {{ summary.reusedExplanations }}개 이어받음</span>
        <RouterLink
          v-if="base.analysisId"
          :to="`/analyses/${base.analysisId}`"
          class="text-primary"
          data-link="base"
        >
          v{{ base.versionNumber }} 분석 보기
        </RouterLink>
      </p>

      <EmptyState
        v-if="nothingChanged"
        data-message="unchanged"
        :message="`${baseWithJosa} 내용이 같아요. 설명 ${summary.reusedExplanations}개를 모두 이어받았어요.`"
      />

      <section v-if="result.files.length > 0" aria-labelledby="changes-files" class="min-w-0">
        <h3 id="changes-files" class="mb-3 flex items-center gap-2 text-base">
          <FileCode class="size-4 text-text-muted" aria-hidden="true" />
          새 파일·바뀐 파일
        </h3>
        <ul class="flex list-none flex-col gap-2 ps-0">
          <li
            v-for="file in result.files"
            :key="file.fileId"
            class="flex min-w-0 flex-col gap-1 rounded-md border border-border p-3"
            data-changed-file
          >
            <div class="flex min-w-0 flex-wrap items-center gap-2">
              <BaseBadge :tone="file.change === 'ADDED' ? 'success' : 'warning'">
                {{ file.change === 'ADDED' ? '새 파일' : '바뀜' }}
              </BaseBadge>
              <button
                v-if="file.selected"
                type="button"
                class="min-w-0 text-start text-sm text-primary wrap-anywhere hover:underline"
                data-action="open-file"
                @click="emit('select-file', file.fileId)"
              >
                <FilePath :path="file.path" />
              </button>
              <template v-else>
                <span class="min-w-0 text-sm text-text wrap-anywhere"
                  ><FilePath :path="file.path"
                /></span>
                <BaseBadge tone="neutral" data-badge="unselected">설명 대상 아님</BaseBadge>
              </template>
            </div>
            <p v-if="file.role" class="text-sm text-text-muted">{{ file.role }}</p>
          </li>
        </ul>
      </section>

      <section aria-labelledby="changes-concepts" class="min-w-0">
        <h3 id="changes-concepts" class="mb-3 flex items-center gap-2 text-base">
          <!-- 반짝이 아이콘 대신 연결 (WP-12a AC21 금지 목록) -->
          <Link2 class="size-4 text-text-muted" aria-hidden="true" />
          이번 버전에서 새로 연결된 개념
        </h3>
        <p
          v-if="result.newConcepts.length === 0"
          class="text-sm text-text-muted"
          data-message="no-new-concepts"
        >
          새로 연결된 개념이 없어요.
        </p>
        <ul v-else class="grid list-none gap-3 ps-0 sm:grid-cols-2">
          <li
            v-for="concept in result.newConcepts"
            :key="concept.conceptId"
            class="flex min-w-0 flex-col gap-1 rounded-md border border-border p-3"
            data-new-concept
          >
            <div class="flex flex-wrap items-center gap-2">
              <RouterLink
                :to="`/concepts/${concept.conceptId}`"
                class="font-semibold text-primary wrap-anywhere"
              >
                {{ concept.name }}
              </RouterLink>
              <BaseBadge tone="primary">{{ concept.category }}</BaseBadge>
            </div>
            <p v-if="concept.contextNote" class="text-sm text-text-muted">
              {{ concept.contextNote }}
            </p>
            <button
              v-if="concept.fileId"
              type="button"
              class="self-start text-sm text-primary hover:underline"
              data-action="open-concept-file"
              @click="emit('select-file', concept.fileId)"
            >
              코드 보기<span v-if="concept.lineHint"> · {{ concept.lineHint }}</span>
            </button>
          </li>
        </ul>
      </section>

      <details v-if="summary.removed > 0" class="min-w-0" data-removed>
        <summary class="cursor-pointer text-sm font-semibold text-text">
          지워진 파일 {{ summary.removed }}개
        </summary>
        <ul class="mt-2 flex list-none flex-col gap-1 ps-0 text-sm text-text-muted">
          <li v-for="path in result.removedPaths" :key="path" class="wrap-anywhere">
            <FilePath :path="path" />
          </li>
          <li v-if="hiddenRemoved > 0" data-removed-more>외 {{ hiddenRemoved }}개</li>
        </ul>
      </details>
    </div>
  </AsyncState>
</template>
