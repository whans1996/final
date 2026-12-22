<script setup>
// 시안(12-23) Menu: 찾기와 전체 메뉴 (main을 덮는다)
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { fetchConcepts } from '@/api/concepts'
import { fetchPosts } from '@/api/posts'
import { useAuthStore } from '@/stores/auth'

const emit = defineEmits(['close'])
const router = useRouter()
const auth = useAuthStore()

const GROUPS = computed(() => [
  ['대시보드', [['대시보드', '/dashboard']]],
  [
    '내 프로젝트',
    [
      ['내 프로젝트', '/analyses'],
      ['분석 요청', '/analyses/new'],
      ['팀', '/teams'],
      ['개념 카드', '/concepts'],
    ],
  ],
  [
    '복습',
    [
      ['오늘 복습', '/review'],
      ['복습 계획', '/review?tab=plans'],
      ['오답 노트', '/review?tab=wrong'],
    ],
  ],
  ['면접 준비', [['면접 준비', '/interview']]],
  [
    '둘러보기',
    [
      ['글', '/community'],
      ['공개 분석', '/showcase'],
      ['소식', '/feed'],
      ['챌린지', '/challenges'],
      ['개발 뉴스', '/news'],
    ],
  ],
  [
    '나',
    [
      ['프로필', `/users/${auth.user?.id}`],
      ['알림', '/notifications'],
      ['설정', '/me/settings'],
      ['도움말', '/help'],
      ...(auth.user?.role === 'ADMIN' ? [['관리자', '/admin']] : []),
    ],
  ],
])

const q = ref('')
const input = ref(null)
const found = ref([])
let turn = 0
let timer

const screens = computed(() => {
  const word = q.value.trim().replaceAll(' ', '').toLowerCase()
  if (!word) return []
  return GROUPS.value.flatMap(([group, links]) =>
    links
      .filter(([label]) => label.replaceAll(' ', '').toLowerCase().includes(word))
      .map(([label, to]) => ({ label, to, kind: group })),
  )
})
const results = computed(() => [...screens.value, ...found.value].slice(0, 12))

watch(q, (value) => {
  clearTimeout(timer)
  const mine = ++turn
  const word = value.trim()
  found.value = []
  if (word.length < 2) return
  timer = setTimeout(async () => {
    const [cards, posts] = await Promise.all([
      fetchConcepts({ keyword: word, size: 5 }).catch(() => ({ items: [] })),
      fetchPosts({ keyword: word, size: 5 }).catch(() => ({ items: [] })),
    ])
    if (mine !== turn) return
    found.value = [
      ...cards.items.map((c) => ({ label: c.name, to: `/concepts/${c.id}`, kind: '카드' })),
      ...posts.items.map((p) => ({ label: p.title, to: `/community/${p.id}`, kind: '글' })),
    ]
  }, 250)
})

function go(to) {
  emit('close')
  router.push(to)
}
onMounted(() => input.value?.focus())
</script>

<template>
  <div
    role="dialog"
    aria-label="찾기"
    style="
      position: absolute;
      inset: 0;
      z-index: 30;
      background: #10262e;
      color: #fff;
      padding: clamp(20px, 4vw, 52px);
      overflow: auto;
      display: flex;
      flex-direction: column;
      gap: 32px;
    "
  >
    <form @submit.prevent="results[0] && go(results[0].to)">
      <label class="sr" for="find">찾기</label>
      <input
        id="find"
        ref="input"
        v-model="q"
        class="in"
        autocomplete="off"
        placeholder="화면, 카드, 글 찾기"
        style="height: 72px; border-radius: 36px; font-size: 22px; background: #fff"
      />
    </form>
    <div v-if="q.trim()" class="c" style="gap: 8px">
      <button
        v-for="(r, i) in results"
        :key="`${r.kind}${r.to}`"
        type="button"
        class="r"
        :style="`border:0;border-radius:24px;min-height:60px;padding:8px 24px;text-align:left;font-size:19px;font-weight:700;background:${i ? 'rgba(255,255,255,.08)' : '#FF5C1A'};color:${i ? '#fff' : '#10262E'}`"
        @click="go(r.to)"
      >
        <span class="g">{{ r.label }}</span>
        <span class="s" style="font-weight: 400">{{ r.kind }}</span>
      </button>
      <p v-if="!results.length">찾는 것이 없어요.</p>
    </div>
    <div
      v-else
      style="
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(min(150px, 100%), 1fr));
        gap: 32px 20px;
      "
    >
      <div v-for="[title, links] in GROUPS" :key="title">
        <h2 style="font-size: 25px; font-weight: 900; margin-bottom: 10px">{{ title }}</h2>
        <ul>
          <li v-for="[label, to] in links" :key="to">
            <RouterLink
              :to="to"
              style="
                display: flex;
                align-items: center;
                min-height: 50px;
                color: #d6e1e4;
                text-decoration: none;
                font-size: 19px;
              "
              @click="emit('close')"
              >{{ label }}</RouterLink
            >
          </li>
        </ul>
      </div>
    </div>
    <div class="r" style="margin-top: auto; color: #d6e1e4; gap: 10px 28px">
      <span>Ctrl K 찾기</span>
      <span>Esc 닫기</span>
    </div>
  </div>
</template>
