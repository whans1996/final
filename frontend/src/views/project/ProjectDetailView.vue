<script setup>
// SC-26 프로젝트 상세 (P-1a AC15). 버전별로 묶은 분석, 저장소 프로젝트의 새 커밋 배지(따로 불러온다),
// 새 버전 분석(저장소 "최신 커밋 분석"·ZIP "ZIP 다시 올리기" → /analyses/new?projectId=), 이름 바꾸기,
// 프로젝트 삭제·다른 프로젝트와 합치기 (WP-11 U16 AC11).
// UX-17 (시안 Project 보드): 새 커밋이 있으면 주황 판, 가운데는 최신 분석의 흐름 길, 아래는 버전과 이 코드에 나온 개념.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ArrowRight, ExternalLink, Pencil } from 'lucide-vue-next'
import { fetchAnalysisConcepts } from '@/api/analyses'
import FlowRoutes from '@/components/project/FlowRoutes.vue'
import { roomLink } from '@/utils/codeLink'
import { PROJECT_NAME_MAX, deleteProject, fetchProject, updateProject } from '@/api/projects'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import ProjectMergeDialog from '@/components/project/ProjectMergeDialog.vue'
import LatestCommitBadge from '@/components/project/LatestCommitBadge.vue'
import ProjectVersionList from '@/components/project/ProjectVersionList.vue'
import { SOURCE_LABELS, safeSourceLink } from '@/components/project/projectLabels'
import BackLink from '@/components/common/BackLink.vue'

const route = useRoute()
const router = useRouter()

// 삭제·합치기 (WP-11 U16 AC11)
const deleteOpen = ref(false)
const deleting = ref(false)
const mergeOpen = ref(false)
const manageError = ref('')

const project = ref(null)
const loading = ref(true)
const notFound = ref(false)
const loadError = ref('')

const editing = ref(false)
const nameInput = ref('')
const saving = ref(false)
const renameError = ref('')
const nameError = ref('')

const projectId = computed(() => Number(route.params.id))
const isRepo = computed(() => project.value?.sourceType === 'URL')
const sourceLink = computed(() => safeSourceLink(project.value?.sourceUrl))
const trimmedName = computed(() => nameInput.value.trim())
const canRename = computed(
  () =>
    trimmedName.value.length > 0 && trimmedName.value.length <= PROJECT_NAME_MAX && !saving.value,
)

// 다른 프로젝트로 옮기면 이전 요청을 취소하고 늦게 온 응답은 버린다 (V-4)
const latest = useLatestRequest()

