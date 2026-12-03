---
name: HTTP 상태 코드 (2xx·4xx·5xx)
category: cs
difficulty: BEGINNER
reference: https://www.rfc-editor.org/rfc/rfc9110.html#section-15
---

## summary

HTTP 상태 코드(`status code`)는 요청의 결과(`result of the request`)를 알려 주는 세 자리 정수다. 첫 자리가 응답의 분류(`class`)를 정하고 클라이언트는 이 분류를 반드시 이해해야 하므로, API가 결과에 맞는 코드를 고르면 클라이언트는 숫자만 보고 성공과 실패를 나눠 처리할 수 있다.

## body

## 핵심
- 유효한 상태 코드는 100~599 범위의 세 자리 정수이고, 첫 자리가 분류다: 1xx 정보(`Informational`), 2xx 성공(`Successful`), 3xx 리다이렉션(`Redirection`), 4xx 클라이언트 오류(`Client Error`), 5xx 서버 오류(`Server Error`). 뒤 두 자리는 분류 역할(`categorization role`)이 없다.
- 클라이언트는 모르는 코드(`unrecognized status code`)를 받으면 같은 분류의 x00으로 취급해야 한다. 예를 들어 471을 받으면 400(`Bad Request`)처럼 처리한다.
- 성공: 200(`OK`)은 요청 성공(본문의 뜻은 요청 메서드에 따라 다름), 201(`Created`)은 새 리소스 생성(`Location` 헤더가 있으면 그 URI, 없으면 대상 URI가 새 리소스), 204(`No Content`)는 성공했지만 더 보낼 본문이 없음.
- 클라이언트 오류 4xx는 요청에 잘못된 문법(`bad syntax`)이 있거나 요청을 수행할 수 없다(`cannot be fulfilled`)는 뜻이다.
- 서버 오류 5xx는 겉보기에 올바른 요청(`apparently valid request`)을 서버가 처리하지 못했다(`failed to fulfill`)는 뜻이다.

## 주의
- 401과 403을 헷갈리기 쉽다. 유효한 인증 정보가 없으면 `WWW-Authenticate` 헤더와 함께 401, 인증 정보를 보냈어도 접근에 부족하면 403을 쓴다.
- 204 응답은 헤더 섹션 끝(`end of the header section`)에서 끝나 본문(`content`)을 담을 수 없다. 200 응답은 본문(`message content`)을 담는다고 기대되므로 돌려줄 본문이 있으면 200을 쓴다.
- 모든 오류를 200 본문에 담거나 500으로 뭉뚱그리기보다, 원인에 맞는 4xx·5xx를 고르는 편이 좋다. 응답 메시지에는 보통 상태를 설명하는 표현(`representation that explains the status`)이 담긴다.

## summary-beginner

상태 코드(`status code`)는 서버가 요청의 결과를 알려 주는 세 자리 숫자예요. 2로 시작하면 성공(`Successful`), 4로 시작하면 요청한 쪽의 문제(`Client Error`), 5로 시작하면 서버 쪽의 문제(`Server Error`)라는 뜻이에요.

## summary-junior

상태 코드는 응답 상태 줄의 세 자리 숫자이고 첫 자리가 분류를 정한다. 생성은 201과 `Location`, 본문 없는 성공은 204, 인증 정보 없음은 401, 수행 거부는 403, 상태 충돌은 409를 쓴다.

## summary-senior

상태 코드는 확장 가능(`extensible`)하게 설계되어 클라이언트가 등록된 코드를 모두 몰라도 첫 자리 분류(`class`)만 이해하면 되고, 모르는 코드는 그 분류의 x00으로 다룬다.

## body-beginner

택배를 보내면 "배송 완료", "주소를 찾을 수 없음", "물류센터 사정으로 실패" 같은 알림이 오죠. HTTP 상태 코드도 비슷해요. 클라이언트가 요청을 보내면 서버는 응답에 세 자리 상태 코드(`three-digit integer code`)를 담아 요청의 결과를 알려 줘요.

첫 자리가 응답의 분류(`class of response`)를 정해서, 첫 자리만 봐도 큰 뜻을 알 수 있어요. 2로 시작하면 요청을 잘 받아 처리했다(`Successful`)는 뜻이고, 4로 시작하면 요청에 잘못된 문법(`bad syntax`)이 있거나 들어줄 수 없는 요청이라는 뜻이에요. 5로 시작하면 겉보기에 올바른 요청(`apparently valid request`)을 서버가 처리하지 못했다는 뜻이에요. 471처럼 처음 보는 번호라도 4로 시작하면 400(`Bad Request`)처럼 다루면 돼요.

## 용어
- **분류(`class`)**: 상태 코드 첫 자리가 정하는 다섯 묶음(1xx~5xx)이에요.
- **클라이언트(`client`)**: 브라우저나 앱처럼 서버에 요청을 보내는 쪽이에요.
- **리소스**: 요청이 가리키는 대상이에요. 게시글 하나, 회원 한 명처럼 생각하면 돼요.

개발자 도구의 네트워크 탭이나 API 응답에서 오류를 만나면 이 숫자의 첫 자리부터 확인해 보기를 권해요.

## body-junior

## 핵심
- `201 Created`에서 `201`이 상태 코드(`status code`)이고 `Created`는 이유 문구(`reason phrase`)다. 이유 문구는 권장(`recommendations`)일 뿐 바꾸거나 빼도 프로토콜에 영향이 없으니, 판단은 숫자로 한다.
- 한 요청에는 1xx 중간 응답(`interim response`)이 0개 이상 오고, 그 뒤 최종 응답(`final response`)이 정확히 하나 온다.

