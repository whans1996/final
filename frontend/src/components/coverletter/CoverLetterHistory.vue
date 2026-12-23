<script setup>
// 확인 기록 (WP-9 AC26, AC9). 최근 요청 순 최대 20개. 항목을 누르면 그 결과를 연다(open). 지우기·원문 지우기는 되돌릴 수 없어
// ConfirmDialog danger로 한 번 묻고 지운 뒤 changed({ type, id })로 부모에 알린다 (부모가 목록을 다시 부른다).
import { computed, ref } from 'vue'
import { deleteCoverLetter, deleteCoverLetterOriginal } from '@/api/coverLetters'
import { errorMessage } from '@/api/http'
import { formatRelativeTime } from '@/utils/relativeTime'
import { EVIDENCE_KINDS } from '@/components/common/EvidenceMark.vue'
import { LABEL_ORDER, labelDef } from '@/utils/coverLetterLabels'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import RowList from '@/components/common/RowList.vue'

defineProps({
  items: { type: Array, required: true },
  currentId: { type: Number, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
})

const emit = defineEmits(['open', 'changed', 'retry'])

const STATUS_TEXT = { PENDING: '확인 중', FAILED: '실패' }

function labelLine(item) {
  if (item.mode === 'MATERIAL') return '쓸 거리 찾기'
  return LABEL_ORDER.map((label) => {
    const def = labelDef(label)
    return `${EVIDENCE_KINDS[def.kind].mark} ${def.label} ${item.labelCounts?.[label] ?? 0}`
  }).join(' · ')
}

const DIALOGS = {
  delete: {
    title: '확인 기록을 지울까요?',
    message:
      '라벨·근거·질문과, 이 자소서로 만든 면접 질문에 쓴 답·피드백까지 모두 지워지고 되돌릴 수 없어요.',
    confirmLabel: '지우기',
  },
  original: {
    title: '원문을 지울까요?',
    message: '저장한 자소서 원문만 지워요. 라벨·근거·주장 요약은 남아요.',
    confirmLabel: '원문 지우기',
  },
}

const pending = ref(null) // { type: 'delete'|'original', id }
const deleting = ref(false)
const deleteError = ref('')
const open = computed({
  get: () => pending.value !== null,
  set: (value) => {
    if (!value) pending.value = null
  },
})
const dialog = computed(() => (pending.value ? DIALOGS[pending.value.type] : DIALOGS.delete))

function ask(type, id) {
  deleteError.value = ''
  pending.value = { type, id }
}

async function confirm() {
  const { type, id } = pending.value
  deleting.value = true
  try {
    if (type === 'delete') await deleteCoverLetter(id)
    else await deleteCoverLetterOriginal(id)
    pending.value = null
    emit('changed', { type, id })
  } catch (error) {
    pending.value = null
    deleteError.value = errorMessage(error)
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <section class="flex flex-col gap-2 border-t-2 border-border pt-6" data-section="history">
    <h3 class="m-0 text-lg font-bold">확인 기록</h3>
    <p v-if="deleteError" class="m-0 text-sm text-danger" role="alert" data-error="delete">
      {{ deleteError }}
    </p>
    <RowList
      :loading="loading"
      :error="error"
      :empty="items.length === 0"
      empty-message="아직 확인한 자소서가 없어요"
      @retry="emit('retry')"
    >
      <li
        v-for="item in items"
        :key="item.id"
        class="flex flex-wrap items-center gap-x-3 gap-y-1 rounded-sm px-3 py-1.5 transition-colors"
        :class="item.id === currentId ? 'bg-primary-soft' : 'hover:bg-code-bg'"
        :aria-current="item.id === currentId ? 'true' : undefined"
        :data-history-item="item.id"
      >
        <button
          type="button"
          class="flex min-h-11 min-w-0 flex-1 flex-col items-start justify-center gap-0.5 rounded-sm text-start text-text focus-visible:outline-2 focus-visible:outline-primary"
          data-action="open"
          @click="emit('open', item.id)"
        >
          <span class="text-sm text-text-muted">
            {{ formatRelativeTime(item.requestedAt) }}
            <template v-if="item.mode === 'CHECK'"> · 문장 {{ item.sentenceCount }}개</template>
            <template v-if="STATUS_TEXT[item.status]"> · {{ STATUS_TEXT[item.status] }}</template>
            <template v-if="item.originalSaved"> · 원문 저장</template>
          </span>
          <span
            v-if="item.status !== 'FAILED' || item.mode === 'MATERIAL'"
            class="text-sm font-semibold"
            >{{ labelLine(item) }}</span
          >
        </button>
        <div class="flex flex-wrap gap-3 text-sm">
          <button
            v-if="item.originalSaved"
            type="button"
            class="min-h-11 text-text-muted font-semibold hover:underline hover:text-text"
            data-action="delete-original"
            @click="ask('original', item.id)"
          >
            원문 지우기
          </button>
          <button
            type="button"
            class="min-h-11 text-danger font-semibold hover:underline"
            data-action="delete"
            @click="ask('delete', item.id)"
          >
            지우기
          </button>
        </div>
      </li>
    </RowList>
    <ConfirmDialog
      v-model:open="open"
      :title="dialog.title"
      :message="dialog.message"
      :confirm-label="dialog.confirmLabel"
      cancel-label="취소"
      danger
      :loading="deleting"
      @confirm="confirm"
    />
  </section>
</template>
