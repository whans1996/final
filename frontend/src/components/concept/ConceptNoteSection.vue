<script setup>
// SC-10 카드 상세 "내 메모" 절 (WP-13a I8 AC9). 나만 보는 메모를 쓰고 고치고 지운다. 비회원에게는 부모가 그리지 않는다.
// 글은 줄바꿈을 살린 글자로만 보이고(HTML로 해석하지 않음), 고친 내용을 저장하지 않고 떠나면 떠나기 경고가 뜬다 (WP-12a).
import { computed, onMounted, ref } from 'vue'
import { deleteConceptNote, fetchConceptNote, saveConceptNote } from '@/api/concepts'
import { errorDetails, errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { useLeaveGuard } from '@/composables/useLeaveGuard'

const MAX = 2000

const props = defineProps({
  conceptId: { type: Number, required: true },
})

const note = ref(null) // { content, updatedAt } | null(없음)
const loading = ref(true)
const loadError = ref('')
const editing = ref(false)
const draft = ref('')
const saving = ref(false)
const saveError = ref('')
const confirmOpen = ref(false)
const deleting = ref(false)
const removeError = ref('') // 삭제 실패. 조회 실패(loadError, 다시 시도)와 따로 둔다

const length = computed(() => draft.value.length)
const dirty = computed(() => editing.value && draft.value !== (note.value?.content ?? ''))
const canSave = computed(() => draft.value.trim().length > 0 && length.value <= MAX)

const { open: leaveOpen, stay, leave, dialog: leaveDialog } = useLeaveGuard(dirty)

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchConceptNote(props.conceptId)
    note.value = result?.content == null ? null : result
  } catch (error) {
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
  }
}
onMounted(load)

function startEdit() {
  draft.value = note.value?.content ?? ''
  saveError.value = ''
  removeError.value = ''
  editing.value = true
}

function cancelEdit() {
  editing.value = false
  saveError.value = ''
}

function onInput(event) {
  if (saving.value) {
    event.target.value = draft.value
    return
  }
  draft.value = event.target.value
}

async function save() {
  if (!canSave.value) return
  saving.value = true
  saveError.value = ''
  try {
    note.value = await saveConceptNote(props.conceptId, draft.value)
    editing.value = false
  } catch (error) {
    // 실패하면 입력을 지우지 않는다
    saveError.value = errorDetails(error)?.content ?? errorMessage(error)
  } finally {
    saving.value = false
  }
}

async function remove() {
  deleting.value = true
  removeError.value = ''
  try {
    await deleteConceptNote(props.conceptId)
    note.value = null
    confirmOpen.value = false
  } catch (error) {
    confirmOpen.value = false
    removeError.value = errorMessage(error)
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <section class="mt-8 min-w-0" data-section="note">
    <h2 class="mt-0 mb-3 text-lg">내 메모</h2>
    <p class="mt-0 mb-3 text-sm text-text-muted">나만 볼 수 있어요.</p>

    <p v-if="loading" class="m-0 text-text-muted">불러오는 중…</p>

    <form v-else-if="editing" class="grid gap-2" @submit.prevent="save">
      <label class="sr-only" for="concept-note-input">메모</label>
      <!-- WP-13b AC20 (#401): 저장 요청 중에는 잠가서, 보낸 뒤 더 입력한 글이 응답으로 사라지지 않게 한다 -->
      <textarea
        id="concept-note-input"
        :value="draft"
        :readonly="saving"
        name="content"
        rows="5"
        :aria-invalid="length > MAX || undefined"
        aria-describedby="concept-note-count"
        class="w-full rounded-sm border border-border bg-surface px-3 py-2 text-text read-only:bg-bg read-only:text-text-muted"
        @input="onInput"
      />
      <p
        id="concept-note-count"
        class="m-0 text-right text-sm"
        :class="length > MAX ? 'text-danger' : 'text-text-muted'"
        data-field="note-count"
      >
        {{ length }} / {{ MAX }}
      </p>
      <p v-if="saveError" class="m-0 text-sm text-danger" role="alert" data-message="note-error">
        {{ saveError }}
      </p>
      <div class="flex gap-2">
        <BaseButton
          type="submit"
          :loading="saving"
          loading-label="저장 중…"
          :disabled="!canSave"
          data-action="save-note"
        >
          저장
        </BaseButton>
        <BaseButton variant="ghost" data-action="cancel-note" @click="cancelEdit">취소</BaseButton>
      </div>
    </form>

    <div v-else-if="loadError" class="grid justify-items-start gap-2">
      <p class="m-0 text-sm text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-note" @click="load">
        다시 시도
      </BaseButton>
    </div>

    <template v-else>
      <p v-if="removeError" class="mt-0 mb-2 text-sm text-danger" role="alert">
        {{ removeError }}
      </p>
      <div v-if="note" class="grid gap-2">
        <p class="m-0 whitespace-pre-wrap [overflow-wrap:anywhere]" data-field="note-content">
          {{ note.content }}
        </p>
        <div class="flex gap-2">
          <BaseButton variant="secondary" size="sm" data-action="edit-note" @click="startEdit">
            수정
          </BaseButton>
          <BaseButton
            variant="ghost"
            size="sm"
            data-action="delete-note"
            @click="confirmOpen = true"
          >
            삭제
          </BaseButton>
        </div>
      </div>
      <BaseButton v-else variant="secondary" data-action="write-note" @click="startEdit">
        메모 쓰기
      </BaseButton>
    </template>

    <ConfirmDialog
      v-model:open="confirmOpen"
      title="메모를 지울까요?"
      message="지운 메모는 되돌릴 수 없어요."
      confirm-label="삭제"
      danger
      :loading="deleting"
      @confirm="remove"
    />
    <ConfirmDialog v-model:open="leaveOpen" v-bind="leaveDialog" @confirm="leave" @cancel="stay" />
  </section>
</template>
