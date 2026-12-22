<script setup>
// SC-20 관리자 카드 표 (F-13 AC13). 640px 이하에서는 같은 마크업을 CSS로 카드형 행으로 바꾼다 (각 칸 앞에 data-label을 보인다).
import { formatDate } from '@/utils/dateFormat'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { categoryLabel, difficultyLabel, sourceLabel, statusLabel } from './labels'

const STATUS_TONES = { DRAFT: 'warning', PUBLISHED: 'success', HIDDEN: 'neutral' }

defineProps({
  /** AdminConceptSummaryResponse[] */
  items: { type: Array, required: true },
})

const date = (iso) => formatDate(iso)
</script>

<template>
  <!-- 640 미만은 행을 카드로 쌓고 칸 이름을 data-label로 앞에 붙인다. 640 이상은 표로 보인다 (F-13 AC13) -->
  <!-- 칸이 많아 좁은 데스크톱에서 넘치면 표 상자 안에서만 가로로 스크롤한다 (CD-1b AC6) -->
  <!-- NU-1h AC-H3 시안 표: 640 이상은 둥근 1px 선 상자 + surface-2 머리 줄 -->
  <div class="sm:overflow-x-auto sm:rounded-md sm:border sm:border-border sm:bg-surface">
    <table class="block w-full border-collapse sm:table">
      <thead class="hidden sm:table-header-group sm:bg-surface-2">
        <tr>
          <th
            scope="col"
            class="px-3 py-2.5 text-start text-xs font-semibold whitespace-nowrap text-text-muted"
          >
            이름
          </th>
          <th
            scope="col"
            class="px-3 py-2.5 text-start text-xs font-semibold whitespace-nowrap text-text-muted"
          >
            카테고리
          </th>
          <th
            scope="col"
            class="px-3 py-2.5 text-start text-xs font-semibold whitespace-nowrap text-text-muted"
          >
            난이도
          </th>
          <th
            scope="col"
            class="px-3 py-2.5 text-start text-xs font-semibold whitespace-nowrap text-text-muted"
          >
            출처
          </th>
          <th
            scope="col"
            class="px-3 py-2.5 text-start text-xs font-semibold whitespace-nowrap text-text-muted"
          >
            상태
          </th>
          <th
            scope="col"
            class="px-3 py-2.5 text-xs font-semibold whitespace-nowrap text-text-muted text-end"
          >
            저장
          </th>
          <th
            scope="col"
            class="px-3 py-2.5 text-xs font-semibold whitespace-nowrap text-text-muted text-end"
          >
            평점
          </th>
          <th
            scope="col"
            class="px-3 py-2.5 text-start text-xs font-semibold whitespace-nowrap text-text-muted"
          >
            수정일
          </th>
          <th
            scope="col"
            class="px-3 py-2.5 text-start text-xs font-semibold whitespace-nowrap text-text-muted"
          >
            <span class="sr-only">작업</span>
          </th>
        </tr>
      </thead>
      <tbody class="block sm:table-row-group">
        <tr
          v-for="concept in items"
          :key="concept.id"
          :data-concept-id="concept.id"
          class="mb-3 block rounded-sm border border-border bg-surface p-3 sm:mb-0 sm:table-row sm:rounded-none sm:border-0 sm:bg-transparent sm:p-0"
        >
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:before:content-none text-base font-bold"
            data-label="이름"
          >
            {{ concept.name }}
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap sm:before:content-none"
            data-label="카테고리"
          >
            {{ categoryLabel(concept.category) }}
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap sm:before:content-none"
            data-label="난이도"
          >
            {{ difficultyLabel(concept.difficulty) }}
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap sm:before:content-none"
            data-label="출처"
          >
            {{ sourceLabel(concept.source) }}
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap sm:before:content-none"
            data-label="상태"
          >
            <BaseBadge
              :tone="STATUS_TONES[concept.status] ?? 'neutral'"
              :data-status="concept.status"
            >
              {{ statusLabel(concept.status) }}
            </BaseBadge>
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap sm:before:content-none sm:text-end font-num"
            data-label="저장"
          >
            {{ concept.wishCount }}
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap sm:before:content-none sm:text-end font-num"
            data-label="평점"
          >
            {{ concept.avgRating.toFixed(1) }}
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap sm:before:content-none font-num"
            data-label="수정일"
          >
            {{ date(concept.updatedAt) }}
          </td>
          <td
            class="flex justify-end pt-2 sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap"
          >
            <BaseButton
              size="sm"
              :variant="concept.status === 'DRAFT' ? 'primary' : 'secondary'"
              :to="{ name: 'admin-concept-edit', params: { id: concept.id } }"
              data-action="edit"
            >
              {{ concept.status === 'DRAFT' ? '검수' : '수정' }}
            </BaseButton>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
