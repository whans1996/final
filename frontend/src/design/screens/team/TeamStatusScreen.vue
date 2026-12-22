<script setup>
// 시안(12-23) TeamStatus: 이해 · 멤버 · 담당 · 질문함
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  PEER_ANSWER_MAX,
  PEER_QUESTION_MAX,
  answerPeerQuestion,
  fetchPeerQuestions,
  fetchTeam,
  fetchTeamStatus,
  sendPeerQuestion,
} from '@/api/teams'
import { errorMessage } from '@/api/http'
import { shareLevelLabel } from '@/components/team/teamLabels'
import { monthDay } from '../review/dates'
import DcSelect from '../../chrome/DcSelect.vue'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'
import { useToast } from '../../chrome/useToast'

const route = useRoute()
const router = useRouter()
const { toast, say } = useToast()
const id = computed(() => Number(route.params.id))
const tab = computed(() => route.query.tab ?? 'status')
const days = computed(() => (route.query.days === '30' ? 30 : 7))
const set = (patch) => router.replace({ query: { ...route.query, ...patch } })

const team = ref(null)
const data = ref(null)
const failed = ref('')
const box = ref(route.query.box === 'sent' ? 'sent' : 'received')
const questions = ref([])
const replies = ref({})
const to = ref(Number(route.query.ask) || '')
const folder = ref(String(route.query.path ?? ''))
const body = ref('')
const busy = ref(false)

const folders = computed(() => data.value?.map?.folders ?? [])
const memberCount = computed(() => data.value?.summary.memberCount ?? 0)
const others = computed(() => (data.value?.members ?? []).filter((m) => !m.me))
const percent = (n) => (memberCount.value ? Math.round((n / memberCount.value) * 100) : 0)
const weak = computed(() =>
  folders.value
    .filter((f) => f.understoodCount != null)
    .sort((a, b) => a.understoodCount - b.understoodCount)
    .slice(0, 3),
)
// 최근 몇 주의 팀 학습량. 막대 길이는 가장 많은 값에 맞춘다
const weeks = computed(() => {
  const rows = data.value?.weekly ?? []
  const top = Math.max(1, ...rows.flatMap((w) => [w.quiz, w.review]))
  return rows.map((w, i) => {
    const [, month, day] = w.weekStart.split('-').map(Number)
    return {
      key: w.weekStart,
      title: i === rows.length - 1 ? '이번 주' : `${month}월 ${day}일 주`,
      bars: [
        ['퀴즈', `${w.quiz}번`, (w.quiz / top) * 100, '#1F46F0'],
        ['복습', `${w.review}장`, (w.review / top) * 100, '#FF5C1A'],
      ],
    }
  })
})
const totals = computed(() => {
  const s = data.value?.summary
  if (!s) return []
  const show = (n, unit = '') => (n == null ? '-' : `${n}${unit}`)
  return [
    [show(s.reviewDoneRate, '%'), '복습 완료율'],
    [show(s.quizCount), '푼 퀴즈'],
    [show(s.analysisCount), '팀 분석'],
    [show(s.reviewCount), '복습한 카드'],
  ]
})
const about = (m) => {
  if (!m.me && m.shareLevel !== 'DETAIL') return `공개 범위: ${shareLevelLabel(m.shareLevel)}`
  return `퀴즈 ${m.quizCount ?? 0}개 · 복습 ${m.reviewCount ?? 0}장 · 면접 답 ${m.interviewAnswerCount ?? 0}개`
}

async function load() {
  failed.value = ''
  try {
    let result = await fetchTeamStatus(id.value, {
      days: days.value,
      projectId: Number(route.query.project) || null,
    })
    if (!result.map && result.projects.length) {
      result = await fetchTeamStatus(id.value, {
        days: days.value,
        projectId: result.projects[0].id,
      })
    }
    data.value = result
  } catch (e) {
    failed.value = errorMessage(e)
  }
}
watch([id, days], load, { immediate: true })
watch(
  id,
  (value) =>
    fetchTeam(value)
      .then((r) => (team.value = r))
      .catch(() => {}),
  { immediate: true },
)

async function loadQuestions() {
  try {
    questions.value = await fetchPeerQuestions(id.value, box.value)
  } catch (e) {
    say(errorMessage(e))
  }
}
watch(
  [tab, box],
  ([value]) => {
    if (value === 'questions') loadQuestions()
  },
  { immediate: true },
)

function ask(member, path) {
  to.value = member ?? ''
  folder.value = path ?? ''
  set({ tab: 'questions' })
}

