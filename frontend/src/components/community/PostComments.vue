<script setup>
// SC-15 "댓글" 절 (F-18 AC11~AC13). 최근 200개를 오래된순으로 + 작성 폼/로그인 링크 (#208).
// 작성·수정·삭제가 끝나면 댓글 목록만 다시 받는다 (글을 다시 부르면 조회수가 오른다).
// WP-13b AC12: 서버가 최상위 + 그 답글 순으로 평평하게 준다. "답글"을 누르면 그 묶음 끝에 답글 입력창을 연다 (한 번에 하나).
// 알림 링크 #comment-{id}로 들어오면 받은 목록에서 그 댓글로 스크롤하고 잠깐 강조한다.
// 같은 글을 보는 중 해시만 바뀌면(종 드롭다운의 같은 글 알림) 댓글을 다시 받아 그 댓글로 간다 (#408).
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { createComment, fetchComments } from '@/api/posts'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import CommentForm from '@/components/community/CommentForm.vue'
import CommentItem from '@/components/community/CommentItem.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'

const props = defineProps({
  postId: { type: Number, required: true },
  // 상세 화면의 route.hash. #comment-{id}면 그 댓글로 스크롤·강조한다
  hash: { type: String, default: '' },
})
// 목록을 받을 때마다 댓글 수를 알린다 (글 삭제 확인 문구, #210)
const emit = defineEmits(['count'])

const auth = useAuthStore()

const items = ref([])
const total = ref(0)
const loading = ref(true)
const loadError = ref('')

const draft = ref('')
const saving = ref(false)
const fieldError = ref('')
const formError = ref('')
// 수정 중인 댓글 id (한 번에 하나)
const editingId = ref(null)

// 답글 대상 { comment, rootId } (한 번에 하나)
const replying = ref(null)
// 답글 초안은 댓글마다 둔다: 다른 댓글의 답글이나 수정으로 옮겼다 돌아와도 쓰던 글이 남는다. 취소·등록하면 지운다
const replyDrafts = ref({})
const replyDraft = computed({
  get: () => replyDrafts.value[replying.value?.comment.id] ?? '',
  set: (text) => {
    if (replying.value) replyDrafts.value[replying.value.comment.id] = text
  },
})
const replySaving = ref(false)
const replyFieldError = ref('')
const replyError = ref('')

// 서버가 최근 200개만 보내므로 안 보이는 것은 오래된 댓글이다 (#208). total은 자리표시를 빼고 센다 (WP-13b AC10)
const hiddenCount = computed(() =>
  Math.max(0, total.value - items.value.filter((c) => !c.deleted).length),
)

// 답글 입력창을 놓을 자리: 대상 묶음(최상위 + 그 답글)의 마지막 댓글 뒤
const replyAfterId = computed(() => {
  if (!replying.value) return null
  const { rootId } = replying.value
  const thread = items.value.filter((c) => c.id === rootId || c.parentId === rootId)
  return thread.at(-1)?.id ?? replying.value.comment.id
})

const highlightedId = ref(null)
let highlightTimer = null
// 이 해시를 이미 처리했으면 목록을 다시 받아도(댓글 작성 등) 다시 스크롤하지 않는다
let hashHandled = false
const loginLink = computed(() => ({
  path: '/login',
  query: { redirect: `/community/${props.postId}` },
}))

const isMine = (comment) => comment.authorId !== null && comment.authorId === auth.user?.id