## 순서
API 오류 코드는 보통 다음 순서로 고른다.
1. 요청 자체를 본다. 문법이 틀렸으면(`bad syntax`) 400(`Bad Request`), 문법은 맞는데 담긴 내용을 처리할 수 없으면 422다.
2. 인증·권한을 본다: 유효한 인증 정보가 없으면 401(`WWW-Authenticate` 헤더 필수), 요청을 이해했지만 수행을 거부하면 403이다.
3. 대상을 본다: 대상이 없으면 404, 대상의 현재 상태와 충돌하면(예: 버전 충돌) 409다.
4. 성공이면 새 리소스를 만들었을 때 201(`Created`), 더 보낼 본문이 없을 때 204(`No Content`), 그 밖에는 200(`OK`)이다.
5. 겉보기에 올바른 요청(`apparently valid request`)을 서버가 처리하지 못했으면 5xx(`Server Error`)다.

## 왜 이 순서인가
요청을 읽어야 보낸 사람을 확인할 수 있고 보낸 사람을 알아야 권한을 판단할 수 있으니, 이 순서로 검사하기를 권한다. 권한 검사를 대상 조회보다 앞에 두면 권한 없는 사용자에게 대상이 있는지 없는지를 덜 드러내게 된다.

## 주의
- 409 같은 오류 응답 메시지에도 보통 상태를 설명하는 표현(`representation that explains the status`)이 담긴다. 충돌 원인을 알 수 있는 정보를 본문에 담는 편이 좋다.
- 201을 보낼 때는 새 리소스 주소를 `Location` 헤더에 담는 편이 좋다. 없으면 요청 URI가 새 리소스를 가리키는 것으로 해석된다.

## body-senior

상태 코드는 확장 가능(`extensible`)하게 설계됐다. 클라이언트가 등록된 모든 코드를 알 필요는 없지만 첫 자리 분류(`class`)는 반드시 이해해야 하고, 모르는 코드는 그 분류의 x00으로 처리한다. 이 RFC 밖에서 정의된 상태 코드도 HTTP 상태 코드 레지스트리(`Status Code Registry`)에 등록해 쓴다. 100~599 밖의 값은 무효(`invalid`)이고 클라이언트는 이를 5xx처럼 다뤄야 하므로, 라이브러리 내부 오류(`library errors`)용 범위 밖 번호는 범위 안의 코드로 바꿔 보내는 편이 좋다.

## 다른 선택지
- **403 대신 404**: 금지된 리소스의 존재 자체를 숨기고 싶으면 404로 응답할 수 있다. 다른 사람의 비공개 글처럼 존재 여부가 정보가 되는 경우에 고려한다.
- **200 대신 202**: 요청을 받아들였지만 처리가 끝나지 않았으면 202(`Accepted`)로 답하고, 요청의 현재 상태와 상태 모니터(`status monitor`)를 알려 주는 표현을 함께 보낼 수 있다.
- **200 대신 204**: 요청이 성공 시 본문을 원하지 않는다는 선호(`preference for no content`)를 나타내면 원 서버는 200 대신 204(`No Content`)를 보내야 한다.

## 위험
- 200·204·404·405·410 같은 코드는 휴리스틱 캐시 대상(`heuristically cacheable`)이라 명시적 캐시 제어(`explicit cache controls`)가 없으면 캐시가 재사용할 수 있다. 일시적인 "없음"을 404로 보낼 때는 명시적 캐시 제어를 함께 정하는 편이 좋다.
- 서버가 처리하기 싫을 만큼 큰 헤더를 받으면 적절한 4xx로 응답해야 한다. 무시하고 넘기면 request smuggling 공격에 취약해진다.

## example

```text
# 1) 글 생성 성공 → 201 + 새 리소스 주소
POST /api/posts HTTP/1.1
{"title": "첫 글"}

HTTP/1.1 201 Created
Location: /api/posts/42

# 2) 글 삭제 성공, 돌려줄 본문 없음 → 204 (본문을 담을 수 없다)
DELETE /api/posts/42 HTTP/1.1

HTTP/1.1 204 No Content

# 3) 토큰 없이 요청 → 401 + WWW-Authenticate 헤더는 필수
GET /api/me HTTP/1.1

HTTP/1.1 401 Unauthorized
WWW-Authenticate: Bearer

# 4) 로그인했지만 남의 글 수정 → 403 (존재를 숨기려면 404)
PUT /api/posts/7 HTTP/1.1

HTTP/1.1 403 Forbidden

# 5) 없는 글 조회 → 404
GET /api/posts/9999 HTTP/1.1

HTTP/1.1 404 Not Found

# 6) 오래된 버전으로 수정 → 409 + 충돌 원인을 본문에
PUT /api/posts/42 HTTP/1.1
{"title": "수정", "version": 3}

HTTP/1.1 409 Conflict
{"code": "VERSION_CONFLICT", "currentVersion": 5}

# 7) JSON 문법 오류 → 400 / 문법은 맞지만 처리할 수 없는 내용 → 422
{"title": "글"           → 400 Bad Request
{"title": ""}           → 422 Unprocessable Content (예: 빈 제목을 처리할 수 없음)

# 8) 처리 중 예상하지 못한 예외 → 500
HTTP/1.1 500 Internal Server Error
```
