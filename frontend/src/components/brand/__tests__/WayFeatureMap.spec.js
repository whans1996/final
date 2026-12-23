import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import WayFeatureMap from '../WayFeatureMap.vue'

async function mountMap(props) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:any(.*)*', component: { template: '<div />' } }],
  })
  await router.push('/')
  return mount(WayFeatureMap, { props, global: { plugins: [router] } })
}

describe('WayFeatureMap (UX-10 첫 입장 기능 지도)', () => {
  it('UX-10 길 정거장 5개를 순서대로, 길 옆 도구 4개를 한 장에 보인다', async () => {
    const w = await mountMap()
    expect(w.findAll('[data-station]').map((s) => s.attributes('data-station'))).toEqual([
      'analyze',
      'read',
      'check',
      'explain',
      'interview',
    ])
    expect(w.findAll('[data-tool]').map((t) => t.text())).toEqual([
      '코드 지도',
      '개념 카드',
      '복습',
      'AI에게 묻기',
    ])
  })

  it('UX-10 회원은 실제 화면으로, 비회원(guest)은 모든 칸이 샘플 체험으로 간다', async () => {
    const member = await mountMap()
    expect(member.get('[data-station="analyze"]').attributes('href')).toBe('/analyses/new')
    expect(member.get('[data-tool="concepts"]').attributes('href')).toBe('/concepts')
    const guest = await mountMap({ guest: true })
    // FR-1b AC15: "따라 읽기" 칸은 샘플 흐름 체험(/try)의 시작점, 나머지는 샘플 목록
    expect(guest.get('[data-station="read"]').attributes('href')).toBe('/try')
    const others = guest
      .findAll('a')
      .filter((a) => a.attributes('data-station') !== 'read')
      .map((a) => a.attributes('href'))
    expect(new Set(others)).toEqual(new Set(['/samples']))
  })
})

describe('WayFeatureMap 아직 분석이 없는 회원 (UX-17 AC39)', () => {
  it('UX-17 AC39 분석이 있어야 하는 칸은 빈 목록 대신 샘플 체험으로 간다', async () => {
    const w = await mountMap({ empty: true })
    const href = (selector) => w.get(selector).attributes('href')
    expect(href('[data-station="analyze"]')).toBe('/analyses/new')
    expect(href('[data-station="read"]')).toBe('/try')
    expect(href('[data-station="check"]')).toBe('/try?stage=check')
    expect(href('[data-station="explain"]')).toBe('/try?stage=explain')
    expect(href('[data-tool="map"]')).toBe('/samples')
    expect(href('[data-tool="ask"]')).toBe('/samples')
    // 분석이 없어도 쓸 수 있는 곳은 그대로
    expect(href('[data-tool="concepts"]')).toBe('/concepts')
    expect(href('[data-station="interview"]')).toBe('/interview')
  })
})
