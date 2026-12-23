<script setup>
// SC-07 분석 결과 — FR-1a 방 네 개의 부모 화면 (FR-1 0.1절, AC12).
// 이 화면은 불러오기·폴링(useAnalysisRoom), 머리(제목·⋯ 관리·공유·프로젝트·주인·메모·저장소), 진행·실패 화면(AnalysisProgressPanel),
// 결과 머리 바(상태·수준 ▾, AX-1 AC40)와 방 틀(RoomLayout: 여정 막대·서랍·길잡이 버튼)을 맡고, 방 내용은 자식 route가 그린다:
// 한눈에 OverviewRoom · 지도 MapRoom · 배우기 LearnRoom · 말하기 TalkRoom (views/analysis/rooms).
// 옛 주소(?tab=…·?flow=·?ask=1·?glance=1·?view=classic)는 router 별칭이 바꾸고(AC3), 방 안에서 탭 컴포넌트가 쿼리만 바꿔
// 다른 방의 탭을 가리키면(예: 개요의 ?tab=files&file=) 여기서 그 방 주소로 바꿔 보낸다 (기록을 쌓지 않게 replace).
// 비회원도 공개·DONE 분석을 본다 (WP-1 AC6): 위에 가입 안내, 404면 로그인 버튼. 비밀 링크 분석은 "링크를 받은 사람만" (AC19).
// 진행 중 화면·FAILED 관리는 주인만 본다 (F-19 AC13). 내 분석이 DONE이면 진행 중인 분석 챌린지 달성도를 보인다 (#211).
// 제목 근처에 "프로젝트 이름 · v번호"를 보이고 주인에게만 프로젝트 상세 링크로 준다 (P-1a AC16).
// 관리·공유(이슈 467)는 ⋯ 안에 접어 두고 Esc로 닫으면 포커스를 버튼으로 돌린다.
import { computed, nextTick, ref, watch } from 'vue'
import { Ellipsis, MessageCircleQuestion } from 'lucide-vue-next'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { provideAnalysisRoom } from '@/composables/useAnalysisRoom'
import { useRoomDrawer } from '@/composables/useRoomDrawer'
import { legacyRoomTarget, roomLink, roomOfRouteName } from '@/utils/codeLink'
import { LEVELS } from '@/utils/authValidation'
import RoomLayout from '@/components/analysis/room/RoomLayout.vue'
import AnalysisProgressPanel from '@/components/analysis/AnalysisProgressPanel.vue'
import ResultHeaderBar from '@/components/analysis/ResultHeaderBar.vue'
import LevelSwitcher from '@/components/analysis/LevelSwitcher.vue'
import AnalysisNextAction from '@/components/analysis/AnalysisNextAction.vue'
import ExcludedFilesNote from '@/components/analysis/ExcludedFilesNote.vue'
import SampleTourBand from '@/components/analysis/SampleTourBand.vue'
import AnalysisManagePanel from '@/components/analysis/AnalysisManagePanel.vue'
import AnalysisExportButton from '@/components/analysis/AnalysisExportButton.vue'
import AnalysisPortfolioButton from '@/components/analysis/AnalysisPortfolioButton.vue'
import ChallengeProgressNotice from '@/components/challenge/ChallengeProgressNotice.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import BackLink from '@/components/common/BackLink.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { SIGNUP_TO } from '@/views/landing/links'

const route = useRoute()
const router = useRouter()
const ctx = provideAnalysisRoom()
const {
  auth,
  guest,
  readOnce,
  status,
  loading,
  notFound,
  loadError,
  analysis,
  detailLoading,
  detailError,
  isDone,
  isFailed,
  mine,
  sampleMode,
  title,
  pollStopped,
  levelsReady,
  displayLevel,
} = ctx

const drawer = useRoomDrawer()
const roomLayout = ref(null)

