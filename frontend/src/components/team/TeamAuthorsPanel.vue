<script setup>
// FR-1h 작성 × 이해 지도 (AC92~AC96·AC98, 기획서 7.12 결정 17).
// GitHub 커밋 작성자로 "누가 만들었나" 초안을 채우고(AC92) 팀이 확인·수정해 저장하면 확정(AC93).
// 모듈마다 만든 사람 수·설명할 수 있는 사람 수와 "만든 사람만 아는 모듈"·"발표 버스 팩터 1"(AC95),
// 격차는 "이 흐름 단원 배정"·"만든 사람에게 질문" 카드로 잇는다(AC96). AI가 쓴 코드는 커밋한 사람 ≠ 이해한 사람이다.
// 내 분석이 있으면 "내 코드 지도에 겹쳐 보기"로 지도 방에 팀 작성 × 이해를 겹쳐 본다(AC97, #596).
import { computed, ref, watch } from 'vue'
import {
  AUTHOR_SAVE_MAX_FILES,
  fetchTeamAuthors,
  saveTeamAuthors,
  syncTeamAuthors,
  updateMyGithubLogin,
} from '@/api/teams'
import { errorDetails, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { formatDateTime, moduleShortName } from '@/components/team/teamLabels'
import { roomLink } from '@/utils/codeLink'

const props = defineProps({
  teamId: { type: Number, required: true },
  projectId: { type: Number, required: true },
  /** 팀원 [{ userId, nickname }] (만든 사람 고르기 후보) */
  members: { type: Array, required: true },
  /** 내 기준 분석 id (없으면 null). 있으면 지도 방에 겹쳐 보기 링크를 보인다 (AC97) */
  myAnalysisId: { type: Number, default: null },
  /** 바뀌면 조용히 다시 불러온다 (내 분석 연결·자세히 공유처럼 집계가 달라지는 변경 뒤, 화면이 올린다) */
  refreshKey: { type: Number, default: 0 },
})

const authors = ref(null)
const loading = ref(true)
const loadError = ref('')
const syncing = ref(false)
const syncError = ref('')
const editing = ref(false)
const saving = ref(false)
const saveError = ref('')
/** path → userId 배열 (편집 중 고른 사람) */
const draft = ref({})
/** path → 편집을 시작할 때의 userId 배열 (바뀐 파일만 보내려고 둔다) */
let draftBase = {}
const login = ref('')
/** 서버에 저장된 내 GitHub 아이디. 입력 칸이 이 값과 다르면 입력 중이라 덮어쓰지 않는다 */
let savedLogin = ''
const loginSaving = ref(false)
const loginError = ref('')
const loginSaved = ref(false)

const latest = useLatestRequest()

async function load({ quiet = false } = {}) {
  const request = latest.begin()
  if (!quiet) loading.value = true
  loadError.value = ''
  try {
    const result = await fetchTeamAuthors(props.teamId, props.projectId, {
      signal: request.signal,
    })
    if (!request.isCurrent()) return
    apply(result)
  } catch (error) {
    if (!request.isCurrent()) return
    // 조용히 다시 불러오다 실패하면 보던 내용을 그대로 둔다
    if (!quiet) loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

function apply(result) {
  authors.value = result
  const next = result.me.githubLogin ?? ''
  if (login.value === savedLogin) login.value = next
  savedLogin = next
}

watch(
  () => [props.teamId, props.projectId],
  () => {
    editing.value = false
    syncError.value = ''
    saveError.value = ''
    loginError.value = ''
    loginSaved.value = false
    authors.value = null
    login.value = ''
    savedLogin = ''
    load()
  },
  { immediate: true },
)

watch(
  () => props.refreshKey,
  () => load({ quiet: true }),
)

const gaps = computed(() => (authors.value?.modules ?? []).filter((m) => m.gap))
// 격차가 없는 모듈도 만든 사람·설명할 수 있는 사람 수를 보인다 (AC95, PR #607 Codex). 격차 모듈은 위 카드로 강조한다
const steadyModules = computed(() => (authors.value?.modules ?? []).filter((m) => !m.gap))
// 합계로 팀원 한 명의 값을 알아낼 수 있으면(#454) 설명할 수 있는 사람 수를 모두 숨겨 격차 카드가 없다
const explainersHidden = computed(() => {
  const modules = authors.value?.modules ?? []
  return modules.length > 0 && modules.every((m) => m.explainerCount === null)
})

/** 요청 중에 다른 팀 프로젝트로 옮겼으면 늦게 온 응답을 버린다 */
function sameTarget(teamId, projectId) {
  return props.teamId === teamId && props.projectId === projectId
}

async function sync() {
  const { teamId, projectId } = props
  syncing.value = true
  syncError.value = ''
  try {
    const result = await syncTeamAuthors(teamId, projectId)
    if (sameTarget(teamId, projectId)) apply(result)
  } catch (error) {
    if (sameTarget(teamId, projectId)) {
      syncError.value = errorMessage(error)
      // 도중에 실패해도 받은 파일까지는 저장된다 (TEAM_027). 그만큼은 바로 보인다
      load({ quiet: true })
    }
  } finally {
    syncing.value = false
  }
}

function startEdit() {
  draftBase = Object.fromEntries(
    authors.value.files.map((f) => [
      f.path,
      f.authors.filter((a) => a.userId !== null).map((a) => a.userId),
    ]),
  )
  draft.value = { ...draftBase }
  saveError.value = ''
  editing.value = true
}

function toggle(path, userId, checked) {
  const current = draft.value[path] ?? []
  draft.value = {
    ...draft.value,
    [path]: checked ? [...new Set([...current, userId])] : current.filter((id) => id !== userId),
  }
}

/** 편집을 시작한 뒤 고른 사람이 달라졌는가 */
function changed(path) {
  const before = draftBase[path] ?? []
  const now = draft.value[path] ?? []
  return before.length !== now.length || now.some((id) => !before.includes(id))
}

async function save() {
  // 확정 파일은 고친 것만, 초안은 고른 사람이 있거나 고친 것만 보낸다. 손대지 않은 확정 파일을 다시 보내면
  // 그사이 다른 팀원이 고친 내용을 덮어쓴다. 아무도 안 고른 GitHub 초안은 그대로 두고, 초안에서 사람을
  // 모두 해제했으면 빈 목록으로 보내 지운다 (PR #607 Codex)
  const files = authors.value.files
    .filter((f) =>
      f.confirmed ? changed(f.path) : (draft.value[f.path] ?? []).length > 0 || changed(f.path),
    )
    .map((f) => ({ path: f.path, userIds: draft.value[f.path] ?? [] }))
  if (files.length === 0) {
    editing.value = false
    return
  }
  const { teamId, projectId } = props
  saving.value = true
  saveError.value = ''
  let saved = 0
  try {
    // 핵심 파일이 바뀌면 이미 저장된 경로까지 30개를 넘을 수 있다. 서버 한도(30개)씩 나눠 차례로 보낸다 (PR #607 Codex)
    let result = null
    for (let i = 0; i < files.length; i += AUTHOR_SAVE_MAX_FILES) {
      result = await saveTeamAuthors(teamId, projectId, files.slice(i, i + AUTHOR_SAVE_MAX_FILES))
      saved++
    }
    if (!sameTarget(teamId, projectId)) return
    apply(result)
    editing.value = false
  } catch (error) {
    if (sameTarget(teamId, projectId)) {
      saveError.value = errorDetails(error)?.files ?? errorMessage(error)
      // 앞 묶음은 저장됐다. 저장된 만큼 다시 불러와 보인다 (편집 중인 선택은 그대로 둔다)
      if (saved > 0) load({ quiet: true })
    }
  } finally {
    saving.value = false
  }
}

async function saveLogin() {
  const { teamId, projectId } = props
  loginSaving.value = true
  loginError.value = ''
  loginSaved.value = false
  try {
    const result = await updateMyGithubLogin(teamId, projectId, login.value)
    if (!sameTarget(teamId, projectId)) return
    login.value = result.githubLogin ?? ''
    savedLogin = login.value
    loginSaved.value = true
    // 초안의 짝은 읽을 때 지금 아이디로 짓는다. 저장한 아이디가 바로 반영되게 다시 불러온다
    load({ quiet: true })
  } catch (error) {
    if (sameTarget(teamId, projectId)) {
      loginError.value = errorDetails(error)?.githubLogin ?? errorMessage(error)
    }
  } finally {
    loginSaving.value = false
  }
}

function authorText(author) {
  if (author.nickname) return author.nickname
  return author.githubLogin ? `@${author.githubLogin} (팀원과 짝 없음)` : '알 수 없음'
}

// AC97 지도 방 구조 보기에 이 팀 프로젝트의 작성 × 이해를 겹친다
const mapLink = computed(() =>
  props.myAnalysisId === null
    ? null
    : roomLink(props.myAnalysisId, 'MAP', {
        tab: 'structure',
        team: String(props.teamId),
        teamProject: String(props.projectId),
      }),
)

function unitLink(unit) {
  return roomLink(unit.analysisId, 'LEARN', { unitId: unit.flowUnitId })
}

function askLink(module) {
  return {
    path: `/teams/${props.teamId}/status`,
    query: {
      tab: 'questions',
      project: String(props.projectId),
      ask: String(module.askUserIds[0]),
      // 팀원 질문의 파일 경로는 300자까지 받는다
      path: module.module.slice(0, 300),
    },
  }
}
</script>

<template>
  <section
    class="flex flex-col gap-4 rounded-md bg-surface p-5 sm:p-7"
    data-component="team-authors"
    aria-labelledby="team-authors-title"
  >
    <div class="flex flex-col gap-1">
      <h2 id="team-authors-title" class="m-0 text-lg font-bold">만든 사람 × 설명할 수 있는 사람</h2>
      <p class="m-0 text-sm text-text-muted">
        AI와 함께 쓴 코드는 커밋한 사람과 이해한 사람이 다를 수 있어요. 만든 사람만 아는 모듈을 찾아
        발표 전에 같이 봐요.
      </p>
    </div>

    <AsyncState :loading="loading" :error="loadError" @retry="load()">
      <template v-if="authors">
        <div class="flex flex-col gap-2" data-section="github-login">
          <template v-if="authors.me.participating">
            <label class="text-sm font-semibold" for="team-github-login">내 GitHub 아이디</label>
            <div class="flex flex-wrap items-center gap-2">
              <input
                id="team-github-login"
                v-model="login"
                type="text"
                maxlength="39"
                autocomplete="off"
                class="rounded-[26px] border-0 bg-field px-5 py-2 min-h-13 min-w-0 flex-[1_1_12rem] text-text sm:max-w-80"
                :aria-invalid="loginError ? 'true' : undefined"
                :aria-describedby="
                  loginError ? 'team-github-login-error' : 'team-github-login-hint'
                "
                data-input="github-login"
              />
              <BaseButton
                size="sm"
                variant="secondary"
                :loading="loginSaving"
                data-action="save-github-login"
                @click="saveLogin"
              >
                저장
              </BaseButton>
              <span v-if="loginSaved" class="text-sm" role="status" data-role="login-saved"
                >저장했어요</span
              >
            </div>
            <p
              v-if="loginError"
              id="team-github-login-error"
              class="m-0 text-sm text-danger"
              role="alert"
            >
              {{ loginError }}
            </p>
            <p v-else id="team-github-login-hint" class="m-0 text-sm text-text-muted">
              커밋 작성자와 나를 짝짓는 데만 써요.
            </p>
          </template>
          <p v-else class="m-0 text-sm text-text-muted" data-role="login-needs-participation">
            내 분석 연결을 켜면 GitHub 아이디를 넣어 커밋 작성자와 짝지을 수 있어요.
          </p>
        </div>

        <div class="flex flex-wrap items-center gap-2" data-section="sync">
          <BaseButton
            v-if="authors.canSync"
            size="sm"
            variant="secondary"
            :loading="syncing"
            loading-label="불러오는 중…"
            data-action="sync-authors"
            @click="sync"
          >
            만든 사람 불러오기 (GitHub)
          </BaseButton>
          <p v-else class="m-0 text-sm text-text-muted" data-role="manual-only">
            GitHub 저장소가 아니라 만든 사람을 직접 지정해요.
          </p>
          <BaseButton
            v-if="!editing && authors.files.length > 0"
            size="sm"
            variant="secondary"
            data-action="edit-authors"
            @click="startEdit"
          >
            확인·수정
          </BaseButton>
          <BaseButton
            v-if="mapLink && authors.modules.length > 0"
            size="sm"
            variant="ghost"
            :to="mapLink"
            data-action="open-map-overlay"
          >
            내 코드 지도에 겹쳐 보기
          </BaseButton>
          <span v-if="authors.syncedAt" class="text-sm text-text-muted" data-role="synced-at">
            마지막으로 불러온 때 {{ formatDateTime(authors.syncedAt) }}
          </span>
        </div>
        <p v-if="syncError" class="m-0 text-sm text-danger" role="alert" data-error="sync">
          {{ syncError }}
        </p>

        <p
          v-if="authors.files.length === 0"
          class="m-0 rounded-[22px] bg-field px-5 py-4 text-text-muted"
          data-role="no-core-files"
        >
          흐름 단원이 있는 분석을 연결하면 핵심 파일이 보여요.
        </p>

        <p
          v-if="explainersHidden"
          class="m-0 text-sm text-text-muted"
          data-role="explainers-hidden"
        >
          합계만 공개한 팀원이 적어, 모듈마다 설명할 수 있는 사람 수는 숨겼어요. 팀원이 "자세히
          공유"를 켜면 보여요.
        </p>

        <ul
          v-if="gaps.length > 0"
          class="m-0 grid list-none gap-3 ps-0 lg:grid-cols-2"
          data-section="gap-cards"
        >
          <li
            v-for="module in gaps"
            :key="module.module"
            class="flex flex-col gap-2 rounded-[22px] bg-surface-2 px-5 py-4"
            :data-gap="module.module"
          >
            <p class="m-0 font-mono text-sm wrap-anywhere" :title="module.module">
              {{ moduleShortName(module.module) }}
            </p>
            <p class="m-0 text-sm">
              만든 사람 {{ module.authorCount }}명 · 설명할 수 있는 사람
              <template v-if="module.explainerCount !== null"
                >{{ module.explainerCount }}명</template
              >
              <template v-else>(인원이 적어 숨김)</template>
            </p>
            <div class="flex flex-wrap gap-2">
              <BaseBadge v-if="module.onlyAuthorsKnow" tone="warning" data-role="only-authors"
                >만든 사람만 아는 모듈</BaseBadge
              >
              <BaseBadge v-if="module.busFactorOne" tone="danger" data-role="bus-factor"
                >발표 버스 팩터 1</BaseBadge
              >
              <BaseBadge v-if="module.explainerCount === 0" tone="danger" data-role="nobody"
                >아직 아무도 설명 못 함</BaseBadge
              >
            </div>
            <div class="flex flex-wrap gap-2">
              <BaseButton
                v-if="module.suggestedFlowUnit"
                size="sm"
                variant="secondary"
                :to="unitLink(module.suggestedFlowUnit)"
                data-action="assign-flow-unit"
              >
                이 흐름 단원 배정 · {{ module.suggestedFlowUnit.title }}
              </BaseButton>
              <BaseButton
                v-if="module.askUserIds.length > 0"
                size="sm"
                variant="secondary"
                :to="askLink(module)"
                data-action="ask-author"
              >
                만든 사람에게 질문
              </BaseButton>
            </div>
          </li>
        </ul>

        <div
          v-if="steadyModules.length > 0"
          class="flex flex-col gap-2"
          data-section="module-counts"
        >
          <h3 class="m-0 text-base font-bold">
            {{ gaps.length > 0 ? '나머지 모듈' : '모듈별 인원' }} ({{ steadyModules.length }})
          </h3>
          <ul class="m-0 flex list-none flex-col ps-0">
            <li
              v-for="module in steadyModules"
              :key="module.module"
              class="flex flex-wrap items-baseline justify-between gap-x-3 gap-y-1 border-b border-border py-2"
              :data-module-count="module.module"
            >
              <span class="font-mono text-sm wrap-anywhere" :title="module.module">
                {{ moduleShortName(module.module) }}
              </span>
              <span class="text-sm text-text-muted">
                만든 사람 {{ module.authorCount }}명 · 설명할 수 있는 사람
                <template v-if="module.explainerCount !== null"
                  >{{ module.explainerCount }}명</template
                >
                <template v-else>(인원이 적어 숨김)</template>
              </span>
            </li>
          </ul>
        </div>

        <div v-if="authors.files.length > 0" class="flex flex-col gap-2" data-section="files">
          <h3 class="m-0 text-base font-bold">핵심 파일 ({{ authors.files.length }})</h3>
          <ul class="m-0 flex list-none flex-col gap-2 ps-0">
            <li
              v-for="file in authors.files"
              :key="file.path"
              class="flex flex-col gap-1 border-b border-border pb-2"
              :data-file="file.path"
            >
              <div class="flex flex-wrap items-center gap-2">
                <span class="font-mono text-xs wrap-anywhere">{{ file.path }}</span>
                <BaseBadge v-if="file.confirmed" tone="success" data-role="confirmed"
                  >확정</BaseBadge
                >
                <BaseBadge v-else-if="file.authors.length > 0" tone="info" data-role="draft"
                  >GitHub 초안</BaseBadge
                >
              </div>
              <fieldset v-if="editing" class="m-0 flex flex-wrap gap-3 border-0 p-0">
                <legend class="sr-only">{{ file.path }} 만든 사람</legend>
                <label
                  v-for="member in members"
                  :key="member.userId"
                  class="inline-flex min-h-11 items-center gap-1 text-sm"
                >
                  <input
                    type="checkbox"
                    class="size-5 accent-primary"
                    :checked="(draft[file.path] ?? []).includes(member.userId)"
                    :data-pick="`${file.path}|${member.userId}`"
                    @change="toggle(file.path, member.userId, $event.target.checked)"
                  />
                  {{ member.nickname }}
                </label>
              </fieldset>
              <p v-else class="m-0 text-sm" data-role="file-authors">
                <template v-if="file.authors.length > 0">
                  <span v-for="(author, i) in file.authors" :key="i"
                    >{{ i > 0 ? ' · ' : '' }}{{ authorText(author)
                    }}<span v-if="author.commits > 0" class="text-text-muted">
                      (커밋 {{ author.commits }})</span
                    ></span
                  >
                </template>
                <span v-else class="text-text-muted">아직 몰라요</span>
              </p>
            </li>
          </ul>
          <div v-if="editing" class="flex flex-wrap items-center gap-2">
            <BaseButton size="sm" :loading="saving" data-action="save-authors" @click="save">
              저장
            </BaseButton>
            <BaseButton
              size="sm"
              variant="ghost"
              data-action="cancel-authors"
              @click="editing = false"
            >
              취소
            </BaseButton>
          </div>
          <p v-if="saveError" class="m-0 text-sm text-danger" role="alert" data-error="save">
            {{ saveError }}
          </p>
        </div>
      </template>
    </AsyncState>
  </section>
</template>
