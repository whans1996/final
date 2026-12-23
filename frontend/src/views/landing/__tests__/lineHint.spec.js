import { describe, expect, it } from 'vitest'
import { parseLineHint } from '../lineHint'

describe('parseLineHint (LP-1 AC7)', () => {
  it('AC7 한 줄 L24는 24~24다', () => {
    expect(parseLineHint('L24')).toEqual({ start: 24, end: 24 })
  })

  it('AC7 범위 L22-L25는 22~25다', () => {
    expect(parseLineHint('L22-L25')).toEqual({ start: 22, end: 25 })
  })

  it.each([[null], [undefined], [''], ['24'], ['L0'], ['L25-L22'], ['L2-'], ['Lx'], [24]])(
    'AC7 읽을 수 없는 %s는 null이다',
    (hint) => {
      expect(parseLineHint(hint)).toBeNull()
    },
  )
})
