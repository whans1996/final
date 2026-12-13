<script setup>
// SC-15 게시글 상세 (F-17 AC15·AC16, 댓글 절 F-18 AC11~AC13). 공개 화면. 열 때마다 서버가 조회수를 1 올린다.
// 본문은 텍스트 보간 + pre-wrap으로 글자 그대로 보여 준다 (v-html·마크다운 금지, spec 5절).
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { deletePost, fetchPost } from '@/api/posts'
import { errorCode, errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import PostBody from '@/components/community/PostBody.vue'
import PostAttachment from '@/components/community/PostAttachment.vue'
import PostComments from '@/components/community/PostComments.vue'
import { authorName, boardChip, formatDateTime } from '@/components/community/boardTypes'
import { useLatestRequest } from '@/composables/useLatestRequest'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import ReportDialog from '@/components/community/ReportDialog.vue'
import { usePageTitle } from '@/composables/usePageTitle'
import { askConfirm } from '@/composables/useConfirmDialog'

// UC-9 B5: 같은 탭에서 이미 본 글을 다시 열면(댓글 쓰고 돌아오기·새로 고침) 조회수를 다시 세지 않는다.
// 탭을 닫으면 지워지는 sessionStorage에 본 글 id를 둔다 (작성자 본인 조회는 서버가 세지 않는다)
const VIEWED_KEY = 'vibenote.viewedPosts'
function viewedIds() {
  try {
    const ids = JSON.parse(sessionStorage.getItem(VIEWED_KEY) ?? '[]')
    return Array.isArray(ids) ? ids : []
  } catch {
    return []
  }
}
function wasViewed(id) {
  return viewedIds().includes(String(id))
}
function markViewed(id) {
  const ids = viewedIds()
  if (ids.includes(String(id))) return
  try {
    sessionStorage.setItem(VIEWED_KEY, JSON.stringify([...ids, String(id)].slice(-200)))
  } catch {
    // 저장소를 못 쓰면(사생활 보호 모드 등) 매번 센다
  }
}

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const post = ref(null)
usePageTitle(() => post.value?.title) // WP-12b AC14 탭 제목
const loading = ref(true)
const notFound = ref(false)
const loadError = ref('')
const actionError = ref('')
const deleting = ref(false)
// 남의 글 edit에서 돌려보낼 때 PostWriteView가 history state로 넘긴 안내 (AC18)
const notice = ref('')
// 댓글 절이 마지막으로 받은 댓글 수. 화면에서 댓글을 달거나 지우면 상세 응답의 commentCount보다 새롭다 (#210)
const liveCommentCount = ref(null)

const isMine = computed(() => post.value?.authorId != null && post.value.authorId === auth.user?.id)
// WP-13b AC22·AC23: 관리자는 남의 글도 지운다(수정은 못 함), 회원은 남의 글을 신고한다
const canAdminDelete = computed(() => auth.isAdmin && !isMine.value)
const canReport = computed(() => auth.isLoggedIn && !isMine.value)
const adminDeleteOpen = ref(false)
const reportOpen = ref(false)
const reported = ref(false)

// :id를 바꾸거나 화면을 떠나면 늦게 도착한 이전 요청의 응답은 버린다 (V-4)
const latest = useLatestRequest()

// edit 화면이 history state로 넘긴 안내를 꺼내고 그 항목에서 지운다 (#171).
// 브라우저는 새로고침·뒤로 가기에도 history.state를 유지하므로 지우지 않으면 그때마다 다시 뜬다.
function takeNotice() {
  const history = router.options.history
  const message = history.state?.notice
  if (!message) return ''
  history.replace(history.location, { ...history.state, notice: null })
  return message
}

async function load(id) {
  const request = latest.begin()
  loading.value = true
  notFound.value = false
  loadError.value = ''
  actionError.value = ''
  liveCommentCount.value = null
  notice.value = takeNotice()
  try {
    const result = await fetchPost(id, { countView: !wasViewed(id) })
    if (!request.isCurrent()) return
    markViewed(id)
    post.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    post.value = null
    if (errorCode(error) === 'POST_404') notFound.value = true
    else loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(
  () => route.params.id,
  (id) => {
    if (route.name === 'post-detail') load(Number(id))
  },
  { immediate: true },
)

// 댓글은 글과 함께 지워진다 (FK CASCADE). 있으면 확인 문구에 개수를 알린다 (#210)
function deleteConfirmMessage() {
  const count = liveCommentCount.value ?? post.value.commentCount ?? 0
  return count > 0
    ? `이 글을 삭제할까요?\n댓글 ${count}개도 함께 삭제됩니다.`
    : '이 글을 삭제할까요?'
}

async function onAdminDelete() {
  deleting.value = true
  actionError.value = ''
  try {
    await deletePost(post.value.id)
    adminDeleteOpen.value = false
    await router.push('/community')
  } catch (error) {
    adminDeleteOpen.value = false
    actionError.value = errorMessage(error)
  } finally {
    deleting.value = false
  }
}

async function onDelete() {
  if (!(await askConfirm(deleteConfirmMessage()))) return
  deleting.value = true
  actionError.value = ''
  try {
    await deletePost(post.value.id)
    await router.push('/community')
  } catch (error) {
    actionError.value = errorMessage(error)
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <article class="py-8">
    <RouterLink to="/community" class="text-text-muted no-underline" data-action="back-to-list"
      >← 목록으로</RouterLink
    >

    <p v-if="notice" class="mt-4 rounded-sm bg-bg px-4 py-3" role="status">{{ notice }}</p>

    <p v-if="loading" class="mt-6 text-text-muted">불러오는 중…</p>

    <div v-else-if="notFound" class="mt-6">
      <p>게시글을 찾을 수 없습니다.</p>
      <RouterLink to="/community">목록으로</RouterLink>
    </div>

    <p v-else-if="loadError" class="mt-4 text-danger" role="alert">{{ loadError }}</p>

    <template v-else-if="post">
      <header class="mt-6 border-b border-border pb-4">
        <span class="rounded-sm bg-bg px-2 text-xs text-text-muted" data-role="board">{{
          boardChip(post.boardType)
        }}</span>
        <h1 class="my-2">{{ post.title }}</h1>
        <div class="flex flex-wrap gap-3 text-sm text-text-muted">
          <RouterLink
            v-if="post.authorId !== null"
            :to="`/users/${post.authorId}`"
            class="text-text"
            data-role="author"
          >
            {{ post.authorNickname }}
          </RouterLink>
          <span v-else data-role="author">{{ authorName(post) }}</span>
          <span data-role="date">{{ formatDateTime(post.createdAt) }}</span>
          <span data-role="views">조회 {{ post.viewCount }}</span>
        </div>
      </header>

      <!-- WP-13b AC13: ``` 울타리는 코드 상자로, 나머지는 평문 그대로 -->
      <PostBody :content="post.content" class="mt-6 leading-[1.7]" data-role="content" />

      <PostAttachment :analysis="post.analysis" :concept="post.concept" />

      <div v-if="isMine" class="mt-6 flex justify-end gap-2">
        <BaseButton variant="secondary" :to="`/community/${post.id}/edit`" data-action="edit">
          수정
        </BaseButton>
        <BaseButton variant="danger" data-action="delete" :disabled="deleting" @click="onDelete">
          삭제
        </BaseButton>
      </div>
      <div v-else-if="canAdminDelete || canReport" class="mt-6 flex justify-end gap-2">
        <BaseButton
          v-if="canReport"
          variant="ghost"
          size="sm"
          data-action="report-post"
          @click="reportOpen = true"
        >
          신고
        </BaseButton>
        <BaseButton
          v-if="canAdminDelete"
          variant="danger"
          size="sm"
          data-action="admin-delete"
          :disabled="deleting"
          @click="adminDeleteOpen = true"
        >
          삭제(관리자)
        </BaseButton>
      </div>
      <p
        v-if="reported"
        class="mt-2 text-end text-sm text-text-muted"
        data-message="reported"
        role="status"
      >
        신고했어요
      </p>
      <p v-if="actionError" class="mt-4 text-danger" role="alert">{{ actionError }}</p>
      <ReportDialog
        v-if="canReport"
        v-model:open="reportOpen"
        :post-id="post.id"
        @reported="reported = true"
      />
      <ConfirmDialog
        v-if="canAdminDelete"
        v-model:open="adminDeleteOpen"
        title="이 글을 삭제할까요?"
        message="관리자 권한으로 남의 글과 그 댓글을 지웁니다. 되돌릴 수 없어요."
        confirm-label="삭제"
        danger
        :loading="deleting"
        @confirm="onAdminDelete"
      />

      <PostComments :post-id="post.id" :hash="route.hash" @count="liveCommentCount = $event" />
    </template>
  </article>
</template>
