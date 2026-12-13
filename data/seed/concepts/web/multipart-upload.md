---
name: 파일 업로드 (MultipartFile)
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/multipart-forms.html
prereq: 요청 파라미터 바인딩 (@PathVariable·@RequestParam·@RequestBody), HTTP 메시지 구조 (요청 줄·헤더·본문)
---

## summary

브라우저가 multipart/form-data로 보낸 파일은 스프링에서 MultipartFile로 받는다. 크기·형식 검증과 저장 경로 처리가 보안의 핵심이다.

## body

## 핵심
- 컨트롤러 파라미터 `@RequestParam("file") MultipartFile file` 또는 `@RequestPart`로 받는다. 파일과 JSON을 함께 받을 때는 `@RequestPart`를 쓴다.
- 크기 제한: `spring.servlet.multipart.max-file-size`, `max-request-size`. 넘으면 `MaxUploadSizeExceededException`이 난다.
- `file.getOriginalFilename()`, `getContentType()`, `getSize()`, `transferTo(경로)`.

## 주의 (보안)
- **원래 파일 이름을 그대로 저장 경로에 쓰지 않는다.** `../../`가 들어 있으면 의도하지 않은 위치에 써진다(경로 조작). 저장 이름은 UUID로 만든다.
- 파일 이름은 클라이언트가 보낸 값이라 그대로 믿지 않고, `Content-Type`도 마찬가지로 본다. 허용 목록(jpg·png·webp)과 파일 앞부분의 매직 바이트를 함께 확인하기를 권한다.
- ZIP을 풀 때는 엔트리 경로가 대상 폴더 밖으로 나가는지 검사하는 편이 안전하다(Zip Slip).
- 업로드 폴더는 실행 권한이 없는 곳에 두고, 웹 루트에 바로 노출하지 않기를 권한다.

## summary-beginner

파일 업로드는 글자 칸과 첨부 파일을 한 봉투에 칸칸이 나눠 담아 보내는 것과 같아요. 스프링은 그 봉투를 열어 파일 칸을 `MultipartFile`이라는 모양으로 건네줘요.

## summary-junior

`MultipartResolver`가 켜져 있으면 `multipart/form-data` POST 요청이 파싱되어 일반 요청 파라미터처럼 쓰인다. 파일은 `@RequestParam("file") MultipartFile`로, JSON 부분은 `@RequestPart`로 받는다.

## summary-senior

멀티파트를 일반 요청 파라미터·데이터 바인딩 모델에 그대로 얹어 받는 방법을 통일했지만, 그만큼 파라미터 선언 방식에 따라 변환 경로와 검증 예외가 달라진다.

## body-beginner

이사할 때 상자 하나에 칸막이를 넣고 "옷", "책", "서류"라고 이름표를 붙여 담는다고 생각해 보세요. 받는 사람은 이름표를 보고 칸마다 꺼내면 돼요. 파일 업로드 요청도 이렇게 생겼어요. 이름 같은 글자 칸과 이미지 같은 파일 칸이 이름표(파라미터 이름)를 달고 한 요청에 담겨 와요.

스프링은 이 상자를 대신 열어서, 글자 칸은 평범한 값으로, 파일 칸은 `MultipartFile`로 건네줘요. 우리는 이름표만 맞춰 받으면 돼요.

## 용어
- multipart/form-data: 여러 칸(파트)을 한 요청에 담는 형식이에요. 파일을 보낼 때 써요.
- 파트(part): 그 요청 안의 칸 하나예요. 글자일 수도, 파일일 수도, JSON일 수도 있어요.
- MultipartFile: 스프링이 파일 칸을 건네줄 때 쓰는 모양이에요. 비었는지 확인하고 내용을 꺼낼 수 있어요.

## 언제 보게 되나
프로필 사진이나 첨부 파일 기능을 만들 때 만나요. AI가 쓴 업로드 코드는 파일을 받는 부분은 잘 쓰지만, 크기 제한이나 저장할 이름 정하기를 빠뜨리는 경우가 있으니 그 부분을 꼭 같이 보세요.

## body-junior

