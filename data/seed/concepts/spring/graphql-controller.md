---
name: Spring for GraphQL 컨트롤러 (@QueryMapping)
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-graphql/reference/controllers.html
---

## summary

Spring for GraphQL에서는 `@Controller` 클래스의 메서드에 `@QueryMapping`·`@MutationMapping`·`@SchemaMapping`을 붙여 GraphQL 스키마의 필드 하나를 그 메서드가 채우게 한다. 인자는 `@Argument`로 받는다.

## body

## 핵심
- `@SchemaMapping`은 핸들러 메서드를 스키마의 한 필드에 연결하고, 그 필드의 `DataFetcher`로 선언한다.
- `@QueryMapping`·`@MutationMapping`·`@SubscriptionMapping`은 `typeName`을 `Query`·`Mutation`·`Subscription`으로 정해 둔 `@SchemaMapping`의 지름길이다.
- 속성을 생략하면 필드 이름은 메서드 이름, 타입 이름은 메서드에 주입되는 부모(source) 객체의 단순 클래스 이름이 된다.
- `@Argument`는 이름이 같은 필드 인자를 꺼내 대상 객체에 바인딩한다. 단순 타입이 아니면 주 생성자로 만든다.

## 주의
- `@Argument`에는 필수 여부나 기본값 옵션이 없다. 둘 다 GraphQL 스키마에 적으면 GraphQL Java가 지킨다.
- 인자 이름은 기본으로 메서드 파라미터 이름에서 찾으므로, 컴파일할 때 `-parameters` 같은 이름 정보가 없으면 `@Argument("bookInput")`처럼 직접 적는다.
- `@Argument Map<String, Object>`는 그 인자 하나의 원본 값을 준다. 인자 전체 맵이 필요하면 `@Arguments`를 쓴다.

## summary-beginner

GraphQL 컨트롤러는 손님이 주문서에 적은 항목마다 담당 요리사를 정해 두는 주방 배치표 같아요. 스키마에 적힌 칸 하나를 메서드 하나가 채워요.

## summary-junior

`@QueryMapping`·`@MutationMapping`이 붙은 메서드는 스키마의 `Query`·`Mutation` 아래 같은 이름 필드의 `DataFetcher`로 등록되고, `@Argument`가 필드 인자를 파라미터에 바인딩한다. 하위 필드는 `@SchemaMapping`으로 채운다.

## summary-senior

URL 대신 스키마 필드 단위로 핸들러를 나눠, 클라이언트가 고른 필드만 해당 메서드가 계산하게 한다. 대가는 부모마다 하위 필드를 따로 불러오는 비용을 `@BatchMapping`·`BatchLoaderRegistry`로 따로 다뤄야 한다는 점이다.

## body-beginner

뷔페 식당에서 손님이 접시에 담을 음식을 고르면, 음식마다 맡은 요리사가 따로 있죠. 샐러드 담당은 샐러드만, 스테이크 담당은 스테이크만 만들어요. GraphQL도 비슷해요. 클라이언트가 "책 제목과 저자 이름만 줘"라고 고르면, 스키마에 적힌 칸마다 정해진 메서드가 불려서 그 칸을 채워요.

스프링에서는 그 담당 표시를 애너테이션으로 해요. `@QueryMapping`은 "읽기 주문 담당", `@MutationMapping`은 "바꾸기 주문 담당"이라는 표시예요.

## 용어
- GraphQL: 클라이언트가 필요한 필드를 골라 요청하는 API 질의 언어예요.
- 스키마: 어떤 타입과 필드를 요청할 수 있는지 적어 둔 메뉴판이에요. `type Query { ... }`처럼 써요.
- Query·Mutation: 데이터를 읽는 요청과 바꾸는 요청이에요.
- 필드 인자: `bookById(id: 1)`의 `id`처럼 필드를 부를 때 함께 넘기는 값이에요.
- `@Argument`: 그 필드 인자를 메서드 파라미터로 받게 하는 표시예요.

## 언제 보게 되나요
GraphQL API를 쓰는 스프링 프로젝트를 열면 `.graphqls` 스키마 파일과 `@QueryMapping`이 붙은 컨트롤러가 짝으로 보여요. 메서드 이름과 스키마 필드 이름을 나란히 놓고 보면 연결이 보여요.

## body-junior

