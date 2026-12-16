<script setup>
// 설정 화면 "알림" 절 (WP-13b AC5, API는 WP-3 AC27·AC28). 스위치는 바로 반영하고 요청하며, 응답의 전체 목록으로 다시 그린다
// 단, 이 요청보다 뒤에 보낸 요청이 있는 종류는 화면 값을 지킨다 (응답이 늦거나 순서가 바뀌어도 옛 값으로 덮지 않게, #408).
// 실패하면 그 스위치만 되돌린다. 종류 라벨은 B가 정한다. A 종류(NT-2)는 A가 종류를 더하는 PR에서 여기 한 줄 (그전에는 "기타 알림").
// 알림 종 드롭다운의 "알림 설정" 링크가 #notifications로 온다 (AC16).
import { onMounted, ref } from 'vue'
import RowList from '@/components/common/RowList.vue'
import { fetchNotificationSettings, updateNotificationSetting } from '@/api/users'
import { errorMessage } from '@/api/http'

const LABELS = {
  COMMENT: '내 글에 댓글',
  REPLY: '내 댓글에 답글',
  FOLLOW: '새 팔로워',
  CHALLENGE_COMPLETE: '챌린지 달성',
  PEER_QUESTION: '팀원이 보낸 질문', // A WP-10 P13
  PEER_ANSWER: '내 질문에 온 답', // A WP-10 P13
  ANALYSIS_DONE: '분석 완료', // A NT-2
  ANALYSIS_FAILED: '분석 실패', // A NT-2
  REVIEW_DUE: '오늘 복습할 카드', // A NT-2 U4
  WEEKLY_SUMMARY: '주간 학습 요약', // A NT-2 P8
  TEAM_ANALYSIS_SHARED: '팀 분석 공유', // A NT-2
  TEAM_CHALLENGE_CREATED: '새 팀 목표', // A NT-2
  TEAM_MEMBER_JOINED: '새 팀원', // A NT-2
  TEAM_MEMBER_REMOVED: '팀에서 내보냄', // A NT-2
  TEAM_OWNER_CHANGED: '팀장 넘김', // A NT-2
}
const labelOf = (type) => LABELS[type] ?? '기타 알림'

const settings = ref([])
const loading = ref(true)
const loadError = ref('')
const saveError = ref('')
const pendingTypes = ref(new Set())
// 요청 순번과 종류마다 마지막으로 보낸 요청의 순번 (#408)
let requestSeq = 0
const lastSeqOf = new Map()

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    settings.value = (await fetchNotificationSettings()).settings
  } catch (e) {
    loadError.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}

onMounted(load)

function setEnabled(type, enabled) {
  settings.value = settings.value.map((s) => (s.type === type ? { ...s, enabled } : s))
}

function setPending(type, on) {
  const next = new Set(pendingTypes.value)
  if (on) next.add(type)
  else next.delete(type)
  pendingTypes.value = next
}

async function onToggle(type, enabled) {
  if (pendingTypes.value.has(type)) return
  saveError.value = ''
  setEnabled(type, enabled)
  setPending(type, true)
  const seq = ++requestSeq
  lastSeqOf.set(type, seq)
  try {
    const saved = (await updateNotificationSetting(type, enabled)).settings
    // 이 요청 뒤에 보낸 요청이 있는 종류는 이 응답에 반영되지 않았을 수 있으니 화면 값을 지킨다 (#408)
    const shown = new Map(settings.value.map((s) => [s.type, s.enabled]))
    settings.value = saved.map((s) =>
      (lastSeqOf.get(s.type) ?? 0) > seq && shown.has(s.type)
        ? { ...s, enabled: shown.get(s.type) }
        : s,
    )
  } catch (e) {
    setEnabled(type, !enabled)
    saveError.value = `${labelOf(type)} 설정을 바꾸지 못했어요. ${errorMessage(e)}`
  } finally {
    setPending(type, false)
  }
}
</script>

<template>
  <section
    id="notifications"
    class="flex scroll-mt-20 flex-col gap-[18px] rounded-md border border-border bg-surface px-5 py-6 shadow-1 sm:px-8 sm:py-7"
    data-section="notifications"
    aria-labelledby="settings-notifications-title"
  >
    <h2 id="settings-notifications-title" class="m-0 text-lg">알림</h2>
    <p class="m-0 text-sm text-text-muted">
      끈 종류의 알림은 그 뒤로 오지 않아요. 다시 켜면 그때부터 와요.
    </p>
    <p v-if="saveError" class="m-0 text-danger" role="alert" data-error="notification-setting">
      {{ saveError }}
    </p>
    <!-- NU-1h AC-H3 시안: 640 이상 2열 스위치 행 (RowList의 목록 ul에 격자를 단다) -->
    <RowList
      class="sm:grid sm:grid-cols-2 sm:gap-2"
      :loading="loading"
      :error="loadError"
      @retry="load"
    >
      <li
        v-for="setting in settings"
        :key="setting.type"
        class="mb-2 flex min-h-[52px] items-center justify-between gap-3 rounded-sm border border-border bg-surface px-3.5 py-1 sm:mb-0"
        :data-setting="setting.type"
      >
        <label
          :for="`notification-setting-${setting.type}`"
          class="flex-1 cursor-pointer text-sm"
          >{{ labelOf(setting.type) }}</label
        >
        <input
          :id="`notification-setting-${setting.type}`"
          type="checkbox"
          role="switch"
          class="relative m-0 h-7 w-12 shrink-0 cursor-pointer appearance-none rounded-full border-[1.5px] border-border-input bg-surface-2 after:absolute after:top-[3px] after:left-[3px] after:size-[19px] after:rounded-full after:bg-text-muted after:content-[''] checked:border-evidence checked:bg-evidence checked:after:translate-x-5 checked:after:bg-on-solid focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:cursor-wait disabled:opacity-60"
          :checked="setting.enabled"
          :aria-checked="setting.enabled ? 'true' : 'false'"
          :disabled="pendingTypes.has(setting.type)"
          @change="onToggle(setting.type, $event.target.checked)"
        />
      </li>
    </RowList>
  </section>
</template>
