<script setup>
// 시안(12-23) Me: 내 프로필·다른 사람 프로필·팔로우 목록
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchUser, fetchUserStats } from '@/api/users'
import { fetchUserChallenges } from '@/api/challenges'
import { fetchFollowStatus, fetchFollowers, fetchFollowings, follow, unfollow } from '@/api/follows'
import { fetchPublicAnalyses } from '@/api/showcase'
import { fetchUserWishes } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { categoryLabel } from '@/utils/conceptCategories'
import { levelLabel } from '@/components/team/teamLabels'
import { monthDay } from '../review/dates'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'
import { useToast } from '../../chrome/useToast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const { toast, say } = useToast()

const id = computed(() => Number(route.params.id))
const mine = computed(() => auth.user?.id === id.value)
const follows = computed(() =>
  route.name === 'user-follows'
    ? route.query.tab === 'followings'
      ? 'followings'
      : 'followers'
    : '',
)

const user = ref(null)
const stats = ref(null)
const relation = ref(null)
const list = ref([]) // 팔로워·팔로잉
const shelf = ref({}) // 공개 분석·저장한 카드·참여 챌린지
const failed = ref('')
const busy = ref(false)

const options = [
  ['followers', '팔로워'],
  ['followings', '팔로잉'],
]
const COLUMNS = computed(() => [
  {
    key: 'analysis',
    title: '공개 분석',
    empty: mine.value
      ? '아직 공개한 분석이 없어요. 공개하면 다른 사람이 내 흐름을 따라가 볼 수 있어요.'
      : '아직 공개한 분석이 없어요.',
    more: {
      label: mine.value ? '공개할 분석 고르기' : '공개 분석 둘러보기',
      to: mine.value ? '/analyses' : '/showcase',
    },
  },
  {
    key: 'wish',
    title: '저장한 카드',
    empty: '아직 저장한 카드가 없어요.',
    more: { label: '카드 더 보기', to: '/concepts' },
  },
  {
    key: 'challenge',
    title: '참여 챌린지',
    empty: '아직 참여한 챌린지가 없어요.',
    more: { label: '챌린지 보기', to: '/challenges' },
  },
])
const CHALLENGE_STATE = (c) =>
  c.completedAt ? '달성 완료' : c.status === 'ENDED' ? '종료' : '진행 중'

async function loadUser() {
  failed.value = ''
  user.value = null
  try {
    const [profile, numbers, status] = await Promise.all([
      fetchUser(id.value),
      fetchUserStats(id.value),
      fetchFollowStatus(id.value),
    ])
    user.value = profile
    stats.value = numbers
    relation.value = status
  } catch (e) {
    failed.value = errorMessage(e)
  }
}

const READERS = {
  analysis: async (userId) =>
    (await fetchPublicAnalyses({ userId, size: 4 })).items.map((a) => ({
      key: a.id,
      title: a.title || a.projectName,
      sub: monthDay(a.createdAt),
      to: `/analyses/${a.id}`,
    })),
  wish: async (userId) =>
    (await fetchUserWishes(userId, { size: 4 })).items.map((c) => ({
      key: c.id ?? c.conceptId,
      title: c.name,
      sub: categoryLabel(c.category),
      to: `/concepts/${c.id ?? c.conceptId}`,
    })),
  challenge: async (userId) =>
    (await fetchUserChallenges(userId, { size: 4 })).items.map((c) => ({
      key: c.id,
      title: c.title,
      sub: CHALLENGE_STATE(c),
      to: `/challenges/${c.id}`,
    })),
}

let turn = 0
async function loadList() {
  const mineTurn = ++turn
  list.value = []
  shelf.value = {}
  const userId = id.value
  try {
    if (follows.value) {
      const fetcher = follows.value === 'followers' ? fetchFollowers : fetchFollowings
      const result = await fetcher(userId)
      const rows = result.items.map((p) => ({
        key: p.id,
        title: p.nickname,
        sub: levelLabel(p.level),
        to: `/users/${p.id}`,
      }))
      if (mineTurn === turn) list.value = rows
      return
    }
    for (const [key, read] of Object.entries(READERS))
      read(userId)
        .then((rows) => mineTurn === turn && (shelf.value = { ...shelf.value, [key]: rows }))
        .catch((e) => mineTurn === turn && (failed.value = errorMessage(e)))
  } catch (e) {
    if (mineTurn === turn) failed.value = errorMessage(e)
  }
}
watch(id, loadUser, { immediate: true })
watch([id, follows], loadList, { immediate: true })

