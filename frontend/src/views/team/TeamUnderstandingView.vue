<script setup>
// SC-24 팀 이해도 (F-20b AC12). 팀에 공유된 분석 하나의 모듈별 정답률과 멤버 × 모듈 표.
// 멤버마다 가장 최근 풀이만 센다 (서버가 계산). 404는 TEAM_404(팀)·TEAM_006(공유 분석)을 나눠 안내한다.
// 이해도 위에 팀 목표 영역(F-20c AC12)이 있다. 목표는 따로 불러오고, 실패해도 이해도는 그대로 보인다.
// 팀장 여부는 이해도 응답의 멤버 역할과 로그인 회원 id로 판단한다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { createTeamChallenge, fetchTeamChallenges, fetchTeamUnderstanding } from '@/api/teams'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import ModuleUnderstandingBars from '@/components/team/ModuleUnderstandingBars.vue'
import { TOTALS_HIDDEN_NOTE } from '@/components/team/teamLabels'
import MemberUnderstandingTable from '@/components/team/MemberUnderstandingTable.vue'
import TeamChallengeProgress from '@/components/team/TeamChallengeProgress.vue'
import TeamChallengeForm from '@/components/team/TeamChallengeForm.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import BackLink from '@/components/common/BackLink.vue'

const route = useRoute()
const auth = useAuthStore()
const teamId = computed(() => Number(route.params.id))
const analysisId = computed(() => Number(route.params.analysisId))

const data = ref(null)
const loading = ref(true)
/** 'team' | 'analysis' | null */
const notFound = ref(null)
const loadError = ref('')

const challenges = ref(null)
const challengeError = ref('')
const creating = ref(false)
const formFieldErrors = ref({})
const formError = ref('')

const isOwner = computed(
  () =>
    !!data.value &&
    data.value.members.some((m) => m.role === 'OWNER' && m.userId === auth.user?.id),
)
// 예정·진행 중 목표가 있으면 그것을, 없으면 가장 최근 종료 목표 (서버가 진행 중 → 예정 → 종료(최근 먼저) 순으로 준다)
const openChallenge = computed(
  () => (challenges.value ?? []).find((c) => c.status !== 'ENDED') ?? null,
)
const shownChallenge = computed(
  () => openChallenge.value ?? (challenges.value ?? []).find((c) => c.status === 'ENDED') ?? null,
)
const showForm = computed(() => isOwner.value && challenges.value !== null && !openChallenge.value)

const latest = useLatestRequest()
const latestChallenges = useLatestRequest()
// 경로(팀·분석)가 바뀔 때마다 올린다. 목록 다시 불러오기와 상관없이 만들기 요청의 결과를 버릴지 정한다
let routeVersion = 0

