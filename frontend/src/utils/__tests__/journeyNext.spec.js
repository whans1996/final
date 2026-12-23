import { describe, expect, it } from 'vitest'
import { FLOW_STAGE_LABELS, JOURNEY_STEPS, journeyAction, journeyStep } from '@/utils/journeyNext'

function journey(done = {}) {
  return {
    read: { done: !!done.read },
    organize: { done: !!done.organize },
    solve: { done: !!done.solve },
    speak: { done: !!done.speak },
    next: { kind: 'TOUR', targetId: null, name: null },
  }
}

describe('journeyStep (UX-7 AC52·AC63)', () => {
  it('AC63 진행을 모르면 null', () => {
    expect(journeyStep(null)).toBeNull()
  })

  it('AC63 끝나지 않은 첫 단계가 지금 단계다', () => {
    expect(journeyStep(journey())).toEqual({ key: 'read', label: '읽기' })
    expect(journeyStep(journey({ read: true }))).toEqual({ key: 'organize', label: '정리하기' })
    expect(journeyStep(journey({ read: true, organize: true }))).toEqual({
      key: 'solve',
      label: '풀어 보기',
    })
    expect(journeyStep(journey({ read: true, organize: true, solve: true }))).toEqual({
      key: 'speak',
      label: '말해 보기',
    })
  })

  it('TR-1 AC5 퀴즈 생성 실패는 다시 만들 수 있으면 지금 단계로 남고, 횟수를 다 썼으면 넘어간다', () => {
    const failed = journey({ read: true, organize: true })
    failed.solve = { done: false, failed: true, retryLeft: 2 }
    expect(journeyStep(failed)).toEqual({ key: 'solve', label: '풀어 보기' })
    failed.solve = { done: false, failed: true, retryLeft: 0 }
    expect(journeyStep(failed)).toEqual({ key: 'speak', label: '말해 보기' })
  })

  it('AC63 네 단계를 모두 끝내면 "다 했어요"', () => {
    expect(journeyStep(journey({ read: true, organize: true, solve: true, speak: true }))).toEqual({
      key: 'done',
      label: '다 했어요',
    })
  })

  it('AC52 단계 이름은 읽기·정리하기·풀어 보기·말해 보기 순서다', () => {
    expect(JOURNEY_STEPS.map((s) => s.label)).toEqual([
      '읽기',
      '정리하기',
      '풀어 보기',
      '말해 보기',
    ])
  })
})

describe('journeyAction (UX-7 AC52·AC62)', () => {
  it('AC62 TOUR면 코드 지도 탭에서 투어를 켠다', () => {
    expect(journeyAction(7, { kind: 'TOUR' })).toEqual({
      label: '코드 지도 따라 읽기',
      to: { path: '/analyses/7/map', query: { tab: 'structure', tour: '1' } },
    })
  })

  it('AC62 FILE이면 파일 탭에서 그 파일을 열고 글자는 파일 이름만 쓴다', () => {
    expect(
      journeyAction(7, { kind: 'FILE', targetId: 31, name: 'src/main/java/AuthController.java' }),
    ).toEqual({
      label: 'AuthController.java 읽기',
      to: { path: '/analyses/7/map', query: { tab: 'files', file: '31' } },
    })
  })

  it('AC62 CONCEPT면 개념 카드로 간다', () => {
    expect(journeyAction(7, { kind: 'CONCEPT', targetId: 5, name: 'JWT' })).toEqual({
      label: 'JWT 카드 읽기',
      to: '/concepts/5',
    })
  })

  it('TR-1 AC5 QUIZ_FAILED면 "퀴즈를 만들지 못했어요 · 다시 만들기"로 퀴즈 탭에 간다', () => {
    expect(journeyAction(7, { kind: 'QUIZ_FAILED', targetId: null, name: null })).toEqual({
      label: '퀴즈를 만들지 못했어요 · 다시 만들기',
      to: { path: '/analyses/7/learn', query: { tab: 'quiz' } },
    })
  })

  it('AC62 QUIZ면 퀴즈 탭으로 간다', () => {
    expect(journeyAction(7, { kind: 'QUIZ', targetId: 9, name: null })).toEqual({
      label: '확인 퀴즈 풀기',
      to: { path: '/analyses/7/learn', query: { tab: 'quiz' } },
    })
  })

  it('AC62 → FR-1a AC14 INTERVIEW면 그 분석의 말하기 방으로 간다', () => {
    expect(journeyAction(7, { kind: 'INTERVIEW' }, 12)).toEqual({
      label: '면접 질문에 답해 보기',
      to: { path: '/analyses/7/talk' },
    })
    expect(journeyAction(7, { kind: 'INTERVIEW' }).to).toEqual({ path: '/analyses/7/talk' })
  })

  it('AC62 DONE이면 오늘 복습으로 간다', () => {
    expect(journeyAction(7, { kind: 'DONE' })).toEqual({ label: '오늘 복습하기', to: '/review' })
  })

  it('AC62 next가 없거나 모르는 종류면 null', () => {
    expect(journeyAction(7, null)).toBeNull()
    expect(journeyAction(null, { kind: 'TOUR' })).toBeNull()
    expect(journeyAction(7, { kind: 'WHAT' })).toBeNull()
  })
})

// UX-8 AC48: journey next가 흐름 단원이면 "{title} 흐름 · {단계 이름}"으로 그 흐름(?flow=)에 간다 (대시보드·머리 바 공용)
describe('journeyAction FLOW_UNIT (UX-8 AC48)', () => {
  const flow = (stage) => ({ kind: 'FLOW_UNIT', unitId: 42, title: '로그인', stage })

  it('AC48 이름은 "{title} 흐름 · {단계 이름}", 링크는 분석 화면 ?flow=unitId', () => {
    expect(journeyAction(7, flow('CHECK'))).toEqual({
      label: '로그인 흐름 · 확인 문제 풀기',
      to: { path: '/analyses/7/learn/42' },
    })
  })

  it('AC48 단계마다 이름이 있다 (READ·CHECK·EXPLAIN·INTERVIEW)', () => {
    expect(journeyAction(7, flow('READ')).label).toBe('로그인 흐름 · 따라 읽기')
    // 이름이 이미 "흐름"으로 끝나면 두 번 쓰지 않는다 (12-23 가독성 점검)
    expect(journeyAction(7, { ...flow('READ'), title: '로그인 흐름' }).label).toBe(
      '로그인 흐름 · 따라 읽기',
    )
    expect(journeyAction(7, flow('EXPLAIN')).label).toBe('로그인 흐름 · 내 말로 설명하기')
    expect(journeyAction(7, flow('INTERVIEW')).label).toBe('로그인 흐름 · 면접 질문 답하기')
    expect(FLOW_STAGE_LABELS.CHECK).toBe('확인 문제 풀기')
  })

  it('AC48 단계를 모르거나 제목이 없어도 흐름으로 간다', () => {
    expect(journeyAction(7, { kind: 'FLOW_UNIT', unitId: 3, title: null, stage: 'X' })).toEqual({
      label: '다음 흐름 따라가기',
      to: { path: '/analyses/7/learn/3' },
    })
  })
})
