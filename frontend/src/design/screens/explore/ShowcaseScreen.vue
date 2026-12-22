<script setup>
// 시안(12-23) Public: 다른 사람의 공개 분석
import { ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchFlowUnits } from '@/api/analyses'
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

// 카드마다 앞의 기능 네 개. 못 읽으면 비워 둔다
const flows = ref({})
function loadFlows(analysis) {
  fetchFlowUnits(analysis.id)
    .then((res) => (flows.value = { ...flows.value, [analysis.id]: (res.units ?? []).slice(0, 4) }))
    .catch(() => {})
}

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
    result.items.slice(0, 6).forEach(loadFlows)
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
      <p v-if="loading" role="status">불러오는 중</p>
      <p v-else-if="failed" class="er" role="alert">
        {{ failed }} <button type="button" class="lk" @click="load()">다시 시도</button>
      </p>
      <template v-else>
        <ul
          style="
            display: grid;
            grid-template-columns: repeat(auto-fill, minmax(min(420px, 100%), 1fr));
            gap: 20px;
            align-items: start;
          "
        >
          <li v-for="p in items" :key="p.id" class="w c" style="gap: 10px">
            <div class="r" style="gap: 12px">
              <span
                aria-hidden="true"
                style="
                  flex: none;
                  width: 44px;
                  height: 44px;
                  border-radius: 50%;
                  display: grid;
                  place-items: center;
                  font-weight: 800;
                  background: #dce4ff;
                  color: #14308f;
                "
                >{{ p.owner.nickname.slice(0, 1) }}</span
              >
              <span class="g"
                ><strong>{{ p.owner.nickname }}</strong
                ><br /><span class="s mu"
                  >{{ levelLabel(p.level) }} · {{ monthDay(p.createdAt) }}</span
                ></span
              >
              <RouterLink class="b" :to="`/analyses/${p.id}`">보기</RouterLink>
            </div>
            <h2>{{ p.title || p.projectName }}</h2>
            <p>{{ (p.summary ?? '').replaceAll('`', '').slice(0, 90) }}</p>
            <p class="s mu">
              {{
                [p.techStack?.slice(0, 3).join(', '), `개념 ${p.conceptCount}`]
                  .filter(Boolean)
                  .join(' · ')
              }}
            </p>
            <ol v-if="flows[p.id]?.length">
              <li v-for="f in flows[p.id]" :key="f.id" class="li" style="min-height: 56px">
                <strong class="g">{{ f.title }}</strong>
                <span class="s mu" style="flex: 1; text-align: right">{{ f.oneLine }}</span>
              </li>
            </ol>
          </li>
        </ul>
        <p v-if="!items.length" class="w">찾는 분석이 없어요.</p>
        <button v-if="items.length < total" type="button" class="b" @click="load(page + 1)">
          더 보기
        </button>
      </template>
    </div>
  </DcShell>
</template>