async function load() {
  const request = latest.begin()
  loading.value = true
  notFound.value = null
  loadError.value = ''
  try {
    const result = await fetchTeamUnderstanding(teamId.value, analysisId.value)
    if (request.isCurrent()) data.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    data.value = null
    const code = errorCode(error)
    if (code === 'TEAM_404') notFound.value = 'team'
    else if (code === 'TEAM_006') notFound.value = 'analysis'
    else loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

async function loadChallenges() {
  const request = latestChallenges.begin()
  challengeError.value = ''
  try {
    const result = await fetchTeamChallenges(teamId.value, { analysisId: analysisId.value })
    if (request.isCurrent()) challenges.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    challenges.value = null
    challengeError.value = errorMessage(error)
  }
}

async function onCreate(body) {
  const request = routeVersion
  creating.value = true
  formFieldErrors.value = {}
  formError.value = ''
  try {
    await createTeamChallenge(teamId.value, { analysisId: analysisId.value, ...body })
    if (request === routeVersion) await loadChallenges()
  } catch (error) {
    if (request !== routeVersion) return
    const details = errorCode(error) === 'COMMON_400' ? errorDetails(error) : null
    if (details && Object.keys(details).length > 0) formFieldErrors.value = details
    else formError.value = errorMessage(error)
  } finally {
    if (request === routeVersion) creating.value = false
  }
}

watch(
  [teamId, analysisId],
  () => {
    if (route.name !== 'team-understanding') return
    routeVersion++
    challenges.value = null
    creating.value = false
    formFieldErrors.value = {}
    formError.value = ''
    load()
    loadChallenges()
  },
  { immediate: true },
)
</script>

<template>
  <article class="flex min-w-0 flex-col gap-4 pt-4 pb-8 sm:gap-5 sm:pt-5">
    <BackLink v-if="notFound !== 'team'" :to="`/teams/${teamId}`" data-action="back-to-team"
      >팀으로</BackLink
    >

    <p v-if="loading" class="text-text-muted">불러오는 중…</p>

    <div v-else-if="notFound === 'team'" class="flex flex-wrap items-center gap-3">
      <p>팀을 찾을 수 없어요.</p>
      <RouterLink to="/teams" data-action="back-to-teams">← 내 팀으로</RouterLink>
    </div>

    <div v-else-if="notFound === 'analysis'" class="flex flex-wrap items-center gap-3">
      <p>팀에 공유된 분석을 찾을 수 없어요.</p>
    </div>

    <div v-else-if="loadError" class="flex flex-wrap items-center gap-3">
      <p class="text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" data-action="retry" @click="load">다시 시도</BaseButton>
    </div>

    <template v-else-if="data">
      <header class="flex flex-wrap items-center gap-x-5 gap-y-3">
        <div class="min-w-0 flex-[1_1_16rem]">
          <h1 class="m-0 text-xl font-black sm:text-2xl wrap-anywhere">
            {{ data.title || data.projectName }}
          </h1>
          <p class="m-0 mt-1 text-text-muted">{{ data.sharedBy.nickname }} 님 공유</p>
          <p class="m-0 text-text-muted">
            {{ data.solvedMemberCount }}/{{ data.memberCount }}명 풀이 · 객관식
            {{ data.questionCount }}문항
          </p>
        </div>
        <BaseButton
          :to="{ path: `/analyses/${data.analysisId}/quiz`, query: { team: String(teamId) } }"
          data-action="solve"
        >
          퀴즈 풀기
        </BaseButton>
      </header>

      <section
        class="flex min-w-0 flex-col gap-3 rounded-md bg-surface p-5 sm:p-7"
        data-section="team-challenge"
      >
        <h2 class="m-0 text-lg font-bold">팀 목표</h2>
        <div v-if="challengeError" class="flex flex-wrap items-center gap-3">
          <p class="text-danger" role="alert" data-error="team-challenge">{{ challengeError }}</p>
          <BaseButton
            variant="secondary"
            data-action="retry-team-challenge"
            @click="loadChallenges"
          >
            다시 시도
          </BaseButton>
        </div>
        <p v-else-if="challenges === null" class="text-text-muted">불러오는 중…</p>
        <template v-else>
          <TeamChallengeProgress v-if="shownChallenge" :challenge="shownChallenge" />
          <p v-else class="text-text-muted" data-role="no-challenge">이 분석에 팀 목표가 없어요.</p>
          <TeamChallengeForm
            v-if="showForm"
            :busy="creating"
            :field-errors="formFieldErrors"
            :form-error="formError"
            @submit="onCreate"
          />
        </template>
      </section>

      <section class="min-w-0 rounded-md bg-surface p-5 sm:p-7">
        <h2 class="mt-0 mb-3 text-lg font-bold">모듈별 이해도</h2>
        <p v-if="data.totalsHidden" class="mb-3 text-sm text-text-muted" data-role="totals-hidden">
          {{ TOTALS_HIDDEN_NOTE }}
        </p>
        <ModuleUnderstandingBars :modules="data.modules" :totals-hidden="data.totalsHidden" />
      </section>

      <section class="min-w-0 rounded-md bg-surface p-5 sm:p-7">
        <h2 class="mt-0 mb-3 text-lg font-bold">멤버별</h2>
        <!-- 합계(solvedMemberCount)는 HIDDEN을 빼므로, HIDDEN인 본인만 풀었으면 0이어도 본인 행은 보인다 (WP-1 AC13) -->
        <p
          v-if="data.solvedMemberCount === 0 && data.members.every((m) => !m.lastAttempt)"
          class="text-text-muted"
        >
          아직 이 분석의 퀴즈를 푼 팀원이 없어요.
        </p>
        <MemberUnderstandingTable
          v-else
          :modules="data.modules"
          :members="data.members"
          :me-id="auth.user?.id ?? null"
        />
      </section>
    </template>
  </article>
</template>