## 핵심
- `@QueryMapping`은 `@SchemaMapping(typeName = "Query")`의 지름길이다. 메서드 이름이 곧 `Query` 아래 필드 이름이 된다.
- 하위 필드는 `@SchemaMapping`으로 연결한다. `Author author(Book book)`처럼 부모 객체를 파라미터로 받으면 타입 이름 `Book`과 필드 이름 `author`가 기본값으로 정해진다.
- 클래스에 `@SchemaMapping(typeName="Book")`을 붙이면 그 클래스 메서드 전체의 기본 타입 이름이 된다.
- `@Argument BookInput bookInput`은 인자 `bookInput` 값으로 `BookInput`을 만든다. 중첩 객체도 생성자로 재귀적으로 만든다.

## 순서
1. `@Controller` 빈이 컴포넌트 스캔으로 등록된다.
2. `AnnotatedControllerConfigurer`가 `@Controller` 빈을 찾아 애너테이션이 붙은 메서드를 `RuntimeWiring.Builder`로 `DataFetcher`에 등록한다. 부트 스타터는 이 구성 빈을 자동으로 선언한다.
3. 요청이 오면 고른 필드마다 등록된 메서드가 불리고, `@Argument`가 인자를 바인딩한다.

등록이 먼저 끝나야 스키마의 각 필드가 어떤 메서드를 부를지 정해져 있으므로, 연결은 시작 단계에서 이루어진다.

## 주의
- `@Argument`로는 "인자를 보내지 않음"과 "null을 보냄"을 구분할 수 없다. 둘 다 `null`이나 빈 `Optional`이 된다.
- 인자 검증이 필요하면 `@Argument @Valid BookInput bookInput`처럼 붙인다.

## body-senior

## 설계 의도
핸들러를 URL이 아니라 스키마 필드에 묶어, 응답 모양을 클라이언트의 선택에 맡기고 서버는 필드별 계산만 책임진다. `@QueryMapping` 같은 지름길은 `@SchemaMapping`의 `typeName`을 미리 정한 메타 애너테이션일 뿐이라 규칙은 하나로 유지된다.

## 다른 선택지
- 부분 수정처럼 "생략"과 "null"을 구분해야 하면 `@Argument` 대신 생략 여부 플래그를 함께 주는 인자 타입이나 `@Arguments` 전체 맵을 고른다.
- 입력을 객체 대신 좁은 인터페이스로 받고 싶으면, Spring Data가 클래스패스에 있을 때 `@ProjectedPayload` 프로젝션 인터페이스를 쓴다.
- 하위 필드를 묶어 불러올 때는 `@BatchMapping`이 간단한 경우의 지름길이고, 부모 호출의 인자나 문맥이 필요하면 `BatchLoaderRegistry`를 쓴다.
- `Query` 아래 작업이 너무 많아지면 스키마에 네임스페이스 타입을 두고 클래스 수준 `@SchemaMapping`으로 나누는 방법도 있다.

## 위험
- 1.2 이전에는 이름 없는 `@Argument Map<String, Object>`가 인자 전체 맵을 돌려줬고, 1.2 이후에는 그 인자 하나의 원본 값을 준다. 옛 예제를 옮겨 올 때는 전체 맵이 필요한 자리를 `@Arguments`로 바꾼다.
- Hibernate Validator는 Kotlin 코루틴 메서드와 호환되지 않아 파라미터를 살피다 실패한다. 코틀린으로 옮길 때 `@Valid` 인자 검증을 조심해서 본다.
- 컨트롤러 안 예외는 `@GraphQlExceptionHandler` 메서드로 `GraphQLError`를 만들어 돌려줄 수 있다.

## example

```text
# src/main/resources/graphql/schema.graphqls
type Query {
  bookById(id: ID!): Book
}

type Mutation {
  addBook(bookInput: BookInput!): Book
}
input BookInput {
  title: String!
  authorId: ID!
}

type Book {
  id: ID!
  title: String!
  author: Author      # 아래 @SchemaMapping 메서드가 채운다
}

type Author {
  id: ID!
  name: String!
}
```

```text
// Spring for GraphQL (예제 검사 클래스패스에 없어 text로 둔다)
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

record Book(Long id, String title, Long authorId) {}
record Author(Long id, String name) {}
record BookInput(String title, Long authorId) {}

@Controller
public class BookController {
    private final BookService bookService;
    private final AuthorService authorService;
    public BookController(BookService bookService, AuthorService authorService) {
        this.bookService = bookService;
        this.authorService = authorService;
    }

    @QueryMapping                     // Query.bookById
    public Book bookById(@Argument Long id) {
        return bookService.find(id);
    }

    @MutationMapping                  // Mutation.addBook
    public Book addBook(@Argument BookInput bookInput) {
        return bookService.create(bookInput.title(), bookInput.authorId());
    }

    @SchemaMapping                    // Book.author (타입은 파라미터 Book, 필드는 메서드 이름)
    public Author author(Book book) {
        return authorService.find(book.authorId());
    }
}
```
