---
name: URI 구조 (스킴·호스트·경로·쿼리)
category: cs
difficulty: BEGINNER
reference: https://www.rfc-editor.org/rfc/rfc3986
---

## summary

URI는 리소스를 가리키는 문자열로, 스킴·authority(호스트·포트)·경로·쿼리·프래그먼트로 나뉜다. 각 부분은 `:`·`/`·`?`·`#` 같은 예약 문자(`reserved`)로 구분되므로, 데이터에 이런 문자가 들어가면 퍼센트 인코딩(`percent-encoding`)한다.

## body

## 핵심
- 일반 문법은 `scheme ":" hier-part [ "?" query ] [ "#" fragment ]`이다. `foo://example.com:8042/over/there?name=ferret#nose`에서 스킴은 `foo`, authority는 `example.com:8042`, 경로는 `/over/there`, 쿼리는 `name=ferret`, 프래그먼트는 `nose`다.
- 경로(`path`)는 보통 계층형(`hierarchical`)으로 구성된 데이터이고, 쿼리(`query`)는 비계층형(`non-hierarchical`) 데이터다. 둘이 함께 스킴과 명명 권한(`naming authority`) 범위 안에서 리소스를 식별한다(`identify a resource`). 쿼리는 첫 물음표(`question mark`) `?`로 시작해 샵(`number sign`) `#`이나 URI 끝에서 끝나므로(`terminated`), 경로는 첫 `?`나 `#`, 또는 URI 끝에서 끝난다.
- 퍼센트 인코딩은 `%` 뒤에 16진수 두 자리(`two hexadecimal digits`)를 붙인 세 글자(`character triplet`)로 한 옥텟(`octet`)을 나타낸다. 예를 들어 공백(`space character`)은 `%20`이다.
- unreserved 문자(영문자, 숫자, `-` `.` `_` `~`)는 인코딩하든 안 하든 같은 리소스를 가리키는 동등한(`equivalent`) URI다. 반면 예약 문자는 구성 요소를 나누는 구분자(`delimit syntax components`)로 쓰일 수 있으므로, 데이터가 구분자와 겹치면 URI를 만들기 전에 퍼센트 인코딩해야 한다.
- URL(`Uniform Resource Locator`)은 리소스를 식별하면서 주된 접근 방법(예: 네트워크 위치)으로 찾아가는 방법까지 알려 주는 URI의 부분집합(`subset of URIs`)이다.

## 주의
- 퍼센트 인코딩은 구성 요소로 URI를 만들 때(`producing the URI`) 하고, 디코딩은 구성 요소를 나눈 뒤에 하며, 같은 문자열을 두 번 이상(`more than once`) 인코딩·디코딩하지 않는다. 이미 인코딩된 문자열을 다시 인코딩하면(`already percent-encoded string`) `%20`이 `%2520`이 되어 뜻이 바뀐다.
- `%`는 퍼센트 인코딩의 표시(`indicator`)라서, `%` 자체를 데이터로 쓰려면 `%25`로 인코딩해야 한다.
- 비밀번호·토큰 같은 비밀 값은 화면·기록·로그에 남을 수 있는 URI 대신 헤더나 본문으로 보내기를 권한다.

## summary-beginner

URI는 인터넷에서 무언가를 가리키는 주소예요. 집 주소가 도시·건물·호수로 나뉘듯 URI도 스킴, 호스트, 경로, 쿼리 같은 칸으로 나뉘고, 칸을 나누는 기호는 내용 안에 그대로 쓸 수 없어요.

## summary-junior

URI는 `scheme://host:port/path?query#fragment` 순서로 읽는다. 경로 변수 `/posts/{id}`는 경로 세그먼트(`path segment`)에, `?page=2&size=10`은 쿼리에 해당하며, 한글은 UTF-8 옥텟으로 바꾼 뒤 unreserved가 아닌 옥텟만 `%XX`로 퍼센트 인코딩한다.

## summary-senior

