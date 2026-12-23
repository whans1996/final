<script setup>
// SC-29 팀 프로젝트 (T-1a AC13·AC14). 팀원은 각자 이 저장소를 자기 수준으로 분석하고(요청 화면에 주소만 채워 보낸다),
// 담당 폴더를 고른다. 화면은 팀원마다 기준 분석(가장 최근 완료 분석)의 퀴즈 풀이로 레이어별 이해도와
// 내 담당·안 만든 부분 정답을 보여 주고, 레이어마다 내 분석의 그 레이어 파일 설명으로 보낸다.
// 내 분석은 "내 분석 연결"을 켠 멤버만 팀에 들어간다 (WP-1 V1 AC14). 켤 때는 무엇이 보이는지 확인 창을 거치고, 끌 때는 바로 끊는다.
// 다른 멤버의 공개 수준이 '합계만'·'숨김'이면 표에 점수 대신 "합계만 공개"·"비공개"가 보인다 (TeamProjectMembersTable).
// NU-3 AC21 (02 T3): 맨 위에 설명할 수 있는 팀원이 가장 적은 층 한 줄 + "담당자에게 묻기"(팀 현황 질문 탭, 그 층 폴더 담당자가 있으면
// 받는 사람·폴더를 채움) + "내 분석에서 이 층 보기". 레이어별·멤버별 표와 능력단위별 이해도는 접힌 "전체 표 보기"(details) 안에 둔다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ExternalLink } from 'lucide-vue-next'
import {
  fetchMyRadar,
  fetchTeamHeatmap,
  fetchTeamProject,
  joinTeamProject,
  leaveTeamProject,
  updateShareDetail,
} from '@/api/teams'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import { SWITCH_CLASS } from '@/utils/switchClass'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseCard from '@/components/common/BaseCard.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import ModuleUnderstandingBars from '@/components/team/ModuleUnderstandingBars.vue'
import { TOTALS_HIDDEN_NOTE } from '@/components/team/teamLabels'
import NcsUnderstandingBars from '@/components/team/NcsUnderstandingBars.vue'
import OwnershipPicker from '@/components/team/OwnershipPicker.vue'
import TeamProjectMembersTable from '@/components/team/TeamProjectMembersTable.vue'
import TeamJobDistribution from '@/components/team/TeamJobDistribution.vue'
import TeamHeatmap from '@/components/team/TeamHeatmap.vue'
import MyRadar from '@/components/team/MyRadar.vue'
import TeamAuthorsPanel from '@/components/team/TeamAuthorsPanel.vue'
import { levelLabel, safeSourceLink } from '@/components/project/projectLabels'
import { folderLayer } from '@/components/team/ownershipLayers'
import { layerLabel } from '@/utils/layers'
import BackLink from '@/components/common/BackLink.vue'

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
const participating = computed(() => project.value?.me.participating === true)
const connectOpen = ref(false)
const connecting = ref(false)
const leaving = ref(false)
const participationError = ref('')
const sourceLink = computed(() => safeSourceLink(project.value?.sourceUrl))
const analyzeLink = computed(() => ({
  name: 'analysis-new',
  query: { sourceUrl: project.value?.sourceUrl ?? '' },
}))
// 표 열: 팀 합계 레이어 + 행에만 있는 레이어(HIDDEN인 본인 풀이는 합계에 없다, WP-1 AC13)
const layers = computed(() => {
  if (!project.value) return []
  const result = project.value.modules.map((m) => m.layer)
  for (const member of project.value.members) {
    for (const m of member.modules) if (!result.includes(m.layer)) result.push(m.layer)
  }
  return result
})

// WP-8 AC25 직무 이름 (멤버 행 희망 직무 배지)
const jobNames = computed(() =>
  Object.fromEntries((project.value?.jobs ?? []).map((j) => [j.code, j.name])),
)

function layerLink(layer) {
  if (myAnalysisId.value === null || layer === 'other') return null
  return { path: `/analyses/${myAnalysisId.value}`, query: { tab: 'files', layer } }
}

