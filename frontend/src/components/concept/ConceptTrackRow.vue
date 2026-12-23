<script setup>
// 개념 카드 목록 위 트랙 줄 (UX-7 AC75). 트랙마다 "이름 · N장 · 내 진행 k/N"을 한 칸으로 보이고 누르면 트랙 화면으로 간다.
// 내 진행은 로그인했을 때만 보인다 (비로그인은 BE가 0을 주므로 "0/N"이 진행처럼 읽히지 않게 뺀다).
// 로그인 상태가 바뀌면 다시 불러 진행을 맞춘다. 트랙이 없으면 줄을 그리지 않고, 실패하면 한 줄 안내와 다시 시도.
import { ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchConceptTracks } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const tracks = ref([])
const loading = ref(true)
const loadError = ref('')
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchConceptTracks()
    if (!request.isCurrent()) return
    tracks.value = Array.isArray(result) ? result : []
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(() => auth.isLoggedIn, load, { immediate: true })
</script>

<template>
  <section
    v-if="loading || loadError || tracks.length"
    class="mt-6"
    aria-labelledby="concept-tracks-title"
    data-role="track-row"
  >
    <h2 id="concept-tracks-title" class="m-0 text-lg font-bold">순서대로 읽는 트랙</h2>
    <p v-if="loading" role="status" class="m-0 mt-2 text-sm text-text-muted">불러오는 중</p>
    <div v-else-if="loadError" role="alert" class="mt-2 flex flex-wrap items-center gap-3">
      <p class="m-0 text-sm text-danger">{{ loadError }}</p>
      <button
        type="button"
        class="min-h-11 rounded-sm border-2 border-border bg-bg px-4 py-2 text-[15px] font-semibold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-text"
        data-action="retry-tracks"
        @click="load"
      >
        다시 시도
      </button>
    </div>
    <ul
      v-else
      class="m-0 mt-3 flex list-none gap-2 relative overflow-x-auto p-0 [scrollbar-width:none] sm:grid sm:grid-cols-2 sm:gap-3 lg:grid-cols-3"
    >
      <li v-for="track in tracks" :key="track.key" class="w-60 shrink-0 sm:w-auto sm:min-w-0">
        <RouterLink
          :to="`/concepts/tracks/${track.key}`"
          class="grid h-full min-h-14 grid-cols-[minmax(0,1fr)_auto] items-center gap-x-3 gap-y-2 rounded-sm bg-surface-2 px-4 py-3 text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary hover:bg-primary-soft"
          :data-track="track.key"
        >
          <span class="min-w-0 font-bold break-keep">{{ track.name }}</span>
          <span class="shrink-0 text-end text-sm text-text-muted">
            <span class="font-num" :class="{ 'sr-only': auth.isLoggedIn }" data-field="card-count"
              >{{ track.cardCount }}장</span
            >
            <template v-if="auth.isLoggedIn">
              <span data-field="progress"
                ><span class="sr-only">내 진행 </span
                ><span class="font-num font-bold text-text"
                  >{{ track.readCount }}/{{ track.cardCount }}</span
                ></span
              >
            </template>
          </span>
          <!-- UX-18: 읽은 만큼 깔린 길 -->
          <span
            v-if="auth.isLoggedIn"
            class="col-span-2 h-2.5 overflow-hidden rounded-full bg-(--road-next)"
            aria-hidden="true"
            data-role="track-road"
            ><span
              class="block h-full rounded-full bg-way"
              :style="{
                width: `${track.cardCount ? (track.readCount / track.cardCount) * 100 : 0}%`,
              }"
          /></span>
        </RouterLink>
      </li>
    </ul>
  </section>
</template>
