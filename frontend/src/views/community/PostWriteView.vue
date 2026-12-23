<script setup>
// SC-16 글쓰기·수정 (F-17 AC17·AC18). /community/write(새 글, ?conceptId=·?analysisId=로 첨부 미리 채움,
// ?board=로 게시판 미리 고름 WP-12b AC20)와
// /community/:id/edit(내 글 수정)이 같은 화면을 쓴다. 로그인 필요(라우트 meta.requiresAuth).
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Code } from 'lucide-vue-next'
import { createPost, fetchPost, updatePost } from '@/api/posts'
import { fetchAnalysis } from '@/api/analyses'
import { fetchConcept } from '@/api/concepts'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import FormField from '@/components/common/FormField.vue'
import PostBody from '@/components/community/PostBody.vue'
import { insertCodeFence } from '@/components/community/postBlocks'
import AttachmentPicker from '@/components/community/AttachmentPicker.vue'
import {
  BOARD_TYPES,
  DEFAULT_BOARD_TYPE,
  analysisLabel,
  isBoardType,
} from '@/components/community/boardTypes'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useLeaveGuard } from '@/composables/useLeaveGuard'
import BackLink from '@/components/common/BackLink.vue'

const TITLE_MAX = 100
const CONTENT_MAX = 5000
/** 고른 게시판에 맞춰 무엇을 쓰면 되는지 묻는 제목 (UX-17 시안 Write) */
const HEADINGS = {
  QNA: '어디가 막혔나요?',
  REVIEW: '무엇을 배웠나요?',
  FREE: '어떤 이야기를 나눌까요?',
}

// WP-13b AC14: 본문 쓰기·미리보기 탭과 "코드 블록 넣기"
const CONTENT_TABS = [
  { value: 'write', label: '쓰기' },
  { value: 'preview', label: '미리보기' },
]
const contentTab = ref('write')
const contentInput = ref(null)

/** 커서 자리(고른 글이 있으면 감싸)에 ``` 울타리를 넣고 커서를 안에 둔다. 글자 수 한도를 넘으면 넣지 않는다. */
async function insertCodeBlock() {
  const el = contentInput.value
  if (!el) return
  const { value, caret } = insertCodeFence(form.content, el.selectionStart, el.selectionEnd)
  if (value.length > CONTENT_MAX) return
  form.content = value
  await nextTick()
  el.focus()
  el.setSelectionRange(caret, caret)
}
const PREFILL_FAILED = '첨부할 수 없는 항목이라 빼고 열었어요.'
const NOT_MINE = '본인이 쓴 글만 수정할 수 있어요.'
const ATTACHMENT_ERROR_CODES = ['POST_001', 'POST_002']

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const isEdit = route.name === 'post-edit'
const postId = isEdit ? Number(route.params.id) : null

// 새 글은 ?board=(허용 값만, 예: 도움말 "문의·피드백 남기기" → FREE)로 게시판을 미리 고른다 (WP-12b AC20).
// 기준 상태(initial)에 들어가므로 손대지 않고 떠나면 묻지 않는다
const queryBoard = !isEdit && isBoardType(route.query.board) ? route.query.board : null
const form = reactive({ boardType: queryBoard ?? DEFAULT_BOARD_TYPE, title: '', content: '' })
const attachment = ref(null)

// 글 불러오기·첨부 미리 채우기와 기준 상태(initial) 설정이 끝날 때까지 폼을 열지 않는다.
// 그 전에 입력하면 기준 상태에 묻혀 이탈 확인이 뜨지 않고, 첨부 없이 등록될 수 있다 (PR #61 Codex)
const loading = ref(true)
const loadError = ref('')
const notice = ref('')
const saving = ref(false)
const fieldErrors = ref({})
const attachmentError = ref('')
const submitError = ref('')

// 불러오기·미리 채우기를 마친 상태를 기준으로 입력이 바뀌었는지 본다 (이탈 확인)
const snapshot = () =>
  JSON.stringify({
    ...form,
    attachment: attachment.value && [attachment.value.type, attachment.value.id],
  })
