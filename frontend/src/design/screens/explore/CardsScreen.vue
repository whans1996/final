<script setup>
// 시안(12-23) Cards: 개념 카드 목록
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchConcepts, fetchConceptTrack, fetchConceptTracks } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import { useTypewriter } from '@/composables/useTypewriter'
import { useAuthStore } from '@/stores/auth'
import { CONCEPT_CATEGORIES, categoryLabel } from '@/utils/conceptCategories'
import { learningStatusOf } from '@/utils/learningStatus'
import { levelLabel } from '@/components/team/teamLabels'
import DcSelect from '../../chrome/DcSelect.vue'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'

const hint = useTypewriter('카드 찾기')
const CATEGORY_OPTIONS = [{ value: '', label: '모든 카테고리' }, ...CONCEPT_CATEGORIES]
const DIFFICULTY_OPTIONS = [
  { value: '', label: '모든 난이도' },
  { value: 'BEGINNER', label: '입문' },
  { value: 'JUNIOR', label: '주니어' },
  { value: 'SENIOR', label: '숙련' },
]
const SORT_OPTIONS = [
  { value: '', label: '기본 순서' },
  { value: 'POPULAR', label: '인기순' },
  { value: 'LATEST', label: '최신순' },
]
const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const scope = computed(() => (auth.user && route.query.scope === 'MINE' ? 'MINE' : ''))
const q = ref(String(route.query.keyword ?? ''))
const category = ref(String(route.query.category ?? ''))
const difficulty = ref(String(route.query.difficulty ?? ''))
const trackKey = ref('')
const sort = ref('')
const items = ref([])
const tracks = ref([])
const track = ref(null)
const total = ref(0)
const page = ref(1)
const loading = ref(true)
const failed = ref('')
let turn = 0
let timer

const trackOptions = computed(() => [
  { value: '', label: '학습 트랙 전체' },
  ...tracks.value.map((t) => ({ value: t.key, label: t.name })),
])

const SIZE = 20
const STATUS_BG = { WRONG: '#FFD9C7', PLANNED: '#DCE4FF', LEARNED: '#D4F0DA', READ: '#EDF2F1' }
const pages = computed(() => Math.max(1, Math.ceil(total.value / SIZE)))

async function load(next = 1) {
  const mine = ++turn
  failed.value = ''
  try {
    if (trackKey.value) {
      const result = await fetchConceptTrack(trackKey.value)
      if (mine !== turn) return
      track.value = result
      const word = q.value.trim().toLowerCase()
      const found = result.cards.filter(
        (c) =>
          (!word || c.name.toLowerCase().includes(word)) &&
          (!category.value || c.category === category.value) &&
          (!difficulty.value || c.difficulty === difficulty.value),
      )
      total.value = found.length
      items.value = found
        .slice((next - 1) * SIZE, next * SIZE)
        .map((c) => ({ ...c, learningStatus: c.read ? 'READ' : null }))
    } else {
      track.value = null
      const result = await fetchConcepts({
        keyword: q.value.trim(),
        category: category.value,
        difficulty: difficulty.value,
        sort: sort.value,
        scope: scope.value,
        page: next,
        size: SIZE,
      })
      if (mine !== turn) return
      items.value = result.items
      total.value = result.total
    }
    page.value = next
  } catch (e) {
    if (mine === turn) failed.value = errorMessage(e)
  } finally {
    if (mine === turn) loading.value = false
  }
}

watch([scope, category, difficulty, trackKey, sort], () => load(), { immediate: true })
watch(q, () => {
  clearTimeout(timer)
  timer = setTimeout(() => load(), 250)
})
fetchConceptTracks()
  .then((result) => (tracks.value = result.items ?? result))
  .catch(() => {})
</script>

