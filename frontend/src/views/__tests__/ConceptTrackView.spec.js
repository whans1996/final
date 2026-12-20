import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import ConceptTrackView from '@/views/concept/ConceptTrackView.vue'
import ConceptTrackRow from '@/components/concept/ConceptTrackRow.vue'
import ConceptListView from '@/views/concept/ConceptListView.vue'
import * as conceptsApi from '@/api/concepts'
import * as ncsApi from '@/api/ncsUnits'
import { routes } from '@/router'
import { useAuthStore } from '@/stores/auth'
import { apiError, mountAt } from './viewTestUtils'

vi.mock('@/api/concepts')
vi.mock('@/api/ncsUnits')

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'BEGINNER', role: 'USER' },
  })
}

const TRACKS = [
  {
    key: 'web-basics',
    name: '웹 기본 (처음 시작)',
    description: '웹 설명',
    cardCount: 10,
    readCount: 3,
  },
  { key: 'db-sql', name: 'DB·SQL 기초', description: 'DB 설명', cardCount: 12, readCount: 0 },
]

function card(id, name, read) {
  return {
    id,
    name,
    category: 'cs',
    difficulty: 'BEGINNER',
    summaryBeginner: `${name} 입문 요약`,
    read,
  }
}

function detail(over = {}) {
  return {
    key: 'web-basics',
    name: '웹 기본 (처음 시작)',
    description: '주소창부터 차근차근 읽어요.',
    cardCount: 3,
    readCount: 1,
    nextConceptId: 12,
    cards: [
      card(11, 'URI 구조', true),
      card(12, 'DNS 이름 해석', false),
      card(13, 'TCP와 UDP', false),
    ],
    ...over,
  }
}

async function mountTrack(path = '/concepts/tracks/web-basics', { loggedIn = false } = {}) {
  const mounted = await mountAt(ConceptTrackView, path, loggedIn ? { beforeNavigate: login } : {})
  await flushPromises()
  return mounted
}

describe('ConceptTrackRow (UX-7 AC75)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC75 트랙마다 이름·장 수·내 진행을 보이고 트랙 화면으로 연결한다', async () => {
    conceptsApi.fetchConceptTracks.mockResolvedValue(TRACKS)
    const { wrapper } = await mountAt(ConceptTrackRow, '/concepts', { beforeNavigate: login })
    await flushPromises()

    const links = wrapper.findAll('[data-track]')
    expect(links).toHaveLength(2)
    expect(links[0].text()).toContain('웹 기본 (처음 시작)')
    expect(links[0].find('[data-field="card-count"]').text()).toBe('10장')
    expect(links[0].find('[data-field="progress"]').text()).toContain('내 진행 3/10')
    expect(links[0].attributes('href')).toBe('/concepts/tracks/web-basics')
  })

  it('AC75 비로그인이면 내 진행을 빼고 장 수만 보인다', async () => {
    conceptsApi.fetchConceptTracks.mockResolvedValue(TRACKS)
    const { wrapper } = await mountAt(ConceptTrackRow, '/concepts')
    await flushPromises()

    expect(wrapper.find('[data-field="card-count"]').text()).toBe('10장')
    expect(wrapper.find('[data-field="progress"]').exists()).toBe(false)
  })

  it('AC75 불러오는 중이면 글 한 줄, 실패하면 다시 시도, 트랙이 없으면 줄을 그리지 않는다', async () => {
    let resolve
    conceptsApi.fetchConceptTracks.mockReturnValueOnce(new Promise((r) => (resolve = r)))
    const { wrapper } = await mountAt(ConceptTrackRow, '/concepts')
    expect(wrapper.find('[role="status"]').text()).toBe('불러오는 중')
    resolve([])
    await flushPromises()
    expect(wrapper.find('[data-role="track-row"]').exists()).toBe(false)

    conceptsApi.fetchConceptTracks.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버 오류가 발생했습니다.' }),
    )
    const failed = await mountAt(ConceptTrackRow, '/concepts')
    await flushPromises()
    expect(failed.wrapper.find('[role="alert"]').text()).toContain('서버 오류가 발생했습니다.')

    conceptsApi.fetchConceptTracks.mockResolvedValueOnce(TRACKS)
    await failed.wrapper.find('[data-action="retry-tracks"]').trigger('click')
    await flushPromises()
    expect(failed.wrapper.findAll('[data-track]')).toHaveLength(2)
  })

  it('AC75 개념 카드 목록 맨 위에 트랙 줄이 있다', async () => {
    conceptsApi.fetchConceptTracks.mockResolvedValue(TRACKS)
    conceptsApi.fetchConcepts.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
    ncsApi.fetchNcsUnits.mockResolvedValue([])
    const { wrapper } = await mountAt(ConceptListView, '/concepts')
    await flushPromises()

    expect(wrapper.find('[data-role="track-row"]').exists()).toBe(true)
    expect(wrapper.findAll('[data-track]')).toHaveLength(2)
  })
})

