<script setup>
// SC-41 "질문" 탭 (WP-10 AC26, P13). 받은 질문(답 쓰기·고치기, 2000자)과 보낸 질문(답 보기·지우기)을 바꿔 본다.
// draft(담당 지도의 "이 폴더 담당자에게 질문하기")가 오면 받는 사람·프로젝트·폴더가 채워진 쓰기 창을 연다.
// 보내면 보낸 함으로 바꿔 다시 불러온다. 함을 빨리 바꿀 때 늦게 온 응답은 버린다 (useLatestRequest).
import { computed, ref, watch } from 'vue'
import {
  PEER_ANSWER_MAX,
  answerPeerQuestion,
  deletePeerQuestion,
  fetchPeerQuestions,
} from '@/api/teams'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import BuddyFace from '@/components/way/BuddyFace.vue'
import RowItem from '@/components/common/RowItem.vue'
import RowList from '@/components/common/RowList.vue'
import PeerQuestionForm from './PeerQuestionForm.vue'
import { formatDate } from './teamLabels'

const props = defineProps({
  teamId: { type: Number, required: true },
  /** 받는 사람 후보 [{ userId, nickname }] (나 제외) */
  members: { type: Array, required: true },
  /** 쓰기 창에 채울 값 { toUserId, projectId, path }. 바뀌면 쓰기 창을 연다 */
  draft: { type: Object, default: null },
  /** 처음 열 함 ('received' | 'sent'). 답 알림 링크 ?box=sent로 보낸 함을 연다 (#422) */
  initialBox: { type: String, default: 'received' },
})

const BOXES = [
  { value: 'received', label: '받은 질문', empty: '아직 받은 질문이 없어요' },
  { value: 'sent', label: '보낸 질문', empty: '아직 보낸 질문이 없어요' },
]

const box = ref(props.initialBox === 'sent' ? 'sent' : 'received')
const items = ref([])
const loading = ref(true)
const loadError = ref('')
const formOpen = ref(false)
const formDraft = ref(null)

// 답 쓰기: 지금 쓰는 질문 id, 쓴 글, 저장 중, 질문별 에러
const editingId = ref(null)
// 쓰던 답은 질문마다 둔다: 다른 질문의 답하기로 옮겼다 돌아와도 남는다. 취소·저장하면 지운다
const answerDrafts = ref({})
const answerText = computed({
  get: () => answerDrafts.value[editingId.value] ?? '',
  set: (text) => {
    if (editingId.value != null) answerDrafts.value[editingId.value] = text
  },
})
const saving = ref(false)
const answerError = ref('')

const deleting = ref(null)
const deleteBusy = ref(false)
const deleteError = ref('')

const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchPeerQuestions(props.teamId, box.value, { signal: request.signal })
    if (!request.isCurrent()) return
    items.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    items.value = []
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

function pickBox(value) {
  if (box.value === value) return
  box.value = value
  closeAnswer()
  load()
}

watch(() => props.teamId, load, { immediate: true })
// 질문 탭을 보던 중 답 알림을 눌러 ?box만 바뀌어도 그 함으로 옮긴다
watch(
  () => props.initialBox,
  (value) => pickBox(value === 'sent' ? 'sent' : 'received'),
)

watch(
  () => props.draft,
  (draft) => {
    if (!draft) return
    formDraft.value = draft
    formOpen.value = true
  },
  { immediate: true },
)

function openForm() {
  formDraft.value = null
  formOpen.value = true
}

function onSent() {
  formOpen.value = false
  formDraft.value = null
  if (box.value === 'sent') load()
  else pickBox('sent')
}

function startAnswer(item) {
  editingId.value = item.id
  if (!answerText.value.trim()) answerText.value = item.answer ?? ''
  answerError.value = ''
}

function closeAnswer() {
  editingId.value = null
  answerError.value = ''
}

function cancelAnswer(item) {
  delete answerDrafts.value[item.id]
  closeAnswer()
}

// BE @Size와 같은 UTF-16 길이로 센다 (이모지는 2자)
const answerLength = () => answerText.value.length
const canSave = () =>
  !saving.value && answerText.value.trim() !== '' && answerLength() <= PEER_ANSWER_MAX

async function saveAnswer(item) {
  if (!canSave()) return
  saving.value = true
  answerError.value = ''
  const sent = answerText.value
  try {
    const updated = await answerPeerQuestion(props.teamId, item.id, sent.trim())
    if (answerDrafts.value[item.id] === sent) delete answerDrafts.value[item.id]
    items.value = items.value.map((q) => (q.id === updated.id ? updated : q))
    // 저장하는 사이 다른 질문의 "답하기"를 눌러 쓰기 시작했으면 그 초안은 두고 닫지 않는다 (#422)
    if (editingId.value === item.id) closeAnswer()
  } catch (error) {
    // 저장하는 사이 다른 질문으로 옮겼으면 이 오류를 그 질문 아래에 보이지 않는다 (#422 리뷰)
    if (editingId.value === item.id) answerError.value = errorMessage(error)
  } finally {
    saving.value = false
  }
}

async function confirmDelete() {
  const item = deleting.value
  if (!item || deleteBusy.value) return
  deleteBusy.value = true
  deleteError.value = ''
  try {
    await deletePeerQuestion(props.teamId, item.id)
    items.value = items.value.filter((q) => q.id !== item.id)
  } catch (error) {
    deleteError.value = errorMessage(error)
  } finally {
    deleteBusy.value = false
    deleting.value = null
  }
}
</script>

