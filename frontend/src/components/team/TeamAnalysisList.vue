<script setup>
// SC-23 공유 분석 영역 (F-20b AC10·AC11). 목록을 직접 불러오고, 공유(TeamAnalysisPicker)·해제 후 다시 불러온다.
// 목록 조회가 실패해도 팀 정보·멤버(부모)는 그대로 보이게 이 영역 안에서만 에러를 보여 준다.
// 해제에 성공하면 `unshared`를 보낸다 (그 분석의 팀 목표가 함께 지워지므로 부모가 목표 목록을 다시 불러온다, F-20c AC11).
// 내용 공개(WP-10 AC20 K5): contentOpen이면 "분석 보기"(SC-07), 공유한 사람에게는 켜기·끄기 스위치.
import StateIcon from '@/components/common/StateIcon.vue'
import { computed, ref, watch } from 'vue'
import {
  MAX_TEAM_ANALYSES,
  fetchTeamAnalyses,
  unshareTeamAnalysis,
  updateTeamAnalysisOpen,
} from '@/api/teams'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseCard from '@/components/common/BaseCard.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import TeamAnalysisPicker from './TeamAnalysisPicker.vue'
import { formatDate } from './teamLabels'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useAuthStore } from '@/stores/auth'
import { askConfirm } from '@/composables/useConfirmDialog'

const props = defineProps({
  teamId: { type: Number, required: true },
  memberCount: { type: Number, required: true },
})

const emit = defineEmits(['unshared'])

const items = ref(null)
const loadError = ref('')
const busy = ref(false)
const actionError = ref('')
const contentError = ref('')

const auth = useAuthStore()
const isSharer = (item) => item.sharedBy.userId === auth.user?.id

const sharedIds = computed(() => (items.value ?? []).map((a) => a.analysisId))
// 불러오는 중·실패에는 개수를 모르므로 "0/10"으로 오해하지 않게 숫자를 빼고 보여 준다
const countLabel = computed(() =>
  items.value ? `공유 분석 ${items.value.length}/${MAX_TEAM_ANALYSES}` : '공유 분석',
)
const full = computed(() => (items.value?.length ?? 0) >= MAX_TEAM_ANALYSES)

const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loadError.value = ''
  try {
    const result = await fetchTeamAnalyses(props.teamId)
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
    contentError.value = ''
    busy.value = false
    load()
  },
  { immediate: true },
)

// 팀원을 내보낸 뒤처럼 부모가 목록을 다시 불러와야 할 때 쓴다 (내보낸 사람의 공유는 서버가 지운다, F-20b AC8)
defineExpose({ load })

async function onToggleContent(item) {
  const teamId = props.teamId
  busy.value = true
  contentError.value = ''
  try {
    await updateTeamAnalysisOpen(teamId, item.analysisId, !item.contentOpen)
    if (teamId !== props.teamId) return
    await load()
  } catch (error) {
    if (teamId === props.teamId) contentError.value = errorMessage(error)
  } finally {
    if (teamId === props.teamId) busy.value = false
  }
}

async function onUnshare(item) {
  if (
    !(await askConfirm(
      '이 분석의 공유를 해제할까요? 팀원의 풀이 기록은 남고, 이 분석의 팀 목표는 함께 삭제돼요.',
      { confirmLabel: '공유 해제' },
    ))
  )
    return
  const teamId = props.teamId
  busy.value = true
  actionError.value = ''
  try {
    await unshareTeamAnalysis(teamId, item.analysisId)
    if (teamId !== props.teamId) return
    emit('unshared', item.analysisId)
    await load()
  } catch (error) {
    if (teamId === props.teamId) actionError.value = errorMessage(error)
  } finally {
    if (teamId === props.teamId) busy.value = false
  }
}
</script>

<template>
  <section class="flex min-w-0 flex-col gap-3">
    <div class="flex flex-wrap items-start justify-between gap-2">
      <h2 class="text-lg" data-role="shared-count">
        {{ countLabel }}
      </h2>
      <TeamAnalysisPicker
        v-if="items"
        :team-id="teamId"
        :shared-ids="sharedIds"
        :full="full || busy"
        @shared="load"
      />
    </div>

    <div v-if="loadError" class="flex flex-wrap items-center gap-3">
      <p class="text-danger" role="alert" data-error="team-analyses">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-team-analyses" @click="load">
        다시 시도
      </BaseButton>
    </div>

    <p v-else-if="items === null" class="text-sm text-text-muted">불러오는 중…</p>

    <EmptyState
      v-else-if="items.length === 0"
      message="아직 공유한 분석이 없어요. 내 분석을 공유해 팀원과 함께 퀴즈를 풀어 보세요."
    />

    <ul v-else class="m-0 flex list-none flex-col gap-2 ps-0">
      <li v-for="item in items" :key="item.analysisId" :data-team-analysis="item.analysisId">
        <BaseCard>
          <div class="flex flex-wrap items-center justify-between gap-2">
            <div class="flex min-w-0 flex-col gap-1">
              <strong class="wrap-anywhere">{{ item.title || item.projectName }}</strong>
              <span class="text-sm text-text-muted">
                {{ item.sharedBy.nickname }} 님 공유 · {{ formatDate(item.sharedAt) }}
              </span>
              <span class="text-sm text-text-muted">
                {{ item.solvedMemberCount }}/{{ memberCount }}명 풀이 ·
                <template v-if="item.myLastAttempt">
                  내 점수 {{ item.myLastAttempt.score }}/{{ item.myLastAttempt.total }}
                </template>
                <template v-else>아직 풀지 않음</template>
              </span>
            </div>
            <div class="flex flex-wrap gap-2">
              <BaseButton
                size="sm"
                :to="{
                  path: `/analyses/${item.analysisId}/quiz`,
                  query: { team: String(teamId) },
                }"
                data-action="solve"
              >
                퀴즈 풀기
              </BaseButton>
              <BaseButton
                variant="secondary"
                size="sm"
                :to="`/teams/${teamId}/analyses/${item.analysisId}`"
                data-action="understanding"
              >
                이해도 보기
              </BaseButton>
              <BaseButton
                v-if="item.contentOpen"
                variant="secondary"
                size="sm"
                :to="`/analyses/${item.analysisId}`"
                data-action="view-analysis"
              >
                분석 보기
              </BaseButton>
              <button
                v-if="isSharer(item)"
                type="button"
                role="switch"
                :aria-checked="item.contentOpen ? 'true' : 'false'"
                class="inline-flex h-8 items-center gap-2 rounded-sm border border-border bg-surface px-3 text-sm text-text hover:bg-primary-soft disabled:opacity-40"
                data-action="toggle-content-open"
                :disabled="busy"
                @click="onToggleContent(item)"
              >
                <StateIcon :state="item.contentOpen ? 'done' : 'todo'" />
                내용 공개 {{ item.contentOpen ? '켜짐' : '꺼짐' }}
              </button>
              <BaseButton
                v-if="item.canUnshare"
                variant="danger-outline"
                size="sm"
                data-action="unshare"
                :disabled="busy"
                @click="onUnshare(item)"
              >
                공유 해제
              </BaseButton>
            </div>
          </div>
        </BaseCard>
      </li>
    </ul>
    <p v-if="contentError" class="text-danger" role="alert" data-error="content-open">
      {{ contentError }}
    </p>
    <p v-if="actionError" class="text-danger" role="alert" data-error="unshare">
      {{ actionError }}
    </p>
  </section>
</template>
