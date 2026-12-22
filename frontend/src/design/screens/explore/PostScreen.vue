<script setup>
// 시안(12-23) Post: 글과 댓글
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  createComment,
  deleteComment,
  deletePost,
  fetchComments,
  fetchPost,
  reportComment,
  reportPost,
  updateComment,
} from '@/api/posts'
import { errorDetails, errorMessage } from '@/api/http'
import { askConfirm } from '@/composables/useConfirmDialog'
import { useAuthStore } from '@/stores/auth'
import { authorName, boardChip, formatDateTime } from '@/components/community/boardTypes'
import { REPORT_REASONS } from '@/components/community/reportReasons'
import DcArrow from '../../chrome/DcArrow.vue'
import DcShell from '../../chrome/DcShell.vue'
import { useToast } from '../../chrome/useToast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const { toast, say } = useToast()
const id = computed(() => Number(route.params.id))

const post = ref(null)
const comments = ref([])
const total = ref(0)
const failed = ref('')
const text = ref('')
const parent = ref(null)
const busy = ref(false)
const reporting = ref(false)

const mine = computed(() => !!auth.user && post.value?.authorId === auth.user.id)
const attach = computed(() => {
  const a = post.value?.analysis
  if (a) return { name: a.title || a.projectName, to: a.viewable ? `/analyses/${a.id}` : null }
  const c = post.value?.concept
  if (c) return { name: c.name, to: c.viewable ? `/concepts/${c.id}` : null }
  return null
})
const thread = computed(() => {
  const roots = comments.value.filter((c) => !c.parentId)
  return roots.flatMap((root) => [root, ...comments.value.filter((c) => c.parentId === root.id)])
})

async function loadComments() {
  const result = await fetchComments(id.value)
  comments.value = result.items
  total.value = result.total
}
async function load() {
  failed.value = ''
  try {
    post.value = await fetchPost(id.value)
    await loadComments()
  } catch (e) {
    failed.value = errorMessage(e)
  }
}
watch(id, load, { immediate: true })

async function add() {
  if (!text.value.trim() || busy.value) return
  if (!auth.user) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  busy.value = true
  try {
    await createComment(id.value, { content: text.value.trim(), parentId: parent.value?.id })
    text.value = ''
    parent.value = null
    await loadComments()
  } catch (e) {
    say(errorDetails(e)?.content ?? errorMessage(e))
  } finally {
    busy.value = false
  }
}

function replyTo(c) {
  parent.value = c
  document.getElementById('cm')?.focus()
}

const editing = ref(null) // 고치는 중인 댓글 id
const draft = ref('')
function editComment(c) {
  editing.value = c.id
  draft.value = c.content
}
async function saveComment(c) {
  if (!draft.value.trim() || busy.value) return
  busy.value = true
  try {
    await updateComment(id.value, c.id, { content: draft.value.trim() })
    editing.value = null
    await loadComments()
  } catch (e) {
    say(errorDetails(e)?.content ?? errorMessage(e))
  } finally {
    busy.value = false
  }
}

const reportingComment = ref(null) // 신고 사유를 고르는 중인 댓글 id
async function sendCommentReport(c, reason) {
  reportingComment.value = null
  try {
    await reportComment(id.value, c.id, reason)
    say('신고했어요. 관리자가 확인해요')
  } catch (e) {
    say(errorMessage(e))
  }
}

async function removeComment(c) {
  if (!(await askConfirm('댓글을 지울까요?', { confirmLabel: '삭제' }))) return
  try {
    await deleteComment(id.value, c.id)
    await loadComments()
  } catch (e) {
    say(errorMessage(e))
  }
}

async function remove() {
  if (!(await askConfirm('이 글을 지울까요? 댓글도 함께 지워져요.', { confirmLabel: '삭제' })))
    return
  try {
    await deletePost(id.value)
    router.push('/community')
  } catch (e) {
    say(errorMessage(e))
  }
}

async function report(reason) {
  reporting.value = false
  try {
    await reportPost(id.value, reason)
    say('신고했어요. 관리자가 확인해요')
  } catch (e) {
    say(errorMessage(e))
  }
}
</script>

