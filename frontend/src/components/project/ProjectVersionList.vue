<script setup>
// 버전별로 묶은 분석 (P-1a AC15). versions는 서버가 번호 내림차순으로 주고, 분석이 없는 버전은 서버가 뺀다.
// 아직 버전이 없는 분석(FETCHING 중·버전 전에 실패)은 맨 위 "버전 정하는 중"에 모은다.
// NU-1g AC-T1 버전 길 (시안 Q-Career-Team "프로젝트 상세"): 들어올 때 왼쪽 길이 위(최신)에서 아래로 1.3초에 한 번 그려지고
// 버전 점이 차례로 찍힌다. 맨 위(최신) 점은 속이 찬 점이다. 길과 점은 장식(aria-hidden)이고 읽기는 버전 제목이 맡는다.
// 동작 줄이기면 다 그린 끝 상태로 바로 보인다 (useSeenOnce).
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import { useSeenOnce } from '@/composables/useSeenOnce'
import { formatRelativeTime } from '@/utils/relativeTime'
import { levelLabel, shortSha, statusLabel, statusTone } from './projectLabels'

const props = defineProps({
  versions: { type: Array, required: true },
  analyses: { type: Array, required: true },
})

const byVersion = computed(() => {
  const groups = new Map()
  for (const analysis of props.analyses) {
    const key = analysis.versionId ?? null
    if (!groups.has(key)) groups.set(key, [])
    groups.get(key).push(analysis)
  }
  // 같은 버전 안에서는 요청 순서대로
  for (const list of groups.values()) list.sort((a, b) => a.createdAt.localeCompare(b.createdAt))
  return groups
})

const unversioned = computed(() => byVersion.value.get(null) ?? [])
const groups = computed(() =>
  props.versions.map((version) => ({ version, analyses: byVersion.value.get(version.id) ?? [] })),
)

// 화면보다 긴 목록도 켜지게 조금만 보여도 그린다 (QPath 메모 "긴 길은 threshold 0")
const pathRoot = ref(null)
const { seen } = useSeenOnce(pathRoot, { threshold: 0 })
// 점은 길(1.3초) 안에 모두 찍는다: 버전이 많으면 간격을 줄인다
const dotDelay = (index) =>
  `${(0.3 + index * Math.min(0.35, 1 / Math.max(groups.value.length, 1))).toFixed(2)}s`
</script>

<template>
  <div class="flex flex-col gap-3">
    <section
      v-if="unversioned.length"
      class="rounded-md border-2 border-dashed border-border bg-surface p-4"
      data-section="no-version"
    >
      <h3 class="text-base">버전 정하는 중</h3>
      <p class="mt-1 text-sm text-text-muted">
        코드를 받는 중이거나 받기 전에 실패한 분석이에요. 코드를 받으면 커밋에 맞는 버전에 붙어요.
      </p>
      <ul class="mt-3 flex list-none flex-wrap gap-2 ps-0">
        <li v-for="analysis in unversioned" :key="analysis.id">
          <RouterLink
            :to="{ name: 'analysis-overview', params: { id: analysis.id } }"
            class="flex items-center gap-2 rounded-sm border-2 border-border px-3 py-2 text-sm text-text no-underline hover:border-primary"
            :data-analysis-id="analysis.id"
          >
            <span class="font-semibold">{{ levelLabel(analysis.level) }}</span>
            <BaseBadge :tone="statusTone(analysis.status)">{{
              statusLabel(analysis.status)
            }}</BaseBadge>
          </RouterLink>
        </li>
      </ul>
    </section>

    <div
      v-if="groups.length"
      ref="pathRoot"
      class="relative flex flex-col gap-4 ps-10"
      data-role="version-path"
    >
      <span
        class="absolute top-5 bottom-5 left-[8px] w-[7px] origin-top bg-[linear-gradient(var(--road-line)_60%,transparent_0)] bg-size-[7px_22px]"
        :class="
          seen
            ? 'scale-y-100 transition-transform duration-[1300ms] ease-(--vn-ease) motion-reduce:transition-none'
            : 'scale-y-0'
        "
        aria-hidden="true"
        data-role="version-line"
        :data-drawn="seen ? 'true' : 'false'"
      ></span>
      <section
        v-for="({ version, analyses: items }, index) in groups"
        :key="version.id"
        class="relative border-b-2 border-border pt-3 pb-4 last:border-b-0"
        :data-version-id="version.id"
      >
        <span
          class="absolute top-[18px] -left-[37px] size-[19px] rounded-full border-4 border-way"
          :class="[
            index === 0 ? 'bg-way ring-6 ring-way-soft' : 'bg-surface',
            seen
              ? 'scale-100 opacity-100 transition-[opacity,scale] duration-[400ms] ease-(--vn-ease) motion-reduce:transition-none'
              : 'scale-20 opacity-0',
          ]"
          :style="{ transitionDelay: seen ? dotDelay(index) : '0s' }"
          aria-hidden="true"
          data-role="version-dot"
        ></span>
        <header class="flex flex-wrap items-baseline gap-x-3 gap-y-1">
          <h3 class="text-lg">v{{ version.number }}</h3>
          <BaseBadge v-if="index === 0" tone="primary" data-role="latest-version">최신</BaseBadge>
          <template v-if="version.commitSha">
            <code class="rounded-sm bg-code-bg px-1.5 py-0.5 text-xs text-code-text">
              {{ shortSha(version.commitSha) }}
            </code>
            <span v-if="version.commitMessage" class="min-w-0 wrap-anywhere text-sm text-text">
              {{ version.commitMessage }}
            </span>
            <span v-if="version.committedAt" class="text-sm text-text-muted">
              · {{ formatRelativeTime(version.committedAt) }}
            </span>
          </template>
          <span v-else class="text-sm text-text-muted">
            커밋 정보 없음 · {{ formatRelativeTime(version.createdAt) }}
          </span>
        </header>
        <ul class="mt-3 flex list-none flex-wrap gap-2 ps-0">
          <li v-for="analysis in items" :key="analysis.id">
            <RouterLink
              :to="{ name: 'analysis-overview', params: { id: analysis.id } }"
              class="flex items-center gap-2 rounded-sm border-2 border-border px-3 py-2 text-sm text-text no-underline hover:border-primary"
              :data-analysis-id="analysis.id"
            >
              <span class="font-semibold">{{ levelLabel(analysis.level) }}</span>
              <BaseBadge :tone="statusTone(analysis.status)">{{
                statusLabel(analysis.status)
              }}</BaseBadge>
            </RouterLink>
          </li>
        </ul>
      </section>
    </div>
  </div>
</template>