// AC21 가장 약한 층: 그 층 문항 정답률이 60% 이상(팀 현황 "설명할 수 있는 팀원"과 같은 하한)인 팀원이 가장 적은 층.
// 같으면 팀 정답률이 낮은 층, 그다음 표 순서. 기타는 파일 묶음이 아니라 세지 않는다. 공개하지 않은 팀원은 수치가 없어 세지 못한다.
const UNDERSTOOD_RATE = 60
const weakestLayer = computed(() => {
  if (!project.value) return null
  const rate = (layer) => project.value.modules.find((m) => m.layer === layer)?.correctRate ?? 101
  const candidates = layers.value
    .filter((layer) => layer !== 'other')
    .map((layer, index) => ({
      layer,
      index,
      count: project.value.members.filter((member) =>
        member.modules.some(
          (m) => m.layer === layer && m.total > 0 && m.correct * 100 >= m.total * UNDERSTOOD_RATE,
        ),
      ).length,
    }))
    .sort((a, b) => a.count - b.count || rate(a.layer) - rate(b.layer) || a.index - b.index)
  return candidates[0] ?? null
})
const someHidden = computed(() =>
  (project.value?.members ?? []).some(
    (m) => m.userId !== project.value.me.userId && m.shareLevel && m.shareLevel !== 'DETAIL',
  ),
)
// 분석 레이어 → 담당 지도 층 (ownershipLayers.js의 폴더 이름 규칙과 맞춘다)
const MODULE_TO_OWNERSHIP_LAYER = {
  vue: '화면 (Vue)',
  js: '화면 (Vue)',
  controller: '컨트롤러·보안',
  config: '컨트롤러·보안',
  service: '서비스',
  domain: '서비스',
  mapper: '저장소·DB',
}
/** 그 층 폴더를 맡은 첫 팀원(나 제외)과 폴더. 없으면 null */
function layerOwner(layer) {
  const target = MODULE_TO_OWNERSHIP_LAYER[layer]
  if (!target) return null
  for (const member of project.value.members) {
    if (member.userId === project.value.me.userId) continue
    const path = member.ownedPaths.find((p) => folderLayer(p) === target)
    if (path) return { userId: member.userId, path }
  }
  return null
}
const askLink = computed(() => {
  const query = { tab: 'questions', project: String(projectId.value) }
  const owner = weakestLayer.value ? layerOwner(weakestLayer.value.layer) : null
  if (owner) Object.assign(query, { ask: String(owner.userId), path: owner.path })
  return { path: `/teams/${teamId.value}/status`, query }
})

// ── FR-1h 히트맵(팀 화면 기본)·내 레이더(본인만)·자세히 공유 ──

const heatmap = ref(null)
const heatmapError = ref('')
const heatmapLatest = useLatestRequest()

async function loadHeatmap() {
  const request = heatmapLatest.begin()
  heatmapError.value = ''
  try {
    const result = await fetchTeamHeatmap(teamId.value, projectId.value, {
      signal: request.signal,
    })
    if (!request.isCurrent()) return
    heatmap.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    heatmap.value = null
    heatmapError.value = errorMessage(error)
  }
}

const radarOpen = ref(false)
const radar = ref(null)
const radarError = ref('')
const radarLatest = useLatestRequest()

async function toggleRadar() {
  radarOpen.value = !radarOpen.value
  if (!radarOpen.value) {
    // 닫은 뒤 늦게 온 응답이 다음에 열 때 옛 값으로 보이지 않게 버린다
    radarLatest.invalidate()
    radar.value = null
    radarError.value = ''
    return
  }
  await loadRadar()
}

async function loadRadar() {
  const request = radarLatest.begin()
  radarError.value = ''
  try {
    const result = await fetchMyRadar(teamId.value, projectId.value, { signal: request.signal })
    if (!request.isCurrent()) return
    radar.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    radarError.value = errorMessage(error)
  }
}

// 내 분석 연결·자세히 공유가 바뀌면 팀 집계가 달라진다: 히트맵, 열려 있는 내 레이더, 작성 × 이해 지도를 다시 받는다
const insightVersion = ref(0)
function reloadInsights() {
  insightVersion.value++
  return Promise.all([loadHeatmap(), radarOpen.value ? loadRadar() : null])
}

const shareDetail = computed(() => me.value?.shareLevel === 'DETAIL')
const shareSaving = ref(false)
const shareError = ref('')

// 스위치는 서버 응답으로 다시 불러올 때까지 지금 상태를 유지한다
async function onShareDetailChange(event) {
  const enabled = event.target.checked
  event.target.checked = shareDetail.value
  shareSaving.value = true
  shareError.value = ''
  try {
    await updateShareDetail(teamId.value, enabled)
    await Promise.all([load({ quiet: true }), reloadInsights()])
  } catch (error) {
    shareError.value = errorMessage(error)
  } finally {
    shareSaving.value = false
  }
}