<template>
  <DcShell current="explore" tab="글">
    <div class="pg">
      <p v-if="failed" class="er" role="alert">
        {{ failed }} <RouterLink class="lk" to="/community">목록으로</RouterLink>
      </p>
      <p v-else-if="!post" role="status">불러오는 중</p>
      <template v-else>
        <div class="r">
          <div class="g" style="flex: 1 1 360px">
            <span class="t u">{{ boardChip(post.boardType) }}</span>
            <h1 style="margin-top: 10px">{{ post.title }}</h1>
            <p class="s mu">
              {{ authorName(post) }} · {{ formatDateTime(post.createdAt) }} · 조회
              {{ post.viewCount }}
            </p>
          </div>
          <template v-if="mine">
            <RouterLink class="b wt" :to="`/community/${id}/edit`">수정</RouterLink>
            <button type="button" class="b wt" @click="remove">삭제</button>
          </template>
          <div v-else-if="auth.user" style="position: relative">
            <button
              type="button"
              class="b wt"
              :aria-expanded="reporting"
              @click="reporting = !reporting"
            >
              신고
            </button>
            <div
              v-if="reporting"
              class="drop"
              style="
                position: absolute;
                right: 0;
                top: 100%;
                z-index: 20;
                background: #fff;
                border-radius: 24px;
                padding: 8px;
                width: 180px;
                box-shadow: 0 16px 40px rgba(16, 38, 46, 0.18);
              "
            >
              <button
                v-for="r in REPORT_REASONS"
                :key="r.value"
                type="button"
                class="mi"
                style="width: 100%"
                @click="report(r.value)"
              >
                {{ r.label }}
              </button>
            </div>
          </div>
        </div>
        <div
          class="cols"
          style="
            flex: 1;
            display: grid;
            grid-template-columns: minmax(0, 1fr) minmax(0, 1.1fr);
            gap: 20px;
          "
        >
          <div class="c" style="gap: 16px">
            <section class="w g">
              <p style="font-size: 20px; line-height: 1.75; white-space: pre-wrap">
                {{ post.content }}
              </p>
            </section>
            <component
              :is="attach.to ? RouterLink : 'div'"
              v-if="attach"
              :to="attach.to"
              class="w r"
              style="text-decoration: none"
            >
              <span class="t o">첨부</span>
              <strong class="g" style="font-size: 20px">{{ attach.name }}</strong>
              <DcArrow v-if="attach.to" />
              <span v-else class="s mu">비공개</span>
            </component>
          </div>
          <section class="d c">
            <h2>댓글 {{ total }}</h2>
            <form class="r" style="gap: 8px; flex-wrap: nowrap" @submit.prevent="add">
              <label class="sr" for="cm">댓글</label>
              <input
                id="cm"
                v-model="text"
                class="in"
                maxlength="500"
                :placeholder="parent ? `${parent.authorNickname} 님에게 답글` : '댓글 남기기'"
                style="background: #fff"
              />
              <button class="b or" style="min-height: 60px" :disabled="busy">등록</button>
            </form>
            <ul class="c" style="gap: 10px">
              <li
                v-for="c in thread"
                :key="c.id"
                :style="`background:#fff;border-radius:22px;padding:14px 20px;margin-left:${c.parentId ? 32 : 0}px`"
              >
                <p class="r s">
                  <strong class="g">{{ c.deleted ? '삭제됨' : authorName(c) }}</strong>
                  <template v-if="!c.deleted && auth.user">
                    <template v-if="c.authorId === auth.user.id">
                      <button type="button" class="lk" data-action="edit" @click="editComment(c)">
                        수정
                      </button>
                      <button type="button" class="lk" @click="removeComment(c)">삭제</button>
                    </template>
                    <template v-else>
                      <button v-if="!c.parentId" type="button" class="lk" @click="replyTo(c)">
                        답글
                      </button>
                      <button
                        type="button"
                        class="lk"
                        :aria-expanded="reportingComment === c.id"
                        @click="reportingComment = reportingComment === c.id ? null : c.id"
                      >
                        신고
                      </button>
                    </template>
                  </template>
                </p>
                <p v-if="reportingComment === c.id" class="r" style="gap: 6px">
                  <button
                    v-for="r in REPORT_REASONS"
                    :key="r.value"
                    type="button"
                    class="t"
                    style="border: 0"
                    @click="sendCommentReport(c, r.value)"
                  >
                    {{ r.label }}
                  </button>
                </p>
                <form
                  v-if="editing === c.id"
                  class="c"
                  style="gap: 8px"
                  @submit.prevent="saveComment(c)"
                >
                  <label class="sr" :for="`ce-${c.id}`">댓글 고치기</label>
                  <textarea
                    :id="`ce-${c.id}`"
                    v-model="draft"
                    class="ta"
                    rows="3"
                    maxlength="500"
                  ></textarea>
                  <span class="r" style="gap: 8px">
                    <button class="b or" :disabled="busy">저장하기</button>
                    <button type="button" class="b" @click="editing = null">취소</button>
                  </span>
                </form>
                <p v-else :class="{ mu: c.deleted }">
                  {{ c.deleted ? '삭제된 댓글이에요.' : c.content }}
                </p>
              </li>
            </ul>
          </section>
        </div>
      </template>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
