<script setup>
// FR-1f AC70·AC71 목표 공고 요구 스킬 ↔ 이 분석 (job-focus 응답의 skills). 스킬마다 내 코드 근거(`파일:줄`)·이해도(설명 통과·퀴즈)를 보이고,
// 빈칸이면 개념 카드(서랍)·흐름 단원(배우기 방)을 추천한다. "채우러 가기"는 배울 단원이 있으면 그 단원, 없으면 서랍 카드로 간다.
// 분석 방 안(/analyses/:id/…)에서만 쓴다: 분석 id와 서랍 주소를 지금 주소에서 읽는다.
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import StateIcon from '@/components/common/StateIcon.vue'
import { codeLink, fileLinesLabel, keepRoomQuery, roomLink } from '@/utils/codeLink'

const props = defineProps({
  /** job-focus 응답의 skills */
  skills: { type: Array, default: () => [] },
})

const route = useRoute()
const analysisId = computed(() => route.params.id)
const gapCount = computed(() => props.skills.filter((s) => s.gap).length)

/**
 * 지금 방에 머문 채 서랍 카드를 연다 (FR-1 0.2절 ?drawer=card&card=). useRoomDrawer().openCard와 같은 주소를 링크로 만든다:
 * conversation을 남겨 두어 서랍의 묻기 탭으로 돌아가면 보던 대화가 이어진다 (openCard도 남긴다).
 */
function cardLink(conceptId) {
  return { query: { ...route.query, drawer: 'card', card: String(conceptId) } }
}
function unitLink(unitId) {
  return roomLink(analysisId.value, 'LEARN', { ...keepRoomQuery(route.query), unitId })
}
function evidenceTitle(e) {
  if (e.startLine == null) return e.path
  return `${e.path}:${e.startLine}${e.endLine != null && e.endLine !== e.startLine ? `–${e.endLine}` : ''}`
}
/** 빈칸을 채우러 갈 곳: 배울 흐름 단원 → 추천 카드 → 대표 카드 */
function fillLink(skill) {
  if (skill.flowUnits?.length) return unitLink(skill.flowUnits[0].id)
  return cardLink(skill.cards?.[0]?.id ?? skill.conceptId)
}
function stateOf(skill) {
  if (!skill.gap) return { tone: 'success', label: '이해함' }
  if (!skill.evidence?.length) return { tone: 'warning', label: '빈칸 · 내 코드에 없음' }
  return { tone: 'warning', label: '빈칸 · 아직 설명 전' }
}
</script>

<template>
  <section class="flex flex-col gap-2" data-section="job-posting-skills">
    <h3 class="m-0 text-base font-semibold" data-role="posting-skills-title">
      목표 공고가 요구하는 스킬 {{ skills.length }}개 · 빈칸 {{ gapCount }}개
    </h3>
    <p
      v-if="skills.length === 0"
      class="m-0 text-sm text-text-muted"
      data-role="posting-skills-empty"
    >
      목표 공고에서 개념 카드와 이어지는 스킬을 찾지 못했어요.
    </p>
    <ul v-else class="m-0 flex list-none flex-col p-0">
      <li
        v-for="skill in skills"
        :key="skill.keyword"
        class="flex flex-col gap-1.5 border-t border-border py-3 text-sm"
        :data-skill="skill.keyword"
        :data-gap="skill.gap"
      >
        <div class="flex flex-wrap items-center gap-2">
          <span class="font-semibold wrap-anywhere">{{ skill.keyword }}</span>
          <span v-if="skill.name && skill.name !== skill.keyword" class="text-text-muted">{{
            skill.name
          }}</span>
          <BaseBadge :tone="stateOf(skill).tone" data-role="skill-state">{{
            stateOf(skill).label
          }}</BaseBadge>
        </div>
        <p class="m-0 flex flex-wrap items-center gap-x-3 gap-y-1" data-role="skill-evidence">
          <span class="text-text-muted">내 코드 근거</span>
          <template v-if="skill.evidence?.length">
            <RouterLink
              v-for="(e, index) in skill.evidence"
              :key="index"
              :to="codeLink(analysisId, e)"
              :title="evidenceTitle(e)"
              class="font-mono text-xs wrap-anywhere"
              data-action="open-skill-evidence"
              >{{ fileLinesLabel(e.path, e.startLine, e.endLine) }}</RouterLink
            >
          </template>
          <span v-else>없음</span>
        </p>
        <p class="m-0 flex flex-wrap items-center gap-x-4 gap-y-1" data-role="skill-understanding">
          <span class="text-text-muted">이해도</span>
          <span class="inline-flex items-center gap-1" :data-explained="skill.explained">
            <StateIcon :state="skill.explained ? 'done' : 'todo'" class="size-4" />
            {{ skill.explained ? '내 말로 설명 통과' : '설명 통과 전' }}
          </span>
          <span class="inline-flex items-center gap-1" :data-learned="skill.learned">
            <StateIcon :state="skill.learned ? 'done' : 'todo'" class="size-4" />
            {{ skill.learned ? '퀴즈·복습으로 학습함' : '퀴즈·복습 전' }}
          </span>
        </p>
        <div v-if="skill.gap" class="flex flex-col gap-1.5" data-role="skill-fill">
          <p
            v-if="skill.flowUnits?.length"
            class="m-0 flex flex-wrap items-center gap-x-3 gap-y-1"
            data-role="skill-units"
          >
            <span class="text-text-muted">배울 흐름 단원</span>
            <RouterLink
              v-for="unit in skill.flowUnits"
              :key="unit.id"
              :to="unitLink(unit.id)"
              class="wrap-anywhere"
              data-action="open-skill-unit"
              >{{ unit.title }}</RouterLink
            >
          </p>
          <p
            v-if="skill.cards?.length"
            class="m-0 flex flex-wrap items-center gap-x-3 gap-y-1"
            data-role="skill-cards"
          >
            <span class="text-text-muted">볼 개념 카드</span>
            <RouterLink
              v-for="card in skill.cards"
              :key="card.id"
              :to="cardLink(card.id)"
              class="wrap-anywhere"
              data-action="open-skill-card"
              >{{ card.name }}</RouterLink
            >
          </p>
          <BaseButton
            :to="fillLink(skill)"
            variant="secondary"
            size="sm"
            class="self-start"
            data-action="fill-skill"
          >
            채우러 가기
          </BaseButton>
        </div>
      </li>
    </ul>
  </section>
</template>