URI 일반 문법(`generic URI syntax`)은 스킴·authority·경로·쿼리·프래그먼트의 경계를 예약 문자(`reserved`)로 고정해 구성 요소를 나눌 수 있게 했다. 그 대가로 구분자와 겹치는 데이터는 반드시 퍼센트 인코딩해야 하고, 인코딩 여부만 다른 동등한(`equivalent`) URI가 생겨 비교 전에 정규화(`normalization`)가 필요하다.

## body-beginner

URI를 아파트 주소에 빗대 볼게요. "어떤 방법으로 갈지"(스킴), "어느 건물인지"(호스트), "몇 번 출입문인지"(포트), "몇 층 몇 호인지"(경로)를 차례로 적고, 필요하면 "이런 조건으로 찾아 주세요"(쿼리)를 덧붙여요. 마지막 `#` 뒤는 책갈피처럼 페이지 안의 특정 위치를 가리켜요.

각 칸은 `:`, `/`, `?`, `#` 같은 기호로 나뉘어요. 그래서 검색어에 `/`나 `?`가 들어 있으면 칸을 나누는 기호(`delimiter`)로 오해받지 않게 `%2F`, `%3F`처럼 퍼센트 인코딩(`percent-encoding`)으로 바꿔 적어요. 한글도 UTF-8 바이트로 바꾼 뒤 이렇게 적기 때문에 주소창에 `%EA%B0%80` 같은 글자가 보이는 거예요.

## 용어
- **URI**: 리소스를 가리키는 문자열 전체를 부르는 이름이에요.
- **URL**(`Uniform Resource Locator`): URI 중에서 리소스를 찾아갈 방법(`locating the resource`)까지 알려 주는 것이에요.
- **스킴**(`scheme`): `https`처럼 URI 맨 앞, 첫 `:` 앞에 오는 구성 요소예요.
- **쿼리**: `?` 뒤에 붙는 조건 부분이에요.
- **퍼센트 인코딩**: 특별한 기호나 한글을 `%`와 16진수 두 자리로 바꿔 적는 방법이에요.

API 주소 `/api/posts/3?sort=latest`를 만들 때, 브라우저 주소창에서 한글 검색어가 이상한 글자로 바뀐 것을 볼 때 만나게 돼요.

## body-junior

## 순서
URI를 나눌 때는 다음 순서로 읽기를 권한다.
1. 첫 `:` 앞이 스킴이다.
2. `//`가 오면 그다음 경로 앞까지가 authority다. `userinfo@host:port` 모양이며, 포트가 스킴의 기본값(`http`는 80)과 같으면 생략하는 편이 좋다.
3. 경로는 첫 `?`나 `#`, 또는 끝에서 끝난다. authority가 있으면 경로는 비어 있거나 `/`로 시작해야 한다.
4. `?` 다음부터 `#` 전까지가 쿼리, `#` 다음부터 끝까지가 프래그먼트다.

## 왜 이 순서인가
구성 요소를 먼저 나눈 뒤에 각 부분의 퍼센트 인코딩을 풀어야 한다. 먼저 풀면 `%2F`가 `/`로 바뀌어 데이터가 구분자로 오해될 수 있기 때문이다.

## 핵심
- 백엔드의 경로 변수 `/posts/{id}`는 경로 세그먼트 하나에서, 쿼리 파라미터는 쿼리의 `key=value` 쌍에서 값을 꺼낸다. 쿼리를 `key=value` 쌍으로 쓰는 것은 보통 따르는 관례다.
- 퍼센트 인코딩의 16진수는 대소문자가 같은 뜻(`equivalent`)이지만, RFC는 일관성을 위해 대문자(`uppercase hexadecimal digits`, 예: `%3A`)로 만들기를 권한다.
- 프래그먼트(`fragment`)는 역참조 전에 떼어 내 사용자 에이전트(브라우저)가 처리한다. 그래서 서버 코드에서 `#` 뒤 값을 읽으려 하지 말고, 필요한 값은 경로나 쿼리로 보낸다.

