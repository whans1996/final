<script setup>
// SC-35 도움말 (WP-12b AC19·AC20, U7). 공개 화면. 짧은 FAQ(펼침) + 단축키 보기 + 문의·피드백 남기기(커뮤니티 자유 게시판 글쓰기).
// 문구는 코드와 대조해 쓴다 (12-06): 지원 스택 utils/supportedStacks, 외부 전송·코드 보관 content/terms(WP-3 고지),
// 수준 utils/authValidation LEVELS(설정에서 바꿈, 분석 화면 LevelSwitcher), 복습 날짜 ReviewPlanService(오답·면접 피드백은
// 다음 날부터 빈 날, 찜은 다음 날, 직접은 1년 안), 공개 범위 V1 is_public 기본 false·WP-1 AC4(비회원은 공개·완료 분석만, 비밀 링크·팀 공유는 is_public과 따로).
// 새 API는 없다 (기획서 7.8절 37)
// UX-18 시안 help: 캐릭터 말풍선 + 도움말 찾기 + 구분선으로 나눈 질문 줄(h3 안 버튼, 아래 펼침 role=region).
// 펼침은 Reka Collapsible을 직접 쓴다 (공용 BaseDisclosure는 글자 버튼 모양이다).
// 연출(화면에 하나, 누를 때 한 번): 펼친 답 왼쪽에 위에서 아래로 그려지는 선. 닫으면 내용이 사라지므로 다시 펼치면 다시 그린다.
// 동작 줄이기면 선이 다 그려진 채로 보인다.
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { CollapsibleContent, CollapsibleRoot, CollapsibleTrigger } from 'reka-ui'
import { ChevronDown, Keyboard, MessageCircle, Search } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import { openHotkeyHelp } from '@/composables/useShellDialogs'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { useAuthStore } from '@/stores/auth'
import { TERMS_SECTIONS } from '@/content/terms'
import HelpHead from './HelpHead.vue'
import { LEVELS } from '@/utils/authValidation'
import {
  MAX_ZIP_MB,
  PRIVATE_REPO_NOTE,
  REPO_HOSTS,
  STRUCTURE_STACKS,
  SUMMARY_ONLY,
  UNREAD_NOTE,
} from '@/utils/supportedStacks'

const router = useRouter()
const auth = useAuthStore()

const FEEDBACK_TARGET = '/community/write?board=FREE'

/** 회원은 자유 게시판 글쓰기로, 비회원은 로그인 뒤 같은 곳으로 돌아온다 (AC20) */
function leaveFeedback() {
  if (auth.isLoggedIn) router.push(FEEDBACK_TARGET)
  else router.push({ path: '/login', query: { redirect: FEEDBACK_TARGET } })
}

// 외부 전송은 이용 안내(WP-3 고지)와 같은 문장을 그대로 쓴다 (AC19 "같은 말")
const TRANSFER_ITEMS = TERMS_SECTIONS.find((section) => section.id === 'transfer').items

