import { describe, expect, it } from 'vitest'
import { WEB_LEVELS, WEB_STEP_TEMPLATES, webStepText } from '@/utils/webLayerTemplates'

// 서버 WebStepKey와 같은 11개 (W-1 5.2절, #462 실패 흐름 2개)
const KEYS = [
  'BROWSER_EVENT',
  'FE_CALL',
  'HTTP_REQUEST',
  'FILTER',
  'DISPATCHER',
  'TX_COMMIT',
  'TX_ROLLBACK',
  'JSON_SERIALIZE',
  'ERROR_HANDLER',
  'HTTP_RESPONSE',
  'SCREEN_UPDATE',
]

describe('webLayerTemplates (W-1 AC11)', () => {
  it('AC11 11개 단계 × 3개 수준 글이 모두 비어 있지 않고 수준마다 다르다', () => {
    expect(Object.keys(WEB_STEP_TEMPLATES)).toEqual(KEYS)
    for (const key of KEYS) {
      const texts = WEB_LEVELS.map((level) => webStepText(key, level))
      for (const t of texts) {
        expect(t.title.trim()).not.toBe('')
        expect(t.description.trim()).not.toBe('')
      }
      expect(new Set(texts.map((t) => t.description)).size).toBe(3)
    }
  })

  it('AC11 모르는 key는 null, 모르는 수준은 주니어 글', () => {
    expect(webStepText('UNKNOWN', 'JUNIOR')).toBeNull()
    expect(webStepText('FILTER', null)).toEqual(webStepText('FILTER', 'JUNIOR'))
  })
})
