<script setup>
// SC-35 도움말 (WP-12b AC19·AC20, U7). 공개 화면. 짧은 FAQ(펼침) + 단축키 보기 + 문의·피드백 남기기(커뮤니티 자유 게시판 글쓰기).
// 문구는 코드와 대조해 쓴다 (12-06): 지원 스택 utils/supportedStacks, 외부 전송·코드 보관 content/terms(WP-3 고지),
// 수준 utils/authValidation LEVELS(설정에서 바꿈, 분석 화면 LevelSwitcher), 복습 날짜 ReviewPlanService(오답·면접 피드백은
// 다음 날부터 빈 날, 찜은 다음 날, 직접은 1년 안), 공개 범위 V1 is_public 기본 false·WP-1 AC4(비회원은 공개·완료 분석만, 비밀 링크·팀 공유는 is_public과 따로).
// 새 API는 없다 (기획서 7.8절 37)
import { useRouter } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import { openHotkeyHelp } from '@/composables/useShellDialogs'
import { useAuthStore } from '@/stores/auth'
import { TERMS_SECTIONS } from '@/content/terms'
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

const ANSWER = 'm-0 text-sm leading-relaxed text-text-muted'
</script>

<template>
  <section class="mx-auto flex max-w-[720px] flex-col gap-8 py-8">
    <header class="flex flex-col gap-2">
      <h1 class="m-0">도움말</h1>
      <p class="m-0 text-text-muted">
        자주 묻는 질문을 모았어요. 찾는 답이 없으면 문의를 남겨 주세요.
      </p>
    </header>

    <section aria-labelledby="help-faq" class="flex flex-col">
      <h2 id="help-faq" class="mt-0 mb-2 text-lg">자주 묻는 질문</h2>
      <ul class="m-0 flex list-none flex-col border-t border-border ps-0">
        <li data-faq="stacks" class="border-b border-border py-3">
          <BaseDisclosure label="어떤 코드를 분석하나요?">
            <div class="flex flex-col gap-2">
              <p :class="ANSWER">구조(파일 사이 연결)와 실행 흐름까지 보는 코드:</p>
              <ul class="m-0 flex list-none flex-col gap-1 ps-0 text-sm">
                <li v-for="stack in STRUCTURE_STACKS" :key="stack.name">
                  <span class="font-mono text-text">{{ stack.name }}</span>
                  <span class="text-text-muted"> ({{ stack.files.join(' ') }})</span>
                </li>
              </ul>
              <p :class="ANSWER">
                설정·SQL·문서 파일(<span class="font-mono">{{ SUMMARY_ONLY.join(' ') }}</span
                >)은 설명과 요약만 해요. {{ UNREAD_NOTE }}
              </p>
              <p :class="ANSWER">
                코드는 공개 저장소 주소(<span class="font-mono">{{ REPO_HOSTS.join(' · ') }}</span
                >)나 ZIP 파일({{ MAX_ZIP_MB }}MB 이하)로 받아요. {{ PRIVATE_REPO_NOTE }}
              </p>
            </div>
          </BaseDisclosure>
        </li>
        <li data-faq="time" class="border-b border-border py-3">
          <BaseDisclosure label="분석은 얼마나 걸리나요?">
            <p :class="ANSWER">
              저장소 크기와 AI 응답 속도에 따라 보통 몇 분 걸려요. 분석 화면에서 지금 어느 단계인지
              볼 수 있고, 화면을 떠나도 분석은 계속돼요. 끝난 분석은 내 분석 목록에서 열어요.
            </p>
          </BaseDisclosure>
        </li>
        <li data-faq="code" class="border-b border-border py-3">
          <BaseDisclosure label="내 코드는 어디로 가나요?">
            <div class="flex flex-col gap-2">
              <ul
                class="m-0 flex list-disc flex-col gap-1 ps-5 text-sm leading-relaxed text-text-muted"
              >
                <li v-for="item in TRANSFER_ITEMS" :key="item">{{ item }}</li>
              </ul>
              <p :class="ANSWER">
                올린 ZIP 파일은 분석을 마치면 바로 지우고, 분석에 쓴 파일 원문은 분석을 지우면 함께
                지워요. 자세한 내용은 <RouterLink to="/terms">이용 안내</RouterLink>에 있어요.
              </p>
            </div>
          </BaseDisclosure>
        </li>
        <li data-faq="level" class="border-b border-border py-3">
          <BaseDisclosure label="수준은 무엇이 다른가요?">
            <div class="flex flex-col gap-2">
              <p :class="ANSWER">같은 코드라도 수준에 따라 설명의 깊이와 쓰는 말이 달라져요.</p>
              <ul class="m-0 flex list-none flex-col gap-1 ps-0 text-sm">
                <li v-for="level in LEVELS" :key="level.value">
                  <span class="font-semibold text-text">{{ level.label }}</span>
                  <span class="text-text-muted"> — {{ level.description }}</span>
                </li>
              </ul>
              <p :class="ANSWER">
                가입할 때 고른 수준은 설정에서 바꿀 수 있고, 분석 화면에서 다른 수준의 설명으로 바꿔
                볼 수도 있어요.
              </p>
            </div>
          </BaseDisclosure>
        </li>
        <li data-faq="review" class="border-b border-border py-3">
          <BaseDisclosure label="복습 날짜는 어떻게 정해지나요?">
            <p :class="ANSWER">
              퀴즈에서 틀린 문제와 면접 답 피드백이 짚은 개념은 다음 날 복습 계획에 저절로 들어가요
              (그날 그 개념의 계획이 이미 있으면 그다음 빈 날). 찜한 카드는 다음 날로, 직접 담을
              때는 오늘부터 1년 안의 날짜를 골라요. 한 카드의 할 일은 하나만 둬요.
            </p>
          </BaseDisclosure>
        </li>
        <li data-faq="public" class="border-b border-border py-3">
          <BaseDisclosure label="공개 분석은 누가 보나요?">
            <p :class="ANSWER">
              분석은 처음에 비공개예요. 공개로 바꾸면 로그인하지 않은 사람을 포함해 누구나 설명과
              고른 파일을 볼 수 있고 피드에도 보여요. 팀이나 비밀 링크로 공유하면 받은 사람만 봐요.
              다시 비공개로 바꾸면 공개 화면과 피드에서는 사라져요. 팀 공유와 비밀 링크는 각각
              해제해야 받은 사람이 못 봐요.
            </p>
          </BaseDisclosure>
        </li>
      </ul>
    </section>

    <section aria-labelledby="help-more" class="flex flex-col gap-3">
      <h2 id="help-more" class="m-0 text-lg">더 알아보기</h2>
      <div class="flex flex-wrap gap-3">
        <BaseButton variant="secondary" data-action="show-hotkeys" @click="openHotkeyHelp">
          단축키 보기
        </BaseButton>
        <BaseButton data-action="feedback" @click="leaveFeedback">문의·피드백 남기기</BaseButton>
      </div>
      <p class="m-0 text-sm text-text-muted">
        문의는 커뮤니티 "자유" 게시판 글로 남아요. 다른 사람도 볼 수 있으니 비밀번호나 키는 적지
        마세요.
      </p>
    </section>
  </section>
</template>
