<script setup>
// 비밀 링크 관리 (WP-1 AC20, P11·R3). 주인이 DONE 분석의 비밀 링크를 기간(1·7·30일)을 골라 만들고, 만든 링크는 한 번만
// 보여 준다(서버는 토큰 해시만 저장해 다시 줄 수 없다). 목록에서 링크별 만료일·상태를 보고 활성 링크를 취소한다.
// 활성 링크 수가 바뀔 때마다 change(n)를 보내 관리 패널의 "공유 범위"가 따라간다.
import { formatDateTime } from '@/utils/dateFormat'
import { computed, onMounted, ref } from 'vue'
import { createShareLink, fetchShareLinks, revokeShareLink } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'

const DAYS = [1, 7, 30]
const STATUS = {
  ACTIVE: { label: '열림', tone: 'success' },
  EXPIRED: { label: '만료', tone: 'neutral' },
  REVOKED: { label: '취소함', tone: 'neutral' },
}

const props = defineProps({
  analysisId: { type: Number, required: true },
})

const emit = defineEmits(['change'])

const links = ref([])
const loading = ref(true)
const loadError = ref('')

const days = ref(7)
const creating = ref(false)
const createError = ref('')
const created = ref(null)
const copied = ref(false)

const revoking = ref(null)
const revokeError = ref('')

const activeCount = computed(() => links.value.filter((l) => l.status === 'ACTIVE').length)
const createdUrl = computed(() =>
  created.value ? `${window.location.origin}/shared#${created.value.token}` : '',
)

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    links.value = await fetchShareLinks(props.analysisId)
    emit('change', activeCount.value)
  } catch (error) {
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
  }
}

async function create() {
  creating.value = true
  createError.value = ''
  copied.value = false
  try {
    created.value = await createShareLink(props.analysisId, days.value)
    await load()
  } catch (error) {
    createError.value = errorMessage(error)
  } finally {
    creating.value = false
  }
}

async function copy(event) {
  try {
    await navigator.clipboard.writeText(createdUrl.value)
    copied.value = true
  } catch {
    // 클립보드를 못 쓰는 환경(보안 연결 아님 등): 주소를 선택해 두어 직접 복사하게 한다
    event?.target?.closest('[data-section="created-link"]')?.querySelector('input')?.select()
  }
}

function closeCreated() {
  created.value = null
  copied.value = false
}

async function revoke(link) {
  revoking.value = link.id
  revokeError.value = ''
  try {
    await revokeShareLink(props.analysisId, link.id)
    await load()
  } catch (error) {
    revokeError.value = errorMessage(error)
  } finally {
    revoking.value = null
  }
}

onMounted(load)
</script>

<template>
  <div class="flex flex-col gap-2 text-sm" data-section="share-links">
    <p class="m-0 font-semibold">비밀 링크</p>
    <p class="m-0 text-text-muted">
      링크를 가진 사람만 이 분석을 봐요. 비공개여도 열리고, 보이는 범위는 공개했을 때와 같아요.
    </p>

    <div class="flex flex-wrap items-center gap-2">
      <label class="inline-flex items-center gap-1">
        <span>기간</span>
        <select
          v-model.number="days"
          data-field="share-days"
          class="rounded-sm border-2 border-border-input bg-bg min-h-11 px-3 text-text"
        >
          <option v-for="d in DAYS" :key="d" :value="d">{{ d }}일</option>
        </select>
      </label>
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="create-share-link"
        :loading="creating"
        @click="create"
      >
        비밀 링크 만들기
      </BaseButton>
    </div>
    <p v-if="createError" class="m-0 text-danger" role="alert" data-error="create-share-link">
      {{ createError }}
    </p>

    <div
      v-if="created"
      class="flex flex-col gap-2 rounded-sm bg-way-soft p-4"
      data-section="created-link"
    >
      <p class="m-0 font-semibold">링크를 만들었어요. 창을 닫으면 다시 볼 수 없어요.</p>
      <div class="flex flex-wrap items-center gap-2">
        <input
          :value="createdUrl"
          readonly
          aria-label="비밀 링크 주소"
          data-field="created-link"
          class="box-border min-w-0 flex-1 rounded-sm border-2 border-border-input bg-bg px-3 py-2.5 text-text"
          @focus="$event.target.select()"
        />
        <BaseButton size="sm" data-action="copy-share-link" @click="copy">
          {{ copied ? '복사했어요' : '복사' }}
        </BaseButton>
        <BaseButton variant="ghost" size="sm" data-action="close-created" @click="closeCreated">
          닫기
        </BaseButton>
      </div>
      <p class="m-0 text-text-muted">{{ formatDateTime(created.expiresAt) }}까지 열려요.</p>
    </div>

    <p v-if="loading" class="m-0 text-text-muted" role="status">링크 목록을 불러오는 중…</p>
    <div v-else-if="loadError" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert" data-error="share-links">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-share-links" @click="load">
        다시 시도
      </BaseButton>
    </div>
    <ul v-else-if="links.length" class="m-0 flex list-none flex-col gap-1 p-0">
      <li
        v-for="link in links"
        :key="link.id"
        class="flex flex-wrap items-center gap-2 border-t-2 border-border py-1.5 first:border-t-0"
        :data-share-link="link.id"
      >
        <BaseBadge :tone="STATUS[link.status].tone" :data-status="link.status">
          {{ STATUS[link.status].label }}
        </BaseBadge>
        <span class="text-text-muted">{{ formatDateTime(link.createdAt) }} 만듦</span>
        <span>{{ formatDateTime(link.expiresAt) }}까지</span>
        <BaseButton
          v-if="link.status === 'ACTIVE'"
          variant="ghost"
          size="sm"
          class="ms-auto"
          data-action="revoke-share-link"
          :loading="revoking === link.id"
          @click="revoke(link)"
        >
          취소
        </BaseButton>
      </li>
    </ul>
    <p v-else class="m-0 text-text-muted" data-message="no-share-links">만든 링크가 없어요.</p>
    <p v-if="revokeError" class="m-0 text-danger" role="alert" data-error="revoke-share-link">
      {{ revokeError }}
    </p>
  </div>
</template>