async function reply(q) {
  const answer = (replies.value[q.id] ?? '').trim()
  if (!answer) return
  try {
    await answerPeerQuestion(id.value, q.id, answer)
    say('답을 보냈어요')
    await loadQuestions()
  } catch (e) {
    say(errorMessage(e))
  }
}

async function send() {
  if (busy.value || !to.value || body.value.trim().length < 5) return
  busy.value = true
  try {
    await sendPeerQuestion(id.value, {
      toUserId: Number(to.value),
      question: body.value.trim(),
      projectId: folder.value ? (data.value?.projectId ?? null) : null,
      path: folder.value.trim() || null,
    })
    body.value = ''
    say('질문을 보냈어요')
    box.value = 'sent'
    await loadQuestions()
  } catch (e) {
    say(errorMessage(e))
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <DcShell current="projects" tab="팀">
    <div class="pg">
      <div class="r">
        <h1 class="g">팀 현황</h1>
        <RouterLink
          class="b wt"
          :to="`/teams/${$route.params.id}/status/manage`"
          data-action="manage"
          >자세히·질문 관리</RouterLink
        >
        <DcSeg
          label="팀 현황 보기"
          :options="[
            ['status', '이해'],
            ['members', '멤버'],
            ['owners', '담당'],
            ['questions', '질문함'],
          ]"
          :model-value="tab"
          @update:model-value="(value) => set({ tab: value })"
        />
      </div>
      <p v-if="failed" class="er" role="alert">
        {{ failed }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <p v-else-if="!data" role="status">불러오는 중</p>
      <template v-else-if="tab === 'status'">
        <div class="r">
          <p class="g">{{ team?.name }}</p>
          <DcSeg
            label="기간"
            :options="[
              [7, '7일'],
              [30, '30일'],
            ]"
            :model-value="days"
            @update:model-value="(value) => set({ days: String(value) })"
          />
        </div>
        <section class="w r" style="justify-content: space-around">
          <p v-for="[n, t] in totals" :key="t" style="text-align: center; min-width: 130px">
            <strong class="big1" style="font-size: 58px">{{ n }}</strong><br />{{ t }}
          </p>
        </section>
        <div
          class="cols"
          style="
            flex: 1;
            display: grid;
            grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr);
            gap: 20px;
          "
        >
          <section class="w c" style="gap: 4px" data-section="ownership-map">
            <h2>약한 곳</h2>
            <ul v-if="weak.length">
              <li v-for="f in weak" :key="f.path" class="li">
                <span style="width: 150px; overflow-wrap: anywhere"
                  ><strong class="mono s">{{ f.path }}</strong></span
                >
                <span class="g" style="height: 14px; border-radius: 7px; background: #e4ebea">
                  <span
                    :style="`display:block;width:${percent(f.understoodCount)}%;height:14px;border-radius:7px;background:#1F46F0`"
                  ></span>
                </span>
                <strong>{{ percent(f.understoodCount) }}%</strong>
              </li>
            </ul>
            <p v-else class="mu">아직 비교할 폴더가 없어요. 팀 프로젝트를 분석하면 보여요.</p>
          </section>
          <section v-if="weak.length" class="d c" style="justify-content: center">
            <h2 style="font-size: 28px; font-weight: 900; overflow-wrap: anywhere">
              {{ weak[0].path }}부터 함께 보면 좋아요
            </h2>
            <p>{{ memberCount }}명 중 {{ weak[0].understoodCount }}명이 이해했어요.</p>
            <button
              type="button"
              class="b wt"
              style="align-self: flex-start"
              @click="ask(weak[0].owners[0]?.userId, weak[0].path)"
            >
              만든 사람에게 질문
            </button>
          </section>
        </div>
        <section v-if="weeks.length" class="w c">
          <h2>최근 {{ weeks.length }}주</h2>
          <div class="g2">
            <div v-for="w in weeks" :key="w.key">
              <strong>{{ w.title }}</strong>
              <p
                v-for="[name, value, width, color] in w.bars"
                :key="name"
                class="r s"
                style="gap: 10px; flex-wrap: nowrap; margin-top: 8px"
              >
                <span style="flex: none">{{ name }}</span>
                <span class="g" style="height: 10px">
                  <span
                    :style="`display:block;width:${width}%;height:10px;border-radius:5px;background:${color}`"
                  ></span>
                </span>
                <span style="flex: none">{{ value }}</span>
              </p>
            </div>
          </div>
        </section>
      </template>
      <section v-else-if="tab === 'members'" class="w g">
        <ul>
          <li
            v-for="m in data.members"
            :key="m.userId"
            class="li"
            style="flex-wrap: wrap"
            data-member-row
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
              >{{ m.nickname.slice(0, 1) }}</span
            >
            <strong style="width: 140px; font-size: 19px">{{ m.nickname }}</strong>
            <span class="g mu" style="flex: 1 1 160px">{{ about(m) }}</span>
            <strong :data-role="m.me ? 'me' : undefined">{{
              m.me ? '나' : m.lastStudyDate ? monthDay(m.lastStudyDate) : '-'
            }}</strong>
          </li>
        </ul>
      </section>
      <section v-else-if="tab === 'owners'" class="w g">
        <ul v-if="folders.length">
          <li v-for="f in folders" :key="f.path" class="li">
            <strong class="g mono" style="overflow-wrap: anywhere">{{ f.path }}</strong>
            <span
              v-if="f.owners[0]"
              aria-hidden="true"
              style="
                flex: none;
                width: 40px;
                height: 40px;
                border-radius: 50%;
                display: grid;
                place-items: center;
                font-weight: 800;
                background: #dce4ff;
                color: #14308f;
              "
              >{{ f.owners[0].nickname.slice(0, 1) }}</span
            >
            <span style="width: 130px">{{
              f.owners.map((o) => o.nickname).join(', ') || '담당 없음'
            }}</span>
          </li>
        </ul>
        <p v-else class="mu">아직 담당 폴더가 없어요. 팀 프로젝트를 분석하면 보여요.</p>
      </section>
      <div
        v-else
        class="cols"
        style="
          flex: 1;
          display: grid;
          grid-template-columns: minmax(0, 1.3fr) minmax(0, 1fr);
          gap: 20px;
        "
      >
        <section class="w c">
          <DcSeg
            v-model="box"
            label="질문함"
            back="#EDF2F1"
            :options="[
              ['received', '받은 질문'],
              ['sent', '보낸 질문'],
            ]"
          />
          <ul class="c" style="gap: 12px">
            <li
              v-for="q in questions"
              :key="q.id"
              style="background: #edf2f1; border-radius: 24px; padding: 18px 22px"
            >
              <p class="r s">
                <strong>{{ box === 'sent' ? q.to.nickname : q.from.nickname }}</strong><span
                  class="mono mu"
                  >{{ q.path }}</span
                >
              </p>
              <p style="font-size: 19px; font-weight: 700">{{ q.question }}</p>
              <p
                v-if="q.answer"
                style="margin-top: 8px; padding-left: 16px; border-left: 6px solid #1f46f0"
              >
                {{ q.answer }}
              </p>
              <p v-else-if="box === 'sent'" class="s mu">답을 기다리고 있어요</p>
              <form v-else class="r" style="gap: 8px; margin-top: 10px" @submit.prevent="reply(q)">
                <label class="sr" :for="`rp${q.id}`">답</label>
                <input
                  :id="`rp${q.id}`"
                  v-model="replies[q.id]"
                  class="in"
                  :maxlength="PEER_ANSWER_MAX"
                  placeholder="코드를 쓴 이유를 적어 주세요"
                  style="background: #fff; flex: 1 1 200px; width: auto"
                />
                <button class="b bl">답하기</button>
              </form>
            </li>
          </ul>
          <p v-if="!questions.length" class="mu">
            {{ box === 'sent' ? '아직 보낸 질문이 없어요.' : '아직 받은 질문이 없어요.' }}
          </p>
        </section>
        <form class="d c" @submit.prevent="send">
          <h2>만든 사람에게 질문</h2>
          <label for="tw" style="font-weight: 700">받는 사람</label>
          <DcSelect
            id="tw"
            v-model="to"
            :options="others.map((m) => ({ value: m.userId, label: m.nickname }))"
          />
          <label for="tf" style="font-weight: 700">폴더</label>
          <input id="tf" v-model="folder" class="in" placeholder="비워도 돼요" />
          <label class="sr" for="tq">질문</label>
          <textarea
            id="tq"
            v-model="body"
            class="ta"
            :maxlength="PEER_QUESTION_MAX"
            placeholder="이 코드를 왜 이렇게 썼는지 물어보세요"
            style="flex: 1; min-height: 120px; background: #fff"
          ></textarea>
          <button class="b or big" :disabled="busy || !to || body.trim().length < 5">보내기</button>
        </form>
      </div>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
