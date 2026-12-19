<script setup>
// 관리자 신고 3종이 함께 쓰는 탭 머리 (NU-1h AC-H3, spec 1.1 #3, 시안 Q-Settings-Admin "신고 처리").
// 라우트 3개(/admin/explanation-reports·quiz-reports·community-reports)는 그대로 두고 탭 = RouterLink다.
// 그래서 탭을 누르면 주소가 바뀐다. 관리 탭(AdminLayout)은 세 라우트 모두 "신고 처리"가 지금 위치다 (UX-4).
// 지금 탭은 aria-current="page" + 잉크 굵은 글자 + 파란 길 밑줄(끝에 빛 점)이다. 패널을 두지 않는 링크 묶음이라 tablist가 아닌 nav다.
import { RouterLink } from 'vue-router'

const TABS = [
  { name: 'admin-explanation-reports', label: '설명 신고·수준 지표' },
  { name: 'admin-quiz-reports', label: '퀴즈 신고' },
  { name: 'admin-community-reports', label: '글 신고' },
]
</script>

<template>
  <div class="flex flex-col gap-2">
    <h1 class="m-0 text-2xl">신고 처리</h1>
    <p class="m-0 max-w-[44em] text-base text-text-muted">
      신고 세 가지를 한 화면에서 탭으로 봐요. 탭마다 주소는 그대로예요.
    </p>
    <nav class="mt-4 overflow-x-auto" aria-label="신고 종류" data-role="report-tabs">
      <ul class="m-0 flex list-none border-b border-border p-0">
        <li v-for="tab in TABS" :key="tab.name" class="shrink-0">
          <RouterLink v-slot="{ href, navigate, isExactActive }" :to="{ name: tab.name }" custom>
            <a
              :href="href"
              :aria-current="isExactActive ? 'page' : undefined"
              :data-report-tab="tab.name"
              class="relative inline-flex h-12 items-center rounded-t-sm px-4 text-base whitespace-nowrap text-text-muted no-underline hover:bg-primary-soft hover:text-text focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary aria-[current=page]:font-bold aria-[current=page]:text-text"
              @click="navigate"
            >
              {{ tab.label }}
              <!-- 지금 탭 밑의 파란 길과 끝 빛 점 (장식) -->
              <span
                v-if="isExactActive"
                class="pointer-events-none absolute inset-x-3 -bottom-px h-[3px] rounded-full bg-evidence"
                aria-hidden="true"
                data-role="report-tab-path"
              >
                <span
                  class="absolute -top-[3px] -right-[3px] size-[9px] rounded-full bg-path-glow"
                />
              </span>
            </a>
          </RouterLink>
        </li>
      </ul>
    </nav>
  </div>
</template>