## 핵심
- `@RequestParam("name") String name`과 `@RequestParam("file") MultipartFile file`을 나란히 받을 수 있다. `file.isEmpty()`로 비었는지 보고 `getBytes()`로 내용을 꺼낸다.
- 같은 이름으로 여러 파일이 오면 `List<MultipartFile>`로 선언한다. 이름 없이 `Map<String, MultipartFile>`·`MultiValueMap`으로 선언하면 파라미터 이름별로 채워진다.
- 폼 객체에 `MultipartFile` 필드를 두고 데이터 바인딩으로 받을 수도 있다.

## 순서
1. `MultipartResolver`가 `multipart/form-data` 요청 본문을 파싱한다.
2. 파트들이 일반 요청 파라미터처럼 노출된다.
3. 컨트롤러 파라미터 선언에 따라 `MultipartFile`·문자열·폼 객체로 넘어온다. `@RequestPart`는 `HttpMessageConverter`로 변환해 넘긴다.

파싱이 먼저 끝나야 각 파트를 파라미터 이름으로 찾을 수 있어서 이 순서다.

## 주의
- JSON 파트를 `@RequestParam`으로 받으면 그냥 문자열이다. 객체로 받으려면 `@RequestPart("meta-data") MetaData`처럼 쓴다 (`@RequestBody`와 비슷하게 역직렬화된다).
- `@RequestPart`에 `@Valid`를 붙이면 Bean Validation이 돌고, 실패하면 기본적으로 `MethodArgumentNotValidException`이 나서 400이 된다. `Errors`·`BindingResult` 파라미터를 함께 두면 컨트롤러 안에서 처리할 수 있다.

## body-senior

스프링 MVC는 멀티파트를 별도 API로 만들지 않고 일반 요청 파라미터와 데이터 바인딩 모델에 얹었다. 덕분에 폼 필드와 파일을 같은 방식으로 받지만, 선언을 어떻게 하느냐에 따라 변환 경로가 달라진다.

### 다른 선택지
- `@RequestParam` + `MultipartFile`: 브라우저 폼 업로드에 가장 단순하다.
- `@RequestPart`: 브라우저가 아닌 클라이언트가 `multipart/mixed`로 JSON과 파일을 함께 보내는 REST 시나리오에 맞는다. JSON 파트가 메시지 컨버터를 거쳐 객체가 된다.
- 폼 객체 바인딩: 필드가 많을 때 파라미터 목록을 줄인다.
- `jakarta.servlet.http.Part`: 서블릿 멀티파트 파싱을 쓸 때 스프링 타입 대신 서블릿 표준 타입으로 받는다.

### 위험
- 검증 예외의 종류가 파라미터 구성에 따라 바뀐다. `@Valid @RequestPart`만 있으면 `MethodArgumentNotValidException`이지만, 다른 파라미터에 `@Constraint` 애너테이션이 있어 메서드 검증이 적용되면 `HandlerMethodValidationException`이 난다. 전역 예외 처리기에서 둘 다 400 응답으로 바꾸는지 확인한다.
- 파일 이름·크기·형식은 클라이언트가 정하는 값이다. 저장 이름은 서버가 새로 만들고, 크기 제한은 설정으로 두는 편이 안전하다.

## example

```java
@PostMapping(value = "/api/challenges/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ImageResponse upload(@PathVariable long id, @RequestParam("file") MultipartFile file)
        throws IOException {
    if (file.isEmpty() || file.getSize() > 2 * 1024 * 1024) {
        throw new BusinessException(ErrorCode.INVALID_FILE);
    }
    String ext = imageValidator.verifiedExtension(file);   // 확장자 + MIME + 매직 바이트
    String savedName = UUID.randomUUID() + "." + ext;      // 원래 이름은 쓰지 않는다
    Path target = uploadDir.resolve(savedName).normalize();
    if (!target.startsWith(uploadDir)) {
        throw new BusinessException(ErrorCode.INVALID_FILE);
    }
    file.transferTo(target);
    return new ImageResponse("/uploads/" + savedName);
}
```

```yaml
# application.yml
spring:
  servlet:
    multipart:
      max-file-size: 2MB
      max-request-size: 3MB
```