const memberRefs = computed(() =>
  (project.value?.members ?? []).map((m) => ({ userId: m.userId, nickname: m.nickname })),
)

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
    connectOpen.value = false
    participationError.value = ''
    shareError.value = ''
    heatmap.value = null
    heatmapError.value = ''
    radarLatest.invalidate()
    radarOpen.value = false
    radar.value = null
    radarError.value = ''
    load()
    loadHeatmap()
  },
  { immediate: true },
)

// 스위치는 서버 응답으로 다시 불러올 때까지 지금 상태를 유지한다 (켜기는 확인 창을 거친다)
function onParticipationChange(event) {
  event.target.checked = participating.value
  participationError.value = ''
  if (participating.value) leave()
  else connectOpen.value = true
}

async function confirmConnect() {
  connecting.value = true
  try {
    await joinTeamProject(teamId.value, projectId.value)
    connectOpen.value = false
    await Promise.all([load({ quiet: true }), reloadInsights()])
  } catch (error) {
    connectOpen.value = false
    participationError.value = errorMessage(error)
  } finally {
    connecting.value = false
  }
}

async function leave() {
  leaving.value = true
  try {
    await leaveTeamProject(teamId.value, projectId.value)
    picking.value = false
    await Promise.all([load({ quiet: true }), reloadInsights()])
  } catch (error) {
    participationError.value = errorMessage(error)
  } finally {
    leaving.value = false
  }
}

async function onOwnershipSaved() {
  picking.value = false
  await load({ quiet: true })
}
</script>

