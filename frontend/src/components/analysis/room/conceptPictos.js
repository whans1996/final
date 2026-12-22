// FR-1d AC50 개념 카드 그림 (docs/specs/FR-1-ui.md 12절 `ConceptPicto`): 시드 카드 상위 15장에 순서·상태를 보이는 짧은 그림.
// 키는 시드 카드 이름(data/seed/concepts/*/*.md `name:`)이다. 시드 카드 이름은 바꾸지 않는 규칙이라(backend/CLAUDE.md)
// 카드 API·DB 대신 이 표에 둔다 (`conceptPictos.spec.js`가 키가 실제 시드 카드 이름인지 확인한다).
//
// animation: 줄(rows)마다 칸(cells)을 왼쪽부터 차례로 보이고, 칸의 상태(ok ✓ 통과 · fail ✗ 막힌 곳)로 결과를 말한다.
//   fail은 막힌 원인 칸에만 둔다. 그 뒤 결과 칸(롤백·401 응답 등)은 상태 없이 둔다 ("롤백 (실패)"로 읽히지 않게)
//   rows[].caption  그 줄이 말하는 것 한 문장 (글로도 읽힌다)
//   rows[].cells[]  { label, state?: 'ok' | 'fail' }
// 내용은 직접 쓴 일반 예시다 (평가 데이터를 쓰지 않는다, CLAUDE.md 규칙 11).

const ok = (label) => ({ label, state: 'ok' })
const fail = (label) => ({ label, state: 'fail' })
const cell = (label) => ({ label })

