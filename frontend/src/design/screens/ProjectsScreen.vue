<template>
  <DcShell current="projects" tab="내프로젝트">
    <div class="pg">
      <p v-if="d.wait" class="mu" role="status">{{ d.wait }}</p>
      <div class="r">
        <h1 class="g">내 프로젝트</h1>
        <div
          role="group"
          aria-label="보기 바꾸기"
          style="
            display: inline-flex;
            gap: 4px;
            background: #fff;
            border-radius: 26px;
            padding: 4px;
            width: fit-content;
            max-width: 100%;
            overflow-x: auto;
            flex: none;
          "
          data-scroll
        >
          <template v-for="(g, gIndex) in d.segs" :key="gIndex"
            ><button
              type="button"
              @click="g.go($event)"
              :aria-pressed="g.on"
              :style="`border:0;border-radius:22px;min-height:44px;padding:0 18px;font-weight:700;white-space:nowrap;background:${g.bg};color:${g.fg}`"
            >
              {{ g.t }}
            </button></template
          >
        </div>
        <RouterLink class="b or" :to="L['Analyze']"
          ><svg
            aria-hidden="true"
            width="22"
            height="22"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="3"
            stroke-linecap="round"
            stroke-linejoin="round"
            style="flex: none"
          >
            <path d="M12 5v14M5 12h14"></path></svg
          >분석 요청</RouterLink
        >
      </div>
      <template v-if="d.no"
        ><div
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
            <path d="M8 15H90" stroke="#FF5C1A"></path>
            <path d="M130 15H212" stroke="#C0CDCF" stroke-dasharray="1 22"></path>
          </svg>
          <h2 style="font-size: 32px; font-weight: 900">아직 분석한 프로젝트가 없어요</h2>
          <p>저장소 주소나 ZIP 하나로 시작해요.</p>
          <RouterLink class="b or big" :to="L['Analyze']"
            >분석 요청<svg
              aria-hidden="true"
              width="22"
              height="22"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="3"
              stroke-linecap="round"
              stroke-linejoin="round"
              style="flex: none"
            >
              <path d="M4 12H20M14 6l6 6-6 6"></path></svg
          ></RouterLink></div></template
      ><template v-if="d.t0"
        ><div class="r">
          <div class="g" style="flex: 1 1 260px">
            <label class="sr" for="pq">분석 이름 찾기</label
            ><input
              id="pq"
              class="in"
              :value="d.q"
              @input="d.onQ($event)"
              placeholder="분석 이름 찾기"
              style=""
            />
          </div>
          <div
            role="group"
            aria-label="상태 고르기"
            style="
              display: inline-flex;
              gap: 4px;
              background: #fff;
              border-radius: 26px;
              padding: 4px;
              width: fit-content;
              max-width: 100%;
              overflow-x: auto;
              flex: none;
            "
            data-scroll
          >
            <template v-for="(g, gIndex) in d.fs" :key="gIndex"
              ><button
                type="button"
                @click="g.go($event)"
                :aria-pressed="g.on"
                :style="`border:0;border-radius:22px;min-height:44px;padding:0 18px;font-weight:700;white-space:nowrap;background:${g.bg};color:${g.fg}`"
              >
                {{ g.t }}
              </button></template
            >
          </div>
        </div>
        <ul class="c" style="gap: 16px">
          <li v-for="p in d.rows" :key="p.id" class="w">
            <div class="r">
              <button
                type="button"
                class="g"
                style="
                  border: 0;
                  background: none;
                  text-align: left;
                  padding: 0;
                  min-height: 52px;
                  flex: 1 1 220px;
                "
                @click="p.go()"
              >
                <strong style="font-size: 24px; font-weight: 900; letter-spacing: -0.03em">{{
                  p.t
                }}</strong><br /><span class="s mu">{{ p.s }}</span>
              </button>
              <span
                v-if="p.run"
                style="flex: 1 1 180px; height: 12px; border-radius: 6px; background: #e4ebea"
                ><span
                  :style="`display:block;width:${p.w}%;height:12px;border-radius:6px;background:#FF5C1A`"
                ></span
              ></span>
              <span v-if="p.er" style="flex: 2 1 300px">{{ p.er }}</span>
              <span class="t" :style="`background:${p.bg};color:${p.fg}`">{{ p.st }}</span>
              <RouterLink class="b" :to="`/analyses/${p.id}`">{{ p.b }}</RouterLink>
            </div>
            <div v-if="p.rt.length" style="margin-top: 16px">
              <DcRouteTable :rows="p.rt" />
            </div>
          </li>
        </ul>
        <p v-if="d.nil" class="w">찾는 분석이 없어요. 이름이나 상태를 바꿔 보세요.</p></template
      ><template v-if="d.t1"
        ><section v-for="p in d.cards" :key="p.id" class="w c" style="gap: 18px">
          <div class="r">
            <RouterLink class="g" :to="p.to" style="text-decoration: none; flex: 1 1 220px"
              ><strong style="font-size: 26px; font-weight: 900; letter-spacing: -0.035em">{{
                p.name
              }}</strong
              ><br /><span class="s mu">{{ p.sub }}</span></RouterLink
            >
            <strong style="font-size: 30px; font-weight: 900">{{ p.n }}</strong>
            <RouterLink class="b" :to="p.to">버전 보기</RouterLink>
          </div>
          <DcRouteTable v-if="p.rt.length" :rows="p.rt" />
        </section>
        <p class="mu">
          같은 저장소는 한 프로젝트로 묶여요. 다시 분석하면 버전이 늘고 바뀐 부분을 견줘 볼 수
          있어요.
        </p></template
      >
      <button
        v-if="more && view === 0"
        type="button"
        class="b"
        data-action="more"
        @click="loadMore"
      >
        더 보기
      </button>
    </div>
  </DcShell>
