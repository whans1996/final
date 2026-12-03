import { describe, expect, it } from 'vitest'
import { analysisSteps } from '@/utils/analysisSteps'

const states = (s) => analysisSteps(s).map((step) => step.state)

describe('analysisSteps (F-28a AC8)', () => {
  it('AC8 7단계를 순서대로 주고 진행 중 단계 앞은 done, 뒤는 pending이다', () => {
    expect(analysisSteps({ status: 'FETCHING' }).map((s) => s.label)).toEqual([
      '받기',
      '거르기',
      '고르기',
      '개요',
      '파일 설명',
      '개념',
      '퀴즈',
    ])
    expect(states({ status: 'FETCHING' })).toEqual([
      'current',
      'pending',
      'pending',
      'pending',
      'pending',
      'pending',
      'pending',
    ])
    expect(states({ status: 'SELECTING' }).slice(0, 4)).toEqual([
      'done',
      'done',
      'current',
      'pending',
    ])
    expect(states({ status: 'EXTRACTING' })[5]).toBe('current')
    expect(states({ status: 'QUIZ' })[6]).toBe('current')
  })

  it('AC8 EXPLAINING이면 개요 저장 전에는 개요, 뒤에는 파일 설명 n/m이 진행 중이다', () => {
    expect(states({ status: 'EXPLAINING', overviewReady: false })[3]).toBe('current')
    const steps = analysisSteps({
      status: 'EXPLAINING',
      overviewReady: true,
      selectedFileCount: 30,
      explainedFileCount: 6,
    })
    expect(steps[3].state).toBe('done')
    expect(steps[4]).toEqual({ key: 'files', label: '파일 설명 6/30', state: 'current' })
  })

  it('AC8 DONE이면 모두 done이다', () => {
    expect(
      new Set(states({ status: 'DONE', selectedFileCount: 2, explainedFileCount: 2 })),
    ).toEqual(new Set(['done']))
  })

  it('AC8 FAILED면 진행률 경계로 멈춘 단계를 failed로 한다', () => {
    const failedAt = (progress) =>
      analysisSteps({ status: 'FAILED', progress }).find((s) => s.state === 'failed').key
    expect(failedAt(5)).toBe('fetch')
    expect(failedAt(14)).toBe('fetch')
    expect(failedAt(15)).toBe('filter')
    expect(failedAt(24)).toBe('filter')
    expect(failedAt(25)).toBe('select')
    expect(failedAt(44)).toBe('overview')
    expect(failedAt(45)).toBe('files')
    expect(failedAt(69)).toBe('files')
    expect(failedAt(70)).toBe('concepts')
    expect(failedAt(84)).toBe('concepts')
    expect(failedAt(85)).toBe('quiz')
    expect(states({ status: 'FAILED', progress: 45 })).toEqual([
      'done',
      'done',
      'done',
      'done',
      'failed',
      'pending',
      'pending',
    ])
  })

  it('AC8 알 수 없는 상태나 값이 없으면 모두 pending이다', () => {
    expect(new Set(states({ status: 'UNKNOWN' }))).toEqual(new Set(['pending']))
    expect(new Set(states(null))).toEqual(new Set(['pending']))
  })
})