## 주의
- 이미 인코딩된 문자열을 다시 인코딩하거나 두 번 디코딩하지 말고, 만들 때 한 번 인코딩하고 나눈 뒤 한 번 디코딩한다.

## body-senior

RFC 3986의 일반 문법(`generic URI syntax`)은 모든 URI를 스킴·authority·경로·쿼리·프래그먼트라는 공통 구성 요소의 계층적 나열(`hierarchical sequence of components`)로 본다. 예약 문자(`reserved`)는 일반 문법뿐 아니라 각 스킴 문법이나 역참조 알고리즘의 구현별 문법(`implementation-specific syntax`)이 구분자로 쓸 수 있게 남겨 둔 문자다. 포기한 것은 표현의 유일성으로, 인코딩 여부만 다른 동등한(`equivalent`) URI가 생긴다. 스킴·호스트의 대소문자, unreserved 문자의 퍼센트 인코딩, 기본 포트 표기 때문에 같은 리소스를 여러 문자열로 쓸 수 있고, 비교 구현이 비교 전에 항상 정규화하는 것도 아니다.

## 다른 선택지
- **경로 vs 쿼리**: 경로는 계층형(`hierarchical`), 쿼리는 비계층형(`non-hierarchical`) 데이터를 담는다. 게시판 → 글처럼 계층이 있는 식별자는 경로에, 필터·정렬처럼 계층 없는 조건은 쿼리에 두는 편이 읽기 쉽다.
- **세그먼트 매개변수**: `name;v=1.1`처럼 세미콜론(`semicolon`)·등호(`equals`)로 세그먼트 안에 매개변수(`parameters`)를 두는 방식도 RFC가 예로 든다. 다만 그 문법은 대개 역참조 알고리즘의 구현(`implementation of the URI's dereferencing algorithm`)마다 다르다.

## 위험
- URI는 화면·북마크·방문 기록·프록시 로그에 평문으로 남으므로 비밀 값을 담으면 새어 나간다. `user:password` 형식의 userinfo는 폐기된 방식이다.
- userinfo(`@` 앞)는 신뢰하는 도메인처럼 보이게 꾸밀 수 있다. `ftp://cnn.example.com&story=breaking_news@10.0.0.1/top_story.htm`의 실제 호스트는 `10.0.0.1`이다. 리다이렉트 주소를 검증할 때는 문자열 포함 여부를 보기보다 URI를 파싱해 얻은 호스트(`host`)를 비교하기를 권한다.

## example

```text
# 구성 요소 나누기 (RFC 3986 3절)
https://api.example.com:8443/api/posts/42/comments?page=2&sort=latest#c7
\___/   \__________________/\____________________/ \_________________/ \/
스킴          authority              경로                  쿼리         프래그먼트
        (호스트 api.example.com, 포트 8443)

# 서버가 받는 부분: 프래그먼트(#c7)는 브라우저가 떼고 보낸다
GET /api/posts/42/comments?page=2&sort=latest HTTP/1.1
Host: api.example.com:8443

경로 변수   /api/posts/{postId}/comments   → postId = "42"   (경로 세그먼트)
쿼리 값     page=2, sort=latest                              (쿼리의 key=value 관례)

# 퍼센트 인코딩
공백                 → %20
한글 "가"             → UTF-8 바이트 EA B0 80 → %EA%B0%80
데이터 속 "/"         → %2F   (그대로 두면 경로 구분자가 된다)
"%" 자체              → %25
"%20"을 또 인코딩      → %2520 (이중 인코딩: 뜻이 바뀐다)

# 같은 URI로 정규화되는 예
HTTP://www.EXAMPLE.com/   = http://www.example.com/    (스킴·호스트는 대소문자 무시)
http://example.com/%7Euser = http://example.com/~user  (unreserved 문자 인코딩)
http://example.com:80/    = http://example.com/        (기본 포트 생략)
http://example.com/a%2Fb  ≠ http://example.com/a/b     (예약 문자는 인코딩하면 다른 URI)
```
