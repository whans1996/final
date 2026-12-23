<template>
  <DcShell current="projects" tab="분석요청">
    <div class="pg">
      <h1>{{ d.title }}</h1>
      <form
        @submit="d.go($event)"
        class="cols"
        style="
          flex: 1;
          display: grid;
          grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr);
          gap: 20px;
        "
      >
        <section class="w c" style="gap: 18px">
          <div
            role="group"
            aria-label="코드 가져오기"
            style="
              display: grid;
              grid-template-columns: repeat(auto-fit, minmax(min(240px, 100%), 1fr));
              gap: 10px;
            "
          >
            <template v-for="(g, gIndex) in d.src" :key="gIndex"
              ><button
                type="button"
                name="source"
                :value="gIndex === 0 ? 'URL' : 'ZIP'"
                @click="g.go($event)"
                :aria-pressed="g.on"
                :style="`border:4px solid ${g.bd};border-radius:24px;background:${g.bk};min-height:76px;padding:12px 20px;text-align:left;line-height:1.4`"
              >
                <strong style="font-size: 19px">{{ g.t }}</strong><br /><span class="s">{{
                  g.s
                }}</span>
              </button></template
            >
          </div>
          <template v-if="d.zip"
            ><div>
              <label
                for="zf"
                class="fz"
                style="
                  display: flex;
                  align-items: center;
                  gap: 16px;
                  border: 3px dashed #8fa5ad;
                  border-radius: 24px;
                  padding: 16px 20px;
                  cursor: pointer;
                "
                ><span class="b" aria-hidden="true">파일 고르기</span
                ><span class="g" style="font-weight: 700">{{ d.fn }}</span></label
              ><input
                id="zf"
                name="file"
                type="file"
                accept=".zip"
                @change="d.onZip($event)"
                class="sr"
              /></div></template
          ><template v-if="d.url"
            ><div class="c" style="gap: 8px">
              <label for="repo" style="font-weight: 700">저장소 주소</label
              ><input
                id="repo"
                name="sourceUrl"
                class="in"
                :value="d.u"
                :readonly="d.locked"
                @input="d.onU($event)"
                :aria-invalid="d.bad"
                placeholder="https://github.com/사용자/저장소"
              />
              <div class="r" style="gap: 8px">
                <div class="g">
                  <label class="sr" for="br">브랜치</label
                  ><input
                    id="br"
                    class="in"
                    :value="d.b"
                    @input="d.onB($event)"
                    placeholder="브랜치 (비우면 기본)"
                    style="height: 52px; font-size: 16px"
                  />
                </div>
                <div class="g">
                  <label class="sr" for="fd">폴더</label
                  ><input
                    id="fd"
                    class="in"
                    :value="d.d"
                    @input="d.onD($event)"
                    placeholder="폴더 (비우면 전체)"
                    style="height: 52px; font-size: 16px"
                  />
                </div>
              </div></div
          ></template>
          <div aria-live="polite">
            <template v-if="d.bad"
              ><p class="er">{{ d.er }}</p></template
            >
          </div>
          <h2>설명 수준</h2>
          <div
            role="group"
            aria-label="설명 수준"
            style="
              display: grid;
              grid-template-columns: repeat(auto-fit, minmax(min(180px, 100%), 1fr));
              gap: 10px;
            "
          >
            <template v-for="(g, gIndex) in d.lvs" :key="gIndex"
              ><button
                type="button"
                @click="g.go($event)"
                :aria-pressed="g.on"
                :style="`border:4px solid ${g.bd};border-radius:24px;background:${g.bk};min-height:76px;padding:12px 20px;text-align:left;line-height:1.4`"
              >
                <strong style="font-size: 19px">{{ g.t }}</strong><br /><span class="s">{{
                  g.s
                }}</span>
              </button></template
            >
          </div>
          <div class="r" style="margin-top: auto">
            <label for="fo" style="font-weight: 700">중점</label
            ><DcSelect
              id="fo"
              style="background: #edf2f1"
              :model-value="d.focus"
              :options="d.focuses.map((f) => ({ value: f, label: f }))"
              @update:model-value="d.onFocus"
            /><label class="ck"
              ><input type="checkbox" :checked="d.af" @change="d.onAf($event)" />모든 파일 설명
              만들기</label
            >
          </div>
        </section>
        <section class="d c">
          <h2>요청 전에 확인</h2>
          <p>
            내 코드는 비밀값을 가린 뒤 OpenAI로 보내 설명을 만들어요. 비공개이거나 민감한 코드는
            올리지 마세요.
          </p>
          <details>
            <summary style="font-weight: 700; cursor: pointer">자세히</summary>
            <ul
              style="
                display: flex;
                flex-direction: column;
                gap: 8px;
                padding-left: 20px;
                line-height: 1.7;
              "
            >
              <li>
                분석을 위해 선정한 주요 파일이 외부 AI 모델(OpenAI)로 전송돼요.
                application.yml·build.gradle·package.json 같은 설정 파일도 포함될 수 있어요. 키처럼
                보이는 문자열이나 password·secret 같은 이름의 값처럼 비밀로 보이는 값만 가린 원문이
                가요.
              </li>
              <li>
                모든 파일 해설을 켜면 나머지 코드 파일도 짧은 해설·폴더별 요약·보강 퀴즈를 만들려고
                보내요. 이때 yml·yaml·properties·application*.json 파일과 vite.config.js처럼 이름에
                .config.가 든 파일은 값을 모두 지우고 키 이름만 보내요. 그 밖의
                파일(package.json·build.gradle 등)은 비밀로 보이는 값만 가려요. 분석이 끝나면 묻기
                탭 검색을 위해 설정 파일을 뺀 코드 조각과 파일 요약을 Google Gemini 임베딩으로 미리
                보내요.
              </li>
              <li>
                묻기 탭에서 질문하면 질문과 관련 코드 조각을 찾으려고 Google Gemini 임베딩으로
                보내고, 묻기 탭 답변을 만들려고 찾은 조각을 OpenAI로 보내요. 내 분석에서는 선정하지
                않은 파일의 조각도 쓰일 수 있어요. 파일 목록의 "AI 설명 받기"는 고른 파일을 OpenAI로
                보내요.
              </li>
              <li><code>.env</code>·키 파일(.pem 등)·숨은 폴더는 아예 읽지 않아요.</li>
              <li>
                장애 때는 교육용 AI 게이트웨이를 거쳐 같은 모델로 보낼 수 있어요. 둘 다 쓸 수 없을
                때 서버에 로컬 AI가 있으면 그것으로 간이 분석하며, 이때는 외부로 전송되지 않아요.
              </li>
            </ul>
          </details>
          <RouterLink
            :to="L['Terms']"
            target="_blank"
            style="font-weight: 700; text-underline-offset: 4px"
            >어디로 무엇이 가나요</RouterLink
          ><label class="ck" style="margin-top: auto; align-items: flex-start"
            ><input name="consent" type="checkbox" :checked="d.ok" @change="d.onOk($event)" />위
            내용을 확인했고 코드 전송에 동의합니다.</label
          ><button class="b or big" :disabled="d.no">
            분석 요청<svg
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
          <p class="s">{{ d.leftText }}</p>
          <p v-if="estimate" class="s mu" data-message="estimate">{{ estimate }}</p>
          <details data-section="supported-stacks">
            <summary style="cursor: pointer; font-weight: 700">분석할 수 있는 코드</summary>
            <p class="s">구조와 실행 흐름까지 봐요</p>
            <p v-for="stack in STRUCTURE_STACKS" :key="stack.name" class="s">
              {{ stack.name }} <span class="mu">{{ stack.files.join(' ') }}</span>
            </p>
            <p class="s">
              설명·요약만 해요 <span class="mu">{{ SUMMARY_ONLY.join(' ') }}</span>
            </p>
            <p class="s mu">{{ UNREAD_NOTE }}</p>
            <p class="s mu">
              ZIP {{ MAX_ZIP_MB }}MB 이하 · 주소는 {{ REPO_HOSTS.join('·') }} 공개 저장소.
              {{ PRIVATE_REPO_NOTE }}
            </p>
          </details>
        </section>
      </form>
    </div>
  </DcShell>
