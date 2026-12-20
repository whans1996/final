// UX-8 흐름 단원 테스트 응답 (spec docs/specs/UX-8-interview-flow-units.md 3절 예시 그대로, UX-8a 머지 전 mock).

/** GET /api/analyses/{id}/flow-units (3.1) */
export function flowList(partial = {}) {
  return {
    ui: 'FLOW_UNITS',
    status: 'DONE',
    summary: { total: 2, explained: 1 },
    units: [
      {
        id: 41,
        no: 1,
        title: '로그인',
        oneLine: '아이디·비밀번호를 확인하고 로그인 토큰을 돌려줘요',
        method: 'POST',
        path: '/api/auth/login',
        stepCount: 5,
        grounded: true,
        progress: { read: true, checked: true, explained: true, interviewAnswered: 1 },
        nextStage: 'DONE',
      },
      {
        id: 42,
        no: 2,
        title: '할 일 추가',
        oneLine: '입력한 할 일을 검사해서 DB에 저장해요',
        method: 'POST',
        path: '/api/todos',
        stepCount: 4,
        grounded: true,
        progress: { read: true, checked: false, explained: false, interviewAnswered: 0 },
        nextStage: 'CHECK',
      },
    ],
    ...partial,
  }
}

/** GET /api/analyses/{id}/flow-units/{unitId} (3.3) */
export function flowUnit(partial = {}) {
  return {
    id: 42,
    no: 2,
    title: '할 일 추가',
    oneLine: '입력한 할 일을 검사해서 DB에 저장해요',
    method: 'POST',
    path: '/api/todos',
    grounded: true,
    steps: [
      {
        order: 1,
        layer: 'vue',
        fileId: 310,
        path: 'frontend/src/views/TodoView.vue',
        symbol: 'addTodo',
        startLine: 2,
        endLine: 3,
        sentence: '`addTodo()`가 입력한 제목을 POST /api/todos로 보내요.',
        why: '화면에서 받은 입력을 서버로 넘기는 시작점이에요.',
        grounded: true,
      },
      {
        order: 2,
        layer: 'controller',
        fileId: 101,
        path: 'backend/src/main/java/com/example/todo/web/TodoController.java',
        symbol: 'create',
        startLine: 1,
        endLine: 2,
        sentence: '`TodoController.create()`가 본문을 @Valid로 검사하고 서비스로 넘겨요.',
        why: '잘못된 입력을 업무 로직 전에 막아요.',
        grounded: true,
      },
      {
        order: 3,
        layer: 'service',
        fileId: 102,
        path: 'backend/src/main/java/com/example/todo/TodoService.java',
        symbol: 'create',
        startLine: 1,
        endLine: 1,
        sentence: '`TodoService.create()`가 로그인한 사용자 id를 붙여 저장을 맡겨요.',
        why: '누구의 할 일인지 정하는 업무 규칙이 여기 있어요.',
        grounded: false,
      },
    ],
    checks: {
      available: true,
      quizId: 77,
      questions: [
        {
          id: 901,
          type: 'MCQ',
          question: '`TodoController.create()`에서 @Valid가 하는 일은?',
          code: null,
          choices: ['본문 값을 검사한다', 'DB에 저장한다', '토큰을 만든다', '화면을 다시 그린다'],
          stepOrder: 2,
          lastResult: null,
        },
        {
          id: 903,
          type: 'PREDICT_NEXT',
          question: '이 코드 다음에 실행되는 곳은?',
          code: 'public TodoResponse create(Long userId, TodoRequest req) {\n    todoMapper.insert(todo);\n}',
          choices: [
            'TodoMapper.xml · insert',
            'TodoView.vue · addTodo',
            'TodoController.java · create',
            'AuthService.java · login',
          ],
          stepOrder: 3,
          lastResult: null,
        },
      ],
    },
    interview: {
      available: true,
      questions: [
        {
          id: 5120,
          question: '할 일을 추가할 때 요청이 어떤 층을 거치는지 설명해 주세요.',
          stepOrders: [2, 3],
          lastGrade: null,
        },
      ],
    },
    selfExplanation: { available: true, last: null },
    progress: { read: true, checked: false, explained: false, interviewAnswered: 0 },
    nextStage: 'CHECK',
    ...partial,
  }
}

/** 비주인이 받는 흐름 상세 (AC11·AC33) */
export function guestFlowUnit(partial = {}) {
  return flowUnit({
    checks: { available: false, quizId: null, questions: [] },
    interview: { available: false, questions: [] },
    selfExplanation: { available: false, last: null },
    progress: { read: false, checked: false, explained: false, interviewAnswered: 0 },
    nextStage: 'READ',
    ...partial,
  })
}
