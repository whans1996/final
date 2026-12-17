// AX-1 지도 테스트 공용 값 (spec 3절 GET /map 예시를 줄인 것)
export function mapFile(over = {}) {
  return {
    fileId: 101,
    path: 'be/web/TodoController.java',
    name: 'TodoController.java',
    layer: 'controller',
    kind: 'CODE',
    selected: true,
    role: '할 일 API 요청을 받아 서비스로 넘깁니다',
    summarySource: 'EXPLANATION',
    tags: ['API'],
    grounded: true,
    ...over,
  }
}

export function sampleMap(over = {}) {
  return {
    fullRunStatus: 'DONE',
    layers: [
      {
        group: 'API',
        label: 'API 입구',
        summary: '할 일 요청을 받는 컨트롤러가 있습니다.',
        grounded: true,
        fileCount: 2,
        modules: [
          {
            key: 'be/web',
            name: '할 일 API',
            summary: '할 일 요청을 받아 서비스로 넘깁니다',
            grounded: false,
            fileCount: 2,
            files: [
              mapFile(),
              mapFile({
                fileId: 102,
                path: 'be/web/UserController.java',
                name: 'UserController.java',
                selected: false,
                role: '회원 요청을 받습니다',
                summarySource: 'DIGEST',
                grounded: false,
              }),
            ],
          },
        ],
      },
      {
        group: 'SERVICE',
        label: '서비스',
        summary: null,
        grounded: true,
        fileCount: 1,
        modules: [
          {
            key: 'be/service',
            name: 'service',
            summary: null,
            grounded: true,
            fileCount: 1,
            files: [
              mapFile({
                fileId: 201,
                path: 'be/service/TodoService.java',
                name: 'TodoService.java',
                layer: 'service',
                role: null,
                summarySource: null,
              }),
            ],
          },
        ],
      },
    ],
    ...over,
  }
}

export function fullRun(over = {}) {
  return {
    status: 'DONE',
    phase: null,
    phases: [
      { phase: 'DIGEST', status: 'DONE', done: 3, total: 3, failed: 0 },
      { phase: 'MODULE', status: 'DONE', done: 2, total: 2, failed: 0 },
    ],
    tokensUsed: null,
    errorCode: null,
    startedAt: null,
    updatedAt: null,
    ...over,
  }
}