</template>

<script setup>
// SC-05 분석 요청 (UX-16 시안 12-23 Analyze). 접수 규칙(F-05a·b, WP-4)은 그대로.
// ?projectId= 는 그 프로젝트의 새 버전, ?sourceUrl= 은 주소 채우기.
import { computed, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { createAnalysis, fetchAnalysisEstimate } from '@/api/analyses'
import { errorDetails, errorMessage } from '@/api/http'
import { fetchProject } from '@/api/projects'
import { useAiUsageStore } from '@/stores/aiUsage'
import { useAuthStore } from '@/stores/auth'
import { LEVELS } from '@/utils/authValidation'
import { isRepositoryUrl } from '@/utils/repositoryUrl'
import {
  MAX_ZIP_MB,
  PRIVATE_REPO_NOTE,
  REPO_HOSTS,
  STRUCTURE_STACKS,
  SUMMARY_ONLY,
  UNREAD_NOTE,
} from '@/utils/supportedStacks'
import DcSelect from '../chrome/DcSelect.vue'
import DcShell from '../chrome/DcShell.vue'
import { L } from '../links'

const MAX_FILE_BYTES = 10 * 1024 * 1024
const FOCUSES = ['전체 구조', '보안과 인증', '데이터 접근', '화면과 상태']
const LEVEL_NOTES = {
  BEGINNER: '용어부터 풀어서',
  JUNIOR: '왜 그렇게 짰는지까지',
  SENIOR: '선택과 대안까지',
}

const auth = useAuthStore()
const aiUsage = useAiUsageStore()
const route = useRoute()
const router = useRouter()

const form = reactive({
  zip: false,
  file: null,
  url: '',
  branch: '',
  subdir: '',
  level: auth.level,
  focus: FOCUSES[0],
  full: true,
  consent: false,
})
const error = ref('')
const submitting = ref(false)
const project = ref(null)

aiUsage.refresh()

// 예상 시간은 참고용이라 실패하면 보이지 않는다
const estimate = ref('')
async function loadEstimate() {
  try {
    const seconds = (await fetchAnalysisEstimate())?.typicalSeconds
    if (seconds != null)
      estimate.value = `보통 약 ${Math.max(1, Math.round(seconds / 60))}분 걸려요`
  } catch {
    estimate.value = ''
  }
}
loadEstimate()

const query = route.query
if (query.source === 'ZIP') form.zip = true
if (typeof query.sourceUrl === 'string' && query.sourceUrl.startsWith('http')) {
  form.url = query.sourceUrl
}
if (query.projectId != null) {
  fetchProject(Number(query.projectId))
    .then((p) => {
      project.value = p
      form.zip = p.sourceType !== 'URL'
      form.url = p.sourceUrl ?? ''
      form.branch = p.sourceRef ?? ''
      form.subdir = p.sourceSubdir ?? ''
    })
    .catch((e) => (error.value = errorMessage(e)))
}

const locked = computed(() => !!project.value)
const usage = computed(() => aiUsage.item('ANALYSIS'))
const blocked = computed(() => aiUsage.isBlocked('ANALYSIS'))

async function go(event) {
  event.preventDefault()
  if (!form.consent || blocked.value || submitting.value) return
  if (form.zip) {
    if (!form.file || !/\.zip$/i.test(form.file.name))
      return (error.value = 'ZIP 파일을 골라 주세요.')
    if (form.file.size > MAX_FILE_BYTES)
      return (error.value = '10MB 이하의 ZIP 파일만 올릴 수 있어요.')
  } else if (!locked.value && !isRepositoryUrl(form.url.trim())) {
    return (error.value = '저장소 주소를 확인해 주세요. 예: https://github.com/사용자/저장소')
  }
  error.value = ''
  submitting.value = true
  try {
    const payload = form.zip
      ? { file: form.file, level: form.level, consent: true }
      : { sourceUrl: form.url.trim(), level: form.level, consent: true }
    payload.fullAnalysis = form.full
    if (locked.value) payload.projectId = project.value.id
    if (!form.zip) {
      if (form.branch.trim()) payload.branch = form.branch.trim()
      if (form.subdir.trim()) payload.subdir = form.subdir.trim()
    }
    if (form.focus !== FOCUSES[0]) payload.focus = form.focus
    const { analysisId } = await createAnalysis(payload, {})
    aiUsage.refresh()
    await router.push({ name: 'analysis-overview', params: { id: analysisId } })
  } catch (e) {
    error.value = Object.values(errorDetails(e))[0] ?? errorMessage(e)
    aiUsage.refresh()
  } finally {
    submitting.value = false
  }
}

const choice = (on) => ({ on, bd: on ? '#10262E' : 'transparent', bk: on ? '#fff' : '#EDF2F1' })

const d = computed(() => ({
  title: project.value ? `${project.value.name}의 새 버전을 분석해요` : '분석할 코드를 골라 주세요',
  go,
  src: [
    { t: 'GitHub 주소', s: '공개 저장소를 바로 읽어요', zip: false },
    { t: 'ZIP 파일', s: '10MB까지 올릴 수 있어요', zip: true },
  ].map((g) => ({
    ...g,
    ...choice(form.zip === g.zip),
    go: () => {
      if (locked.value) return
      form.zip = g.zip
      error.value = ''
    },
  })),
  zip: form.zip,
  url: !form.zip,
  fn: form.file?.name ?? 'ZIP 파일을 고르세요',
  onZip: (event) => {
    form.file = event.target.files?.[0] ?? null
    error.value = ''
  },
  u: form.url,
  b: form.branch,
  d: form.subdir,
  locked: locked.value,
  onU: (event) => {
    form.url = event.target.value
    error.value = ''
  },
  onB: (event) => (form.branch = event.target.value),
  onD: (event) => (form.subdir = event.target.value),
  bad: !!error.value,
  er: error.value,
  lvs: LEVELS.map((g) => ({
    t: g.label,
    s: LEVEL_NOTES[g.value] ?? '',
    ...choice(form.level === g.value),
    go: () => (form.level = g.value),
  })),
  focuses: FOCUSES,
  focus: form.focus,
  onFocus: (value) => (form.focus = value),
  af: form.full,
  onAf: (event) => (form.full = event.target.checked),
  ok: form.consent,
  onOk: (event) => (form.consent = event.target.checked),
  no: !form.consent || blocked.value || submitting.value,
  leftText: blocked.value
    ? '오늘 분석 횟수를 모두 썼어요. 자정에 다시 열려요.'
    : usage.value
      ? `오늘 분석 ${usage.value.remaining}회 남음. 실패하거나 서버 오류면 차감하지 않아요.`
      : '실패하거나 서버 오류면 횟수를 차감하지 않아요.',
}))
</script>
