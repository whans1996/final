<script setup>
// SC-07 주인 "관리" 영역 (F-19 AC13). 제목·메모 수정, 공개 토글(DONE만), 삭제(DONE·FAILED만).
// detail.status는 상세를 불러온 뒤 바뀔 수 있으므로 부모가 최신 상태를 넣어 준다.
// 공개로 켤 때는 바로 PATCH하지 않고 확인 창에서 공개 전 미리보기(남에게 보일 파일·가린 값·선별 밖 수)를 보인 뒤
// "공개하기"를 눌러야 PATCH한다. 미리보기를 못 받으면 확인 버튼이 "다시 불러오기"가 되어 공개하지 않는다 (WP-1 AC8).
// 비공개로 끌 때도 확인 창("남과 비회원이 더는 못 봐요. 비밀 링크는 그대로 열려요")을 거친다 (WP-1 AC15).
// "공유 범위"는 비공개 / 링크 있는 사람(활성 n개) / 공개 3단계로 지금 상태를 보여 주고, DONE이면 비밀 링크를 관리한다 (AC20).
import { computed, ref } from 'vue'
import {
  deleteAnalysis,
  fetchVisibilityPreview,
  updateAnalysis,
  updateVisibility,
} from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { layerLabel } from '@/utils/layers'
import AnalysisShareLinks from '@/components/analysis/AnalysisShareLinks.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import FormField from '@/components/common/FormField.vue'
import { askConfirm } from '@/composables/useConfirmDialog'

const TITLE_MAX = 100
const MEMO_MAX = 1000
const DELETE_CONFIRM = '이 분석을 삭제할까요? 퀴즈 풀이 기록은 남습니다.'

const props = defineProps({
  detail: { type: Object, required: true },
})

const emit = defineEmits(['updated', 'deleted'])

const editing = ref(false)
const title = ref('')
const memo = ref('')
const saving = ref(false)
const saveError = ref('')

const isPublic = ref(props.detail.isPublic)
const toggling = ref(false)
const visibilityError = ref('')

const confirmOpen = ref(false)
const preview = ref(null)
const previewLoading = ref(false)
const previewError = ref('')
const publishing = ref(false)
const confirmLabel = computed(() => {
  if (previewLoading.value) return '불러오는 중…'
  return previewError.value ? '다시 불러오기' : '공개하기'
})

const unpublishOpen = ref(false)
const unpublishing = ref(false)

const activeLinkCount = ref(0)
const SCOPES = [
  { value: 'PRIVATE', label: '비공개' },
  { value: 'LINK', label: '링크 있는 사람' },
  { value: 'PUBLIC', label: '공개' },
]
const shareScope = computed(() => {
  if (isPublic.value) return 'PUBLIC'
  return activeLinkCount.value > 0 ? 'LINK' : 'PRIVATE'
})

const deleting = ref(false)
const deleteError = ref('')

const isDone = computed(() => props.detail.status === 'DONE')
const canDelete = computed(() => ['DONE', 'FAILED'].includes(props.detail.status))

function startEdit() {
  title.value = props.detail.title ?? ''
  memo.value = props.detail.memo ?? ''
  saveError.value = ''
  editing.value = true
}

async function save() {
  saving.value = true
  saveError.value = ''
  try {
    const result = await updateAnalysis(props.detail.id, { title: title.value, memo: memo.value })
    editing.value = false
    emit('updated', result)
  } catch (error) {
    saveError.value = errorMessage(error)
  } finally {
    saving.value = false
  }
}

async function setVisibility(next) {
  const previous = isPublic.value
  isPublic.value = next
  toggling.value = true
  visibilityError.value = ''
  try {
    const result = await updateVisibility(props.detail.id, next)
    isPublic.value = result.isPublic
    emit('updated', { isPublic: result.isPublic })
  } catch (error) {
    isPublic.value = previous
    visibilityError.value = errorMessage(error)
  } finally {
    toggling.value = false
  }
}

