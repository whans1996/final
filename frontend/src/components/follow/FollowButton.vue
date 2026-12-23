<script setup>
// 팔로우·팔로우 취소 버튼 (UX-17 AC38). 프로필·팔로우 목록·사람 찾기가 함께 쓴다. 요청은 쓰는 쪽이 한다.
// 글자는 늘 누르면 일어나는 일이다: 전에는 "팔로잉"이라 마우스를 올려야 "언팔로우"가 나와, 터치 화면에서는 취소하는 법이 보이지 않았다.
import { computed } from 'vue'
import { UserMinus, UserPlus } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  following: { type: Boolean, default: false },
  /** 목록처럼 버튼이 여럿일 때 화면 낭독기가 누구인지 읽게 한다 */
  nickname: { type: String, default: '' },
  pending: { type: Boolean, default: false },
  /** 화면의 주 버튼(주황)으로 보일지. 목록 행처럼 반복되면 false */
  primary: { type: Boolean, default: false },
})
defineEmits(['click'])

const label = computed(() => (props.following ? '팔로우 취소' : '팔로우'))
</script>

<template>
  <BaseButton
    size="sm"
    :variant="primary && !following ? 'primary' : 'secondary'"
    class="shrink-0 whitespace-nowrap text-base!"
    :class="{ 'hover:text-danger': following }"
    :disabled="pending"
    :aria-label="nickname ? `${nickname}님 ${label}` : undefined"
    data-action="toggle-follow"
    @click="$emit('click')"
  >
    <component :is="following ? UserMinus : UserPlus" class="size-4" aria-hidden="true" />
    {{ label }}
  </BaseButton>
</template>