export const CONCEPT_PICTOS = {
  SecurityFilterChain: {
    animation: [
      {
        caption: '요청은 필터를 차례로 모두 지나야 컨트롤러에 닿아요',
        cells: [cell('요청'), ok('CORS 필터'), ok('인증 필터'), ok('인가 필터'), cell('컨트롤러')],
      },
      {
        caption: '토큰이 없으면 인증 필터는 그냥 넘기고, 인가 필터가 막아 바로 401로 응답해요',
        cells: [
          cell('요청'),
          ok('CORS 필터'),
          cell('인증 필터 (토큰 없음)'),
          fail('인가 필터'),
          cell('401 응답'),
        ],
      },
    ],
  },
  '필터와 인터셉터': {
    animation: [
      {
        caption:
          '필터는 DispatcherServlet 앞(서블릿 단계)에서, 인터셉터는 DispatcherServlet 안에서 요청을 봐요',
        cells: [
          cell('요청'),
          ok('필터'),
          cell('DispatcherServlet'),
          ok('인터셉터'),
          cell('컨트롤러'),
        ],
      },
    ],
  },
  'DispatcherServlet 요청 처리 흐름': {
    animation: [
      {
        caption: '요청 하나가 맞는 컨트롤러를 찾아가 JSON으로 돌아와요',
        cells: [
          cell('요청'),
          cell('DispatcherServlet'),
          ok('핸들러 매핑'),
          ok('컨트롤러'),
          cell('JSON 응답'),
        ],
      },
    ],
  },
  '계층형 구조 (Controller·Service·Mapper)': {
    animation: [
      {
        caption: '층마다 맡은 일만 하고 다음 층에 넘겨요',
        cells: [cell('Controller 검증'), cell('Service 업무 규칙'), cell('Mapper SQL'), ok('DB')],
      },
    ],
  },
  '트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)': {
    animation: [
      {
        caption: '둘 다 성공하면 함께 저장(COMMIT)',
        cells: [ok('주문 INSERT'), ok('재고 UPDATE'), ok('COMMIT')],
      },
      {
        caption: '하나라도 실패하면 함께 취소(ROLLBACK)',
        cells: [ok('주문 INSERT'), fail('재고 UPDATE'), cell('ROLLBACK (둘 다 취소)')],
      },
    ],
  },
  '@Transactional 선언적 트랜잭션': {
    animation: [
      {
        caption: '메서드가 끝나면 안의 저장을 한 번에 커밋해요',
        cells: [cell('메서드 시작'), ok('저장 1'), ok('저장 2'), ok('커밋')],
      },
      {
        caption: '중간에 런타임 예외가 나면 앞의 저장까지 롤백해요',
        cells: [
          cell('메서드 시작'),
          ok('저장 1'),
          fail('런타임 예외'),
          cell('롤백 (저장 1도 취소)'),
        ],
      },
      {
        caption: 'checked 예외는 rollbackFor를 주지 않으면 그대로 커밋돼요',
        cells: [cell('메서드 시작'), ok('저장 1'), fail('checked 예외'), cell('커밋')],
      },
    ],
  },
  '트랜잭션 전파와 롤백 규칙': {
    animation: [
      {
        caption: '안쪽 메서드는 바깥 트랜잭션에 참여해 함께 커밋돼요 (REQUIRED)',
        cells: [cell('바깥 메서드'), ok('안쪽 메서드 참여'), ok('함께 커밋')],
      },
      {
        caption: '안쪽에서 런타임 예외가 나면 바깥까지 함께 롤백돼요',
        cells: [cell('바깥 메서드'), fail('안쪽 RuntimeException'), cell('함께 롤백')],
      },
    ],
  },
  'JWT 기반 인증': {
    animation: [
      {
        caption: '토큰은 점으로 나뉜 세 조각이에요',
        cells: [cell('헤더 (알고리즘)'), cell('내용 (사용자·만료)'), cell('서명 (위조 확인)')],
      },
      {
        caption: '서버는 서명을 확인한 뒤에만 사용자를 꺼내요',
        cells: [cell('Bearer 토큰'), ok('서명 확인'), ok('만료 확인'), cell('사용자')],
      },
    ],
  },
  'Refresh 토큰과 Access 토큰 재발급': {
    animation: [
      {
        caption: 'Access 토큰이 만료되면 Refresh 토큰으로 새로 받아요',
        cells: [
          fail('Access 만료 401'),
          cell('Refresh 토큰 보냄'),
          ok('새 Access 발급'),
          ok('다시 요청'),
        ],
      },
    ],
  },
  '의존성 주입 (DI)': {
    animation: [
      {
        caption: '컨테이너가 만든 빈을 생성자로 넣어 줘요',
        cells: [
          cell('스프링 컨테이너'),
          ok('Mapper 빈'),
          ok('Service에 주입'),
          ok('Controller에 주입'),
        ],
      },
    ],
  },
  'Mapper 인터페이스와 XML 매퍼': {
    animation: [
      {
        caption: '인터페이스 메서드 이름과 XML id가 같아야 SQL이 이어져요',
        cells: [
          cell('mapper.findAll()'),
          cell('Mapper 인터페이스'),
          ok('XML id="findAll"'),
          cell('결과 객체'),
        ],
      },
    ],
  },
  'N+1 쿼리 문제': {
    animation: [
      {
        caption: '목록 1번 + 항목마다 1번씩, 쿼리가 N+1번 나가요',
        cells: [cell('목록 쿼리 1번'), fail('항목 쿼리 × N')],
      },
      {
        caption: 'JOIN 한 번으로 함께 가져오면 쿼리는 1번이에요',
        cells: [ok('JOIN 쿼리 1번')],
      },
    ],
  },
  CORS: {
    animation: [
      {
        caption: '허용 헤더가 있으면 브라우저가 응답을 넘겨줘요',
        cells: [cell('다른 출처 요청'), ok('Allow-Origin 있음'), ok('응답 받음')],
      },
      {
        caption: '없으면 서버가 답해도 브라우저가 막아요',
        cells: [cell('다른 출처 요청'), fail('Allow-Origin 없음'), cell('브라우저가 막음')],
      },
    ],
  },
  '반응성 (ref·reactive)': {
    animation: [
      {
        caption: '값을 바꾸면 그 값을 쓰는 곳만 다시 계산·그려져요',
        cells: [cell('count.value = 1'), ok('computed 다시 계산'), ok('화면 다시 그림')],
      },
    ],
  },
  'props와 emit': {
    animation: [
      {
        caption: '데이터는 props로 내려가고',
        cells: [cell('부모'), ok('props'), cell('자식')],
      },
      {
        caption: '알림은 emit으로 올라와요',
        cells: [cell('자식'), ok('emit 이벤트'), cell('부모')],
      },
    ],
  },
}

/** 카드 이름의 그림. 없으면 null. */
export function conceptPicto(name) {
  return Object.hasOwn(CONCEPT_PICTOS, name ?? '') ? CONCEPT_PICTOS[name] : null
}