const initial = ref(snapshot())
const dirty = computed(() => snapshot() !== initial.value)
let submitted = false

const canSubmit = computed(
  () => form.title.trim() !== '' && form.content.trim() !== '' && !saving.value && !loading.value,
)

// 작성자 본인에게 viewable이 아닌 첨부(삭제한 분석, 숨겨진 카드)는 다시 보내면 POST_001·002가 되므로
// 빼고 연다. 그대로 "저장"하면 첨부가 없어진다 (AC18 "빼고 열었습니다"와 같은 처리)
const attachmentFromPost = (post) => {
  const a = post.analysis
  const c = post.concept
  if (a?.viewable) return { type: 'ANALYSIS', id: a.id, label: analysisLabel(a) }
  if (c?.viewable) return { type: 'CONCEPT', id: c.id, label: c.name }
  if (a || c) notice.value = PREFILL_FAILED
  return null
}

// 응답 전에 화면을 떠나면 늦게 온 글·첨부 응답은 버린다. 남의 글 돌려보내기 replace가 떠난 화면을 바꾸지 않게 (V-4)
// loadPost(수정)와 prefillAttachment(새 글)는 onMounted의 isEdit 분기로 한쪽만 불리므로 인스턴스 하나를 같이 쓴다.
// 둘을 함께 부르게 바꾸면 뒤에 begin한 쪽이 앞의 요청을 무효로 만드니 인스턴스를 나눈다
const latest = useLatestRequest()

async function loadPost() {
  const request = latest.begin()
  try {
    // 수정 화면에서 불러오는 것은 조회가 아니므로 조회수를 올리지 않는다 (#209)
    const post = await fetchPost(postId, { countView: false })
    if (!request.isCurrent()) return
    if (post.authorId === null || post.authorId !== auth.user?.id) {
      notice.value = NOT_MINE
      await router.replace({ path: `/community/${postId}`, state: { notice: NOT_MINE } })
      return
    }
    form.boardType = post.boardType
    form.title = post.title
    form.content = post.content
    attachment.value = attachmentFromPost(post)
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  }
}

const queryId = (value) => {
  const id = Number.parseInt(typeof value === 'string' ? value : '', 10)
  return id >= 1 ? id : null
}

async function prefillAttachment() {
  const conceptId = queryId(route.query.conceptId)
  const analysisId = queryId(route.query.analysisId)
  if (conceptId === null && analysisId === null) {
    if (route.query.conceptId !== undefined || route.query.analysisId !== undefined) {
      notice.value = PREFILL_FAILED
    }
    return
  }
  const request = latest.begin()
  try {
    if (conceptId !== null) {
      const concept = await fetchConcept(conceptId)
      if (!request.isCurrent()) return
      attachment.value = { type: 'CONCEPT', id: concept.id, label: concept.name }
    } else {
      const analysis = await fetchAnalysis(analysisId)
      if (!request.isCurrent()) return
      // BE는 내 공개 DONE 분석만 첨부를 받는다 (POST_001). 채워 두면 제출 때야 거절된다 (#206·#207)
      const attachable = analysis.status === 'DONE' && analysis.mine === true && analysis.isPublic
      if (!attachable) throw new Error('not attachable')
      attachment.value = { type: 'ANALYSIS', id: analysis.id, label: analysisLabel(analysis) }
    }
  } catch {
    if (!request.isCurrent()) return
    attachment.value = null
    notice.value = PREFILL_FAILED
  }
}

onMounted(async () => {
  if (isEdit) await loadPost()
  else await prefillAttachment()
  initial.value = snapshot()
  loading.value = false
})

// UC-9 U14: 글을 불러오지 못했으면 "다시 시도"로 다시 부른다
async function retryLoad() {
  loadError.value = ''
  loading.value = true
  await loadPost()
  initial.value = snapshot()
  loading.value = false
}

