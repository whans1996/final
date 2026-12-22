<script setup>
// SC-41 팀 현황 (WP-10 AC10~AC12). 순위표가 아니라 "팀이 이 코드를 얼마나 함께 이해하고 있나"를 보인다.
// 기간 토글(7·30일, ?days=), 팀 요약 카드, 멤버 행(서버 순서 그대로, 정렬 없음), 팀 프로젝트를 고르면 담당 지도(?project=).
// 프로젝트가 1개면 자동으로 고르고, 0개면 팀 상세(SC-23)에서 등록하라고 안내한다.
// 기간·프로젝트를 빨리 바꿀 때 늦게 온 응답은 버린다 (useLatestRequest). 404 TEAM_404면 팀 목록으로 간다.
// 탭 "현황"·"질문"(P13 AC26, ?tab=questions). 담당 지도의 "이 폴더 담당자에게 질문하기"는 질문 탭에 채워진 쓰기 창을 연다.
// NU-3 C4: 현황 탭 순서는 약한 곳(AC18, 같은 응답의 담당 지도 폴더) → 요약 4칸(AC19) → 멤버 한 줄(AC20) → 담당 지도.
// 팀 프로젝트 화면의 "담당자에게 묻기"(AC21)는 ?tab=questions&ask=<userId>&path=<폴더>로 와서 채워진 쓰기 창을 열고 ask·path를 지운다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { TEAM_STATUS_DAYS, fetchTeamStatus } from '@/api/teams'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import OwnershipMap from '@/components/team/OwnershipMap.vue'
import MemberStatusDrawer from '@/components/team/MemberStatusDrawer.vue'
import PeerQuestionPanel from '@/components/team/PeerQuestionPanel.vue'
import TeamMemberStatusList from '@/components/team/TeamMemberStatusList.vue'
import TeamStatusSummary from '@/components/team/TeamStatusSummary.vue'
import TeamWeeklyBars from '@/components/team/TeamWeeklyBars.vue'
import WeakSpots from '@/components/team/WeakSpots.vue'
import BackLink from '@/components/common/BackLink.vue'

const route = useRoute()
const router = useRouter()

const teamId = computed(() => Number(route.params.id))
const days = computed(() => (route.query.days === '30' ? 30 : 7))
const projectId = computed(() => {
  const id = Number(route.query.project)
  return Number.isInteger(id) && id > 0 ? id : null
})

const TABS = [
  { value: 'status', label: '현황', attrs: { 'data-tab': 'status' } },
  { value: 'questions', label: '질문', attrs: { 'data-tab': 'questions' } },
]
const tab = computed({
  get: () => (route.query.tab === 'questions' ? 'questions' : 'status'),
  set: (value) => replaceQuery({ tab: value === 'questions' ? 'questions' : null }),
})
const questionDraft = ref(null)
const drawerMember = ref(null)

const data = ref(null)
const loading = ref(true)
const loadError = ref('')

const me = computed(() => data.value?.members.find((m) => m.me) ?? null)
const others = computed(() =>
  (data.value?.members ?? [])
    .filter((m) => !m.me)
    .map((m) => ({ userId: m.userId, nickname: m.nickname })),
)

function onAsk({ toUserId, path }) {
  questionDraft.value = { toUserId, projectId: projectId.value, path }
  tab.value = 'questions'
}

// AC21 팀 프로젝트에서 온 "담당자에게 묻기": 채운 쓰기 창으로 바꾸고 쿼리는 지운다 (새로 고침에 다시 열리지 않게)
function draftFromQuery() {
  const toUserId = Number(route.query.ask)
  if (route.query.tab !== 'questions' || !Number.isInteger(toUserId) || toUserId <= 0) return null
  const path = typeof route.query.path === 'string' && route.query.path ? route.query.path : null
  return { toUserId, projectId: projectId.value, path }
}

// 약한 곳은 담당 지도를 그릴 수 있을 때만 (프로젝트를 골랐고, 팀원이 2명 이상이고, 담당 폴더가 있을 때)
const showWeakSpots = computed(
  () =>
    !!data.value?.map && data.value.summary.memberCount > 1 && data.value.map.folders.length > 0,
)

const latest = useLatestRequest()

function replaceQuery(patch) {
  const query = { ...route.query, ...patch }
  for (const key of Object.keys(query)) if (query[key] == null) delete query[key]
  return router.replace({ query })
}

