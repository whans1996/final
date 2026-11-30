---
name: OpenAPI 문서화 (springdoc)
category: web
difficulty: BEGINNER
reference: https://springdoc.org/
---

## summary

springdoc-openapi는 스프링 컨트롤러를 분석해 OpenAPI 명세(JSON)와 Swagger UI 화면을 자동으로 만들어 준다. 어노테이션으로 설명과 예시를 보강한다.

## body

## 핵심
- 의존성만 추가하면 `/v3/api-docs`(명세)와 `/swagger-ui/index.html`(화면)이 생긴다.
- `@Tag`(그룹), `@Operation`(요약), `@ApiResponse`(응답 코드별 설명), `@Schema`(필드 설명·예시)를 단다.
- 프론트엔드와 API 계약을 맞추는 기준 문서로 쓸 수 있다.

## 주의
운영 환경에서 Swagger UI를 공개할지 결정해야 한다. 내부 API 구조가 그대로 노출된다.

## summary-beginner

springdoc은 식당 메뉴판을 주방 레시피에서 자동으로 뽑아 주는 도구예요. 컨트롤러 코드를 보고 "어떤 API가 있고 무엇을 주고받는지" 적힌 문서와 직접 눌러 볼 수 있는 화면을 만들어 줘요.

## summary-junior

`springdoc-openapi-starter-webmvc-ui` 의존성을 넣으면 `/v3/api-docs`에 OpenAPI 명세(JSON)가, `/swagger-ui.html`에 Swagger UI가 생긴다. `io.swagger.v3.oas.annotations`의 `@Operation`·`@ApiResponse`·`@Schema`로 설명을 보강한다.

## summary-senior

springdoc은 코드에서 명세를 뽑아 문서를 코드 가까이 두고 변경을 최소화하려 한다. 대신 문서 품질이 코드와 애너테이션에 묶이고, 공개된 문서 엔드포인트의 보호는 애플리케이션이 직접 맡는다.

## body-beginner

식당에서 메뉴판을 손으로 따로 만들면, 메뉴가 바뀔 때마다 고치는 걸 잊기 쉬워요. 주방 레시피에서 메뉴판을 자동으로 뽑아낸다면 늘 최신이겠죠. springdoc이 하는 일이 이거예요. 컨트롤러 코드를 읽어서 API 목록, 요청·응답 모양을 문서로 만들어 줘요.

만들어진 문서는 두 가지로 볼 수 있어요. 기계가 읽는 명세 파일(JSON)과, 사람이 브라우저에서 보고 직접 요청을 보내 볼 수 있는 Swagger UI 화면이에요. 백엔드가 아직 다 안 만들어졌어도 화면에서 API 모양을 확인할 수 있어서, 프론트엔드와 백엔드가 약속을 맞추기 좋아요.

## 용어
- OpenAPI: API를 설명하는 표준 문서 형식이에요. 예전 이름은 Swagger예요.
- Swagger UI: OpenAPI 문서를 화면으로 보여 주고 직접 호출해 보게 해 주는 도구예요.
- 의존성: 프로젝트에 추가하는 외부 라이브러리예요.

## 언제 보게 되나
백엔드를 띄우고 `/swagger-ui.html`을 열어 API를 눌러 볼 때, AI가 만든 컨트롤러에 `@Operation`, `@Schema` 같은 애너테이션이 붙어 있을 때 만나요.

## body-junior

## 핵심
- 의존성 하나로 JSON/YAML 명세와 HTML 화면이 자동 생성된다. 명세는 `/v3/api-docs`(YAML은 `/v3/api-docs.yaml`), 화면은 `/swagger-ui.html`이다.
- 설명은 swagger 3 애너테이션으로 채운다. `@Operation(summary = ...)`, 응답 코드별 `@ApiResponse`, 필드·타입의 `@Schema`가 대표적이다.
- 제목·버전·라이선스 같은 문서 정보는 `OpenAPI` 빈을 등록해 정한다.

## 순서
1. 애플리케이션이 뜨면 springdoc이 컨트롤러를 읽어 명세를 만든다.
2. 애너테이션의 설명이 그 명세에 합쳐진다.
3. Swagger UI가 `/v3/api-docs`의 명세를 받아 화면을 그린다.

화면은 명세를 읽어 그리는 것이므로, 화면이 이상하면 먼저 `/v3/api-docs` JSON을 확인한다.

## 주의
- springfox·swagger 2 의존성과 섞지 않는다. 옮길 때는 둘을 지우고 springdoc 의존성으로 바꾼 뒤, 애너테이션도 swagger 3(`io.swagger.v3.oas.annotations`)으로 바꾼다.
- 루트에 `index.html` 같은 정적 페이지가 있으면 `springdoc.swagger-ui.path`로 화면 경로를 옮겨 겹치지 않게 한다.
- 명세 엔드포인트를 끄려면 `springdoc.api-docs.enabled=false`를 쓴다.

## body-senior

springdoc의 목표는 문서를 코드에 최대한 가깝게, 코드 변경은 최소로 두는 것이다. 예를 들어 코드의 `@Deprecated`는 그대로 명세의 deprecated가 된다. 손으로 쓴 문서가 코드와 어긋나는 문제는 줄지만, 명세 품질이 코드와 애너테이션 품질을 그대로 따른다.

### 다른 선택지
- 화면 없이 명세만: UI 스타터 대신 API 전용 스타터를 쓴다.
- 빌드 때 명세 파일 만들기: Maven 플러그인은 통합 테스트 전에 앱을 띄워 `/v3/api-docs`를 받아 `openapi.json`으로 저장한다. Gradle에도 `openApi` 설정 블록이 있다. 명세를 저장소에 커밋해 계약 비교에 쓸 때 맞는 방식이다.
- 코드로 보강: `OpenApiCustomizer` 빈으로 경로를 추가하면 컨텍스트가 뜬 뒤 springdoc 변환기를 거치므로 다형성·`@Deprecated`도 반영된다.
- 묶음 나누기: 그룹 설정으로 `/v3/api-docs/<그룹>`처럼 명세를 나눈다.

### 위험
- `/swagger-ui`와 MCP 엔드포인트는 자체 인증·인가가 없다. 애플리케이션에서 직접 보호해야 하며, 운영에 노출할지부터 정한다.
- 3.2.1은 Jackson 3과 swagger-core 3.0으로 옮겨 swagger 아티팩트 이름과 매퍼 커스터마이즈 방식이 바뀌었다. 버전을 올릴 때 변경 내역을 확인한다.

## example

```java
@Tag(name = "게시판", description = "게시글 CRUD")
@RestController
@RequestMapping("/api/posts")
public class PostController {

    @Operation(summary = "게시글 상세 조회")
    @ApiResponse(responseCode = "404", description = "게시글 없음")
    @GetMapping("/{id}")
    public PostResponse get(@PathVariable long id) { ... }
}
```

```java
public record PostResponse(
        @Schema(description = "게시글 ID", example = "42") long id,
        @Schema(description = "제목", example = "MyBatis 질문") String title) { }
```
