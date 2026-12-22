<script setup>
// 시안(12-23) Feed: 팔로우 중 소식 · 사람 찾기
import { ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fetchFeed } from '@/api/feed'
import { follow, unfollow } from '@/api/follows'
import { fetchRecommendations, searchUsers } from '@/api/users'
import { errorMessage } from '@/api/http'
import { FEED_TYPES, isKnownFeedType } from '@/components/feed/feedTypes'
import { levelLabel } from '@/components/team/teamLabels'
import { formatRelativeTime } from '@/utils/relativeTime'
import DcShell from '../../chrome/DcShell.vue'
import { useToast } from '../../chrome/useToast'

const route = useRoute()
const { toast, say } = useToast()
const query = ref(String(route.query.q ?? ''))
const items = ref([])
const users = ref([])
const failed = ref('')
const loading = ref(true)
const finding = ref(true)
let turn = 0
let timer

const AVATAR =
  'flex:none;width:56px;height:56px;border-radius:50%;display:grid;place-items:center;font-weight:800;background:#DCE4FF;color:#14308F'

async function load() {
  failed.value = ''
  loading.value = true
  try {
    const result = await fetchFeed()
    items.value = result.items.filter((i) => isKnownFeedType(i.type))
    page.value = 1
    hasMore.value = result.total > result.size
  } catch (e) {
    failed.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}
const page = ref(1)
const hasMore = ref(false)
async function more() {
  try {
    const result = await fetchFeed(page.value + 1)
    page.value += 1
    items.value = [...items.value, ...result.items.filter((i) => isKnownFeedType(i.type))]
    hasMore.value = result.total > result.page * result.size
  } catch (e) {
    failed.value = errorMessage(e)
  }
}
async function find() {
  const mine = ++turn
  try {
    const q = query.value.trim()
    const result = q ? await searchUsers(q) : await fetchRecommendations()
    if (mine === turn) users.value = result.items
  } catch (e) {
    if (mine === turn) failed.value = errorMessage(e)
  } finally {
    if (mine === turn) finding.value = false
  }
}
load()
find()
watch(query, () => {
  clearTimeout(timer)
  timer = setTimeout(find, 250)
})
// '사람 찾기'로 들어오면 찾기 칸에서 시작한다
const box = ref(null)
watch([box, () => route.query.tab], ([el, tab]) => tab === 'people' && el?.focus())

async function toggle(user) {
  try {
    if (user.following) await unfollow(user.id)
    else await follow(user.id)
    user.following = !user.following
  } catch (e) {
    say(errorMessage(e))
  }
}
</script>

<template>
  <DcShell current="explore" tab="소식">
    <div class="pg">
      <h1>함께 배우는 사람들</h1>
      <p v-if="failed" class="er" role="alert">
        {{ failed }} <button type="button" class="lk" @click="(load(), find())">다시 시도</button>
      </p>
      <div
        class="cols"
        style="
          display: grid;
          grid-template-columns: minmax(0, 1.3fr) minmax(0, 1fr);
          gap: 20px;
          align-items: start;
        "
      >
        <section class="w c" style="gap: 4px">
          <h2>팔로우 중 소식</h2>
          <p v-if="loading" role="status">불러오는 중</p>
          <ul v-else>
            <li v-for="p in items" :key="p.id">
              <RouterLink
                class="li"
                :to="FEED_TYPES[p.type].to(p.target.id)"
                style="min-height: 96px"
              >
                <span aria-hidden="true" :style="AVATAR">{{ p.actor.nickname.slice(0, 1) }}</span>
                <span class="g"
                  ><span class="s"
                    >{{ p.actor.nickname }} 님이 {{ FEED_TYPES[p.type].sentence }}</span
                  ><br /><strong style="font-size: 21px; letter-spacing: -0.025em">{{
                    p.target.title
                  }}</strong></span
                >
                <span class="s mu">{{ formatRelativeTime(p.createdAt) }}</span>
              </RouterLink>
            </li>
          </ul>
          <button v-if="hasMore" type="button" class="b" data-action="more-feed" @click="more">
            더 보기
          </button>
          <p v-if="!loading && !items.length" style="padding: 24px 0">
            팔로우한 사람의 소식이 여기에 모여요. 사람 찾기에서 시작해 보세요.
          </p>
        </section>
        <section class="d c">
          <h2>사람 찾기</h2>
          <label class="sr" for="uq">닉네임 찾기</label>
          <input
            id="uq"
            ref="box"
            v-model="query"
            class="in"
            maxlength="20"
            placeholder="닉네임으로 찾기"
            style="background: #fff"
          />
          <p v-if="finding" role="status">불러오는 중</p>
          <ul v-else>
            <li v-for="p in users" :key="p.id" class="li" style="min-height: 84px; gap: 12px">
              <span aria-hidden="true" :style="AVATAR">{{ p.nickname.slice(0, 1) }}</span>
              <span class="g"
                ><RouterLink :to="`/users/${p.id}`" style="text-decoration: none"
                  ><strong style="font-size: 19px">{{ p.nickname }}</strong></RouterLink
                ><br /><span class="s mu">{{ p.bio || levelLabel(p.level) }}</span></span
              >
              <button
                type="button"
                class="b"
                :aria-pressed="p.following"
                :style="`background:${p.following ? '#10262E' : '#fff'};color:${p.following ? '#fff' : '#10262E'};padding:0 16px`"
                @click="toggle(p)"
              >
                {{ p.following ? '팔로우 중' : '팔로우' }}
              </button>
            </li>
          </ul>
          <p v-if="!finding && !users.length">찾는 사람이 없어요.</p>
        </section>
      </div>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