<template>
  <section class="flex min-w-0 flex-col gap-4 pt-4 pb-8 sm:gap-5 sm:pt-5">
    <BackLink :to="`/teams/${teamId}`" data-action="back-to-team">팀으로</BackLink>

    <div
      v-if="notFound"
      class="flex flex-wrap items-center gap-3 rounded-md bg-surface p-5 sm:p-7"
      data-message="not-found"
    >
      <template v-if="notFound === 'TEAM_016'">
        <p class="m-0">팀 프로젝트를 찾을 수 없어요.</p>
        <RouterLink :to="`/teams/${teamId}`">← 팀으로</RouterLink>
      </template>
      <template v-else>
        <p class="m-0">팀을 찾을 수 없어요.</p>
        <RouterLink to="/teams" data-action="back-to-teams">← 내 팀으로</RouterLink>
      </template>
    </div>

    <AsyncState v-else :loading="loading" :error="loadError" @retry="load()">
      <template v-if="project">
        <header class="flex flex-col gap-1">
          <h1 class="m-0 text-xl font-black sm:text-2xl min-w-0 wrap-anywhere">
            {{ project.name }}
          </h1>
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

        <!-- FR-1h AC88 팀 화면 기본: 이름 없는 모듈 × 영역 히트맵 -->
        <section
          class="flex min-w-0 flex-col gap-3 rounded-md bg-surface p-5 sm:p-7"
          data-section="heatmap"
          aria-labelledby="team-heatmap-title"
        >
          <div class="flex flex-wrap items-center gap-x-3 gap-y-2">
            <h2 id="team-heatmap-title" class="m-0 min-w-0 flex-1 text-lg font-bold">
              모듈 × 영역 팀 이해
            </h2>
            <BaseButton
              size="sm"
              variant="secondary"
              :aria-expanded="radarOpen ? 'true' : 'false'"
              aria-controls="team-my-radar"
              data-action="toggle-radar"
              @click="toggleRadar"
            >
              {{ radarOpen ? '내 레이더 닫기' : '내 레이더' }}
            </BaseButton>
          </div>
          <p v-if="heatmapError" class="m-0 text-sm text-danger" role="alert" data-error="heatmap">
            {{ heatmapError }}
          </p>
          <TeamHeatmap v-else-if="heatmap" :heatmap="heatmap" />
          <p v-else class="m-0 text-sm text-text-muted">불러오는 중</p>
          <div
            v-if="radarOpen"
            id="team-my-radar"
            class="motion-drop rounded-md bg-surface-2 p-5"
            data-section="my-radar"
          >
            <p v-if="radarError" class="m-0 text-sm text-danger" role="alert">{{ radarError }}</p>
            <MyRadar v-else-if="radar" :radar="radar" />
            <p v-else class="m-0 text-sm text-text-muted">불러오는 중</p>
          </div>
        </section>

        <div
          class="grid gap-4 sm:gap-5 lg:items-start"
          :class="weakestLayer ? 'lg:grid-cols-2' : ''"
        >
          <section
            v-if="weakestLayer"
            class="flex flex-col gap-3 rounded-md bg-surface-2 p-5 sm:p-7"
            data-section="weakest-layer"
            aria-labelledby="weakest-layer-title"
          >
            <h2 id="weakest-layer-title" class="sr-only">가장 약한 층</h2>
            <p class="m-0 text-lg font-bold" data-role="weakest-line">
              {{ layerLabel(weakestLayer.layer) }} 층을 설명할 수 있는 팀원이
              {{ weakestLayer.count }}/{{ project.memberCount }}명
            </p>
            <p v-if="someHidden" class="m-0 text-sm text-text-muted" data-role="weakest-hidden">
              결과를 공개하지 않은 팀원은 세지 않았어요
            </p>
            <div class="flex flex-wrap items-center gap-2">
              <BaseButton size="sm" :to="askLink" data-action="ask-layer-owner">
                담당자에게 묻기
              </BaseButton>
              <BaseButton
                v-if="layerLink(weakestLayer.layer)"
                size="sm"
                variant="secondary"
                :to="layerLink(weakestLayer.layer)"
                data-action="open-weakest-layer"
              >
                내 분석에서 이 층 보기
              </BaseButton>
            </div>
          </section>

          <BaseCard data-section="my-status">
            <div class="flex flex-col gap-3">
              <h2 class="m-0 text-lg font-bold">내 상태</h2>
              <div class="flex flex-col gap-1" data-section="participation">
                <label
                  class="flex min-h-11 cursor-pointer items-center justify-between gap-3 font-semibold"
                >
                  <input
                    type="checkbox"
                    role="switch"
                    class="order-last"
                    :class="SWITCH_CLASS"
                    data-action="participation"
                    :checked="participating"
                    :disabled="connecting || leaving"
                    @change="onParticipationChange"
                  />
                  <span>내 분석 연결</span>
                </label>
                <p class="m-0 text-sm text-text-muted">
                  {{
                    participating
                      ? '이 저장소의 내 최신 분석이 팀 이해도에 들어가요. 끄면 팀 화면에서 빠져요.'
                      : '켜면 이 저장소의 내 최신 분석으로 팀 이해도에 참여해요.'
                  }}
                </p>
                <!-- WP-4 AC26: ZIP·다른 브랜치·폴더 분석은 팀 프로젝트에 연결되지 않는다 -->
                <p class="m-0 text-sm text-text-muted" data-role="url-only">
                  저장소 주소로 분석한 것만 연결돼요
                </p>
                <p
                  v-if="participationError"
                  class="m-0 text-sm text-danger"
                  role="alert"
                  data-error="participation"
                >
                  {{ participationError }}
                </p>
              </div>
              <!-- FR-1h AC91 자세히 공유: 켠 사람만 팀원별 비교에 나온다 (기본 꺼짐) -->
              <div class="flex flex-col gap-1" data-section="share-detail">
                <label
                  class="flex min-h-11 cursor-pointer items-center justify-between gap-3 font-semibold"
                >
                  <input
                    type="checkbox"
                    role="switch"
                    class="order-last"
                    :class="SWITCH_CLASS"
                    data-action="share-detail"
                    :checked="shareDetail"
                    :disabled="shareSaving"
                    @change="onShareDetailChange"
                  />
                  <span>자세히 공유</span>
                </label>
                <p class="m-0 text-sm text-text-muted">
                  {{
                    shareDetail
                      ? '팀원별 비교에 내 점수가 보여요. 끄면 팀 합계에만 들어가요.'
                      : me?.shareLevel === 'HIDDEN'
                        ? '켜면 팀원별 비교에 내 점수가 보여요. 지금은 숨김이라 팀 합계에도 들어가지 않아요.'
                        : '켜면 팀원별 비교에 내 점수가 보여요. 지금은 팀 합계에만 들어가요.'
                  }}
                </p>
                <p
                  v-if="shareError"
                  class="m-0 text-sm text-danger"
                  role="alert"
                  data-error="share"
                >
                  {{ shareError }}
                </p>
              </div>
              <template v-if="!participating">
                <p class="m-0" data-role="not-connected">
                  내 분석을 연결하지 않아 팀에 내 분석이 보이지 않아요. 아직 이 저장소를 분석하지
                  않았다면 먼저 분석해 주세요.
                </p>
                <BaseButton class="self-start" :to="analyzeLink" data-action="analyze">
                  내 수준으로 분석
                </BaseButton>
              </template>
              <template v-else-if="me?.analysis">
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
                    variant="secondary"
                    :to="`/analyses/${me.analysis.analysisId}/quiz`"
                    data-action="solve-quiz"
                  >
                    퀴즈 풀기
                  </BaseButton>
                  <BaseButton
                    size="sm"
                    variant="secondary"
                    :to="analyzeLink"
                    data-action="reanalyze"
                  >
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
                      class="flex flex-wrap items-center gap-2"
                      :data-owned-path="path"
                    >
                      <span
                        class="rounded-full bg-field px-3 py-1 font-mono text-sm text-text wrap-anywhere"
                        >{{ path }}/</span
                      >
                      <!-- WP-10 T7 AC14: 담당으로 고른 뒤 다시 분석해 기준 분석에 없어진 폴더 -->
                      <BaseBadge
                        v-if="(me.missingPaths ?? []).includes(path)"
                        tone="warning"
                        data-role="missing-path"
                        >지금 분석에 없는 폴더예요</BaseBadge
                      >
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
        </div>

        <ConfirmDialog
          v-model:open="connectOpen"
          title="내 분석을 연결할까요?"
          message="이 저장소의 내 최신 분석(비공개 포함)의 수준·버전·퀴즈 결과가 내 공개 범위대로 팀에 보여요"
          confirm-label="연결하기"
          :loading="connecting"
          @confirm="confirmConnect"
        >
          <p class="m-0 text-sm text-text-muted">
            내 공개 범위는 팀 상세의 "내 공개 범위"에서 바꿀 수 있어요. 담당 폴더는 늘 팀에 보여요.
          </p>
        </ConfirmDialog>

        <details
          class="group flex flex-col rounded-md bg-surface px-5 py-3 sm:px-7"
          data-section="all-tables"
        >
          <summary
            class="inline-flex min-h-11 cursor-pointer list-none items-center gap-1.5 self-start rounded-sm py-1 font-semibold text-text hover:underline focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-primary [&::-webkit-details-marker]:hidden"
          >
            <span aria-hidden="true" class="font-mono group-open:hidden">▸</span>
            <span aria-hidden="true" class="hidden font-mono group-open:inline">▾</span>
            전체 표 보기
          </summary>
          <div class="motion-drop flex flex-col gap-6 pt-3 pb-3">
            <section class="flex flex-col gap-3" data-section="layers">
              <h2 class="m-0 text-lg font-bold">레이어별 이해도</h2>
              <p
                v-if="project.totalsHidden"
                class="m-0 text-sm text-text-muted"
                data-role="totals-hidden"
              >
                {{ TOTALS_HIDDEN_NOTE }}
              </p>
              <p
                v-else-if="project.modules.length === 0"
                class="m-0 rounded-[22px] bg-field px-5 py-4 text-text-muted"
                data-role="no-solves"
              >
                <template v-if="layers.length > 0">
                  팀 합계에 들어간 풀이가 아직 없어요. 내 공개 범위가 "숨김"이면 내 풀이는 나에게만
                  보여요.
                </template>
                <template v-else>
                  아직 퀴즈를 푼 팀원이 없어요. 각자 분석하고 퀴즈를 풀면 레이어별 이해도가 보여요.
                </template>
              </p>
              <ModuleUnderstandingBars
                v-else
                :modules="project.modules"
                weakest-label="가장 약한 레이어"
                :link-for="layerLink"
                glow
              />
              <!-- 본인 행은 팀 합계와 관계없이 보인다 (WP-1 AC13) -->
              <template v-if="layers.length > 0">
                <h2 class="mt-2 mb-0 text-lg font-bold">
                  멤버별 (자세히 공유한 사람만 점수가 보여요)
                </h2>
                <TeamProjectMembersTable
                  :layers="layers"
                  :members="project.members"
                  :me-id="project.me.userId"
                  :job-names="jobNames"
                />
              </template>
            </section>

            <section
              v-if="project.ncsUnits?.length > 0"
              class="flex flex-col gap-3"
              data-section="ncs-units"
            >
              <h2 class="m-0 text-lg font-bold">능력단위별 이해도</h2>
              <NcsUnderstandingBars :units="project.ncsUnits" />
            </section>
          </div>
        </details>

        <TeamAuthorsPanel
          :team-id="teamId"
          :project-id="projectId"
          :members="memberRefs"
          :my-analysis-id="myAnalysisId"
          :refresh-key="insightVersion"
        />

        <TeamJobDistribution :jobs="project.jobs ?? []" />
      </template>
    </AsyncState>
  </section>
</template>
