import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { defineComponent, h, ref } from 'vue'
import { useLandingMotion } from '../useLandingMotion'

// GSAP 대역: 호출과 인자를 기록하고, set은 실제 GSAP처럼 inline 스타일을 쓴다 (숨김·보임 확인용)
function fakeGsap() {
  const contexts = []
  const triggers = []
  const tweens = []
  const apply = (targets, vars) => {
    for (const el of [targets].flat()) {
      if ('opacity' in vars) el.style.opacity = String(vars.opacity)
      if ('y' in vars) el.style.transform = `translate(0px, ${vars.y}px)`
      if ('backgroundSize' in vars) el.style.backgroundSize = vars.backgroundSize
    }
  }
  const gsap = {
    registerPlugin: vi.fn(),
    set: vi.fn(apply),
    to: vi.fn((targets, vars) => {
      apply(targets, vars) // 끝 모습을 바로 쓰고, 끝났다는 알림(onComplete)은 테스트가 부른다
      const tween = { targets, vars, kill: vi.fn() }
      tweens.push(tween)
      return tween
    }),
    fromTo: vi.fn((targets, from, to) => apply(targets, to)),
    context: vi.fn((fn) => {
      const ctx = { revert: vi.fn() }
      contexts.push(ctx)
      fn()
      return ctx
    }),
  }
  const ScrollTrigger = {
    create: vi.fn((vars) => {
      const trigger = { vars, kill: vi.fn() }
      triggers.push(trigger)
      return trigger
    }),
    refresh: vi.fn(),
  }
  return { gsap, ScrollTrigger, contexts, triggers, tweens }
}

function deferred() {
  let resolve
  let reject
  const promise = new Promise((res, rej) => {
    resolve = res
    reject = rej
  })
  return { promise, resolve, reject }
}

// 첫 화면 안: 히어로 형광펜·위쪽 절. 첫 화면 아래: 학습 흐름(차례 등장 3개)·마무리(버튼)
const Host = defineComponent({
  props: { enabled: { type: Object, required: true }, load: { type: Function, required: true } },
  setup(props, { expose }) {
    const root = ref(null)
    const motion = useLandingMotion(root, { enabled: props.enabled, load: props.load })
    expose(motion)
    return () =>
      h('div', { ref: root }, [
        h('h1', [h('span', { 'data-highlight': '' }, '내가 설명할 수 있게')]),
        h('section', { 'data-reveal': '', 'data-pos': 'above' }, '샘플 머리'),
        h('section', { 'data-reveal': '', 'data-pos': 'below', id: 'steps' }, [
          h('h2', '흐름'),
          h(
            'ol',
            [1, 2, 3].map((n) => h('li', { 'data-reveal-item': '', key: n }, `${n}단계`)),
          ),
        ]),
        h('section', { 'data-reveal': '', 'data-pos': 'below', id: 'closing' }, [
          h('button', { id: 'closing-button' }, '시작'),
        ]),
      ])
  },
})

function placeSections(wrapper) {
  for (const el of wrapper.element.querySelectorAll('[data-pos]')) {
    const top = el.dataset.pos === 'above' ? 100 : 2000
    el.getBoundingClientRect = () => ({ top, bottom: top + 300, left: 0, right: 0 })
  }
}

// 마운트 직후(import 전)에 위치를 정해 둔다. load는 마운트 뒤에 불리므로 그 전에 배치가 끝난다
async function mountHost({ enabled = true, load } = {}) {
  const fake = fakeGsap()
  const loader = load ?? vi.fn(() => Promise.resolve(fake))
  const enabledRef = ref(enabled)
  const wrapper = mount(Host, {
    props: { enabled: enabledRef, load: loader },
    attachTo: document.body,
  })
  placeSections(wrapper)
  await flushPromises()
  return { wrapper, fake, loader, enabledRef, motion: wrapper.vm }
}

const isHidden = (el) => el.style.opacity === '0'
const $ = (wrapper, sel) => wrapper.element.querySelector(sel)

afterEach(() => {
  document.body.innerHTML = ''
})

