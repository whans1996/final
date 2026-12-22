<script setup>
// 시안(12-23) Public: 다른 사람의 공개 분석
import { ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchPublicAnalyses } from '@/api/showcase'
import { errorMessage } from '@/api/http'
import { levelLabel } from '@/components/team/teamLabels'
import { monthDay } from '../review/dates'
import DcShell from '../../chrome/DcShell.vue'

const query = ref('')
const items = ref([])
const total = ref(0)
const page = ref(1)
const loading = ref(true)
const failed = ref('')
let turn = 0
let timer

async function load(next = 1) {
  const mine = ++turn
  failed.value = ''
  try {
    const result = await fetchPublicAnalyses({
      keyword: query.value.trim(),
      page: next,
      size: 20,
    })
    if (mine !== turn) return
    items.value = next === 1 ? result.items : [...items.value, ...result.items]
    total.value = result.total
    page.value = next
  } catch (e) {
    if (mine === turn) failed.value = errorMessage(e)
  } finally {
    if (mine === turn) loading.value = false
  }
}
load()
watch(query, () => {
  clearTimeout(timer)
  timer = setTimeout(() => load(), 250)
})
</script>

<template>
  <DcShell current="explore" tab="공개 분석">
    <div class="pg">
      <div class="r">
        <h1 class="g">다른 사람은 어떻게 짰을까요?</h1>
        <div style="flex: 1 1 260px; max-width: 420px">
          <label class="sr" for="gq">공개 분석 찾기</label>
          <input
            id="gq"
            v-model="query"
            class="in"
            maxlength="50"
            placeholder="이름이나 기술로 찾기"
            style="background: #fff"
          />
        </div>
      </div>
      <section class="w g">
        <p v-if="loading" role="status">불러오는 중</p>
        <p v-else-if="failed" class="er" role="alert">
          {{ failed }} <button type="button" class="lk" @click="load()">다시 시도</button>
        </p>
        <template v-else>
          <ul>
            <li v-for="p in items" :key="p.id">
              <RouterLink
                class="li"
                :to="`/analyses/${p.id}`"
                style="min-height: 104px; flex-wrap: wrap"
              >
                <span
                  aria-hidden="true"
                  style="
                    flex: none;
                    width: 48px;
                    height: 48px;
                    border-radius: 50%;
                    display: grid;
                    place-items: center;
                    font-weight: 800;
                    background: #dce4ff;
                    color: #14308f;
                  "
                  >{{ p.owner.nickname.slice(0, 1) }}</span
                >
                <span class="g" style="flex: 1 1 240px"
                  ><strong style="font-size: 24px; font-weight: 900; letter-spacing: -0.035em">{{
                    p.title || p.projectName
                  }}</strong
                  ><br />{{ (p.summary ?? '').replaceAll('`', '').slice(0, 80) }}</span
                >
                <span class="s mu">{{ p.techStack?.slice(0, 3).join(' · ') }}</span>
                <span class="s" style="text-align: right; min-width: 110px"
                  ><strong>{{ p.owner.nickname }}</strong
                  ><br />{{ levelLabel(p.level) }} · {{ monthDay(p.createdAt) }}</span
                >
              </RouterLink>
            </li>
          </ul>
          <p v-if="!items.length" style="padding: 24px 0">찾는 분석이 없어요.</p>
          <button v-if="items.length < total" type="button" class="b" @click="load(page + 1)">
            더 보기
          </button>
        </template>
      </section>
    </div>
  </DcShell>
</template>
