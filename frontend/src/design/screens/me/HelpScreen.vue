<script setup>
// 시안(12-23) Help: 도움말 네 탭과 문의
import { computed, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { GLOSSARY } from '@/utils/glossary'
import { JOURNEY_STEPS } from '@/utils/journeyNext'
import { LAYER_LABELS } from '@/utils/layers'
import { MAX_ZIP_MB, PRIVATE_REPO_NOTE, REPO_HOSTS } from '@/utils/supportedStacks'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const PATHS = { start: '/help/start', map: '/help/map', glossary: '/help/glossary', faq: '/help' }
const tab = computed(() => Object.keys(PATHS).find((k) => PATHS[k] === route.path) ?? 'start')

const STEP_BODY = {
  read: '코드 지도에서 파일이 어떻게 이어지는지 보고, 파일 설명을 내 수준에 맞춰 읽어요.',
  organize: '설명에 나온 개념을 개념 카드로 다시 보고, 직접 짧게 정리해요.',
  solve: '내 코드로 만든 퀴즈를 풀어요. 틀린 개념은 다음 날 복습 계획에 자동으로 들어가요.',
  speak: '면접 질문에 내 프로젝트를 근거로 답해 보고 피드백을 받아요.',
}
const LAYERS = [
  ['vue', '사용자가 보는 화면 컴포넌트예요.'],
  ['js', '화면이 함께 쓰는 함수·상태·API 호출 모음이에요.'],
  ['controller', '화면이 보낸 요청을 처음 받는 서버의 입구예요.'],
  ['service', '규칙을 확인하고 실제 일을 처리해요.'],
  ['mapper', 'SQL로 DB에 읽고 써요.'],
  ['domain', '주고받는 데이터가 어떤 칸을 가지는지 정해요.'],
  ['config', '보안·연결 같은 앱 전체 설정이에요.'],
]
const FAQ = [
  [
    '어떤 코드를 분석하나요?',
    `ZIP 파일(${MAX_ZIP_MB}MB 이하)이나 ${REPO_HOSTS.join(' · ')} 공개 저장소를 받아요. ${PRIVATE_REPO_NOTE}`,
  ],
  [
    '분석은 얼마나 걸리나요?',
    '저장소 크기와 AI 응답 속도에 따라 보통 몇 분 걸려요. 화면을 떠나도 분석은 계속돼요.',
  ],
  [
    '내 코드는 어디로 가나요?',
    '올린 ZIP 파일은 분석을 마치면 바로 지우고, 분석에 쓴 파일 원문은 분석을 지우면 함께 지워요.',
  ],
  [
    '수준은 무엇이 다른가요?',
    '가입할 때 고른 수준은 설정에서 바꿀 수 있고, 분석 화면에서 다른 수준의 설명으로 바꿔 볼 수도 있어요.',
  ],
  [
    '복습 날짜는 어떻게 정해지나요?',
    '퀴즈에서 틀린 문제와 면접 답 피드백에서 빠졌다고 한 개념은 다음 날 복습에 자동으로 들어가요. 저장한 카드는 다음 날로, 직접 추가할 때는 날짜를 골라요.',
  ],
  [
    '공개 분석은 누가 보나요?',
    '분석은 처음에 비공개예요. 공개로 바꾸면 누구나 설명과 고른 파일을 볼 수 있고, 팀이나 비밀 링크로 공유하면 받은 사람만 봐요.',
  ],
  [
    '분석이 끝났을 때 알림을 받으려면?',
    '분석 진행 화면에서 "끝나면 알림 받기"를 누르고 브라우저가 묻는 알림을 허용해요.',
  ],
]

const rows = computed(() => {
  if (tab.value === 'start') return JOURNEY_STEPS.map((s) => [s.label, STEP_BODY[s.key]])
  if (tab.value === 'map') return LAYERS.map(([k, body]) => [LAYER_LABELS[k], body])
  if (tab.value === 'glossary') return GLOSSARY.map((g) => [g.term, g.short])
  return FAQ
})

const text = ref('')
function send() {
  if (!text.value.trim()) return
  const target = {
    path: '/community/write',
    query: { boardType: 'FREE', title: text.value.trim() },
  }
  if (auth.user) router.push(target)
  else router.push({ path: '/login', query: { redirect: router.resolve(target).fullPath } })
}
</script>

<template>
  <DcShell current="">
    <div class="pg">
      <div class="r">
        <h1 class="g">무엇이 궁금한가요?</h1>
        <DcSeg
          label="보기 바꾸기"
          :options="[
            ['start', '처음 시작하기'],
            ['map', '코드 지도 읽는 법'],
            ['glossary', '용어 사전'],
            ['faq', '자주 묻는 질문'],
          ]"
          :model-value="tab"
          @update:model-value="(v) => router.replace(PATHS[v])"
        />
      </div>
      <section class="w g">
        <ol>
          <li
            v-for="[a, b] in rows"
            :key="a"
            class="li"
            style="flex-wrap: wrap; min-height: 96px; max-height: none"
          >
            <strong style="flex: 1 1 300px; font-size: 22px; letter-spacing: -0.03em">{{
              a
            }}</strong>
            <span style="flex: 1.4 1 340px; font-size: 18px">{{ b }}</span>
          </li>
        </ol>
      </section>
      <section class="d r">
        <form class="r g" style="gap: 8px; flex: 1 1 420px" @submit.prevent="send">
          <div class="g" style="flex: 1 1 260px">
            <label class="sr" for="hf">문의·피드백</label>
            <input
              id="hf"
              v-model="text"
              class="in"
              maxlength="100"
              placeholder="문의·피드백 남기기 (커뮤니티 글로 올라가요)"
              style="background: #fff"
            />
          </div>
          <button class="b ik" style="min-height: 60px">보내기</button>
        </form>
        <RouterLink to="/terms" style="font-weight: 700">이용약관과 개인정보</RouterLink>
      </section>
    </div>
  </DcShell>
</template>
