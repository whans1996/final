<script setup>
// SC-21 관리자 챌린지 표 (F-24 AC11). 640px 미만에서는 같은 마크업을 클래스로 카드형 행으로 바꾼다 (각 칸 앞에 data-label을 보인다).
// 삭제는 확인 대화상자를 목록 화면이 띄우므로 delete 이벤트로 올린다.
// NU-1h AC-H3 연출: 삭제 확인 중인 챌린지(pendingId)의 제목에 빨간 펜 가운데 줄(RedPen strike)을 한 번 긋는다.
// 확인창의 제목·경고 문구가 뜻을 말하고, 동작 줄이기면 그은 끝 상태로 바로 보인다. 취소하면 줄이 사라진다.
import RedPen from '@/components/motion/RedPen.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { goalTypeIcon } from '@/components/challenge/goalIcons'
import { goalLabel, periodLabel, statusLabel } from '@/components/challenge/labels'

const STATUS_TONES = { UPCOMING: 'info', ONGOING: 'success', ENDED: 'neutral' }

defineProps({
  /** AdminChallengeSummaryResponse[] */
  items: { type: Array, required: true },
  /** 삭제 확인창이 떠 있는 챌린지 id (없으면 null) */
  pendingId: { type: [Number, String], default: null },
})

const emit = defineEmits(['delete'])
</script>

<template>
  <!-- 640 미만은 행을 카드로 쌓고 칸 이름을 data-label로 앞에 붙인다. 640 이상은 표로 보인다 (F-24 AC11) -->
  <!-- NU-1h AC-H3 시안 표: 640 이상은 둥근 1px 선 상자 + surface-2 머리 줄 -->
  <div class="sm:overflow-x-auto sm:rounded-md sm:bg-surface sm:px-4 sm:py-2">
    <table class="block w-full border-collapse sm:table">
      <thead class="hidden sm:table-header-group">
        <tr>
          <th
            scope="col"
            class="px-3 py-3 text-start text-sm font-semibold whitespace-nowrap text-text-muted"
          >
            이미지
          </th>
          <th
            scope="col"
            class="px-3 py-3 text-start text-sm font-semibold whitespace-nowrap text-text-muted"
          >
            제목
          </th>
          <th
            scope="col"
            class="px-3 py-3 text-start text-sm font-semibold whitespace-nowrap text-text-muted"
          >
            기간
          </th>
          <th
            scope="col"
            class="px-3 py-3 text-start text-sm font-semibold whitespace-nowrap text-text-muted"
          >
            목표
          </th>
          <th
            scope="col"
            class="px-3 py-3 text-start text-sm font-semibold whitespace-nowrap text-text-muted"
          >
            상태
          </th>
          <th
            scope="col"
            class="px-3 py-3 text-sm font-semibold whitespace-nowrap text-text-muted text-end"
          >
            참여자
          </th>
          <th
            scope="col"
            class="px-3 py-3 text-start text-sm font-semibold whitespace-nowrap text-text-muted"
          >
            <span class="sr-only">작업</span>
          </th>
        </tr>
      </thead>
      <tbody class="block sm:table-row-group">
        <tr
          v-for="challenge in items"
          :key="challenge.id"
          :data-challenge-id="challenge.id"
          class="mb-3 block rounded-md bg-surface p-5 sm:mb-0 sm:table-row sm:rounded-none sm:border-0 sm:bg-transparent sm:p-0 sm:shadow-none"
        >
          <td class="block pb-2 sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3">
            <img
              v-if="challenge.imageUrl"
              class="block h-30 w-full rounded-sm object-cover sm:h-10 sm:w-16"
              :src="challenge.imageUrl"
              alt=""
              loading="lazy"
            />
            <span
              v-else
              class="flex h-14 w-full items-center justify-center rounded-sm bg-primary-soft text-primary sm:h-10 sm:w-16"
              :data-thumb="challenge.goalType"
              aria-hidden="true"
              ><component :is="goalTypeIcon(challenge.goalType)" class="size-5"
            /></span>
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:before:content-none text-base font-bold sm:min-w-36"
            data-label="제목"
          >
            <RedPen variant="strike" :play="pendingId === challenge.id" data-role="delete-pen">{{
              challenge.title
            }}</RedPen>
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap sm:before:content-none font-num"
            data-label="기간"
          >
            {{ periodLabel(challenge.startDate, challenge.endDate) }}
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap sm:before:content-none"
            data-label="목표"
          >
            {{ goalLabel(challenge.goalType, challenge.goalValue) }}
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap sm:before:content-none"
            data-label="상태"
          >
            <BaseBadge
              :tone="STATUS_TONES[challenge.status] ?? 'neutral'"
              :data-status="challenge.status"
            >
              {{ statusLabel(challenge.status) }}
            </BaseBadge>
          </td>
          <td
            class="flex justify-between gap-3 py-1 before:text-sm before:font-normal before:text-text-muted before:content-[attr(data-label)] sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:whitespace-nowrap sm:before:content-none sm:text-end font-num"
            data-label="참여자"
          >
            {{ challenge.participantCount }}
          </td>
          <td
            class="flex justify-end gap-2 pt-2 sm:table-cell sm:border-t sm:border-border sm:px-3 sm:py-3 sm:text-end sm:whitespace-nowrap"
          >
            <BaseButton
              variant="secondary"
              :to="{ name: 'admin-challenge-edit', params: { id: challenge.id } }"
              data-action="edit"
            >
              수정
            </BaseButton>
            <!-- secondary 변형의 테두리·글자색과 겹치지 않게 위험 테두리 버튼은 직접 그린다 -->
            <button
              type="button"
              class="min-h-11 press rounded-sm border-0 bg-danger-soft px-5 [--edge:var(--vn-edge)] py-2 inline-flex cursor-pointer items-center justify-center text-sm font-semibold text-danger focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary sm:ms-2"
              data-action="delete"
              @click="emit('delete', challenge)"
            >
              삭제
            </button>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
