<script setup>
// SC-07 "개요" 탭 (F-06 AC13): 요약, 기술 스택, 레이어별 역할, 읽는 순서, API 목록.
// 읽는 순서·API의 파일 링크는 같은 화면의 쿼리(?tab=files&file=id)로 이동해 파일 탭에서 그 파일을 고른다.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { layerLabel, sortByLayer } from '@/utils/layers'
import BaseBadge from '@/components/common/BaseBadge.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import MethodBadge from '@/components/analysis/MethodBadge.vue'

const props = defineProps({
  overview: { type: Object, default: null },
})

const layers = computed(() => sortByLayer(props.overview?.layers ?? []))
const readingOrder = computed(() => props.overview?.readingOrder ?? [])
const apis = computed(() => props.overview?.apis ?? [])

// 표 칸 공통 모양 (예전 th·td 규칙)
const CELL = 'border-b border-border p-2 text-left align-top'

function fileLink(fileId) {
  return { query: { tab: 'files', file: String(fileId) } }
}
</script>

<template>
  <div v-if="!overview" class="flex flex-col gap-6">
    <p class="text-sm text-text-muted">개요가 아직 없습니다.</p>
  </div>

  <div v-else class="flex flex-col gap-6">
    <section data-section="summary">
      <h2 class="mb-2 text-base">프로젝트 요약</h2>
      <p class="whitespace-pre-line">{{ overview.summary }}</p>
    </section>

    <section v-if="overview.techStack?.length" data-section="tech-stack">
      <h2 class="mb-2 text-base">기술 스택</h2>
      <ul class="flex list-none flex-wrap gap-2 ps-0">
        <li v-for="tech in overview.techStack" :key="tech">
          <BaseBadge tone="primary">{{ tech }}</BaseBadge>
        </li>
      </ul>
    </section>

    <section v-if="layers.length" data-section="layers">
      <h2 class="mb-2 text-base">레이어별 역할</h2>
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

    <section v-if="readingOrder.length" data-section="reading-order">
      <h2 class="mb-2 text-base">이 순서로 읽어 보세요</h2>
      <ol class="flex flex-col gap-2 ps-[1.4em]">
        <li v-for="item in readingOrder" :key="item.fileId">
          <RouterLink :to="fileLink(item.fileId)" class="font-mono text-sm wrap-anywhere"
            ><FilePath :path="item.path"
          /></RouterLink>
          <p class="text-sm text-text-muted">{{ item.reason }}</p>
        </li>
      </ol>
    </section>

    <section data-section="apis">
      <h2 class="mb-2 text-base">API 목록</h2>
      <p v-if="!apis.length" class="text-sm text-text-muted">탐지된 API가 없습니다.</p>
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
            <tr v-for="api in apis" :key="`${api.method} ${api.path}`">
              <td :class="CELL">
                <MethodBadge :method="api.method" />
              </td>
              <td :class="CELL" class="font-mono wrap-anywhere">{{ api.path }}</td>
              <td :class="CELL" class="whitespace-nowrap">
                <!-- F-26b AC13: 선별 밖 파일은 상세가 404라 링크를 걸지 않는다. 값이 없는 옛 개요는 선별로 본다 -->
                <span v-if="api.fileSelected === false" class="text-text-muted"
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
      </div>
    </section>
  </div>
</template>