async function toggle() {
  if (!auth.user) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  busy.value = true
  try {
    relation.value = relation.value.following ? await unfollow(id.value) : await follow(id.value)
  } catch (e) {
    say(errorMessage(e))
  } finally {
    busy.value = false
  }
}

function choose(value) {
  router.replace({ query: { tab: value } })
}
</script>

<template>
  <DcShell current="">
    <div class="pg">
      <p v-if="failed" class="er" role="alert">{{ failed }}</p>
      <p v-else-if="!user" role="status">불러오는 중</p>
      <template v-else>
        <section class="w r" style="gap: 20px 28px">
          <span
            aria-hidden="true"
            style="
              flex: none;
              width: 88px;
              height: 88px;
              border-radius: 44px;
              display: grid;
              place-items: center;
              background: #dce4ff;
              color: #14308f;
              font-size: 36px;
              font-weight: 900;
            "
            >{{ user.nickname.slice(0, 1) }}</span
          >
          <div class="g" style="flex: 1 1 240px">
            <h1>{{ user.nickname }}</h1>
            <p>{{ user.bio || levelLabel(user.level) }}</p>
            <p class="r s" style="gap: 12px">
              <span class="mu">{{ levelLabel(user.level) }}</span>
              <RouterLink class="lk" :to="`/users/${id}/follows?tab=followers`"
                >팔로워 {{ relation.followerCount }}</RouterLink
              >
              <RouterLink class="lk" :to="`/users/${id}/follows?tab=followings`"
                >팔로잉 {{ relation.followingCount }}</RouterLink
              >
            </p>
          </div>
          <p style="text-align: center">
            <strong style="font-size: 36px; font-weight: 900">{{
              stats.analysisCount
            }}</strong><br /><span class="s">완료한 분석</span>
          </p>
          <p style="text-align: center">
            <strong style="font-size: 36px; font-weight: 900">{{
              stats.learnedConceptCount
            }}</strong><br /><span class="s">학습한 카드</span>
          </p>
          <p style="text-align: center">
            <strong style="font-size: 36px; font-weight: 900">{{
              stats.quizAccuracy == null ? '-' : `${Math.round(stats.quizAccuracy)}%`
            }}</strong><br /><span class="s">퀴즈 정답률</span>
          </p>
          <RouterLink v-if="mine" class="b" to="/me/settings">정보 수정</RouterLink>
          <button v-else type="button" class="b or" :disabled="busy" @click="toggle">
            {{ relation.following ? '팔로우 중' : '팔로우' }}
          </button>
        </section>
        <section v-if="follows" class="w c">
          <DcSeg
            label="보기 바꾸기"
            back="#EDF2F1"
            :options="options"
            :model-value="follows"
            @update:model-value="choose"
          />
          <ul>
            <li v-for="row in list" :key="row.key">
              <RouterLink class="li" :to="row.to" style="min-height: 76px">
                <strong class="g" style="font-size: 19px">{{ row.title }}</strong><span
                  class="s mu"
                  >{{ row.sub }}</span
                >
              </RouterLink>
            </li>
          </ul>
          <p v-if="!list.length">아직 없어요.</p>
        </section>
        <div v-else class="g2" style="align-items: stretch">
          <section v-for="col in COLUMNS" :key="col.key" class="w c">
            <h2>{{ col.title }}</h2>
            <ul v-if="shelf[col.key]?.length">
              <li v-for="row in shelf[col.key]" :key="row.key">
                <RouterLink class="li" :to="row.to" style="min-height: 76px">
                  <span class="g"
                    ><strong style="font-size: 18px">{{ row.title }}</strong
                    ><br /><span class="s mu">{{ row.sub }}</span></span
                  >
                </RouterLink>
              </li>
            </ul>
            <p v-else-if="shelf[col.key]" class="mu">{{ col.empty }}</p>
            <p v-else role="status">불러오는 중</p>
            <RouterLink
              class="b"
              :to="col.more.to"
              style="align-self: flex-start; margin-top: auto"
            >
              {{ col.more.label }}
            </RouterLink>
          </section>
        </div>
      </template>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
