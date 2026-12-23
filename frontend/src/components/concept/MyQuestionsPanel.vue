<script setup>
// SC-10 카드 상세 "내 문항" 절 (WP-7 AC13, I5). 나만 보는 OX·4지선다 문항을 만들고 고치고 지운다 (카드마다 20개).
// 만든 문항은 오늘 복습에서 그 카드를 펼칠 때 풀어 본다 (저장하지 않음). 비회원에게는 부모가 그리지 않는다.
import StateIcon from '@/components/common/StateIcon.vue'
import { computed, onMounted, ref } from 'vue'
import {
  createMyQuestion,
  deleteMyQuestion,
  fetchMyQuestions,
  updateMyQuestion,
} from '@/api/concepts'
import { errorDetails, errorMessage } from '@/api/http'
import { askConfirm } from '@/composables/useConfirmDialog'
import BaseButton from '@/components/common/BaseButton.vue'
import InlineCode from '@/components/common/InlineCode.vue'

const LIMIT = 20
const OX_CHOICES = ['맞다', '아니다']

const props = defineProps({
  conceptId: { type: Number, required: true },
})

const items = ref([])
const loading = ref(true)
const loadError = ref('')
/** 편집 중인 문항 id, 새 문항이면 'new', 닫혀 있으면 null */
const editingId = ref(null)
const form = ref(null)
const saving = ref(false)
const formError = ref('')
/** 서버 400 details (question·choices·answerIndex·explanation → 사유) */
const fieldErrors = ref({})
const busyId = ref(null)
const rowError = ref('')

const full = computed(() => items.value.length >= LIMIT)

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    items.value = (await fetchMyQuestions(props.conceptId)).items
  } catch (error) {
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
  }
}

onMounted(load)

function blank() {
  return { type: 'OX', question: '', choices: [...OX_CHOICES], answerIndex: 0, explanation: '' }
}

function startNew() {
  form.value = blank()
  formError.value = ''
  fieldErrors.value = {}
  editingId.value = 'new'
}

function startEdit(item) {
  form.value = { ...item, choices: [...item.choices], explanation: item.explanation ?? '' }
  formError.value = ''
  fieldErrors.value = {}
  editingId.value = item.id
}

/** 유형을 바꾸면 선지 칸 수를 맞춘다 (OX는 맞다·아니다로 채움) */
function changeType(type) {
  const choices =
    type === 'OX' ? [...OX_CHOICES] : [...form.value.choices, '', '', '', ''].slice(0, 4)
  form.value = {
    ...form.value,
    type,
    choices,
    answerIndex: Math.min(form.value.answerIndex, choices.length - 1),
  }
}

async function save() {
  const body = {
    type: form.value.type,
    question: form.value.question.trim(),
    choices: form.value.choices.map((c) => c.trim()),
    answerIndex: form.value.answerIndex,
    explanation: form.value.explanation.trim() || null,
  }
  saving.value = true
  formError.value = ''
  fieldErrors.value = {}
  try {
    if (editingId.value === 'new') {
      items.value = [...items.value, await createMyQuestion(props.conceptId, body)]
    } else {
      const saved = await updateMyQuestion(props.conceptId, editingId.value, body)
      items.value = items.value.map((item) => (item.id === saved.id ? saved : item))
    }
    editingId.value = null
  } catch (error) {
    formError.value = errorMessage(error)
    fieldErrors.value = errorDetails(error)
  } finally {
    saving.value = false
  }
}

async function remove(item) {
  if (!(await askConfirm('이 문항을 지울까요? 되돌릴 수 없어요.', { confirmLabel: '지우기' })))
    return
  busyId.value = item.id
  rowError.value = ''
  try {
    await deleteMyQuestion(props.conceptId, item.id)
    items.value = items.value.filter((candidate) => candidate.id !== item.id)
  } catch (error) {
    rowError.value = errorMessage(error)
  } finally {
    busyId.value = null
  }
}
</script>

