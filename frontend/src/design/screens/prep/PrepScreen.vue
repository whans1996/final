<script setup>
// 시안(12-23) Prep: 프로젝트의 면접 질문을 바로 보여 주고, 소개·자소서·모의 면접으로 잇는다
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchInterview } from '@/api/interviews'
import { fetchPitch } from '@/api/pitches'
import { fetchInterviewReadiness } from '@/api/users'
import { errorMessage } from '@/api/http'
import { gradeLabel } from '@/utils/interviewFormat'
import DcShell from '../../chrome/DcShell.vue'

const route = useRoute()
const router = useRouter()
const items = ref([])
const picked = ref(null)
const loading = ref(true)
const error = ref('')
const interview = ref(null)
const pitch = ref(null)

const current = computed(
  () => items.value.find((p) => p.projectId === picked.value) ?? items.value[0] ?? null,
)
const to = (tab) => ({
  path: `/projects/${current.value.projectId}/interview`,
  query: tab ? { tab } : {},
})

// 다른 메뉴에서 탭을 정해 들어왔으면 프로젝트를 고를 때 그 탭으로 간다
const wantedTab = computed(() =>
  ['pitch', 'cover-letter'].includes(route.query.tab) ? route.query.tab : null,
)
function pick(p) {
  picked.value = p.projectId
  if (wantedTab.value) router.push(to(wantedTab.value))
}

watch(
  () => current.value?.analysisId,
  async (id) => {
    interview.value = null
    pitch.value = null
    if (id == null) return
    fetchInterview(id)
      .then((data) => id === current.value?.analysisId && (interview.value = data))
      .catch(() => {})
    fetchPitch(id)
      .then((data) => id === current.value?.analysisId && (pitch.value = data))
      .catch(() => {})
  },
)

const questions = computed(() =>
  (interview.value?.questions ?? []).slice(0, 4).map((q) => {
    const root = [...(q.answers ?? [])]
      .sort((a, b) => a.id - b.id)
      .findLast((a) => a.followUpOf == null)
    const e = [q.evidence ?? []].flat()[0]
    const grade = root?.feedback?.grade
    return {
      id: q.id,
      text: (q.question ?? '').replaceAll('`', ''),
      where: e?.path ? `${e.path.split('/').pop()}:${e.startLine}` : '',
      state: grade ? gradeLabel(grade) : '아직',
      done: !!root,
    }
  }),
)
const firstOpen = computed(() => questions.value.find((q) => !q.done)?.id)
const script = computed(
  () => (pitch.value?.editedScript ?? pitch.value?.content)?.shortScript ?? '',
)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await fetchInterviewReadiness()
    items.value = (data.projects ?? []).filter((p) => p.analysisStatus === 'DONE')
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<template>
  <DcShell current="prep">
    <div class="pg">
      <p v-if="loading" role="status">불러오는 중</p>
      <p v-else-if="error" class="er" role="alert">
        {{ error }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <template v-else-if="!current">
        <h1>면접 준비</h1>
        <div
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
          <h2 style="font-size: 32px; font-weight: 900">준비할 프로젝트가 없어요</h2>
          <p>분석이 끝나면 내 코드로 면접 질문을 만들어요.</p>
          <RouterLink class="b or big" to="/analyses/new">분석 요청</RouterLink>
        </div>
      </template>
      <template v-else>
        <div class="r">
          <h1 class="g">{{ current.projectName }} 면접 준비</h1>
          <p style="font-weight: 700">
            질문 {{ current.questionCount }} · 답한 질문 {{ current.answeredCount }} · 잘 답한 질문
            {{ current.goodCount }}
          </p>
        </div>
        <div v-if="items.length > 1" class="r" role="group" aria-label="프로젝트 고르기">
          <button
            v-for="p in items"
            :key="p.projectId"
            type="button"
            :class="['b', p === current ? 'ik' : 'wt']"
            :aria-pressed="p === current"
            @click="pick(p)"
          >
            {{ p.projectName }}
          </button>
        </div>
        <div
          class="cols"
          style="
            display: grid;
            grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr);
            gap: 20px;
            align-items: start;
          "
        >
          <section class="w c">
            <h2>내 코드에서 나온 질문</h2>
            <ol v-if="questions.length">
              <li v-for="q in questions" :key="q.id" class="li" style="min-height: 104px">
                <span class="g" style="flex: 1 1 260px">
                  <strong style="font-size: 20px; line-height: 1.4">{{ q.text }}</strong><br /><span
                    class="mono s mu"
                    >{{ q.where }}</span
                  >
                </span>
                <span class="t">{{ q.state }}</span>
                <RouterLink
                  :class="['b', q.id === firstOpen ? 'or' : '']"
                  :to="{ ...to(), query: { q: String(q.id) } }"
                >
                  {{ q.done ? '다시 보기' : '답하기' }}
                </RouterLink>
              </li>
            </ol>
            <template v-else>
              <p class="mu">아직 만든 질문이 없어요.</p>
              <RouterLink class="b or" :to="to()" style="align-self: flex-start"
                >면접 질문 만들기</RouterLink
              >
            </template>
          </section>
          <div class="c" style="gap: 16px">
            <RouterLink class="w" :to="to('pitch')" style="text-decoration: none">
              <h2>30초 소개</h2>
              <p style="margin-top: 8px">
                {{ script ? `“${script}”` : '내 프로젝트를 30초로 말하는 글을 만들어 줘요.' }}
              </p>
            </RouterLink>
            <RouterLink
              class="w"
              :data-project-id="current.projectId"
              :to="to('cover-letter')"
              style="text-decoration: none"
            >
              <h2>자소서 확인</h2>
              <p style="margin-top: 8px">문장마다 내 코드 근거가 있는지 찾아 줘요.</p>
            </RouterLink>
            <section class="d c">
              <h2>모의 면접</h2>
              <p>질문을 이어서, 질문마다 1분</p>
              <RouterLink class="b ik big" :to="to('rehearsal')">모의 면접 시작</RouterLink>
            </section>
          </div>
        </div>
      </template>
    </div>
  </DcShell>
</template>