const FAQS = [
  // words: 답이 화면에 따로 적힌 질문을 찾을 때 쓰는 말
  {
    key: 'stacks',
    question: '어떤 코드를 분석하나요?',
    words: '지원 언어 자바 스프링 뷰 저장소 깃허브 GitHub GitLab ZIP 파일 크기 비공개',
  },
  { key: 'time', question: '분석은 얼마나 걸리나요?', words: '시간 몇 분 단계 진행' },
  {
    key: 'code',
    question: '내 코드는 어디로 가나요?',
    words: '개인정보 외부 전송 OpenAI Gemini 삭제 보관 비밀',
  },
  { key: 'level', question: '수준은 무엇이 다른가요?', words: '입문 주니어 숙련 설정 설명' },
  {
    key: 'review',
    question: '복습 날짜는 어떻게 정해지나요?',
    words: '퀴즈 오답 틀린 문제 찜 카드 계획 내일',
  },
  {
    key: 'public',
    question: '공개 분석은 누가 보나요?',
    words: '비공개 팀 공유 비밀 링크 피드 비회원',
  },
  // AU-1 AC62: 새 기능 5문항 + 브라우저 알림 켜는 법 (진행 화면 "켜는 방법" 링크가 #faq-notify로 온다)
  {
    key: 'full',
    question: '모든 파일 해설은 무엇인가요?',
    answer:
      '자세히 설명할 파일 말고 나머지 코드 파일에도 짧은 해설과 폴더별 요약을 붙여요. 분석 요청 화면의 분석 옵션에서 켜고 끌 수 있고, 끝난 뒤 결과 화면에서 켤 수도 있어요.',
  },
  {
    key: 'ask',
    question: '묻기 탭에는 무엇을 물을 수 있나요?',
    answer:
      '분석한 코드에 대해 "이 요청은 어디서 처리돼?"처럼 물으면 파일·줄 출처가 붙은 답을 받아요. 파일 탭에서 줄을 칠한 뒤 "이 줄에 대해 묻기"로 그 줄을 붙여 물을 수도 있어요.',
  },
  {
    key: 'coverletter',
    question: '자소서 확인은 어떻게 하나요?',
    answer:
      '면접 준비의 자소서 탭에 문장을 붙여 넣으면 문장마다 내 코드에서 근거를 찾아 확인됨·일부·못 찾음으로 알려 줘요. 근거를 못 찾은 문장은 고칠 방향을 함께 보여요.',
  },
  {
    key: 'team',
    question: '팀은 무엇을 함께 보나요?',
    answer:
      '팀 프로젝트를 등록하면 누가 어느 폴더를 맡았는지와 팀원이 서로의 코드를 얼마나 설명할 수 있는지를 담당 지도로 봐요. 공개 수준은 팀원마다 정하고, 숨김이면 합계에도 들어가지 않아요.',
  },
  {
    key: 'flow',
    question: '실행 흐름은 어떻게 만들어지나요?',
    answer:
      '분석 결과의 실행 흐름 탭에서 API를 고르면 요청이 들어와 응답이 나갈 때까지 지나가는 파일과 줄을 차례로 보여 줘요. 코드로 확인한 연결과 AI가 해석한 연결을 표시로 나눠요.',
  },
  {
    key: 'notify',
    question: '분석이 끝났을 때 알림을 받으려면?',
    answer:
      '분석 진행 화면에서 "끝나면 알림 받기"를 누르고 브라우저가 묻는 알림을 허용해요. 이미 거절했다면 주소창 왼쪽 사이트 정보(자물쇠) 아이콘 → 알림 → 허용으로 바꾼 뒤 새로고침해요.',
  },
]
const open = reactive(Object.fromEntries(FAQS.map((faq) => [faq.key, false])))
// AU-1 AC62: 진행 화면 "켜는 방법" 링크(#faq-notify-b)처럼 질문으로 바로 오면 그 답을 펼쳐 둔다
const hashKey = /^#faq-(.+)-b$/.exec(useRoute()?.hash ?? '')?.[1]
if (hashKey && hashKey in open) open[hashKey] = true

// UX-18 도움말 찾기: 질문과 답에 넣은 말이 모두 든 질문만 남긴다 (화면 안에서만, 새 요청 없음)
const keyword = ref('')
const found = computed(() => {
  const words = keyword.value.toLowerCase().split(/\s+/).filter(Boolean)
  return FAQS.filter((faq) => {
    const text = `${faq.question} ${faq.answer ?? ''} ${faq.words ?? ''}`.toLowerCase()
    return words.every((word) => text.includes(word))
  })
})

// 연출: 펼칠 때마다 답 왼쪽 선을 한 번 그린다 (pathLength 1)
const reduced = useReducedMotion()
const answerLineStyle = computed(() =>
  reduced.value
    ? { strokeDasharray: 1, strokeDashoffset: 0 }
    : {
        strokeDasharray: 1,
        strokeDashoffset: 0,
        animation: 'vn-draw 550ms var(--vn-ease) both',
      },
)

const ANSWER = 'm-0 text-base leading-relaxed'
const BULLETS = 'm-0 flex list-none flex-col gap-2 ps-0'
const BULLET =
  "relative ps-5.5 before:absolute before:top-[0.72em] before:left-1 before:size-[7px] before:rounded-full before:bg-way before:content-['']"
const CODE = 'rounded-[6px] bg-surface-2 px-1.5 py-px font-mono text-sm'
</script>

