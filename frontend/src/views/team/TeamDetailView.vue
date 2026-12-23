<script setup>
// SC-23 팀 상세 (F-20a AC14·AC15). 멤버만 볼 수 있다 (남의 팀·없는 팀은 404).
// 멤버 아래에 팀 프로젝트 영역(T-1a AC12, TeamProjectList), 팀 목표 영역(F-20c AC11, TeamChallengeList),
// 공유 분석 영역(F-20b AC10·AC11, TeamAnalysisList) 순서로 있다.
// 팀장: 초대 코드 상자(만료 표시, WP-3 AC26), 수정, 팀 삭제, 팀원 내보내기·팀장 넘기기, 팀 떠나기(WP-3 AC16).
// 팀원: 팀 떠나기. 파괴적 동작은 공통 확인 창(ConfirmDialog)으로 확인한다 (WP-10 AC16, #395).
// 멤버 아래에 "내 공개 범위"(퀴즈 결과 자세히·합계만·숨김)를 고른다 (WP-1 AC14, TeamShareLevelPicker).
// 제목 아래 주황 띠에 이번 주 팀 요약과 팀 현황(SC-41) 링크 (WP-10 AC13, UX-17 시안 Team). 요약 요청이 실패하면 안내 문장으로 바뀐다.
// 왼쪽은 사람과 코드(멤버·초대 코드·팀 프로젝트), 오른쪽은 함께 하는 일(내 공개 범위·팀 목표·공유 분석).
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowRight } from 'lucide-vue-next'
import {
  deleteTeam,
  fetchTeam,
  fetchTeamStatus,
  leaveTeam,
  regenerateInviteCode,
  removeTeamMember,
  transferOwner,
  updateTeam,
} from '@/api/teams'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import InviteCodeBox from '@/components/team/InviteCodeBox.vue'
import TeamForm from '@/components/team/TeamForm.vue'
import TeamMemberList from '@/components/team/TeamMemberList.vue'
import TeamAnalysisList from '@/components/team/TeamAnalysisList.vue'
import TeamChallengeList from '@/components/team/TeamChallengeList.vue'
import TeamProjectList from '@/components/team/TeamProjectList.vue'
import TeamShareLevelPicker from '@/components/team/TeamShareLevelPicker.vue'
import BackLink from '@/components/common/BackLink.vue'

const route = useRoute()
const router = useRouter()

const team = ref(null)
const loading = ref(true)
const notFound = ref(false)
const loadError = ref('')
const actionError = ref('')
const busy = ref(false)

const editing = ref(false)
const editFieldErrors = ref({})
const editError = ref('')

// 열린 확인 창 { title, message, confirmLabel, danger, action }. 없으면 null (WP-10 AC16)
const dialog = ref(null)
// 이번 주 팀 요약 (WP-10 AC13). 실패하면 null로 두고 줄을 숨긴다
const weekSummary = ref(null)
const summaryRequest = useLatestRequest()

const analysisList = ref(null)
const challengeList = ref(null)

const isOwner = computed(() => team.value?.myRole === 'OWNER')

// 다른 팀으로 옮기면 이전 조회를 취소하고 늦게 온 응답은 버린다 (V-4, #250)
const latest = useLatestRequest()
// 화면이 보여 주는 팀이 바뀔 때마다 올린다. 같은 컴포넌트가 다른 팀(/teams/:id)에 재사용되므로
// 변경 동작은 시작할 때의 세대를 잡아 두고, 응답이 왔을 때 세대가 바뀌었으면 결과를 버린다 (#84).
let generation = 0

/** 지금 화면의 팀에 대한 동작인지 확인하는 함수를 돌려준다. */
function currentTeamGuard() {
  const started = generation
  return () => started === generation
}

