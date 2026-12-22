<script setup>
// 시안(12-23) Feed: 팔로우 중 소식 · 사람 찾기
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchFeed } from '@/api/feed'
import { follow, unfollow } from '@/api/follows'
import { fetchRecommendations, searchUsers } from '@/api/users'
import { errorMessage } from '@/api/http'
import { FEED_TYPES, isKnownFeedType } from '@/components/feed/feedTypes'
import { levelLabel } from '@/components/team/teamLabels'
import { formatRelativeTime } from '@/utils/relativeTime'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'
import { useToast } from '../../chrome/useToast'

const route = useRoute()
const router = useRouter()
const { toast, say } = useToast()
const people = computed(() => route.query.tab === 'people')
const query = ref(String(route.query.q ?? ''))
const items = ref([])
const users = ref([])
const failed = ref('')
const loading = ref(true)
let turn = 0
let timer

const AVATAR =
  'flex:none;width:56px;height:56px;border-radius:50%;display:grid;place-items:center;font-weight:800;background:#DCE4FF;color:#14308F'

async function load() {
  const mine = ++turn
  failed.value = ''
  try {
    if (!people.value) {
      const result = await fetchFeed()
      if (mine === turn) items.value = result.items.filter((i) => isKnownFeedType(i.type))
    } else {
      const q = query.value.trim()
      const result = q ? await searchUsers(q) : await fetchRecommendations()
      if (mine === turn) users.value = result.items
    }
  } catch (e) {
    if (mine === turn) failed.value = errorMessage(e)
  } finally {
    if (mine === turn) loading.value = false
  }
}
watch(
  people,
  () => {
    loading.value = true
    load()
  },
  { immediate: true },
)
watch(query, () => {
  clearTimeout(timer)
  timer = setTimeout(load, 250)
})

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
      <div class="r">
        <h1 class="g">함께 배우는 사람들</h1>
        <DcSeg
          label="보기 바꾸기"
          :options="[
            ['', '소식'],
            ['people', '사람 찾기'],
          ]"
          :model-value="people ? 'people' : ''"
          @update:model-value="(v) => router.replace({ query: v ? { tab: v } : {} })"
        />
      </div>
      <p v-if="failed" class="er" role="alert">
        {{ failed }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <template v-if="!people">
        <section class="w g">
          <p v-if="loading" role="status">불러오는 중</p>
          <ul v-else>
            <li v-for="p in items" :key="p.id">
              <RouterLink
                class="li"
                :to="FEED_TYPES[p.type].to(p.target.id)"
                style="min-height: 104px"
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
          <p v-if="!loading && !items.length" style="padding: 24px 0">
            팔로우한 사람의 소식이 여기에 모여요. 사람 찾기에서 시작해 보세요.
          </p>
        </section>
      </template>
      <template v-else>
        <label class="sr" for="uq">닉네임 찾기</label>
        <input
          id="uq"
          v-model="query"
          class="in"
          maxlength="20"
          placeholder="닉네임으로 찾기"
          style="background: #fff"
        />
        <section class="w g">
          <p v-if="loading" role="status">불러오는 중</p>
          <ul v-else>
            <li v-for="p in users" :key="p.id" class="li" style="min-height: 92px">
              <span aria-hidden="true" :style="AVATAR">{{ p.nickname.slice(0, 1) }}</span>
              <span class="g"
                ><strong style="font-size: 20px">{{ p.nickname }}</strong
                ><br /><span class="s mu">{{ p.bio || levelLabel(p.level) }}</span></span
              >
              <button
                type="button"
                class="b"
                :aria-pressed="p.following"
                :style="`background:${p.following ? '#10262E' : '#EDF2F1'};color:${p.following ? '#fff' : '#10262E'}`"
                @click="toggle(p)"
              >
                {{ p.following ? '팔로우 중' : '팔로우' }}
              </button>
            </li>
          </ul>
          <p v-if="!loading && !users.length" style="padding: 24px 0">찾는 사람이 없어요.</p>
        </section>
      </template>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
