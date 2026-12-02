<script setup>
// SC-29 팀 프로젝트 (T-1a AC13·AC14). 팀원은 각자 이 저장소를 자기 수준으로 분석하고(요청 화면에 주소만 채워 보낸다),
// 담당 폴더를 고른다. 화면은 팀원마다 기준 분석(가장 최근 완료 분석)의 퀴즈 풀이로 레이어별 이해도와
// 내 담당·안 만든 부분 정답을 보여 주고, 레이어마다 내 분석의 그 레이어 파일 설명으로 보낸다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ExternalLink } from 'lucide-vue-next'
import { fetchTeamProject } from '@/api/teams'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseCard from '@/components/common/BaseCard.vue'
import ModuleUnderstandingBars from '@/components/team/ModuleUnderstandingBars.vue'
import NcsUnderstandingBars from '@/components/team/NcsUnderstandingBars.vue'
import OwnershipPicker from '@/components/team/OwnershipPicker.vue'
import TeamProjectMembersTable from '@/components/team/TeamProjectMembersTable.vue'
import { levelLabel, safeSourceLink } from '@/components/project/projectLabels'

const route = useRoute()

const project = ref(null)
const loading = ref(true)
const notFound = ref('') // 'TEAM_016' | 'TEAM_404' | ''
const loadError = ref('')
const picking = ref(false)

const teamId = computed(() => Number(route.params.id))
const projectId = computed(() => Number(route.params.projectId))
const me = computed(
  () => project.value?.members.find((m) => m.userId === project.value.me.userId) ?? null,
)
const myAnalysisId = computed(() => project.value?.me.analysisId ?? null)
const sourceLink = computed(() => safeSourceLink(project.value?.sourceUrl))
const analyzeLink = computed(() => ({
  name: 'analysis-new',
  query: { sourceUrl: project.value?.sourceUrl ?? '' },
}))
const layers = computed(() => project.value?.modules.map((m) => m.layer) ?? [])

function layerLink(layer) {
  if (myAnalysisId.value === null || layer === 'other') return null
  return { path: `/analyses/${myAnalysisId.value}`, query: { tab: 'files', layer } }
}

// 다른 팀 프로젝트로 옮기면 이전 요청을 취소하고 늦게 온 응답은 버린다 (V-4)
const latest = useLatestRequest()