// 다시 불러오기가 겹치면 마지막 요청의 응답만 쓰고, 컴포넌트가 사라지면 버린다 (V-4)
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  try {
    const result = await fetchComments(props.postId)
    if (!request.isCurrent()) return
    items.value = result.items
    total.value = result.total
    loadError.value = ''
    emit('count', result.total)
    // 목록이 그려진 뒤 찾도록 로딩을 먼저 끈다 (글을 바꿀 때는 로딩 중 문구만 있다, #408)
    loading.value = false
    focusHashTarget()
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

function retryLoad() {
  loading.value = true
  load()
}

watch(
  () => props.postId,
  () => {
    items.value = []
    total.value = 0
    loading.value = true
    loadError.value = ''
    editingId.value = null
    replying.value = null
    replyDrafts.value = {}
    hashHandled = false
    load()
  },
  { immediate: true },
)

// 같은 글에서 해시가 바뀌면 새 답글이 있을 수 있으니 다시 받고 그 댓글로 간다 (#408)
watch(
  () => props.hash,
  (hash) => {
    if (!/^#comment-\d+$/.test(hash)) return
    hashHandled = false
    load()
  },
)

/** 해시마다 한 번만: #comment-{id}가 받은 목록에 있으면 스크롤하고 2초 강조 (AC12). */
async function focusHashTarget() {
  if (hashHandled) return
  hashHandled = true
  const match = /^#comment-(\d+)$/.exec(props.hash)
  if (!match) return
  const id = Number(match[1])
  if (!items.value.some((c) => c.id === id)) return
  await nextTick()
  document.getElementById(`comment-${id}`)?.scrollIntoView?.({ block: 'center' })
  highlightedId.value = id
  clearTimeout(highlightTimer)
  highlightTimer = setTimeout(() => (highlightedId.value = null), 2000)
}

onBeforeUnmount(() => clearTimeout(highlightTimer))

function onReply(comment) {
  editingId.value = null
  replyFieldError.value = ''
  replyError.value = ''
  replySaving.value = false
  replying.value = { comment, rootId: comment.parentId ?? comment.id }
}

function cancelReply() {
  delete replyDrafts.value[replying.value.comment.id]
  replying.value = null
}

async function onCreateReply() {
  // 저장 중에 다른 댓글의 답글 창을 열거나 닫으면 응답은 그 창·초안을 건드리지 않는다 (#408)
  const target = replying.value
  const isCurrent = () => replying.value === target
  const content = replyDraft.value
  replySaving.value = true
  replyFieldError.value = ''
  replyError.value = ''
  try {
    await createComment(props.postId, {
      content,
      parentId: target.comment.id,
    })
    if (replyDrafts.value[target.comment.id] === content)
      delete replyDrafts.value[target.comment.id]
    if (isCurrent()) replying.value = null
    await load()
  } catch (error) {
    // 답할 댓글이 그사이 지워졌으면(POST_003) 목록을 다시 받는다
    if (errorCode(error) === 'POST_003') load()
    if (!isCurrent()) {
      // 그사이 다른 답글 창을 열거나 닫아 그 창이 보이지 않으니 댓글 절 공통 오류로 알린다 (#408 reviewer)
      formError.value = `이전 답글을 등록하지 못했어요. ${errorMessage(error)}`
      return
    }
    if (errorCode(error) === 'COMMON_400') {
      replyFieldError.value = errorDetails(error).content ?? errorMessage(error)
    } else {
      replyError.value = errorMessage(error)
    }
  } finally {
    if (isCurrent()) replySaving.value = false
  }
}

async function onCreate() {
  saving.value = true
  fieldError.value = ''
  formError.value = ''
  try {
    await createComment(props.postId, { content: draft.value })
    draft.value = ''
    await load()
  } catch (error) {
    if (errorCode(error) === 'COMMON_400') {
      fieldError.value = errorDetails(error).content ?? errorMessage(error)
    } else {
      formError.value = errorMessage(error)
    }
  } finally {
    saving.value = false
  }
}

function onChanged() {
  editingId.value = null
  load()
}

function onEdit(id) {
  replying.value = null
  editingId.value = id
}
</script>

<template>
  <section
    class="flex min-w-0 flex-col gap-4 rounded-md bg-surface-2 p-5 sm:p-7"
    data-role="comments"
  >
    <h2 class="m-0 text-lg font-bold sm:text-[1.5rem]">
      댓글{{ loading || loadError ? '' : ` ${total}` }}
    </h2>

    <div>
      <template v-if="auth.isLoggedIn">
        <CommentForm
          v-model="draft"
          submit-label="등록"
          :saving="saving"
          :field-error="fieldError"
          @submit="onCreate"
        />
        <p
          v-if="formError"
          class="mt-2 mb-0 text-danger"
          role="alert"
          data-role="comment-form-error"
        >
          {{ formError }}
        </p>
      </template>
      <RouterLink
        v-else
        :to="loginLink"
        class="inline-flex min-h-13 items-center rounded-full bg-surface px-6 font-bold text-text no-underline hover:bg-primary-soft"
        data-action="login-to-comment"
      >
        로그인하고 댓글 남기기
      </RouterLink>
    </div>

    <p v-if="loading" class="text-text-muted">댓글을 불러오는 중…</p>
    <div v-else-if="loadError" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert" data-role="comments-error">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-comments" @click="retryLoad">
        다시 시도
      </BaseButton>
    </div>
    <p v-else-if="items.length === 0" class="text-text-muted" data-role="comments-empty">
      첫 댓글을 남겨 주세요
    </p>
    <template v-else>
      <p v-if="hiddenCount > 0" class="text-text-muted" data-role="comments-truncated">
        이전 댓글 {{ hiddenCount }}개는 보이지 않아요
      </p>
      <ul class="m-0 flex list-none flex-col gap-2 p-0" data-role="comment-list">
        <template v-for="comment in items" :key="comment.id">
          <CommentItem
            :comment="comment"
            :post-id="postId"
            :mine="isMine(comment)"
            :editing="editingId === comment.id"
            :replyable="auth.isLoggedIn && !comment.deleted"
            :admin="auth.isAdmin && !isMine(comment) && !comment.deleted"
            :reportable="auth.isLoggedIn && !isMine(comment) && !comment.deleted"
            :highlighted="highlightedId === comment.id"
            @edit="onEdit(comment.id)"
            @cancel="editingId = null"
            @changed="onChanged"
            @reply="onReply(comment)"
          />
          <li
            v-if="replyAfterId === comment.id"
            class="motion-drop ms-6 rounded-[22px] bg-surface p-4"
            data-role="reply-form"
          >
            <CommentForm
              v-model="replyDraft"
              submit-label="답글 등록"
              cancellable
              :placeholder="`@${replying.comment.authorNickname}에게 답글`"
              :label="`${replying.comment.authorNickname}에게 답글`"
              :saving="replySaving"
              :field-error="replyFieldError"
              @submit="onCreateReply"
              @cancel="cancelReply"
            />
            <p v-if="replyError" class="mt-2 mb-0 text-danger" role="alert" data-role="reply-error">
              {{ replyError }}
            </p>
          </li>
        </template>
      </ul>
    </template>
  </section>
</template>
