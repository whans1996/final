<script setup>
// 팔로우 중 소식 목록 (F-04 AC11, NU-3 AC11, UX-17 시안 Feed). 피드 화면이 두 배치(두 판·탭)에서 함께 쓴다.
// 연출(이 화면 하나): 목록이 화면에 들어오면 시간 줄을 위에서 아래로 한 번 그린다 (vn-draw). 동작 줄이기면 다 그린 채로 보인다.
import { computed, ref, watch } from 'vue'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'
import BaseButton from '@/components/common/BaseButton.vue'
import RowList from '@/components/common/RowList.vue'
import FeedItem from '@/components/feed/FeedItem.vue'

defineProps({
  items: { type: Array, required: true },
  now: { type: Date, required: true },
  loading: { type: Boolean, default: false },
  /** 실패 문구 (없으면 빈 문자열) */
  error: { type: String, default: '' },
  empty: { type: Boolean, default: false },
  hasMore: { type: Boolean, default: false },
  /** 내가 팔로우한 사람 수. 못 셌으면 null */
  followingCount: { type: Number, default: null },
  /** 빈 소식의 "사람 찾기"가 가는 곳. 사람 찾기가 옆에 보이면 넘기지 않는다 */
  peopleTo: { type: Object, default: null },
})
defineEmits(['retry', 'more'])

// 화면보다 긴 목록이라 threshold 0
const timeline = ref(null)
const { inView } = useInView(timeline, { threshold: 0 })
const reduced = useReducedMotion()
const drawn = ref(false)
watch(inView, (value) => value && (drawn.value = true), { immediate: true })
const lineStyle = computed(() => {
  if (reduced.value) return { strokeDasharray: 1, strokeDashoffset: 0 }
  if (!drawn.value) return { strokeDasharray: 1, strokeDashoffset: 1 }
  return {
    strokeDasharray: 1,
    strokeDashoffset: 0,
    animation: 'vn-draw 1400ms var(--vn-ease) both',
  }
})
</script>

<template>
  <div>
    <div v-if="items.length" ref="timeline" class="relative">
      <!-- 머리 글자 가운데(22px)를 잇는 시간 줄. 장식이라 aria-hidden -->
      <svg
        class="absolute top-[34px] left-[21px] h-[calc(100%-68px)] w-0.5 overflow-visible"
        viewBox="0 0 2 100"
        preserveAspectRatio="none"
        aria-hidden="true"
        focusable="false"
      >
        <line
          data-role="timeline"
          x1="1"
          y1="0"
          x2="1"
          y2="100"
          pathLength="1"
          class="stroke-rail"
          stroke-width="2"
          :style="lineStyle"
        />
      </svg>
      <ul class="m-0 list-none p-0 [&>li:first-child_[data-role=line]]:border-t-0">
        <FeedItem v-for="item in items" :key="item.id" :item="item" :now="now" />
      </ul>
    </div>

    <p v-if="loading" class="m-0 text-text-muted">불러오는 중…</p>
    <RowList v-else-if="error" :error="error" @retry="$emit('retry')" />
    <div v-else-if="empty" class="flex flex-col items-start gap-3" data-section="empty">
      <p class="m-0 text-lg font-bold">
        {{ followingCount === 0 ? '아직 팔로우한 사람이 없어요' : '새 활동이 없어요' }}
      </p>
      <p class="m-0">
        {{
          followingCount === 0
            ? '팔로우하면 그 사람이 쓴 글과 공개한 분석이 여기에 보여요.'
            : '팔로우한 사람이 글을 쓰거나 분석을 공개하면 여기에 보여요.'
        }}
      </p>
      <div class="flex flex-wrap items-center gap-2">
        <BaseButton v-if="peopleTo" :to="peopleTo" variant="secondary" data-action="find-people"
          >사람 찾기</BaseButton
        >
        <BaseButton
          v-if="followingCount === 0"
          variant="secondary"
          to="/community"
          data-action="browse-community"
          >커뮤니티 둘러보기</BaseButton
        >
      </div>
    </div>

    <BaseButton
      v-if="hasMore && !loading && !error"
      variant="secondary"
      class="mt-4 w-full"
      data-action="more"
      @click="$emit('more')"
      >더 보기</BaseButton
    >
  </div>
</template>
