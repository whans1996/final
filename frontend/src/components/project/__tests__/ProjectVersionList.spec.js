import { afterEach, describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import { nextTick } from 'vue'
import ProjectVersionList from '../ProjectVersionList.vue'
import {
  REDUCED,
  mockIntersectionObserver,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

const versions = [
  {
    id: 31,
    number: 2,
    commitSha: 'a41c9e2aa',
    commitMessage: '글쓰기',
    committedAt: '2026-12-15T10:00:00+09:00',
    createdAt: '2026-12-15T10:00:00+09:00',
  },
  {
    id: 30,
    number: 1,
    commitSha: null,
    commitMessage: null,
    committedAt: null,
    createdAt: '2026-12-01T10:00:00+09:00',
  },
]
const analyses = [
  {
    id: 128,
    versionId: 31,
    level: 'BEGINNER',
    status: 'DONE',
    createdAt: '2026-12-15T10:00:00+09:00',
  },
  {
    id: 97,
    versionId: 30,
    level: 'BEGINNER',
    status: 'DONE',
    createdAt: '2026-12-01T10:00:00+09:00',
  },
]
const mountList = () =>
  mount(ProjectVersionList, {
    props: { versions, analyses },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })

afterEach(restoreBrowserMocks)

describe('ProjectVersionList 버전 길 (NU-1g AC-T1)', () => {
  it('NU1g AC-T1 들어오기 전에는 길이 접혀 있고, 화면에 들어오면 한 번 그려지며 점이 차례로 찍힌다', async () => {
    mockMatchMedia()
    const observers = mockIntersectionObserver()
    const wrapper = mountList()
    await nextTick()
    const line = () => wrapper.get('[data-role="version-line"]')
    expect(line().attributes('aria-hidden')).toBe('true')
    expect(line().classes()).toContain('scale-y-0')

    observers[0].emit(true)
    await nextTick()
    expect(line().classes()).toContain('scale-y-100')
    const dots = wrapper.findAll('[data-role="version-dot"]')
    expect(dots).toHaveLength(2)
    expect(dots[0].attributes('style')).toContain('transition-delay: 0.3s')
    expect(dots[1].attributes('style')).toContain('transition-delay: 0.65s')
    // 맨 위(최신)만 속이 찬 점과 "최신" 표시
    expect(dots[0].classes()).toContain('bg-evidence')
    expect(dots[1].classes()).toContain('bg-surface')
    expect(wrapper.get('[data-version-id="31"]').text()).toContain('최신')
    expect(wrapper.get('[data-version-id="30"]').text()).not.toContain('최신')
  })

  it('NU1g AC-G3 동작 줄이기면 다 그린 끝 상태로 바로 보인다', () => {
    mockMatchMedia(REDUCED)
    mockIntersectionObserver()
    const wrapper = mountList()
    expect(wrapper.get('[data-role="version-line"]').classes()).toContain('scale-y-100')
    expect(wrapper.get('[data-role="version-dot"]').classes()).toContain('opacity-100')
  })
})
