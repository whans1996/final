<script setup>
// 시안(12-23) Write: 글쓰기·수정
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createPost, fetchPost, updatePost } from '@/api/posts'
import { fetchAnalyses, fetchAnalysis } from '@/api/analyses'
import { fetchConcept, fetchConcepts } from '@/api/concepts'
import { errorDetails, errorMessage } from '@/api/http'
import { useLeaveGuard } from '@/composables/useLeaveGuard'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { BOARD_TYPES, DEFAULT_BOARD_TYPE, isBoardType } from '@/components/community/boardTypes'
import DcSelect from '../../chrome/DcSelect.vue'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'

const route = useRoute()
const router = useRouter()
const id = computed(() => (route.name === 'post-edit' ? Number(route.params.id) : null))

const asked = route.query.board ?? route.query.boardType
const board = ref(isBoardType(asked) ? asked : DEFAULT_BOARD_TYPE)
const title = ref(String(route.query.title ?? ''))
const content = ref('')
const kind = ref('none')
const analysisId = ref(null)
const conceptId = ref(null)
const analyses = ref([])
const concepts = ref([])
const failed = ref('')
const busy = ref(false)

// 쓰던 글을 두고 떠나면 묻는다. 새로고침·탭 닫기는 브라우저 경고 (useLeaveGuard)
const attached = () =>
  kind.value === 'analysis' ? analysisId.value : kind.value === 'concept' ? conceptId.value : null
const snapshot = (heading = title.value, body = content.value) =>
  JSON.stringify([board.value, heading, body, kind.value, attached()])
const initial = ref(snapshot())
let submitted = false
const {
  open: leaveOpen,
  stay,
  leave,
  dialog: leaveDialog,
} = useLeaveGuard(() => !submitted && snapshot() !== initial.value)

const KINDS = [
  ['none', '첨부 없음'],
  ['analysis', '내 분석 첨부'],
  ['concept', '개념 카드 첨부'],
]

watch(kind, async (value) => {
  try {
    if (value === 'analysis' && !analyses.value.length) {
      const result = await fetchAnalyses({ page: 1, size: 50, status: 'DONE' })
      analyses.value = result.items
      analysisId.value ??= analyses.value[0]?.id ?? null
    }
    if (value === 'concept' && !concepts.value.length) {
      concepts.value = (await fetchConcepts({ size: 50 })).items
      conceptId.value ??= concepts.value[0]?.id ?? null
    }
  } catch (e) {
    failed.value = errorMessage(e)
  }
})

// 카드 상세(?conceptId=)·분석 도구(?analysisId=)에서 오면 첨부를 미리 채운다
async function prefill() {
  const conceptAsked = Number(route.query.conceptId) || null
  const analysisAsked = Number(route.query.analysisId) || null
  try {
    if (conceptAsked) {
      const concept = await fetchConcept(conceptAsked)
      const list = (await fetchConcepts({ size: 50 })).items
      concepts.value = [concept, ...list.filter((c) => c.id !== concept.id)]
      conceptId.value = concept.id
      kind.value = 'concept'
    } else if (analysisAsked) {
      const analysis = await fetchAnalysis(analysisAsked)
      // 서버는 내 공개 DONE 분석만 첨부를 받는다
      if (analysis.status !== 'DONE' || !analysis.mine || !analysis.isPublic) {
        failed.value = '공개한 내 분석만 첨부할 수 있어요.'
        return
      }
      const list = (await fetchAnalyses({ page: 1, size: 50, status: 'DONE' })).items
      analyses.value = list.some((a) => a.id === analysis.id) ? list : [analysis, ...list]
      analysisId.value = analysis.id
      kind.value = 'analysis'
    }
  } catch (e) {
    failed.value = errorMessage(e)
  }
}

