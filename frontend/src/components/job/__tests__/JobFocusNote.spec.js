import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import { RouterLinkStub, mount } from '@vue/test-utils'
import JobFocusNote from '@/components/job/JobFocusNote.vue'
import JobBadge from '@/components/job/JobBadge.vue'
import { EMPTY_FOCUS, jobFocus, jobs } from './fixtures'

function mountNote(props = {}) {
  return mount(JobFocusNote, { props: { focus: jobFocus(), jobs: jobs(), ...props } })
}

describe('JobFocusNote 분석 개요의 직무 한 줄 (WP-8 AC24)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC24 job이 있으면 "내 직무(세분류)와 이어지는 곳: 파일 n개 · 개념 m개"와 상위 파일 3개를 보인다', async () => {
    const wrapper = mountNote()

    expect(wrapper.find('[data-role="job-focus-line"]').text()).toBe(
      '내 직무(DB엔지니어링)와 이어지는 곳: 파일 4개 · 개념 2개',
    )
    const files = wrapper.findAll('button[data-action="open-job-file"]')
    expect(files).toHaveLength(3)
    expect(files[0].text()).toContain('UserMapper.xml')

    await files[0].trigger('click')

    expect(wrapper.emitted('select-file')).toEqual([[41]])
    expect(wrapper.find('select[data-role="job-select"]').exists()).toBe(false)
  })

  it('AC24 희망 직무 없이 "직무로 보기"로 고른 직무면 "내 직무" 대신 그 직무 이름으로 쓴다', () => {
    const wrapper = mountNote({ selectedJob: 'DB' })

    expect(wrapper.find('[data-role="job-focus-line"]').text()).toBe(
      'DB엔지니어링 직무와 이어지는 곳: 파일 4개 · 개념 2개',
    )
  })

  it('AC24 job이 null이면 한 줄 대신 "직무로 보기" 선택(6개)만 있고 고르면 select-job을 내보낸다', async () => {
    const wrapper = mountNote({ focus: EMPTY_FOCUS })

    expect(wrapper.find('[data-role="job-focus-line"]').exists()).toBe(false)
    const select = wrapper.find('select[data-role="job-select"]')
    expect(select.findAll('option').filter((o) => o.attributes('value'))).toHaveLength(6)
    expect(wrapper.text()).toContain('직무로 보기')

    await select.setValue('SECURITY')

    expect(wrapper.emitted('select-job')).toEqual([['SECURITY']])
  })

  it('AC24 직무를 골라 보는 중이면 한 줄과 함께 선택도 남긴다', () => {
    const wrapper = mountNote({ selectedJob: 'DB' })

    expect(wrapper.find('[data-role="job-focus-line"]').exists()).toBe(true)
    expect(wrapper.find('select[data-role="job-select"]').element.value).toBe('DB')
  })

  it('UC-8 AC11 고른 직무와 이어지는 파일·개념이 0개면 안내와 그 직무 지도 링크를 보인다', () => {
    useAuthStore().setSession({ accessToken: 'a', user: { id: 7, role: 'USER' } })
    const wrapper = mount(JobFocusNote, {
      props: { focus: jobFocus({ files: [], concepts: [] }), jobs: jobs(), selectedJob: 'DB' },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })

    const note = wrapper.find('[data-role="job-focus-empty"]')
    expect(note.text()).toContain(
      '이 분석의 코드에는 DB엔지니어링 직무 카드와 이어지는 곳이 없어요.',
    )
    expect(note.findComponent(RouterLinkStub).props('to')).toEqual({
      path: '/dashboard',
      query: { job: 'DB' },
      hash: '#job-map',
    })
    expect(note.text()).toContain('직무 지도에서 카드 보기')
  })

  it('UC-8 AC11 비회원이면 안내만 있고 회원 화면인 직무 지도 링크는 없다', () => {
    const wrapper = mount(JobFocusNote, {
      props: { focus: jobFocus({ files: [], concepts: [] }), jobs: jobs(), selectedJob: 'DB' },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })

    expect(wrapper.find('[data-role="job-focus-empty"]').exists()).toBe(true)
    expect(wrapper.findComponent(RouterLinkStub).exists()).toBe(false)
  })

  it('UC-8 AC11 이어지는 곳이 있으면 안내가 없다', () => {
    const wrapper = mountNote()

    expect(wrapper.find('[data-role="job-focus-empty"]').exists()).toBe(false)
  })

  it('AC24 불러오기 전(focus null)이면 아무것도 그리지 않는다', () => {
    const wrapper = mountNote({ focus: null })

    expect(wrapper.text()).toBe('')
  })

  it('AC24 요청이 실패하면 이 자리에만 한 줄 에러와 다시 시도를 보인다', async () => {
    const wrapper = mountNote({ focus: null, error: '서버 오류' })

    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류')
    await wrapper.find('button[data-action="retry-job-focus"]').trigger('click')

    expect(wrapper.emitted('retry')).toHaveLength(1)
  })
})

describe('JobBadge (WP-8 AC24)', () => {
  it('AC24 AU-1 AC51 체크 원 표시와 "내 직무" 글자를 함께 보인다 (색만으로 알리지 않는다)', () => {
    const wrapper = mount(JobBadge)

    expect(wrapper.get('[data-state-icon="done"]').attributes('aria-hidden')).toBe('true')
    expect(wrapper.text()).toContain('내 직무')
  })
})
