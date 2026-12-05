// 랜딩 스크롤 연출 (U-1d). 연출은 얹는 것이라 꺼지거나 GSAP를 못 받아도 글·버튼·샘플은 LP-1과 같다.
// - 랜딩은 진입 청크에 정적으로 묶여 있어 GSAP는 마운트 뒤 동적 import로만 받는다 (AC1).
// - 대상: rootRef 안의 [data-highlight](형광펜, AC2. 글자색도 함께 on-highlight로, UV-1)·[data-reveal](절, AC3·AC4)·[data-reveal-item](차례 등장).
// - active: 형광펜을 칠하지 않은 채 시작할지. 꺼짐(AC7)·로드 실패(AC8)면 false라 처음부터 칠해진다.
// - 만든 트윈·ScrollTrigger는 gsap.context 하나에 모아 꺼질 때·언마운트 때 revert한다 (AC7·AC9).
import { onBeforeUnmount, onMounted, readonly, ref, unref, watch } from 'vue'

export async function loadGsap() {
  const [gsapModule, triggerModule] = await Promise.all([
    import('gsap'),
    import('gsap/ScrollTrigger'),
  ])
  return {
    gsap: gsapModule.gsap ?? gsapModule.default,
    ScrollTrigger: triggerModule.ScrollTrigger ?? triggerModule.default,
  }
}

const HIDDEN = { opacity: 0, y: 24 }
const SHOWN = { opacity: 1, y: 0 }

/**
 * @param {import('vue').Ref<HTMLElement|null>} rootRef
 * @param {{ enabled: import('vue').Ref<boolean>, load?: typeof loadGsap }} options
 */
export function useLandingMotion(rootRef, { enabled, load = loadGsap }) {
  const active = ref(Boolean(unref(enabled)))
  let lib = null // { gsap, ScrollTrigger } — 연출이 만들어진 동안만
  let ctx = null
  let generation = 0 // 꺼짐·언마운트마다 올려 늦게 끝난 import를 버린다
  let mounted = false
  const hidden = new Map() // 숨긴 절·떠오르는 중인 절 → { targets, trigger, tween }
  const revealed = new WeakSet() // GSAP를 받기 전에 바로 보이게 한 절 (받은 뒤에도 숨기지 않는다)

  const within = (selector) => [...(rootRef.value?.querySelectorAll(selector) ?? [])]
  const belowFold = (el) => el.getBoundingClientRect().top >= window.innerHeight

  function build() {
    const { gsap, ScrollTrigger } = lib
    ctx = gsap.context(() => {
      const highlights = within('[data-highlight]')
      if (highlights.length) {
        // 칠하기 전 글자는 상속색(다크 = 밝은 잉크)이고, 칠하면서 형광펜 위 글자색으로 옮긴다 (UV-1 AC6).
        // 처음부터 on-highlight면 다크에서 GSAP를 받을 때까지 #111 바탕에 #111 글자라 보이지 않는다
        const onHighlight = getComputedStyle(document.documentElement)
          .getPropertyValue('--vn-on-highlight')
          .trim()
        gsap.fromTo(
          highlights,
          { backgroundSize: '0% 100%' },
          {
            backgroundSize: '100% 100%',
            ...(onHighlight && { color: onHighlight }),
            duration: 0.8,
            delay: 0.3,
            ease: 'power2.out',
          },
        )
      }
      for (const section of within('[data-reveal]')) {
        if (revealed.has(section) || !belowFold(section)) continue
        const targets = [section, ...section.querySelectorAll('[data-reveal-item]')]
        gsap.set(targets, HIDDEN)
        const entry = { targets, trigger: null, tween: null }
        // 다 떠오를 때까지 hidden에 둔다: 떠오르는 중에 포커스가 들어와도 바로 다 보이게 (AC5)
        entry.trigger = ScrollTrigger.create({
          trigger: section,
          start: 'top 85%',
          once: true,
          onEnter: () => {
            entry.tween = gsap.to(targets, {
              ...SHOWN,
              duration: 0.6,
              ease: 'power2.out',
              stagger: targets.length > 1 ? 0.12 : 0,
              onComplete: () => hidden.delete(section),
            })
          },
        })
        hidden.set(section, entry)
      }
    }, rootRef.value)
  }

  // 절(또는 절을 담은 요소·절 안의 요소)을 기다리지 않고 바로 다 보인다 (AC5)
  function revealNow(el) {
    if (!el) return
    const sections = new Set(el.querySelectorAll?.('[data-reveal]') ?? [])
    const own = el.closest?.('[data-reveal]')
    if (own) sections.add(own)
    for (const section of sections) {
      revealed.add(section)
      const entry = hidden.get(section)
      if (!entry) continue
      hidden.delete(section)
      entry.trigger.kill()
      entry.tween?.kill()
      lib?.gsap.set(entry.targets, SHOWN)
    }
  }

  const onFocusIn = (event) => revealNow(event.target)

  function refresh() {
    lib?.ScrollTrigger.refresh()
  }

  async function start() {
    const token = ++generation
    active.value = true
    rootRef.value?.addEventListener('focusin', onFocusIn)
    try {
      const loaded = await load()
      if (token !== generation || !mounted) return
      loaded.gsap.registerPlugin(loaded.ScrollTrigger)
      lib = loaded
      build()
    } catch {
      // 청크를 못 받으면 연출 없이 최종 모습으로 둔다. ui-check가 콘솔 에러로 세므로 남기지 않는다 (AC8)
      if (token === generation) stop()
    }
  }

  function stop() {
    generation++
    active.value = false
    rootRef.value?.removeEventListener('focusin', onFocusIn)
    ctx?.revert()
    ctx = null
    lib = null
    hidden.clear()
  }

  onMounted(() => {
    mounted = true
    if (unref(enabled)) start()
  })
  watch(
    () => unref(enabled),
    (on) => {
      if (!mounted) return
      if (on) start()
      else stop()
    },
  )
  onBeforeUnmount(() => {
    mounted = false
    stop()
  })

  return { active: readonly(active), revealNow, refresh }
}
