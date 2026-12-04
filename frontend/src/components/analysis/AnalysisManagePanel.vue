<script setup>
// SC-07 주인 "관리" 영역 (F-19 AC13). 제목·메모 수정, 공개 토글(DONE만), 삭제(DONE·FAILED만).
// detail.status는 상세를 불러온 뒤 바뀔 수 있으므로 부모가 최신 상태를 넣어 준다.
import { computed, ref } from 'vue'
import { deleteAnalysis, updateAnalysis, updateVisibility } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'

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

async function toggleVisibility() {
  const previous = isPublic.value
  const next = !previous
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

async function remove() {
  if (!window.confirm(DELETE_CONFIRM)) return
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
        <BaseButton type="submit" size="sm" data-action="save" :disabled="saving">
          {{ saving ? '저장 중…' : '저장' }}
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
          @change="toggleVisibility"
        />
        <span>공개</span>
      </label>

      <BaseButton
        v-if="canDelete"
        variant="danger"
        size="sm"
        data-action="delete"
        :disabled="deleting"
        @click="remove"
      >
        {{ deleting ? '삭제 중…' : '삭제' }}
      </BaseButton>
    </div>

    <p v-if="!editing" class="text-sm text-text-muted" data-message="visibility-hint">
      {{
        isDone
          ? '공개하면 팔로워 피드와 게시글 첨부에서 보이고, 로그인한 다른 회원도 이 분석의 코드와 설명을 읽을 수 있습니다.'
          : '분석이 끝난 뒤에 공개할 수 있습니다.'
      }}
    </p>
    <p v-if="visibilityError" class="text-danger" role="alert" data-error="visibility">
      {{ visibilityError }}
    </p>
    <p v-if="deleteError" class="text-danger" role="alert" data-error="delete">
      {{ deleteError }}
    </p>
  </section>
</template>
