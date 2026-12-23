<script setup>
// SC-04 대시보드 "능력단위별 이해도" (K-2b AC10). GET /api/users/me/ncs-progress 응답(진척 낮은 순)을 5개까지 보이고
// 나머지는 "전체 보기"로 펼친다. 진척 = 학습함 ÷ 연결 공개 카드. 행을 누르면 그 능력단위로 거른 카드 목록으로 간다.
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import AsyncState from '@/components/common/AsyncState.vue'

const SHOWN = 5

const props = defineProps({
  /** NcsProgressResponse 목록. 불러오기 전이면 null */
  items: { type: Array, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
})

const emit = defineEmits(['retry'])

const expanded = ref(false)
const list = computed(() => props.items ?? [])
const visible = computed(() => (expanded.value ? list.value : list.value.slice(0, SHOWN)))
const hidden = computed(() => list.value.length - SHOWN)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-3">
    <!-- AU-1 AC59: NCS 용어 툴팁 -->
    <h2 class="m-0">
      <abbr
        class="no-underline"
        title="능력단위: 국가직무능력표준(NCS)이 직무에 필요한 능력을 나눈 단위예요"
        data-role="ncs-term"
        >능력단위</abbr
      >별 이해도
    </h2>
    <AsyncState
      :loading="loading"
      :error="error"
      :empty="!!items && items.length === 0"
      empty-message="아직 학습한 능력단위가 없어요. 분석 퀴즈를 풀거나 복습을 하면 여기에 보여요."
      @retry="emit('retry')"
    >
      <template v-if="items && items.length > 0">
        <ul class="m-0 flex list-none flex-col p-0">
          <li
            v-for="unit in visible"
            :key="unit.code"
            :data-ncs-progress="unit.code"
            class="border-t-2 border-border"
          >
            <RouterLink
              :to="{ path: '/concepts', query: { ncsUnit: unit.code } }"
              class="flex min-h-11 flex-col gap-1 rounded-sm py-3 text-text no-underline hover:underline"
              data-action="open-ncs-unit"
            >
              <span class="flex min-w-0 flex-wrap items-center gap-2">
                <strong class="min-w-0 truncate">{{ unit.name }}</strong>
                <span class="text-xs text-text-muted">{{ unit.subClass }}</span>
                <span
                  v-if="unit.wrongNoteCount > 0"
                  class="rounded-full border border-danger px-2 text-xs text-danger"
                  data-role="wrong-badge"
                  >오답 {{ unit.wrongNoteCount }}</span
                >
              </span>
              <span class="flex items-center gap-2">
                <span class="h-2 flex-1 overflow-hidden rounded-full bg-(--road-next)">
                  <span
                    class="block h-full bg-way"
                    data-role="bar"
                    :style="{ width: `${unit.progress}%` }"
                  ></span>
                </span>
                <span class="shrink-0 text-sm text-text-muted" data-role="learned"
                  >{{ unit.learnedCount }}/{{ unit.conceptCount }}장 학습</span
                >
              </span>
            </RouterLink>
          </li>
        </ul>
        <button
          v-if="hidden > 0"
          type="button"
          class="self-start rounded-md px-2 py-1 text-sm text-primary hover:bg-primary-soft"
          data-action="toggle-all"
          :aria-expanded="expanded ? 'true' : 'false'"
          @click="expanded = !expanded"
        >
          {{ expanded ? '접기' : `전체 보기 (${list.length}개)` }}
        </button>
      </template>
    </AsyncState>
  </div>
</template>