async function load(id = Number(route.params.id), { quiet = false } = {}) {
  const request = latest.begin()
  if (!quiet) loading.value = true
  notFound.value = false
  loadError.value = ''
  try {
    const result = await fetchTeam(id)
    if (!request.isCurrent()) return
    team.value = result
    loadSummary(id)
  } catch (error) {
    if (!request.isCurrent()) return
    team.value = null
    if (errorCode(error) === 'TEAM_404') notFound.value = true
    else loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

async function loadSummary(id) {
  const request = summaryRequest.begin()
  try {
    const status = await fetchTeamStatus(id, { signal: request.signal })
    if (request.isCurrent()) weekSummary.value = status.summary
  } catch {
    if (request.isCurrent()) weekSummary.value = null
  }
}

const summaryLine = computed(() => {
  const s = weekSummary.value
  if (!s) return ''
  if (s.totalsHidden) return '이번 주 팀 합계는 인원이 적어 숨겼어요'
  const rate = s.reviewDoneRate == null ? '-' : `${s.reviewDoneRate}%`
  return `이번 주 팀 퀴즈 ${s.quizCount}개 · 복습 완료율 ${rate}`
})

watch(
  () => route.params.id,
  (id) => {
    if (route.name !== 'team-detail') return
    generation++
    busy.value = false
    editing.value = false
    dialog.value = null
    weekSummary.value = null
    actionError.value = ''
    load(Number(id))
  },
  { immediate: true },
)

// 다른 화면으로 떠난 뒤 늦게 끝난 삭제·탈퇴가 사용자를 /teams로 끌고 가지 않게 한다
onBeforeUnmount(() => {
  generation++
})

/**
 * 확인 창을 연다. 확인하면 동작을 실행하고, 실패하면 서버 메시지를 보여 준다. 취소하면 아무 요청도 보내지 않는다.
 * `action(teamId, isCurrent)`은 응답 뒤 화면을 바꾸기 전에 `isCurrent()`를 확인한다.
 */
function confirmed(title, message, action, { confirmLabel = '확인', danger = true } = {}) {
  dialog.value = { title, message, confirmLabel, danger, action }
}

async function onDialogConfirm() {
  const current = dialog.value
  if (!current || busy.value) return
  const isCurrent = currentTeamGuard()
  busy.value = true
  actionError.value = ''
  try {
    await current.action(team.value.id, isCurrent)
  } catch (error) {
    if (isCurrent()) actionError.value = errorMessage(error)
  } finally {
    if (isCurrent()) {
      busy.value = false
      dialog.value = null
    }
  }
}

function onRegenerate() {
  const message = '이전 코드로는 더 가입할 수 없어요.'
  return confirmed(
    '초대 코드 다시 만들기',
    message,
    async (teamId, isCurrent) => {
      const { inviteCode, inviteCodeExpiresAt } = await regenerateInviteCode(teamId)
      if (isCurrent()) team.value = { ...team.value, inviteCode, inviteCodeExpiresAt }
    },
    { confirmLabel: '다시 만들기', danger: false },
  )
}

function onRemove(member) {
  const message = `${member.nickname} 님을 팀에서 내보낼까요?`
  return confirmed(
    '팀원 내보내기',
    message,
    async (teamId, isCurrent) => {
      await removeTeamMember(teamId, member.userId)
      if (!isCurrent()) return
      // 내보낸 사람의 공유와 그 분석의 팀 목표는 서버가 지운다 (F-20b AC8, F-20c AC8)
      await Promise.all([
        load(teamId, { quiet: true }),
        analysisList.value?.load(),
        challengeList.value?.load(),
      ])
    },
    { confirmLabel: '내보내기' },
  )
}

function onDelete() {
  const message =
    '팀을 삭제하면 멤버, 팀에 공유한 분석 연결, 팀 목표, 팀 프로젝트와 담당 폴더가 모두 삭제돼요.' +
    ' 각자의 분석과 풀이 기록은 남아요.'
  return confirmed(
    '팀 삭제',
    message,
    async (teamId, isCurrent) => {
      await deleteTeam(teamId)
      if (isCurrent()) await router.push('/teams')
    },
    { confirmLabel: '삭제' },
  )
}

function onTransfer(member) {
  const message = `${member.nickname}님이 팀장이 돼요. 나는 팀원으로 남아요.`
  return confirmed(
    '팀장 넘기기',
    message,
    async (teamId, isCurrent) => {
      await transferOwner(teamId, member.userId)
      if (isCurrent()) await load(teamId, { quiet: true })
    },
    { confirmLabel: '넘기기' },
  )
}

/** 팀장이 떠날 때 확인 문구. 다음 팀장은 서버가 정한 nextOwnerId(가장 먼저 가입한 팀원, WP-3 AC13) */
const ownerLeaveMessage = computed(() => {
  const next = team.value?.members?.find((m) => m.userId === team.value.nextOwnerId)
  return next
    ? `팀을 떠나면 ${next.nickname}님이 팀장이 돼요.`
    : '팀원이 없어 팀을 떠나면 팀이 삭제돼요.'
})

function onLeave() {
  const message = isOwner.value ? ownerLeaveMessage.value : '팀에서 탈퇴할까요?'
  return confirmed(
    '팀 떠나기',
    message,
    async (teamId, isCurrent) => {
      await leaveTeam(teamId)
      if (isCurrent()) await router.push('/teams')
    },
    { confirmLabel: '떠나기' },
  )
}

function startEdit() {
  editFieldErrors.value = {}
  editError.value = ''
  actionError.value = ''
  editing.value = true
}

async function onSave(body) {
  const isCurrent = currentTeamGuard()
  busy.value = true
  editFieldErrors.value = {}
  editError.value = ''
  try {
    const updated = await updateTeam(team.value.id, body)
    if (!isCurrent()) return
    team.value = updated
    editing.value = false
  } catch (error) {
    if (!isCurrent()) return
    const details = errorCode(error) === 'COMMON_400' ? errorDetails(error) : null
    if (details && Object.keys(details).length > 0) editFieldErrors.value = details
    else editError.value = errorMessage(error)
  } finally {
    if (isCurrent()) busy.value = false
  }
}
</script>

<template>
  <article class="flex min-w-0 flex-col gap-4 pt-4 pb-8 sm:gap-5 sm:pt-5">
    <BackLink class="-mb-3" to="/teams" data-action="back-to-list">내 팀</BackLink>

    <div v-if="notFound" class="flex flex-wrap items-center gap-3">
      <p class="m-0">팀을 찾을 수 없어요.</p>
      <RouterLink to="/teams" data-action="back-to-teams">← 내 팀으로</RouterLink>
    </div>

    <p v-else-if="loading" class="m-0 text-text-muted">불러오는 중…</p>

    <div v-else-if="loadError" class="flex flex-wrap items-center gap-3">
      <p class="m-0 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry" @click="load()">
        다시 시도
      </BaseButton>
    </div>

    <template v-else-if="team">
      <TeamForm
        v-if="editing"
        class="rounded-md bg-surface p-5 sm:p-7"
        data-form="edit"
        submit-label="저장"
        cancelable
        :initial="team"
        :busy="busy"
        :field-errors="editFieldErrors"
        :form-error="editError"
        @submit="onSave"
        @cancel="editing = false"
      />
      <header v-else class="flex flex-wrap items-center gap-x-5 gap-y-3">
        <div class="min-w-0 flex-[1_1_16rem]">
          <h1 class="m-0 text-xl font-black wrap-anywhere sm:text-2xl">{{ team.name }}</h1>
          <p
            v-if="team.description"
            class="mt-1 mb-0 whitespace-pre-wrap wrap-anywhere"
            data-role="description"
          >
            {{ team.description }}
          </p>
        </div>
        <BaseButton
          v-if="isOwner"
          variant="secondary"
          data-action="edit"
          :disabled="busy"
          @click="startEdit"
        >
          수정
        </BaseButton>
      </header>

      <!-- 지금 할 일 하나: 이번 주 팀이 어디까지 왔는지 보고 현황으로 -->
      <section
        class="flex flex-wrap items-center gap-x-5 gap-y-3 rounded-md bg-way p-5 text-on-way sm:px-7"
        aria-label="이번 주 팀"
        :data-role="summaryLine ? 'week-summary' : undefined"
      >
        <p class="m-0 min-w-0 flex-[1_1_15rem] text-lg font-bold">
          {{ summaryLine || '팀이 어느 폴더까지 설명할 수 있는지 봐요' }}
        </p>
        <RouterLink
          :to="`/teams/${team.id}/status`"
          class="inline-flex min-h-13 items-center gap-2 rounded-full bg-night px-6 font-bold text-night-text no-underline hover:bg-night-2 focus-visible:outline-3 focus-visible:outline-offset-3 focus-visible:outline-primary"
          data-action="open-status"
        >
          팀 현황 보기<ArrowRight class="size-5" stroke-width="3" aria-hidden="true" />
        </RouterLink>
      </section>

      <div class="grid gap-4 sm:gap-5 lg:grid-cols-[minmax(0,1.2fr)_minmax(0,1fr)] lg:items-start">
        <div class="flex min-w-0 flex-col gap-4 sm:gap-5">
          <section class="flex min-w-0 flex-col gap-2 rounded-md bg-surface p-5 sm:p-7">
            <h2 class="m-0 text-lg font-bold" data-role="member-count">
              멤버 {{ team.memberCount }}/{{ team.maxMembers }}
            </h2>
            <TeamMemberList
              :members="team.members"
              :can-manage="isOwner"
              :busy="busy"
              @remove="onRemove"
              @transfer="onTransfer"
            />
            <InviteCodeBox
              v-if="isOwner && team.inviteCode"
              class="mt-2"
              :code="team.inviteCode"
              :expires-at="team.inviteCodeExpiresAt ?? null"
              :busy="busy"
              @regenerate="onRegenerate"
            />
          </section>

          <TeamProjectList :team-id="team.id" :is-owner="isOwner" />
        </div>

        <div class="flex min-w-0 flex-col gap-4 sm:gap-5">
          <TeamShareLevelPicker
            :key="team.id"
            :team-id="team.id"
            :level="team.myShareLevel ?? 'SUMMARY'"
            @saved="team = { ...team, myShareLevel: $event }"
          />

          <TeamChallengeList ref="challengeList" :team-id="team.id" :is-owner="isOwner" />

          <TeamAnalysisList
            ref="analysisList"
            :team-id="team.id"
            :member-count="team.memberCount"
            @unshared="challengeList?.load()"
          />
        </div>
      </div>

      <div class="flex flex-wrap justify-end gap-2">
        <BaseButton
          v-if="isOwner"
          variant="danger-outline"
          size="sm"
          data-action="delete-team"
          :disabled="busy"
          @click="onDelete"
        >
          팀 삭제
        </BaseButton>
        <BaseButton
          variant="danger-outline"
          size="sm"
          data-action="leave"
          :disabled="busy"
          @click="onLeave"
        >
          팀 떠나기
        </BaseButton>
      </div>
      <p v-if="actionError" class="m-0 text-danger" role="alert" data-error="action">
        {{ actionError }}
      </p>

      <ConfirmDialog
        :open="dialog != null"
        :title="dialog?.title ?? ''"
        :message="dialog?.message ?? ''"
        :confirm-label="dialog?.confirmLabel ?? '확인'"
        :danger="dialog?.danger ?? false"
        :loading="busy"
        data-dialog="team-confirm"
        @confirm="onDialogConfirm"
        @cancel="dialog = null"
      />
    </template>
  </article>
</template>