function onVisibilityChange(event) {
  if (isPublic.value) {
    // 확인 전에는 스위치를 끄지 않는다 (취소하면 그대로)
    event.target.checked = true
    visibilityError.value = ''
    unpublishOpen.value = true
    return
  }
  // 확인 전에는 스위치를 켜지 않는다 (취소하면 그대로)
  event.target.checked = false
  visibilityError.value = ''
  confirmOpen.value = true
  loadPreview()
}

async function loadPreview() {
  preview.value = null
  previewError.value = ''
  previewLoading.value = true
  try {
    preview.value = await fetchVisibilityPreview(props.detail.id)
  } catch (error) {
    previewError.value = errorMessage(error)
  } finally {
    previewLoading.value = false
  }
}

async function confirmPublish() {
  if (previewLoading.value) return
  if (!preview.value) {
    loadPreview()
    return
  }
  publishing.value = true
  await setVisibility(true)
  publishing.value = false
  confirmOpen.value = false
}

async function confirmUnpublish() {
  unpublishing.value = true
  await setVisibility(false)
  unpublishing.value = false
  unpublishOpen.value = false
}

async function remove() {
  if (!(await askConfirm(DELETE_CONFIRM))) return
  deleting.value = true
  deleteError.value = ''
  try {
    await deleteAnalysis(props.detail.id)
    emit('deleted')
  } catch (error) {
    deleteError.value = errorMessage(error)
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <!-- BaseCard 대신 토큰 클래스: 분석 상세 머리 아래 얇은 관리 줄이라 그림자·큰 반경 없는 상자로 둔다 -->
  <section
    class="flex flex-col gap-2 rounded-sm border border-border bg-surface px-4 py-3"
    aria-label="분석 관리"
  >
    <form v-if="editing" class="flex flex-col gap-3" data-form="edit" @submit.prevent="save">
      <FormField v-slot="{ id }" label="제목">
        <input
          :id="id"
          v-model="title"
          type="text"
          name="title"
          data-field="title"
          class="box-border w-full rounded-sm border border-border bg-surface p-2 text-text"
        />
        <span class="self-end text-sm text-text-muted" data-counter="title"
          >{{ title.length }}/{{ TITLE_MAX }}</span
        >
      </FormField>
      <FormField v-slot="{ id }" label="메모">
        <textarea
          :id="id"
          v-model="memo"
          name="memo"
          rows="4"
          data-field="memo"
          class="box-border w-full resize-y rounded-sm border border-border bg-surface p-2 text-text"
        ></textarea>
        <span class="self-end text-sm text-text-muted" data-counter="memo"
          >{{ memo.length }}/{{ MEMO_MAX }}</span
        >
      </FormField>
      <p v-if="saveError" class="text-danger" role="alert" data-error="save">{{ saveError }}</p>
      <div class="flex flex-wrap items-center gap-2">
        <BaseButton
          type="submit"
          size="sm"
          data-action="save"
          :loading="saving"
          loading-label="저장 중…"
        >
          저장
        </BaseButton>
        <BaseButton
          variant="secondary"
          size="sm"
          data-action="cancel-edit"
          :disabled="saving"
          @click="editing = false"
        >
          취소
        </BaseButton>
      </div>
    </form>

    <div v-else class="flex flex-wrap items-center gap-2">
      <BaseButton variant="secondary" size="sm" data-action="edit" @click="startEdit">
        제목·메모 수정
      </BaseButton>

      <label class="inline-flex items-center gap-1 font-semibold">
        <input
          type="checkbox"
          role="switch"
          class="accent-primary"
          data-action="visibility"
          :checked="isPublic"
          :disabled="!isDone || toggling"
          @change="onVisibilityChange"
        />
        <span>공개</span>
      </label>

      <BaseButton
        v-if="canDelete"
        variant="danger"
        size="sm"
        data-action="delete"
        :loading="deleting"
        loading-label="삭제 중…"
        @click="remove"
      >
        삭제
      </BaseButton>
    </div>

    <p v-if="!editing" class="text-sm text-text-muted" data-message="visibility-hint">
      {{
        isDone
          ? '공개하면 팔로워 피드와 게시글 첨부에서 보이고, 로그인하지 않은 사람도 주소로 이 분석의 설명과 고른 파일의 코드를 읽을 수 있어요.'
          : '분석이 끝난 뒤에 공개할 수 있습니다.'
      }}
    </p>
    <div
      v-if="!editing && isDone"
      class="flex flex-col gap-2 border-t border-border pt-2"
      data-section="share-scope"
    >
      <div class="flex flex-wrap items-center gap-2 text-sm">
        <span class="font-semibold">공유 범위</span>
        <ol class="m-0 flex list-none flex-wrap gap-1 p-0" aria-label="공유 범위 단계">
          <li
            v-for="scope in SCOPES"
            :key="scope.value"
            class="rounded-full border px-2 py-0.5"
            :class="
              shareScope === scope.value
                ? 'border-primary bg-primary-soft font-semibold text-primary'
                : 'border-border text-text-muted'
            "
            :data-scope="scope.value"
            :aria-current="shareScope === scope.value ? 'step' : undefined"
          >
            {{ scope.label
            }}<template v-if="scope.value === 'LINK'"> (활성 {{ activeLinkCount }}개)</template>
          </li>
        </ol>
      </div>
      <AnalysisShareLinks :analysis-id="detail.id" @change="activeLinkCount = $event" />
    </div>

    <p v-if="visibilityError" class="text-danger" role="alert" data-error="visibility">
      {{ visibilityError }}
    </p>
    <p v-if="deleteError" class="text-danger" role="alert" data-error="delete">
      {{ deleteError }}
    </p>

    <ConfirmDialog
      v-model:open="unpublishOpen"
      title="이 분석을 비공개로 바꿀까요?"
      message="남과 비회원이 더는 못 봐요. 비밀 링크는 그대로 열려요."
      confirm-label="비공개로 바꾸기"
      :loading="unpublishing"
      @confirm="confirmUnpublish"
    />

    <ConfirmDialog
      v-model:open="confirmOpen"
      title="이 분석을 공개할까요?"
      message="공개하면 로그인하지 않은 사람도 주소로 이 분석의 설명과 아래 파일의 코드를 볼 수 있어요."
      :confirm-label="confirmLabel"
      :loading="publishing"
      @confirm="confirmPublish"
    >
      <p v-if="previewLoading" class="m-0 text-sm text-text-muted" role="status">
        남에게 보일 파일을 확인하는 중…
      </p>
      <p v-else-if="previewError" class="m-0 text-sm text-danger" role="alert" data-error="preview">
        {{ previewError }} 확인하지 못해 공개하지 않았어요.
      </p>
      <div
        v-else-if="preview"
        class="flex flex-col gap-2 text-sm"
        data-section="visibility-preview"
      >
        <p class="m-0 font-semibold">남에게 보일 파일 {{ preview.files.length }}개</p>
        <ul class="m-0 flex max-h-60 list-none flex-col gap-1 overflow-y-auto p-0">
          <li
            v-for="file in preview.files"
            :key="file.fileId"
            class="flex flex-wrap items-baseline gap-x-2 rounded-sm bg-bg px-2 py-1"
            :data-preview-file="file.fileId"
          >
            <span v-if="file.layer" class="text-xs text-text-muted">{{
              layerLabel(file.layer)
            }}</span>
            <FilePath class="min-w-0 wrap-anywhere" :path="file.path" />
            <span v-if="file.redactedCount > 0" class="text-xs font-semibold text-warning">
              가린 값 {{ file.redactedCount }}개
            </span>
          </li>
        </ul>
        <p v-if="preview.redactedCount > 0" class="m-0 text-text-muted" data-preview="redacted">
          비밀번호·키처럼 보이는 값 {{ preview.redactedCount }}개는 [REDACTED]로 가려져 보여요.
        </p>
        <p v-if="preview.hiddenFileCount > 0" class="m-0 text-text-muted" data-preview="hidden">
          설명하지 않은 {{ preview.hiddenFileCount }}개 파일은 남에게 보이지 않아요.
        </p>
      </div>
    </ConfirmDialog>
  </section>
</template>
