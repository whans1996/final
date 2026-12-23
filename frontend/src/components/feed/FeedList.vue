<script setup>
// 팔로우 중 소식 목록 (F-04 AC11, NU-3 AC11, UX-17 시안 Feed). 피드 화면이 두 배치(두 판·탭)에서 함께 쓴다.
// UX-18 AC18 (시안 feed): 시간 줄 대신 날짜(오늘·어제·12월 20일)로 묶는다. 연출은 없다.
import { computed } from 'vue'
import { addDays, todayInSeoul } from '@/utils/seoulDate'
import BaseButton from '@/components/common/BaseButton.vue'
import RowList from '@/components/common/RowList.vue'
import FeedItem from '@/components/feed/FeedItem.vue'

const props = defineProps({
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

/** 오늘·어제·그 밖의 날짜로 묶는다 (서울 날짜, 목록은 새것이 먼저) */
const groups = computed(() => {
  const today = todayInSeoul(props.now)
  const out = []
  for (const item of props.items) {
    const day = todayInSeoul(new Date(item.createdAt))
    if (out.at(-1)?.day !== day) out.push({ day, label: dayLabel(day, today), items: [] })
    out.at(-1).items.push(item)
  }
  return out
})
function dayLabel(day, today) {
  if (day === today) return '오늘'
  if (day === addDays(today, -1)) return '어제'
  return `${Number(day.slice(5, 7))}월 ${Number(day.slice(8, 10))}일`
}
</script>

<template>
  <div>
    <section
      v-for="(group, i) in groups"
      :key="group.day"
      :class="i > 0 ? 'mt-6' : ''"
      :data-day="group.day"
    >
      <h3 class="m-0 text-base font-bold text-text-muted">{{ group.label }}</h3>
      <ul class="m-0 list-none p-0 [&>li:last-child]:border-b-0">
        <FeedItem v-for="item in group.items" :key="item.id" :item="item" :now="now" />
      </ul>
    </section>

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
