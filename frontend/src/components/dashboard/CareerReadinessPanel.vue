<script setup>
// SC-04 대시보드 "목표 직무 준비도" (UX-7 AC83·AC86). GET /api/users/me/career-readiness를 스스로 불러온다.
// 공고 키워드는 "공고 키워드 n개 중 m개"(m = 내 코드에 있음 + 공부함)와 카드 링크·내 상태, 직무 트랙은 트랙마다 수와 펼치면 카드 목록.
// 상태는 아이콘(StateIcon)과 글자 "내 코드에 있음 / 공부함 / 아직"을 함께 보인다 (색만으로 알리지 않는다)
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchCareerReadiness } from '@/api/career'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import StateIcon from '@/components/common/StateIcon.vue'
import { CARD_STATUS } from '@/components/job/careerRoles'

const data = ref(null)
const loading = ref(true)
const error = ref('')
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchCareerReadiness({ signal: request.signal })
    if (!request.isCurrent()) return
    data.value = result ?? null
  } catch (e) {
    if (!request.isCurrent()) return
    error.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}
load()
defineExpose({ load })

const posting = computed(() => data.value?.posting ?? null)
const tracks = computed(() => data.value?.tracks ?? [])
const open = ref({})

function statusOf(status) {
  return CARD_STATUS[status] ?? CARD_STATUS.TODO
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-3" data-role="career-readiness">
    <h2 class="m-0">목표 직무 준비도</h2>
    <AsyncState :loading="loading" :error="error" @retry="load">
      <p v-if="!data?.set" class="m-0 text-text-muted" data-role="career-empty">
        희망 직무를 정하면 그 직무에 필요한 개념을 내 코드·공부 기록과 맞춰 봐요.
        <RouterLink to="/me/settings#settings-job" data-action="set-career-goal"
          >희망 직무 정하기</RouterLink
        >
      </p>
      <template v-else>
        <p class="m-0 text-sm text-text-muted" data-field="career-role">
          {{ data.jobRoleName }}<template v-if="data.company"> · {{ data.company }}</template>
        </p>

        <section class="flex flex-col gap-2" data-section="posting-keywords">
          <h3 class="m-0 text-base">공고가 원하는 것</h3>
          <template v-if="posting?.hasPosting">
            <p class="m-0 font-num" data-field="posting-count">
              공고 키워드 {{ posting.total }}개 중 {{ posting.ready }}개
            </p>
            <p v-if="posting.total === 0" class="m-0 text-sm text-text-muted">
              공고에서 개념 카드와 맞는 말을 찾지 못했어요.
            </p>
            <ul v-else class="m-0 flex list-none flex-col border-t border-border p-0">
              <li
                v-for="item in posting.keywords"
                :key="item.conceptId"
                class="flex flex-wrap items-center gap-x-3 gap-y-1 border-b border-border py-2"
                :data-keyword="item.keyword"
                :data-status="item.status"
              >
                <strong class="min-w-24">{{ item.keyword }}</strong>
                <RouterLink :to="`/concepts/${item.conceptId}`" class="min-w-0 flex-1 text-sm">{{
                  item.name
                }}</RouterLink>
                <span class="inline-flex items-center gap-1 text-sm">
                  <StateIcon :state="statusOf(item.status).state" />
                  {{ statusOf(item.status).label }}
                </span>
              </li>
            </ul>
            <!-- TR-1 AC4: 카드가 없는 공고 기술은 말없이 빠지지 않고 따로 보인다 (준비도 수에는 넣지 않는다) -->
            <p
              v-if="posting.uncovered?.length"
              class="m-0 text-sm text-text-muted"
              data-testid="posting-uncovered"
            >
              아직 다루지 않는 기술: {{ posting.uncovered.join(', ') }} (준비도 계산에 넣지 않아요)
            </p>
          </template>
          <p v-else class="m-0 text-sm text-text-muted" data-role="posting-empty">
            채용 공고를 붙여 넣으면 공고가 원하는 개념과 내 상태를 맞춰 봐요.
            <RouterLink to="/me/settings#settings-job" data-action="add-posting"
              >공고 넣기</RouterLink
            >
          </p>
        </section>

        <section class="flex flex-col gap-2" data-section="job-tracks">
          <h3 class="m-0 text-base">직무 트랙</h3>
          <p v-if="tracks.length === 0" class="m-0 text-sm text-text-muted">
            이 직무의 트랙 카드가 아직 없어요.
          </p>
          <div
            v-for="track in tracks"
            :key="track.key"
            class="flex flex-col gap-1 border-t border-border pt-2"
            :data-track="track.key"
          >
            <p class="m-0 flex flex-wrap items-baseline gap-x-3">
              <strong>{{ track.name }}</strong>
              <span class="font-num text-sm text-text-muted" data-field="track-count"
                >내 코드에 있음 {{ track.proven }} · 공부함 {{ track.studied }} · 아직
                {{ track.total - track.proven - track.studied }} / {{ track.total }}장</span
              >
            </p>
            <BaseDisclosure v-model:open="open[track.key]" label="카드 보기">
              <ul class="m-0 flex list-none flex-col gap-1 p-0">
                <li
                  v-for="card in track.cards"
                  :key="card.conceptId"
                  class="flex flex-wrap items-center gap-2 text-sm"
                  :data-card="card.conceptId"
                  :data-status="card.status"
                >
                  <StateIcon :state="statusOf(card.status).state" />
                  <RouterLink :to="`/concepts/${card.conceptId}`">{{ card.name }}</RouterLink>
                  <span class="text-text-muted">{{ statusOf(card.status).label }}</span>
                </li>
              </ul>
            </BaseDisclosure>
          </div>
        </section>
      </template>
    </AsyncState>
  </div>
</template>
