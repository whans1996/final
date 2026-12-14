---
name: @RestController와 요청 매핑
category: web
difficulty: BEGINNER
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html
prereq: REST API와 HTTP 메서드
---

## summary

@RestController는 메서드 반환값을 JSON 같은 응답 본문으로 바로 쓰는 컨트롤러다. @GetMapping·@PostMapping 등으로 URL과 HTTP 메서드를 메서드에 연결한다.

## body

## 핵심
- `@RestController` = `@Controller` + `@ResponseBody`.
- 클래스의 `@RequestMapping("/api/posts")`가 공통 경로, 메서드의 `@GetMapping("/{id}")`가 세부 경로다.
- 반환한 객체는 Jackson이 JSON으로 바꾼다.

## 주의
같은 URL과 메서드 조합이 두 군데 매핑되면 애플리케이션이 시작되지 않는다.

## summary-beginner

요청 매핑은 회사 안내 데스크가 "이 주소로 온 이 종류의 요청은 저 담당자에게" 하고 연결해 주는 것과 같아요. `@GetMapping` 같은 표시가 그 안내표예요.

## summary-junior

`@RequestMapping`은 URL·HTTP 메서드·요청 파라미터·헤더·미디어 타입으로 요청을 컨트롤러 메서드에 연결한다. 클래스에는 공통 경로를, 메서드에는 `@GetMapping`·`@PostMapping` 같은 메서드별 단축 애너테이션을 둔다.

## summary-senior

애너테이션 선언으로 매핑 규칙을 코드 옆에 두어 읽기 쉽게 했지만, 매핑 조건이 여러 속성에 흩어지므로 HTTP 메서드를 생략하거나 같은 요소에 매핑을 겹쳐 두면 의도와 다른 요청까지 받게 된다.

## body-beginner

큰 건물 1층 안내 데스크를 떠올려 보세요. 방문객이 "3층 회계팀에 서류 내러 왔어요"라고 하면, 안내원이 목적지와 용건을 보고 담당자에게 보내 주죠. 스프링 MVC의 요청 매핑도 같아요. 요청이 어느 주소(URL)로, 어떤 방식(조회, 등록 같은 HTTP 메서드)으로 왔는지 보고 그 일을 맡은 메서드를 찾아 연결해요.

클래스 위에 공통 주소를 적고, 메서드 위에는 `@GetMapping`, `@PostMapping`처럼 방식과 세부 주소를 적어요. 주소 안의 `{id}` 같은 자리는 값을 꺼내 쓰는 빈칸이에요.

## 용어
- 컨트롤러: 요청을 받아 처리하는 클래스예요.
- 매핑: 요청과 처리할 메서드를 짝지어 두는 일이에요.
- HTTP 메서드: 요청의 종류예요. 조회는 GET, 등록은 POST처럼 나뉘어요.
- 엔드포인트: 주소와 메서드가 짝지어진 API 하나예요.

## 언제 보게 되나
AI가 만든 백엔드 코드에서 `...Controller` 클래스를 열면 맨 위에 이 표시들이 모여 있어요. 화면이 부르는 API가 어느 메서드로 가는지 찾을 때 이 줄들을 먼저 봐요.

## body-junior

## 핵심
- 클래스 레벨 `@RequestMapping("/persons")`는 공통 매핑, 메서드 레벨 `@GetMapping("/{id}")`는 구체적인 엔드포인트로 좁힌다.
- `@GetMapping`·`@PostMapping`·`@PutMapping`·`@DeleteMapping`·`@PatchMapping`은 `@RequestMapping`을 메타 애너테이션으로 가진 조합 애너테이션이다. 그냥 `@RequestMapping`은 기본으로 모든 HTTP 메서드에 매칭되므로 메서드별 단축형을 쓰는 편이 낫다.
- 매핑을 더 좁히는 속성: `consumes`(요청 Content-Type), `produces`(Accept와 맞출 응답 타입), `params`, `headers`.

## 순서
1. 요청 URL 경로를 미리 파싱된 `PathPattern`과 비교한다.
2. 여러 패턴이 맞으면 가장 잘 맞는 하나를 고른다.
3. 고른 메서드의 `@PathVariable` 등이 채워져 실행된다.

패턴을 미리 파싱해 두기 때문에 인코딩·경로 파라미터를 다루기 쉽고 매칭도 빠르다.

## 주의
- 같은 요소에 `@RequestMapping` 계열을 두 개 붙이면 경고만 남고 첫 번째 매핑만 쓰인다. `@GetMapping`과 `@PostMapping`을 한 메서드에 같이 붙이는 AI 코드는 의도대로 동작하지 않는다.
- `{name:정규식}` 문법으로 URI 변수에 정규식을 걸 수 있다.
- `@GetMapping`은 HEAD 요청도 자동으로 지원하므로 따로 매핑하지 않아도 된다.

## body-senior

애너테이션 매핑은 규칙을 핸들러 옆에 두어 찾기 쉽게 한 대신, 조건이 경로·메서드·헤더·미디어 타입·버전에 흩어진다. 그래서 무엇을 생략했는지가 곧 무엇을 받을지가 된다.

### 다른 선택지
- `RequestMappingHandlerMapping.registerMapping`으로 코드에서 매핑을 등록할 수 있다. 런타임에 엔드포인트를 정해야 할 때 쓴다.
- `@HttpExchange` 인터페이스를 서버 컨트롤러가 구현하는 방식도 지원한다. 클라이언트와 계약을 공유해 편하지만 결합도가 높아지므로 공개 API보다는 내부 API에 맞는다. `@RequestMapping`이 여러 요청을 패턴으로 받는 데 비해 `@HttpExchange`는 엔드포인트 하나를 구체적으로 선언한다.
- API 버전: MVC 설정에서 버전 해석 방법을 정하면 `version` 속성으로 매핑한다. 버전 없는 메서드는 어떤 버전에도 맞지만 우선순위가 가장 낮다.

### 위험
- HTTP 메서드를 선언하지 않은 `@RequestMapping`은 OPTIONS 응답의 Allow 헤더에 GET·HEAD·POST·PUT·PATCH·DELETE·OPTIONS를 모두 내건다. 지원하는 메서드는 항상 명시한다.
- `@ResponseBody`·`ResponseEntity` 메서드는 URL 경로 확장자로 다른 콘텐츠 타입을 요청받을 수 있어 RFD 공격 위험이 있다. 스프링은 특정 조건에서 `Content-Disposition` 헤더를 붙여 막지만, 브라우저에 URL을 직접 입력할 때 부작용이 생길 수 있다.

## example

```java
@RestController
@RequestMapping("/api/posts")
public class PostController {

    @GetMapping
    public List<PostResponse> list() { return postService.findAll(); }

    @PostMapping
    public PostResponse create(@RequestBody PostRequest req) { return postService.create(req); }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable long id) { postService.delete(id); }
}
```
