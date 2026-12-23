---
name: OpenAPI 문서화 (springdoc)
category: web
difficulty: BEGINNER
reference: https://springdoc.org/
ncs: 2001020212_23v6, 2001020218_23v6
prereq: @RestController와 요청 매핑
---

## summary

springdoc-openapi는 스프링 컨트롤러를 분석해 OpenAPI 명세(JSON)와 Swagger UI 화면을 자동으로 만들어 준다. 만든 문서는 swagger-api 애너테이션으로 설명을 보탤 수 있다.

## body

## 핵심
- 의존성만 추가하면 `/v3/api-docs`(명세)와 `/swagger-ui.html`(화면)이 생긴다.
- `@Operation`(요약), 응답 코드별 `@ApiResponse`, `@Schema`(스키마) 같은 swagger 애너테이션으로 문서를 보완한다.
- 프론트엔드와 API 모양을 맞출 때 이 문서를 기준으로 삼는 편이 편하다.

## 주의
- `/swagger-ui`는 자체 인증·인가가 없어 애플리케이션이 직접 보호해야 한다.
- 운영에서 화면을 끄려면 `springdoc.swagger-ui.enabled=false`를 쓴다.

## summary-beginner

springdoc은 식당 메뉴판을 주방 레시피에서 자동으로 뽑아 주는 도구예요. 컨트롤러 코드를 보고 "어떤 API가 있고 무엇을 주고받는지" 적힌 문서와 직접 눌러 볼 수 있는 화면을 만들어 줘요.

## summary-junior

`springdoc-openapi-starter-webmvc-ui` 의존성을 넣으면 `/v3/api-docs`에 OpenAPI 명세(JSON)가, `/swagger-ui.html`에 Swagger UI가 생긴다. 설명은 이 스타터에 들어 있는 swagger 3 애너테이션(`io.swagger.v3.oas.annotations`)의 `@Operation`·`@ApiResponse`·`@Schema`로 채운다.

## summary-senior

springdoc은 떠 있는 애플리케이션이 `/v3/api-docs`로 명세를 내주는 방식이라, 빌드 때 파일이 필요하면 Maven 플러그인이 앱을 띄워 받아 와야 한다. 문서 엔드포인트는 자체 인증이 없어 보호는 애플리케이션 몫이다.

## body-beginner

식당에서 메뉴판을 손으로 따로 만들면, 메뉴가 바뀔 때마다 고치는 걸 잊기 쉬워요. 주방 레시피에서 메뉴판을 자동으로 뽑아낸다면 늘 최신이겠죠. springdoc이 하는 일이 이거예요. 컨트롤러 코드를 읽어서 API 목록, 요청·응답 모양을 문서로 만들어 줘요.

만들어진 문서는 JSON·YAML 형식과 HTML 화면 두 가지로 나와요. 기계가 읽는 명세 파일(JSON)과, 사람이 브라우저에서 보고 직접 요청을 보내 볼 수 있는 Swagger UI 화면이에요. 프론트엔드와 백엔드가 API 모양을 맞출 때 이 화면을 같이 보면 편해요.

## 용어
- OpenAPI 명세: springdoc이 `/v3/api-docs`(JSON)와 `/v3/api-docs.yaml`(YAML)로 내주는 API 설명 문서예요.
- Swagger UI: `/swagger-ui.html`에서 열리는, 명세를 사람이 보기 좋은 HTML 화면으로 보여 주는 페이지예요.
- `springdoc-openapi-starter-webmvc-ui`: 명세와 Swagger UI 화면을 함께 켜 주는 의존성이에요 (명세만 필요하면 `springdoc-openapi-starter-webmvc-api`).

## 언제 보게 되나
AI가 만든 컨트롤러에 `@Operation`, `@Schema` 같은 애너테이션이 붙어 있다면, 백엔드를 띄우고 `/swagger-ui.html`을 열어 그 설명이 화면에 어떻게 나오는지 확인해 보세요.

## body-junior

## 핵심
- 의존성 하나로 JSON/YAML 명세와 HTML 화면이 자동 생성된다. 명세는 `/v3/api-docs`(YAML은 `/v3/api-docs.yaml`), 화면은 `/swagger-ui.html`이다.
- 설명은 swagger 3 애너테이션으로 보탠다. `@Operation(summary = ...)` 안에 응답 코드별 `@ApiResponse`를 두고, 응답 본문 타입은 `@Schema(implementation = ...)`로 적는다.
- 제목·버전·라이선스·보안 스킴 같은 문서 정보는 `OpenAPI`를 반환하는 `@Bean`에서 `Info`·`License`·`Components`로 정한다.

## 순서
1. 의존성을 넣고 애플리케이션을 띄우면 springdoc이 `/v3/api-docs`에서 명세를 내준다.
2. Swagger UI는 명세 URL을 읽어 화면을 그리므로 `springdoc.swagger-ui.url`로 다른 명세 파일을 가리킬 수도 있다.

그래서 화면이 이상하면 먼저 `/v3/api-docs` JSON을 열어 보는 편이 원인을 찾기 쉽다.

## 주의
- springfox에서 옮길 때는 springfox·swagger 2 의존성을 지우고 `springdoc-openapi-starter-webmvc-ui`를 넣은 뒤, swagger 2 애너테이션을 swagger 3(`io.swagger.v3.oas.annotations`) 것으로 바꾼다.
- 루트에 `public/index.html` 같은 정적 콘텐츠가 있고 덮이지 않게 하려면 `springdoc.swagger-ui.path`로 화면 경로를 따로 정한다.
- 명세 엔드포인트를 끄려면 `springdoc.api-docs.enabled=false`를 쓴다.

## body-senior

springdoc은 떠 있는 애플리케이션이 `/v3/api-docs`로 명세를 내주는 구조다. 그래서 명세 파일이 필요하면 앱을 띄워 받아 와야 하고, 문서 엔드포인트의 보호도 앱이 맡는다.

### 다른 선택지
- 화면 없이 명세만: `springdoc-openapi-starter-webmvc-ui` 대신 `springdoc-openapi-starter-webmvc-api`를 넣는다.
- 빌드 때 명세 파일 만들기: Maven 플러그인은 통합 테스트 전에 앱을 띄워 `/v3/api-docs`를 받아 `openapi.json`으로 저장한다. 명세를 저장소에 남겨 변경을 비교하고 싶다면 이 방식이 어울린다.
- 코드로 보강: `OpenApiCustomizer` 빈은 애플리케이션 컨텍스트가 뜬 뒤 실행되어 springdoc이 등록한 변환기를 거치므로 다형성·`@Deprecated`가 처리되지만, `ModelConverters`를 직접 부르면 이 처리를 건너뛴다.
- actuator 쪽으로: `springdoc.use-management-port=true`로 명세·화면 엔드포인트를 actuator 기본 경로 아래에 둔다.

### 위험
- `/swagger-ui`와 MCP 엔드포인트(`/mcp` 등)는 자체 인증·인가가 없어 애플리케이션이 보호해야 한다. MCP의 변경 도구 승인 옵션도 사람 확인 단계일 뿐 접근 제어가 아니다.
- 3.2.1은 Jackson 3과 swagger-core 3.0으로 옮겨 swagger 아티팩트 이름과 매퍼 커스터마이즈 방식이 바뀌었다. 다른 변경은 changelog에 정리되어 있다.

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
