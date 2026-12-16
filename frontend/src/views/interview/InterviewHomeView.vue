<script setup>
// SC-30 면접 준비 (I-1b AC16). 옆 메뉴 "준비 > 면접 준비". 내 프로젝트를 골라 그 프로젝트의 면접 준비(SC-31)로 간다.
// NU-1g AC-T1 (시안 Q-Career-Team "면접 준비"): 카드 위의 작은 코드 층 4장이 포인터·포커스 때 벌어지고 맨 위 판이 길 색이 된다.
// 이 화면은 프로젝트 목록만 받고 질문(근거 경로)은 받지 않아서(새 요청 없음) 층은 장식이다(aria-hidden). 읽기는 카드 글이 맡는다.
// 동작 줄이기면 전환 없이 바로 벌어진 모양으로 바뀐다(motion-reduce:transition-none).
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchProjects } from '@/api/projects'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import PageNav from '@/components/common/PageNav.vue'
import { SOURCE_LABELS, levelLabel } from '@/components/project/projectLabels'

const PAGE_SIZE = 20
// 아래(0)부터 위(3)로 쌓는 판
const PLATES = [0, 1, 2, 3]

const items = ref([])
const page = ref(1)
const total = ref(0)
const loading = ref(true)
const loadError = ref('')

// 쪽을 빠르게 넘기거나 화면을 떠나면 이전 요청을 취소하고 늦게 온 응답은 버린다 (V-4)
const latest = useLatestRequest()

async function load(target) {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchProjects(
      { page: target, size: PAGE_SIZE },
      { signal: request.signal },
    )
    if (!request.isCurrent()) return
    items.value = result.items
    total.value = result.total
    page.value = result.page
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

onMounted(() => load(1))
</script>

<template>
  <section class="flex flex-col gap-6 py-8">
    <div>
      <h1>면접 준비</h1>
      <p class="mt-1 max-w-[70ch] text-text-muted">
        프로젝트를 고르면 최신 버전 분석으로 면접 예상 질문을 보고, 내 답에 AI 피드백을 받아요.
      </p>
    </div>

    <AsyncState
      :loading="loading"
      :error="loadError"
      :empty="items.length === 0"
      empty-message="아직 분석한 프로젝트가 없어요"
      @retry="load(page)"
    >
      <template #empty-action>
        <BaseButton :to="{ name: 'analysis-new' }" data-action="first-request">
          분석 요청하기
        </BaseButton>
      </template>

      <ul class="grid list-none grid-cols-1 gap-5 ps-0 sm:grid-cols-2 lg:grid-cols-3">
        <li v-for="project in items" :key="project.id">
          <RouterLink
            :to="{ name: 'project-interview', params: { id: project.id } }"
            class="group flex h-full flex-col gap-3 rounded-md border border-border bg-surface px-5 pt-2 pb-5 text-text no-underline shadow-1 transition-colors hover:border-primary focus-visible:outline-2 focus-visible:outline-primary dark:bg-surface-raised"
            :data-project-id="project.id"
          >
            <span
              class="relative block h-[140px] w-full [--lift:16px] [perspective:700px] group-hover:[--lift:30px] group-focus-visible:[--lift:30px]"
              aria-hidden="true"
              data-role="code-stack"
            >
              <i
                v-for="i in PLATES"
                :key="i"
                class="absolute top-[66px] left-1/2 -ml-[60px] h-[76px] w-[120px] rounded-md border-[1.5px] transition-[transform,border-color,background-color] duration-[550ms] ease-(--vn-ease) [transform:rotateX(58deg)_rotateZ(-40deg)_translateZ(calc(var(--i)*var(--lift)))] motion-reduce:transition-none"
                :class="
                  i === 3
                    ? 'border-path-glow bg-primary-soft group-hover:border-evidence group-hover:bg-evidence group-focus-visible:border-evidence group-focus-visible:bg-evidence'
                    : 'border-border bg-surface group-hover:border-evidence group-focus-visible:border-evidence'
                "
                :style="{ '--i': i }"
                data-role="code-plate"
              ></i>
            </span>
            <span class="flex items-start justify-between gap-2">
              <strong class="min-w-0 wrap-anywhere text-lg">{{ project.name }}</strong>
              <BaseBadge :tone="project.sourceType === 'URL' ? 'info' : 'neutral'">
                {{ SOURCE_LABELS[project.sourceType] ?? project.sourceType }}
              </BaseBadge>
            </span>
            <span class="text-sm text-text-muted" data-section="latest-version">
              <template v-if="project.latestVersion">
                <span class="font-semibold text-text">v{{ project.latestVersion.number }}</span>
                <template v-if="project.latestVersion.commitMessage">
                  · {{ project.latestVersion.commitMessage }}
                </template>
              </template>
              <template v-else>버전 정하는 중</template>
            </span>
            <span class="mt-auto flex flex-wrap items-center gap-2">
              <BaseBadge v-for="level in project.levels" :key="level" tone="primary" data-level>
                {{ levelLabel(level) }}
              </BaseBadge>
            </span>
            <span class="text-sm font-bold text-primary" aria-hidden="true">면접 질문 보기 →</span>
          </RouterLink>
        </li>
      </ul>

      <PageNav :page="page" :size="PAGE_SIZE" :total="total" @change="load" />
    </AsyncState>
  </section>
</template>