describe('useLandingMotion 로드 (U-1d AC1)', () => {
  it('AC1 연출 켜짐이면 마운트 뒤 GSAP를 한 번 받아 ScrollTrigger를 등록한다', async () => {
    const { fake, loader } = await mountHost()

    expect(loader).toHaveBeenCalledTimes(1)
    expect(fake.gsap.registerPlugin).toHaveBeenCalledWith(fake.ScrollTrigger)
    expect(fake.gsap.context).toHaveBeenCalledTimes(1)
  })

  it('AC1 기본 로더는 gsap과 gsap/ScrollTrigger를 동적 import해 둘 다 돌려준다', async () => {
    const { loadGsap } = await import('../useLandingMotion')
    const { gsap, ScrollTrigger } = await loadGsap()

    expect(typeof gsap.to).toBe('function')
    expect(typeof gsap.context).toBe('function')
    expect(typeof ScrollTrigger.create).toBe('function')
    expect(typeof ScrollTrigger.refresh).toBe('function')
  })
})

describe('useLandingMotion 형광펜 (U-1d AC2)', () => {
  it('UV1 AC6 칠하면서 글자색을 --vn-on-highlight로 옮긴다 (칠하기 전 다크 바탕에서 글자가 묻히지 않게)', async () => {
    document.documentElement.style.setProperty('--vn-on-highlight', '#111111')
    try {
      const { wrapper, fake } = await mountHost()

      expect(fake.gsap.fromTo).toHaveBeenCalledWith(
        [$(wrapper, '[data-highlight]')],
        { backgroundSize: '0% 100%' },
        expect.objectContaining({ backgroundSize: '100% 100%', color: '#111111' }),
      )
    } finally {
      document.documentElement.style.removeProperty('--vn-on-highlight')
    }
  })

  it('AC2 형광펜을 backgroundSize 0% → 100%로 0.8초, 0.3초 지연해 칠한다', async () => {
    const { wrapper, fake } = await mountHost()

    const highlight = $(wrapper, '[data-highlight]')
    expect(fake.gsap.fromTo).toHaveBeenCalledWith(
      [highlight],
      { backgroundSize: '0% 100%' },
      expect.objectContaining({ backgroundSize: '100% 100%', duration: 0.8, delay: 0.3 }),
    )
  })
})

describe('useLandingMotion 절 등장 (U-1d AC3·AC4)', () => {
  it('AC3 첫 화면 아래의 절만 숨기고(opacity 0, y 24) 첫 화면 안의 절은 그대로 둔다', async () => {
    const { wrapper } = await mountHost()

    expect(isHidden($(wrapper, '[data-pos="above"]'))).toBe(false)
    expect(isHidden($(wrapper, '#steps'))).toBe(true)
    expect($(wrapper, '#steps').style.transform).toBe('translate(0px, 24px)')
    expect(isHidden($(wrapper, '#closing'))).toBe(true)
    for (const li of wrapper.element.querySelectorAll('[data-reveal-item]')) {
      expect(isHidden(li)).toBe(true)
    }
  })

  it('AC4 숨긴 절마다 85% 선에서 한 번만 도는 ScrollTrigger를 만들고, 닿으면 0.6초 power2.out으로 떠오른다', async () => {
    const { wrapper, fake } = await mountHost()

    expect(fake.triggers).toHaveLength(2)
    const closing = fake.triggers.find((t) => t.vars.trigger === $(wrapper, '#closing'))
    expect(closing.vars).toMatchObject({ start: 'top 85%', once: true })

    closing.vars.onEnter()

    const [targets, vars] = fake.gsap.to.mock.calls.at(-1)
    expect(targets).toEqual([$(wrapper, '#closing')])
    expect(vars).toMatchObject({ opacity: 1, y: 0, duration: 0.6, ease: 'power2.out' })
    expect(isHidden($(wrapper, '#closing'))).toBe(false)
  })

  it('AC4 학습 흐름은 절 머리 다음 단계마다 0.12초씩 차례로 떠오른다', async () => {
    const { wrapper, fake } = await mountHost()

    fake.triggers.find((t) => t.vars.trigger === $(wrapper, '#steps')).vars.onEnter()

    const [targets, vars] = fake.gsap.to.mock.calls.at(-1)
    expect(targets).toEqual([
      $(wrapper, '#steps'),
      ...wrapper.element.querySelectorAll('[data-reveal-item]'),
    ])
    expect(vars.stagger).toBe(0.12)
  })

  it('AC4 움직이는 속성은 opacity·y뿐이다 (형광펜 backgroundSize만 예외)', async () => {
    const { fake } = await mountHost()
    for (const trigger of fake.triggers) trigger.vars.onEnter()

    const allowed = ['opacity', 'y', 'duration', 'delay', 'ease', 'stagger', 'onComplete']
    const used = [...fake.gsap.set.mock.calls, ...fake.gsap.to.mock.calls].flatMap(([, vars]) =>
      Object.keys(vars),
    )
    expect(used.filter((key) => !allowed.includes(key))).toEqual([])
    expect(fake.gsap.fromTo.mock.calls.map(([, from]) => Object.keys(from))).toEqual([
      ['backgroundSize'],
    ])
  })
})

