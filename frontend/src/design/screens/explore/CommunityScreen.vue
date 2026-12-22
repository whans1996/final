<script setup>
// 시안(12-23) Explore: 커뮤니티 글 목록
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchPosts } from '@/api/posts'
import { errorMessage } from '@/api/http'
import { useTypewriter } from '@/composables/useTypewriter'
import {
  BOARD_TYPES,
  authorName,
  boardChip,
  formatShortDate,
} from '@/components/community/boardTypes'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'

const hint = useTypewriter('제목이나 내용 찾기')
const route = useRoute()
const router = useRouter()
const board = computed(() => route.query.board ?? '')
const options = [['', '전체'], ...BOARD_TYPES.map((b) => [b.value, b.chip])]
const query = ref(String(route.query.keyword ?? ''))
const posts = ref([])
const total = ref(0)
const page = ref(1)
const loading = ref(true)
const failed = ref('')
let turn = 0
let timer

const ATTACH = { ANALYSIS: '분석', CONCEPT: '개념 카드' }

async function load(next = 1) {
  const mine = ++turn
  if (next === 1) loading.value = true
  failed.value = ''
  try {
    const result = await fetchPosts({
      boardType: board.value,
      keyword: query.value.trim(),
      page: next,
      size: 20,
    })
    if (mine !== turn) return
    posts.value = next === 1 ? result.items : [...posts.value, ...result.items]
    total.value = result.total
    page.value = next
  } catch (e) {
    if (mine === turn) failed.value = errorMessage(e)
  } finally {
    if (mine === turn) loading.value = false
  }
}
watch(board, () => load(), { immediate: true })
watch(query, () => {
  clearTimeout(timer)
  timer = setTimeout(() => load(), 250)
})
</script>

<template>
  <DcShell current="explore" tab="글">
    <div class="pg">
      <div class="r">
        <DcSeg
          label="글 종류"
          :options="options"
          :model-value="board"
          @update:model-value="(v) => router.replace({ query: v ? { board: v } : {} })"
        />
        <div class="g" style="flex: 1 1 220px">
          <label class="sr" for="eq">글 찾기</label>
          <input
            id="eq"
            v-model="query"
            class="in"
            maxlength="50"
            :placeholder="hint"
            style="background: #fff"
          />
        </div>
        <RouterLink class="b or big" to="/community/write">글쓰기</RouterLink>
      </div>
      <section class="w g">
        <p v-if="loading" role="status">불러오는 중</p>
        <p v-else-if="failed" class="er" role="alert">
          {{ failed }} <button type="button" class="lk" @click="load()">다시 시도</button>
        </p>
        <template v-else>
          <ul>
            <li v-for="p in posts" :key="p.id">
              <RouterLink class="li" :to="`/community/${p.id}`" style="min-height: 84px">
                <span class="g"
                  ><span class="s mu">{{ boardChip(p.boardType) }}</span
                  ><br /><strong style="font-size: 21px; letter-spacing: -0.03em">{{
                    p.title
                  }}</strong
                  ><template v-if="p.attachmentType"
                    ><br /><span class="s">첨부: {{ ATTACH[p.attachmentType] }}</span></template
                  ></span
                >
                <span class="s mu" style="text-align: right"
                  >{{ authorName(p) }}<br />{{ formatShortDate(p.createdAt) }} · 조회
                  {{ p.viewCount }} · 댓글 {{ p.commentCount }}</span
                >
              </RouterLink>
            </li>
          </ul>
          <p v-if="!posts.length" style="padding: 24px 0">
            찾는 글이 없어요. 궁금한 점을 직접 물어보세요.
          </p>
          <button v-if="posts.length < total" type="button" class="b" @click="load(page + 1)">
            더 보기
          </button>
        </template>
      </section>
    </div>
  </DcShell>
</template>
