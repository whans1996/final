<script setup>
// 알림 한 줄 (NT-1 AC15·AC16). actor가 있으면 "{닉네임}님이 " + message, 없으면 message만.
// 누르면 select를 올린다 (읽음 처리·이동은 NotificationBell이 한다).
// NU-1h AC-H1 (시안 Q-Social 알림): page면 알림 화면 행 모양(44px 아이콘 칸 · 문장·시각 · "안 읽음" 글자). 종 드롭다운은 작은 모양 그대로.
// 연출(알림 화면 하나): swept가 참이 되면("모두 읽음"으로 읽힌 행) 빛이 행을 왼→오로 한 번 쓸고 지나간다.
// 동작 줄이기면 쓸지 않고 읽음 모양으로 바로 바뀐다. Web Animations가 없는 환경(jsdom)도 건너뛴다.
import { computed, ref, watch } from 'vue'
import BuddyFace from '@/components/way/BuddyFace.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { formatRelativeTime } from '@/utils/relativeTime'
import { formatDateTime } from '@/utils/dateFormat'
import { notificationIcon } from './notificationIcons'

const props = defineProps({
  /** @type {import('vue').PropType<import('@/api/notifications').Notification>} */
  notification: { type: Object, required: true },
  /** 테스트에서 상대 시각 기준을 고정한다 */
  now: { type: Date, default: undefined },
  /** 알림 화면(SC-37) 행 모양 */
  page: { type: Boolean, default: false },
  /** "모두 읽음"으로 방금 읽힌 행이면 참 (빛 쓸기 한 번) */
  swept: { type: Boolean, default: false },
})

const emit = defineEmits(['select'])

const icon = computed(() => notificationIcon(props.notification.type))
// 템플릿 줄바꿈이 공백을 더하지 않게 이어 붙일 문장을 여기서 만든다
const sentence = computed(() =>
  props.notification.actor ? `님이 ${props.notification.message}` : props.notification.message,
)
const time = computed(() => formatRelativeTime(props.notification.createdAt, props.now))
// AU-1 AC62: 보이는 것은 상대 시간 하나, 정확한 날짜는 툴팁
const timeTitle = computed(() => formatDateTime(props.notification.createdAt))

const reduced = useReducedMotion()
const sweep = ref(null)
watch(
  () => props.swept,
  (on, was) => {
    if (!on || was || reduced.value) return
    const el = sweep.value
    if (typeof el?.animate !== 'function') return
    el.animate([{ transform: 'translateX(-100%)' }, { transform: 'translateX(100%)' }], {
      duration: 700,
      easing: 'cubic-bezier(.4,0,.2,1)',
    })
  },
)
</script>

<template>
  <button
    v-if="page"
    type="button"
    data-testid="notification-item"
    :data-read="notification.read ? 'true' : 'false'"
    :data-swept="swept ? 'true' : undefined"
    class="relative flex min-h-17 w-full cursor-pointer items-center gap-3.5 overflow-hidden rounded-sm border-0 bg-transparent px-1 py-3 text-left text-text transition-colors hover:bg-primary-soft sm:px-2 focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary"
    @click="emit('select', notification)"
  >
    <!-- UX-18 AC18: 사람이 보낸 알림은 그 사람 얼굴, 아니면 종류 아이콘 -->
    <BuddyFace
      v-if="notification.actor"
      :name="notification.actor.nickname"
      :size="44"
      data-role="actor-face"
    />
    <span
      v-else
      class="inline-grid size-11 shrink-0 place-items-center rounded-full"
      :class="notification.read ? 'bg-surface-2 text-text-muted' : 'bg-primary-soft text-primary'"
    >
      <component :is="icon" class="size-5" aria-hidden="true" />
    </span>
    <span class="flex min-w-0 flex-1 flex-col">
      <span class="block break-words" :class="notification.read ? '' : 'font-bold'"
        ><strong v-if="notification.actor" class="font-bold">{{
          notification.actor.nickname
        }}</strong
        >{{ sentence }}</span
      >
      <span class="text-sm text-text-muted" :title="timeTitle" data-role="time">{{ time }}</span>
    </span>
    <span
      v-if="!notification.read"
      data-testid="unread-dot"
      class="inline-flex shrink-0 items-center gap-1.5 text-sm font-bold text-primary"
    >
      <i class="size-2.5 rounded-full bg-way" aria-hidden="true" />안 읽음
    </span>
    <span
      ref="sweep"
      class="pointer-events-none absolute inset-0 translate-x-full bg-linear-to-r from-transparent via-primary-soft to-transparent"
      data-role="sweep"
      aria-hidden="true"
    />
  </button>
  <button
    v-else
    type="button"
    data-testid="notification-item"
    :data-read="notification.read ? 'true' : 'false'"
    :class="[
      'flex w-full cursor-pointer items-start gap-3 rounded-sm border-0 px-3 py-2.5 text-left text-sm hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary',
      notification.read ? 'text-text-muted' : 'bg-primary-soft/50 text-text',
    ]"
    @click="emit('select', notification)"
  >
    <BuddyFace v-if="notification.actor" :name="notification.actor.nickname" :size="32" />
    <span v-else class="grid size-8 shrink-0 place-items-center">
      <component :is="icon" class="size-5" aria-hidden="true" />
    </span>
    <span class="min-w-0 flex-1">
      <span class="block break-words"
        ><strong v-if="notification.actor" class="font-semibold">{{
          notification.actor.nickname
        }}</strong
        >{{ sentence }}</span
      >
      <span class="mt-0.5 block text-xs text-text-muted" :title="timeTitle" data-role="time">{{
        time
      }}</span>
    </span>
    <span
      v-if="!notification.read"
      data-testid="unread-dot"
      class="mt-1.5 size-2 shrink-0 rounded-full bg-way"
    >
      <span class="sr-only">안 읽음</span>
    </span>
  </button>
</template>
