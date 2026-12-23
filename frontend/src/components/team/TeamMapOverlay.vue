<script setup>
// FR-1h AC97 (#596) 지도 방 코드 지도 위에 팀 작성 × 이해를 겹쳐 본다.
// 팀 프로젝트 화면 "내 코드 지도에 겹쳐 보기"가 `/analyses/:id/map?team=&teamProject=`로 보내고, 지도 방이 이 부품을 지도 위에 둔다.
// 모듈마다 "만든 사람 n명 · 설명할 수 있는 사람 m명"과 격차 표시(만든 사람만 아는 모듈·발표 버스 팩터 1)를 글자로 보인다.
// 그래프 노드를 칠하지 않는다 (그래프 부품은 다른 레인이 고친다). 숫자는 팀 화면과 같은 `GET …/authors`의 `modules`다.
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { fetchTeamAuthors } from '@/api/teams'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { moduleShortName } from '@/components/team/teamLabels'

const props = defineProps({
  teamId: { type: Number, required: true },
  projectId: { type: Number, required: true },
})

const route = useRoute()
const modules = ref(null)
const loading = ref(true)
const error = ref('')
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchTeamAuthors(props.teamId, props.projectId, {
      signal: request.signal,
    })
    if (!request.isCurrent()) return
    modules.value = result.modules
  } catch (e) {
    if (!request.isCurrent()) return
    modules.value = null
    error.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(() => [props.teamId, props.projectId], load, { immediate: true })

const teamLink = computed(() => `/teams/${props.teamId}/projects/${props.projectId}`)
// 겹치기를 끄면 지도 방의 다른 쿼리(보기·흐름·서랍)는 그대로 둔다
const closeLink = computed(() => {
  const query = { ...route.query }
  delete query.team
  delete query.teamProject
  query.tab ??= 'structure' // 보기가 주소에 없으면 겹쳐 보던 파일 연결에 그대로 둔다
  return { query }
})
</script>

<template>
  <section
    class="flex flex-col gap-3 rounded-md bg-surface-2 px-4 py-3"
    data-component="team-map-overlay"
    aria-labelledby="team-map-overlay-title"
  >
    <div class="flex flex-wrap items-center gap-2">
      <h3 id="team-map-overlay-title" class="m-0 text-base">
        팀 겹쳐 보기: 만든 사람 × 설명할 수 있는 사람
      </h3>
      <BaseButton size="sm" variant="ghost" :to="teamLink" data-action="open-team-project">
        팀 프로젝트로
      </BaseButton>
      <BaseButton size="sm" variant="ghost" :to="closeLink" data-action="close-team-overlay">
        겹치기 끄기
      </BaseButton>
    </div>

    <p v-if="loading" class="m-0 text-sm text-text-muted" data-state="loading">불러오는 중</p>
    <div v-else-if="error" class="flex flex-wrap items-center gap-2" data-state="error">
      <p class="m-0 text-sm text-danger" role="alert">{{ error }}</p>
      <BaseButton size="sm" variant="secondary" data-action="retry-team-overlay" @click="load">
        다시 시도
      </BaseButton>
    </div>
    <p v-else-if="modules.length === 0" class="m-0 text-sm text-text-muted" data-state="empty">
      아직 겹쳐 볼 모듈이 없어요. 팀 프로젝트에서 내 분석을 연결하고 만든 사람을 불러오면 보여요.
    </p>
    <ul v-else class="m-0 flex list-none flex-col ps-0" data-section="overlay-modules">
      <li
        v-for="module in modules"
        :key="module.module"
        class="flex flex-wrap items-center gap-x-3 gap-y-1 border-b border-border py-2 last:border-b-0"
        :data-module="module.module"
      >
        <span class="font-mono text-sm wrap-anywhere" :title="module.module">{{
          moduleShortName(module.module)
        }}</span>
        <span class="text-sm" data-role="counts">
          만든 사람 {{ module.authorCount }}명 · 설명할 수 있는 사람
          <template v-if="module.explainerCount !== null">{{ module.explainerCount }}명</template>
          <template v-else>(인원이 적어 숨김)</template>
        </span>
        <BaseBadge v-if="module.onlyAuthorsKnow" tone="warning" data-role="only-authors"
          >만든 사람만 아는 모듈</BaseBadge
        >
        <BaseBadge v-if="module.busFactorOne" tone="danger" data-role="bus-factor"
          >발표 버스 팩터 1</BaseBadge
        >
        <BaseBadge v-if="module.explainerCount === 0" tone="danger" data-role="nobody"
          >아직 아무도 설명 못 함</BaseBadge
        >
      </li>
    </ul>
  </section>
</template>