</template>

<script setup>
// 내 프로젝트 (UX-16 시안 12-23 Projects). 분석 보기는 분석 목록, 프로젝트 보기는 저장소 묶음.
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchAnalyses } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { fetchProjects } from '@/api/projects'
import { usePolling } from '@/composables/usePolling'
import { formatDate } from '@/utils/dateFormat'
import DcRouteTable from '../chrome/DcRouteTable.vue'
import DcShell from '../chrome/DcShell.vue'
import { fetchRoutes, routeRows } from '../chrome/useFlowRoutes'
import { L } from '../links'

const router = useRouter()
const view = ref(useRoute().name === 'projects' ? 1 : 0)
const filter = ref(0)
const q = ref('')
const list = ref(null)
// 분석 목록은 50개씩. "더 보기"로 한 쪽 더 읽는다
const pages = ref(1)
const more = ref(false)
function loadMore() {
  pages.value += 1
  polling.start()
}
const projects = ref(null)
const flows = ref({}) // 분석 id → 흐름
const error = ref('')
const FILTERS = ['전체', '완료', '분석 중', '실패']
const running = (a) => !['DONE', 'FAILED'].includes(a.status)

async function load() {
  try {
    const read = []
    for (let page = 1; page <= pages.value; page++) {
      const res = await fetchAnalyses({ page, size: 50 })
      read.push(...res.items)
      more.value = read.length < res.total
    }
    list.value = read
    error.value = ''
    return read.some(running)
  } catch (e) {
    error.value = errorMessage(e)
    return false
  }
}
const polling = usePolling(load, { interval: 3000 })

async function loadProjects() {
  try {
    projects.value = (await fetchProjects({ page: 1, size: 50 })).items
  } catch (e) {
    error.value = errorMessage(e)
  }
}
onMounted(() => {
  polling.start()
  loadProjects()
})
const latestDone = (projectId) =>
  (list.value ?? []).find((a) => a.projectId === projectId && a.status === 'DONE')
// 흐름 표는 앞의 끝난 분석 몇 개만 (요청이 분석마다 여러 번이다)
const TABLES = 3
const wanted = computed(() =>
  view.value
    ? (projects.value ?? [])
        .map((p) => latestDone(p.id)?.id)
        .filter(Boolean)
        .slice(0, TABLES)
    : (list.value ?? [])
        .filter((a) => a.status === 'DONE')
        .slice(0, TABLES)
        .map((a) => a.id),
)
watch(wanted, (ids) => {
  for (const id of ids) {
    if (flows.value[id]) continue
    flows.value[id] = []
    fetchRoutes(id)
      .then((res) => (flows.value[id] = res))
      .catch(() => {})
  }
})

const d = computed(() => {
  const all = list.value ?? []
  const word = q.value.trim().toLowerCase()
  const want = FILTERS[filter.value]
  const state = (a) => (a.status === 'DONE' ? '완료' : a.status === 'FAILED' ? '실패' : '분석 중')
  const COLOR = {
    완료: ['#EDF2F1', '#10262E'],
    실패: ['#FFD9C7', '#10262E'],
    '분석 중': ['#10262E', '#fff'],
  }
  const shown = all.filter(
    (a) =>
      (a.title || a.projectName || '').toLowerCase().includes(word) &&
      (!filter.value || state(a) === want),
  )
  const seg = (current, names) =>
    names.map((t, i) => ({
      t,
      on: current.value === i,
      bg: current.value === i ? '#10262E' : 'transparent',
      fg: current.value === i ? '#fff' : '#10262E',
      go: () => (current.value = i),
    }))
  const loaded = list.value !== null
  return {
    wait: error.value || (loaded ? '' : '불러오는 중'),
    segs: seg(view, ['분석', '프로젝트']),
    fs: seg(filter, FILTERS),
    q: q.value,
    onQ: (e) => (q.value = e.target.value),
    no: loaded && !all.length,
    t0: !!all.length && view.value === 0,
    t1: !!all.length && view.value === 1,
    nil: !shown.length,
    rows: shown.map((a) => ({
      id: a.id,
      t: `${a.title || a.projectName}${a.versionNumber > 1 ? ` v${a.versionNumber}` : ''}`,
      s: formatDate(a.createdAt),
      st: running(a) ? `분석 중 ${a.progress ?? 0}%` : state(a),
      run: running(a),
      w: a.progress ?? 0,
      er: a.status === 'FAILED' ? '분석이 끝까지 가지 못했어요.' : '',
      b: running(a) ? '진행 보기' : a.status === 'FAILED' ? '까닭 보기' : '열기',
      rt: routeRows(flows.value[a.id] ?? []),
      bg: COLOR[state(a)][0],
      fg: COLOR[state(a)][1],
      go: () => router.push(`/analyses/${a.id}`),
    })),
    cards: (projects.value ?? []).map((p) => {
      const routes = flows.value[latestDone(p.id)?.id] ?? []
      const done = routes.filter((f) => f.explained).length
      return {
        id: p.id,
        name: p.name,
        sub: `${p.sourceType === 'ZIP' ? 'ZIP' : 'GitHub'} · 분석 버전 ${p.versionCount}개`,
        n: routes.length ? `${done} / ${routes.length}` : '',
        to: `/projects/${p.id}`,
        rt: routeRows(routes),
      }
    }),
  }
})
</script>