// UC-9 U11: 버튼이 꺼진 이유를 버튼 아래 한 줄로 알리고 버튼이 그 줄을 가리킨다
const missingText = computed(() => {
  if (saving.value || loading.value) return ''
  const missing = []
  if (form.title.trim() === '') missing.push('제목')
  if (form.content.trim() === '') missing.push('본문')
  return missing.length
    ? `${missing.join('·')}을 써야 ${isEdit ? '저장' : '등록'}할 수 있어요.`
    : ''
})

// 입력이 바뀐 채로 떠나면 확인창, 새로고침·탭 닫기는 브라우저 경고 (WP-12a AC16·AC17, useLeaveGuard).
// 등록·저장 성공 뒤 이동과 남의 글 돌려보내기(입력 전)는 묻지 않는다
const {
  open: leaveOpen,
  stay,
  leave,
  dialog: leaveDialog,
} = useLeaveGuard(() => !submitted && dirty.value)

// 응답을 기다리는 사이 떠났으면 새 글로 끌어오지 않는다 (UX-17 AC39)
let left = false
onBeforeUnmount(() => {
  left = true
})

async function onSubmit() {
  if (!canSubmit.value) return
  saving.value = true
  fieldErrors.value = {}
  attachmentError.value = ''
  submitError.value = ''
  const body = {
    boardType: form.boardType,
    title: form.title,
    content: form.content,
    analysisId: attachment.value?.type === 'ANALYSIS' ? attachment.value.id : null,
    conceptId: attachment.value?.type === 'CONCEPT' ? attachment.value.id : null,
  }
  try {
    const id = isEdit ? (await updatePost(postId, body), postId) : (await createPost(body)).id
    if (left) return
    submitted = true
    // 뒤로 가기에 빈 글쓰기 폼이 남지 않게 바꿔 쓴다 (UX-17 AC39)
    await router.replace(`/community/${id}`)
  } catch (error) {
    const code = errorCode(error)
    const { conceptId, ...fields } = errorDetails(error)
    if (ATTACHMENT_ERROR_CODES.includes(code)) {
      attachmentError.value = errorMessage(error)
    } else if (conceptId || Object.keys(fields).length > 0) {
      fieldErrors.value = fields
      attachmentError.value = conceptId ?? ''
    } else {
      submitError.value = errorMessage(error)
    }
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <!-- UX-17 시안 Write: 게시판 알약 아래 왼쪽은 제목·본문, 오른쪽 판에서 첨부하고 등록한다 -->
  <section class="flex min-w-0 flex-col gap-4 pt-4 pb-8 sm:gap-5 sm:pt-5">
    <BackLink class="-mb-3" :to="{ name: 'community' }" data-action="back-to-community"
      >커뮤니티</BackLink
    >
    <h1 class="m-0 text-xl font-black sm:text-2xl">
      {{ isEdit ? '글 수정' : (HEADINGS[form.boardType] ?? '글쓰기') }}
    </h1>

    <p v-if="notice" class="m-0 rounded-[22px] bg-primary-soft px-5 py-3" role="status">
      {{ notice }}
    </p>
    <p v-if="loading" class="text-text-muted">불러오는 중…</p>
    <div v-else-if="loadError" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="retryLoad">
        다시 시도
      </BaseButton>
    </div>

    <form
      v-else
      class="grid min-w-0 items-start gap-4 sm:gap-5 lg:grid-cols-[minmax(0,1.6fr)_minmax(0,1fr)]"
      novalidate
      @submit.prevent="onSubmit"
    >
      <!-- 라디오 묶음은 입력 하나에 라벨을 다는 FormField와 맞지 않아 fieldset으로 둔다 (CD-1b AC8) -->
      <fieldset class="m-0 flex flex-wrap items-center gap-1 border-0 p-0 lg:col-span-2">
        <legend class="sr-only">게시판</legend>
        <label
          v-for="board in BOARD_TYPES"
          :key="board.value"
          class="flex min-h-12 cursor-pointer items-center rounded-full bg-field px-5 font-semibold transition-colors hover:bg-primary-soft has-checked:bg-ink has-checked:text-bg has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary"
        >
          <input
            v-model="form.boardType"
            type="radio"
            name="boardType"
            :value="board.value"
            class="sr-only"
          />
          {{ board.label }}
        </label>
        <p
          v-if="fieldErrors.boardType"
          class="m-0 w-full text-sm text-danger"
          data-error="boardType"
        >
          {{ fieldErrors.boardType }}
        </p>
      </fieldset>

      <div class="flex min-w-0 flex-col gap-5 rounded-md bg-surface p-5 sm:p-7">
        <FormField
          v-slot="{ id, describedBy, invalid }"
          label="제목"
          :error="fieldErrors.title"
          data-field="title"
        >
          <input
            :id="id"
            v-model="form.title"
            name="title"
            type="text"
            :maxlength="TITLE_MAX"
            placeholder="제목을 입력하세요"
            :aria-describedby="describedBy"
            :aria-invalid="invalid"
            class="rounded-[26px] border-0 bg-field px-5 py-2 min-h-13 box-border w-full text-text placeholder:text-text-muted aria-invalid:ring-2 aria-invalid:ring-danger"
          />
        </FormField>

        <FormField
          v-slot="{ id, describedBy, invalid }"
          label="본문"
          :error="fieldErrors.content"
          data-field="content"
        >
          <BaseTabs v-model="contentTab" :items="CONTENT_TABS" label="본문 쓰기와 미리보기">
            <template #write>
              <div class="flex flex-col gap-2">
                <BaseButton
                  variant="secondary"
                  size="sm"
                  class="self-end"
                  data-action="insert-code-block"
                  @click="insertCodeBlock"
                >
                  <Code class="size-4" aria-hidden="true" />코드 블록 넣기
                </BaseButton>
                <textarea
                  :id="id"
                  ref="contentInput"
                  v-model="form.content"
                  name="content"
                  rows="9"
                  :maxlength="CONTENT_MAX"
                  placeholder="이해가 안 되는 코드나 배운 점을 적어 주세요. 코드는 ``` 줄로 감싸면 코드 상자로 보여요"
                  :aria-describedby="describedBy"
                  :aria-invalid="invalid"
                  class="rounded-[26px] border-0 bg-field px-5 py-4 min-h-45 box-border block w-full resize-y leading-[1.7] text-text placeholder:text-text-muted aria-invalid:ring-2 aria-invalid:ring-danger"
                />
              </div>
            </template>
            <template #preview>
              <PostBody
                v-if="form.content.trim()"
                :content="form.content"
                class="min-h-40 leading-[1.7]"
                data-role="content-preview"
              />
              <p v-else class="m-0 min-h-40 text-text-muted" data-role="content-preview">
                미리 볼 본문이 없어요
              </p>
            </template>
          </BaseTabs>
        </FormField>
        <p class="m-0 text-end text-xs text-text-muted" data-role="content-count">
          {{ form.content.length }}/{{ CONTENT_MAX }}
        </p>
      </div>

      <div
        class="flex min-w-0 flex-col gap-4 rounded-md bg-surface-2 p-5 sm:p-7 lg:sticky lg:top-24"
      >
        <AttachmentPicker v-model="attachment" />
        <p v-if="attachmentError" class="m-0 text-sm text-danger" data-error="attachment">
          {{ attachmentError }}
        </p>

        <p v-if="submitError" class="m-0 text-danger" role="alert">{{ submitError }}</p>

        <div class="mt-auto flex flex-col gap-2 pt-2">
          <BaseButton
            type="submit"
            class="min-h-16! w-full text-lg!"
            :disabled="!canSubmit"
            :aria-describedby="missingText ? 'post-submit-missing' : undefined"
          >
            {{ isEdit ? '저장' : '등록' }}
          </BaseButton>
          <p
            v-if="missingText"
            id="post-submit-missing"
            class="m-0 text-center text-sm text-text-muted"
            data-message="submit-missing"
          >
            {{ missingText }}
          </p>
        </div>
      </div>
    </form>
    <ConfirmDialog v-model:open="leaveOpen" v-bind="leaveDialog" @confirm="leave" @cancel="stay" />
  </section>
</template>