const room = computed(() => roomOfRouteName(route.name) ?? 'OVERVIEW')
const unitId = computed(() => route.params.unitId ?? null)
// UX-18 AC7: 흐름 단원은 한 화면에 하나만. 머리 줄·관리·알림을 두지 않고 단원이 자기 윗줄(X·진행 길)을 그린다
const focused = computed(() => unitId.value != null && isDone.value && !detailError.value)

// 방 안에서 다른 방의 탭·옛 쿼리를 가리키면 그 방 주소로 (AC3·AC14)
watch(
  () => route.fullPath,
  () => {
    const id = route.params.id
    if (id == null || roomOfRouteName(route.name) == null) return
    const target = legacyRoomTarget(id, route.query, room.value, unitId.value)
    if (target) router.replace(target)
  },
  { immediate: true },
)

// 다른 방에서 한 일(파일 읽기·둘러보기 등)이 여정 막대 "다음 할 일"에 반영되게 방을 옮기면 다시 받는다 (UX-7 AC52, FR-1a AC4)
watch(room, (now, before) => {
  if (before != null && now !== before) ctx.reloadJourney()
})

const manageOpen = ref(false)
const manageToggle = ref(null)
function closeManage() {
  if (!manageOpen.value) return
  manageOpen.value = false
  nextTick(() => manageToggle.value?.focus())
}
const manageDetail = computed(() =>
  analysis.value && status.value ? { ...analysis.value, status: status.value.status } : null,
)
const sourceLink = computed(() => {
  const url = status.value?.sourceUrl ?? analysis.value?.sourceUrl
  return typeof url === 'string' && url.startsWith('https://') ? url : null
})
const projectLabel = computed(() => {
  const project = analysis.value?.project
  if (!project) return null
  const version = analysis.value.version
  return version ? `${project.name} · v${version.number}` : project.name
})
const sameCommitAnalysisId = computed(
  () => status.value?.sameCommitAnalysisId ?? analysis.value?.sameCommitAnalysisId ?? null,
)
const coverage = computed(() => {
  const a = analysis.value
  if (!a || a.indexedFileCount == null) return null
  return { indexed: a.indexedFileCount, dropped: a.droppedFileCount ?? 0 }
})
function levelLabel(level) {
  return LEVELS.find((l) => l.value === level)?.label ?? level
}
const resultDetailsOpen = ref(false)
// 메모·주인·저장소 줄은 한눈에 방과 진행 화면에서만 (다른 방은 볼 것이 한 화면에 들어오게)
const showAbout = computed(() => !isDone.value || room.value === 'OVERVIEW')
// 설명 수준이 바꾸는 방: 한눈에(요약·층 역할)·지도(파일·흐름 설명) (WP-6 AC13)
const levelRoom = computed(() => room.value === 'OVERVIEW' || room.value === 'MAP')
const focusFileId = computed(() => {
  const id = Number(route.query.file)
  return room.value === 'MAP' && route.query.tab === 'files' && Number.isInteger(id) ? id : null
})

// 샘플 둘러보기 띠 (WP-4 AC16): 1 설명(지도) → 2 개념 카드 → 3 퀴즈 (배우기 방 하위 보기)
const sampleTab = computed(() => {
  if (room.value === 'LEARN' && ['concepts', 'quiz'].includes(route.query.tab))
    return route.query.tab
  return 'structure'
})
function selectSampleStep(key) {
  const keep = { sample: route.query.sample }
  const to =
    key === 'structure'
      ? roomLink(analysis.value.id, 'MAP', { ...keep, tab: 'structure' })
      : roomLink(analysis.value.id, 'LEARN', { ...keep, tab: key })
  router.push(to)
}
</script>

