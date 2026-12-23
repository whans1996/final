import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import {
  cancelLevel,
  fetchExplanations,
  fetchLevels,
  reportExplanation,
  requestLevel,
  saveExplanationNote,
} from '@/api/analysisExplanations'
import { errorCode, errorMessage } from '@/api/http'
import { findParagraph, replaceParagraph } from '@/utils/explanationParagraphs'

/**
 * 분석 상세의 수준 전환 (WP-6 F3, AC13·AC14). 분석 하나의 수준 3개 상태와 수준별 설명을 캐시한다.
 * 진행 중인 수준이 있으면 3초마다 상태를 다시 읽고, 보고 있는 수준이 진행 중이면 그 설명도 다시 읽어 만든 단위가 바로 보이게 한다.
 * 진행 중이던 수준이 DONE이 되면 justMade로 알린다 ("방금 만듦"). 화면을 떠나면 leave()로 멈추고 늦은 응답은 버린다.
 * PR②: 원래 수준 설명도 읽어 문단마다 고친 글·메모(I3)·내 신고(C5)를 갖고, 고치기·신고 결과로 캐시의 그 문단을 바꾼다.
 * 설명 조회가 실패하면 그 수준을 error로 두어 화면이 "다시 시도"를 보이게 한다 (#379).
 *
 * 순번 가드(generation)와 setTimeout 폴링을 useLatestRequest·usePolling 대신 직접 쓴다 (frontend/CLAUDE.md의 예외):
 * 두 컴포저블은 컴포넌트 수명(onBeforeUnmount)에 묶이는데, 이 store는 개요·파일·흐름 탭과 LevelSwitcher가 함께 쓰고
 * 분석 상세가 open()·leave()로 수명을 정한다. 요청·취소·폴링·설명 읽기가 모두 같은 generation을 본다.
 */
export const POLL_INTERVAL_MS = 3000
const IN_PROGRESS = ['PENDING', 'RUNNING']

export function isInProgressLevel(entry) {
  return IN_PROGRESS.includes(entry?.status)
}

/** 볼 수 있는 수준: 원래 수준, 만든 수준, 만드는 중인 수준, 만든 단위가 있는 실패·취소 수준. */
export function isViewableLevel(entry) {
  if (!entry) return false
  if (['ORIGINAL', 'DONE', ...IN_PROGRESS].includes(entry.status)) return true
  return entry.doneUnits > 0
}

