import { describe, expect, it } from 'vitest'
import { flowMarkdown } from '@/utils/flowMarkdown'
import { webStepText } from '@/utils/webLayerTemplates'

function flow(partial) {
  return {
    id: 31,
    method: 'POST',
    path: '/api/todos',
    scenario: 'NORMAL',
    status: 'DONE',
    summary: '할 일을 저장하고 201을 돌려줍니다.',
    steps: [
      {
        no: 1,
        fileId: 101,
        path: 'src/main/java/com/example/todo/TodoController.java',
        title: '요청 받기',
        description: '본문을 받아 검증합니다.',
        startLine: 20,
        endLine: 35,
        grade: 'CODE',
      },
      {
        no: 2,
        fileId: 102,
        path: 'src/main/java/com/example/todo/TodoService.java',
        title: '저장',
        description: '저장소에 넣습니다.',
        startLine: 40,
        endLine: 40,
        grade: 'AI',
      },
      {
        no: 3,
        fileId: null,
        path: 'src/main/java/com/example/todo/AuditLogger.java',
        title: '기록',
        description: '기록을 남깁니다.',
        startLine: null,
        endLine: null,
        grade: 'AI',
      },
      { no: 4, fileId: null, path: null, title: '응답', description: null, grade: null },
    ],
    webLayer: null,
    ...partial,
  }
}

describe('flowMarkdown (WP-5 AC28)', () => {
  it('WP5_AC28 제목·요약·단계(파일:줄 범위·■□·다음 줄 설명)를 Markdown으로 만든다', () => {
    expect(flowMarkdown(flow())).toBe(
      [
        '## POST /api/todos (정상)',
        '',
        '할 일을 저장하고 201을 돌려줍니다.',
        '',
        '1. 요청 받기 — TodoController.java:L20-L35 ■',
        '   본문을 받아 검증합니다.',
        '2. 저장 — TodoService.java:L40 □',
        '   저장소에 넣습니다.',
        '3. 기록 — AuditLogger.java □',
        '   기록을 남깁니다.',
        '4. 응답',
        '',
      ].join('\n'),
    )
  })

  it('WP5_AC28 웹 바깥 층 단계는 "(웹)" 표시로 내 코드 단계 앞뒤에 넣고 언제나 ■다', () => {
    const webLayer = {
      before: [
        {
          key: 'FE_CALL',
          evidence: [{ fileId: 131, path: 'frontend/src/views/TodoList.vue', line: 42 }],
        },
        { key: 'UNKNOWN_KEY', evidence: [] },
      ],
      after: [{ key: 'HTTP_RESPONSE', evidence: [] }],
    }
    const md = flowMarkdown(flow({ steps: [flow().steps[0]], webLayer }), 'SENIOR')
    const before = webStepText('FE_CALL', 'SENIOR')
    const after = webStepText('HTTP_RESPONSE', 'SENIOR')

    expect(md.split('\n').slice(4)).toEqual([
      `- (웹) ${before.title} — TodoList.vue:L42 ■`,
      `  ${before.description}`,
      '1. 요청 받기 — TodoController.java:L20-L35 ■',
      '   본문을 받아 검증합니다.',
      `- (웹) ${after.title} ■`,
      `  ${after.description}`,
      '',
    ])
  })

  it('WP5_AC28 실패 경로는 "(실패 경로)"이고 단계가 없으면 못 찾았다는 줄을 넣는다', () => {
    const md = flowMarkdown(flow({ scenario: 'FAILURE', steps: [], summary: '없습니다.' }))

    expect(md).toBe(
      [
        '## POST /api/todos (실패 경로)',
        '',
        '없습니다.',
        '',
        '코드에서 실패 경로를 찾지 못했어요',
        '',
      ].join('\n'),
    )
  })
})