async function load() {
  const request = latest.begin()
  loading.value = data.value === null
  loadError.value = ''
  try {
    const result = await fetchTeamStatus(teamId.value, {
      days: days.value,
      projectId: projectId.value,
      signal: request.signal,
    })
    if (!request.isCurrent()) return
    data.value = result
    // 프로젝트가 하나뿐이면 고를 것이 없으니 바로 지도를 보인다 (AC12)
    if (projectId.value === null && result.projects.length === 1) {
      await replaceQuery({ project: String(result.projects[0].id) })
    }
  } catch (error) {
    if (!request.isCurrent()) return
    const code = errorCode(error)
    if (code === 'TEAM_404') {
      await router.replace('/teams')
    } else if (code === 'TEAM_016') {
      // 지워졌거나 남의 팀 프로젝트 링크: 프로젝트 없이 다시 본다
      await replaceQuery({ project: null })
    } else {
      loadError.value = errorMessage(error)
    }
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(
  [teamId, days, projectId],
  ([id], [oldId] = []) => {
    if (!['team-status', 'team-status-manage'].includes(route.name)) return
    if (id !== oldId) {
      data.value = null
      questionDraft.value = draftFromQuery()
      drawerMember.value = null
      if (route.query.ask != null || route.query.path != null) {
        replaceQuery({ ask: null, path: null })
      }
    }
    load()
  },
  { immediate: true },
)

function onProjectChange(event) {
  const value = event.target.value
  replaceQuery({ project: value === '' ? null : value })
}
</script>

<template>
  <article class="flex min-w-0 flex-col gap-6 py-8">
    <BackLink :to="`/teams/${teamId}`" data-action="back-to-team">팀으로</BackLink>

    <header class="flex flex-wrap items-end justify-between gap-3">
      <div class="flex flex-col gap-1">
        <h1 class="m-0">팀 현황</h1>
        <p v-if="data" class="m-0 text-sm text-text-muted" data-role="period">
          {{ data.from }} ~ {{ data.to }}
        </p>
      </div>
      <div class="flex gap-1" role="group" aria-label="기간">
        <button
          v-for="d in TEAM_STATUS_DAYS"
          :key="d"
          type="button"
          class="h-8 rounded-sm border px-3 text-sm font-semibold"
          :class="d === days ? 'border-text bg-text text-bg' : 'border-border bg-surface text-text'"
          :aria-pressed="d === days ? 'true' : 'false'"
          :data-days="d"
          @click="replaceQuery({ days: String(d) })"
        >
          {{ d }}일
        </button>
      </div>
    </header>

    <AsyncState :loading="loading" :error="loadError" @retry="load">
      <BaseTabs v-if="data" v-model="tab" :items="TABS" label="팀 현황 보기">
        <template #status>
          <div class="flex min-w-0 flex-col gap-6">
            <WeakSpots
              v-if="showWeakSpots"
              :folders="data.map.folders"
              :me-id="me?.userId ?? null"
              @ask="onAsk"
            />
            <TeamStatusSummary :summary="data.summary" />
            <!-- AU-1 AC50 최근 4주 추이 (합계를 숨기는 팀은 weekly가 null) -->
            <TeamWeeklyBars v-if="data.weekly?.length" :weeks="data.weekly" />

            <section class="flex min-w-0 flex-col gap-3">
              <h2 class="m-0 text-lg">멤버</h2>
              <TeamMemberStatusList
                :members="data.members"
                :folders="data.map?.folders ?? null"
                @open="drawerMember = $event"
              />
            </section>

            <section class="flex min-w-0 flex-col gap-3" data-section="ownership-map">
              <div class="flex flex-wrap items-center justify-between gap-2">
                <h2 class="m-0 text-lg">담당 지도</h2>
                <label v-if="data.projects.length > 1" class="flex items-center gap-2 text-sm">
                  <span class="text-text-muted">팀 프로젝트</span>
                  <select
                    name="project"
                    class="h-8 rounded-sm border border-border bg-surface px-2"
                    :value="projectId == null ? '' : String(projectId)"
                    @change="onProjectChange"
                  >
                    <option value="">고르기</option>
                    <option v-for="p in data.projects" :key="p.id" :value="String(p.id)">
                      {{ p.name }}
                    </option>
                  </select>
                </label>
              </div>
              <p
                v-if="data.projects.length === 0"
                class="m-0 flex flex-wrap items-center gap-2 text-text-muted"
                data-role="no-project"
              >
                팀 프로젝트를 등록하면 담당 지도가 생겨요
                <RouterLink :to="`/teams/${teamId}`">팀 상세로</RouterLink>
              </p>
              <p v-else-if="!data.map" class="m-0 text-text-muted" data-role="pick-project">
                팀 프로젝트를 고르면 폴더마다 설명할 수 있는 팀원을 보여 줘요.
              </p>
              <OwnershipMap
                v-else
                :folders="data.map.folders"
                :member-count="data.summary.memberCount"
                :me-id="me?.userId ?? null"
                @ask="onAsk"
              />
            </section>
          </div>
        </template>
        <template #questions>
          <PeerQuestionPanel
            :team-id="teamId"
            :members="others"
            :draft="questionDraft"
            :initial-box="route.query.box === 'sent' ? 'sent' : 'received'"
          />
        </template>
      </BaseTabs>
    </AsyncState>
    <MemberStatusDrawer :team-id="teamId" :member="drawerMember" @close="drawerMember = null" />
  </article>
</template>
