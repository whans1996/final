<template>
  <DcShell current="today">
    <div class="pg">
      <p v-if="d.state" class="mu" role="status">{{ d.state }}</p>
      <template v-if="d.first"
        ><div class="r">
          <h1 class="g">{{ d.app.me }} 님, 첫 기능부터 배워요</h1>
          <button type="button" class="b or big" @click="d.stepGo($event)">
            {{ d.stepT
            }}<svg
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
              <path d="M4 12H20M14 6l6 6-6 6"></path>
            </svg>
          </button>
        </div>
        <ol
          class="st5"
          style="
            position: relative;
            display: flex;
            justify-content: space-between;
            gap: 12px;
            margin: 18px 0;
          "
        >
          <span
            aria-hidden="true"
            class="wm"
            style="
              position: absolute;
              left: 52px;
              right: 52px;
              top: 46px;
              height: 14px;
              background: #c0cdcf;
            "
          ></span
          ><template v-for="(k, kIndex) in d.steps" :key="kIndex"
            ><li
              style="
                position: relative;
                display: flex;
                flex-direction: column;
                align-items: center;
                gap: 14px;
                width: 120px;
                text-align: center;
              "
            >
              <span
                :style="`width:106px;height:106px;border-radius:50%;box-sizing:border-box;display:grid;place-items:center;background:${k.bg};border:8px solid ${k.bd}`"
                ><svg
                  aria-hidden="true"
                  width="38"
                  height="38"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2.4"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                >
                  <path :d="k.d"></path></svg></span
              ><strong style="font-size: 18px; line-height: 1.35">{{ k.t }}</strong>
            </li></template
          >
        </ol>
        <div
          class="cols"
          style="
            flex: 1;
            display: grid;
            grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
            gap: 20px;
          "
        >
          <div
            class="w"
            style="display: flex; flex-direction: column; justify-content: center; gap: 18px"
          >
            <h2 style="font-size: 32px; font-weight: 900">내 프로젝트로 시작하기</h2>
            <p>GitHub 저장소 주소나 ZIP 하나면 돼요.</p>
            <RouterLink class="b big" :to="L['Analyze']" style="align-self: flex-start"
              >새 프로젝트 분석</RouterLink
            >
          </div>
          <div
            class="d"
            style="display: flex; flex-direction: column; justify-content: center; gap: 18px"
          >
            <h2 style="font-size: 32px; font-weight: 900">올릴 코드가 없다면</h2>
            <p>샘플 기능을 로그인 없이도 따라가 볼 수 있어요.</p>
            <RouterLink class="b wt big" :to="L['Try']" style="align-self: flex-start"
              >샘플 기능 따라가 보기</RouterLink
            >
          </div>
        </div></template
      ><template v-if="d.back"
        ><div class="r" style="gap: 18px 32px">
          <div class="r" style="gap: 16px">
            <p class="big1">{{ d.n }} / {{ d.all }}</p>
            <h1 style="font-size: 22px; letter-spacing: -0.03em">설명할 수<br />있는 기능</h1>
          </div>
          <div
            role="img"
            aria-label="설명할 수 있는 기능"
            style="display: flex; align-items: center; flex: 1 1 220px; min-width: 0"
          >
            <template v-for="(k, kIndex) in d.rd" :key="kIndex"
              ><span :style="`flex:${k.l};height:10px;background:${k.lc}`"></span
              ><span
                :style="`flex:none;width:34px;height:34px;border-radius:50%;box-sizing:border-box;background:${k.bg};border:5px solid ${k.bd}`"
              ></span
            ></template>
          </div>
          <p>
            <strong style="font-size: 24px; font-weight: 900">{{ d.streak }}일 연속</strong
            ><br /><span class="s mu">이번 달 휴식권 {{ d.freezes }}일</span>
          </p>
          <RouterLink class="b wt big" :to="L['Analyze']"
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
            >새 프로젝트 분석</RouterLink
          >
        </div>
        <div
          class="cols"
          style="
            flex: 1;
            display: grid;
            grid-template-columns: minmax(0, 1.15fr) minmax(0, 1fr);
            gap: 20px;
          "
        >
          <section
            style="
              background: #ff5c1a;
              border-radius: 28px;
              padding: 30px 32px;
              display: flex;
              flex-direction: column;
              justify-content: space-between;
              gap: 18px;
            "
          >
            <template v-if="d.nx"
              ><div>
                <h2>이어서 하기</h2>
                <p
                  style="
                    font-size: clamp(34px, 3.6vw, 54px);
                    font-weight: 900;
                    letter-spacing: -0.05em;
                    line-height: 1.2;
                  "
                >
                  {{ d.nxT }}
                </p>
                <p>{{ d.projectName }}</p>
              </div>
              <div
                role="img"
                aria-label="네 단계 진행"
                style="display: flex; align-items: center; max-width: 420px"
              >
                <template v-for="(k, kIndex) in d.nr" :key="kIndex"
                  ><span :style="`flex:${k.l};height:10px;background:${k.lc}`"></span
                  ><span
                    :style="`flex:none;width:30px;height:30px;border-radius:50%;box-sizing:border-box;background:${k.bg};border:5px solid ${k.bd}`"
                  ></span
                ></template>
              </div>
              <button
                type="button"
                class="b ik big"
                @click="d.nxGo($event)"
                style="align-self: flex-start"
              >
                {{ d.nxB
                }}<svg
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
                  <path d="M4 12H20M14 6l6 6-6 6"></path>
                </svg></button></template
            ><template v-if="d.none"
              ><h2 style="font-size: 38px; font-weight: 900">모든 기능을 설명할 수 있어요</h2>
              <RouterLink class="b ik big" :to="L['Interview']" style="align-self: flex-start"
                >면접 질문 답하기<svg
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
                  <path d="M4 12H20M14 6l6 6-6 6"></path></svg></RouterLink
            ></template>
          </section>
          <section class="w c" aria-label="오늘 할 일" style="gap: 0; padding: 14px 28px">
            <div class="li">
              <span class="g"
                ><strong style="font-size: 23px; font-weight: 900">{{ d.dueT }}</strong></span
              ><button type="button" class="b" @click="d.dueGo($event)">{{ d.dueB }}</button>
            </div>
            <div class="li">
              <span class="g"
                ><strong style="font-size: 23px; font-weight: 900"
                  >오늘 목표 {{ d.act }} / {{ d.s.goal }}</strong
                ><br /><span class="s mu">{{ d.goalT }}</span></span
              >
              <div
                role="img"
                aria-label="오늘 목표"
                style="display: flex; align-items: center; width: 130px"
              >
                <template v-for="(k, kIndex) in d.gr" :key="kIndex"
                  ><span :style="`flex:${k.l};height:10px;background:${k.lc}`"></span
                  ><span
                    :style="`flex:none;width:24px;height:24px;border-radius:50%;box-sizing:border-box;background:${k.bg};border:5px solid ${k.bd}`"
                  ></span
                ></template>
              </div>
            </div>
            <button
              type="button"
              class="li"
              @click="d.cardGo($event)"
              style="
                border-left: 0;
                border-right: 0;
                border-bottom: 0;
                background: none;
                text-align: left;
                width: 100%;
              "
            >
              <span class="g"
                ><strong style="font-size: 23px; font-weight: 900">{{ d.conceptT }}</strong
                ><br /><span class="s mu">{{ d.conceptS }}</span></span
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
                <path d="M4 12H20M14 6l6 6-6 6"></path>
              </svg>
            </button>
          </section>
        </div>
        <section class="w" style="padding: 18px 28px">
          <div class="r" style="gap: 12px 26px">
            <span class="wm" style="width: 150px"
              ><svg
                aria-hidden="true"
                viewBox="0 0 320 124"
                width="100%"
                height="58"
                fill="none"
                stroke-linecap="round"
                stroke-width="8"
              >
                <path
                  d="M10 112C60 112 60 108 110 108H200C240 108 250 92 310 92"
                  :stroke="d.mc.m3"
                ></path>
                <path
                  d="M10 78C60 78 60 98 110 98H200C240 98 250 82 310 82"
                  :stroke="d.mc.m2"
                ></path>
                <path d="M10 60C60 60 60 42 110 42H310" :stroke="d.mc.m1"></path>
                <path d="M10 12C60 12 60 32 110 32H310" :stroke="d.mc.m0"></path></svg></span
            ><RouterLink :to="d.projectTo" class="g" style="flex: 1 1 220px; text-decoration: none"
              ><strong style="font-size: 22px; font-weight: 900">{{ d.projectName }}</strong
              ><br /><span class="s mu">{{ d.pj }}</span></RouterLink
            >
            <p style="text-align: center; min-width: 76px">
              <strong style="font-size: 26px; line-height: 1.2; font-weight: 900">{{
                d.questions
              }}</strong><br /><span class="s">질문</span>
            </p>
            <p style="text-align: center; min-width: 76px">
              <strong style="font-size: 26px; line-height: 1.2; font-weight: 900">{{
                d.ans
              }}</strong><br /><span class="s">답한 질문</span>
            </p>
            <p style="text-align: center; min-width: 76px">
              <strong style="font-size: 26px; line-height: 1.2; font-weight: 900">{{
                d.good
              }}</strong><br /><span class="s">잘 답한 질문</span>
            </p>
            <button type="button" class="b" @click="d.more($event)" :aria-expanded="d.op">
              {{ d.moreT }}
            </button>
          </div>
          <template v-if="d.op"
            ><div
              class="drop cols"
              style="
                display: grid;
                grid-template-columns: 1fr 1.2fr 1fr;
                gap: 32px;
                padding: 26px 0 12px;
              "
            >
              <div>
                <h3>이번 달</h3>
                <div
                  role="img"
                  aria-label="이번 달 학습 달력"
                  style="
                    display: grid;
                    grid-template-columns: repeat(7, 1fr);
                    gap: 6px;
                    margin-top: 12px;
                  "
                >
                  <span
                    v-for="(c, i) in d.days"
                    :key="i"
                    :title="c.t"
                    :style="`aspect-ratio:1.4;border-radius:8px;background:${c.c}`"
                  ></span>
                </div>
              </div>
              <div class="c">
                <h3>{{ d.jobT }}</h3>
                <div v-for="t in d.tracks" :key="t.name">
                  <p class="r s" style="justify-content: space-between">
                    <strong>{{ t.name }}</strong><span>{{ t.p }}%</span>
                  </p>
                  <div style="height: 12px; border-radius: 6px; background: #e4ebea">
                    <div
                      :style="`width:${t.p}%;height:12px;border-radius:6px;background:#1F46F0`"
                    ></div>
                  </div>
                </div>
                <p v-if="!d.tracks.length" class="s mu">설정에서 목표 직무를 고르면 보여요</p>
              </div>
              <div class="c">
                <h3>AI 사용량</h3>
                <p v-for="u in d.usage" :key="u.t">
                  <strong style="font-size: 24px; font-weight: 900"
                    >{{ u.used }} / {{ u.limit }}회</strong
                  ><br /><span class="s">{{ u.t }} · {{ u.left }}회 남음</span>
                </p>
                <p v-if="!d.usage.length" class="s mu">{{ d.usageNote }}</p>
              </div>
            </div></template
          >
        </section></template
      >
    </div>
  </DcShell>