<template>
  <section class="mt-8 min-w-0" data-section="my-questions">
    <h2 class="mt-0 mb-1 text-lg font-bold">내 문항</h2>
    <p class="mt-0 mb-3 flex flex-wrap gap-x-2 text-sm text-text-muted">
      <span>나만 볼 수 있고, 오늘 복습에서 이 카드를 펼치면 풀어 볼 수 있어요.</span>
      <span v-if="!loading && !loadError" data-role="my-question-count"
        >{{ items.length }} / {{ LIMIT }}</span
      >
    </p>

    <p v-if="loading" class="m-0 text-text-muted">불러오는 중…</p>
    <div v-else-if="loadError" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" @click="load">다시 시도</BaseButton>
    </div>

    <template v-else>
      <p
        v-if="items.length === 0 && editingId === null"
        class="m-0 text-sm"
        data-message="my-questions-empty"
      >
        헷갈리는 부분을 직접 문항을 만들어 두면 복습할 때 풀어 볼 수 있어요.
      </p>
      <ol v-else class="m-0 flex list-none flex-col gap-3 ps-0">
        <li
          v-for="(item, i) in items"
          :key="item.id"
          class="border-t border-border pt-3"
          :data-my-question="item.id"
        >
          <p class="m-0 font-semibold wrap-anywhere">
            {{ i + 1 }}. {{ item.question }}
            <span class="text-sm font-normal text-text-muted">{{
              item.type === 'OX' ? 'OX' : '4지선다'
            }}</span>
          </p>
          <ol class="m-0 mt-1 list-none ps-0 text-sm">
            <li
              v-for="(choice, c) in item.choices"
              :key="c"
              class="wrap-anywhere"
              v-bind="c === item.answerIndex ? { 'data-answer-choice': '' } : {}"
            >
              <StateIcon :state="c === item.answerIndex ? 'done' : 'todo'" />
              {{ choice }}<span v-if="c === item.answerIndex" class="text-text-muted"> · 정답</span>
            </li>
          </ol>
          <p v-if="item.explanation" class="m-0 mt-1 text-sm text-text-muted wrap-anywhere">
            <InlineCode :text="item.explanation" />
          </p>
          <div class="mt-1 flex gap-2">
            <BaseButton
              variant="ghost"
              size="sm"
              :disabled="editingId !== null || busyId !== null"
              data-action="edit-my-question"
              @click="startEdit(item)"
            >
              고치기
            </BaseButton>
            <BaseButton
              variant="ghost"
              size="sm"
              :disabled="editingId !== null || busyId !== null"
              :loading="busyId === item.id"
              data-action="delete-my-question"
              @click="remove(item)"
            >
              지우기
            </BaseButton>
          </div>
        </li>
      </ol>
      <p v-if="rowError" class="m-0 mt-2 text-sm text-danger" role="alert">{{ rowError }}</p>

      <form v-if="editingId !== null" class="mt-4 grid gap-3" @submit.prevent="save">
        <label class="flex flex-col gap-1 text-sm">
          <span class="text-text-muted">유형</span>
          <select
            :value="form.type"
            class="rounded-sm border-2 border-border-input bg-bg px-4.5 py-2 min-h-13 text-text"
            data-role="type"
            @change="changeType($event.target.value)"
          >
            <option value="OX">OX</option>
            <option value="MCQ">4지선다</option>
          </select>
        </label>
        <label class="flex flex-col gap-1 text-sm">
          <span class="text-text-muted">질문 (5~300자)</span>
          <textarea
            v-model="form.question"
            rows="2"
            maxlength="300"
            class="rounded-sm border-2 border-border-input bg-bg px-4.5 py-4 text-text"
            :aria-invalid="fieldErrors.question ? 'true' : undefined"
            data-role="question"
          />
          <span v-if="fieldErrors.question" class="text-danger" data-error="question">{{
            fieldErrors.question
          }}</span>
        </label>
        <fieldset class="m-0 grid gap-2 border-0 p-0">
          <legend class="mb-1 text-sm text-text-muted">선지 (정답을 고르세요)</legend>
          <div v-for="(_, c) in form.choices" :key="c" class="flex items-center gap-2">
            <input
              v-model="form.answerIndex"
              type="radio"
              name="my-question-answer"
              :value="c"
              :aria-label="`${c + 1}번을 정답으로`"
            />
            <input
              v-model="form.choices[c]"
              type="text"
              maxlength="200"
              :aria-label="`선지 ${c + 1}`"
              class="rounded-sm border-2 border-border-input bg-bg px-4.5 py-2 min-h-13 min-w-0 flex-1 text-text"
              data-role="choice"
            />
          </div>
          <span v-if="fieldErrors.choices" class="text-sm text-danger" data-error="choices">{{
            fieldErrors.choices
          }}</span>
          <span
            v-if="fieldErrors.answerIndex"
            class="text-sm text-danger"
            data-error="answerIndex"
            >{{ fieldErrors.answerIndex }}</span
          >
        </fieldset>
        <label class="flex flex-col gap-1 text-sm">
          <span class="text-text-muted">해설 (선택)</span>
          <textarea
            v-model="form.explanation"
            rows="2"
            maxlength="500"
            class="rounded-sm border-2 border-border-input bg-bg px-4.5 py-4 text-text"
          />
          <span v-if="fieldErrors.explanation" class="text-danger" data-error="explanation">{{
            fieldErrors.explanation
          }}</span>
        </label>
        <p
          v-if="formError"
          class="m-0 text-sm text-danger"
          role="alert"
          data-message="my-question-error"
        >
          {{ formError }}
        </p>
        <div class="flex gap-2">
          <BaseButton type="submit" :loading="saving">저장</BaseButton>
          <BaseButton variant="ghost" :disabled="saving" @click="editingId = null">취소</BaseButton>
        </div>
      </form>
      <BaseButton
        v-else-if="!full"
        class="mt-3"
        variant="secondary"
        size="sm"
        data-action="add-my-question"
        @click="startNew"
      >
        문항 추가
      </BaseButton>
    </template>
  </section>
</template>