<template>
  <section
    class="mx-auto flex w-full flex-col"
    :class="
      focused
        ? 'min-h-[calc(100dvh-1rem)]'
        : isDone
          ? 'pt-5 sm:min-h-[calc(100dvh-8rem)]'
          : 'max-w-3xl pt-5 pb-8'
    "
  >
    <div
      v-if="guest && !notFound && !focused"
      class="mb-4 flex flex-col gap-2 rounded-md bg-primary-soft px-5 py-3 sm:flex-row sm:items-center sm:justify-between"
      data-section="guest-banner"
    >
      <p class="m-0 text-sm text-text">
        AI가 쓴 코드를 내 수준에 맞게 설명받고 퀴즈로 복습해요.
        {{
          analysis?.isPublic === false
            ? '링크를 받은 사람만 보는 분석이에요.'
            : '지금 보는 것은 공개된 분석이에요.'
        }}
      </p>
      <BaseButton :to="SIGNUP_TO" size="sm" class="shrink-0" data-action="guest-signup">
        가입하고 내 코드로 분석하기
      </BaseButton>
    </div>
    <BackLink
      v-if="!guest && (!isDone || detailError)"
      :to="{ name: 'analyses' }"
      data-action="back-to-mine"
      >내 프로젝트</BackLink
    >
    <h1 v-if="focused" class="sr-only">{{ title }}</h1>
    <ResultHeaderBar
      v-else
      v-model:open="resultDetailsOpen"
      :class="{ 'mt-2': !isDone }"
      :bar="isDone && status != null && !unitId"
      :status="status?.status ?? null"
      :progress="status?.progress ?? null"
      :level-label="analysis ? levelLabel(displayLevel ?? analysis.level) : ''"
    >
      <template #title>
        <h1 class="m-0 min-w-0 text-lg leading-snug font-black wrap-anywhere">
          {{ isDone ? title : guest ? '공개 분석' : status ? '분석 진행' : '분석' }}
        </h1>
        <template v-if="projectLabel">
          <RouterLink
            v-if="mine"
            :to="{ name: 'project-detail', params: { id: analysis.project.id } }"
            class="inline-flex min-h-11 items-center text-sm font-bold wrap-anywhere text-primary underline-offset-4 hover:underline"
            data-section="project"
            >{{ projectLabel }}</RouterLink
          >
          <p v-else class="m-0 text-sm wrap-anywhere text-text-muted" data-section="project">
            {{ projectLabel }}
          </p>
        </template>
      </template>
      <template #tools>
        <!-- FR-1a AC5 길잡이 버튼. 떠 있으면 아래 버튼·목록을 가려 머리 줄에 둔다 (단원 화면은 FlowBar가 그린다) -->
        <button
          v-if="roomLayout && !unitId && !drawer.open.value"
          type="button"
          class="press inline-flex size-11 shrink-0 cursor-pointer items-center justify-center gap-2 rounded-sm bg-surface text-sm font-bold text-text [--line:var(--vn-edge)] hover:bg-field focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary sm:w-auto sm:px-4"
          data-action="open-drawer"
          @click="roomLayout.open"
        >
          <MessageCircleQuestion class="size-5 shrink-0 text-primary" aria-hidden="true" />
          <span class="max-sm:sr-only">{{ auth.isLoggedIn ? 'AI에게 묻기' : '개념 카드' }}</span>
        </button>
        <button
          v-if="mine && manageDetail"
          ref="manageToggle"
          type="button"
          class="inline-grid size-11 shrink-0 cursor-pointer place-items-center rounded-sm bg-transparent text-text hover:bg-field focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          :aria-expanded="manageOpen ? 'true' : 'false'"
          aria-controls="analysis-manage"
          title="관리·공유"
          data-action="toggle-manage"
          @click="manageOpen = !manageOpen"
        >
          <Ellipsis class="size-5" aria-hidden="true" />
          <span class="sr-only">관리·공유</span>
        </button>
      </template>
      <p v-if="analysis" class="m-0 text-sm text-text-muted" data-message="coverage">
        <template v-if="coverage">
          {{ levelLabel(analysis.level) }} 수준 · 파일 {{ coverage.indexed }}개 중 중요한
          {{ analysis.fileCount }}개를 골라 {{ analysis.explainedFileCount }}개를 설명했어요
        </template>
        <template v-else>
          {{ levelLabel(analysis.level) }} 수준 · 설명한 파일 {{ analysis.explainedFileCount }}/{{
            analysis.fileCount
          }}개
        </template>
      </p>
      <div v-if="coverage" data-role="how-selected-wrap">
        <BaseDisclosure label="어떻게 골랐나요?" data-section="how-selected">
          <p class="m-0 text-sm text-text-muted">
            컨트롤러·서비스·매퍼처럼 요청이 지나가는 층의 파일을 먼저 보고, 다른 파일과 많이 이어진
            파일일수록 앞에 두었어요.
            <template v-if="mine"
              >고르지 않은 파일도 지도 방 파일 보기에서 코드를 볼 수 있어요.</template
            >
          </p>
        </BaseDisclosure>
      </div>
      <LevelSwitcher
        v-if="analysis && !detailLoading && !detailError && levelsReady && levelRoom"
        :model-value="displayLevel"
        :mine="mine"
        :focus-file-id="focusFileId"
        @update:model-value="ctx.selectLevel"
      />
    </ResultHeaderBar>

    <div v-if="mine && manageDetail && !focused" @keydown.esc="closeManage">
      <div
        v-show="manageOpen"
        id="analysis-manage"
        class="mt-3 flex flex-col items-start gap-3 rounded-md bg-surface p-5"
        :class="{ 'motion-drop': manageOpen }"
      >
        <AnalysisManagePanel
          :detail="manageDetail"
          class="self-stretch"
          @updated="ctx.onUpdated"
          @deleted="router.push({ name: 'analyses' })"
        />
        <AnalysisExportButton
          v-if="isDone"
          :analysis-id="analysis.id"
          :level="displayLevel"
          :source-type="analysis.sourceType"
          :source-url="analysis.sourceUrl"
          :is-public="analysis.isPublic === true"
        />
        <AnalysisPortfolioButton v-if="isDone && mine" :analysis-id="analysis.id" :ready="isDone" />
        <RouterLink
          v-if="isDone"
          :to="{ name: 'post-write', query: { analysisId: String(analysis.id) } }"
          class="font-semibold"
          data-action="ask-community"
        >
          커뮤니티에 질문하기
        </RouterLink>
      </div>
    </div>
    <div
      v-if="
        (analysis && !mine && !focused) ||
        (showAbout && (analysis?.memo || ((isDone || isFailed) && sourceLink)))
      "
      class="mt-1 flex flex-wrap items-center gap-x-4 gap-y-1 text-sm"
    >
      <p v-if="analysis && !mine" class="m-0" data-section="owner">
        <RouterLink :to="{ name: 'user-profile', params: { id: analysis.owner.id } }">
          {{ analysis.owner.nickname }}님의 분석
        </RouterLink>
      </p>
      <p
        v-if="showAbout && mine && analysis?.memo"
        class="m-0 wrap-anywhere whitespace-pre-line text-text-muted"
        data-section="memo"
      >
        {{ analysis.memo }}
      </p>
      <a
        v-if="showAbout && (isDone || isFailed) && sourceLink"
        :href="sourceLink"
        target="_blank"
        rel="noopener noreferrer"
        class="inline-flex min-h-11 items-center"
        data-action="source"
      >
        저장소 보기
      </a>
    </div>
    <ChallengeProgressNotice
      v-if="mine && isDone && showAbout"
      goal-type="ANALYSIS_COUNT"
      class="mt-2"
    />

    <div
      v-if="notFound && guest"
      class="mt-6 flex flex-col items-start gap-3"
      data-message="not-found"
    >
      <p class="m-0 text-danger">볼 수 없는 분석이에요</p>
      <p class="m-0 text-sm text-text-muted">
        비공개이거나 지워진 분석일 수 있어요. 내 분석이라면 로그인해 주세요.
      </p>
      <BaseButton
        :to="{ name: 'login', query: { redirect: route.fullPath } }"
        size="sm"
        data-action="guest-login"
      >
        로그인
      </BaseButton>
    </div>
    <p v-else-if="notFound" class="mt-6 text-danger" data-message="not-found">
      분석을 찾을 수 없어요.
    </p>
    <p v-else-if="loading" class="mt-6 text-text-muted">불러오는 중…</p>

    <template v-else>
      <p v-if="loadError" class="mt-4 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton
        v-if="loadError && (readOnce || pollStopped)"
        variant="secondary"
        size="sm"
        class="mt-2 self-start"
        data-action="retry-guest"
        @click="ctx.retry"
      >
        다시 시도
      </BaseButton>

      <div
        v-if="status && isDone"
        class="result flex min-w-0 flex-1 flex-col gap-4"
        :class="{ 'mt-4': !focused }"
      >
        <!-- 학습 길을 못 받을 때의 다음 행동 (WP-5 AC11, 판단만 받는다) -->
        <AnalysisNextAction
          v-if="analysis && !sampleMode"
          :key="analysis.id"
          headless
          :analysis-id="analysis.id"
          :mine="mine"
          :quiz-status="analysis.quizStatus ?? null"
          :project-id="analysis.project?.id ?? null"
          :level="analysis.level ?? null"
          :refresh-key="ctx.flowsDoneTick.value"
          @decided="ctx.fallbackNextAction.value = $event"
        />
        <p
          v-if="sameCommitAnalysisId != null && room === 'OVERVIEW'"
          class="m-0 text-sm text-text-muted"
          data-message="same-commit"
        >
          이전 분석과 같은 커밋·같은 수준이에요. 바뀐 파일이 없어 설명은 재사용했어요.
          <RouterLink :to="roomLink(sameCommitAnalysisId)">이전 분석 보기</RouterLink>
        </p>

        <p v-if="detailLoading" class="text-text-muted">결과를 불러오는 중…</p>
        <div v-else-if="detailError" class="flex flex-col items-start gap-3">
          <p class="text-danger" role="alert" data-error="detail">{{ detailError }}</p>
          <BaseButton
            variant="secondary"
            size="sm"
            data-action="retry-detail"
            @click="ctx.loadDetail"
          >
            다시 시도
          </BaseButton>
        </div>
        <template v-else-if="analysis">
          <p
            v-if="analysis.focus && !focused"
            class="m-0 text-sm wrap-anywhere"
            data-section="focus"
          >
            <span class="font-semibold">중점:</span> {{ analysis.focus }}
          </p>
          <p
            v-if="analysis.liteMode && !focused"
            class="rounded-sm bg-info-soft px-4 py-3 text-sm text-text"
            role="status"
            data-message="lite-mode"
          >
            일부 결과는 간이 모드(서버의 로컬 AI)로 만들어 설명이 짧거나 덜 정확할 수 있어요.
          </p>
          <SampleTourBand
            v-if="sampleMode"
            :tab="sampleTab"
            :guest="guest"
            @select="selectSampleStep"
          />
          <RoomLayout
            ref="roomLayout"
            :analysis-id="analysis.id"
            :room="room"
            :next-action="sampleMode ? null : ctx.nextAction.value"
            :can-ask="auth.isLoggedIn"
            :mine="mine"
          >
            <RouterView :key="`${analysis.id}:${route.name}:${unitId ?? ''}`" />
          </RoomLayout>
          <!-- 화면을 가리지 않게 방 아래에 둔다 (UX-17: 우리 저장소처럼 큰 저장소에서 모든 방 제목 위에 떠 있었다) -->
          <ExcludedFilesNote
            v-if="coverage && coverage.dropped > 0 && !focused"
            :analysis-id="analysis.id"
            :dropped="coverage.dropped"
            :mine="mine"
          />
        </template>
      </div>

      <AnalysisProgressPanel
        v-else-if="status"
        :status="status"
        :analysis="analysis"
        :mine="mine"
        :notice="ctx.notice"
        :detail-error="detailError"
        @cancelled="ctx.onCancelled"
        @refresh="ctx.restartPolling"
        @retry-detail="ctx.loadDetail"
      />
    </template>
  </section>
</template>