</template>

<script setup>
// SC-04 대시보드 (UX-16 시안 12-23 Today). 마크업은 시안 그대로, 값만 우리 API에서 온다.
import { computed, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { fetchAiUsage } from '@/api/aiUsage'
import { fetchCareerReadiness } from '@/api/career'
import { fetchLearningCalendar, fetchLearningSummary } from '@/api/learning'
import { fetchInterviewReadiness } from '@/api/users'
import { errorMessage } from '@/api/http'
import { useJourney, loadJourney } from '@/composables/useJourney'
import { useAuthStore } from '@/stores/auth'
import { journeyAction, FLOW_STAGE_LABELS, JOURNEY_STEPS } from '@/utils/journeyNext'
import DcShell from '../chrome/DcShell.vue'
import { L } from '../links'
import { road } from '../parts'

const auth = useAuthStore()
const router = useRouter()

const summary = ref(null)
const failed = ref('')
const readiness = ref([])
const career = ref(null)
const calendar = ref(null)
const usage = ref(null)
const op = ref(false)

const recent = computed(
  () => readiness.value.find((p) => p.analysisStatus === 'DONE') ?? readiness.value[0] ?? null,
)
const recentId = computed(() =>
  recent.value?.analysisStatus === 'DONE' ? recent.value.analysisId : null,
)
const { journey } = useJourney(recentId)

fetchLearningSummary()
  .then((data) => (summary.value = data))
  .catch((e) => (failed.value = errorMessage(e)))
fetchInterviewReadiness({ limit: 3 })
  .then((data) => {
    readiness.value = data.projects ?? []
    if (recentId.value != null) loadJourney(recentId.value)
  })
  .catch(() => {})

function more() {
  op.value = !op.value
  if (!op.value || calendar.value) return
  fetchLearningCalendar()
    .then((data) => (calendar.value = data))
    .catch(() => {})
  fetchCareerReadiness()
    .then((data) => (career.value = data))
    .catch(() => {})
  fetchAiUsage()
    .then((data) => (usage.value = data))
    .catch(() => {})
}

const DAY_COLORS = { MET: '#FF5C1A', READ: '#FF9B70', FREEZE: '#FFD9C7', NONE: '#E4EBEA' }
const USAGE_NAMES = { ANALYSIS: '분석', QA: 'AI에게 묻기' }
const STAGES = ['READ', 'CHECK', 'EXPLAIN', 'INTERVIEW']

const d = computed(() => {
  const s = summary.value
  const onboarding = s?.onboarding ?? {}
  const first = !!s && !onboarding.analyzed
  const p = recent.value
  const next = journey.value?.next ?? null
  const action = next && p ? journeyAction(p.analysisId, next, p.projectId) : null
  const stage = next?.kind === 'FLOW_UNIT' ? STAGES.indexOf(next.stage) : -1
  const goal = s?.dailyGoal ?? 0
  const count = s?.todayCount ?? 0
  const due = s?.todayReviewCount ?? 0
  const concept = s?.nextConcept
  const flows = s?.explainableFlows ?? { explained: 0, goal: 0 }
  const done = [
    onboarding.analyzed,
    onboarding.analyzed && !!journey.value?.read?.done,
    onboarding.flowRead,
    onboarding.flowExplained,
    onboarding.reviewDone,
  ]
  const at = done.findIndex((x) => !x)
  const current = Math.max(0, at)
  const FIRST_STEPS = [
    ['분석 시작하기', 'M12 16V5M7 10l5-5 5 5M5 19h14', L.Analyze],
    ['지도 보기', 'M4 6l5-2 6 2 5-2v14l-5 2-6-2-5 2zM9 4v14M15 6v14', action?.to ?? L.Projects],
    ['첫 기능 읽기', 'M5 6h9a4 4 0 0 1 0 8H9a3 3 0 0 0 0 6h10', action?.to ?? L.Projects],
    ['첫 설명 통과', 'M5 5h14v10H11l-5 4v-4H5z', action?.to ?? L.Projects],
    ['복습 하나 하기', 'M4 12a8 8 0 1 0 3-6.2M4 4v5h5', L.Review],
  ]
  const mc = {}
  const stepsDone = JOURNEY_STEPS.map((q) => !!journey.value?.[q.key]?.done)
  const now = stepsDone.indexOf(false)
  stepsDone.forEach((ok, i) => (mc['m' + i] = ok ? '#10262E' : i === now ? '#FF5C1A' : '#C0CDCF'))
  return {
    state: failed.value || (s ? '' : '불러오는 중'),
    app: { me: auth.user?.nickname ?? '' },
    first,
    back: !!s && !first,
    steps: FIRST_STEPS.map(([t, path], i) => ({
      t,
      d: path,
      bg: done[i] ? '#FF5C1A' : '#fff',
      bd: done[i] ? '#FF5C1A' : i === at ? '#10262E' : '#C0CDCF',
    })),
    stepT: FIRST_STEPS[current][0],
    stepGo: () => router.push(FIRST_STEPS[current][2]),
    n: flows.explained,
    all: flows.goal,
    rd: road(flows.goal, flows.explained),
    streak: s?.streak ?? 0,
    freezes: s?.freezesLeft ?? 0,
    nx: !!action,
    none: !action && !!journey.value,
    nxT: next?.kind === 'FLOW_UNIT' ? next.title : action?.label,
    nxB: stage >= 0 ? FLOW_STAGE_LABELS[next.stage] : '이어서 하기',
    nr: road(4, Math.max(0, stage)),
    nxGo: () => router.push(action.to),
    projectName: p?.projectName ?? '',
    projectTo: p ? `/projects/${p.projectId}` : L.Projects,
    dueT: due ? `오늘 복습 ${due}개` : '오늘 복습할 카드가 없어요',
    dueB: due ? '복습 시작' : '새 개념 1장 배우기',
    dueGo: () =>
      router.push(due ? L.Review : concept ? `/concepts/${concept.concept.id}` : L.Cards),
    s: { goal },
    act: Math.min(count, goal),
    goalT: count >= goal ? '오늘 목표를 채웠어요' : `목표까지 ${goal - count}개`,
    gr: road(goal, count).slice(0, 5),
    conceptT: concept ? `다음 개념, ${concept.concept.name}` : '개념 카드 둘러보기',
    conceptS: concept ? `${concept.analysisTitle}에 나와요` : '내 코드와 이어지는 개념을 골라 봐요',
    cardGo: () => router.push(concept ? `/concepts/${concept.concept.id}` : L.Cards),
    mc,
    pj: !p
      ? ''
      : p.analysisStatus === 'DONE'
        ? `분석 완료 · ${action?.label ?? '모든 기능을 마쳤어요'}`
        : p.analysisStatus === 'FAILED'
          ? '분석에 실패했어요'
          : '분석하는 중',
    questions: p?.questionCount ?? 0,
    ans: p?.answeredCount ?? 0,
    good: p?.goodCount ?? 0,
    op: op.value,
    more,
    moreT: op.value ? '기록 접기' : '기록 더 보기',
    days: (calendar.value?.days ?? []).map((c) => ({ t: c.date, c: DAY_COLORS[c.status] })),
    jobT: career.value?.jobRoleName ? `${career.value.jobRoleName} 직무 준비도` : '직무 준비도',
    tracks: (career.value?.tracks ?? []).map((t) => ({
      name: t.name,
      p: t.total ? Math.round((t.studied / t.total) * 100) : 0,
    })),
    usage: (usage.value?.items ?? [])
      .filter((u) => USAGE_NAMES[u.kind] && !usage.value.exempt)
      .map((u) => ({ t: USAGE_NAMES[u.kind], used: u.used, limit: u.limit, left: u.remaining })),
    usageNote: usage.value?.exempt ? '사용 한도가 없는 계정이에요' : '불러오는 중',
  }
})
</script>