describe('useLandingMotion 바로 보이기 (U-1d AC5)', () => {
  it('AC5 숨긴 절 안으로 Tab 포커스가 들어가면 그 절을 바로 보이고 트리거를 끈다', async () => {
    const { wrapper, fake } = await mountHost()
    const closing = $(wrapper, '#closing')

    $(wrapper, '#closing-button').focus()

    expect(isHidden(closing)).toBe(false)
    expect(closing.style.transform).not.toContain('24px')
    expect(fake.triggers.find((t) => t.vars.trigger === closing).kill).toHaveBeenCalled()
    expect(isHidden($(wrapper, '#steps'))).toBe(true)
  })

  it('AC5 떠오르는 중인 절에 포커스가 들어오면 트윈을 끊고 바로 다 보인다', async () => {
    const { wrapper, fake } = await mountHost()
    const closing = $(wrapper, '#closing')
    fake.triggers.find((t) => t.vars.trigger === closing).vars.onEnter()
    const rising = fake.tweens.at(-1)
    fake.gsap.set.mockClear()

    $(wrapper, '#closing-button').focus()

    expect(rising.kill).toHaveBeenCalled()
    expect(fake.gsap.set).toHaveBeenCalledWith([closing], { opacity: 1, y: 0 })
  })

  it('AC5 다 떠오른 절(onComplete 뒤)은 포커스가 들어와도 다시 건드리지 않는다', async () => {
    const { wrapper, fake } = await mountHost()
    const closing = $(wrapper, '#closing')
    fake.triggers.find((t) => t.vars.trigger === closing).vars.onEnter()
    fake.tweens.at(-1).vars.onComplete()
    fake.gsap.set.mockClear()

    $(wrapper, '#closing-button').focus()

    expect(fake.gsap.set).not.toHaveBeenCalled()
  })

  it('AC5 revealNow(절을 담은 요소)는 그 안의 숨긴 절과 차례 등장 항목을 모두 바로 보인다', async () => {
    const { wrapper, motion } = await mountHost()

    motion.revealNow(wrapper.element)

    expect(isHidden($(wrapper, '#steps'))).toBe(false)
    expect(isHidden($(wrapper, '#closing'))).toBe(false)
    for (const li of wrapper.element.querySelectorAll('[data-reveal-item]')) {
      expect(isHidden(li)).toBe(false)
    }
  })

  it('AC5 GSAP를 받기 전에 revealNow한 절은 받은 뒤에도 숨기지 않는다', async () => {
    const fake = fakeGsap()
    const pending = deferred()
    const { wrapper, motion } = await mountHost({ load: vi.fn(() => pending.promise) })

    motion.revealNow($(wrapper, '#closing'))
    pending.resolve(fake)
    await flushPromises()

    expect(isHidden($(wrapper, '#closing'))).toBe(false)
    expect(isHidden($(wrapper, '#steps'))).toBe(true)
  })
})

describe('useLandingMotion 새로 고침 (U-1d AC6)', () => {
  it('AC6 refresh()는 ScrollTrigger.refresh를 부르고, GSAP를 받기 전에는 아무것도 하지 않는다', async () => {
    const pending = deferred()
    const { motion } = await mountHost({ load: vi.fn(() => pending.promise) })
    expect(() => motion.refresh()).not.toThrow()

    const fake = fakeGsap()
    pending.resolve(fake)
    await flushPromises()
    motion.refresh()

    expect(fake.ScrollTrigger.refresh).toHaveBeenCalledTimes(1)
  })
})

