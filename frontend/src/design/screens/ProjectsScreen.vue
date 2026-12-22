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
        <section class="w g">
          <ul>
            <template v-for="(p, pIndex) in d.rows" :key="pIndex"
              ><li>
                <button
                  type="button"
                  class="li"
                  @click="p.go($event)"
                  style="
                    border-left: 0;
                    border-right: 0;
                    border-bottom: 0;
                    background: none;
                    width: 100%;
                    text-align: left;
                    flex-wrap: wrap;
                    min-height: 92px;
                  "
                >
                  <span class="g" style="flex: 1 1 220px"
                    ><strong style="font-size: 23px; font-weight: 900; letter-spacing: -0.03em">{{
                      p.t
                    }}</strong
                    ><br /><span class="s mu">{{ p.s }}</span></span
                  ><template v-if="p.run"
                    ><span
                      style="flex: 1 1 180px; height: 12px; border-radius: 6px; background: #e4ebea"
                      ><span
                        :style="`display:block;width:${p.w}%;height:12px;border-radius:6px;background:#FF5C1A`"
                      ></span></span></template
                  ><span class="t" :style="`background:${p.bg};color:${p.fg}`">{{ p.st }}</span>
                </button>
              </li></template
            >
          </ul>
          <template v-if="d.nil"
            ><p style="padding: 20px 0">
              찾는 분석이 없어요. 이름이나 상태를 바꿔 보세요.
            </p></template
          >
        </section></template
      ><template v-if="d.t1"
        ><div class="g2" style="flex: 1">
          <RouterLink
            v-for="p in d.cards"
            :key="p.id"
            class="w"
            :to="p.to"
            style="text-decoration: none; display: flex; flex-direction: column; gap: 20px"
            ><span style="flex: 1; display: grid; align-items: center"
              ><svg
                aria-hidden="true"
                viewBox="0 0 320 124"
                width="100%"
                height="230"
                fill="none"
                stroke-linecap="round"
                stroke-width="8"
              >
                <path
                  d="M10 112C60 112 60 108 110 108H200C240 108 250 92 310 92"
                  :stroke="p.mc.m3"
                ></path>
                <path
                  d="M10 78C60 78 60 98 110 98H200C240 98 250 82 310 82"
                  :stroke="p.mc.m2"
                ></path>
                <path d="M10 60C60 60 60 42 110 42H310" :stroke="p.mc.m1"></path>
                <path d="M10 12C60 12 60 32 110 32H310" :stroke="p.mc.m0"></path></svg></span
            ><span class="r"
              ><span class="g"
                ><strong style="font-size: 26px; font-weight: 900; letter-spacing: -0.035em">{{
                  p.name
                }}</strong
                ><br /><span class="s">분석 버전 {{ p.vn }}개</span></span
              ><strong style="font-size: 34px; font-weight: 900">{{ p.n }}</strong></span
            ></RouterLink
          >
          <section class="d c" style="justify-content: center">
            <h2 style="font-size: 28px; font-weight: 900">같은 저장소는 한 프로젝트로 묶여요</h2>
            <p>다시 분석하면 버전이 하나 늘고, 바뀐 부분을 비교해 볼 수 있어요.</p>
          </section>
        </div></template
      >
    </div>
  </DcShell>
</template>

<script setup>
// 내 프로젝트 (UX-16 시안 12-23 Projects). 분석 보기는 분석 목록, 프로젝트 보기는 저장소 묶음.
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchAnalyses, fetchFlowUnits } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { fetchProjects } from '@/api/projects'
import { usePolling } from '@/composables/usePolling'
import { formatDate } from '@/utils/dateFormat'
import DcShell from '../chrome/DcShell.vue'
import { L } from '../links'

const router = useRouter()
const view = ref(useRoute().name === 'projects' ? 1 : 0)
const filter = ref(0)
const q = ref('')
const list = ref(null)
const projects = ref(null)
const flows = ref({})
const error = ref('')
const FILTERS = ['전체', '완료', '분석 중', '실패']
const running = (a) => !['DONE', 'FAILED'].includes(a.status)

async function load() {
  try {
    const res = await fetchAnalyses({ page: 1, size: 50 })
    list.value = res.items
    error.value = ''
    return res.items.some(running)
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
// 프로젝트 보기의 노선 색은 가장 새 분석의 흐름 진도
watch([view, projects, list], () => {
  if (!view.value) return
  for (const p of projects.value ?? []) {
    const latest = (list.value ?? []).find((a) => a.projectId === p.id && a.status === 'DONE')
    if (!latest || flows.value[p.id]) continue
    flows.value[p.id] = []
    fetchFlowUnits(latest.id)
      .then((res) => (flows.value[p.id] = res.units))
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
      t: `${a.title || a.projectName}${a.versionNumber > 1 ? ` v${a.versionNumber}` : ''}`,
      s: formatDate(a.createdAt),
      st: running(a) ? `분석 중 ${a.progress ?? 0}%` : state(a),
      run: running(a),
      w: a.progress ?? 0,
      bg: COLOR[state(a)][0],
      fg: COLOR[state(a)][1],
      go: () => router.push(`/analyses/${a.id}`),
    })),
    cards: (projects.value ?? []).map((p) => {
      const units = flows.value[p.id] ?? []
      const done = units.filter((u) => u.nextStage === 'DONE').length
      const color = (i) =>
        units[i]?.nextStage === 'DONE' ? '#10262E' : i === done && units[i] ? '#FF5C1A' : '#C0CDCF'
      return {
        id: p.id,
        name: p.name,
        vn: p.versionCount,
        n: units.length ? `${done} / ${units.length}` : '',
        to: `/projects/${p.id}`,
        mc: { m0: color(0), m1: color(1), m2: color(2), m3: color(3) },
      }
    }),
  }
})
</script>
