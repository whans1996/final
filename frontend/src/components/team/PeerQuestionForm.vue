<script setup>
// P13 질문 쓰기 창 (WP-10 AC26). 받는 사람(나를 뺀 팀원)·질문(500자)을 받고, 담당 지도에서 열면 받는 사람·프로젝트·폴더가 채워져 있다.
// 서버 거절(TEAM_019 등)은 문구로, 필드 검증(details)은 필드 아래에 보인다.
import { computed, ref, watch } from 'vue'
import { PEER_QUESTION_MAX, sendPeerQuestion } from '@/api/teams'
import { errorDetails, errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'

const props = defineProps({
  teamId: { type: Number, required: true },
  /** 받는 사람 후보 [{ userId, nickname }] (나 제외) */
  members: { type: Array, required: true },
  /** 채워 둘 값 { toUserId?, projectId?, path? } */
  draft: { type: Object, default: null },
})

const emit = defineEmits(['sent', 'cancel'])

const toUserId = ref('')
const question = ref('')
const sending = ref(false)
const error = ref('')
const fieldErrors = ref({})

watch(
  () => props.draft,
  (draft) => {
    toUserId.value = draft?.toUserId != null ? String(draft.toUserId) : ''
    error.value = ''
    fieldErrors.value = {}
  },
  { immediate: true },
)

// BE @Size와 같은 UTF-16 길이로 센다 (이모지는 2자)
const length = computed(() => question.value.length)
const canSend = computed(
  () =>
    !sending.value &&
    toUserId.value !== '' &&
    question.value.trim() !== '' &&
    length.value <= PEER_QUESTION_MAX,
)

async function submit() {
  if (!canSend.value) return
  sending.value = true
  error.value = ''
  fieldErrors.value = {}
  try {
    await sendPeerQuestion(props.teamId, {
      toUserId: Number(toUserId.value),
      question: question.value.trim(),
      projectId: props.draft?.projectId ?? null,
      path: props.draft?.path ?? null,
    })
    question.value = ''
    emit('sent')
  } catch (e) {
    fieldErrors.value = errorDetails(e)
    error.value = errorMessage(e)
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <section
    class="motion-drop flex flex-col gap-3 rounded-md bg-surface p-5 sm:p-6"
    data-role="question-form"
  >
    <h3 class="m-0 text-lg font-bold">팀원에게 질문하기</h3>
    <p v-if="draft?.path" class="m-0 text-sm text-text-muted">
      폴더
      <span class="font-mono text-text wrap-anywhere" data-role="draft-path"
        >{{ draft.path }}/</span
      >
    </p>
    <form class="flex flex-col gap-3" novalidate @submit.prevent="submit">
      <FormField
        v-slot="{ id, describedBy, invalid }"
        label="받는 사람"
        required
        :error="fieldErrors.toUserId"
      >
        <select
          :id="id"
          v-model="toUserId"
          name="toUserId"
          class="rounded-sm border-2 border-border-input bg-bg px-4 py-2 min-h-13 text-text"
          :aria-describedby="describedBy"
          :aria-invalid="invalid"
          required
        >
          <option value="" disabled>팀원을 고르세요</option>
          <option v-for="m in members" :key="m.userId" :value="String(m.userId)">
            {{ m.nickname }}
          </option>
        </select>
      </FormField>
      <FormField
        v-slot="{ id, describedBy, invalid }"
        label="질문"
        required
        :error="fieldErrors.question"
      >
        <textarea
          :id="id"
          v-model="question"
          name="question"
          rows="3"
          class="rounded-sm border-2 border-border-input bg-bg px-4 py-4 text-text"
          placeholder="예: TeamService.leave에서 왜 FOR UPDATE를 썼나요?"
          :aria-describedby="describedBy"
          :aria-invalid="invalid"
          required
        />
      </FormField>
      <p
        class="m-0 self-end font-mono text-xs"
        :class="length > PEER_QUESTION_MAX ? 'text-danger' : 'text-text-muted'"
        data-role="question-count"
      >
        {{ length }}/{{ PEER_QUESTION_MAX }}
      </p>
      <p v-if="error" class="m-0 text-sm text-danger" role="alert">{{ error }}</p>
      <div class="flex flex-wrap items-center gap-3">
        <BaseButton
          type="submit"
          size="sm"
          data-action="send-question"
          :disabled="!canSend"
          :loading="sending"
        >
          보내기
        </BaseButton>
        <button
          type="button"
          class="min-h-11 cursor-pointer border-0 bg-transparent px-3 text-sm text-text-muted hover:underline"
          data-action="cancel-question"
          @click="emit('cancel')"
        >
          닫기
        </button>
      </div>
    </form>
  </section>
</template>
