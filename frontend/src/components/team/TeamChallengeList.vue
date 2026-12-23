<script setup>
// SC-23 팀 목표 영역 (F-20c AC11). 목록을 직접 불러오고, 팀장의 삭제·공유 해제(부모가 load 호출) 뒤 다시 불러온다.
// 조회가 실패해도 팀 정보·멤버·공유 분석은 그대로 보이게 이 영역 안에서만 에러를 보여 준다.
import { ref, watch } from 'vue'
import { deleteTeamChallenge, fetchTeamChallenges } from '@/api/teams'
import { errorMessage } from '@/api/http'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { challengeStatusLabel, shortDate } from './teamLabels'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { askConfirm } from '@/composables/useConfirmDialog'

const props = defineProps({
  teamId: { type: Number, required: true },
  isOwner: { type: Boolean, default: false },
})

const items = ref(null)
const loadError = ref('')
const busy = ref(false)
const actionError = ref('')

const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loadError.value = ''
  try {
    const result = await fetchTeamChallenges(props.teamId)
    if (request.isCurrent()) items.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    items.value = null
    loadError.value = errorMessage(error)
  }
}

watch(
  () => props.teamId,
  () => {
    items.value = null
    actionError.value = ''
    busy.value = false
    load()
  },
  { immediate: true },
)

// 공유 해제·팀원 내보내기 뒤 부모가 부른다 (그 분석의 목표는 서버가 CASCADE로 지운다, F-20c AC8)
defineExpose({ load })

async function onDelete(item) {
  if (!(await askConfirm('이 팀 목표를 삭제할까요?'))) return
  const teamId = props.teamId
  busy.value = true
  actionError.value = ''
  try {
    await deleteTeamChallenge(teamId, item.challengeId)
    if (teamId === props.teamId) await load()
  } catch (error) {
    if (teamId === props.teamId) actionError.value = errorMessage(error)
  } finally {
    if (teamId === props.teamId) busy.value = false
  }
}
</script>

<template>
  <section class="flex min-w-0 flex-col gap-3 rounded-md bg-surface p-5 sm:p-7">
    <h2 class="m-0 text-lg font-bold">팀 목표</h2>

    <div v-if="loadError" class="flex flex-wrap items-center gap-3">
      <p class="text-danger" role="alert" data-error="team-challenges">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-team-challenges" @click="load">
        다시 시도
      </BaseButton>
    </div>

    <p v-else-if="items === null" class="text-sm text-text-muted">불러오는 중…</p>

    <p
      v-else-if="items.length === 0"
      class="m-0 rounded-[22px] bg-field px-5 py-4 text-text-muted"
      data-role="empty"
    >
      {{
        isOwner
          ? '아직 팀 목표가 없어요. 공유 분석의 이해도 화면에서 목표를 만들 수 있어요.'
          : '아직 팀 목표가 없어요.'
      }}
    </p>

    <ul v-else class="m-0 flex list-none flex-col ps-0">
      <li
        v-for="item in items"
        :key="item.challengeId"
        class="border-t-2 border-border py-3 first:border-t-0"
        :data-team-challenge="item.challengeId"
      >
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div class="flex min-w-0 flex-col gap-1">
            <strong class="wrap-anywhere">
              {{ item.title || item.projectName }} · 정답률 {{ item.targetRate }}% 이상
            </strong>
            <span class="flex flex-wrap items-center gap-2 text-sm text-text-muted">
              {{ shortDate(item.startDate) }} ~ {{ shortDate(item.endDate) }}
              <!-- 진행 중만 primary로 강조한다 (예정·종료는 neutral) -->
              <BaseBadge
                :tone="item.status === 'ONGOING' ? 'primary' : 'neutral'"
                data-role="status"
              >
                {{ challengeStatusLabel(item) }}
              </BaseBadge>
            </span>
            <!-- 목표 길: 이룬 사람만큼 점이 채워진다 (수는 옆 글자가 말한다) -->
            <span
              v-if="item.memberCount > 0"
              class="flex max-w-60 items-center py-1"
              aria-hidden="true"
              data-role="goal-dots"
            >
              <template v-for="n in item.memberCount" :key="n">
                <span
                  v-if="n > 1"
                  class="h-1 min-w-1 flex-1"
                  :class="n <= item.achievedMemberCount ? 'bg-way' : 'bg-rail'"
                /><span
                  class="size-4 shrink-0 rounded-full"
                  :class="n <= item.achievedMemberCount ? 'bg-way' : 'bg-rail'"
                />
              </template>
            </span>
            <span class="flex flex-wrap items-center gap-2 text-sm text-text-muted">
              <span data-role="progress"
                >{{ item.achievedMemberCount }}/{{ item.memberCount }}명 달성</span
              >
              <BaseBadge v-if="item.achieved" tone="primary" data-role="achieved"> 달성 </BaseBadge>
              <BaseBadge v-else-if="item.status === 'ENDED'" tone="danger" data-role="missed">
                미달성
              </BaseBadge>
            </span>
          </div>
          <div class="flex flex-wrap gap-2">
            <BaseButton
              variant="secondary"
              size="sm"
              :to="`/teams/${teamId}/analyses/${item.analysisId}`"
              data-action="challenge-understanding"
            >
              이해도 보기
            </BaseButton>
            <BaseButton
              v-if="isOwner"
              variant="danger-outline"
              size="sm"
              data-action="delete-challenge"
              :disabled="busy"
              @click="onDelete(item)"
            >
              삭제
            </BaseButton>
          </div>
        </div>
      </li>
    </ul>
    <p v-if="actionError" class="text-danger" role="alert" data-error="delete-challenge">
      {{ actionError }}
    </p>
  </section>
</template>
