import { getCurrentInstance, inject, onBeforeUnmount, unref, watch } from 'vue'

/** 숨겨 두는 탭 패널(TabActiveScope)이 주는 "지금 보이는가" ref. 거짓이면 문서가 숨겨진 것처럼 멈춘다 (UC-5 D4) */
export const TAB_ACTIVE = Symbol('tabActive')

/** 다시 물어도 같은 답이 올 실패 (지운 분석의 404 등). 408·429는 잠시 뒤 풀린다 */
function isPermanent(error) {
  const status = error?.response?.status
  return status >= 400 && status < 500 && status !== 408 && status !== 429
}

/**
 * `task`를 바로 1회 실행하고, 끝날 때마다 `interval` 뒤에 다시 실행한다 (응답이 늦어도 요청이 겹치지 않는다).
 * `task`가 false를 돌려주면 멈추고, 화면을 떠나면(unmount) 자동으로 멈춘다 (frontend/CLAUDE.md).
 *
 * `task`는 `isCurrent()`를 인자로 받는다. 기다리는 동안 stop·start가 다시 불렸으면 false이므로,
 * 늦게 도착한 이전 폴링의 응답을 화면에 반영하지 않을 때 쓴다.
 *
 * 탭이 숨겨지면 다음 실행을 하지 않고, 다시 보이면 즉시 1회 실행한 뒤 원래 간격으로 이어 간다 (WP-4 AC12, N17).
 * `interval`도 함수면 매번 다음 간격을 그 값으로 정한다 (UC-5 D5: 실패하면 늦추기).
 * `hiddenInterval`(ms, 또는 그 값을 돌려주는 함수)을 주면 숨겨진 동안 그 간격으로 돈다. 함수가 0·null이면 멈춘다.
 * 숨겨 둔 탭 패널(TabActiveScope) 안이면 패널이 숨겨진 동안 멈추고, 다시 보이면 즉시 1회 실행한 뒤 이어 간다 (UC-5 D4).
 *
 * 조회 실패는 `task`가 그대로 던지면 여기서 다룬다 (강사 리뷰 14): `maxFailures`번 이어서 실패할 때까지 같은 간격으로 다시 보고,
 * 다시 물어도 같은 답이 올 실패(404 등)면 바로 멈춘다. 실패마다 `onError(error, { stopped })`를 부르므로 화면은
 * "멈췄을 때 무엇을 보일지"만 정한다. 멈췄으면 문구와 다시 확인할 버튼(`start()`)을 꼭 보인다. 성공하거나 `start()`하면 처음부터 센다.
 */
export function usePolling(
  task,
  { interval = 2000, hiddenInterval = null, maxFailures = 5, onError = null } = {},
) {
  let generation = 0
  let timer = null
  // 숨김 탭이라 멈춘 세대. 다시 보이면 이 세대로 이어 간다
  let pausedGeneration = null
  // unmount 뒤에 늦게 끝난 요청이 start()를 불러도 다시 돌지 않게 한다
  let disposed = false
  // 이어서 실패한 횟수
  let failures = 0

  const tabActive = getCurrentInstance() ? inject(TAB_ACTIVE, null) : null
  const tabHidden = () => tabActive != null && !unref(tabActive)
  const isHidden = () =>
    tabHidden() || (typeof document !== 'undefined' && document.visibilityState === 'hidden')
  // 숨긴 탭 패널은 간격 없이 멈춘다 (hiddenInterval은 문서가 숨겨졌을 때의 규칙)
  const hiddenDelay = () =>
    tabHidden() ? 0 : typeof hiddenInterval === 'function' ? hiddenInterval() : hiddenInterval

  async function run(gen) {
    timer = null
    const isCurrent = () => gen === generation
    let keepGoing
    try {
      keepGoing = await task(isCurrent)
      if (isCurrent()) failures = 0
    } catch (error) {
      // 멈췄거나 화면을 떠난 뒤 늦게 온 실패
      if (!isCurrent()) return
      failures += 1
      keepGoing = failures < maxFailures && !isPermanent(error)
      onError?.(error, { stopped: !keepGoing })
    }
    if (isCurrent() && keepGoing !== false && !disposed) schedule(gen)
  }

  function schedule(gen) {
    if (isHidden()) {
      const delay = hiddenDelay()
      if (delay > 0) {
        timer = setTimeout(() => run(gen), delay)
      } else {
        pausedGeneration = gen
      }
      return
    }
    timer = setTimeout(() => run(gen), typeof interval === 'function' ? interval() : interval)
  }

  function onVisibilityChange() {
    if (disposed) return
    if (isHidden()) {
      // 보일 때 걸어 둔 간격 타이머가 숨긴 뒤 1회 더 돌지 않게 숨김 규칙으로 다시 건다 (리뷰 반영).
      // 실행 중(timer 없음)이면 끝날 때 schedule이 숨김 규칙을 따른다
      if (timer !== null) {
        clearTimeout(timer)
        timer = null
        schedule(generation)
      }
      return
    }
    const gen = generation
    // 호출한 화면이 같은 이벤트에서 start()로 직접 다시 시작했으면(예: NotificationBell) 세대가 바뀌어 두 번 부르지 않는다
    queueMicrotask(() => {
      if (disposed || gen !== generation || isHidden()) return
      if (pausedGeneration === gen) {
        pausedGeneration = null
        run(gen)
      } else if (timer !== null) {
        // 숨김 간격으로 기다리던 중이면 지금 1회 실행하고 원래 간격으로 돌아간다
        clearTimeout(timer)
        run(gen)
      }
    })
  }

  if (typeof document !== 'undefined') {
    document.addEventListener('visibilitychange', onVisibilityChange)
  }
  if (tabActive != null) watch(() => unref(tabActive), onVisibilityChange)

  function stop() {
    generation += 1
    pausedGeneration = null
    clearTimeout(timer)
    timer = null
  }

  /** `delay`(ms)를 주면 첫 실행도 그만큼 기다린다 (방금 받은 응답이 최신일 때). */
  function start({ delay = 0 } = {}) {
    stop()
    if (disposed) return
    failures = 0
    const gen = generation
    if (delay > 0) {
      timer = setTimeout(() => run(gen), delay)
    } else {
      run(gen)
    }
  }

  onBeforeUnmount(() => {
    disposed = true
    stop()
    if (typeof document !== 'undefined') {
      document.removeEventListener('visibilitychange', onVisibilityChange)
    }
  })

  return { start, stop }
}
