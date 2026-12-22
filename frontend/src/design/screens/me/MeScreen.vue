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
const view = ref('wish')
const list = ref([])
const failed = ref('')
const busy = ref(false)

const options = computed(() =>
  follows.value
    ? [
        ['followers', '팔로워'],
        ['followings', '팔로잉'],
      ]
    : [
        ['analysis', '공개 분석'],
        ['wish', '저장한 카드'],
        ['challenge', '참여 챌린지'],
      ],
)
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

let turn = 0
async function loadList() {
  const mineTurn = ++turn
  list.value = []
  const kind = follows.value || view.value
  try {
    let rows = []
    if (kind === 'analysis') {
      const result = await fetchPublicAnalyses({ userId: id.value, size: 20 })
      rows = result.items.map((a) => ({
        key: a.id,
        title: a.title || a.projectName,
        sub: monthDay(a.createdAt),
        to: `/analyses/${a.id}`,
      }))
    } else if (kind === 'wish') {
      const result = await fetchUserWishes(id.value, { size: 20 })
      rows = result.items.map((c) => ({
        key: c.id ?? c.conceptId,
        title: c.name,
        sub: categoryLabel(c.category),
        to: `/concepts/${c.id ?? c.conceptId}`,
      }))
    } else if (kind === 'challenge') {
      const result = await fetchUserChallenges(id.value, { size: 20 })
      rows = result.items.map((c) => ({
        key: c.id,
        title: c.title,
        sub: CHALLENGE_STATE(c),
        to: `/challenges/${c.id}`,
      }))
    } else {
      const fetcher = kind === 'followers' ? fetchFollowers : fetchFollowings
      const result = await fetcher(id.value)
      rows = result.items.map((p) => ({
        key: p.id,
        title: p.nickname,
        sub: levelLabel(p.level),
        to: `/users/${p.id}`,
      }))
    }
    if (mineTurn === turn) list.value = rows
  } catch (e) {
    if (mineTurn === turn) failed.value = errorMessage(e)
  }
}
watch(id, loadUser, { immediate: true })
watch([id, view, follows], loadList, { immediate: true })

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
  if (follows.value) router.replace({ query: { tab: value } })
  else view.value = value
}
</script>

<template>
  <DcShell current="">
    <div class="pg">
      <p v-if="failed" class="er" role="alert">{{ failed }}</p>
      <p v-else-if="!user" role="status">불러오는 중</p>
      <div
        v-else
        class="cols"
        style="
          flex: 1;
          display: grid;
          grid-template-columns: minmax(0, 1fr) minmax(0, 1.7fr);
          gap: 20px;
        "
      >
        <section
          class="w c"
          style="justify-content: center; align-items: flex-start; padding: clamp(24px, 3vw, 44px)"
        >
          <span
            aria-hidden="true"
            style="
              width: 120px;
              height: 120px;
              border-radius: 60px;
              display: grid;
              place-items: center;
              background: #dce4ff;
              color: #14308f;
              font-size: 48px;
              font-weight: 900;
            "
            >{{ user.nickname.slice(0, 1) }}</span
          >
          <h1>{{ user.nickname }}</h1>
          <p>{{ user.bio || levelLabel(user.level) }}</p>
          <p class="r">
            <RouterLink class="lk" :to="`/users/${id}/follows?tab=followers`"
              >팔로워 {{ relation.followerCount }}</RouterLink
            >
            <RouterLink class="lk" :to="`/users/${id}/follows?tab=followings`"
              >팔로잉 {{ relation.followingCount }}</RouterLink
            >
          </p>
          <RouterLink v-if="mine" class="b" to="/me/settings">정보 수정</RouterLink>
          <button v-else type="button" class="b or" :disabled="busy" @click="toggle">
            {{ relation.following ? '팔로우 중' : '팔로우' }}
          </button>
        </section>
        <div class="c" style="gap: 20px">
          <section class="d r" style="justify-content: space-around">
            <p style="text-align: center">
              <strong class="big1" style="font-size: 50px">{{
                stats.analysisCount
              }}</strong><br /><span class="s">완료한 분석</span>
            </p>
            <p style="text-align: center">
              <strong class="big1" style="font-size: 50px">{{
                stats.learnedConceptCount
              }}</strong><br /><span class="s">학습한 카드</span>
            </p>
            <p style="text-align: center">
              <strong class="big1" style="font-size: 50px">{{
                stats.quizAccuracy == null ? '-' : `${Math.round(stats.quizAccuracy)}%`
              }}</strong><br /><span class="s">퀴즈 정답률</span>
            </p>
          </section>
          <section class="w c g">
            <DcSeg
              label="보기 바꾸기"
              back="#EDF2F1"
              :options="options"
              :model-value="follows || view"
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
        </div>
      </div>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