describe('useLandingMotion 연출 꺼짐 (U-1d AC7)', () => {
  it('AC7 꺼짐이면 GSAP를 받지 않고 active가 false이며 아무것도 숨기지 않는다', async () => {
    const { wrapper, loader, motion } = await mountHost({ enabled: false })

    expect(loader).not.toHaveBeenCalled()
    expect(motion.active).toBe(false)
    expect(isHidden($(wrapper, '#closing'))).toBe(false)
  })

  it('AC7 켜짐이면 active가 true다 (형광펜이 칠해지지 않은 채 시작)', async () => {
    const { motion } = await mountHost()

    expect(motion.active).toBe(true)
  })

  it('AC7 열려 있는 동안 꺼지면 연출을 되돌리고(revert) active가 false가 된다', async () => {
    const { fake, enabledRef, motion } = await mountHost()

    enabledRef.value = false
    await flushPromises()

    expect(fake.contexts[0].revert).toHaveBeenCalledTimes(1)
    expect(motion.active).toBe(false)
  })
})

describe('useLandingMotion 로드 실패 (U-1d AC8)', () => {
  it('AC8 import가 실패하면 active가 false(형광펜 칠해짐)이고 숨긴 절이 없으며 console.error가 없다', async () => {
    const error = vi.spyOn(console, 'error').mockImplementation(() => {})
    const { wrapper, motion } = await mountHost({
      load: vi.fn(() => Promise.reject(new Error('chunk load failed'))),
    })

    expect(motion.active).toBe(false)
    for (const el of wrapper.element.querySelectorAll('[data-reveal], [data-reveal-item]')) {
      expect(isHidden(el)).toBe(false)
    }
    expect(error).not.toHaveBeenCalled()
    error.mockRestore()
  })
})

describe('useLandingMotion 정리 (U-1d AC9)', () => {
  it('AC9 언마운트하면 context를 revert하고 focusin 위임을 끊는다', async () => {
    const add = vi.spyOn(HTMLElement.prototype, 'addEventListener')
    const remove = vi.spyOn(HTMLElement.prototype, 'removeEventListener')
    const { wrapper, fake } = await mountHost()
    const root = wrapper.element
    const added = add.mock.calls.find(
      ([type], i) => type === 'focusin' && add.mock.contexts[i] === root,
    )
    expect(added).toBeDefined()

    wrapper.unmount()

    expect(fake.contexts[0].revert).toHaveBeenCalledTimes(1)
    const removed = remove.mock.calls.filter(
      ([type, fn], i) => type === 'focusin' && fn === added[1] && remove.mock.contexts[i] === root,
    )
    expect(removed).toHaveLength(1)
    add.mockRestore()
    remove.mockRestore()
  })

  it('AC9 언마운트 뒤 늦게 끝난 import는 아무것도 만들지 않는다', async () => {
    const fake = fakeGsap()
    const pending = deferred()
    const { wrapper } = await mountHost({ load: vi.fn(() => pending.promise) })

    wrapper.unmount()
    pending.resolve(fake)
    await flushPromises()

    expect(fake.gsap.context).not.toHaveBeenCalled()
    expect(fake.ScrollTrigger.create).not.toHaveBeenCalled()
  })

  it('AC9 꺼졌다 다시 켜지면 처음부터 다시 연출하고, 그 사이 늦게 끝난 이전 import는 버린다', async () => {
    const first = deferred()
    const fake = fakeGsap()
    const loader = vi.fn().mockReturnValueOnce(first.promise).mockResolvedValue(fake)
    const { enabledRef } = await mountHost({ load: loader })

    enabledRef.value = false
    await flushPromises()
    enabledRef.value = true
    await flushPromises()
    first.resolve(fake)
    await flushPromises()

    expect(loader).toHaveBeenCalledTimes(2)
    expect(fake.gsap.context).toHaveBeenCalledTimes(1)
  })
})