async function load({ quiet = false } = {}) {
  const request = latest.begin()
  if (!quiet) loading.value = true
  notFound.value = ''
  loadError.value = ''
  try {
    const result = await fetchTeamProject(teamId.value, projectId.value, {
      signal: request.signal,
    })
    if (!request.isCurrent()) return
    project.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    project.value = null
    const code = errorCode(error)
    if (code === 'TEAM_016' || code === 'TEAM_404') notFound.value = code
    else loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(
  [teamId, projectId],
  ([t, p]) => {
    if (!Number.isInteger(t) || !Number.isInteger(p)) return
    project.value = null
    picking.value = false
    load()
  },
  { immediate: true },
)

async function onOwnershipSaved() {
  picking.value = false
  await load({ quiet: true })
}
</script>

<template>
  <section class="flex flex-col gap-6 py-8">
    <RouterLink :to="`/teams/${teamId}`" class="text-sm" data-action="back-to-team"
      >← 팀으로</RouterLink
    >

    <div
      v-if="notFound"
      class="flex flex-wrap items-center gap-3 rounded-md border border-border bg-surface px-4 py-6"
      data-message="not-found"
    >
      <template v-if="notFound === 'TEAM_016'">
        <p class="m-0">팀 프로젝트를 찾을 수 없습니다.</p>
        <RouterLink :to="`/teams/${teamId}`">← 팀으로</RouterLink>
      </template>
      <template v-else>
        <p class="m-0">팀을 찾을 수 없습니다.</p>
        <RouterLink to="/teams" data-action="back-to-teams">← 내 팀으로</RouterLink>
      </template>
    </div>

    <AsyncState v-else :loading="loading" :error="loadError" @retry="load()">
      <template v-if="project">
        <header class="flex flex-col gap-2">
          <h1 class="min-w-0 wrap-anywhere">{{ project.name }}</h1>
          <a
            v-if="sourceLink"
            :href="sourceLink"
            target="_blank"
            rel="noopener noreferrer"
            class="inline-flex items-center gap-1 self-start text-sm wrap-anywhere"
            data-action="source"
          >
            {{ sourceLink }}
            <ExternalLink class="size-3.5 shrink-0" aria-hidden="true" />
          </a>
          <p class="m-0 text-sm text-text-muted" data-role="summary">
            {{ project.analyzedMemberCount }}/{{ project.memberCount }}명 분석 ·
            {{ project.solvedMemberCount }}명 퀴즈 풀이
          </p>
        </header>

        <BaseCard data-section="my-status">
          <div class="flex flex-col gap-3">
            <h2 class="text-lg">내 상태</h2>
            <template v-if="me?.analysis">
              <div class="flex flex-wrap items-center gap-2">
                <RouterLink
                  :to="`/analyses/${me.analysis.analysisId}`"
                  data-action="my-analysis"
                  class="font-semibold"
                >
                  내 분석 · {{ levelLabel(me.analysis.level) }}
                  <template v-if="me.analysis.versionNumber !== null">
                    · v{{ me.analysis.versionNumber }}</template
                  >
                </RouterLink>
                <BaseButton
                  v-if="me.hasQuiz"
                  size="sm"
                  :to="`/analyses/${me.analysis.analysisId}/quiz`"
                  data-action="solve-quiz"
                >
                  퀴즈 풀기
                </BaseButton>
                <BaseButton size="sm" variant="secondary" :to="analyzeLink" data-action="reanalyze">
                  다시 분석
                </BaseButton>
              </div>

              <div class="flex flex-col gap-2" data-section="ownership">
                <div class="flex flex-wrap items-center gap-2">
                  <h3 class="m-0 text-base">내 담당 폴더</h3>
                  <BaseButton
                    v-if="!picking"
                    size="sm"
                    variant="ghost"
                    data-action="pick-ownership"
                    @click="picking = true"
                  >
                    담당 폴더 고르기
                  </BaseButton>
                </div>
                <ul
                  v-if="me.ownedPaths.length > 0 && !picking"
                  class="m-0 flex list-none flex-wrap gap-2 ps-0"
                  data-role="owned-paths"
                >
                  <li
                    v-for="path in me.ownedPaths"
                    :key="path"
                    class="rounded-sm bg-code-bg px-2 py-0.5 font-mono text-sm text-code-text wrap-anywhere"
                  >
                    {{ path }}/
                  </li>
                </ul>
                <p
                  v-else-if="!picking"
                  class="m-0 text-sm text-text-muted"
                  data-role="no-owned-paths"
                >
                  담당 폴더를 고르면 내가 만든 부분과 안 만든 부분의 정답률을 나눠 볼 수 있어요.
                </p>
                <OwnershipPicker
                  v-if="picking"
                  :team-id="teamId"
                  :project-id="projectId"
                  :analysis-id="me.analysis.analysisId"
                  :paths="me.ownedPaths"
                  @saved="onOwnershipSaved"
                  @cancel="picking = false"
                />
              </div>
            </template>
            <template v-else>
              <p class="m-0" data-role="not-analyzed">아직 이 저장소를 분석하지 않았어요.</p>
              <p class="m-0 text-sm text-text-muted" data-role="ownership-hint">
                분석을 마친 뒤 담당 폴더를 고를 수 있어요.
              </p>
              <BaseButton class="self-start" :to="analyzeLink" data-action="analyze">
                내 수준으로 분석
              </BaseButton>
            </template>
          </div>
        </BaseCard>

        <section class="flex flex-col gap-3" data-section="layers">
          <h2 class="text-lg">레이어별 이해도</h2>
          <p
            v-if="project.modules.length === 0"
            class="m-0 rounded-md border border-dashed border-border px-4 py-5 text-center text-sm text-text-muted"
            data-role="no-solves"
          >
            아직 퀴즈를 푼 팀원이 없습니다. 각자 분석하고 퀴즈를 풀면 레이어별 이해도가 보입니다.
          </p>
          <template v-else>
            <ModuleUnderstandingBars
              :modules="project.modules"
              weakest-label="가장 약한 레이어"
              :link-for="layerLink"
            />
            <h2 class="mt-2 text-lg">멤버별</h2>
            <TeamProjectMembersTable :layers="layers" :members="project.members" />
          </template>
        </section>

        <section
          v-if="project.ncsUnits?.length > 0"
          class="flex flex-col gap-3"
          data-section="ncs-units"
        >
          <h2 class="text-lg">능력단위별 이해도</h2>
          <NcsUnderstandingBars :units="project.ncsUnits" />
        </section>
      </template>
    </AsyncState>
  </section>
</template>