<template>
  <section class="mx-auto flex w-full max-w-[52rem] flex-col gap-6 pt-6 pb-10 sm:pt-8">
    <HelpHead title="무엇이 궁금해요?" />

    <div class="flex items-end gap-3">
      <WayBuddy :size="112" pose="tilt" :mood="found.length ? 'curious' : 'worry'" />
      <p
        class="m-0 mb-8 rounded-[18px_18px_18px_5px] bg-primary px-4 py-2.5 text-base leading-snug font-bold break-keep text-on-solid"
        role="status"
        data-role="help-say"
      >
        {{
          !keyword.trim()
            ? '궁금한 말을 넣으면 답을 찾아 줄게요'
            : found.length
              ? `${found.length}개를 찾았어요`
              : '그 말은 아직 없어요. 다른 말로 찾아볼까요?'
        }}
      </p>
    </div>

    <label class="flex flex-col gap-2 text-base font-bold">
      도움말 찾기
      <span class="relative block font-normal">
        <input
          v-model="keyword"
          type="search"
          placeholder="예: 내 코드는 어디로 가나요?"
          class="min-h-14 w-full rounded-sm border-2 border-border-input bg-bg ps-4.5 pe-12 text-base text-text placeholder:text-text-muted focus-visible:border-primary focus-visible:outline-2 focus-visible:outline-offset-0 focus-visible:outline-primary"
          data-field="help-search"
        />
        <Search
          class="pointer-events-none absolute top-1/2 right-4 size-5 -translate-y-1/2"
          aria-hidden="true"
        />
      </span>
    </label>

    <div class="flex flex-col gap-8">
      <section aria-labelledby="help-faq">
        <h2 id="help-faq" class="sr-only">자주 묻는 질문</h2>
        <ul class="m-0 list-none ps-0">
          <li
            v-for="faq in found"
            :key="faq.key"
            :data-faq="faq.key"
            class="border-b-2 border-border"
          >
            <CollapsibleRoot v-model:open="open[faq.key]">
              <h3 class="m-0 text-base">
                <CollapsibleTrigger
                  :id="`faq-${faq.key}-b`"
                  class="flex min-h-16 w-full cursor-pointer items-center justify-between gap-3 rounded-sm border-0 bg-transparent px-0 text-start text-base font-bold text-text focus-visible:outline-3 focus-visible:-outline-offset-2 focus-visible:outline-primary"
                >
                  {{ faq.question }}
                  <ChevronDown
                    class="size-5 shrink-0 text-text-muted"
                    :class="[
                      open[faq.key] ? 'rotate-180' : '',
                      reduced ? '' : 'transition-transform duration-300 ease-(--vn-ease)',
                    ]"
                    aria-hidden="true"
                  />
                </CollapsibleTrigger>
              </h3>
              <CollapsibleContent
                role="region"
                :aria-labelledby="`faq-${faq.key}-b`"
                class="relative flex flex-col gap-2.5 pt-0.5 pb-6 ps-6"
              >
                <!-- 장식: 펼친 답을 따라 그려지는 선 -->
                <svg
                  data-role="answer-line"
                  aria-hidden="true"
                  focusable="false"
                  viewBox="0 0 3 100"
                  preserveAspectRatio="none"
                  class="absolute top-1 left-1 h-[calc(100%-30px)] w-[3px] overflow-visible text-way"
                >
                  <path
                    d="M1.5 0V100"
                    pathLength="1"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="3"
                    :style="answerLineStyle"
                  />
                </svg>

                <template v-if="faq.key === 'stacks'">
                  <p :class="ANSWER">구조(파일 사이 연결)와 실행 흐름까지 보는 코드:</p>
                  <ul :class="BULLETS">
                    <li v-for="stack in STRUCTURE_STACKS" :key="stack.name" :class="BULLET">
                      {{ stack.name }}
                      <code v-for="file in stack.files" :key="file" :class="[CODE, 'ms-1']">{{
                        file
                      }}</code>
                    </li>
                  </ul>
                  <p :class="ANSWER">
                    설정·SQL·문서 파일(<span class="font-mono text-sm">{{
                      SUMMARY_ONLY.join(' ')
                    }}</span
                    >)은 설명과 요약만 해요. {{ UNREAD_NOTE }}
                  </p>
                  <p :class="ANSWER">
                    코드는 공개 저장소 주소(<span class="font-mono text-sm">{{
                      REPO_HOSTS.join(' · ')
                    }}</span
                    >)나 ZIP 파일({{ MAX_ZIP_MB }}MB 이하)로 받아요. {{ PRIVATE_REPO_NOTE }}
                  </p>
                </template>

                <p v-else-if="faq.key === 'time'" :class="ANSWER">
                  저장소 크기와 AI 응답 속도에 따라 보통 몇 분 걸려요. 분석 화면에서 지금 어느
                  단계인지 볼 수 있고, 화면을 떠나도 분석은 계속돼요. 끝난 분석은 내 프로젝트
                  목록에서 열어요.
                </p>

                <template v-else-if="faq.key === 'code'">
                  <ul :class="BULLETS">
                    <li v-for="item in TRANSFER_ITEMS" :key="item" :class="BULLET">{{ item }}</li>
                  </ul>
                  <p :class="ANSWER">
                    올린 ZIP 파일은 분석을 마치면 바로 지우고, 분석에 쓴 파일 원문은 분석을 지우면
                    함께 지워요. 자세한 내용은 <RouterLink to="/terms">이용 안내</RouterLink>에
                    있어요.
                  </p>
                </template>

                <template v-else-if="faq.key === 'level'">
                  <p :class="ANSWER">같은 코드라도 수준에 따라 설명의 깊이와 쓰는 말이 달라져요.</p>
                  <ul :class="BULLETS">
                    <li v-for="level in LEVELS" :key="level.value" :class="BULLET">
                      <b class="font-semibold">{{ level.label }}</b> — {{ level.description }}
                    </li>
                  </ul>
                  <p :class="ANSWER">
                    가입할 때 고른 수준은 설정에서 바꿀 수 있고, 분석 화면에서 다른 수준의 설명으로
                    바꿔 볼 수도 있어요.
                  </p>
                </template>

                <p v-else-if="faq.key === 'review'" :class="ANSWER">
                  퀴즈에서 틀린 문제와 면접 답 피드백이 짚은 개념은 다음 날 복습 계획에 저절로
                  들어가요 (그날 그 개념의 계획이 이미 있으면 그다음 빈 날). 찜한 카드는 다음 날로,
                  직접 담을 때는 오늘부터 1년 안의 날짜를 골라요. 한 카드의 할 일은 하나만 둬요.
                </p>

                <p v-else-if="faq.key === 'public'" :class="ANSWER">
                  분석은 처음에 비공개예요. 공개로 바꾸면 로그인하지 않은 사람을 포함해 누구나
                  설명과 고른 파일을 볼 수 있고 피드에도 보여요. 팀이나 비밀 링크로 공유하면 받은
                  사람만 봐요. 다시 비공개로 바꾸면 공개 화면과 피드에서는 사라져요. 팀 공유와 비밀
                  링크는 각각 해제해야 받은 사람이 못 봐요.
                </p>

                <p v-else-if="faq.answer" :class="ANSWER">{{ faq.answer }}</p>
              </CollapsibleContent>
            </CollapsibleRoot>
          </li>
        </ul>
      </section>

      <section
        aria-labelledby="help-more"
        class="flex flex-col gap-4 rounded-md bg-surface-2 p-5 sm:p-6"
      >
        <div class="min-w-0">
          <h2 id="help-more" class="m-0 text-lg font-bold">찾는 답이 없나요?</h2>
          <!-- AU-1 AC62: 문의가 공개 글이 된다는 것을 버튼보다 먼저 알린다 -->
          <p class="m-0 mt-1 text-sm break-keep text-text-muted" data-role="feedback-public-note">
            문의는 커뮤니티 "자유" 게시판에 <b class="text-text">누구나 볼 수 있는 공개 글</b>로
            남아요. 비밀번호나 키는 적지 마세요.
          </p>
        </div>
        <div class="flex flex-wrap gap-3">
          <BaseButton
            variant="secondary"
            class="min-h-12"
            data-action="show-hotkeys"
            @click="openHotkeyHelp"
          >
            <Keyboard class="size-5" aria-hidden="true" />
            단축키 보기
          </BaseButton>
          <BaseButton class="min-h-12" data-action="feedback" @click="leaveFeedback">
            <MessageCircle class="size-5" aria-hidden="true" />
            문의·피드백 남기기
          </BaseButton>
        </div>
      </section>
    </div>
  </section>
</template>