<template>
  <DcShell current="projects" tab="개념 카드">
    <div class="pg">
      <div class="r">
        <h1 data-coach="concept-cards">개념 카드</h1>
        <DcSeg
          v-if="auth.user"
          label="보기 바꾸기"
          :options="[
            ['', '전체'],
            ['MINE', '내 카드'],
          ]"
          :model-value="scope"
          @update:model-value="(v) => router.replace({ query: v ? { scope: v } : {} })"
        />
        <div class="g" style="flex: 1 1 240px">
          <label class="sr" for="cq">카드 찾기</label>
          <input
            id="cq"
            v-model="q"
            class="in"
            maxlength="50"
            :placeholder="hint"
            style="background: #fff"
          />
        </div>
      </div>
      <div class="r" style="gap: 8px">
        <label class="sr" for="c1">카테고리</label>
        <DcSelect id="c1" v-model="category" :options="CATEGORY_OPTIONS" />
        <label class="sr" for="c2">난이도</label>
        <DcSelect id="c2" v-model="difficulty" :options="DIFFICULTY_OPTIONS" />
        <label class="sr" for="c4">학습 트랙</label>
        <DcSelect id="c4" v-model="trackKey" :options="trackOptions" />
        <label class="sr" for="c3">정렬</label>
        <DcSelect id="c3" v-model="sort" :options="SORT_OPTIONS" :disabled="!!trackKey" />
        <span class="g"></span>
        <strong role="status">{{ total }}장</strong>
      </div>
      <p v-if="track" class="d drop" style="padding: 16px 24px">{{ track.description }}</p>
      <p v-if="loading" role="status">불러오는 중</p>
      <p v-else-if="failed" class="er" role="alert">
        {{ failed }} <button type="button" class="lk" @click="load()">다시 시도</button>
      </p>
      <template v-else>
        <div
          style="
            flex: 1;
            display: grid;
            grid-template-columns: repeat(auto-fill, minmax(min(250px, 100%), 1fr));
            grid-auto-rows: minmax(150px, auto);
            align-content: start;
            gap: 14px;
          "
        >
          <RouterLink
            v-for="c in items"
            :key="c.id"
            :to="`/concepts/${c.id}`"
            class="w"
            style="
              text-decoration: none;
              display: flex;
              flex-direction: column;
              justify-content: space-between;
              gap: 14px;
              padding: 20px 22px;
            "
          >
            <span class="r" style="justify-content: space-between; width: 100%">
              <span class="s mu"
                >{{ categoryLabel(c.category) }} · {{ levelLabel(c.difficulty) }}</span
              >
              <span
                v-if="c.learningStatus"
                class="t"
                :style="`background:${STATUS_BG[c.learningStatus]}`"
                >{{ learningStatusOf(c.learningStatus)?.label }}</span
              >
            </span>
            <strong
              style="
                font-size: 20px;
                line-height: 1.35;
                font-weight: 900;
                letter-spacing: -0.035em;
                overflow-wrap: anywhere;
              "
              >{{ c.name }}</strong
            >
          </RouterLink>
        </div>
        <div
          v-if="!items.length"
          style="
            flex: 1;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            text-align: center;
            gap: 16px;
            min-height: 320px;
          "
        >
          <svg
            aria-hidden="true"
            width="220"
            height="30"
            fill="none"
            stroke-width="12"
            stroke-linecap="round"
          >
            <path d="M8 15H90" stroke="#FF5C1A" />
            <path d="M130 15H212" stroke="#C0CDCF" stroke-dasharray="1 22" />
          </svg>
          <h2 style="font-size: 32px; font-weight: 900">찾는 카드가 없어요</h2>
          <p>다른 말로 찾거나 거르기를 바꿔 보세요.</p>
        </div>
        <div v-if="pages > 1" class="r" style="justify-content: center">
          <button type="button" class="b wt" :disabled="page <= 1" @click="load(page - 1)">
            이전
          </button>
          <strong>{{ page }} / {{ pages }}</strong>
          <button type="button" class="b wt" :disabled="page >= pages" @click="load(page + 1)">
            다음
          </button>
        </div>
      </template>
    </div>
  </DcShell>
</template>