onMounted(async () => {
  if (!id.value) {
    await prefill()
    // 미리 채운 첨부까지가 처음 상태다. 불러오는 동안 쓴 글은 바뀐 것으로 본다
    initial.value = snapshot(String(route.query.title ?? ''), '')
    return
  }
  try {
    const post = await fetchPost(id.value, { countView: false })
    board.value = post.boardType
    title.value = post.title
    content.value = post.content
    conceptId.value = post.concept?.id ?? null
    analysisId.value = post.analysis?.id ?? null
    kind.value = post.analysis ? 'analysis' : post.concept ? 'concept' : 'none'
    initial.value = snapshot()
  } catch (e) {
    failed.value = errorMessage(e)
  }
})

async function submit() {
  if (busy.value) return
  if (!title.value.trim() || !content.value.trim()) {
    failed.value = '제목과 내용을 적어 주세요.'
    return
  }
  busy.value = true
  failed.value = ''
  const body = {
    boardType: board.value,
    title: title.value.trim(),
    content: content.value.trim(),
    analysisId: kind.value === 'analysis' ? analysisId.value : null,
    conceptId: kind.value === 'concept' ? conceptId.value : null,
  }
  try {
    const saved = id.value ? await updatePost(id.value, body) : await createPost(body)
    submitted = true
    router.push(`/community/${saved?.id ?? id.value}`)
  } catch (e) {
    failed.value = Object.values(errorDetails(e) ?? {})[0] ?? errorMessage(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <DcShell current="explore" tab="글">
    <div class="pg">
      <div class="r">
        <h1 class="g">{{ id ? '글 수정' : '어디가 막혔나요?' }}</h1>
        <DcSeg
          v-model="board"
          label="글 종류"
          :options="BOARD_TYPES.map((b) => [b.value, b.chip])"
        />
      </div>
      <form
        class="cols"
        style="
          flex: 1;
          display: grid;
          grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr);
          gap: 20px;
        "
        @submit.prevent="submit"
      >
        <div class="c">
          <label class="sr" for="wt">제목</label>
          <input
            id="wt"
            v-model="title"
            class="in"
            placeholder="제목"
            style="height: 68px; font-size: 22px; font-weight: 700; background: #fff"
            maxlength="100"
          />
          <label class="sr" for="wb">내용</label>
          <textarea
            id="wb"
            v-model="content"
            class="ta"
            maxlength="5000"
            placeholder="무엇을 해 봤고 어디서 막혔는지 적어 주세요"
            style="
              flex: 1;
              min-height: 240px;
              background: #fff;
              border-radius: 28px;
              padding: 26px;
              font-size: 19px;
            "
          ></textarea>
          <p role="alert" class="er" style="min-height: 1.5em">{{ failed }}</p>
        </div>
        <section class="d c">
          <h2>첨부</h2>
          <div role="group" aria-label="첨부" class="c" style="gap: 8px">
            <button
              v-for="[value, name] in KINDS"
              :key="value"
              type="button"
              class="op"
              :aria-pressed="kind === value"
              :style="`border-color:${kind === value ? '#1F46F0' : 'transparent'}`"
              @click="kind = value"
            >
              {{ name }}
            </button>
          </div>
          <template v-if="kind === 'analysis'">
            <label for="wa" style="font-weight: 700">분석</label>
            <DcSelect
              id="wa"
              v-model="analysisId"
              :options="analyses.map((a) => ({ value: a.id, label: a.title || a.projectName }))"
            />
            <p>비공개 분석은 나만 열 수 있어요.</p>
          </template>
          <template v-else-if="kind === 'concept'">
            <label for="wc" style="font-weight: 700">카드</label>
            <DcSelect
              id="wc"
              v-model="conceptId"
              :options="concepts.map((c) => ({ value: c.id, label: c.name }))"
            />
          </template>
          <button class="b or big" style="margin-top: auto" :disabled="busy">
            {{ id ? '저장' : '등록' }}
          </button>
        </section>
      </form>
    </div>
    <ConfirmDialog v-model:open="leaveOpen" v-bind="leaveDialog" @confirm="leave" @cancel="stay" />
  </DcShell>
</template>
