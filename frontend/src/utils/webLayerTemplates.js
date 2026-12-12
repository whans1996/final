// 실행 흐름 웹 바깥 층의 고정 글 (W-1 AC11, 결정 1). 서버는 단계 key·코드 근거·카드만 보내고 글은 여기서 고른다.
// LLM이 쓰지 않는다: 보이지 않는 프레임워크 코드를 지어내지 않도록 팀이 직접 쓴 문장이다 (eval 데이터 쓰지 않음).
// 수준별: 입문은 비유 한 줄, 주니어는 Spring·브라우저 용어, 숙련은 주의점.

export const WEB_STEP_TEMPLATES = {
  BROWSER_EVENT: {
    title: '화면에서 사용자 동작',
    text: {
      BEGINNER:
        '버튼을 누르거나 화면이 열리면, 식당에서 손님이 주문하려고 손을 드는 것처럼 화면이 할 일을 시작해요.',
      JUNIOR:
        '클릭·제출 같은 브라우저 이벤트나 화면이 열릴 때(onMounted 등) 내 화면 코드의 함수가 실행돼요. 근거 줄이 그 함수 안의 요청 코드예요.',
      SENIOR:
        '이벤트 핸들러에서 요청을 보낼 때는 중복 클릭, 폼 기본 제출(@submit.prevent), 화면을 떠난 뒤 늦게 온 응답을 함께 생각해야 해요.',
    },
  },
  FE_CALL: {
    title: '내 화면 코드가 요청을 보냄',
    text: {
      BEGINNER:
        '화면 코드가 서버에 "이것 좀 처리해 주세요"라는 쪽지를 써서 보내요. 답을 기다리는 동안에도 화면은 멈추지 않아요.',
      JUNIOR:
        'axios·fetch가 URL과 메서드, JSON 본문으로 HTTP 요청을 만들고 Promise를 돌려줘요. await로 응답을 기다려요.',
      SENIOR:
        '요청 함수는 Promise라 실패(네트워크·4xx·5xx) 처리를 부르는 쪽에서 해야 해요. 공통 인스턴스의 baseURL·인터셉터(토큰 첨부)가 실제 URL과 헤더를 바꿀 수 있어요.',
    },
  },
  HTTP_REQUEST: {
    title: 'HTTP 요청이 서버로 감',
    text: {
      BEGINNER:
        '쪽지는 정해진 양식(HTTP)에 맞춰 인터넷을 건너 서버에 도착해요. 양식에는 무엇을 할지(메서드)와 어디로 갈지(주소)가 적혀 있어요.',
      JUNIOR:
        '요청 줄(메서드·경로), 헤더(Content-Type·Authorization 등), 본문(JSON)으로 된 HTTP 메시지가 서버(톰캣)에 도착해요.',
      SENIOR:
        '다른 출처면 브라우저가 CORS 사전 요청(OPTIONS)을 먼저 보낼 수 있고, 프록시·context-path가 경로를 바꿀 수 있어요. 컨트롤러 매핑 경로와 실제 요청 경로가 같은지 확인하세요.',
    },
  },
  FILTER: {
    title: '필터·인터셉터 통과',
    text: {
      BEGINNER:
        '서버 입구에서 경비원이 먼저 쪽지를 확인해요. 로그인했는지 같은 공통 검사를 여기서 해요.',
      JUNIOR:
        '컨트롤러에 닿기 전에 서블릿 필터(Spring Security 필터 체인 포함)와 인터셉터가 차례로 요청을 검사해요. 인증에 실패하면 여기서 바로 응답이 나가요.',
      SENIOR:
        '필터는 DispatcherServlet 밖, 인터셉터는 안에서 돌아요. 등록 순서가 실행 순서이고, 필터에서 난 예외는 @RestControllerAdvice가 잡지 못해요.',
    },
  },
  DISPATCHER: {
    title: 'DispatcherServlet이 컨트롤러를 찾음',
    text: {
      BEGINNER:
        '안내 데스크(DispatcherServlet)가 쪽지의 주소를 보고 담당 직원(컨트롤러 메서드)에게 넘겨줘요.',
      JUNIOR:
        'DispatcherServlet이 HandlerMapping으로 @RequestMapping이 맞는 메서드를 찾고, @RequestBody·@PathVariable 값을 객체로 바꿔(바인딩) 넘겨요.',
      SENIOR:
        '맞는 핸들러가 없으면 404, 메서드가 다르면 405가 여기서 나요. 바인딩·@Valid 검증 실패도 컨트롤러 본문 전에 예외가 되니 오류 응답 형식을 전역 처리기에서 맞춰요.',
    },
  },
  TX_COMMIT: {
    title: '트랜잭션 커밋',
    text: {
      BEGINNER:
        '장부에 적은 내용을 마지막에 한꺼번에 확정해요. 중간에 문제가 생기면 적은 것을 모두 없던 일로 돌려요.',
      JUNIOR:
        '@Transactional 메서드가 예외 없이 끝나면 프록시가 커밋하고, RuntimeException이 나면 롤백해요. 그 안의 SQL이 하나로 묶여요.',
      SENIOR:
        '커밋은 메서드가 반환된 뒤 프록시에서 일어나요. 같은 클래스 안 호출에는 적용되지 않고, 체크 예외는 기본으로 롤백하지 않아요. 커밋 뒤 작업은 @TransactionalEventListener로 나눠요.',
    },
  },
  // #462 실패 흐름: 커밋 대신 롤백
  TX_ROLLBACK: {
    title: '트랜잭션 롤백',
    text: {
      BEGINNER:
        '중간에 문제가 생겨서 장부에 적던 내용을 모두 없던 일로 지워요. 절반만 저장되는 일은 없어요.',
      JUNIOR:
        '@Transactional 메서드에서 RuntimeException이 밖으로 나가면 프록시가 롤백해요. 그 안에서 실행한 INSERT·UPDATE가 모두 취소돼요.',
      SENIOR:
        '체크 예외는 기본으로 롤백하지 않으니 rollbackFor를 정하고, 예외를 안에서 잡아 삼키면 커밋돼요. 롤백 전용으로 표시된 트랜잭션은 바깥에서 UnexpectedRollbackException이 나요.',
    },
  },
  JSON_SERIALIZE: {
    title: '반환값을 JSON으로',
    text: {
      BEGINNER: '담당 직원이 준 결과를 화면이 읽을 수 있는 글자(JSON)로 바꿔 포장해요.',
      JUNIOR:
        '@RestController의 반환 객체를 Jackson이 JSON으로 바꿔 응답 본문에 써요(HttpMessageConverter). getter·record 필드가 JSON 키가 돼요.',
      SENIOR:
        '직렬화는 트랜잭션이 끝난 뒤라 지연 로딩·순환 참조에서 실패할 수 있어요. 엔티티 대신 응답 DTO를 돌려주고 날짜 형식·null 처리를 정해 두세요.',
    },
  },
  // #462 실패 흐름: JSON 직렬화 자리에서 전역 예외 처리기가 오류 응답을 만든다
  ERROR_HANDLER: {
    title: '예외 처리기가 오류 응답을 만듦',
    text: {
      BEGINNER:
        '문제가 생기면 고객 상담 창구(예외 처리기)가 받아서 "무엇이 잘못됐는지" 적은 안내문을 만들어 돌려줘요.',
      JUNIOR:
        '@RestControllerAdvice 클래스의 @ExceptionHandler 메서드가 던져진 예외를 받아 상태 코드(400·404·409…)와 오류 본문을 만들어요. 컨트롤러마다 try·catch를 쓰지 않아도 돼요.',
      SENIOR:
        '처리기가 없는 예외는 500과 기본 오류 본문이 되니, 오류 코드·메시지 형식(ProblemDetail 등)을 한곳에서 정하고 내부 메시지·스택이 응답에 새지 않게 하세요.',
    },
  },
  HTTP_RESPONSE: {
    title: 'HTTP 응답',
    text: {
      BEGINNER:
        '포장한 답장이 다시 인터넷을 건너 화면으로 돌아가요. 겉봉에는 "잘 됐어요(200)"나 "요청이 잘못됐어요(400)" 같은 번호가 적혀 있어요.',
      JUNIOR:
        '상태 코드(200·201·400·404…)와 헤더, JSON 본문으로 된 HTTP 응답이 브라우저로 돌아가요. ResponseEntity나 @ResponseStatus로 상태 코드를 정해요.',
      SENIOR:
        '예외는 전역 처리기가 상태 코드와 오류 본문으로 바꿔요. 화면이 상태 코드로 갈라 처리할 수 있게 성공·실패 코드를 한결같이 쓰세요.',
    },
  },
  SCREEN_UPDATE: {
    title: '화면 갱신',
    text: {
      BEGINNER:
        '답장을 받은 화면이 내용을 바꿔 보여 줘요. 새로고침하지 않아도 바뀐 부분만 다시 그려요.',
      JUNIOR:
        'await가 끝나면 받은 데이터를 상태(ref·useState)에 넣고, 프레임워크가 바뀐 부분만 다시 렌더링해요.',
      SENIOR:
        '응답은 보낸 순서와 다르게 올 수 있어 늦게 온 응답이 최신 상태를 덮지 않게 하고, 실패하면 로딩·오류 상태를 되돌려야 해요.',
    },
  },
}

export const WEB_LEVELS = ['BEGINNER', 'JUNIOR', 'SENIOR']

/** 단계 key와 수준의 글. 모르는 key면 null (그리지 않는다), 모르는 수준이면 주니어 글. */
export function webStepText(key, level) {
  const template = WEB_STEP_TEMPLATES[key]
  if (!template) return null
  return { title: template.title, description: template.text[level] ?? template.text.JUNIOR }
}