describe('ConceptTrackView (UX-7 AC75)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC75 라우트 /concepts/tracks/:key에 제목이 있다', () => {
    const route = routes.find((r) => r.name === 'concept-track')
    expect(route.path).toBe('/concepts/tracks/:key')
    expect(route.meta.title).toBeTruthy()
  })

  it('AC75 순서대로 카드·읽음·내 진행과 다음 카드 버튼을 보인다', async () => {
    conceptsApi.fetchConceptTrack.mockResolvedValue(detail())
    const { wrapper } = await mountTrack(undefined, { loggedIn: true })

    expect(conceptsApi.fetchConceptTrack).toHaveBeenCalledWith('web-basics')
    expect(wrapper.find('h1').text()).toBe('웹 기본 (처음 시작)')
    expect(wrapper.find('[data-field="progress"]').text()).toContain('내 진행 1/3')
    const rows = wrapper.findAll('[data-card-id]')
    expect(rows.map((r) => r.attributes('data-card-id'))).toEqual(['11', '12', '13'])
    expect(rows.map((r) => r.attributes('data-read'))).toEqual(['true', 'false', 'false'])
    expect(rows[0].text()).toContain('읽음')
    expect(rows[1].text()).toContain('DNS 이름 해석 입문 요약')
    expect(rows[1].attributes('aria-current')).toBeTruthy()
    const next = wrapper.find('[data-action="next-card"]')
    expect(next.text()).toBe('다음 카드')
    expect(next.attributes('href')).toBe('/concepts/12')
    expect(wrapper.find('[data-field="next-name"]').text()).toBe('DNS 이름 해석')
  })

  it('AC75 비로그인이면 진행·읽음 표시 없이 첫 카드부터 읽기 버튼이다', async () => {
    conceptsApi.fetchConceptTrack.mockResolvedValue(
      detail({
        readCount: 0,
        nextConceptId: 11,
        cards: detail().cards.map((c) => ({ ...c, read: false })),
      }),
    )
    const { wrapper } = await mountTrack()

    expect(wrapper.find('[data-field="progress"]').text()).toBe('3장')
    expect(wrapper.text()).not.toContain('아직 안 읽음')
    const next = wrapper.find('[data-action="next-card"]')
    expect(next.text()).toBe('첫 카드부터 읽기')
    expect(next.attributes('href')).toBe('/concepts/11')
  })

  it('AC75 모두 읽었으면 다 읽었다는 글과 첫 카드 다시 보기다', async () => {
    conceptsApi.fetchConceptTrack.mockResolvedValue(
      detail({
        readCount: 3,
        nextConceptId: null,
        cards: detail().cards.map((c) => ({ ...c, read: true })),
      }),
    )
    const { wrapper } = await mountTrack(undefined, { loggedIn: true })

    expect(wrapper.find('[data-field="all-read"]').exists()).toBe(true)
    const next = wrapper.find('[data-action="next-card"]')
    expect(next.text()).toBe('첫 카드 다시 보기')
    expect(next.attributes('href')).toBe('/concepts/11')
  })

  it('AC75 공개 카드가 없으면 빈 목록 글이고 다음 카드 버튼이 없다', async () => {
    conceptsApi.fetchConceptTrack.mockResolvedValue(
      detail({ cardCount: 0, readCount: 0, nextConceptId: null, cards: [] }),
    )
    const { wrapper } = await mountTrack()

    expect(wrapper.find('[data-empty]').text()).toBe('이 트랙에 아직 공개된 카드가 없어요')
    expect(wrapper.find('[data-action="next-card"]').exists()).toBe(false)
  })

  it('AC75 불러오는 중 글, 없는 트랙이면 서버 메시지와 다시 시도', async () => {
    let reject
    conceptsApi.fetchConceptTrack.mockReturnValueOnce(new Promise((_, r) => (reject = r)))
    const { wrapper } = await mountAt(ConceptTrackView, '/concepts/tracks/nope')
    expect(wrapper.find('[role="status"]').text()).toBe('불러오는 중')

    reject(apiError(404, { code: 'CONCEPT_007', message: '트랙을 찾을 수 없습니다.' }))
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toContain('트랙을 찾을 수 없습니다.')
    expect(wrapper.find('[data-role="back-link"]').attributes('href')).toBe('/concepts')

    conceptsApi.fetchConceptTrack.mockResolvedValueOnce(detail())
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(wrapper.find('h1').text()).toBe('웹 기본 (처음 시작)')
  })
})
