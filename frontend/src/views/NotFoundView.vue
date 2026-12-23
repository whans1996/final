<script setup>
// 404 (F-00). UX-18 시안 lost: 가방을 멘 캐릭터가 길을 잃고 두리번거린다 + 제목 + 한 줄 + 돌아가는 버튼 하나.
// 그림은 장식(WayBuddy가 aria-hidden)이고 읽을 글은 제목과 한 줄이 말한다.
import BaseButton from '@/components/common/BaseButton.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
</script>

<template>
  <section
    class="flex min-h-[60dvh] flex-col items-center justify-center gap-5 py-14 text-center"
    data-view="not-found"
  >
    <WayBuddy :size="190" pose="tilt" mood="worry" prop="bag" />
    <h1 class="m-0 text-xl leading-tight font-black tracking-[-0.03em]">길을 잃었어요</h1>
    <p class="m-0 text-base break-keep">주소가 바뀌었거나 없어진 화면이에요.</p>
    <BaseButton to="/" class="min-h-14 px-7 text-lg" data-action="go-home">
      {{ auth.isLoggedIn ? '내 길로 돌아가기' : '처음으로' }}
    </BaseButton>
  </section>
</template>