<template>
  <section class="flex min-w-0 flex-col gap-4" data-role="peer-questions">
    <div class="flex flex-wrap items-center justify-between gap-2">
      <div class="flex flex-wrap gap-2" role="group" aria-label="질문함">
        <button
          v-for="b in BOXES"
          :key="b.value"
          type="button"
          class="min-h-11 shrink-0 cursor-pointer rounded-full border-2 px-4.5 text-sm font-semibold transition-colors focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary"
          :class="
            b.value === box
              ? 'border-primary bg-primary-soft text-primary'
              : 'border-card-line bg-bg text-text hover:border-rail'
          "
          :aria-pressed="b.value === box ? 'true' : 'false'"
          :data-box="b.value"
          @click="pickBox(b.value)"
        >
          {{ b.label }}
        </button>
      </div>
      <BaseButton
        v-if="!formOpen"
        variant="secondary"
        size="sm"
        data-action="new-question"
        :disabled="members.length === 0"
        @click="openForm"
      >
        질문 보내기
      </BaseButton>
    </div>

    <PeerQuestionForm
      v-if="formOpen"
      :team-id="teamId"
      :members="members"
      :draft="formDraft"
      @sent="onSent"
      @cancel="formOpen = false"
    />

    <p v-if="deleteError" class="m-0 text-sm text-danger" role="alert">{{ deleteError }}</p>

    <RowList
      class="[&>li:last-child]:border-b-0"
      :loading="loading"
      :error="loadError"
      :empty="items.length === 0"
      :empty-message="BOXES.find((b) => b.value === box).empty"
      @retry="load"
    >
      <RowItem v-for="item in items" :key="item.id" :data-question="item.id">
        <div class="flex flex-col gap-2">
          <p class="m-0 text-sm text-text-muted">
            <BuddyFace
              class="me-2 inline-block! align-middle"
              :name="box === 'received' ? item.from.nickname : item.to.nickname"
              :size="40"
            /><template v-if="box === 'received'">{{ item.from.nickname }} 님이 물었어요</template>
            <template v-else>{{ item.to.nickname }} 님에게 물었어요</template>
            · {{ formatDate(item.createdAt) }}
            <span
              v-if="item.path"
              class="ms-1 rounded-sm bg-code-bg px-1.5 py-0.5 font-mono text-xs text-code-text wrap-anywhere"
              data-role="question-path"
              >{{ item.path }}/</span
            >
          </p>
          <p
            class="m-0 max-w-[86%] self-start rounded-md rounded-bl-[5px] bg-surface-2 px-4 py-3 whitespace-pre-wrap wrap-anywhere"
          >
            {{ item.question }}
          </p>

          <template v-if="editingId === item.id">
            <textarea
              v-model="answerText"
              name="answer"
              rows="4"
              aria-label="답"
              class="rounded-sm border-2 border-border-input bg-bg px-4 py-4 text-text"
            />
            <div class="flex flex-wrap items-center gap-3">
              <span
                class="font-mono text-xs"
                :class="answerLength() > PEER_ANSWER_MAX ? 'text-danger' : 'text-text-muted'"
                data-role="answer-count"
                >{{ answerLength() }}/{{ PEER_ANSWER_MAX }}</span
              >
              <BaseButton
                size="sm"
                data-action="save-answer"
                :disabled="!canSave()"
                :loading="saving"
                @click="saveAnswer(item)"
              >
                저장
              </BaseButton>
              <button
                type="button"
                class="min-h-11 cursor-pointer border-0 bg-transparent px-3 text-sm text-text-muted hover:underline"
                data-action="cancel-answer"
                @click="cancelAnswer(item)"
              >
                취소
              </button>
            </div>
            <p v-if="answerError" class="m-0 text-sm text-danger" role="alert">
              {{ answerError }}
            </p>
          </template>
          <template v-else>
            <p
              v-if="item.answer"
              class="m-0 max-w-[86%] self-end rounded-md rounded-br-[5px] bg-way-soft px-4 py-3 whitespace-pre-wrap wrap-anywhere"
              data-role="answer"
            >
              {{ item.answer }}
            </p>
            <p v-else class="m-0 text-sm text-text-muted" data-role="no-answer">아직 답이 없어요</p>
            <div class="flex flex-wrap gap-2">
              <BaseButton
                v-if="box === 'received'"
                variant="secondary"
                size="sm"
                data-action="write-answer"
                @click="startAnswer(item)"
              >
                {{ item.answer ? '답 고치기' : '답하기' }}
              </BaseButton>
              <BaseButton
                v-else
                variant="ghost"
                size="sm"
                data-action="delete-question"
                @click="deleting = item"
              >
                지우기
              </BaseButton>
            </div>
          </template>
        </div>
      </RowItem>
    </RowList>

    <ConfirmDialog
      :open="deleting != null"
      title="질문 지우기"
      message="이 질문을 지울까요? 받은 사람의 답도 함께 지워져요."
      confirm-label="지우기"
      danger
      :loading="deleteBusy"
      @confirm="confirmDelete"
      @cancel="deleting = null"
    />
  </section>
</template>