async function load(id) {
  const request = latest.begin()
  loading.value = true
  notFound.value = false
  loadError.value = ''
  try {
    const result = await fetchProject(id, { signal: request.signal })
    if (!request.isCurrent()) return
    project.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    if (errorCode(error) === 'PROJECT_404') notFound.value = true
    else loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(
  projectId,
  (id) => {
    // 상세가 아닌 주소로 나가는 중이면 params.id가 없어 NaN이 된다
    if (!Number.isInteger(id)) return
    project.value = null
    cancelRename()
    load(id)
  },
  { immediate: true },
)

// ── UX-17 최신 분석의 흐름·개념 (덧붙이는 정보라 실패하면 그 칸만 숨긴다) ──
const commitStatus = ref(null)
const isNew = computed(() => isRepo.value && commitStatus.value === 'NEW_COMMIT')
const latestDone = computed(() => {
  const order = new Map((project.value?.versions ?? []).map((v, i) => [v.id, i]))
  return (project.value?.analyses ?? [])
    .filter((a) => a.status === 'DONE')
    .sort(
      (a, b) => (order.get(a.versionId) ?? 99) - (order.get(b.versionId) ?? 99) || b.id - a.id,
    )[0]
})
const flowSummary = ref(null)
const CONCEPT_MAX = 10
const concepts = ref([])
watch(
  () => latestDone.value?.id,
  async (id) => {
    concepts.value = []
    flowSummary.value = null
    if (id == null) return
    try {
      const data = await fetchAnalysisConcepts(id)
      if (latestDone.value?.id !== id) return
      const seen = new Map()
      for (const item of data?.items ?? []) {
        if (item.concept) seen.set(item.concept.id, item.concept)
      }
      concepts.value = [...seen.values()]
    } catch {
      concepts.value = []
    }
  },
)

async function onDelete() {
  if (deleting.value) return
  deleting.value = true
  manageError.value = ''
  try {
    await deleteProject(project.value.id)
    deleteOpen.value = false
    await router.push({ name: 'projects' })
  } catch (error) {
    deleteOpen.value = false
    manageError.value = errorMessage(error)
  } finally {
    deleting.value = false
  }
}

function onMerged(detail) {
  router.push({ name: 'project-detail', params: { id: detail.id } })
}

function startRename() {
  nameInput.value = project.value.name
  renameError.value = ''
  nameError.value = ''
  editing.value = true
}

function cancelRename() {
  editing.value = false
  renameError.value = ''
  nameError.value = ''
}

async function onRename() {
  if (!canRename.value) return
  const id = project.value.id
  saving.value = true
  renameError.value = ''
  nameError.value = ''
  try {
    const result = await updateProject(id, { name: trimmedName.value })
    if (project.value?.id !== result.id) return
    project.value = { ...project.value, name: result.name }
    editing.value = false
  } catch (error) {
    // 저장 중에 다른 프로젝트로 옮겼으면 그 화면에 이전 프로젝트의 오류를 띄우지 않는다
    if (project.value?.id !== id) return
    const details = errorDetails(error)
    if (details.name) nameError.value = details.name
    else renameError.value = errorMessage(error)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="flex flex-col gap-5 pt-3 pb-8 sm:gap-6">
    <BackLink class="-mb-3" :to="{ name: 'projects' }" data-action="back">내 프로젝트</BackLink>

    <p
      v-if="notFound"
      class="rounded-md bg-surface px-4 py-6 text-center text-text-muted"
      data-message="not-found"
    >
      프로젝트를 찾을 수 없어요.
    </p>

    <AsyncState v-else :loading="loading" :error="loadError" @retry="load(projectId)">
      <template v-if="project">
        <header class="flex flex-col gap-3">
          <div v-if="!editing" class="flex flex-wrap items-center justify-between gap-x-6 gap-y-3">
            <div class="flex min-w-0 flex-[1_1_300px] flex-col gap-1">
              <h1 class="m-0 text-xl font-black sm:text-2xl min-w-0 wrap-anywhere">
                {{ project.name }}
              </h1>
              <div class="flex flex-wrap items-center gap-x-3 text-sm text-text-muted">
                <span>{{ SOURCE_LABELS[project.sourceType] ?? project.sourceType }}</span>
                <a
                  v-if="sourceLink"
                  :href="sourceLink"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="inline-flex min-h-11 items-center gap-1 wrap-anywhere"
                  data-action="source"
                >
                  {{ sourceLink }}
                  <ExternalLink class="size-3.5 shrink-0" aria-hidden="true" />
                </a>
              </div>
            </div>
            <div class="flex flex-wrap items-center gap-2">
              <BaseButton variant="ghost" size="sm" data-action="rename" @click="startRename">
                <Pencil class="size-4" aria-hidden="true" />
                이름 바꾸기
              </BaseButton>
              <BaseButton
                variant="secondary"
                :to="{ name: 'project-interview', params: { id: project.id } }"
                data-action="interview"
              >
                면접 준비
              </BaseButton>
            </div>
          </div>

          <form
            v-else
            class="flex flex-col gap-2 rounded-md bg-surface p-5 sm:p-7"
            data-form="rename"
            novalidate
            @submit.prevent="onRename"
          >
            <label for="project-name" class="text-sm font-semibold">프로젝트 이름</label>
            <div class="flex flex-wrap items-center gap-2">
              <input
                id="project-name"
                v-model="nameInput"
                name="name"
                type="text"
                :maxlength="PROJECT_NAME_MAX"
                autocomplete="off"
                class="rounded-[26px] border-0 bg-field px-5 py-2 min-h-13 min-w-0 flex-1 text-text aria-[invalid=true]:ring-2 aria-[invalid=true]:ring-danger focus-visible:outline-2 focus-visible:outline-primary"
                :aria-invalid="nameError ? 'true' : undefined"
                :aria-describedby="nameError ? 'project-name-error' : undefined"
              />
              <BaseButton type="submit" :disabled="!canRename" :loading="saving">저장</BaseButton>
              <BaseButton variant="secondary" data-action="cancel-rename" @click="cancelRename">
                취소
              </BaseButton>
            </div>
            <p
              v-if="nameError"
              id="project-name-error"
              class="text-sm text-danger"
              data-error="name"
            >
              {{ nameError }}
            </p>
            <p v-if="renameError" class="text-sm text-danger" role="alert">{{ renameError }}</p>
          </form>
        </header>

        <section
          class="flex flex-wrap items-center justify-between gap-4 rounded-md px-5 py-5 sm:px-7"
          :class="isNew ? 'bg-way text-on-way' : 'bg-surface'"
          data-section="new-version"
        >
          <div class="flex min-w-0 flex-[1_1_280px] flex-col gap-1">
            <LatestCommitBadge
              v-if="isRepo"
              :project-id="project.id"
              @status="commitStatus = $event"
            />
            <p v-if="!isNew" class="m-0">코드를 고쳤다면 새 버전으로 다시 분석해요.</p>
          </div>
          <BaseButton
            :to="{ name: 'analysis-new', query: { projectId: String(project.id) } }"
            :variant="isNew ? 'primary' : 'secondary'"
            :class="{ 'bg-night! text-night-text!': isNew }"
            data-action="new-version"
          >
            {{ isRepo ? '최신 커밋 분석' : 'ZIP 다시 올리기' }}
            <ArrowRight class="size-5" stroke-width="3" aria-hidden="true" />
          </BaseButton>
        </section>

        <section
          v-if="latestDone"
          v-show="flowSummary?.total"
          class="flex flex-col gap-3 rounded-md bg-surface p-5 sm:p-7"
          data-section="flows"
        >
          <div class="flex flex-wrap items-center justify-between gap-3">
            <h2 class="m-0 text-lg font-bold sm:text-[1.5rem]">
              설명할 수 있는 흐름 {{ flowSummary?.explained ?? 0 }} / {{ flowSummary?.total ?? 0 }}
            </h2>
            <BaseButton
              variant="secondary"
              :to="roomLink(latestDone.id, 'MAP')"
              data-action="open-map"
            >
              지도 열기<ArrowRight class="size-5" stroke-width="3" aria-hidden="true" />
            </BaseButton>
          </div>
          <FlowRoutes
            :key="latestDone.id"
            :analysis-id="latestDone.id"
            :limit="5"
            @loaded="flowSummary = $event"
          />
        </section>

        <ConfirmDialog
          v-model:open="deleteOpen"
          title="프로젝트를 지울까요?"
          :message="`분석 ${project.analyses.length}개가 모두 지워져요. 되돌릴 수 없어요.`"
          confirm-label="삭제"
          danger
          :loading="deleting"
          data-dialog="delete-project"
          @confirm="onDelete"
        />
        <ProjectMergeDialog v-model:open="mergeOpen" :project="project" @merged="onMerged" />

        <div
          class="grid items-start gap-5"
          :class="{ 'lg:grid-cols-[minmax(0,1.2fr)_minmax(0,1fr)]': concepts.length }"
        >
          <section class="flex flex-col gap-3 rounded-md bg-surface p-5 sm:p-7">
            <h2 class="m-0 text-lg font-bold sm:text-[1.5rem]">버전</h2>
            <ProjectVersionList :versions="project.versions" :analyses="project.analyses" />
          </section>
          <section
            v-if="concepts.length"
            class="flex flex-col gap-4 rounded-md bg-surface p-5 sm:p-7"
            data-section="concepts"
          >
            <h2 class="m-0 text-lg font-bold sm:text-[1.5rem]">이 코드에 나온 개념</h2>
            <div class="flex flex-wrap gap-2">
              <RouterLink
                v-for="concept in concepts.slice(0, CONCEPT_MAX)"
                :key="concept.id"
                :to="{ name: 'concept-detail', params: { id: concept.id } }"
                class="flex min-h-11 items-center rounded-full bg-field px-4 py-1.5 font-semibold text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
                :data-concept-id="concept.id"
                >{{ concept.name }}</RouterLink
              >
            </div>
            <RouterLink
              v-if="concepts.length > CONCEPT_MAX"
              :to="roomLink(latestDone.id, 'LEARN', { tab: 'concepts' })"
              class="flex min-h-11 items-center self-start font-semibold text-text"
              >개념 {{ concepts.length }}개 모두 보기</RouterLink
            >
          </section>
        </div>

        <div class="flex flex-wrap items-center gap-2" data-section="project-manage">
          <BaseButton variant="ghost" size="sm" data-action="merge" @click="mergeOpen = true">
            다른 프로젝트와 합치기
          </BaseButton>
          <!-- UX-1: 합치기와 같은 모양이라 지우는 버튼인지 구분되지 않았다 → 빨간 글자 -->
          <BaseButton
            variant="danger-outline"
            size="sm"
            data-action="delete-project"
            @click="((manageError = ''), (deleteOpen = true))"
          >
            프로젝트 삭제
          </BaseButton>
        </div>
        <p v-if="manageError" class="text-sm text-danger" role="alert" data-message="manage-error">
          {{ manageError }}
        </p>
      </template>
    </AsyncState>
  </section>
</template>