export const useAnalysisExplanationsStore = defineStore('analysisExplanations', () => {
  const analysisId = ref(null)
  const levels = ref(null)
  const explanations = ref({})
  const current = ref(null)
  const justMade = ref(null)
  const loadError = ref('')
  const actionError = ref('')
  const busy = ref(false)
  // 수준 → 설명 조회 실패 메시지 (#379)
  const explainErrors = ref({})
  // 주인(고치기·메모)·로그인 회원(틀렸어요)인지. open()에서 상세 화면이 알려 준다
  const owner = ref(false)
  const member = ref(false)
  let generation = 0
  let timer = null
  let active = false

  const originalLevel = computed(() => levels.value?.originalLevel ?? null)
  const running = computed(() => levels.value?.levels.find(isInProgressLevel) ?? null)
  // 지금 원래가 아닌 수준을 보고 있으면 그 수준, 아니면 null
  const viewing = computed(() => {
    const level = current.value
    return level && originalLevel.value && level !== originalLevel.value ? level : null
  })
  // 화면에 보이는 수준 (원래 수준 포함)
  const shownLevel = computed(() => viewing.value ?? originalLevel.value)

  function entry(level) {
    return levels.value?.levels.find((l) => l.level === level) ?? null
  }

  function stopTimer() {
    clearTimeout(timer)
    timer = null
  }

  /** 분석 상세(DONE)에 들어오면 부른다. 다른 분석이면 캐시를 비운다. */
  async function open(id, { mine = false, loggedIn = false } = {}) {
    owner.value = mine
    member.value = loggedIn
    if (analysisId.value !== id) {
      stopTimer()
      generation += 1
      analysisId.value = id
      levels.value = null
      explanations.value = {}
      justMade.value = null
      loadError.value = ''
      actionError.value = ''
      explainErrors.value = {}
    }
    active = true
    await refreshLevels()
  }

  /** 화면을 떠나면 폴링을 멈추고 늦은 응답을 버린다. */
  function leave() {
    active = false
    stopTimer()
    generation += 1
    analysisId.value = null
    current.value = null
  }

  /**
   * 설명 단위 하나를 지금 수준으로 어떻게 보일지. state: original(원래 글) · level(item이 그 수준 글) ·
   * pending(아직 없고 만드는 중이거나 불러오는 중이라 원래 글을 흐리게) · missing(만든 수준에 빠짐, AC14) ·
   * error(그 수준 설명을 불러오지 못함, #379. 원래 글을 흐리지 않고 보인다).
   */
  function unitView(id, pick) {
    if (id !== analysisId.value || !viewing.value) return { state: 'original', item: null }
    const data = explanations.value[viewing.value]
    const item = data ? (pick(data) ?? null) : null
    if (item) return { state: 'level', item }
    if (!data && explainErrors.value[viewing.value]) return { state: 'error', item: null }
    const pending = !data || isInProgressLevel(entry(viewing.value))
    return { state: pending ? 'pending' : 'missing', item: null }
  }

  function overviewView(id) {
    return unitView(id, (data) => (data.overview?.summary ? data.overview : null))
  }

  function fileView(id, fileId) {
    return unitView(id, (data) => data.files.find((f) => f.fileId === fileId))
  }

  function flowView(id, flowId) {
    return unitView(id, (data) => data.flows.find((f) => f.flowId === flowId))
  }

  function schedule() {
    stopTimer()
    if (active && running.value) timer = setTimeout(tick, POLL_INTERVAL_MS)
  }

  async function refreshLevels() {
    const gen = generation
    const id = analysisId.value
    try {
      const result = await fetchLevels(id)
      if (gen !== generation) return
      const finished = []
      for (const next of result.levels) {
        if (!isInProgressLevel(entry(next.level)) || isInProgressLevel(next)) continue
        finished.push(next.level)
        if (next.status === 'DONE') justMade.value = next.level
      }
      levels.value = result
      loadError.value = ''
      // 만드는 중에 읽어 둔 설명은 일부뿐이다. 작업이 끝나면 버리고, 지금 보는 수준이면 다시 읽는다
      if (finished.length) {
        const rest = { ...explanations.value }
        finished.forEach((level) => delete rest[level])
        explanations.value = rest
        if (finished.includes(current.value) && current.value !== originalLevel.value) {
          await loadExplanations(current.value)
        }
      }
    } catch (error) {
      if (gen === generation) loadError.value = errorMessage(error)
    }
    if (gen === generation) schedule()
  }

  async function tick() {
    timer = null
    const level = current.value
    const watching = level && level !== originalLevel.value && isInProgressLevel(entry(level))
    await refreshLevels()
    // 끝났으면 refreshLevels가 이미 다시 읽었다
    if (watching && isInProgressLevel(entry(level))) await loadExplanations(level, { force: true })
  }

  async function loadExplanations(level, { force = false } = {}) {
    if (!level || (!force && explanations.value[level])) return
    const gen = generation
    try {
      const result = await fetchExplanations(analysisId.value, level)
      if (gen !== generation) return
      explanations.value = { ...explanations.value, [level]: result }
      if (explainErrors.value[level]) {
        const rest = { ...explainErrors.value }
        delete rest[level]
        explainErrors.value = rest
      }
    } catch (error) {
      if (gen !== generation) return
      loadError.value = errorMessage(error)
      explainErrors.value = { ...explainErrors.value, [level]: errorMessage(error) }
    }
  }

  /** 지금 보는 수준. 그 수준의 설명(원래 수준이면 고친 글·메모·신고가 붙은 원래 설명)을 불러온다. */
  function setCurrent(level) {
    current.value = level
    if (level) loadExplanations(level)
  }

  /** 불러오지 못한 수준 설명을 다시 읽는다 (#379). */
  function retryExplanations(level) {
    return loadExplanations(level, { force: true })
  }

  /**
   * 원래 수준에 문단이 새로 생겼을 때(요청한 파일 설명·실행 흐름이 끝남) 원래 수준 설명을 다시 읽어
   * 새 문단에도 고치기·신고가 붙게 한다 (PR② Codex). 아직 읽지 않았으면 다음 setCurrent가 읽는다.
   * 수준 목록도 다시 읽는다: 다 만든 수준에 단위가 늘어 "마저 만들기"가 생길 수 있다 (#465, PR #469 Codex).
   */
  function refreshOriginal(id) {
    if (id !== analysisId.value) return Promise.resolve()
    const tasks = [refreshLevels()]
    const level = originalLevel.value
    if (level && (explanations.value[level] || current.value === level)) {
      tasks.push(loadExplanations(level, { force: true }))
    }
    return Promise.all(tasks).then(() => undefined)
  }

  /** 지금 보이는 수준의 문단 { text, edited, aiText, memo, myReport }. 아직 없으면 null. */
  function paragraph(id, target) {
    if (id !== analysisId.value || !shownLevel.value) return null
    return findParagraph(explanations.value[shownLevel.value], target)
  }

  function patchParagraph(level, target, value) {
    const data = explanations.value[level]
    if (data) {
      explanations.value = { ...explanations.value, [level]: replaceParagraph(data, target, value) }
    }
  }

  /**
   * 주인이 지금 보이는 수준의 문단을 고치거나 메모를 단다 (I3 AC21~AC23). text·memo가 null이면 지운다.
   * 실패하면 오류를 던진다 (문단 컴포넌트가 그 자리에 보인다).
   */
  async function saveNote(target, { text = null, memo = null }) {
    const gen = generation
    const level = shownLevel.value
    const id = analysisId.value
    // 둘 다 null이면 서버가 행을 지우고 AI 원문 문단을 돌려준다 (AC23)
    const saved = await saveExplanationNote(id, { level, ...target, text, memo })
    if (gen === generation) patchParagraph(level, target, saved)
    return saved
  }

  /** 지금 보이는 수준의 문단에 "틀렸어요"를 남긴다 (C5 AC18). */
  async function report(target, reason) {
    const gen = generation
    const level = shownLevel.value
    const result = await reportExplanation(analysisId.value, { level, ...target, reason })
    if (gen === generation) {
      const before = findParagraph(explanations.value[level], target)
      if (before) patchParagraph(level, target, { ...before, myReport: result.reason })
    }
    return result.reason
  }

  function replaceEntry(run) {
    if (!levels.value) return
    levels.value = {
      ...levels.value,
      levels: levels.value.levels.map((l) => (l.level === run.level ? run : l)),
    }
  }

  /**
   * 다른 수준 설명을 요청한다 (AC13). focusFileId가 설명 없는 파일이라 400이면 focus 없이 한 번 더 요청한다.
   * @returns {Promise<boolean>} 접수됐으면 true
   */
  async function request(level, { focusFileId = null } = {}) {
    const gen = generation
    const id = analysisId.value
    busy.value = true
    actionError.value = ''
    try {
      let run
      try {
        run = await requestLevel(id, level, { focusFileId })
      } catch (error) {
        // 그사이 다른 분석으로 옮겼거나 떠났으면 다시 요청하지 않는다 (사용자가 고르지 않은 분석의 한도를 쓰지 않게)
        if (focusFileId == null || errorCode(error) !== 'COMMON_400' || gen !== generation) {
          throw error
        }
        run = await requestLevel(id, level)
      }
      if (gen !== generation) return false
      replaceEntry(run)
      if (justMade.value === level) justMade.value = null
      await loadExplanations(level, { force: true })
      schedule()
      return true
    } catch (error) {
      if (gen !== generation) return false
      actionError.value = errorMessage(error)
      await refreshLevels()
      return false
    } finally {
      busy.value = false
    }
  }

  /** 진행 중인 수준 작업을 취소한다 (AC8). */
  async function cancel(level) {
    const gen = generation
    busy.value = true
    actionError.value = ''
    try {
      await cancelLevel(analysisId.value, level)
    } catch (error) {
      if (gen === generation) actionError.value = errorMessage(error)
    } finally {
      busy.value = false
    }
    if (gen === generation) await refreshLevels()
  }

  return {
    analysisId,
    levels,
    explanations,
    explainErrors,
    owner,
    member,
    shownLevel,
    retryExplanations,
    refreshOriginal,
    paragraph,
    saveNote,
    report,
    current,
    justMade,
    loadError,
    actionError,
    busy,
    originalLevel,
    running,
    viewing,
    entry,
    overviewView,
    fileView,
    flowView,
    open,
    leave,
    refreshLevels,
    loadExplanations,
    setCurrent,
    request,
    cancel,
  }
})
