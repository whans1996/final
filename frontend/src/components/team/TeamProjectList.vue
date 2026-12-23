<script setup>
// SC-23 "팀 프로젝트 {n}/3" 영역 (T-1a AC12). 멤버는 목록과 "열기"(SC-29), 팀장은 주소 등록·삭제까지.
// 삭제는 askConfirm(앱 공통 ConfirmDialog, UC-9 U3)으로 확인한다 (팀 상세 자체의 넘기기·떠나기·내보내기는 WP-10 #395에서 ConfirmDialog로 옮겼다. 하위 영역은 그대로).
import { computed, ref, watch } from 'vue'
import { FolderGit2 } from 'lucide-vue-next'
import {
  MAX_TEAM_PROJECTS,
  createTeamProject,
  deleteTeamProject,
  fetchTeamProjects,
} from '@/api/teams'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { askConfirm } from '@/composables/useConfirmDialog'

const props = defineProps({
  teamId: { type: Number, required: true },
  isOwner: { type: Boolean, default: false },
})

const projects = ref([])
const loading = ref(true)
const loadError = ref('')

const sourceUrl = ref('')
const creating = ref(false)
const createError = ref('')
const deletingId = ref(null)
const deleteError = ref('')

const full = computed(() => projects.value.length >= MAX_TEAM_PROJECTS)
const canCreate = computed(
  () => sourceUrl.value.trim().length > 0 && !creating.value && !full.value,
)

// 다른 팀으로 옮기면 이전 요청을 취소하고 늦게 온 응답은 버린다 (V-4)
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchTeamProjects(props.teamId, { signal: request.signal })
    if (!request.isCurrent()) return
    projects.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(
  () => props.teamId,
  () => {
    projects.value = []
    sourceUrl.value = ''
    createError.value = ''
    deleteError.value = ''
    load()
  },
  { immediate: true },
)

async function onCreate() {
  if (!canCreate.value) return
  const teamId = props.teamId
  creating.value = true
  createError.value = ''
  try {
    await createTeamProject(teamId, sourceUrl.value.trim())
    if (teamId !== props.teamId) return
    sourceUrl.value = ''
    await load()
  } catch (error) {
    if (teamId !== props.teamId) return
    const fieldError = errorCode(error) === 'COMMON_400' ? errorDetails(error).sourceUrl : null
    createError.value = fieldError || errorMessage(error)
  } finally {
    creating.value = false
  }
}

async function onDelete(project) {
  if (
    !(await askConfirm(
      '이 팀 프로젝트와 팀원의 담당 폴더를 삭제할까요? 각자의 분석과 풀이 기록은 남아요.',
    ))
  )
    return
  const teamId = props.teamId
  deletingId.value = project.id
  deleteError.value = ''
  try {
    await deleteTeamProject(teamId, project.id)
    if (teamId === props.teamId) await load()
  } catch (error) {
    if (teamId === props.teamId) deleteError.value = errorMessage(error)
  } finally {
    deletingId.value = null
  }
}

defineExpose({ load })
</script>

<template>
  <section
    class="flex min-w-0 flex-col gap-3 rounded-md bg-surface p-5 sm:p-7"
    data-section="team-projects"
  >
    <h2 class="m-0 text-lg font-bold" data-role="project-count">
      팀 프로젝트 {{ projects.length }}/{{ MAX_TEAM_PROJECTS }}
    </h2>

    <AsyncState :loading="loading" :error="loadError" @retry="load">
      <p
        v-if="projects.length === 0"
        class="m-0 rounded-[22px] bg-field px-5 py-4 text-text-muted"
        data-role="empty"
      >
        {{
          isOwner
            ? '팀이 함께 만드는 저장소를 등록해 보세요.'
            : '팀장이 저장소를 등록하면 여기에 보여요.'
        }}
      </p>

      <ul v-else class="m-0 flex list-none flex-col ps-0">
        <li
          v-for="p in projects"
          :key="p.id"
          class="border-t-2 border-border py-3 first:border-t-0"
          :data-project="p.id"
        >
          <div class="flex flex-wrap items-center gap-3">
            <FolderGit2 class="size-5 shrink-0 text-primary" aria-hidden="true" />
            <div class="flex min-w-0 flex-1 flex-col gap-0.5">
              <strong class="wrap-anywhere">{{ p.name }}</strong>
              <span class="text-sm text-text-muted wrap-anywhere">{{ p.sourceUrl }}</span>
              <span class="text-sm text-text-muted" data-role="analyzed">
                {{ p.analyzedMemberCount }}/{{ p.memberCount }}명 분석
              </span>
            </div>
            <div class="flex flex-wrap gap-2">
              <BaseButton
                size="sm"
                variant="secondary"
                :to="{ name: 'team-project', params: { id: teamId, projectId: p.id } }"
                data-action="open-project"
              >
                열기
              </BaseButton>
              <BaseButton
                v-if="isOwner"
                size="sm"
                variant="secondary"
                data-action="delete-project"
                :loading="deletingId === p.id"
                :disabled="deletingId !== null"
                @click="onDelete(p)"
              >
                삭제
              </BaseButton>
            </div>
          </div>
        </li>
      </ul>
    </AsyncState>
    <p v-if="deleteError" class="text-sm text-danger" role="alert" data-error="delete-project">
      {{ deleteError }}
    </p>

    <form
      v-if="isOwner && !loading && !loadError"
      class="flex flex-col gap-2"
      data-form="create-project"
      novalidate
      @submit.prevent="onCreate"
    >
      <label for="team-project-url" class="text-sm font-semibold">저장소 주소</label>
      <div class="flex flex-wrap items-center gap-2">
        <input
          id="team-project-url"
          v-model="sourceUrl"
          type="url"
          name="sourceUrl"
          placeholder="https://github.com/owner/repo"
          maxlength="500"
          autocomplete="off"
          class="rounded-[26px] border-0 bg-field px-5 py-2 min-h-13 min-w-0 flex-1 text-text aria-[invalid=true]:ring-2 aria-[invalid=true]:ring-danger focus-visible:outline-2 focus-visible:outline-primary"
          :disabled="full"
          :aria-invalid="createError ? 'true' : undefined"
          :aria-describedby="createError ? 'team-project-url-error' : undefined"
        />
        <BaseButton
          type="submit"
          variant="secondary"
          data-action="create-project"
          :disabled="!canCreate"
          :loading="creating"
        >
          등록
        </BaseButton>
      </div>
      <p
        v-if="createError"
        id="team-project-url-error"
        class="text-sm text-danger"
        data-error="create-project"
      >
        {{ createError }}
      </p>
    </form>
  </section>
</template>
